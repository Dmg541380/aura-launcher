package com.aura.launcher;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.text.TextPaint;
import android.text.TextUtils;
import android.view.HapticFeedbackConstants;
import android.view.MotionEvent;
import android.view.View;

/** Fila de 4 círculos del inicio: Temperatura, RAM, ChatGPT y Claude (cada uno con su nombre abajo). */
public class HomeCirclesView extends View {
    public interface Listener {
        void onCircle(int i);
    }

    static final int N = 4;
    final String[] label = {"Temperatura", "RAM", "ChatGPT", "Claude"};
    final String[] value = {"--", "--", "", ""};
    final String[] sub = {"", "", "", ""};
    final float[] target = new float[N], shown = new float[N];
    final Bitmap[] icon = new Bitmap[N];
    final int[] color = {0xFFDCE2EC, 0xFFDCE2EC, 0xFF10A37F, 0xFFD97757};
    private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint ring = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint ico = new Paint(Paint.FILTER_BITMAP_FLAG | Paint.ANTI_ALIAS_FLAG);
    private final TextPaint big = new TextPaint(Paint.ANTI_ALIAS_FLAG);
    private final TextPaint lab = new TextPaint(Paint.ANTI_ALIAS_FLAG);
    private final TextPaint sm = new TextPaint(Paint.ANTI_ALIAS_FLAG);
    private final RectF r = new RectF();
    private Listener listener;
    private int pressed = -1;
    private float downX;

    public HomeCirclesView(Context c) {
        super(c);
        ring.setStyle(Paint.Style.STROKE);
        ring.setStrokeCap(Paint.Cap.ROUND);
        big.setTypeface(Typeface.create(Typeface.SANS_SERIF, 300, false));
        big.setTextAlign(Paint.Align.CENTER);
        big.setColor(0xFFF4F6FA);
        lab.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        lab.setTextAlign(Paint.Align.CENTER);
        lab.setColor(0xCCF4F6FA);
        sm.setTextAlign(Paint.Align.CENTER);
        sm.setColor(0x80F4F6FA);
    }

    private float dp(float v) {
        return v * getResources().getDisplayMetrics().density;
    }

    public void setListener(Listener l) {
        listener = l;
    }

    public void setGauge(int i, float frac, String val, int col) {
        target[i] = Math.max(0, Math.min(1, frac));
        value[i] = val;
        color[i] = col;
        postInvalidateOnAnimation();
    }

    public void setAi(int i, Bitmap b, String data) {
        if (b != null) icon[i] = b;
        sub[i] = data == null ? "" : data;
        postInvalidateOnAnimation();
    }

    public void replay() {
        for (int i = 0; i < N; i++) shown[i] = 0;
        postInvalidateOnAnimation();
    }

    private int at(float x) {
        return Math.max(0, Math.min(N - 1, (int) (x / Math.max(1, getWidth()) * N)));
    }

    @Override
    public boolean onTouchEvent(MotionEvent e) {
        switch (e.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                pressed = at(e.getX());
                postInvalidateOnAnimation();
                return true;
            case MotionEvent.ACTION_UP:
                if (pressed >= 0 && pressed == at(e.getX()) && listener != null) {
                    performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK);
                    listener.onCircle(pressed);
                }
                pressed = -1;
                postInvalidateOnAnimation();
                return true;
            case MotionEvent.ACTION_CANCEL:
                pressed = -1;
                postInvalidateOnAnimation();
                return true;
        }
        return true;
    }

    @Override
    protected void onMeasure(int wm, int hm) {
        setMeasuredDimension(MeasureSpec.getSize(wm), (int) dp(112));
    }

    @Override
    protected void onDraw(Canvas c) {
        float w = getWidth() / (float) N;
        float R = Math.min(w * 0.36f, dp(30));
        float sw = dp(2.6f);
        ring.setStrokeWidth(sw);
        boolean again = false;
        for (int i = 0; i < N; i++) {
            float cx = w * i + w / 2f, cy = dp(4) + R + sw;
            float s = pressed == i ? 0.92f : 1f;
            c.save();
            c.scale(s, s, cx, cy);
            // círculo de cristal oscuro
            fill.setColor(0x66121824);
            c.drawCircle(cx, cy, R, fill);
            ring.setColor(0x24FFFFFF);
            c.drawCircle(cx, cy, R, ring);
            r.set(cx - R, cy - R, cx + R, cy + R);
            if (i < 2) {
                shown[i] += (target[i] - shown[i]) * 0.09f;
                if (Math.abs(target[i] - shown[i]) > 0.002f) again = true;
                ring.setColor(color[i]);
                c.drawArc(r, -90, Math.max(2, 360 * shown[i]), false, ring);
                big.setTextSize(dp(value[i].length() > 3 ? 15 : 18));
                c.drawText(value[i], cx, cy - (big.ascent() + big.descent()) / 2, big);
            } else if (icon[i] != null) {
                float is = R * 1.15f;
                r.set(cx - is, cy - is, cx + is, cy + is);
                c.drawBitmap(icon[i], null, r, ico);
            } else {
                big.setTextSize(dp(20));
                c.drawText(label[i].substring(0, 1), cx, cy - (big.ascent() + big.descent()) / 2, big);
            }
            c.restore();
            lab.setTextSize(dp(11.5f));
            c.drawText(TextUtils.ellipsize(label[i], lab, w - dp(4), TextUtils.TruncateAt.END).toString(), cx, cy + R + dp(20), lab);
            if (!sub[i].isEmpty()) {
                sm.setTextSize(dp(10));
                c.drawText(sub[i], cx, cy + R + dp(34), sm);
            }
        }
        if (again) postInvalidateOnAnimation();
    }
}
