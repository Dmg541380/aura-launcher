package com.aura.launcher;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.SweepGradient;
import android.os.SystemClock;
import android.view.MotionEvent;
import android.view.View;
import android.view.animation.OvershootInterpolator;

/**
 * Orbe de apps: burbuja de vidrio con borde iridiscente (igual que los íconos) y cuatro puntos que orbitan.
 * Toca para abrir las apps, o arrástralo hacia arriba. Redibuja ~20 fps y solo si está a la vista.
 */
public class AppsOrbView extends View {
    private final Paint body = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint rim = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint hi = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint dot = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF r = new RectF();
    private final float d;
    private final int[] cols = {0xFF7AF0FF, 0xFFB69CFF, 0xFFFF9CCB, 0xFFFFD48A, 0xFF7AF0FF};
    private SweepGradient sweep;
    private RadialGradient fill;
    private float press;       // 0..1 suavizado
    private boolean down, fired;
    private float downY;
    private long last = SystemClock.uptimeMillis();
    private float phase;

    public AppsOrbView(Context c) {
        super(c);
        d = c.getResources().getDisplayMetrics().density;
        rim.setStyle(Paint.Style.STROKE);
        rim.setStrokeWidth(d * 1.3f);
        hi.setStyle(Paint.Style.STROKE);
        hi.setStrokeCap(Paint.Cap.ROUND);
        hi.setStrokeJoin(Paint.Join.ROUND);
        hi.setStrokeWidth(d * 1.4f);
        setClickable(true);
    }

    private final android.graphics.Path chev = new android.graphics.Path();

    @Override
    protected void onDraw(Canvas c) {
        long now = SystemClock.uptimeMillis();
        float dt = Math.min(0.1f, (now - last) / 1000f);
        last = now;
        float before = press;
        press += ((down ? 1f : 0f) - press) * Math.min(1f, dt * 14f);
        float cx = getWidth() / 2f, cy = getHeight() / 2f;
        // dos chevrones finos apilados: el de abajo más tenue, como una flecha que invita a subir
        hi.setStrokeWidth(d * 2f);
        for (int i = 0; i < 2; i++) {
            float y = cy + d * (i == 0 ? -1f : 5f) - press * d * 3f;
            float w = d * (i == 0 ? 10f : 9f);
            chev.reset();
            chev.moveTo(cx - w, y + d * 4f);
            chev.lineTo(cx, y - d * 2f);
            chev.lineTo(cx + w, y + d * 4f);
            hi.setColor(0xFFFFFFFF);
            hi.setAlpha(Math.round((i == 0 ? 170 : 80) + 85 * press));
            c.drawPath(chev, hi);
        }
        if (Math.abs(press - (down ? 1f : 0f)) > 0.01f || before != press) postInvalidateOnAnimation();
    }

    @Override
    public boolean onTouchEvent(MotionEvent e) {
        switch (e.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                down = true;
                fired = false;
                downY = e.getRawY();
                invalidate();
                return true;
            case MotionEvent.ACTION_MOVE: {
                float dy = Math.max(0, downY - e.getRawY());
                setTranslationY(-Math.min(dy, d * 26f));
                if (!fired && dy > d * 38f) {
                    fired = true;
                    down = false;
                    performHapticFeedback(android.view.HapticFeedbackConstants.CONTEXT_CLICK);
                    callOnClick();
                }
                return true;
            }
            case MotionEvent.ACTION_UP:
                if (!fired && Math.abs(e.getRawY() - downY) < d * 12f) {
                    performHapticFeedback(android.view.HapticFeedbackConstants.VIRTUAL_KEY);
                    callOnClick();
                }
                // fallthrough
            case MotionEvent.ACTION_CANCEL:
                down = false;
                animate().translationY(0).setDuration(320).setInterpolator(new OvershootInterpolator(2.2f)).start();
                invalidate();
                return true;
        }
        return super.onTouchEvent(e);
    }
}
