package com.aura.launcher;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Shader;
import android.view.View;

/** Batería en cápsula con "líquido" ondulado y rayo al cargar. */
public class BatteryView extends View {
    private final Paint frame = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint bolt = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint boltEdge = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path wave = new Path();
    private final Path clip = new Path();
    private final Path boltPath = new Path();
    private final RectF body = new RectF();
    private final RectF inner = new RectF();
    private int level = 100;
    private boolean charging;
    private float phase;
    private boolean running;
    private int shaderColor;

    public BatteryView(Context c) {
        super(c);
        frame.setStyle(Paint.Style.STROKE);
        frame.setStrokeWidth(dp(1.6f));
        frame.setColor(0xB3FFFFFF);
        bolt.setColor(0xFFFFFFFF);
        boltEdge.setColor(0xCC0B0F16);
        boltEdge.setStyle(Paint.Style.STROKE);
        boltEdge.setStrokeWidth(dp(1.4f));
        boltEdge.setStrokeJoin(Paint.Join.ROUND);
    }

    private float dp(float v) {
        return v * getResources().getDisplayMetrics().density;
    }

    public void set(int lvl, boolean ch) {
        level = Math.max(0, Math.min(100, lvl));
        charging = ch;
        invalidate();
    }

    public void setRunning(boolean r) {
        running = r;
        if (r) postInvalidateOnAnimation();
    }

    private int colorFor() {
        if (charging) return 0xFF5CF2B0;
        if (level <= 15) return 0xFFFF5A6A;
        if (level <= 40) return 0xFFFFC857;
        return 0xFF5CF2B0;
    }

    @Override
    protected void onDraw(Canvas c) {
        float w = getWidth(), h = getHeight();
        float s = frame.getStrokeWidth();
        float nubW = dp(2.6f);
        body.set(s / 2, s / 2, w - nubW - dp(1.6f) - s / 2, h - s / 2);
        float rad = body.height() / 2f;

        // tapita
        fill.setShader(null);
        fill.setColor(0xB3FFFFFF);
        c.drawRoundRect(w - nubW, h * 0.34f, w, h * 0.66f, nubW, nubW, fill);

        // interior
        float g = dp(2.6f);
        inner.set(body.left + g, body.top + g, body.right - g, body.bottom - g);
        float ir = inner.height() / 2f;
        clip.reset();
        clip.addRoundRect(inner, ir, ir, Path.Direction.CW);

        int col = colorFor();
        if (col != shaderColor || fill.getShader() == null) {
            shaderColor = col;
        }
        fill.setShader(new LinearGradient(inner.left, 0, inner.right, 0,
                (col & 0x00FFFFFF) | 0x99000000, col, Shader.TileMode.CLAMP));

        float x = inner.left + inner.width() * level / 100f;
        float amp = level >= 99 ? 0 : dp(1.7f);
        wave.reset();
        wave.moveTo(inner.left, inner.top);
        for (float y = inner.top; y <= inner.bottom; y += 1f) {
            float t = (y - inner.top) / inner.height();
            wave.lineTo(x + (float) Math.sin(t * Math.PI * 2 + phase) * amp, y);
        }
        wave.lineTo(inner.left, inner.bottom);
        wave.close();

        c.save();
        c.clipPath(clip);
        c.drawPath(wave, fill);
        c.restore();

        c.drawRoundRect(body, rad, rad, frame);

        if (charging) {
            float bh = body.height() * 0.78f;
            float sc = bh / 14f;
            float cx = body.centerX() - 5f * sc;
            float cy = body.centerY() - 7f * sc;
            boltPath.reset();
            boltPath.moveTo(cx + 6 * sc, cy);
            boltPath.lineTo(cx, cy + 8 * sc);
            boltPath.lineTo(cx + 4.2f * sc, cy + 8 * sc);
            boltPath.lineTo(cx + 3.2f * sc, cy + 14 * sc);
            boltPath.lineTo(cx + 10 * sc, cy + 5.4f * sc);
            boltPath.lineTo(cx + 5.8f * sc, cy + 5.4f * sc);
            boltPath.close();
            c.drawPath(boltPath, boltEdge);
            c.drawPath(boltPath, bolt);
        }

        if (running && isShown() && (charging || level < 99)) {
            phase += charging ? 0.2f : 0.14f;
            postInvalidateDelayed(charging ? 40 : 120); // la ola sigue viva sin redibujar a 60/120 fps
        }
    }
}
