package com.aura.launcher;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.ColorMatrix;
import android.graphics.ColorMatrixColorFilter;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffColorFilter;
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.view.HapticFeedbackConstants;
import android.view.MotionEvent;
import android.view.VelocityTracker;
import android.view.View;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Cajón de apps en rueda: las apps se deslizan sobre una curva, la del centro se resalta en una
 * píldora de color con su nombre en negrita. A la derecha, un arco fino sirve de barra rápida
 * (arrastra sobre él para recorrer todo el abecedario). Abajo, un botón grande abre la elegida.
 */
public class ArcDrawerView extends View {
    public interface Listener {
        void onLaunch(AppInfo a);

        void onLong(AppInfo a, float x, float y);
    }

    private final float d;
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint txt = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint bmpP = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    private final RectF r = new RectF();
    private final Typeface reg = Typeface.create("sans-serif", Typeface.NORMAL);
    private final Typeface bold = Typeface.create("sans-serif", Typeface.BOLD);
    private final Typeface med = Typeface.create("sans-serif-medium", Typeface.NORMAL);
    private final Handler ui = new Handler(Looper.getMainLooper());
    private final ColorMatrixColorFilter gray;

    private Listener listener;
    private final List<AppInfo> items = new ArrayList<>();
    private final Map<String, Bitmap> icons = new HashMap<>();
    private final Set<String> pending = new HashSet<>();

    private int accent = 0xFFDDB8FF, fg = 0xFFFFFFFF, bg = 0xFF0F0F11;
    private float titleRight, titleBottom, insetBottom;

    // física
    private float pos, vel, target = -1f;
    private boolean dragging, scrubbing, animating;
    private long lastFrame;
    private int lastTick = -1;
    private VelocityTracker vt;
    private float downX, downY, startPos, lastY;
    private long downT;
    private boolean moved, longFired, atTopOnDown, btnDown;
    private float appear = 1f;
    private long appearStart;
    private float scrubY;

    private final Runnable longRun = () -> {
        if (moved || dragging || scrubbing) return;
        int k = itemAt(downX, downY);
        if (k < 0 || listener == null) return;
        longFired = true;
        performHapticFeedback(HapticFeedbackConstants.LONG_PRESS);
        listener.onLong(items.get(k), downX, downY);
    };

    public ArcDrawerView(Context c) {
        super(c);
        d = c.getResources().getDisplayMetrics().density;
        ColorMatrix cm = new ColorMatrix();
        cm.setSaturation(0f);
        gray = new ColorMatrixColorFilter(cm);
        setClickable(true);
    }

    public void setListener(Listener l) {
        listener = l;
    }

    public void setColors(int accent, int fg, int bg) {
        this.accent = accent;
        this.fg = fg;
        this.bg = bg;
        invalidate();
    }

    public void setTitleBox(float right, float bottom) {
        titleRight = right;
        titleBottom = bottom;
        invalidate();
    }

    private int iconMode; // 0 línea blanca · 1 íconos con el estilo del Estudio

    public void setIconMode(int m) {
        if (m == iconMode) return;
        iconMode = m;
        clearIcons();
    }

    public void clearIcons() {
        icons.clear();
        pending.clear();
        invalidate();
    }

    public void setInsetBottom(float b) {
        insetBottom = b;
        invalidate();
    }

    public void setApps(List<AppInfo> l) {
        String sel = current() == null ? null : current().pkg;
        items.clear();
        items.addAll(l);
        pos = 0;
        if (sel != null && l.size() > 40) {
            for (int i = 0; i < items.size(); i++) if (items.get(i).pkg.equals(sel)) pos = i;
        }
        vel = 0;
        target = -1f;
        invalidate();
    }

    public void reset() {
        pos = 0;
        vel = 0;
        target = -1f;
        appear = 0f;
        appearStart = SystemClock.uptimeMillis();
        kick();
    }

