package com.example.gpuglitch;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.os.Handler;
import android.view.View;

import java.util.Random;

/**
 * Full-screen, touch-transparent view that fakes GPU artifacts:
 * tearing bands, corrupted texture tiles, scanline noise,
 * vertical stripes, and brief color flicker.
 */
public class GlitchView extends View {

    private final Random rnd = new Random();
    private final Paint paint = new Paint();
    private final Handler handler = new Handler();

    /** 1..10 */
    private int intensity = 5;
    private boolean running = false;

    private int burstFramesLeft = 0;
    private int flickerColor = 0;
    private int flickerFramesLeft = 0;

    private final Runnable tick = new Runnable() {
        @Override
        public void run() {
            if (!running) return;
            step();
            invalidate();
            // ~30 fps while bursting, slower while idle
            handler.postDelayed(this, burstFramesLeft > 0 ? 33 : 120);
        }
    };

    public GlitchView(Context context) {
        super(context);
        paint.setStyle(Paint.Style.FILL);
        paint.setAntiAlias(false);
    }

    public void setIntensity(int value) {
        intensity = Math.max(1, Math.min(10, value));
    }

    public void start() {
        if (running) return;
        running = true;
        handler.post(tick);
    }

    public void stop() {
        running = false;
        handler.removeCallbacks(tick);
    }

    private void step() {
        if (burstFramesLeft > 0) {
            burstFramesLeft--;
        } else if (rnd.nextInt(100) < 8 + intensity * 6) {
            burstFramesLeft = 3 + rnd.nextInt(6 + intensity);
        }

        if (flickerFramesLeft > 0) {
            flickerFramesLeft--;
        } else if (burstFramesLeft > 0 && rnd.nextInt(100) < intensity * 2) {
            int[] tints = {0x5500FF00, 0x55FF00FF, 0x5500FFFF, 0x55000000, 0x55FFFFFF};
            flickerColor = tints[rnd.nextInt(tints.length)];
            flickerFramesLeft = 1 + rnd.nextInt(3);
        }
    }

    @Override
    protected void onDraw(Canvas canvas) {
        if (burstFramesLeft <= 0 && flickerFramesLeft <= 0) return;

        final int w = getWidth();
        final int h = getHeight();
        if (w == 0 || h == 0) return;

        if (flickerFramesLeft > 0) {
            canvas.drawColor(flickerColor);
        }

        if (burstFramesLeft <= 0) return;

        // Tearing bands: wide horizontal strips with a color shift
        int bands = 1 + rnd.nextInt(2 + intensity);
        for (int i = 0; i < bands; i++) {
            int bh = 4 + rnd.nextInt(10 + intensity * 6);
            int y = rnd.nextInt(h);
            int shift = rnd.nextInt(w / 6 + 1) - w / 12;
            paint.setColor(randomGlitchColor(0x66 + rnd.nextInt(0x55)));
            canvas.drawRect(Math.max(0, shift), y, w, y + bh, paint);
            paint.setColor(randomGlitchColor(0x44));
            canvas.drawRect(0, y + bh / 2, Math.max(0, shift), y + bh, paint);
        }

        // Corrupted texture tiles: blocky squares
        int tiles = intensity * 3 + rnd.nextInt(intensity * 4 + 1);
        int base = Math.max(16, w / 24);
        for (int i = 0; i < tiles; i++) {
            int size = base * (1 + rnd.nextInt(4));
            int x = (rnd.nextInt(Math.max(1, w / base))) * base;
            int y = (rnd.nextInt(Math.max(1, h / base))) * base;
            paint.setColor(randomGlitchColor(0x88 + rnd.nextInt(0x77)));
            canvas.drawRect(x, y, x + size, y + size, paint);
            // checker artifact inside some tiles
            if (rnd.nextInt(3) == 0) {
                paint.setColor(Color.argb(0xCC, 0, 0, 0));
                int half = size / 2;
                canvas.drawRect(x, y, x + half, y + half, paint);
                canvas.drawRect(x + half, y + half, x + size, y + size, paint);
            }
        }

        // Vertical stripe garbage (bad vertex/memory look)
        if (rnd.nextInt(100) < 20 + intensity * 5) {
            int stripes = 2 + rnd.nextInt(intensity + 3);
            for (int i = 0; i < stripes; i++) {
                int sx = rnd.nextInt(w);
                int sw = 2 + rnd.nextInt(10);
                paint.setColor(randomGlitchColor(0x77));
                canvas.drawRect(sx, 0, sx + sw, h, paint);
            }
        }

        // Scanline noise across the whole screen
        if (rnd.nextInt(100) < 30 + intensity * 4) {
            paint.setColor(Color.argb(0x33, 0, 0, 0));
            for (int y = 0; y < h; y += 4) {
                canvas.drawRect(0, y, w, y + 1, paint);
            }
        }

        // Pixel confetti
        int specks = intensity * 40;
        for (int i = 0; i < specks; i++) {
            int px = rnd.nextInt(w);
            int py = rnd.nextInt(h);
            paint.setColor(randomGlitchColor(0xFF));
            canvas.drawRect(px, py, px + 3, py + 3, paint);
        }
    }

    private int randomGlitchColor(int alpha) {
        // Saturated, GPU-artifact-looking palette
        int[] palette = {
                0xFF00FF, 0x00FFFF, 0xFFFF00, 0x00FF00,
                0xFF0000, 0x0000FF, 0xFFFFFF, 0x000000
        };
        int c = palette[rnd.nextInt(palette.length)];
        return Color.argb(alpha & 0xFF, Color.red(c), Color.green(c), Color.blue(c));
    }
}
