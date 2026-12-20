package com.example.gpuglitch;

import android.app.Notification;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.PixelFormat;
import android.os.IBinder;
import android.view.WindowManager;

/**
 * Keeps a click-through glitch overlay on top of every screen
 * until the user stops it (button in the app, or the notification action).
 */
public class GlitchService extends Service {

    public static final String ACTION_START = "com.example.gpuglitch.START";
    public static final String ACTION_STOP = "com.example.gpuglitch.STOP";
    public static final String ACTION_SET_INTENSITY = "com.example.gpuglitch.INTENSITY";
    public static final String EXTRA_INTENSITY = "intensity";

    static final String PREFS = "glitch";
    static final String KEY_RUNNING = "running";
    static final String KEY_INTENSITY = "intensity";

    private static final int NOTIF_ID = 1;

    private WindowManager windowManager;
    private GlitchView glitchView;

    @Override
    public void onCreate() {
        super.onCreate();
        windowManager = (WindowManager) getSystemService(Context.WINDOW_SERVICE);
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        String action = intent != null ? intent.getAction() : ACTION_START;

        if (ACTION_STOP.equals(action)) {
            shutDown();
            return START_NOT_STICKY;
        }

        SharedPreferences prefs = getSharedPreferences(PREFS, MODE_PRIVATE);
        int intensity = prefs.getInt(KEY_INTENSITY, 5);
        if (intent != null && intent.hasExtra(EXTRA_INTENSITY)) {
            intensity = intent.getIntExtra(EXTRA_INTENSITY, intensity);
            prefs.edit().putInt(KEY_INTENSITY, intensity).commit();
        }

        if (glitchView == null) {
            addOverlay();
            prefs.edit().putBoolean(KEY_RUNNING, true).commit();
            startForeground(NOTIF_ID, buildNotification());
        }
        glitchView.setIntensity(intensity);
        return START_STICKY;
    }

    private void addOverlay() {
        glitchView = new GlitchView(this);

        WindowManager.LayoutParams lp = new WindowManager.LayoutParams(
                WindowManager.LayoutParams.MATCH_PARENT,
                WindowManager.LayoutParams.MATCH_PARENT,
                // Draws above everything, including the status bar; ignores touches.
                WindowManager.LayoutParams.TYPE_SYSTEM_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
                        | WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
                        | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN
                        | WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
                PixelFormat.TRANSLUCENT);

        windowManager.addView(glitchView, lp);
        glitchView.start();
    }

    private Notification buildNotification() {
        Intent stop = new Intent(this, GlitchService.class).setAction(ACTION_STOP);
        PendingIntent stopPi = PendingIntent.getService(this, 0, stop, PendingIntent.FLAG_UPDATE_CURRENT);

        Intent open = new Intent(this, MainActivity.class);
        PendingIntent openPi = PendingIntent.getActivity(this, 0, open, PendingIntent.FLAG_UPDATE_CURRENT);

        return new Notification.Builder(this)
                .setSmallIcon(android.R.drawable.ic_dialog_alert)
                .setContentTitle("GPU failure simulation running")
                .setContentText("Tap to open, or use Stop")
                .setContentIntent(openPi)
                .addAction(android.R.drawable.ic_menu_close_clear_cancel, "Stop", stopPi)
                .setOngoing(true)
                .build();
    }

    private void removeOverlay() {
        if (glitchView != null) {
            glitchView.stop();
            try {
                windowManager.removeView(glitchView);
            } catch (IllegalArgumentException ignored) {
                // view was already gone
            }
            glitchView = null;
        }
    }

    private void shutDown() {
        removeOverlay();
        getSharedPreferences(PREFS, MODE_PRIVATE).edit().putBoolean(KEY_RUNNING, false).commit();
        stopForeground(true);
        stopSelf();
    }

    @Override
    public void onDestroy() {
        removeOverlay();
        getSharedPreferences(PREFS, MODE_PRIVATE).edit().putBoolean(KEY_RUNNING, false).commit();
        super.onDestroy();
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }
}