    /** Salta a la primera app que empieza por esa letra. */
    public void jumpToLetter(String l) {
        if (l == null || l.isEmpty()) return;
        char k = Character.toUpperCase(l.charAt(0));
        for (int i = 0; i < items.size(); i++) {
            String lb = items.get(i).label;
            if (lb == null || lb.isEmpty()) continue;
            char f = Character.toUpperCase(java.text.Normalizer.normalize(lb, java.text.Normalizer.Form.NFD).charAt(0));
            if (f >= k) {
                target = i;
                vel = 0;
                kick();
                return;
            }
        }
    }

    public AppInfo current() {
        if (items.isEmpty()) return null;
        int k = Math.round(Math.max(0, Math.min(items.size() - 1, pos)));
        return items.get(k);
    }

    public boolean wasAtTopOnDown() {
        return atTopOnDown;
    }

    private void kick() {
        if (!animating) {
            animating = true;
            lastFrame = SystemClock.uptimeMillis();
        }
        postInvalidateOnAnimation();
    }

    // ───────────────────────── geometría ─────────────────────────

    private float spacing() {
        return d * 82f;
    }

    private float cy() {
        return getHeight() * 0.44f;
    }

    private float lineX() {
        return getWidth() * 0.80f;
    }

    private float selX() {
        return getWidth() * 0.60f;
    }

    private RectF btn(RectF out) {
        float b = getHeight() - insetBottom - d * 18f;
        out.set(d * 24f, b - d * 58f, getWidth() - d * 24f, b);
        return out;
    }

    private float iconX(float dy) {
        float Ri = d * 340f;
        float a = Math.min(Math.abs(dy), Ri * 0.98f);
        return selX() + Ri - (float) Math.sqrt(Ri * Ri - a * a);
    }

    private static float clamp(float v, float a, float b) {
        return Math.max(a, Math.min(b, v));
    }

    private static int mix(int a, int b, float t) {
        t = clamp(t, 0f, 1f);
        int aa = a >>> 24, ar = (a >> 16) & 255, ag = (a >> 8) & 255, ab = a & 255;
        int ba = b >>> 24, br = (b >> 16) & 255, bg = (b >> 8) & 255, bb = b & 255;
        return (Math.round(aa + (ba - aa) * t) << 24) | (Math.round(ar + (br - ar) * t) << 16)
                | (Math.round(ag + (bg - ag) * t) << 8) | Math.round(ab + (bb - ab) * t);
    }

    private static int alpha(int c, float a) {
        return (Math.round((c >>> 24) * clamp(a, 0f, 1f)) << 24) | (c & 0xFFFFFF);
    }

    // ───────────────────────── física ─────────────────────────

