package com.aura.launcher;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Shader;
import android.view.View;

/** Barra de velocidad de red: siempre en movimiento, más rápida y más larga cuanto más tráfico. */
public class SpeedBarView extends View {
    private final Paint track = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint bar = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint stripe = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint head = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path clip = new Path();
    private final Path p = new Path();
    private final RectF r = new RectF();
    private float frac = 0.05f, target = 0.05f, phase;
    private long lastT;
    private boolean running;

    public SpeedBarView(Context c) {
        super(c);
        track.setColor(0x1FFFFFFF);
        stripe.setColor(0x38FFFFFF);
        head.setColor(0xE6FFFFFF);
    }

    private float dp(float v) {
        return v * getResources().getDisplayMetrics().density;
    }

    /** bytes por segundo (bajada + subida). Escala logarítmica hasta ~50 MB/s. */
    public void setSpeed(long bps) {
        double max = Math.log10(50_000_000d);
        double f = Math.log10(Math.max(0, bps) + 1) / max;
        target = (float) Math.max(0.05, Math.min(1.0, f));
    }

    public void setRunning(boolean run) {
        running = run;
        if (run) postInvalidateOnAnimation();
    }

    @Override
    protected void onSizeChanged(int w, int h, int ow, int oh) {
        bar.setShader(new LinearGradient(0, 0, w, 0, 0xFF5CF2B0, 0xFF7AA2FF, Shader.TileMode.CLAMP));
    }

    @Override
    protected void onDraw(Canvas c) {
        float w = getWidth(), h = getHeight();
        float rad = h / 2f;
        r.set(0, 0, w, h);
        c.drawRoundRect(r, rad, rad, track);

        // 30 fps bastan para una barra de velocidad; el paso se escala con el tiempo real
        long now = android.os.SystemClock.uptimeMillis();
        float k = lastT == 0 ? 1f : Math.min(4f, (now - lastT) / 16.67f);
        lastT = now;
        frac += (target - frac) * Math.min(1f, 0.05f * k);
        float fw = Math.max(h, w * frac);

        clip.reset();
        r.set(0, 0, fw, h);
        clip.addRoundRect(r, rad, rad, Path.Direction.CW);
        c.save();
        c.clipPath(clip);
        c.drawRect(0, 0, fw, h, bar);

        float sp = h * 1.6f;
        float off = phase % sp;
        for (float x = -h * 2 + off; x < fw + h; x += sp) {
            p.reset();
            p.moveTo(x, h);
            p.lineTo(x + h, 0);
            p.lineTo(x + h + sp * 0.45f, 0);
            p.lineTo(x + sp * 0.45f, h);
            p.close();
            c.drawPath(p, stripe);
        }
        c.restore();

        head.setAlpha((int) (150 + 90 * Math.sin(phase / dp(14))));
        c.drawCircle(fw - rad, rad, rad * 0.45f, head);

        phase += (dp(0.5f) + frac * dp(3.2f)) * k;
        if (phase > 1e6f) phase %= h * 1.6f;
        if (running && isShown()) postInvalidateDelayed(33);
        else lastT = 0;
    }
}
