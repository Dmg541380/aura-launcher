package com.aura.launcher;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.view.HapticFeedbackConstants;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewConfiguration;
import android.view.animation.DecelerateInterpolator;
import android.view.animation.OvershootInterpolator;

import java.util.ArrayList;
import java.util.List;

/**
 * Panel lateral de IA (borde derecho): cápsula de cristal oscuro, delgada y flotante,
 * un anillo fino por IA con su ícono adentro y el % debajo, y el engranaje abajo.
 * Se arrastra hacia arriba/abajo, se esconde deslizando a la derecha y se saca desde la manija.
 */
public class EdgeAiView extends View {
    private AeroGloss aero;
    private final android.graphics.RectF aeroB = new android.graphics.RectF();
    public interface Listener {
        void onItem(AiRingsView.Item it);

        void onLong(AiRingsView.Item it);

        void onGear();

        void onToggle(boolean open);

        void onMoved(float y);
    }

    final List<AiRingsView.Item> items = new ArrayList<>();
    private final Paint body = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint rim = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint track = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint arc = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint glow = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint ico = new Paint(Paint.FILTER_BITMAP_FLAG | Paint.ANTI_ALIAS_FLAG);
    private final Paint txt = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint gear = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint handle = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path shape = new Path();
    private final Path tmp = new Path();
    private final RectF r = new RectF();
    private Listener listener;
    private float openA = 1f;
    private boolean open = true;
    private ValueAnimator anim;
    private final float slop;
    private float downX, downY, downRawY, startTY;
    private boolean dragY, dragX, longFired;
    private int pressed = -2;
    private final Runnable longPress = () -> {
        if (pressed >= 0 && pressed < items.size() && listener != null && !dragX && !dragY) {
            longFired = true;
            performHapticFeedback(HapticFeedbackConstants.LONG_PRESS);
            listener.onLong(items.get(pressed));
        }
    };

    public EdgeAiView(Context c) {
        super(c);
        slop = ViewConfiguration.get(c).getScaledTouchSlop();
        body.setColor(0xA60A0E16);
        rim.setStyle(Paint.Style.STROKE);
        rim.setStrokeWidth(dp(1));
        track.setStyle(Paint.Style.STROKE);
        track.setColor(0x2EFFFFFF);
        arc.setStyle(Paint.Style.STROKE);
        arc.setStrokeCap(Paint.Cap.ROUND);
        glow.setStyle(Paint.Style.STROKE);
        glow.setStrokeCap(Paint.Cap.ROUND);
        txt.setColor(0xFFF4F6FA);
        txt.setTextAlign(Paint.Align.CENTER);
        txt.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        gear.setColor(0xFFF4F6FA);
        gear.setStyle(Paint.Style.STROKE);
        handle.setColor(0x8CFFFFFF);
        setElevation(0);
    }

    private float dp(float v) {
        return v * getResources().getDisplayMetrics().density;
    }

    public void setListener(Listener l) {
        listener = l;
    }

    float panelW() {
        return dp(50);
    }

    /** Separación del borde: el panel flota, no va pegado a la pantalla. */
    float margin() {
        return dp(10);
    }

    float fillet() {
        return dp(12);
    }

    float slot() {
        return dp(64);
    }

    private float left() {
        return getWidth() - margin() - panelW();
    }

    /** Alto que necesita la vista para n IA. */
    int wantedHeight(int n) {
        return (int) (fillet() * 2 + dp(10) + Math.max(1, n) * slot() + dp(52));
    }

    public void setItems(List<AiRingsView.Item> l) {
        for (AiRingsView.Item n : l)
            for (AiRingsView.Item o : items)
                if (o.app.pkg.equals(n.app.pkg)) {
                    n.shown = o.shown;
                    if (n.icon == null) n.icon = o.icon;
                }
        items.clear();
        items.addAll(l);
        int h = wantedHeight(items.size());
        if (getLayoutParams() != null && getLayoutParams().height != h) {
            getLayoutParams().height = h;
            requestLayout();
        }
        postInvalidateOnAnimation();
    }

    public void replay() {
        for (AiRingsView.Item it : items) it.shown = 0;
        postInvalidateOnAnimation();
    }

    public boolean isOpen() {
        return open;
    }

    public void setOpen(boolean o, boolean animate) {
        open = o;
        if (anim != null) anim.cancel();
        if (!animate) {
            openA = o ? 1 : 0;
            invalidate();
            return;
        }
        anim = ValueAnimator.ofFloat(openA, o ? 1 : 0);
        anim.setDuration(o ? 460 : 300);
        anim.setInterpolator(o ? new OvershootInterpolator(0.6f) : new DecelerateInterpolator(2f));
        anim.addUpdateListener(a -> {
            openA = (float) a.getAnimatedValue();
            invalidate();
        });
        anim.start();
        if (o) replay();
    }

