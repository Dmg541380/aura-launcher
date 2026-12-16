package com.aura.launcher;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.view.MotionEvent;
import android.view.View;
import android.view.animation.OvershootInterpolator;

/** Botón redondo de vidrio con un ícono dibujado a mano (sin imágenes) y su nombre debajo. */
public class GlyphButton extends View {
    static final int GEAR = 0, MOON = 1, CHAT = 2, HEADPHONES = 3, PAW = 4, GRID = 5;

    private final int glyph;
    private String label;
    private boolean on;
    private int onColor = 0xFF5CF2B0;
    private boolean showLabel = true;
    private final Paint bg = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint ring = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint g = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint gf = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint txt = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF r = new RectF();
    private final Path p = new Path();

    public GlyphButton(Context c, int glyph, String label) {
        super(c);
        this.glyph = glyph;
        this.label = label;
        ring.setStyle(Paint.Style.STROKE);
        ring.setStrokeWidth(dp(1));
        g.setStyle(Paint.Style.STROKE);
        g.setStrokeCap(Paint.Cap.ROUND);
        g.setStrokeJoin(Paint.Join.ROUND);
        g.setStrokeWidth(dp(1.8f));
        txt.setTextAlign(Paint.Align.CENTER);
        txt.setTextSize(dp(10.5f));
        txt.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        setClickable(true);
    }

    private float dp(float v) {
        return v * getResources().getDisplayMetrics().density;
    }

    public void setOn(boolean o, int color) {
        on = o;
        onColor = color;
        invalidate();
    }

    public void setShowLabel(boolean s) {
        showLabel = s;
        requestLayout();
    }

    @Override
    protected void onMeasure(int wm, int hm) {
        int w = MeasureSpec.getMode(wm) == MeasureSpec.EXACTLY ? MeasureSpec.getSize(wm) : (int) dp(64);
        setMeasuredDimension(w, (int) dp(showLabel ? 70 : 44));
    }

    @Override
    public boolean onTouchEvent(MotionEvent e) {
        if (e.getActionMasked() == MotionEvent.ACTION_DOWN) animate().scaleX(0.88f).scaleY(0.88f).setDuration(90).start();
        else if (e.getActionMasked() == MotionEvent.ACTION_UP || e.getActionMasked() == MotionEvent.ACTION_CANCEL)
            animate().scaleX(1f).scaleY(1f).setDuration(220).setInterpolator(new OvershootInterpolator(2.4f)).start();
        return super.onTouchEvent(e);
    }

    @Override
    protected void onDraw(Canvas c) {
        float cx = getWidth() / 2f, cy = dp(22), R = dp(21);
        int col = on ? onColor : 0xFFF4F6FA;
        bg.setColor(on ? (onColor & 0x00FFFFFF) | 0x40000000 : 0x2EFFFFFF);
        c.drawCircle(cx, cy, R, bg);
        ring.setColor(on ? (onColor & 0x00FFFFFF) | 0xB3000000 : 0x26FFFFFF);
        c.drawCircle(cx, cy, R, ring);
        g.setColor(col);
        gf.setColor(col);
        float s = dp(9);
        switch (glyph) {
            case GEAR:
                c.drawCircle(cx, cy, s * 0.42f, g);
                for (int k = 0; k < 8; k++) {
                    double a = k * Math.PI / 4;
                    c.drawLine(cx + (float) Math.cos(a) * s * 0.72f, cy + (float) Math.sin(a) * s * 0.72f,
                            cx + (float) Math.cos(a) * s * 1.02f, cy + (float) Math.sin(a) * s * 1.02f, g);
                }
                c.drawCircle(cx, cy, s * 0.72f, g);
                break;
            case MOON:
                p.reset();
                p.addCircle(cx, cy, s * 0.85f, Path.Direction.CW);
                Path cut = new Path();
                cut.addCircle(cx + s * 0.5f, cy - s * 0.4f, s * 0.7f, Path.Direction.CW);
                p.op(cut, Path.Op.DIFFERENCE);
                c.drawPath(p, gf);
                break;
            case CHAT:
                r.set(cx - s, cy - s * 0.8f, cx + s, cy + s * 0.55f);
                c.drawRoundRect(r, s * 0.5f, s * 0.5f, g);
                p.reset();
                p.moveTo(cx - s * 0.45f, cy + s * 0.55f);
                p.lineTo(cx - s * 0.65f, cy + s * 1.0f);
                p.lineTo(cx - s * 0.05f, cy + s * 0.55f);
                c.drawPath(p, g);
                c.drawCircle(cx - s * 0.45f, cy - s * 0.12f, dp(1.2f), gf);
                c.drawCircle(cx, cy - s * 0.12f, dp(1.2f), gf);
                c.drawCircle(cx + s * 0.45f, cy - s * 0.12f, dp(1.2f), gf);
                break;
            case HEADPHONES:
                r.set(cx - s, cy - s, cx + s, cy + s);
                c.drawArc(r, 180, 180, false, g);
                r.set(cx - s * 1.12f, cy - s * 0.05f, cx - s * 0.55f, cy + s * 0.9f);
                c.drawRoundRect(r, s * 0.2f, s * 0.2f, gf);
                r.set(cx + s * 0.55f, cy - s * 0.05f, cx + s * 1.12f, cy + s * 0.9f);
                c.drawRoundRect(r, s * 0.2f, s * 0.2f, gf);
                break;
            case PAW:
                r.set(cx - s * 0.6f, cy - s * 0.05f, cx + s * 0.6f, cy + s * 0.85f);
                c.drawOval(r, gf);
                c.drawCircle(cx - s * 0.75f, cy - s * 0.35f, s * 0.24f, gf);
                c.drawCircle(cx - s * 0.28f, cy - s * 0.75f, s * 0.25f, gf);
                c.drawCircle(cx + s * 0.28f, cy - s * 0.75f, s * 0.25f, gf);
                c.drawCircle(cx + s * 0.75f, cy - s * 0.35f, s * 0.24f, gf);
                break;
            default:
                for (int i = 0; i < 3; i++)
                    for (int j = 0; j < 3; j++)
                        c.drawCircle(cx + (i - 1) * s * 0.7f, cy + (j - 1) * s * 0.7f, dp(2), gf);
        }
        if (showLabel && label != null) {
            txt.setColor(on ? col : 0xB3F4F6FA);
            c.drawText(label, cx, cy + R + dp(16), txt);
        }
    }
}
