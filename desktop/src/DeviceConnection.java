import org.json.JSONObject;

import javax.swing.*;
import java.io.*;
import java.net.Socket;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Represents a single connected Android device.
 *
 * Handles the TCP socket, reads newline-delimited JSON, and dispatches
 * commands. The phone sends a "register" message on connect; after that
 * the desktop sends commands and receives responses.
 */
public class DeviceConnection implements Runnable {

    private final Socket socket;
    private final LegionRatDesktop server;
    private final AtomicBoolean alive = new AtomicBoolean(true);

    private String deviceId;
    private String deviceLabel;
    private JSONObject deviceInfo;

    private PrintWriter out;
    private BufferedReader in;

    /* Callback for tab updates */
    private DeviceTab tab;

    public DeviceConnection(Socket socket, LegionRatDesktop server) {
        this.socket = socket;
        this.server = server;
    }

    @Override
    public void run() {
        try {
            socket.setTcpNoDelay(true);
            out = new PrintWriter(new OutputStreamWriter(socket.getOutputStream(), "UTF-8"), true);
            in  = new BufferedReader(new InputStreamReader(socket.getInputStream(), "UTF-8"));

            String line;
            while (alive.get() && (line = in.readLine()) != null) {
                if (line.trim().isEmpty()) continue;
                try {
                    JSONObject msg = new JSONObject(line);
                    handleMessage(msg);
                } catch (Exception e) {
                    server.log("Parse error from device: " + e.getMessage());
                }
            }
        } catch (IOException e) {
            // disconnected
        } finally {
            close();
            server.onDeviceDisconnected(this);
            server.log("Device disconnected: " + getDeviceLabel());
        }
    }

    /* ------------------------------------------------------------------ */
    /*  INCOMING MESSAGE HANDLING                                          */
    /* ------------------------------------------------------------------ */

    private void handleMessage(JSONObject msg) {
        String type = msg.optString("type", "");

        switch (type) {
            case "register":
                deviceInfo = msg.optJSONObject("deviceInfo");
                if (deviceInfo != null) {
                    deviceId = deviceInfo.optString("device", "unknown-" + System.currentTimeMillis());
                    deviceLabel = deviceInfo.optString("manufacturer", "?") + " " +
                                  deviceInfo.optString("model", "?");
                } else {
                    deviceId = "unknown-" + System.currentTimeMillis();
                    deviceLabel = "Unknown Device";
                }
                server.log("Registered: " + deviceLabel);
                server.onDeviceRegistered(this);
                break;

            case "response":
                if (tab != null) {
                    SwingUtilities.invokeLater(() -> tab.onResponse(msg));
                }
                break;

            default:
                server.log("Unknown message type: " + type);
        }
    }

    /* ------------------------------------------------------------------ */
    /*  SEND COMMAND TO PHONE                                              */
    /* ------------------------------------------------------------------ */

    void sendCommand(JSONObject cmd) {
        if (out != null) {
            out.println(cmd.toString());
            out.flush();
        }
    }

    void sendAction(String action) {
        JSONObject cmd = new JSONObject();
        cmd.put("action", action);
        sendCommand(cmd);
    }

    void sendAction(String action, String key1, Object val1) {
        JSONObject cmd = new JSONObject();
        cmd.put("action", action);
        cmd.put(key1, val1);
        sendCommand(cmd);
    }

    void sendAction(String action, String k1, Object v1, String k2, Object v2) {
        JSONObject cmd = new JSONObject();
        cmd.put("action", action);
        cmd.put(k1, v1);
        cmd.put(k2, v2);
        sendCommand(cmd);
    }

    /* ------------------------------------------------------------------ */
    /*  GETTERS / SETTERS                                                  */
    /* ------------------------------------------------------------------ */

    String getDeviceId()   { return deviceId != null ? deviceId : "pending"; }
    String getDeviceLabel(){ return deviceLabel != null ? deviceLabel : "Connecting…"; }
    JSONObject getDeviceInfo() { return deviceInfo; }
    void setTab(DeviceTab tab) { this.tab = tab; }

    /* ------------------------------------------------------------------ */
    /*  CLEANUP                                                            */
    /* ------------------------------------------------------------------ */

    void close() {
        alive.set(false);
        try { if (out != null) out.close(); } catch (Exception ignored) {}
        try { if (in != null) in.close(); } catch (Exception ignored) {}
        try { socket.close(); } catch (Exception ignored) {}
    }
}
