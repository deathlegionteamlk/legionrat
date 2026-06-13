import javax.swing.*;
import java.awt.*;
import java.io.*;
import java.net.*;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * LegionRat Desktop Control Panel.
 *
 * Listens on a TCP port for incoming Android connections.
 * Each connected phone gets its own DeviceConnection and a tab in the UI.
 *
 * "Old school admin dashboard" style: dark background, monospace font,
 * neon accent colors, simple tables and text areas.
 */
public class LegionRatDesktop {

    private static final int DEFAULT_PORT = 7070;

    public static void main(String[] args) {
        int port = DEFAULT_PORT;
        if (args.length > 0) {
            try { port = Integer.parseInt(args[0]); } catch (NumberFormatException ignored) {}
        }
        new LegionRatDesktop(port).run();
    }

    /* ================================================================ */

    private final int port;
    private final Map<String, DeviceConnection> devices = new ConcurrentHashMap<>();
    private final AtomicBoolean running = new AtomicBoolean(true);
    private MainFrame mainFrame;

    public LegionRatDesktop(int port) {
        this.port = port;
    }

    public void run() {
        SwingUtilities.invokeLater(() -> {
            mainFrame = new MainFrame(this, port);
            mainFrame.setVisible(true);
        });

        // Accept connections in a background thread
        Thread acceptThread = new Thread(this::acceptLoop, "LegionRat-Accept");
        acceptThread.setDaemon(true);
        acceptThread.start();
    }

    private void acceptLoop() {
        try (ServerSocket server = new ServerSocket(port)) {
            log("Listening on port " + port + " …");
            while (running.get()) {
                Socket sock = server.accept();
                log("Incoming connection from " + sock.getRemoteSocketAddress());
                DeviceConnection dc = new DeviceConnection(sock, this);
                new Thread(dc, "Device-" + sock.getPort()).start();
            }
        } catch (IOException e) {
            log("Server error: " + e.getMessage());
        }
    }

    /* ------ called by DeviceConnection when register message arrives ------ */

    void onDeviceRegistered(DeviceConnection dc) {
        devices.put(dc.getDeviceId(), dc);
        SwingUtilities.invokeLater(() -> {
            if (mainFrame != null) mainFrame.addDeviceTab(dc);
        });
    }

    void onDeviceDisconnected(DeviceConnection dc) {
        devices.remove(dc.getDeviceId());
        SwingUtilities.invokeLater(() -> {
            if (mainFrame != null) mainFrame.removeDeviceTab(dc);
        });
    }

    /* ------ logging ------ */

    void log(String msg) {
        if (mainFrame != null) {
            SwingUtilities.invokeLater(() -> mainFrame.appendLog(msg));
        } else {
            System.out.println(msg);
        }
    }

    boolean isRunning() { return running.get(); }
}
