package com.aura.launcher;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.view.GestureDetector;
import android.view.MotionEvent;
import android.view.View;

import java.util.ArrayList;
import java.util.List;

/** Tus IA con su ícono real dentro de un anillo de color: % de tu meta diaria y minutos de hoy. */
public class AiRingsView extends View {
    public interface Listener {
        void onItem(Item it);

        void onLong(Item it);

        void onEmpty();
    }

    static class Item {
        AppInfo app;
        String name, pct, mins;
        int color;
        float target, shown;
        Bitmap icon;
        String pctFit, minsFit;
        float fitW;
    }

    final List<Item> items = new ArrayList<>();
    private final Paint track = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint arc = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint glow = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint ico = new Paint(Paint.FILTER_BITMAP_FLAG | Paint.ANTI_ALIAS_FLAG);
    private final Paint big = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint subP = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF r = new RectF();
    private String empty = "";
    private Listener listener;
    private final GestureDetector gd;
    private int pressed = -1;

    public AiRingsView(Context c) {
        super(c);
        track.setStyle(Paint.Style.STROKE);
        track.setColor(0x1FFFFFFF);
        arc.setStyle(Paint.Style.STROKE);
        arc.setStrokeCap(Paint.Cap.ROUND);
        glow.setStyle(Paint.Style.STROKE);
        big.setColor(0xFFF4F6FA);
        big.setTextAlign(Paint.Align.CENTER);
        big.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        subP.setColor(0x80F4F6FA);
        subP.setTextAlign(Paint.Align.CENTER);
        gd = new GestureDetector(c, new GestureDetector.SimpleOnGestureListener() {
            @Override
            public boolean onDown(MotionEvent e) {
                pressed = at(e.getX());
                invalidate();
                return true;
            }

            @Override
            public boolean onSingleTapUp(MotionEvent e) {
                int i = at(e.getX());
                if (listener == null) return true;
                performHapticFeedback(android.view.HapticFeedbackConstants.CONTEXT_CLICK);
                if (items.isEmpty()) listener.onEmpty();
                else if (i >= 0) listener.onItem(items.get(i));
                return true;
            }

            @Override
            public void onLongPress(MotionEvent e) {
                int i = at(e.getX());
                if (listener != null && i >= 0) {
                    performHapticFeedback(android.view.HapticFeedbackConstants.LONG_PRESS);
                    listener.onLong(items.get(i));
                }
            }
        });
    }

    private float dp(float v) {
        return v * getResources().getDisplayMetrics().density;
    }

    public void setListener(Listener l) {
        listener = l;
    }

    public void setItems(List<Item> l, String emptyMsg) {
        for (Item n : l)
            for (Item o : items)
                if (o.app.pkg.equals(n.app.pkg)) {
                    n.shown = o.shown;
                    if (n.icon == null) n.icon = o.icon;
                }
        items.clear();
        items.addAll(l);
        empty = emptyMsg == null ? "" : emptyMsg;
        postInvalidateOnAnimation();
    }

    public void replay() {
        for (Item it : items) it.shown = 0;
        postInvalidateOnAnimation();
    }

    private int cols() {
        return Math.max(4, items.size());
    }

    private int at(float x) {
        if (items.isEmpty()) return -1;
        float w = getWidth() / (float) cols();
        float off = (getWidth() - w * items.size()) / 2f;
        int i = (int) ((x - off) / w);
        return i >= 0 && i < items.size() ? i : -1;
    }

    @Override
    public boolean onTouchEvent(MotionEvent e) {
        if (e.getActionMasked() == MotionEvent.ACTION_UP || e.getActionMasked() == MotionEvent.ACTION_CANCEL) {
            pressed = -1;
            invalidate();
        }
        return gd.onTouchEvent(e);
    }

    @Override
    protected void onMeasure(int wm, int hm) {
        setMeasuredDimension(MeasureSpec.getSize(wm), (int) dp(items.isEmpty() ? 54 : 118));
    }

    @Override
    protected void onDraw(Canvas c) {
        if (items.isEmpty()) {
            subP.setTextSize(dp(12.5f));
            c.drawText(empty, getWidth() / 2f, getHeight() / 2f - (subP.ascent() + subP.descent()) / 2, subP);
            return;
        }
        float w = getWidth() / (float) cols();
        float off = (getWidth() - w * items.size()) / 2f;
        float R = Math.min(w * 0.36f, dp(29));
        float sw = dp(5);
        track.setStrokeWidth(sw);
        arc.setStrokeWidth(sw);
        glow.setStrokeWidth(sw * 2.6f);
        big.setTextSize(dp(14));
        subP.setTextSize(dp(10.5f));
        boolean again = false;
        for (int i = 0; i < items.size(); i++) {
            Item it = items.get(i);
            it.shown += (it.target - it.shown) * 0.08f;
            if (Math.abs(it.target - it.shown) > 0.002f) again = true;
            float cx = off + w * i + w / 2f, cy = dp(6) + R + sw;
            float s = pressed == i ? 0.92f : 1f;
            c.save();
            c.scale(s, s, cx, cy);
            c.drawCircle(cx, cy, R, track);
            r.set(cx - R, cy - R, cx + R, cy + R);
            float sweep = Math.max(2, 360 * Math.min(1f, it.shown));
            glow.setColor((it.color & 0x00FFFFFF) | 0x26000000);
            c.drawArc(r, -90, sweep, false, glow);
            arc.setColor(it.color);
            c.drawArc(r, -90, sweep, false, arc);
            if (it.shown > 1f) { // pasó la meta: segunda vuelta más brillante
                arc.setColor(AuriPainter.mix(it.color, 0xFFFFFFFF, 0.4f));
                c.drawArc(r, -90, 360 * Math.min(1f, it.shown - 1f), false, arc);
            }
            if (it.icon != null) {
                float is = R * 1.32f;
                r.set(cx - is / 2, cy - is / 2, cx + is / 2, cy + is / 2);
                c.drawBitmap(it.icon, null, r, ico);
            }
            c.restore();
            float avail = w - dp(6);
            if (it.fitW != avail || it.pctFit == null) {
                it.fitW = avail;
                it.pctFit = android.text.TextUtils.ellipsize(it.pct == null ? "" : it.pct, new android.text.TextPaint(big), avail,
                        android.text.TextUtils.TruncateAt.END).toString();
                it.minsFit = android.text.TextUtils.ellipsize(it.mins == null ? "" : it.mins, new android.text.TextPaint(subP), avail,
                        android.text.TextUtils.TruncateAt.END).toString();
            }
            c.drawText(it.pctFit, cx, cy + R + sw + dp(16), big);
            c.drawText(it.minsFit, cx, cy + R + sw + dp(30), subP);
        }
        if (again) postInvalidateOnAnimation();
    }
}