    private void step() {
        long now = SystemClock.uptimeMillis();
        float dt = Math.min(0.05f, (now - lastFrame) / 1000f);
        lastFrame = now;
        boolean more = false;
        if (appear < 1f) {
            appear = clamp((now - appearStart) / 480f, 0f, 1f);
            more = true;
        }
        int n = items.size();
        if (!dragging && !scrubbing && n > 0) {
            if (target < 0 && Math.abs(vel) > 2.5f) {
                pos += vel * dt;
                vel *= (float) Math.exp(-dt * 3.2f);
                if (pos < -0.4f || pos > n - 0.6f) vel *= 0.6f;
                more = true;
            } else {
                if (target < 0) target = Math.round(clamp(pos, 0, n - 1));
                float t = clamp(target, 0, n - 1);
                float k = Math.min(1f, dt * 13f);
                pos += (t - pos) * k;
                vel = 0;
                if (Math.abs(t - pos) < 0.002f) {
                    pos = t;
                    target = -1f;
                } else more = true;
            }
        }
        int tick = n == 0 ? -1 : Math.round(clamp(pos, 0, n - 1));
        if (tick != lastTick) {
            if (lastTick >= 0 && (dragging || scrubbing || Math.abs(vel) > 0 || target >= 0))
                performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK);
            lastTick = tick;
        }
        animating = more;
        if (more) postInvalidateOnAnimation();
    }

    // ───────────────────────── dibujo ─────────────────────────

    @Override
    protected void onDraw(Canvas c) {
        if (getWidth() == 0) return;
        if (animating) step();
        float W = getWidth(), cy = cy(), sp = spacing(), lx = lineX();
        RectF b = btn(new RectF());
        float bottomLimit = b.top - d * 12f;

        // resplandor detrás de la elegida
        float gx = selX() - d * 70f;
        p.setAlpha(255);
        p.setShader(new RadialGradient(gx, cy, d * 170f, new int[]{alpha(accent, 0.20f), alpha(accent, 0.07f), 0}, new float[]{0f, 0.45f, 1f}, Shader.TileMode.CLAMP));
        c.drawCircle(gx, cy, d * 170f, p);
        p.setShader(null);

        // arco fino
        float R = d * 381f;
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(Math.max(1f, d * 1.1f));
        p.setAlpha(255);
        p.setShader(new LinearGradient(0, cy - d * 300f, 0, cy + d * 300f,
                new int[]{0, alpha(accent, 0.75f), alpha(accent, 0.75f), 0}, new float[]{0f, 0.35f, 0.65f, 1f}, Shader.TileMode.CLAMP));
        r.set(lx, cy - R, lx + 2 * R, cy + R);
        c.drawArc(r, 125f, 110f, false, p);
        p.setShader(null);
        p.setStyle(Paint.Style.FILL);

        int n = items.size();
        if (n == 0) {
            txt.setTypeface(reg);
            txt.setTextSize(d * 15f);
            txt.setColor(alpha(fg, 0.5f));
            txt.setTextAlign(Paint.Align.CENTER);
            c.drawText("Sin resultados", W / 2f, cy, txt);
        }

        int from = Math.max(0, (int) Math.floor(pos - cy / sp) - 1);
        int to = Math.min(n - 1, (int) Math.ceil(pos + (bottomLimit - cy) / sp) + 1);
        int iconPx = Math.round(d * 42f);
        for (int i = from; i <= to; i++) {
            AppInfo a = items.get(i);
            float di = i - pos;
            float y = cy + di * sp;
            float t = clamp(1f - Math.abs(di), 0f, 1f);
            t = t * t * (3 - 2 * t);
            float edge = clamp((y + d * 10f) / (d * 70f), 0f, 1f) * clamp((bottomLimit - y) / (d * 60f), 0f, 1f);
            float ap = clamp(appear * 1.25f - Math.min(4, Math.abs(di)) * 0.06f, 0f, 1f);
            float vis = edge * ap;
            if (vis <= 0.01f) continue;
            float slide = (1f - ap) * W * 0.35f;
            float ix = iconX(di * sp) + slide;
            // sin cápsula detrás: solo un halo de luz que se enciende en la elegida
            float gs0 = iconMode == 1 ? d * (48f + 14f * t) : d * (34f + 14f * t);
            if (t > 0.02f) {
                float gr = gs0 * 1.15f;
                p.setAlpha(255);
                p.setShader(new RadialGradient(ix, y, gr, new int[]{alpha(accent, 0.8f * t * vis), alpha(accent, 0.25f * t * vis), 0},
                        new float[]{0f, 0.55f, 1f}, Shader.TileMode.CLAMP));
                c.drawCircle(ix, y, gr, p);
                p.setShader(null);
            }
            r.set(ix - gs0 / 2f, y - gs0 / 2f, ix + gs0 / 2f, y + gs0 / 2f);

            // ícono
            Bitmap bm = icons.get(a.pkg);
            String pk = iconMode == 0 ? IconPack.key(a.pkg, a.label) : null;
            if (pk != null) IconPack.glyph(c, pk, true, ix, y, gs0 * 1.12f, alpha(mix(alpha(fg, 0.85f), mix(fg, accent, 0.35f), t) | 0xFF000000, vis));
            else if (bm == null) request(a, iconPx);
            else if (iconMode == 1) {
                bmpP.setColorFilter(null);
                bmpP.setAlpha(Math.round(255 * vis * (0.6f + 0.4f * t)));
                c.drawBitmap(bm, null, r, bmpP);
            } else {
                boolean mono = IconCache.isMono(a, iconPx);
                if (mono) bmpP.setColorFilter(new PorterDuffColorFilter(mix(alpha(fg, 0.75f), mix(fg, accent, 0.35f), t) | 0xFF000000, PorterDuff.Mode.SRC_IN));
                else bmpP.setColorFilter(t > 0.6f ? null : gray);
                bmpP.setAlpha(Math.round(255 * vis * (0.7f + 0.3f * t)));
                c.drawBitmap(bm, null, r, bmpP);
            }

            // nombre
            float labelRight = r.left - d * 16f;
            float left = y - d * 14f < titleBottom ? titleRight + d * 12f : d * 24f;
            float size = d * (17.5f + 3f * t);
            txt.setTypeface(t > 0.5f ? bold : reg);
            txt.setTextSize(size);
            txt.setTextAlign(Paint.Align.RIGHT);
            float la = t > 0f ? 0.55f + 0.45f * t : clamp(0.55f - (Math.abs(di) - 1f) * 0.07f, 0.25f, 0.55f);
            txt.setColor(alpha(fg, la * vis));
            String s = ellip(a.label, labelRight - left);
            if (!s.isEmpty()) c.drawText(s, labelRight, y + size * 0.35f, txt);
        }

        // marcador sobre el arco
        float my = scrubbing ? clamp(scrubY, d * 40f, bottomLimit) : cy;
        float mx = lx + (R - (float) Math.sqrt(Math.max(0, R * R - (my - cy) * (my - cy))));
        p.setColor(accent);
        if (scrubbing && n > 0) {
            c.drawCircle(mx - d * 34f, my, d * 24f, p);
            AppInfo cur = current();
            String l = cur == null || cur.section == null ? "" : cur.section;
            txt.setTypeface(bold);
            txt.setTextSize(d * 20f);
            txt.setTextAlign(Paint.Align.CENTER);
            txt.setColor(0xFF141418);
            c.drawText(l, mx - d * 34f, my + d * 7f, txt);
        }
        r.set(mx - d * 12f, my - d * 4.5f, mx + d * 12f, my + d * 4.5f);
        c.drawRoundRect(r, d * 4.5f, d * 4.5f, p);

        // botón
        AppInfo cur = current();
        float s = btnDown ? 0.97f : 1f;
        c.save();
        c.scale(s, s, b.centerX(), b.centerY());
        p.setColor(alpha(accent, appear));
        c.drawRoundRect(b, b.height() / 2f, b.height() / 2f, p);
        txt.setTypeface(med);
        txt.setTextSize(d * 16f);
        txt.setTextAlign(Paint.Align.CENTER);
        txt.setColor(alpha(0xFF141418, appear));
        String bt = cur == null ? "Abrir" : "Abrir " + cur.label;
        float maxW = b.width() - d * 40f;
        while (txt.measureText(bt) > maxW && bt.length() > 7) bt = bt.substring(0, bt.length() - 2);
        if (cur != null && !bt.equals("Abrir " + cur.label)) bt = bt + "…";
        c.drawText(bt, b.centerX(), b.centerY() + d * 5.5f, txt);
        c.restore();
    }

    private String ellip(String s, float maxW) {
        if (s == null || maxW < d * 20f) return "";
        if (txt.measureText(s) <= maxW) return s;
        int k = s.length();
        while (k > 1 && txt.measureText(s.substring(0, k) + "…") > maxW) k--;
        return s.substring(0, k) + "…";
    }

    private void request(final AppInfo a, int px) {
        if (pending.contains(a.pkg)) return;
        pending.add(a.pkg);
        final int mode = iconMode;
        if (mode == 1) {
            IconCache.get(a, bm -> {
                if (mode != iconMode) return;
                if (bm != null) icons.put(a.pkg, bm);
                invalidate();
            });
            return;
        }
        IconCache.mono(a, px, bm -> {
            if (mode != iconMode) return;
            if (bm != null) icons.put(a.pkg, bm);
            invalidate();
        });
    }

    // ───────────────────────── toque ─────────────────────────

    private int itemAt(float x, float y) {
        int n = items.size();
        if (n == 0) return -1;
        int k = Math.round(pos + (y - cy()) / spacing());
        if (k < 0 || k >= n) return -1;
        float iy = cy() + (k - pos) * spacing();
        if (Math.abs(y - iy) > spacing() / 2f) return -1;
        if (x > lineX() - d * 6f) return -1;
        return k;
    }

    @Override
    public boolean onTouchEvent(MotionEvent e) {
        float x = e.getX(), y = e.getY();
        int n = items.size();
        switch (e.getActionMasked()) {
            case MotionEvent.ACTION_DOWN: {
                if (vt != null) vt.recycle();
                vt = VelocityTracker.obtain();
                vt.addMovement(e);
                downX = x;
                downY = y;
                lastY = y;
                downT = SystemClock.uptimeMillis();
                startPos = pos;
                moved = false;
                longFired = false;
                atTopOnDown = pos < 0.5f;
                vel = 0;
                target = -1f;
                btnDown = btn(new RectF()).contains(x, y);
                scrubbing = !btnDown && x > lineX() - d * 18f && y < btn(new RectF()).top;
                if (scrubbing) {
                    atTopOnDown = false;
                    scrubY = y;
                    getParent().requestDisallowInterceptTouchEvent(true);
                }
                if (!btnDown && !scrubbing) ui.postDelayed(longRun, 480);
                kick();
                invalidate();
                return true;
            }
            case MotionEvent.ACTION_MOVE: {
                vt.addMovement(e);
                if (!moved && (Math.abs(y - downY) > d * 8f || Math.abs(x - downX) > d * 8f)) {
                    moved = true;
                    ui.removeCallbacks(longRun);
                    if (!btnDown && !scrubbing) dragging = true;
                }
                if (scrubbing && n > 0) {
                    scrubY = y;
                    float dyStep = (y - lastY) / (d * 7f);
                    pos = clamp(pos + dyStep, 0, n - 1);
                    lastY = y;
                    kick();
                } else if (dragging && n > 0) {
                    float np = startPos - (y - downY) / spacing();
                    if (np < 0) np = np * 0.35f;
                    else if (np > n - 1) np = n - 1 + (np - (n - 1)) * 0.35f;
                    pos = np;
                    kick();
                }
                if (btnDown && !btn(new RectF()).contains(x, y)) {
                    btnDown = false;
                    invalidate();
                }
                return true;
            }
            case MotionEvent.ACTION_UP:
            case MotionEvent.ACTION_CANCEL: {
                ui.removeCallbacks(longRun);
                boolean cancel = e.getActionMasked() == MotionEvent.ACTION_CANCEL;
                if (vt != null) {
                    vt.addMovement(e);
                    vt.computeCurrentVelocity(1000);
                }
                if (dragging && !cancel && vt != null) {
                    vel = -vt.getYVelocity() / spacing();
                    vel = clamp(vel, -60f, 60f);
                    target = -1f;
                } else if (scrubbing) {
                    target = Math.round(clamp(pos, 0, Math.max(0, n - 1)));
                } else if (!moved && !longFired && !cancel && SystemClock.uptimeMillis() - downT < 450) {
                    if (btnDown) {
                        AppInfo cur = current();
                        if (cur != null && listener != null) {
                            performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY);
                            listener.onLaunch(cur);
                        }
                    } else {
                        int k = itemAt(x, y);
                        if (k >= 0) {
                            if (k == Math.round(pos) && listener != null) {
                                performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY);
                                listener.onLaunch(items.get(k));
                            } else target = k;
                        }
                    }
                }
                dragging = false;
                scrubbing = false;
                btnDown = false;
                if (vt != null) {
                    vt.recycle();
                    vt = null;
                }
                kick();
                return true;
            }
        }
        return super.onTouchEvent(e);
    }
}
