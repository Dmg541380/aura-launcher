package com.aura.launcher;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Shader;
import android.view.View;

/** Barra roja que late cuando el teléfono se está quedando sin batería. */
public class LowBarView extends View {
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint g = new Paint(Paint.ANTI_ALIAS_FLAG);
    private float level = 0.1f, t;
    private boolean running;
    private long lastMs;

    public LowBarView(Context c) {
        super(c);
    }

    public void setLevel(int pct) {
        level = Math.max(0.02f, pct / 100f);
        invalidate();
    }

    public void setRunning(boolean r) {
        running = r;
        if (r) postInvalidateOnAnimation();
    }

    @Override
    protected void onDraw(Canvas c) {
        float w = getWidth(), h = getHeight();
        float pulse = (float) (0.55 + 0.45 * Math.sin(t * 5));
        float bw = Math.max(h, w * level * 4f); // 25% de batería = barra completa
        bw = Math.min(w, bw);
        g.setColor(0xFFFF2D3F);
        g.setAlpha((int) (60 * pulse));
        c.drawRoundRect(0, 0, w, h, h / 2, h / 2, g);
        p.setShader(new LinearGradient(0, 0, bw, 0, 0xFFFF2D3F, 0xFFFF7A59, Shader.TileMode.CLAMP));
        p.setAlpha((int) (155 + 100 * pulse));
        c.drawRoundRect(0, 0, bw, h, h / 2, h / 2, p);
        long nowMs = System.currentTimeMillis();
        if (lastMs != 0) t += Math.min(0.1f, (nowMs - lastMs) / 1000f);
        lastMs = nowMs;
        if (running && getVisibility() == VISIBLE) postInvalidateDelayed(50);
    }
}
