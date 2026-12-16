package com.aura.launcher;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.view.MotionEvent;
import android.view.View;

/** Barra de progreso fina tipo Apple; se puede tocar o arrastrar para adelantar. */
public class SeekLine extends View {
    public interface OnSeek {
        void onSeek(float f);
    }

    private final Paint track = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint done = new Paint(Paint.ANTI_ALIAS_FLAG);
    private float progress;
    private boolean dragging;
    private float dragF;
    private OnSeek listener;

    public SeekLine(Context c) {
        super(c);
        track.setColor(0x33FFFFFF);
        done.setColor(0xFFFFFFFF);
    }

    private float dp(float v) {
        return v * getResources().getDisplayMetrics().density;
    }

    public void setOnSeek(OnSeek l) {
        listener = l;
    }

    public void setProgress(float f) {
        if (dragging) return;
        progress = Math.max(0, Math.min(1, f));
        invalidate();
    }

    @Override
    public boolean onTouchEvent(MotionEvent e) {
        float f = Math.max(0, Math.min(1, e.getX() / Math.max(1, getWidth())));
        switch (e.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                getParent().requestDisallowInterceptTouchEvent(true);
                dragging = true;
                dragF = f;
                invalidate();
                return true;
            case MotionEvent.ACTION_MOVE:
                dragF = f;
                invalidate();
                return true;
            case MotionEvent.ACTION_UP:
                dragging = false;
                progress = f;
                invalidate();
                if (listener != null) listener.onSeek(f);
                return true;
            case MotionEvent.ACTION_CANCEL:
                dragging = false;
                invalidate();
                return true;
        }
        return super.onTouchEvent(e);
    }

    @Override
    protected void onDraw(Canvas c) {
        float w = getWidth(), h = getHeight();
        float th = dragging ? dp(7) : dp(4);
        float top = (h - th) / 2f;
        float f = dragging ? dragF : progress;
        c.drawRoundRect(0, top, w, top + th, th / 2, th / 2, track);
        c.drawRoundRect(0, top, Math.max(th, w * f), top + th, th / 2, th / 2, done);
    }
}
