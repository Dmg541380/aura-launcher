package com.aura.launcher;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.os.SystemClock;
import android.view.HapticFeedbackConstants;
import android.view.MotionEvent;
import android.view.VelocityTracker;
import android.view.View;
import android.view.ViewConfiguration;
import android.view.animation.PathInterpolator;
import android.widget.OverScroller;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.HashMap;
import java.util.List;

/**
 * Aura 5 · menú de apps vertical "en cursiva": el día escrito a mano, la hora, la fecha y la batería, y debajo
 * la lista de apps con íconos de línea blancos y su nombre al lado, flotando sobre el fondo difuminado.
 * Todo se dibuja aquí (sin una vista por fila): poco RAM y desplazamiento fluido.
 */
public class CursiveDrawerView extends View {
    public interface Listener {
        void onLaunch(AppInfo a, float x, float y);

        void onLong(AppInfo a, float x, float y);

        void onSearch();

        void onClose();
    }

    private static final String[] DAYS = {"Dom.", "Lun.", "Mar.", "Mié.", "Jue.", "Vie.", "Sáb."};
    private static final String[] MONTHS = {"Ene", "Feb", "Mar", "Abr", "May", "Jun", "Jul", "Ago", "Sep", "Oct", "Nov", "Dic"};
    private static final PathInterpolator EASE = new PathInterpolator(0.2f, 0.8f, 0.2f, 1f);
    private static final PathInterpolator WRITE = new PathInterpolator(0.55f, 0.05f, 0.35f, 1f);

