package com.aura.launcher;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Shader;
import android.view.View;

/**
 * Animaciones de carga.
 * ORBIT: tres lunas que orbitan un núcleo que respira (inicio de Aura).
 * SKELETON: filas de íconos fantasma con un brillo que pasa (mientras cargan las apps).
 */
public class LoaderView extends View {
    static final int ORBIT = 0, SKELETON = 1;
    private final int mode;
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint ring = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint sheen = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF r = new RectF();
    private final Matrix m = new Matrix();
    private LinearGradient sheenShader;
    private final long t0 = System.currentTimeMillis();
    private static final int[] MOONS = {0xFF5CF2B0, 0xFF7AA2FF, 0xFFFF6FA8};

    public LoaderView(Context c, int mode) {
        super(c);
        this.mode = mode;
        ring.setStyle(Paint.Style.STROKE);
    }

    private float dp(float v) {
        return v * getResources().getDisplayMetrics().density;
    }

    @Override
    protected void onSizeChanged(int w, int h, int ow, int oh) {
        sheenShader = new LinearGradient(0, 0, w * 0.35f, 0, new int[]{0x00FFFFFF, 0x26FFFFFF, 0x00FFFFFF}, null,
                Shader.TileMode.CLAMP);
    }

    @Override
    protected void onDraw(Canvas c) {
        if (getVisibility() != VISIBLE || getAlpha() <= 0f) return;
        float t = (System.currentTimeMillis() - t0) / 1000f;
        if (mode == ORBIT) drawOrbit(c, t);
        else drawSkeleton(c, t);
        postInvalidateOnAnimation();
    }

    private void drawOrbit(Canvas c, float t) {
        float cx = getWidth() / 2f, cy = getHeight() / 2f;
        float R = Math.min(getWidth(), getHeight()) * 0.36f;
        ring.setStrokeWidth(dp(1));
        ring.setColor(0x26FFFFFF);
        r.set(cx - R, cy - R * 0.42f, cx + R, cy + R * 0.42f);
        c.save();
        c.rotate(-18, cx, cy);
        c.drawOval(r, ring);
        c.restore();
        // núcleo que respira
        float br = 1 + 0.12f * (float) Math.sin(t * 3);
        p.setColor(0x335CF2B0);
        c.drawCircle(cx, cy, R * 0.42f * br, p);
        p.setColor(0x665CF2B0);
        c.drawCircle(cx, cy, R * 0.28f * br, p);
        p.setColor(0xFFF4F6FA);
        c.drawCircle(cx, cy, R * 0.16f * br, p);
        // lunas con estela
        for (int i = 0; i < 3; i++) {
            double base = t * 2.4 + i * 2.094;
            for (int k = 7; k >= 0; k--) {
                double a = base - k * 0.09;
                float x = (float) Math.cos(a) * R, y = (float) Math.sin(a) * R * 0.42f;
                float rx = cx + x * 0.951f - y * -0.309f, ry = cy + x * -0.309f + y * 0.951f;
                boolean front = Math.sin(a) > 0;
                p.setColor(MOONS[i]);
                p.setAlpha((int) ((k == 0 ? 255 : 120 - k * 14) * (front ? 1f : 0.55f)));
                c.drawCircle(rx, ry, dp(k == 0 ? 5 : 4 - k * 0.4f) * (front ? 1.15f : 0.8f), p);
            }
        }
    }

    private void drawSkeleton(Canvas c, float t) {
        float w = getWidth();
        float cell = w / 4f, ic = Math.min(dp(52), cell * 0.66f);
        p.setColor(0x14FFFFFF);
        int rows = (int) (getHeight() / dp(98)) + 1;
        for (int row = 0; row < rows; row++) {
            float y0 = dp(14) + row * dp(98);
            for (int col = 0; col < 4; col++) {
                float cx = cell * col + cell / 2f;
                float pulse = 0.6f + 0.4f * (float) Math.sin(t * 3 - (row + col) * 0.5f);
                p.setAlpha((int) (36 * pulse));
                c.drawCircle(cx, y0 + ic / 2f, ic / 2f, p);
                r.set(cx - ic * 0.45f, y0 + ic + dp(10), cx + ic * 0.45f, y0 + ic + dp(17));
                c.drawRoundRect(r, dp(4), dp(4), p);
            }
        }
        if (sheenShader != null) {
            float x = ((t * 0.7f) % 1.6f - 0.3f) * w;
            m.setTranslate(x, 0);
            sheenShader.setLocalMatrix(m);
            sheen.setShader(sheenShader);
            c.drawRect(0, 0, w, getHeight(), sheen);
        }
    }
}
