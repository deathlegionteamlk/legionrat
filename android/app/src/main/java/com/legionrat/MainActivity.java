package com.legionrat;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;

import java.net.Inet4Address;
import java.net.InetAddress;
import java.net.NetworkInterface;
import java.util.ArrayList;
import java.util.Enumeration;
import java.util.List;

/**
 * Main entry point for LegionRat.
 *
 * CONSENT DESIGN: This activity is the launcher and the ONLY way to start
 * the admin service. There is no broadcast receiver, no SMS trigger, and no
 * auto-start on boot. The user must explicitly tap "START" every time.
 *
 * The activity clearly shows:
 *  - The phone's local IP and the port it will connect to
 *  - The current service status (running / stopped)
 *  - A big red STOP button that kills the service immediately
 */
public class MainActivity extends AppCompatActivity {

    /* All runtime permissions this app may need */
    private static final String[] PERMISSIONS = {
            Manifest.permission.READ_CONTACTS,
            Manifest.permission.READ_CALL_LOG,
            Manifest.permission.READ_SMS,
            Manifest.permission.SEND_SMS,
            Manifest.permission.CALL_PHONE,
            Manifest.permission.READ_PHONE_STATE,
            Manifest.permission.ACCESS_FINE_LOCATION,
            Manifest.permission.ACCESS_COARSE_LOCATION,
            Manifest.permission.CAMERA,
            Manifest.permission.RECORD_AUDIO,
            Manifest.permission.POST_NOTIFICATIONS
    };

    private static final int PERM_REQUEST = 1001;

    private EditText etHost, etPort;
    private Button btnStart, btnStop;
    private TextView tvStatus, tvLocalIp;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        etHost    = findViewById(R.id.et_host);
        etPort    = findViewById(R.id.et_port);
        btnStart  = findViewById(R.id.btn_start);
        btnStop   = findViewById(R.id.btn_stop);
        tvStatus  = findViewById(R.id.tv_status);
        tvLocalIp = findViewById(R.id.tv_local_ip);

        // Defaults
        etPort.setText("7070");

        // Show this phone's IP so the user knows what to enter on the desktop
        tvLocalIp.setText("This phone IP: " + getLocalIpAddress());

        btnStart.setOnClickListener(v -> attemptStart());
        btnStop.setOnClickListener(v -> stopAdminService());

        // Initial UI state
        refreshStatus();
    }

    @Override
    protected void onResume() {
        super.onResume();
        refreshStatus();
    }

    /* ------------------------------------------------------------------ */
    /*  START / STOP                                                       */
    /* ------------------------------------------------------------------ */

    private void attemptStart() {
        // 1. Grant all runtime permissions first
        List<String> needed = ungrantedPermissions();
        if (!needed.isEmpty()) {
            ActivityCompat.requestPermissions(this,
                    needed.toArray(new String[0]), PERM_REQUEST);
            return;
        }

        // 2. Validate host / port
        String host = etHost.getText().toString().trim();
        String portStr = etPort.getText().toString().trim();
        if (TextUtils.isEmpty(host)) {
            etHost.setError("Enter desktop IP");
            return;
        }
        int port;
        try {
            port = Integer.parseInt(portStr);
        } catch (NumberFormatException e) {
            etPort.setError("Invalid port");
            return;
        }

        // 3. Show explicit consent dialog
        new AlertDialog.Builder(this)
                .setTitle("Start Remote Admin?")
                .setMessage(
                    "LegionRat will connect to " + host + ":" + port + "\n\n" +
                    "A visible notification will appear.\n" +
                    "You can stop the service at any time with the STOP button.")
                .setPositiveButton("Start", (d, w) -> launchService(host, port))
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void launchService(String host, int port) {
        Intent intent = new Intent(this, AdminService.class);
        intent.putExtra("host", host);
        intent.putExtra("port", port);

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            startForegroundService(intent);
        } else {
            startService(intent);
        }
        refreshStatus();
        Toast.makeText(this, "LegionRat service started", Toast.LENGTH_SHORT).show();
    }

    private void stopAdminService() {
        Intent intent = new Intent(this, AdminService.class);
        stopService(intent);
        refreshStatus();
        Toast.makeText(this, "LegionRat service stopped", Toast.LENGTH_SHORT).show();
    }

    private void refreshStatus() {
        boolean running = AdminService.isRunning();
        tvStatus.setText(running ? "STATUS: RUNNING" : "STATUS: STOPPED");
        tvStatus.setTextColor(ContextCompat.getColor(this,
                running ? android.R.color.holo_green_dark : android.R.color.holo_red_dark));
        btnStart.setEnabled(!running);
        btnStop.setEnabled(running);
    }

    /* ------------------------------------------------------------------ */
    /*  PERMISSIONS                                                        */
    /* ------------------------------------------------------------------ */

    private List<String> ungrantedPermissions() {
        List<String> needed = new ArrayList<>();
        for (String p : PERMISSIONS) {
            if (ContextCompat.checkSelfPermission(this, p)
                    != PackageManager.PERMISSION_GRANTED) {
                needed.add(p);
            }
        }
        return needed;
    }

    @Override
    public void onRequestPermissionsResult(int requestCode,
                                           String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == PERM_REQUEST) {
            // Re-attempt start if all granted
            boolean allGranted = true;
            for (int r : grantResults) {
                if (r != PackageManager.PERMISSION_GRANTED) allGranted = false;
            }
            if (allGranted) {
                attemptStart();
            } else {
                Toast.makeText(this,
                    "Some permissions denied — features may not work",
                    Toast.LENGTH_LONG).show();
            }
        }
    }

    /* ------------------------------------------------------------------ */
    /*  HELPERS                                                            */
    /* ------------------------------------------------------------------ */

    private static String getLocalIpAddress() {
        try {
            for (Enumeration<NetworkInterface> en =
                 NetworkInterface.getNetworkInterfaces(); en.hasMoreElements();) {
                NetworkInterface ni = en.nextElement();
                for (Enumeration<InetAddress> ia =
                     ni.getInetAddresses(); ia.hasMoreElements();) {
                    InetAddress addr = ia.nextElement();
                    if (!addr.isLoopbackAddress() && addr instanceof Inet4Address) {
                        return addr.getHostAddress();
                    }
                }
            }
        } catch (Exception ignored) {}
        return "unknown";
    }
}
