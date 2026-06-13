package com.legionrat;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.Service;
import android.content.Intent;
import android.content.pm.ServiceInfo;
import android.os.Build;
import android.os.IBinder;
import android.util.Log;

import androidx.annotation.Nullable;
import androidx.core.app.NotificationCompat;

/**
 * Foreground service that keeps the TCP connection alive to the desktop
 * control panel.
 *
 * VISIBILITY: This service posts a persistent notification that clearly
 * identifies LegionRat as a remote admin service. It cannot be hidden
 * and it cannot be started secretly.
 *
 * LIFECYCLE: Only started by explicit user action in MainActivity.
 * Stopped by the STOP button or by swiping the notification away.
 */
public class AdminService extends Service {

    private static final String TAG = "LegionRat";
    private static final int NOTIF_ID = 1001;
    private static final String CHANNEL_ID = "legionrat_channel";

    private static volatile boolean running = false;
    private ConnectionManager connectionManager;

    /* ------ static query ------ */

    public static boolean isRunning() {
        return running;
    }

    /* ------ Service lifecycle ------ */

    @Override
    public void onCreate() {
        super.onCreate();
        createNotificationChannel();
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        if (intent == null) {
            stopSelf();
            return START_NOT_STICKY;
        }

        String host = intent.getStringExtra("host");
        int port = intent.getIntExtra("port", 7070);

        // Android 14+ requires the foreground service type in startForeground()
        Notification notification = buildNotification("Connected to " + host + ":" + port);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_CAKE) {
            startForeground(NOTIF_ID, notification,
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_CONNECTED_DEVICE
                    | ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION
                    | ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE);
        } else {
            startForeground(NOTIF_ID, notification);
        }

        running = true;

        // Start connection manager on a background thread
        if (connectionManager != null) {
            connectionManager.shutdown();
        }
        connectionManager = new ConnectionManager(this, host, port);
        new Thread(connectionManager, "LegionRat-Conn").start();

        Log.i(TAG, "Service started – connecting to " + host + ":" + port);
        return START_NOT_STICKY;   // Do NOT auto-restart if killed
    }

    @Override
    public void onDestroy() {
        running = false;
        if (connectionManager != null) {
            connectionManager.shutdown();
            connectionManager = null;
        }
        Log.i(TAG, "Service destroyed");
        super.onDestroy();
    }

    @Nullable
    @Override
    public IBinder onBind(Intent intent) {
        return null;   // Not bindable
    }

    /* ------ Notification helpers ------ */

    private void createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel channel = new NotificationChannel(
                    CHANNEL_ID,
                    "LegionRat Remote Admin",
                    NotificationManager.IMPORTANCE_HIGH);
            channel.setDescription("Visible indicator that LegionRat remote admin is active");
            channel.setShowBadge(true);
            getSystemService(NotificationManager.class).createNotificationChannel(channel);
        }
    }

    Notification buildNotification(String text) {
        return new NotificationCompat.Builder(this, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_notification)
                .setContentTitle("LegionRat Active")
                .setContentText(text)
                .setOngoing(true)
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setCategory(NotificationCompat.CATEGORY_SERVICE)
                .build();
    }

    void updateNotification(String text) {
        Notification notification = buildNotification(text);
        NotificationManager nm = getSystemService(NotificationManager.class);
        nm.notify(NOTIF_ID, notification);
    }
}
