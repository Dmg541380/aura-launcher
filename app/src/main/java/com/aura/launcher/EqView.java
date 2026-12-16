package com.aura.launcher;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.view.View;

/** Mini ecualizador animado para la isla de música. */
public class EqView extends View {
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private boolean playing;
    private boolean running;
    private float t;
    private int color = 0xFF5CF2B0;

    public EqView(Context c) {
        super(c);
    }

    public void setColor(int col) {
        color = col;
        invalidate();
    }

    public void setPlaying(boolean pl) {
        playing = pl;
        invalidate();
        if (pl && running) postInvalidateOnAnimation();
    }

    public void setRunning(boolean r) {
        running = r;
        if (r) postInvalidateOnAnimation();
    }

    @Override
    protected void onDraw(Canvas c) {
        float w = getWidth(), h = getHeight();
        int n = 4;
        float bw = w / (n * 2f - 1);
        p.setColor(color);
        for (int i = 0; i < n; i++) {
            float f = playing
                    ? (float) (0.35 + 0.65 * Math.abs(Math.sin(t * (1.1 + i * 0.37) + i * 1.3)))
                    : 0.22f;
            float bh = Math.max(bw, h * f);
            float x = i * bw * 2;
            c.drawRoundRect(x, (h - bh) / 2f, x + bw, (h + bh) / 2f, bw / 2, bw / 2, p);
        }
        if (playing && running) {
            t += 0.09f;
            postInvalidateOnAnimation();
        }
    }
}
