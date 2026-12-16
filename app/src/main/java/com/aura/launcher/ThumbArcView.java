package com.aura.launcher;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RadialGradient;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.view.HapticFeedbackConstants;
import android.view.MotionEvent;
import android.view.View;
import android.view.animation.OvershootInterpolator;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Arco del pulgar: una rayita tenue en el borde derecho. Desliza hacia adentro y aparecen burbujas
 * en arco alrededor de tu dedo; sin soltar, llega a una y suelta para abrirla. Sin menús ni toques extra.
 */
public class ThumbArcView extends View {
    public interface Listener {
        void onPick(int index);
    }

    public static class Item {
        String label;
        Bitmap icon;
        int color;
    }

    private final List<Item> items = new ArrayList<>();
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    private final Paint tp = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF r = new RectF();
    private final OvershootInterpolator ov = new OvershootInterpolator(1.4f);
    private Listener listener;
    private boolean active;
    private float ox, oy, fx, fy;
    private long startMs, endMs;
    private int hot = -1;
    private float stripCy = -1;

    public ThumbArcView(Context c) {
        super(c);
        tp.setTextAlign(Paint.Align.CENTER);
        tp.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        tp.setColor(0xF2FFFFFF);
        tp.setShadowLayer(dp(4), 0, dp(1), 0xAA000000);
    }

    private float dp(float v) {
        return v * getResources().getDisplayMetrics().density;
    }

    public void setListener(Listener l) {
        listener = l;
    }

    public void setItems(List<Item> l) {
        items.clear();
        items.addAll(l);
        invalidate();
    }

    private float stripLeft() {
        return getWidth() - dp(26);
    }

    private float cy() {
        return stripCy > 0 ? stripCy : getHeight() * 0.62f;
    }

    @Override
    protected void onLayout(boolean ch, int l, int t, int rr, int b) {
        super.onLayout(ch, l, t, rr, b);
        if (android.os.Build.VERSION.SDK_INT >= 29) {
            // la rayita está fuera del gesto de "atrás" del sistema
            setSystemGestureExclusionRects(Collections.singletonList(
                    new Rect((int) stripLeft(), (int) (cy() - dp(110)), getWidth(), (int) (cy() + dp(110)))));
        }
    }

    private float bx(int i, float dist) {
        int n = items.size();
        double a = Math.toRadians(180 + (i - (n - 1) / 2f) * 34);
        return ox + (float) Math.cos(a) * dist;
    }

    private float by(int i, float dist) {
        int n = items.size();
        double a = Math.toRadians(180 + (i - (n - 1) / 2f) * 34);
        return oy + (float) Math.sin(a) * dist;
    }

    @Override
    public boolean onTouchEvent(MotionEvent e) {
        switch (e.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                if (items.isEmpty() || e.getX() < stripLeft() || Math.abs(e.getY() - cy()) > dp(110)) return false;
                active = true;
                ox = getWidth() - dp(8);
                oy = e.getY();
                fx = e.getX();
                fy = e.getY();
                startMs = System.currentTimeMillis();
                hot = -1;
                getParent().requestDisallowInterceptTouchEvent(true);
                performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK);
                postInvalidateOnAnimation();
                return true;
            case MotionEvent.ACTION_MOVE:
                if (!active) return false;
                fx = e.getX();
                fy = e.getY();
                int h = -1;
                float best = dp(44);
                float dist = dp(104);
                for (int i = 0; i < items.size(); i++) {
                    float d = (float) Math.hypot(fx - bx(i, dist), fy - by(i, dist));
                    if (d < best) {
                        best = d;
                        h = i;
                    }
                }
                if (h != hot) {
                    hot = h;
                    if (h >= 0) performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK);
                }
                postInvalidateOnAnimation();
                return true;
            case MotionEvent.ACTION_UP:
            case MotionEvent.ACTION_CANCEL:
                if (!active) return false;
                active = false;
                endMs = System.currentTimeMillis();
                int pick = e.getActionMasked() == MotionEvent.ACTION_UP ? hot : -1;
                hot = -1;
                if (pick >= 0 && listener != null) {
                    performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK);
                    listener.onPick(pick);
                }
                postInvalidateOnAnimation();
                return true;
        }
        return false;
    }

    @Override
    protected void onDraw(Canvas c) {
        float w = getWidth();
        long now = System.currentTimeMillis();
        // rayita de reposo
        if (!active) {
            p.setColor(0x4DFFFFFF);
            p.setStyle(Paint.Style.FILL);
            r.set(w - dp(5), cy() - dp(18), w - dp(2), cy() + dp(18));
            c.drawRoundRect(r, dp(2), dp(2), p);
        }
        float k = active ? Math.min(1f, (now - startMs) / 260f) : Math.max(0f, 1f - (now - endMs) / 160f);
        if (k <= 0f) return;
        // sombra suave a la derecha para que las burbujas se lean sobre cualquier fondo
        p.setShader(new RadialGradient(w, oy, dp(190), 0x80000000, 0x00000000, Shader.TileMode.CLAMP));
        p.setAlpha((int) (255 * k));
        c.drawCircle(w, oy, dp(190), p);
        p.setShader(null);
        p.setAlpha(255);
        float dist = dp(104);
        for (int i = 0; i < items.size(); i++) {
            Item it = items.get(i);
            float kk = Math.max(0f, Math.min(1f, k * 1.4f - i * 0.12f));
            float e = ov.getInterpolation(kk);
            float x = ox + (bx(i, dist) - ox) * e, y = oy + (by(i, dist) - oy) * e;
            float s = (i == hot ? 1.28f : 1f) * e;
            float rad = dp(27) * s;
            r.set(x - rad, y - rad, x + rad, y + rad);
            if (it.icon != null) c.drawBitmap(it.icon, null, r, p);
            else {
                p.setColor(0x66000000);
                c.drawCircle(x, y, rad, p);
            }
            if (i == hot) {
                tp.setTextSize(dp(13));
                c.drawText(it.label, x, y - rad - dp(8), tp);
            }
        }
        // línea tenue desde el dedo hasta la burbuja activa
        if (active && hot >= 0) {
            p.setColor(0x55FFFFFF);
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(dp(1));
            c.drawLine(fx, fy, bx(hot, dist), by(hot, dist), p);
            p.setStyle(Paint.Style.FILL);
        }
        if (active || k < 1f || now - startMs < 400) postInvalidateOnAnimation();
    }
}
