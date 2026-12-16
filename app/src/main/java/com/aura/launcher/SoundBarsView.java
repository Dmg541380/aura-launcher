package com.aura.launcher;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Shader;
import android.media.audiofx.Visualizer;
import android.view.View;

/**
 * Barra de sonido tipo ecualizador. Si tiene permiso de micrófono usa el audio real del teléfono
 * (Visualizer); si no, anima unas barras que siguen el ritmo de forma simulada.
 */
public class SoundBarsView extends View {
    static final int N = 28;
    private final Paint bar = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final float[] val = new float[N];
    private final float[] target = new float[N];
    private boolean playing, running, wantReal;
    private float t;
    private int tint = 0xFF5CF2B0, top = 0xFFF4F6FA;
    private Visualizer vis;
    private long lastReal;

    public SoundBarsView(Context c) {
        super(c);
    }

    private float dp(float v) {
        return v * getResources().getDisplayMetrics().density;
    }

    public void setTint(int c) {
        if (c == tint) return;
        tint = c;
        bar.setShader(null);
        invalidate();
    }

    public void setTopColor(int c) {
        top = c;
        invalidate();
    }

    public void setPlaying(boolean p) {
        playing = p;
        syncVisualizer();
        invalidate();
    }

    public void setRunning(boolean r) {
        running = r;
        syncVisualizer();
        if (r) postInvalidateOnAnimation();
    }

    public void setUseReal(boolean real) {
        wantReal = real;
        syncVisualizer();
    }

    private void syncVisualizer() {
        boolean need = wantReal && playing && running;
        if (need && vis == null) {
            try {
                vis = new Visualizer(0);
                vis.setEnabled(false);
                int[] range = Visualizer.getCaptureSizeRange();
                vis.setCaptureSize(Math.max(range[0], Math.min(range[1], 512)));
                vis.setDataCaptureListener(new Visualizer.OnDataCaptureListener() {
                    @Override
                    public void onWaveFormDataCapture(Visualizer v, byte[] w, int rate) {
                    }

                    @Override
                    public void onFftDataCapture(Visualizer v, byte[] fft, int rate) {
                        onFft(fft);
                    }
                }, Visualizer.getMaxCaptureRate(), false, true);
                vis.setEnabled(true);
            } catch (Throwable e) {
                vis = null;
            }
        } else if (!need && vis != null) {
            try {
                vis.setEnabled(false);
                vis.release();
            } catch (Throwable ignored) {
            }
            vis = null;
        }
    }

    private void onFft(byte[] fft) {
        int n = fft.length / 2;
        boolean any = false;
        for (int i = 0; i < N; i++) {
            int a = (int) Math.max(1, Math.pow(n, i / (float) N));
            int b = (int) Math.max(a + 1, Math.pow(n, (i + 1) / (float) N));
            double sum = 0;
            for (int k = a; k < b && k < n; k++) {
                double re = fft[2 * k], im = fft[2 * k + 1];
                sum += Math.hypot(re, im);
            }
            double mag = sum / Math.max(1, b - a);
            float lv = (float) Math.min(1.0, Math.log10(mag + 1) / 2.0);
            if (lv > 0.02f) any = true;
            target[i] = lv;
        }
        if (any) lastReal = System.currentTimeMillis();
    }

    @Override
    protected void onDraw(Canvas c) {
        float w = getWidth(), h = getHeight();
        bar.setShader(new LinearGradient(0, h, 0, 0, tint, top, Shader.TileMode.CLAMP));
        boolean real = vis != null && System.currentTimeMillis() - lastReal < 1500;
        for (int i = 0; i < N; i++) {
            float tg;
            if (!playing) tg = 0.06f;
            else if (real) tg = target[i];
            else {
                float k = i / (float) N;
                double beat = Math.pow(Math.abs(Math.sin(t * 3.1)), 6) * (1 - k) * 0.5;
                tg = (float) (0.18 + 0.5 * Math.abs(Math.sin(t * (1.7 + k * 2.3) + i * 0.9))
                        * (0.55 + 0.45 * Math.sin(t * 0.7 + i)) + beat);
                tg = Math.min(1f, tg * (1.05f - k * 0.35f));
            }
            val[i] += (tg - val[i]) * (tg > val[i] ? 0.45f : 0.12f);
        }
        boolean moving = false;
        for (float v : val) if (v > 0.08f) moving = true;
        float gap = dp(3);
        float bw = (w - gap * (N - 1)) / N;
        for (int i = 0; i < N; i++) {
            float bh = Math.max(bw, h * val[i]);
            float x = i * (bw + gap);
            c.drawRoundRect(x, h - bh, x + bw, h, bw / 2, bw / 2, bar);
        }
        t += 0.016f;
        if (running && (playing || moving)) postInvalidateOnAnimation();
    }
}
