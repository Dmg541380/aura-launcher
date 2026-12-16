package com.aura.launcher;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.view.GestureDetector;
import android.view.MotionEvent;
import android.view.View;

import java.util.ArrayList;
import java.util.List;

/** Dock: cápsula de cristal translúcido con 4 apps, lupa suave al pasar el dedo y rebote al tocar. */
public class DockView extends View {
    public interface Listener {
        void onLaunch(AppInfo a, float cx, float cy);

        void onLong(AppInfo a, float cx, float cy);
    }

    static class Slot {
        AppInfo app;
        Bitmap icon;
        boolean recent;
        float scale = 1f;
        float cx;
        float use, useShown; // fracción de uso hoy (anillo)
        String time = "";
        float bounce; // rebote suave al soltar
    }

    private Slot pressedSlot;
    private int accent = 0;

    /** Acento del modo actual (línea de luz muy tenue arriba del vidrio). 0 = neutro. */
    public void setAccent(int a) {
        accent = a;
        shaderTop = -1;
        invalidate();
    }

    private final List<Slot> slots = new ArrayList<>();
    private int pinnedCount;
    private final Paint glass = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint edge = new Paint(Paint.ANTI_ALIAS_FLAG);
    private AeroGloss aero;
    private final Paint shine = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint icoP = new Paint(Paint.FILTER_BITMAP_FLAG | Paint.ANTI_ALIAS_FLAG);
    private final Paint dot = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint sep = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint tip = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint tipTxt = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF r = new RectF();
    private float touchX = -1;
    private boolean touching;
    private int lastIndex = -1;
    private Listener listener;
    private final GestureDetector gd;
    private int glassTop;
    private final Paint ring = new Paint(Paint.ANTI_ALIAS_FLAG);
    private LinearGradient glassShader, shineShader;
    private float shaderTop = -1, shaderL = -1, shaderR = -1;
    private boolean running;
    private final long t0 = System.currentTimeMillis();
    private java.util.Map<String, Long> usage;

