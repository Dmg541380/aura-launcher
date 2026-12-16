package com.aura.launcher;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.SweepGradient;
import android.os.Build;
import android.view.Display;
import android.view.RoundedCorner;
import android.view.View;

/** Luz que respira por todo el borde de la pantalla (roja = batería baja o no molestar, azul = jugando, verde = cargando). */
public class EdgeLightView extends View {
    private final Paint glow = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint sweep = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF r = new RectF();
    private final Matrix m = new Matrix();
    private int color = 0xFFFF3B4E;
    private float t;
    private SweepGradient sg;
    private float lastCx = -1;
    private long lastMs, since = android.os.SystemClock.uptimeMillis();

    public EdgeLightView(Context c) {
        super(c);
        glow.setStyle(Paint.Style.STROKE);
        sweep.setStyle(Paint.Style.STROKE);
        sweep.setStrokeCap(Paint.Cap.ROUND);
    }

    private float dp(float v) {
        return v * getResources().getDisplayMetrics().density;
    }

    public void setColor(int c) {
        if (c == color) return;
        color = c;
        sg = null;
        since = android.os.SystemClock.uptimeMillis();
        invalidate();
    }

    private float cornerRadius() {
        if (Build.VERSION.SDK_INT >= 31) {
            try {
                Display d = getDisplay();
                if (d != null) {
                    RoundedCorner rc = d.getRoundedCorner(RoundedCorner.POSITION_TOP_LEFT);
                    if (rc != null && rc.getRadius() > 0) return rc.getRadius();
                }
            } catch (Exception ignored) {
            }
        }
        return dp(36);
    }

    @Override
    protected void onDraw(Canvas c) {
        float w = getWidth(), h = getHeight();
        float rad = cornerRadius();
        long nowMs = System.currentTimeMillis();
        if (lastMs != 0) t += Math.min(0.1f, (nowMs - lastMs) / 1000f);
        lastMs = nowMs;
        float pulse = (float) (0.62 + 0.38 * Math.sin(t * 1.6));

        for (int i = 3; i >= 0; i--) {
            float sw = dp(2.2f) + i * dp(3.2f);
            glow.setStrokeWidth(sw);
            glow.setColor(color);
            glow.setAlpha((int) (pulse * (i == 0 ? 255 : Math.max(18, 120 - i * 20))));
            float in = sw / 2f;
            r.set(in - dp(1), in - dp(1), w - in + dp(1), h - in + dp(1));
            float cr = Math.max(0, rad - in + dp(1));
            c.drawRoundRect(r, cr, cr, glow);
        }

        // destello que recorre el borde
        float cx = w / 2f, cy = h / 2f;
        if (sg == null || cx != lastCx) {
            lastCx = cx;
            int hi = blend(color, Color.WHITE, 0.55f);
            sg = new SweepGradient(cx, cy,
                    new int[]{0x00FFFFFF, 0x00FFFFFF, hi, 0x00FFFFFF, 0x00FFFFFF},
                    new float[]{0f, 0.40f, 0.5f, 0.60f, 1f});
        }
        m.setRotate((t * 40f) % 360f, cx, cy);
        sg.setLocalMatrix(m);
        sweep.setShader(sg);
        sweep.setStrokeWidth(dp(3.5f));
        float in = dp(1.75f);
        r.set(in, in, w - in, h - in);
        c.drawRoundRect(r, rad, rad, sweep);

        // la luz gira 10 s al aparecer o cambiar de color y luego queda quieta (no gasta batería)
        if (android.os.SystemClock.uptimeMillis() - since < 10_000) postInvalidateDelayed(50);
    }

    static int blend(int a, int b, float f) {
        return Color.rgb((int) (Color.red(a) * (1 - f) + Color.red(b) * f),
                (int) (Color.green(a) * (1 - f) + Color.green(b) * f),
                (int) (Color.blue(a) * (1 - f) + Color.blue(b) * f));
    }
}
