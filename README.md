# LegionRat — Consent-Based Android Remote Admin

**For lab / test devices you own only.**

LegionRat is a two-part remote admin tool:

| Part | What it does |
|------|-------------|
| **Android app** | Runs a foreground service with a persistent notification. Connects to your desktop over Wi-Fi. |
| **Desktop panel** | Java Swing app. Listens for phone connections. Tabs for contacts, call history, SMS, location, camera, mic, vibration, toast, URL, SMS, and calls. |

## Consent & Visibility (by design)

- The Android app **must be started manually** every time — no auto-start, no boot receiver, no SMS trigger.
- A **persistent notification** ("LegionRat Active") is always visible while running.
- The app shows a big red **STOP SERVICE** button that kills the connection immediately.
- An **explicit consent dialog** appears before the service starts, showing the target IP and port.
- The foreground service uses `foregroundServiceType="connectedDevice|location|specialUse"` per Android 14+ requirements.

---

## Quick Start

### 1. Desktop Control Panel

```bash
cd desktop/
./build.sh          # downloads org.json, compiles
./run.sh            # starts on port 7070
# Or specify a port:
./run.sh 9999
```

**Requirements:** JDK 17+, internet access (first build only, to download the JSON library).

### 2. Android App

Open the `android/` directory in **Android Studio** (Flamingo or newer recommended).

1. Let Gradle sync and download dependencies.
2. Connect your test phone via USB (with USB debugging on).
3. Hit **Run**.
4. On the phone:
   - The app shows your phone's local IP.
   - Enter the **desktop's IP** and port.
   - Tap **START SERVICE**.
   - Accept the consent dialog.
   - Grant all runtime permissions when prompted.

The phone should now appear as a tab in the desktop panel.

---

## Network Setup

Both devices must be on the **same local network** (same Wi-Fi or same LAN segment).

```
┌──────────────┐       TCP (port 7070)       ┌──────────────┐
│  Desktop PC  │◄──────────────────────────── │  Android     │
│  (server)    │         phone connects       │  (client)    │
└──────────────┘                              └──────────────┘
```

The desktop is the **TCP server**; the phone is the **TCP client** that initiates the connection.

**Firewall:** Make sure the desktop's firewall allows inbound TCP on your chosen port (default 7070).

---

## Features / Commands

| Command | What it does | Android Permission |
|---------|-------------|--------------------|
| Device Info | Returns model, Android version, brand, etc. | — |
| Contacts | Reads the contact list | `READ_CONTACTS` |
| Call History | Last 100 calls (in/out/missed) | `READ_CALL_LOG` |
| Messages | Last 100 SMS inbox messages | `READ_SMS` |
| Location | Last known GPS/network location | `ACCESS_FINE_LOCATION` |
| Camera Snapshot | Takes one JPEG from the rear camera | `CAMERA` |
| Mic Test | Records N seconds of audio | `RECORD_AUDIO` |
| Vibrate | Vibrates the phone for N ms | `VIBRATE` |
| Toast | Shows a Toast message on the phone | — |
| Open URL | Opens a URL in the phone's browser | — |
| Send SMS | Sends a text message | `SEND_SMS` |
| Place Call | Initiates a phone call | `CALL_PHONE` |

---

## Protocol

Communication uses **newline-delimited JSON** over a plain TCP socket.

### Phone → Desktop (on connect)

```json
{"type":"register","deviceInfo":{"manufacturer":"Samsung","model":"SM-G998U","androidVersion":"14","sdkInt":34,"device":"p3s","brand":"samsung"}}
```

### Desktop → Phone (command)

```json
{"action":"get_contacts"}
{"action":"toast","message":"Hello!"}
{"action":"send_sms","number":"+1234567890","message":"Test"}
```

### Phone → Desktop (response)

```json
{"type":"response","action":"get_contacts","status":"ok","data":{"contacts":[...],"count":42}}
{"type":"response","action":"get_contacts","status":"error","message":"Permission denied: READ_CONTACTS"}
```

---

## Project Structure

```
legionrat/
├── android/                      # Android Studio project
│   ├── app/
│   │   ├── build.gradle
│   │   └── src/main/
│   │       ├── AndroidManifest.xml
│   │       ├── java/com/legionrat/
│   │       │   ├── MainActivity.java       # Launcher + consent UI
│   │       │   ├── AdminService.java       # Foreground service
│   │       │   ├── ConnectionManager.java  # TCP client
│   │       │   └── CommandHandler.java     # Command dispatch
│   │       └── res/
│   │           ├── layout/activity_main.xml
│   │           ├── drawable/ic_notification.xml
│   │           └── values/ (strings, colors, styles)
│   ├── build.gradle
│   └── settings.gradle
├── desktop/                      # Desktop Java app
│   ├── src/
│   │   ├── LegionRatDesktop.java # Main entry + TCP server
│   │   ├── DeviceConnection.java # Per-phone connection handler
│   │   ├── MainFrame.java        # Main Swing window
│   │   └── DeviceTab.java        # Per-device tab with controls
│   ├── build.sh
│   └── run.sh
└── README.md
```

---

## Android Version Compatibility

| Item | Value |
|------|-------|
| `minSdk` | 26 (Android 8.0) |
| `targetSdk` | 34 (Android 14) |
| `compileSdk` | 34 |
| Foreground service types | `connectedDevice`, `location`, `specialUse` |
| POST_NOTIFICATIONS | Requested at runtime (Android 13+) |

All foreground service types are declared in the manifest with their corresponding permissions, per the Android 14 requirement that every foreground service must specify at least one type.

---

## Troubleshooting

**Phone doesn't connect:**
- Check both devices are on the same Wi-Fi.
- Verify the desktop IP entered on the phone matches the desktop's LAN IP.
- Check desktop firewall allows the port.
- Desktop terminal should show "Incoming connection from …"

**Permission errors on phone:**
- Go to Settings → Apps → LegionRat → Permissions and grant all.
- On Android 13+, the POST_NOTIFICATIONS permission must be granted or the foreground service notification won't appear.

**Camera snapshot fails:**
- Some devices restrict camera access from a foreground service. Try opening the phone's camera app briefly first.
- Camera2 API may behave differently across OEMs.

**Build errors (Android):**
- Ensure Android Studio is up to date.
- Gradle plugin version: 8.2.2, Gradle wrapper: 8.5.
- If you get SDK errors, install SDK Platform 34 via SDK Manager.

**Build errors (Desktop):**
- Requires JDK 17 or newer.
- The build script auto-downloads `json-20231013.jar` from Maven Central.

---

## Legal & Ethics

This tool is designed for **consent-based use on devices you own**. It intentionally:

- Does NOT auto-start or persist across reboots
- Does NOT hide its presence
- Does NOT use SMS, phone calls, or other covert triggers
- Does NOT bypass Android permission model
- Shows a persistent notification the entire time it runs

Misuse of this tool to monitor devices without the owner's knowledge or consent may violate local, state, national, or international law. Use responsibly.
