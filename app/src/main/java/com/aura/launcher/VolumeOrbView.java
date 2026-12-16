package com.aura.launcher;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.media.AudioManager;
import android.view.MotionEvent;
import android.view.View;

/** Bola de volumen: gírala con el dedo. El color va de azul (bajo) a verde, ámbar y rojo (alto). */
public class VolumeOrbView extends View {
    private final Paint ball = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint arc = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint track = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint knob = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint hi = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint num = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF r = new RectF();
    private final AudioManager am;
    private int vol, max;
    private float shown;
    private float lastAngle, accum;
    private boolean dragging;

    public VolumeOrbView(Context c) {
        super(c);
        am = (AudioManager) c.getSystemService(Context.AUDIO_SERVICE);
        arc.setStyle(Paint.Style.STROKE);
        arc.setStrokeCap(Paint.Cap.ROUND);
        track.setStyle(Paint.Style.STROKE);
        track.setStrokeCap(Paint.Cap.ROUND);
        track.setColor(0x26FFFFFF);
        knob.setColor(Color.WHITE);
        num.setColor(0xF2FFFFFF);
        num.setTextAlign(Paint.Align.CENTER);
        num.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        sync();
    }

    private float dp(float v) {
        return v * getResources().getDisplayMetrics().density;
    }

    public void sync() {
        max = Math.max(1, am.getStreamMaxVolume(AudioManager.STREAM_MUSIC));
        vol = am.getStreamVolume(AudioManager.STREAM_MUSIC);
        invalidate();
    }

    static int colorFor(float f) {
        float hue = f < 0.5f ? 210 - f * 2 * 70 : 140 - (f - 0.5f) * 2 * 140; // 210 azul → 140 verde → 0 rojo
        if (hue < 0) hue += 360;
        return Color.HSVToColor(new float[]{hue, 0.75f, 1f});
    }

    private float angle(MotionEvent e) {
        return (float) Math.toDegrees(Math.atan2(e.getY() - getHeight() / 2f, e.getX() - getWidth() / 2f));
    }

    @Override
    public boolean onTouchEvent(MotionEvent e) {
        switch (e.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                getParent().requestDisallowInterceptTouchEvent(true);
                sync();
                dragging = true;
                lastAngle = angle(e);
                accum = 0;
                invalidate();
                return true;
            case MotionEvent.ACTION_MOVE:
                float a = angle(e);
                float da = a - lastAngle;
                if (da > 180) da -= 360;
                if (da < -180) da += 360;
                lastAngle = a;
                accum += da;
                float step = 270f / max;
                step = Math.max(10f, step);
                while (Math.abs(accum) >= step) {
                    int dir = accum > 0 ? 1 : -1;
                    accum -= dir * step;
                    int nv = Math.max(0, Math.min(max, vol + dir));
                    if (nv != vol) {
                        vol = nv;
                        try {
                            am.setStreamVolume(AudioManager.STREAM_MUSIC, vol, 0);
                        } catch (Exception ignored) {
                        }
                        performHapticFeedback(android.view.HapticFeedbackConstants.CLOCK_TICK);
                    }
                }
                invalidate();
                return true;
            case MotionEvent.ACTION_UP:
            case MotionEvent.ACTION_CANCEL:
                dragging = false;
                invalidate();
                return true;
        }
        return true;
    }

    @Override
    protected void onDraw(Canvas c) {
        float w = getWidth(), h = getHeight();
        float cx = w / 2f, cy = h / 2f;
        float R = Math.min(w, h) / 2f;
        float f = vol / (float) max;
        shown += (f - shown) * 0.25f;
        int col = colorFor(shown);

        float sw = dp(3);
        float ar = R - sw;
        r.set(cx - ar, cy - ar, cx + ar, cy + ar);
        track.setStrokeWidth(sw);
        arc.setStrokeWidth(sw);
        arc.setColor(col);
        c.drawArc(r, 135, 270, false, track);
        c.drawArc(r, 135, Math.max(1, 270 * shown), false, arc);

        float br = ar - dp(6) + (dragging ? dp(1.5f) : 0);
        ball.setShader(new RadialGradient(cx - br * 0.35f, cy - br * 0.4f, br * 1.5f,
                new int[]{EdgeLightView.blend(col, Color.WHITE, 0.55f), col, EdgeLightView.blend(col, Color.BLACK, 0.55f)},
                new float[]{0f, 0.45f, 1f}, Shader.TileMode.CLAMP));
        c.drawCircle(cx, cy, br, ball);
        hi.setColor(0x59FFFFFF);
        r.set(cx - br * 0.55f, cy - br * 0.78f, cx + br * 0.15f, cy - br * 0.35f);
        c.drawOval(r, hi);

        double ang = Math.toRadians(135 + 270 * shown);
        c.drawCircle(cx + (float) Math.cos(ang) * br * 0.72f, cy + (float) Math.sin(ang) * br * 0.72f, dp(2.6f), knob);

        num.setTextSize(br * 0.62f);
        c.drawText(String.valueOf(Math.round(shown * 100)), cx, cy - (num.ascent() + num.descent()) / 2, num);
        if (Math.abs(f - shown) > 0.003f) postInvalidateOnAnimation();
    }
}
