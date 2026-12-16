package com.aura.launcher;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.view.HapticFeedbackConstants;
import android.view.MotionEvent;
import android.view.View;

import java.util.ArrayList;
import java.util.List;

/**
 * Abecedario lateral estilo Niagara: letras pequeñas en columna; al deslizar el dedo
 * las letras cercanas se curvan hacia la izquierda como una ola y crecen, la elegida brilla.
 */
final class AlphaWaveView extends View {
    interface Listener {
        /** Letra bajo el dedo y avance (0..1) dentro de su franja, para recorrer A–Z en un solo trazo. */
        void onLetter(String letter, float frac);

        void onRelease();
    }

    private final List<String> letters = new ArrayList<>();
    private final java.util.Set<String> avail = new java.util.HashSet<>();
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint dot = new Paint(Paint.ANTI_ALIAS_FLAG);
    private Listener listener;
    private float touchY = -1, wave; // wave 0..1 anima la ola
    private int sel = -1, current = -1;
    private int accent = 0xFF5CF2B0;

    AlphaWaveView(Context c) {
        super(c);
        p.setTextAlign(Paint.Align.CENTER);
        p.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
    }

    private float dp(float v) {
        return v * getResources().getDisplayMetrics().density;
    }

    void setListener(Listener l) {
        listener = l;
    }

    void setAccent(int c) {
        accent = c;
        invalidate();
    }

    /** Todas las letras se muestran siempre; "have" son las que tienen apps (el resto se ve apagado). */
    void setLetters(List<String> all, java.util.Collection<String> have) {
        letters.clear();
        letters.addAll(all);
        avail.clear();
        avail.addAll(have);
        sel = -1;
        invalidate();
    }

    /** Letra de la parte visible de la lista (se marca con un punto). */
    void setCurrent(String l) {
        int i = letters.indexOf(l);
        if (i != current) {
            current = i;
            invalidate();
        }
    }

    private float step() {
        int n = Math.max(1, letters.size());
        return (getHeight() - getPaddingTop() - getPaddingBottom()) / (float) n;
    }

    private float top0() {
        int n = Math.max(1, letters.size());
        float used = step() * n;
        return getPaddingTop() + (getHeight() - getPaddingTop() - getPaddingBottom() - used) / 2f;
    }

    @Override
    public boolean onTouchEvent(MotionEvent e) {
        if (letters.isEmpty()) return false;
        switch (e.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                getParent().requestDisallowInterceptTouchEvent(true);
            case MotionEvent.ACTION_MOVE: {
                touchY = e.getY();
                float pos = (touchY - top0()) / step();
                pos = Math.max(0f, Math.min(letters.size() - 0.001f, pos));
                int i = (int) pos;
                if (i != sel) {
                    sel = i;
                    performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK);
                }
                if (listener != null) listener.onLetter(letters.get(i), pos - i);
                animateWave(1f);
                return true;
            }
            case MotionEvent.ACTION_UP:
            case MotionEvent.ACTION_CANCEL:
                sel = -1;
                animateWave(0f);
                if (listener != null) listener.onRelease();
                return true;
        }
        return true;
    }

    private float waveTarget;

    private void animateWave(float to) {
        waveTarget = to;
        postInvalidateOnAnimation();
    }

    @Override
    protected void onDraw(Canvas c) {
        if (letters.isEmpty()) return;
        wave += (waveTarget - wave) * 0.22f;
        if (Math.abs(waveTarget - wave) > 0.01f) postInvalidateOnAnimation();
        else wave = waveTarget;

        float st = step(), t0 = top0(), w = getWidth();
        float baseX = w - dp(12);
        float reach = dp(20); // cuánto se aleja la letra elegida hacia la izquierda
        for (int i = 0; i < letters.size(); i++) {
            float y = t0 + st * (i + 0.5f);
            float k = 0;
            if (touchY >= 0 && wave > 0) {
                float d = Math.abs(y - touchY) / (st * 2.6f);
                k = d < 1 ? (float) Math.cos(d * Math.PI / 2) : 0;
                k *= k;
                k *= wave;
            }
            float x = baseX - reach * k;
            float size = dp(10f) + dp(7f) * k;
            p.setTextSize(size);
            boolean on = i == sel;
            int col;
            if (on) col = accent;
            else {
                int a = (int) ((avail.contains(letters.get(i)) ? 150 : 55) + 105 * k);
                col = (a << 24) | 0xF4F6FA;
            }
            p.setColor(col);
            p.setFakeBoldText(on);
            if (on) p.setShadowLayer(dp(10), 0, 0, accent);
            else p.clearShadowLayer();
            c.drawText(letters.get(i), x, y + size * 0.36f, p);
            if (i == current && sel < 0 && wave < 0.05f) {
                dot.setColor(accent);
                c.drawCircle(baseX - dp(9), y, dp(2f), dot);
            }
        }
    }
}