    @Override
    protected void onSizeChanged(int w, int h, int ow, int oh) {
        buildShape(w, h);
    }

    private float top() {
        return fillet();
    }

    private float bottom() {
        return getHeight() - fillet();
    }

    private float gearCy() {
        return bottom() - dp(24);
    }

    private void buildShape(float w, float h) {
        float W = panelW(), L = w - margin() - W;
        float tp = top(), bt = bottom();
        r.set(L, tp, L + W, bt);
        shape.reset();
        shape.addRoundRect(r, W / 2f, W / 2f, Path.Direction.CW);
        rim.setShader(new LinearGradient(0, tp, 0, bt, new int[]{0x33FFFFFF, 0x0AFFFFFF, 0x1AFFFFFF}, null, Shader.TileMode.CLAMP));
    }

    private float centerX() {
        return left() + panelW() / 2f;
    }

    private float ringCy(int i) {
        return top() + dp(10) + slot() * i + dp(24);
    }

    private int hit(float ex, float ey) {
        float dx = (1 - openA) * (panelW() + margin() + dp(20));
        ex -= dx;
        if (ex < left() - dp(6)) return -2;
        if (Math.abs(ey - gearCy()) < dp(20)) return -1;
        for (int i = 0; i < items.size(); i++)
            if (Math.abs(ey - ringCy(i)) < slot() / 2f) return i;
        return -2;
    }

    private boolean onHandle(float ex, float ey) {
        return ex > getWidth() - dp(30) && Math.abs(ey - getHeight() / 2f) < dp(70);
    }