    public DockView(Context c) {
        super(c);
        edge.setStyle(Paint.Style.STROKE);
        edge.setStrokeWidth(dp(1));
        edge.setColor(0x40FFFFFF);
        shine.setStyle(Paint.Style.STROKE);
        shine.setStrokeWidth(dp(1));
        dot.setColor(0xCCFFFFFF);
        sep.setColor(0x40FFFFFF);
        sep.setStrokeWidth(dp(1));
        tip.setColor(0xE6101318);
        tipTxt.setColor(0xFFF4F6FA);
        tipTxt.setTextSize(dp(12));
        tipTxt.setTextAlign(Paint.Align.CENTER);
        tipTxt.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        ring.setStyle(Paint.Style.STROKE);
        ring.setStrokeCap(Paint.Cap.ROUND);
        gd = new GestureDetector(c, new GestureDetector.SimpleOnGestureListener() {
            @Override
            public boolean onDown(MotionEvent e) {
                return true;
            }

            @Override
            public boolean onSingleTapUp(MotionEvent e) {
                Slot s = at(e.getX());
                if (s != null && listener != null) listener.onLaunch(s.app, s.cx, iconCy());
                return true;
            }

            @Override
            public void onLongPress(MotionEvent e) {
                Slot s = at(e.getX());
                if (s != null && listener != null) {
                    performHapticFeedback(android.view.HapticFeedbackConstants.LONG_PRESS);
                    touching = false;
                    listener.onLong(s.app, s.cx, iconCy());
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

    public void setApps(List<AppInfo> pinned, List<AppInfo> recent) {
        slots.clear();
        for (AppInfo a : pinned) add(a, false);
        pinnedCount = slots.size();
        for (AppInfo a : recent) add(a, true);
        applyUsage();
        invalidate();
    }

    private void add(AppInfo a, boolean recent) {
        final Slot s = new Slot();
        s.app = a;
        s.recent = recent;
        slots.add(s);
        IconCache.getStyled(a, IconCache.ST_GLASS, b -> {
            s.icon = b;
            invalidate();
        });
    }

    /** Tiempo de hoy por paquete: dibuja un anillo fino alrededor de cada ícono. */
    public void setUsage(java.util.Map<String, Long> m) {
        usage = m;
        applyUsage();
        invalidate();
    }

    private void applyUsage() {
        if (usage == null) return;
        long max = 1;
        for (Slot s : slots) {
            Long v = usage.get(s.app.pkg);
            if (v != null) max = Math.max(max, v);
        }
        max = Math.max(max, 30 * 60_000L);
        for (Slot s : slots) {
            Long v = usage.get(s.app.pkg);
            long t = v == null ? 0 : v;
            s.use = t < 60_000L ? 0 : Math.min(1f, t / (float) max);
            s.time = t < 60_000L ? "" : MainActivity.fmtShort(t);
        }
    }

    public void setRunning(boolean r) {
        running = r;
        if (r) postInvalidateOnAnimation();
    }

    public boolean isEmpty() {
        return slots.isEmpty();
    }

    float iconSize() {
        // con pocas apps (4) los íconos van más grandes
        float s = dp(slots.size() <= 4 ? 50 : 44) * Math.max(0.85f, Math.min(1.15f, IconCache.scale));
        int n = Math.max(1, slots.size());
        float maxS = (getWidth() - dp(30) - dp(14) - (n - 1) * gap()) / n;
        return getWidth() > 0 ? Math.min(s, maxS) : s;
    }

    float gap() {
        return dp(slots.size() <= 4 ? 20 : 12);
    }

    float iconCy() {
        return glassTop + dp(10) + iconSize() / 2f;
    }

    private Slot at(float x) {
        Slot best = null;
        float bd = Float.MAX_VALUE;
        for (Slot s : slots) {
            float d = Math.abs(s.cx - x);
            if (d < bd) {
                bd = d;
                best = s;
            }
        }
        return bd < iconSize() ? best : null;
    }

    @Override
    public boolean onTouchEvent(MotionEvent e) {
        gd.onTouchEvent(e);
        switch (e.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
            case MotionEvent.ACTION_MOVE:
                if (e.getActionMasked() == MotionEvent.ACTION_DOWN) {
                    Slot ps = at(e.getX());
                    pressedSlot = ps;
                }
                getParent().requestDisallowInterceptTouchEvent(true);
                touching = true;
                touchX = e.getX();
                Slot s = at(touchX);
                int idx = s == null ? -1 : slots.indexOf(s);
                if (idx != lastIndex && idx >= 0) performHapticFeedback(android.view.HapticFeedbackConstants.CLOCK_TICK);
                lastIndex = idx;
                postInvalidateOnAnimation();
                return true;
            case MotionEvent.ACTION_UP:
            case MotionEvent.ACTION_CANCEL:
                if (e.getActionMasked() == MotionEvent.ACTION_UP && pressedSlot != null) pressedSlot.bounce = 1f;
                pressedSlot = null;
                touching = false;
                lastIndex = -1;
                postInvalidateOnAnimation();
                return true;
        }
        return true;
    }

    @Override
    protected void onDraw(Canvas c) {
        float w = getWidth(), h = getHeight();
        int n = slots.size();
        if (n == 0) return;
        float is = iconSize(), g = gap();
        float sepW = (pinnedCount > 0 && pinnedCount < n) ? dp(14) : 0;
        float barW = n * is + (n - 1) * g + sepW + dp(32);
        float barH = is + dp(20);
        glassTop = (int) (h - barH - dp(4));
        float left = (w - barW) / 2f;

        // vidrio
        r.set(left, glassTop, left + barW, glassTop + barH);
        if (shaderTop != r.top || shaderL != r.left || shaderR != r.right) {
            shaderTop = r.top;
            shaderL = r.left;
            shaderR = r.right;
            glassShader = new LinearGradient(0, r.top, 0, r.bottom, 0x4214202E, 0x590A0F18, Shader.TileMode.CLAMP);
            int hl = accent != 0 ? (accent & 0x00FFFFFF) | 0x66000000 : 0x4DFFFFFF;
            shineShader = new LinearGradient(r.left, 0, r.right, 0,
                    new int[]{0x00FFFFFF, hl, 0x00FFFFFF}, null, Shader.TileMode.CLAMP);
        }
        glass.setShader(glassShader);
        float rad = barH / 2f;
        c.drawRoundRect(r, rad, rad, glass);
        if (aero == null) {
            aero = new AeroGloss(getResources().getDisplayMetrics().density);
            aero.strength = 0.3f;
        }
        aero.draw(c, r, rad);
        shine.setShader(shineShader);
        c.drawLine(r.left + rad, r.top + dp(1), r.right - rad, r.top + dp(1), shine);

        // posiciones base
        float x = left + dp(16) + is / 2f;
        for (int i = 0; i < n; i++) {
            if (i == pinnedCount && sepW > 0) {
                float sx = x - is / 2f + (sepW - g) / 2f;
                c.drawLine(sx, glassTop + dp(12), sx, glassTop + barH - dp(12), sep);
                x += sepW;
            }
            slots.get(i).cx = x;
            x += is + g;
        }

        // lupa
        boolean again = false;
        for (Slot s : slots) {
            float target = 1f;
            if (touching && touchX >= 0) {
                float d = (s.cx - touchX) / (is * 1.3f);
                target = 1f + 0.22f * (float) Math.exp(-d * d);
                if (s == pressedSlot) target -= 0.1f;
            }
            s.scale += (target - s.scale) * 0.3f;
            if (Math.abs(target - s.scale) > 0.003f) again = true;
        }

        float baseY = glassTop + dp(10) + is; // borde inferior del ícono
        float tt = (System.currentTimeMillis() - t0) / 1000f;
        Slot big = null;
        int idx = 0;
        ring.setStrokeWidth(dp(1.4f));
        for (Slot s : slots) {
            // rebote al soltar (resorte amortiguado, se apaga solo)
            float bnc = 0;
            if (s.bounce > 0.001f) {
                s.bounce *= 0.9f;
                bnc = (float) Math.sin((1 - s.bounce) * Math.PI * 3) * s.bounce * 0.08f;
                again = true;
            }
            float sz = is * (s.scale + bnc);
            float bob = 0;
            r.set(s.cx - sz / 2, baseY - sz + bob, s.cx + sz / 2, baseY + bob);
            if (s.icon != null) c.drawBitmap(s.icon, null, r, icoP);
            // anillo de uso de hoy
            s.useShown += (s.use - s.useShown) * 0.08f;
            if (Math.abs(s.use - s.useShown) > 0.002f) again = true;
            if (s.useShown > 0.01f) {
                float rr = sz / 2f + dp(2.6f);
                r.set(s.cx - rr, baseY - sz / 2f + bob - rr, s.cx + rr, baseY - sz / 2f + bob + rr);
                ring.setColor(0x14FFFFFF);
                c.drawArc(r, 0, 360, false, ring);
                ring.setColor(accent != 0 ? (accent & 0x00FFFFFF) | 0x99000000 : 0x8CFFFFFF);
                c.drawArc(r, -90, 360 * s.useShown, false, ring);
            }
            if (s.recent) c.drawCircle(s.cx, glassTop + barH - dp(4.5f), dp(2), dot);
            if (big == null || s.scale > big.scale) big = s;
            idx++;
        }
        if (touching && big != null && big.scale > 1.3f) {
            String t = big.time.isEmpty() ? big.app.label : big.app.label + " · " + big.time;
            float tw = tipTxt.measureText(t) + dp(20);
            float ty = baseY - is * big.scale - dp(10);
            r.set(big.cx - tw / 2, ty - dp(26), big.cx + tw / 2, ty);
            r.offset(Math.max(0, -r.left + dp(4)) - Math.max(0, r.right - w + dp(4)), 0);
            c.drawRoundRect(r, dp(13), dp(13), tip);
            c.drawText(t, r.centerX(), r.centerY() - (tipTxt.ascent() + tipTxt.descent()) / 2, tipTxt);
        }
        // sin redibujo continuo: solo mientras hay animación real
        if (again) postInvalidateOnAnimation();
    }
}
