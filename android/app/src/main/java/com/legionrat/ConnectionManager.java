package com.legionrat;

import android.util.Log;

import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.PrintWriter;
import java.net.Socket;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Manages the TCP connection from the phone to the desktop control panel.
 *
 * Protocol: Newline-delimited JSON.
 * - On connect, the phone sends a "register" message with device info.
 * - The desktop sends command objects; the phone responds with result objects.
 * - If the connection drops, we retry every 5 seconds until shutdown().
 */
public class ConnectionManager implements Runnable {

    private static final String TAG = "LegionRat-Conn";
    private static final int RECONNECT_DELAY_MS = 5000;

    private final AdminService service;
    private final String host;
    private final int port;
    private final AtomicBoolean alive = new AtomicBoolean(true);

    private Socket socket;
    private PrintWriter out;
    private CommandHandler handler;

    public ConnectionManager(AdminService service, String host, int port) {
        this.service = service;
        this.host = host;
        this.port = port;
        this.handler = new CommandHandler(service);
    }

    @Override
    public void run() {
        while (alive.get()) {
            try {
                connect();
                listen();
            } catch (Exception e) {
                Log.w(TAG, "Connection error: " + e.getMessage());
            } finally {
                closeQuietly();
            }

            if (alive.get()) {
                service.updateNotification("Reconnecting…");
                try { Thread.sleep(RECONNECT_DELAY_MS); } catch (InterruptedException ignored) {}
            }
        }
        service.updateNotification("Stopped");
    }

    /* ------ Connect & register ------ */

    private void connect() throws Exception {
        Log.i(TAG, "Connecting to " + host + ":" + port);
        socket = new Socket(host, port);
        socket.setSoTimeout(0);  // blocking read, no timeout
        socket.setTcpNoDelay(true);

        out = new PrintWriter(new OutputStreamWriter(socket.getOutputStream(), "UTF-8"), true);

        // Send registration with device info
        JSONObject reg = new JSONObject();
        reg.put("type", "register");
        reg.put("deviceInfo", handler.getDeviceInfo());
        send(reg);

        service.updateNotification("Connected to " + host + ":" + port);
        Log.i(TAG, "Connected and registered");
    }

    /* ------ Listen for commands ------ */

    private void listen() throws Exception {
        BufferedReader reader = new BufferedReader(
                new InputStreamReader(socket.getInputStream(), "UTF-8"));

        String line;
        while (alive.get() && (line = reader.readLine()) != null) {
            if (line.trim().isEmpty()) continue;
            try {
                JSONObject cmd = new JSONObject(line);
                JSONObject response = handler.handle(cmd);
                send(response);
            } catch (Exception e) {
                Log.e(TAG, "Error handling command: " + e.getMessage());
                try {
                    JSONObject err = new JSONObject();
                    err.put("type", "response");
                    err.put("status", "error");
                    err.put("message", e.getMessage());
                    send(err);
                } catch (Exception ignored) {}
            }
        }
    }

    /* ------ Send a JSON message ------ */

    void send(JSONObject msg) {
        if (out != null) {
            out.println(msg.toString());
            out.flush();
        }
    }

    /* ------ Cleanup ------ */

    void shutdown() {
        alive.set(false);
        closeQuietly();
    }

    private void closeQuietly() {
        try { if (out != null) out.close(); } catch (Exception ignored) {}
        try { if (socket != null) socket.close(); } catch (Exception ignored) {}
        out = null;
        socket = null;
    }
}
