package com.tidalhoster.app;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Intent;
import android.os.Build;
import android.os.IBinder;
import androidx.core.app.NotificationCompat;

public class NodeService extends Service {
    public static final String ACTION_START = "com.tidalhoster.START";
    public static final String ACTION_STOP = "com.tidalhoster.STOP";
    public static final String CHANNEL_ID = "tidal_hoster_channel";
    public static final int SERVER_PORT = 8080;
    public static volatile boolean isRunning = false;

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        String action = intent != null ? intent.getAction() : ACTION_START;
        if (ACTION_STOP.equals(action)) {
            LogManager.add("INFO", "Stop requested by user");
            isRunning = false;
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                stopForeground(STOP_FOREGROUND_REMOVE);
            } else {
                stopForeground(true);
            }
            stopSelf();
            return START_NOT_STICKY;
        }

        startForegroundNotification();
        if (!isRunning) {
            isRunning = true;
            LogManager.add("SUCCESS", "NodeService started on http://127.0.0.1:" + SERVER_PORT);
        }
        return START_STICKY;
    }

    private void startForegroundNotification() {
        NotificationManager nm = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel channel = new NotificationChannel(
                    CHANNEL_ID, "Tidal Hoster Server", NotificationManager.IMPORTANCE_LOW
            );
            nm.createNotificationChannel(channel);
        }

        Intent stopIntent = new Intent(this, NodeService.class);
        stopIntent.setAction(ACTION_STOP);
        PendingIntent stopPending = PendingIntent.getService(
                this, 0, stopIntent, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );

        Notification notification = new NotificationCompat.Builder(this, CHANNEL_ID)
                .setContentTitle("Tidal Hoster is running")
                .setContentText("Listening on http://127.0.0.1:" + SERVER_PORT)
                .setSmallIcon(android.R.drawable.ic_media_play)
                .setOngoing(true)
                .addAction(android.R.drawable.ic_menu_close_clear_cancel, "Stop Server", stopPending)
                .build();

        startForeground(1001, notification);
    }

    @Override
    public void onDestroy() {
        isRunning = false;
        LogManager.add("INFO", "NodeService destroyed");
        super.onDestroy();
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }
}
