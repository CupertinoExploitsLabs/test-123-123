package com.example.gpuglitch;

import android.app.Activity;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.SeekBar;
import android.widget.TextView;

public class MainActivity extends Activity {

    private Button toggle;
    private TextView status;
    private TextView intensityLabel;
    private SeekBar seek;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        int pad = (int) (20 * getResources().getDisplayMetrics().density);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(pad, pad, pad, pad);
        root.setGravity(Gravity.CENTER_HORIZONTAL);
        root.setBackgroundColor(Color.BLACK);

        TextView title = new TextView(this);
        title.setText("GPU Failure Simulator");
        title.setTextColor(Color.WHITE);
        title.setTextSize(24);
        title.setGravity(Gravity.CENTER);
        root.addView(title);

        TextView hint = new TextView(this);
        hint.setText("Draws fake graphics-card artifacts over every app. "
                + "Touches pass straight through. Nothing on your device is modified. "
                + "Stop it here or from the notification.");
        hint.setTextColor(0xFFBBBBBB);
        hint.setPadding(0, pad / 2, 0, pad);
        root.addView(hint);

        status = new TextView(this);
        status.setTextColor(Color.WHITE);
        status.setTextSize(18);
        status.setPadding(0, 0, 0, pad / 2);
        root.addView(status);

        toggle = new Button(this);
        toggle.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (isRunning()) {
                    startService(new Intent(MainActivity.this, GlitchService.class)
                            .setAction(GlitchService.ACTION_STOP));
                    // service updates the pref; reflect immediately
                    getPrefs().edit().putBoolean(GlitchService.KEY_RUNNING, false).commit();
                } else {
                    startService(new Intent(MainActivity.this, GlitchService.class)
                            .setAction(GlitchService.ACTION_START)
                            .putExtra(GlitchService.EXTRA_INTENSITY, seek.getProgress() + 1));
                    getPrefs().edit().putBoolean(GlitchService.KEY_RUNNING, true).commit();
                }
                refresh();
            }
        });
        root.addView(toggle);

        intensityLabel = new TextView(this);
        intensityLabel.setTextColor(Color.WHITE);
        intensityLabel.setPadding(0, pad, 0, 0);
        root.addView(intensityLabel);

        seek = new SeekBar(this);
        seek.setMax(9); // 1..10
        seek.setProgress(getPrefs().getInt(GlitchService.KEY_INTENSITY, 5) - 1);
        seek.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar bar, int progress, boolean fromUser) {
                intensityLabel.setText("Intensity: " + (progress + 1) + " / 10");
                if (fromUser) {
                    getPrefs().edit().putInt(GlitchService.KEY_INTENSITY, progress + 1).commit();
                    if (isRunning()) {
                        startService(new Intent(MainActivity.this, GlitchService.class)
                                .setAction(GlitchService.ACTION_SET_INTENSITY)
                                .putExtra(GlitchService.EXTRA_INTENSITY, progress + 1));
                    }
                }
            }

            @Override
            public void onStartTrackingTouch(SeekBar bar) { }

            @Override
            public void onStopTrackingTouch(SeekBar bar) { }
        });
        root.addView(seek);

        setContentView(root);
        intensityLabel.setText("Intensity: " + (seek.getProgress() + 1) + " / 10");
    }

    @Override
    protected void onResume() {
        super.onResume();
        refresh();
    }

    private SharedPreferences getPrefs() {
        return getSharedPreferences(GlitchService.PREFS, MODE_PRIVATE);
    }

    private boolean isRunning() {
        return getPrefs().getBoolean(GlitchService.KEY_RUNNING, false);
    }

    private void refresh() {
        boolean on = isRunning();
        status.setText(on ? "Status: GPU \"failing\" everywhere" : "Status: GPU healthy");
        toggle.setText(on ? "Stop glitching" : "Start glitching");
    }
}
