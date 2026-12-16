package com.aura.launcher;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.view.HapticFeedbackConstants;
import android.view.MotionEvent;
import android.view.View;
import android.view.animation.DecelerateInterpolator;

/**
 * Halo de la cámara: un anillo de luz alrededor del lente frontal que reemplaza la barra superior.
 * Cada aviso sin leer es un arco del color de su app; la música gira como un destello violeta;
 * con batería baja se pone rojo. Tocarlo abre los avisos. Si no pasa nada, no se ve.
 */
public class HaloView extends View {
    public interface Listener {
        void onTap();

        void onLong();
    }

    private final Paint ring = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint soft = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF r = new RectF();
    private int[] cols = new int[0];
    private boolean playing, low;
    private float radius;
    private float pulse; // 0..1 onda que sale al llegar un aviso
    private float shown; // aparición suave
    private long lastMs;
    private float t;
    private Listener listener;
    private boolean down, longFired;
    private final Runnable longPress = () -> {
        if (down && listener != null) {
            longFired = true;
            performHapticFeedback(HapticFeedbackConstants.LONG_PRESS);
            listener.onLong();
        }
    };

    public HaloView(Context c) {
        super(c);
        ring.setStyle(Paint.Style.STROKE);
        ring.setStrokeCap(Paint.Cap.ROUND);
        soft.setStyle(Paint.Style.STROKE);
        soft.setStrokeCap(Paint.Cap.ROUND);
    }

    private float dp(float v) {
        return v * getResources().getDisplayMetrics().density;
    }

    public void setListener(Listener l) {
        listener = l;
    }

    /** Radio del anillo (el borde del lente + un poquito). */
    public void setRadius(float px) {
        radius = px;
        invalidate();
    }

    public void setState(int[] unreadColors, boolean isPlaying, boolean lowBatt) {
        boolean newer = unreadColors.length > cols.length;
        cols = unreadColors;
        playing = isPlaying;
        low = lowBatt;
        if (newer) ping();
        postInvalidateOnAnimation();
    }

    /** Onda de luz que sale del anillo (llegó algo nuevo). */
    public void ping() {
        ValueAnimator a = ValueAnimator.ofFloat(0f, 1f);
        a.setDuration(900);
        a.setInterpolator(new DecelerateInterpolator(1.6f));
        a.addUpdateListener(v -> {
            pulse = 1f - (float) v.getAnimatedValue();
            invalidate();
        });
        a.start();
        performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK);
    }

    private boolean active() {
        return cols.length > 0 || playing || low;
    }

    @Override
    public boolean onTouchEvent(MotionEvent e) {
        switch (e.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                down = true;
                longFired = false;
                postDelayed(longPress, 500);
                animate().scaleX(0.9f).scaleY(0.9f).setDuration(90).start();
                return true;
            case MotionEvent.ACTION_UP:
                removeCallbacks(longPress);
                animate().scaleX(1f).scaleY(1f).setDuration(160).start();
                if (down && !longFired && listener != null) {
                    performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK);
                    listener.onTap();
                    performClick();
                }
                down = false;
                return true;
            case MotionEvent.ACTION_CANCEL:
                down = false;
                removeCallbacks(longPress);
                animate().scaleX(1f).scaleY(1f).setDuration(160).start();
                return true;
        }
        return true;
    }

    @Override
    public boolean performClick() {
        return super.performClick();
    }

    @Override
    protected void onDraw(Canvas c) {
        long now = System.currentTimeMillis();
        float dt = lastMs == 0 ? 0.016f : Math.min(0.1f, (now - lastMs) / 1000f);
        lastMs = now;
        t += dt;
        boolean act = active();
        shown += ((act ? 1f : 0f) - shown) * Math.min(1f, dt * 8f);
        if (shown < 0.01f && pulse <= 0f) {
            lastMs = 0;
            return;
        }
        float cx = getWidth() / 2f, cy = getHeight() / 2f;
        float R = radius > 0 ? radius : dp(14);
        float sw = dp(2);
        ring.setStrokeWidth(sw);
        r.set(cx - R, cy - R, cx + R, cy + R);

        if (low) {
            float p = 0.5f + 0.5f * (float) Math.sin(t * 4);
            ring.setColor(0xFFFF3B4E);
            ring.setAlpha((int) ((120 + 135 * p) * shown));
            c.drawArc(r, 0, 360, false, ring);
        } else if (cols.length > 0) {
            int n = Math.min(4, cols.length);
            float gap = 18f, seg = 360f / n - gap;
            for (int i = 0; i < n; i++) {
                ring.setColor(cols[i]);
                ring.setAlpha((int) (235 * shown));
                c.drawArc(r, -90 + i * (360f / n) + gap / 2f, seg, false, ring);
            }
        }
        if (playing) {
            // destello violeta que gira por dentro
            float ri = R - dp(4);
            r.set(cx - ri, cy - ri, cx + ri, cy + ri);
            soft.setStrokeWidth(dp(1.6f));
            soft.setColor(0xFFC08BFF);
            soft.setAlpha((int) (230 * shown));
            c.drawArc(r, (t * 220) % 360, 70, false, soft);
            soft.setAlpha((int) (90 * shown));
            c.drawArc(r, (t * 220 + 180) % 360, 30, false, soft);
        }
        if (pulse > 0) {
            float pr = R + dp(16) * (1 - pulse);
            soft.setStrokeWidth(dp(1.2f));
            soft.setColor(0xFFFFFFFF);
            soft.setAlpha((int) (140 * pulse));
            c.drawCircle(cx, cy, pr, soft);
        }
        // ~25 fps solo mientras hay algo que animar
        if (playing || low || pulse > 0 || Math.abs((act ? 1f : 0f) - shown) > 0.02f) postInvalidateDelayed(40);
    }
}