    @Override
    public boolean onTouchEvent(MotionEvent e) {
        float ex = e.getX(), ey = e.getY();
        switch (e.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                if (!open && !onHandle(ex, ey)) return false;
                if (open) {
                    // fuera del panel: deja pasar el toque
                    float dx = (1 - openA) * (panelW() + margin() + dp(20));
                    if (ex - dx < left() - dp(8) || ey < top() - dp(4) || ey > getHeight() - dp(2)) return false;
                }
                downX = ex;
                downY = ey;
                downRawY = e.getRawY();
                startTY = getTranslationY();
                dragX = dragY = longFired = false;
                pressed = open ? hit(ex, ey) : -3;
                if (pressed >= 0) postDelayed(longPress, 480);
                getParent().requestDisallowInterceptTouchEvent(true);
                invalidate();
                return true;
            case MotionEvent.ACTION_MOVE: {
                float mx = ex - downX, my = e.getRawY() - downRawY;
                if (!dragX && !dragY) {
                    if (Math.abs(mx) > slop * 1.5f && Math.abs(mx) > Math.abs(my)) dragX = true;
                    else if (Math.abs(my) > slop * 1.5f) dragY = true;
                    if (dragX || dragY) {
                        removeCallbacks(longPress);
                        pressed = -2;
                        invalidate();
                    }
                }
                if (dragY) {
                    View p = (View) getParent();
                    float lo = -getTop() + dp(70), hi = p.getHeight() - getBottom() - dp(110);
                    setTranslationY(Math.max(lo, Math.min(hi, startTY + my)));
                }
                if (dragX) {
                    float f = open ? Math.max(0, Math.min(1, 1 - mx / (panelW() + margin() + dp(20))))
                            : Math.max(0, Math.min(1, -mx / (panelW() + margin() + dp(20))));
                    if (anim != null) anim.cancel();
                    openA = f;
                    invalidate();
                }
                return true;
            }
            case MotionEvent.ACTION_UP:
                removeCallbacks(longPress);
                if (dragX) {
                    boolean o = openA > 0.5f;
                    setOpen(o, true);
                    performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK);
                    if (listener != null) listener.onToggle(o);
                } else if (dragY) {
                    if (listener != null) listener.onMoved(getTranslationY());
                } else if (!longFired) {
                    if (!open) {
                        setOpen(true, true);
                        performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK);
                        if (listener != null) listener.onToggle(true);
                    } else if (listener != null) {
                        int h = hit(ex, ey);
                        if (h == -1 && pressed == -1) {
                            performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK);
                            listener.onGear();
                        } else if (h >= 0 && h == pressed) {
                            performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK);
                            listener.onItem(items.get(h));
                        }
                    }
                }
                pressed = -2;
                invalidate();
                return true;
            case MotionEvent.ACTION_CANCEL:
                removeCallbacks(longPress);
                if (dragX) setOpen(open, true);
                pressed = -2;
                invalidate();
                return true;
        }
        return true;
    }

    @Override
    protected void onDraw(Canvas c) {
        float w = getWidth(), h = getHeight();
        if (w == 0) return;
        // manija cuando está escondido
        if (openA < 0.98f) {
            float a = 1 - openA;
            handle.setAlpha((int) (140 * a));
            r.set(w - dp(7), h / 2f - dp(34), w - dp(2), h / 2f + dp(34));
            c.drawRoundRect(r, dp(3), dp(3), handle);
        }
        if (openA <= 0.01f) return;
        float dx = (1 - openA) * (panelW() + margin() + dp(20));
        c.save();
        c.translate(dx, 0);
        // cristal oscuro translúcido, con una sombra muy suave debajo (flota)
        c.drawPath(shape, body);
        c.drawPath(shape, rim);
        if (aero == null) {
            aero = new AeroGloss(getResources().getDisplayMetrics().density);
            aero.strength = 0.3f;
        }
        shape.computeBounds(aeroB, true);
        aero.draw(c, shape, aeroB, panelW() / 2f);

        float R = dp(14.5f), sw = dp(2.6f);
        track.setStrokeWidth(sw);
        arc.setStrokeWidth(sw);
        glow.setStrokeWidth(sw * 2.8f);
        txt.setTextSize(dp(10.5f));
        float cx = centerX();
        boolean again = false;
        for (int i = 0; i < items.size(); i++) {
            AiRingsView.Item it = items.get(i);
            it.shown += (it.target - it.shown) * 0.07f;
            if (Math.abs(it.target - it.shown) > 0.002f) again = true;
            float cy = ringCy(i);
            // entrada escalonada al abrir
            float st = Math.max(0, Math.min(1, openA * 1.6f - i * 0.18f));
            float s = (pressed == i ? 0.9f : 1f) * (0.85f + 0.15f * st);
            int alpha = (int) (255 * st);
            arc.setAlpha(alpha);
            track.setAlpha((int) (46 * st));
            ico.setAlpha(alpha);
            txt.setAlpha((int) (200 * st));
            c.save();
            c.scale(s, s, cx, cy);
            c.drawCircle(cx, cy, R, track);
            r.set(cx - R, cy - R, cx + R, cy + R);
            float sweep = Math.max(3, 360 * Math.min(1f, it.shown));
            arc.setColor(it.color);
            arc.setAlpha(alpha);
            c.drawArc(r, -90, sweep, false, arc);
            if (it.shown > 1f) {
                arc.setColor(AuriPainter.mix(it.color, 0xFFFFFFFF, 0.45f));
                c.drawArc(r, -90, 360 * Math.min(1f, it.shown - 1f), false, arc);
            }
            Bitmap b = it.icon;
            if (b != null) {
                float is = R * 1.08f;
                r.set(cx - is / 2, cy - is / 2, cx + is / 2, cy + is / 2);
                c.drawBitmap(b, null, r, ico);
            }
            c.restore();
            c.drawText(it.pct, cx, cy + R + sw + dp(13), txt);
        }
        if (items.isEmpty()) {
            txt.setTextSize(dp(20));
            c.drawText("✦", cx, ringCy(0) + dp(7), txt);
        }

        // engranaje (dentro de la cápsula, abajo)
        float gx = centerX(), gy = gearCy();
        float s = (pressed == -1 ? 0.88f : 1f) * 0.8f;
        gear.setAlpha((int) (170 * openA));
        c.save();
        c.scale(s, s, gx, gy);
        gear.setStrokeWidth(dp(2));
        c.drawCircle(gx, gy, dp(5.5f), gear);
        gear.setStrokeWidth(dp(3));
        gear.setStrokeCap(Paint.Cap.ROUND);
        for (int k = 0; k < 8; k++) {
            double a = k * Math.PI / 4;
            float x1 = gx + (float) Math.cos(a) * dp(8.5f), y1 = gy + (float) Math.sin(a) * dp(8.5f);
            float x2 = gx + (float) Math.cos(a) * dp(10.5f), y2 = gy + (float) Math.sin(a) * dp(10.5f);
            c.drawLine(x1, y1, x2, y2, gear);
        }
        gear.setStrokeWidth(dp(2));
        c.drawCircle(gx, gy, dp(8.5f), gear);
        c.restore();
        c.restore();
        if (again) postInvalidateOnAnimation();
    }
}