    private final float d;
    private final Paint tp = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.SUBPIXEL_TEXT_FLAG);
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF r = new RectF();
    private final Path bolt = new Path();
    private final OverScroller scroller;
    private VelocityTracker vt;
    private final int touchSlop, minFling, maxFling;
    private final List<AppInfo> apps = new ArrayList<>();
    private final HashMap<String, Bitmap> mono = new HashMap<>();
    private final HashMap<String, Boolean> asked = new HashMap<>();
    private Listener listener;
    private Typeface script, mont, montM;

    private float scrollY, downX, downY, lastY, pressK;
    private int pressed = -1, batt = 100;
    private boolean dragging, charging, fast, longFired;
    private long enterAt = -1, pressAt;
    private float insetTop, insetBottom;
    private int ink = 0xFFFFFFFF, shadow = 0x59000000;

    private final Runnable longRun = () -> {
        if (pressed < 0 || pressed >= apps.size()) return;
        longFired = true;
        performHapticFeedback(HapticFeedbackConstants.LONG_PRESS);
        if (listener != null) listener.onLong(apps.get(pressed), downX, downY);
    };
    private final Runnable tick = new Runnable() {
        @Override
        public void run() {
            invalidate();
            long now = System.currentTimeMillis();
            postDelayed(this, 60_000 - now % 60_000 + 50);
        }
    };

    public CursiveDrawerView(Context c) {
        super(c);
        d = c.getResources().getDisplayMetrics().density;
        Fx.init(c);
        IconPack.init(c);
        script = Fx.f("sacramento_400");
        if (script == null) script = Typeface.create("cursive", Typeface.NORMAL);
        mont = Fx.f("montserrat_400");
        montM = Fx.f("montserrat_500");
        if (mont == null) mont = Typeface.create("sans-serif-light", Typeface.NORMAL);
        if (montM == null) montM = mont;
        scroller = new OverScroller(c, new PathInterpolator(0.1f, 0.7f, 0.1f, 1f));
        ViewConfiguration vc = ViewConfiguration.get(c);
        touchSlop = vc.getScaledTouchSlop();
        minFling = vc.getScaledMinimumFlingVelocity();
        maxFling = vc.getScaledMaximumFlingVelocity();
        setClickable(true);
        applyTheme();
    }

    public void setListener(Listener l) {
        listener = l;
    }

    /** En modo claro el texto va en tinta oscura con un halo claro; en oscuro, blanco con sombra suave. */
    public void applyTheme() {
        ink = Theme.light ? 0xFF14161B : 0xFFFFFFFF;
        shadow = Theme.light ? 0x66FFFFFF : 0x66000000;
        if (icons != null) icons.evictAll();
        invalidate();
    }

    public void setInsets(float top, float bottom) {
        insetTop = top;
        insetBottom = bottom;
        invalidate();
    }

    public void setBattery(int pct, boolean chg) {
        batt = pct;
        charging = chg;
        invalidate();
    }

    public void setApps(List<AppInfo> l) {
        apps.clear();
        apps.addAll(l);
        scrollY = Math.max(0, Math.min(scrollY, maxScroll()));
        invalidate();
    }

    /** Entrada: el día se escribe a mano de izquierda a derecha y las filas suben en cascada. */
    public void play() {
        scroller.forceFinished(true);
        scrollY = 0;
        enterAt = SystemClock.uptimeMillis();
        pressed = -1;
        invalidate();
    }

    @Override
    protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        removeCallbacks(tick);
        post(tick);
    }

    @Override
    protected void onDetachedFromWindow() {
        removeCallbacks(tick);
        removeCallbacks(longRun);
        super.onDetachedFromWindow();
    }

    // ───────── medidas ─────────

    private float padL() {
        return Math.max(30 * d, getWidth() * 0.13f);
    }

    private float headTop() {
        return insetTop + 58 * d;
    }

    private float rowsTop() {
        return headTop() + 150 * d;
    }

    private float rowH() {
        return 70 * d;
    }

    /** Ancho del panel esmerilado (como en tu imagen: cubre casi todo, deja ver el fondo a la derecha). */
    private float panelW() {
        return getWidth() * 0.78f;
    }

    private float maxScroll() {
        float content = rowsTop() + apps.size() * rowH() + insetBottom + 60 * d;
        return Math.max(0, content - getHeight());
    }

    private int rowAt(float y) {
        float yy = y + scrollY - rowsTop();
        if (yy < 0) return -1;
        int i = (int) (yy / rowH());
        return i >= 0 && i < apps.size() ? i : -1;
    }

    // ───────── dibujo ─────────

    private static int scaleA(int col, float a) {
        return (Math.round((col >>> 24) * a) << 24) | (col & 0xFFFFFF);
    }

    private static float clamp(float v) {
        return v < 0 ? 0 : v > 1 ? 1 : v;
    }

    @Override
    protected void onDraw(Canvas c) {
        if (getWidth() == 0) return;
        if (scroller.computeScrollOffset()) {
            scrollY = scroller.getCurrY();
            postInvalidateOnAnimation();
        }
        long now = SystemClock.uptimeMillis();
        float et = enterAt < 0 ? 10f : (now - enterAt) / 1000f;
        boolean animating = et < 1.6f;
        float W = getWidth(), L = padL();

        // ── panel esmerilado a la izquierda, con borde suave ──
        float pw = panelW();
        float pe = EASE.getInterpolation(clamp(et / 0.45f));
        c.save();
        c.translate(-(1 - pe) * pw * 0.12f, 0);
        p.setStyle(Paint.Style.FILL);
        p.clearShadowLayer();
        p.setShader(new android.graphics.LinearGradient(pw - 18 * d, 0, pw + 16 * d, 0, (int) (0x2E * pe) << 24, 0, android.graphics.Shader.TileMode.CLAMP));
        p.setColor(0xFF000000);
        c.drawRect(pw - 18 * d, 0, pw + 16 * d, getHeight(), p);
        int top0 = Theme.light ? 0x59FFFFFF : 0x38D9DDD2, bot0 = Theme.light ? 0x40FFFFFF : 0x24C9CEC2;
        p.setShader(new android.graphics.LinearGradient(0, 0, 0, getHeight(), scaleA(top0, pe), scaleA(bot0, pe), android.graphics.Shader.TileMode.CLAMP));
        c.drawRect(0, 0, pw, getHeight(), p);
        p.setShader(null);
        p.setColor(Theme.light ? 0x40FFFFFF : 0x24FFFFFF);
        p.setAlpha((int) (p.getAlpha() * pe));
        c.drawRect(pw - Math.max(1f, d * 0.6f), 0, pw, getHeight(), p);
        c.restore();

        tp.setShadowLayer(9 * d, 0, 2 * d, shadow);
        // ── encabezado ──
        Calendar k = Calendar.getInstance();
        float hy = headTop() - scrollY;
        String day = DAYS[k.get(Calendar.DAY_OF_WEEK) - 1];
        tp.setTypeface(script);
        tp.setTextSize(104 * d);
        tp.setTextAlign(Paint.Align.LEFT);
        tp.setColor(ink);
        float dayW = tp.measureText(day);
        float write = WRITE.getInterpolation(clamp((et - 0.05f) / 0.75f));
        if (write > 0) {
            c.save();
            // la "pluma": se descubre de izquierda a derecha con un borde suave
            c.clipRect(L - 14 * d, hy - 14 * d, L - 14 * d + (dayW + 50 * d) * write, hy + 120 * d);
            float lift = (1 - write) * 6 * d;
            c.drawText(day, L - 4 * d, hy + 84 * d + lift, tp);
            c.restore();
        }
        float sub = EASE.getInterpolation(clamp((et - 0.35f) / 0.5f));
        if (sub > 0) {
            int h = k.get(Calendar.HOUR_OF_DAY), m = k.get(Calendar.MINUTE);
            boolean h24 = android.text.format.DateFormat.is24HourFormat(getContext());
            int hh = h24 ? h : (h % 12 == 0 ? 12 : h % 12);
            String line = hh + ":" + (m < 10 ? "0" : "") + m + "  ·  " + MONTHS[k.get(Calendar.MONTH)] + " " + k.get(Calendar.DAY_OF_MONTH) + "  ·  ";
            tp.setTypeface(mont);
            tp.setTextSize(16.5f * d);
            tp.setLetterSpacing(0.02f);
            tp.setColor(ink);
            tp.setAlpha((int) (235 * sub));
            float y = hy + 124 * d + (1 - sub) * 10 * d;
            c.drawText(line, L, y, tp);
            float bx = L + tp.measureText(line);
            // rayo de carga o pila
            p.setShadowLayer(6 * d, 0, 1.5f * d, shadow);
            p.setStyle(Paint.Style.FILL);
            p.setColor(charging ? 0xFF7CF29C : ink);
            p.setAlpha((int) (235 * sub));
            if (charging) {
                float s = 13 * d, x0 = bx, y0 = y - s * 0.92f;
                bolt.reset();
                bolt.moveTo(x0 + s * 0.58f, y0);
                bolt.lineTo(x0 + s * 0.12f, y0 + s * 0.58f);
                bolt.lineTo(x0 + s * 0.44f, y0 + s * 0.58f);
                bolt.lineTo(x0 + s * 0.3f, y0 + s);
                bolt.lineTo(x0 + s * 0.78f, y0 + s * 0.38f);
                bolt.lineTo(x0 + s * 0.46f, y0 + s * 0.38f);
                bolt.close();
                c.drawPath(bolt, p);
                bx += s * 0.95f;
            } else {
                float bw = 20 * d, bh = 10 * d, by = y - bh - 1.5f * d;
                p.setStyle(Paint.Style.STROKE);
                p.setStrokeWidth(1.3f * d);
                r.set(bx, by, bx + bw, by + bh);
                c.drawRoundRect(r, 2.5f * d, 2.5f * d, p);
                p.setStyle(Paint.Style.FILL);
                r.set(bx + bw + 0.8f * d, by + bh * 0.3f, bx + bw + 2.6f * d, by + bh * 0.7f);
                c.drawRoundRect(r, d, d, p);
                if (batt <= 20) p.setColor(0xFFFF5A5F);
                p.setAlpha((int) (235 * sub));
                r.set(bx + 2 * d, by + 2 * d, bx + 2 * d + (bw - 4 * d) * Math.max(0.06f, batt / 100f), by + bh - 2 * d);
                c.drawRoundRect(r, 1.2f * d, 1.2f * d, p);
                bx += bw + 7 * d;
            }
            p.clearShadowLayer();
            tp.setAlpha((int) (235 * sub));
            c.drawText(batt + "%", bx, y, tp);
            tp.setLetterSpacing(0);
            // buscar
            float sx = pw - 30 * d, sy = hy + 10 * d;
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(1.9f * d);
            p.setStrokeCap(Paint.Cap.ROUND);
            p.setColor(ink);
            p.setAlpha((int) (210 * sub));
            p.setShadowLayer(6 * d, 0, 1.5f * d, shadow);
            c.drawCircle(sx - 2 * d, sy - 2 * d, 8 * d, p);
            c.drawLine(sx + 4 * d, sy + 4 * d, sx + 9.5f * d, sy + 9.5f * d, p);
            p.clearShadowLayer();
            p.setStyle(Paint.Style.FILL);
        }

        // ── filas ──
        float top = rowsTop() - scrollY, rh = rowH();
        int first = Math.max(0, (int) ((scrollY - rowsTop()) / rh) - 1);
        int last = Math.min(apps.size() - 1, (int) ((scrollY - rowsTop() + getHeight()) / rh) + 1);
        float icS = 33 * d, icX = W * 0.2f, txX = W * 0.335f;
        tp.setTypeface(mont);
        tp.setTextSize(17.5f * d);
        tp.setLetterSpacing(0.01f);
        long pt = now - pressAt;
        float pk = pressed >= 0 ? EASE.getInterpolation(clamp(pt / 180f)) : 0;
        for (int i = first; i <= last; i++) {
            AppInfo a = apps.get(i);
            float cy = top + i * rh + rh / 2f;
            int vis = i - first;
            float e = EASE.getInterpolation(clamp((et - 0.45f - Math.min(vis, 14) * 0.045f) / 0.55f));
            if (e <= 0) continue;
            float dy = (1 - e) * 26 * d;
            float sx = i == pressed ? pk * 7 * d : 0;
            int alpha = (int) (255 * e);
            // halo al tocar
            if (i == pressed && pk > 0) {
                p.setStyle(Paint.Style.FILL);
                p.setColor(Theme.light ? 0x14000000 : 0x1FFFFFFF);
                p.setAlpha((int) (p.getAlpha() * pk));
                r.set(icX - icS, cy - rh * 0.4f, pw - 12 * d, cy + rh * 0.4f);
                c.drawRoundRect(r, rh * 0.42f, rh * 0.42f, p);
            }
            // ícono de línea (ya con su sombra suave, guardado listo para dibujar)
            Bitmap ib = iconFor(a, icS);
            float sc = 0.7f + 0.3f * e;
            c.save();
            c.translate(sx, dy);
            c.scale(sc, sc, icX, cy);
            if (ib != null) {
                bp.setAlpha(alpha);
                c.drawBitmap(ib, icX - ib.getWidth() / 2f, cy - ib.getHeight() / 2f, bp);
            }
            c.restore();
            // nombre
            tp.setColor(ink);
            tp.setAlpha(alpha);
            String name = a.label == null ? "" : a.label;
            float maxW = pw - txX - 16 * d;
            if (tp.measureText(name) > maxW) {
                int n = tp.breakText(name, true, maxW - tp.measureText("…"), null);
                name = name.substring(0, Math.max(1, n)) + "…";
            }
            c.drawText(name, txX + sx, cy + 6 * d + dy, tp);
        }
        tp.setLetterSpacing(0);
        tp.clearShadowLayer();

        // ── barra rápida A–Z (solo mientras se arrastra por el borde) ──
        if (fast && !apps.isEmpty()) {
            float ms = maxScroll();
            float frac = ms <= 0 ? 0 : scrollY / ms;
            float th = getHeight() - insetTop - insetBottom - 160 * d;
            float ty = insetTop + 80 * d + th * frac;
            int ci = rowAt(getHeight() / 2f);
            if (ci < 0) ci = Math.min(apps.size() - 1, Math.max(0, (int) ((scrollY + getHeight() / 2f - rowsTop()) / rh)));
            String letter = apps.get(ci).section == null ? "#" : apps.get(ci).section;
            p.setStyle(Paint.Style.FILL);
            p.setColor(Theme.light ? 0xF2FFFFFF : 0xE6202329);
            p.setShadowLayer(14 * d, 0, 4 * d, 0x40000000);
            c.drawCircle(W - 84 * d, ty, 30 * d, p);
            p.clearShadowLayer();
            tp.setTypeface(montM);
            tp.setTextSize(26 * d);
            tp.setTextAlign(Paint.Align.CENTER);
            tp.setColor(Theme.light ? 0xFF14161B : 0xFFFFFFFF);
            c.drawText(letter, W - 84 * d, ty + 9 * d, tp);
            tp.setTextAlign(Paint.Align.LEFT);
            p.setColor(ink);
            p.setAlpha(90);
            r.set(W - 7 * d, insetTop + 80 * d, W - 4 * d, insetTop + 80 * d + th);
            c.drawRoundRect(r, 2 * d, 2 * d, p);
            p.setAlpha(230);
            r.set(W - 8 * d, ty - 18 * d, W - 3 * d, ty + 18 * d);
            c.drawRoundRect(r, 3 * d, 3 * d, p);
        }
        if (animating || (pressed >= 0 && pt < 200)) postInvalidateOnAnimation();
    }

    private final Paint bp = new Paint(Paint.FILTER_BITMAP_FLAG);
    private final android.util.LruCache<String, Bitmap> icons = new android.util.LruCache<>(48);
    private android.graphics.BlurMaskFilter blur;

    /** Glifo de línea con sombra difusa, dibujado una sola vez por app y color. */
    private Bitmap iconFor(AppInfo a, float icS) {
        Bitmap mb = monoFor(a);
        String key = a.pkg + "|" + a.label + "|" + ink + "|" + (mb != null);
        Bitmap b = icons.get(key);
        if (b != null) return b;
        int pad = (int) (10 * d), sz = (int) (icS * 1.25f) + pad * 2;
        try {
            Bitmap g = Bitmap.createBitmap(sz, sz, Bitmap.Config.ARGB_8888);
            Canvas gc = new Canvas(g);
            IconPack.mark(gc, a.pkg, a.label, a.category, mb, mb != null && IconCache.isMono(a, (int) (40 * d)), true, sz / 2f, sz / 2f, icS, ink);
            if (blur == null) blur = new android.graphics.BlurMaskFilter(5 * d, android.graphics.BlurMaskFilter.Blur.NORMAL);
            Paint sp = new Paint();
            sp.setMaskFilter(blur);
            int[] off = new int[2];
            Bitmap sh = g.extractAlpha(sp, off);
            b = Bitmap.createBitmap(sz, sz, Bitmap.Config.ARGB_8888);
            Canvas bc = new Canvas(b);
            Paint shp = new Paint(Paint.FILTER_BITMAP_FLAG);
            shp.setColor(shadow);
            bc.drawBitmap(sh, off[0], off[1] + 1.5f * d, shp);
            bc.drawBitmap(g, 0, 0, null);
            sh.recycle();
            g.recycle();
            icons.put(key, b);
        } catch (Throwable oom) {
            return null;
        }
        return b;
    }

    private Bitmap monoFor(final AppInfo a) {
        Bitmap b = mono.get(a.pkg);
        if (b != null || asked.containsKey(a.pkg)) return b;
        asked.put(a.pkg, true);
        IconCache.mono(a, (int) (40 * d), bm -> {
            if (bm != null) mono.put(a.pkg, bm);
            invalidate();
        });
        return null;
    }

    /** Libera los íconos cuando se cierra el cajón (IconCache conserva los recientes). */
    public void trim() {
        mono.clear();
        asked.clear();
        icons.evictAll();
    }

    // ───────── toque ─────────

    @Override
    public boolean onTouchEvent(MotionEvent e) {
        if (vt == null) vt = VelocityTracker.obtain();
        vt.addMovement(e);
        float x = e.getX(), y = e.getY();
        switch (e.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                scroller.forceFinished(true);
                downX = x;
                downY = y;
                lastY = y;
                dragging = false;
                longFired = false;
                fast = x > getWidth() - 34 * d && y > insetTop + 70 * d;
                if (fast) {
                    getParent().requestDisallowInterceptTouchEvent(true);
                    fastTo(y);
                    return true;
                }
                pressed = rowAt(y);
                pressAt = SystemClock.uptimeMillis();
                if (pressed >= 0) postDelayed(longRun, 430);
                invalidate();
                return true;
            case MotionEvent.ACTION_MOVE: {
                if (fast) {
                    fastTo(y);
                    return true;
                }
                if (!dragging && Math.abs(y - downY) > touchSlop) {
                    dragging = true;
                    removeCallbacks(longRun);
                    pressed = -1;
                    getParent().requestDisallowInterceptTouchEvent(true);
                }
                if (dragging) {
                    float dy = lastY - y;
                    float ms = maxScroll();
                    // borde elástico: al pasar del tope cuesta más
                    if (scrollY < 0 || scrollY > ms) dy *= 0.42f;
                    scrollY += dy;
                    // tirar hacia abajo desde arriba cierra el cajón
                    invalidate();
                }
                lastY = y;
                return true;
            }
            case MotionEvent.ACTION_UP: {
                removeCallbacks(longRun);
                if (fast) {
                    fast = false;
                    invalidate();
                    return true;
                }
                if (dragging) {
                    vt.computeCurrentVelocity(1000, maxFling);
                    float v = -vt.getYVelocity();
                    float ms = maxScroll();
                    if (scrollY < -110 * d && listener != null) {
                        listener.onClose();
                    } else if (scrollY < 0 || scrollY > ms) {
                        scroller.springBack(0, (int) scrollY, 0, 0, 0, (int) ms);
                    } else if (Math.abs(v) > minFling) {
                        scroller.fling(0, (int) scrollY, 0, (int) v, 0, 0, 0, (int) ms, 0, (int) (60 * d));
                    }
                    pressed = -1;
                    invalidate();
                } else if (!longFired) {
                    float hy = headTop() - scrollY;
                    if (x > panelW() - 62 * d && x < panelW() && y > hy - 22 * d && y < hy + 42 * d) {
                        performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY);
                        if (listener != null) listener.onSearch();
                    } else if (x > panelW() + 6 * d && listener != null) {
                        // tocar el fondo nítido de la derecha cierra el menú
                        listener.onClose();
                    } else if (pressed >= 0 && pressed == rowAt(y) && listener != null) {
                        performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY);
                        final AppInfo a = apps.get(pressed);
                        final float lx = x, ly = y;
                        postDelayed(() -> {
                            if (listener != null) listener.onLaunch(a, lx, ly);
                        }, 90);
                        postDelayed(() -> {
                            pressed = -1;
                            invalidate();
                        }, 320);
                    } else pressed = -1;
                }
                vt.recycle();
                vt = null;
                invalidate();
                return true;
            }
            case MotionEvent.ACTION_CANCEL:
                removeCallbacks(longRun);
                pressed = -1;
                fast = false;
                if (scrollY < 0 || scrollY > maxScroll()) scroller.springBack(0, (int) scrollY, 0, 0, 0, (int) maxScroll());
                if (vt != null) {
                    vt.recycle();
                    vt = null;
                }
                invalidate();
                return true;
        }
        return super.onTouchEvent(e);
    }

    private void fastTo(float y) {
        float th = getHeight() - insetTop - insetBottom - 160 * d;
        float f = clamp((y - insetTop - 80 * d) / Math.max(1, th));
        float ns = maxScroll() * f;
        int before = rowAt(getHeight() / 2f);
        scrollY = ns;
        int after = rowAt(getHeight() / 2f);
        if (before >= 0 && after >= 0 && before != after) {
            String a = apps.get(before).section, b = apps.get(after).section;
            if (a != null && !a.equals(b)) performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK);
        }
        invalidate();
    }
}
