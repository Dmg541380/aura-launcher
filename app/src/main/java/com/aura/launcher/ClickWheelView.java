package com.aura.launcher;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RadialGradient;
import android.graphics.Shader;
import android.graphics.SweepGradient;
import android.graphics.Typeface;
import android.view.MotionEvent;
import android.view.View;

/** Rueda para girar con el dedo (como un iPod): cada "clic" avanza o retrocede en el cajón. */
public class ClickWheelView extends View {
    public interface Listener {
        void onStep(int dir);

        void onCenter();
    }

    private final Paint ring = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint tick = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint center = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint label = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint glow = new Paint(Paint.ANTI_ALIAS_FLAG);
    private float rot, lastAngle, accum, glowA;
    private boolean dragging;
    private String text = "A";
    private Listener listener;
    private SweepGradient sweep;

    public ClickWheelView(Context c) {
        super(c);
        ring.setStyle(Paint.Style.STROKE);
        tick.setStrokeCap(Paint.Cap.ROUND);
        tick.setColor(0x80FFFFFF);
        center.setColor(0xE60B0E14);
        label.setColor(0xFFF4F6FA);
        label.setTextAlign(Paint.Align.CENTER);
        label.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
    }

    private float dp(float v) {
        return v * getResources().getDisplayMetrics().density;
    }

    public void setListener(Listener l) {
        listener = l;
    }

    public void setText(String t) {
        if (t.equals(text)) return;
        text = t;
        invalidate();
    }

    private float angle(MotionEvent e) {
        return (float) Math.toDegrees(Math.atan2(e.getY() - getHeight() / 2f, e.getX() - getWidth() / 2f));
    }

    @Override
    public boolean onTouchEvent(MotionEvent e) {
        float cx = getWidth() / 2f, cy = getHeight() / 2f;
        float d = (float) Math.hypot(e.getX() - cx, e.getY() - cy);
        switch (e.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                getParent().requestDisallowInterceptTouchEvent(true);
                dragging = d > getWidth() * 0.22f;
                lastAngle = angle(e);
                accum = 0;
                glowA = 1;
                invalidate();
                return true;
            case MotionEvent.ACTION_MOVE:
                if (!dragging) return true;
                float a = angle(e);
                float da = a - lastAngle;
                if (da > 180) da -= 360;
                if (da < -180) da += 360;
                lastAngle = a;
                rot += da;
                accum += da;
                float step = 22f;
                while (Math.abs(accum) >= step) {
                    int dir = accum > 0 ? 1 : -1;
                    accum -= dir * step;
                    performHapticFeedback(android.view.HapticFeedbackConstants.CLOCK_TICK);
                    if (listener != null) listener.onStep(dir);
                }
                invalidate();
                return true;
            case MotionEvent.ACTION_UP:
                if (!dragging && d <= getWidth() * 0.22f && listener != null) {
                    performHapticFeedback(android.view.HapticFeedbackConstants.CONTEXT_CLICK);
                    listener.onCenter();
                }
                dragging = false;
                postInvalidateOnAnimation();
                return true;
            case MotionEvent.ACTION_CANCEL:
                dragging = false;
                return true;
        }
        return true;
    }

    @Override
    protected void onDraw(Canvas c) {
        float w = getWidth(), h = getHeight();
        float cx = w / 2f, cy = h / 2f;
        float R = Math.min(w, h) / 2f - dp(3);
        float rw = R * 0.42f;
        // anillo de vidrio
        if (sweep == null) sweep = new SweepGradient(cx, cy,
                new int[]{0x55FFFFFF, 0x225CF2B0, 0x337AA2FF, 0x22C08BFF, 0x55FFFFFF}, null);
        ring.setShader(sweep);
        ring.setStrokeWidth(rw);
        c.drawCircle(cx, cy, R - rw / 2, ring);
        ring.setShader(null);
        ring.setColor(0x26FFFFFF);
        ring.setStrokeWidth(dp(1));
        c.drawCircle(cx, cy, R, ring);
        // brillo al tocar
        if (glowA > 0.01f) {
            glow.setShader(new RadialGradient(cx, cy, R, new int[]{0x005CF2B0, ((int) (glowA * 90) << 24) | 0x5CF2B0}, null, Shader.TileMode.CLAMP));
            c.drawCircle(cx, cy, R, glow);
            if (!dragging) glowA *= 0.88f;
            postInvalidateOnAnimation();
        }
        // marcas que giran
        tick.setStrokeWidth(dp(2));
        for (int i = 0; i < 16; i++) {
            double a = Math.toRadians(rot + i * 22.5);
            float r0 = R - rw * 0.75f, r1 = R - rw * 0.25f;
            tick.setAlpha(i % 4 == 0 ? 220 : 90);
            c.drawLine(cx + (float) Math.cos(a) * r0, cy + (float) Math.sin(a) * r0,
                    cx + (float) Math.cos(a) * r1, cy + (float) Math.sin(a) * r1, tick);
        }
        // centro con la letra
        float cr = R - rw - dp(3);
        c.drawCircle(cx, cy, cr, center);
        label.setTextSize(cr * 0.9f);
        c.drawText(text, cx, cy - (label.ascent() + label.descent()) / 2, label);
    }
}
