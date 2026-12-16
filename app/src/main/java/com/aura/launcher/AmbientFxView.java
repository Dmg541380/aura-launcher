package com.aura.launcher;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.Shader;
import android.os.SystemClock;
import android.view.View;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Animaciones ambientales de Aura: destellos, luces, estrellas, corazones, emojis, nieve, pétalos,
 * burbujas y luciérnagas. Se dibuja encima de la pantalla sin recibir toques. Los dibujos son
 * sprites precalculados (se crean una vez), así que cada fotograma solo estampa mapas de bits.
 */
public class AmbientFxView extends View {
    public static final String[] NAMES = {"Destellos", "Luces", "Estrellas", "Corazones", "Emojis",
            "Nieve", "Pétalos", "Burbujas", "Luciérnagas"};
    public static final String[] ICONS = {"✨", "💡", "⭐", "💖", "😍", "❄️", "🌸", "🫧", "🪲"};
    public static final String DEFAULT_EMOJIS = "💖✨😍🌸🔥⭐";
    static final int N = 9;

    private static class P {
        float x, y, vx, vy, s, rot, vr, ph, sp, life, max;
        int fx, spr;
        boolean burst;
    }

    private final float d;
    private final Random rnd = new Random();
    private final Paint bp = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    private final Paint sp = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path path = new Path();
    private final RectF rf = new RectF();
    private final List<P> ps = new ArrayList<>();
    private final Bitmap[][] spr = new Bitmap[N][];

    private int mask;
    private int amount = 1;
    private boolean tapFx = true;
    private String[] emojis = {"💖", "✨", "😍", "🌸", "🔥", "⭐"};
    private boolean running = true, paused;
    private long last;
    private float W, H;

    public AmbientFxView(Context c) {
        super(c);
        d = c.getResources().getDisplayMetrics().density;
        setClickable(false);
        setFocusable(false);
        setWillNotDraw(false);
    }

    // ───────────────────────── configuración ─────────────────────────

    /** Lee las preferencias; "where" es "fxLock" o "fxHome". */
    public void load(SharedPreferences pr, String where) {
        int m = pr.getBoolean(where, true) ? pr.getInt("fxSet", 0) : 0;
        configure(m, pr.getInt("fxAmount", 1), pr.getBoolean("fxTap", true), pr.getString("fxEmojis", DEFAULT_EMOJIS));
    }

    public void configure(int setMask, int amt, boolean tap, String emo) {
        mask = setMask;
        amount = Math.max(0, Math.min(2, amt));
        tapFx = tap;
        List<String> l = splitEmojis(emo);
        if (l.isEmpty()) l = splitEmojis(DEFAULT_EMOJIS);
        emojis = l.toArray(new String[0]);
        spr[4] = null;
        ps.clear();
        setVisibility(mask == 0 ? GONE : VISIBLE);
        last = 0;
        invalidate();
    }

    public static List<String> splitEmojis(String s) {
        List<String> out = new ArrayList<>();
        if (s == null) return out;
        int i = 0;
        while (i < s.length() && out.size() < 12) {
            int j = i + Character.charCount(s.codePointAt(i));
            // une selectores de variación, ZWJ y modificadores de color de piel
            while (j < s.length()) {
                int cp = s.codePointAt(j);
                boolean join = cp == 0xFE0F || cp == 0x200D || cp == 0x20E3 || (cp >= 0x1F3FB && cp <= 0x1F3FF);
                if (!join) break;
                j += Character.charCount(cp);
                if (cp == 0x200D && j < s.length()) j += Character.charCount(s.codePointAt(j));
            }
            String e = s.substring(i, j);
            if (!e.trim().isEmpty() && e.codePointAt(0) > 0x7F) out.add(e);
            i = j;
        }
        return out;
    }

    /** Pausa (AOD, pantalla apagada o vista oculta). */
    public void setPaused(boolean p) {
        paused = p;
        last = 0;
        if (!p) invalidate();
    }

    @Override
    protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        running = true;
        last = 0;
        invalidate();
    }

    @Override
    protected void onDetachedFromWindow() {
        running = false;
        super.onDetachedFromWindow();
    }

    @Override
    protected void onVisibilityChanged(View v, int vis) {
        super.onVisibilityChanged(v, vis);
        last = 0;
        if (vis == VISIBLE) invalidate();
    }

    @Override
    protected void onSizeChanged(int w, int h, int ow, int oh) {
        W = w;
        H = h;
        ps.clear();
    }

    // ───────────────────────── sprites ─────────────────────────

    private Bitmap[] sprites(int fx) {
        if (spr[fx] != null) return spr[fx];
        Bitmap[] r;
        switch (fx) {
            case 0:
                r = new Bitmap[]{sparkle(0xFFFFFFFF, 0xFFFFE9A8), sparkle(0xFFFFF6D6, 0xFFFFC857), sparkle(0xFFEAF4FF, 0xFF9CD0FF)};
                break;
            case 1:
                r = new Bitmap[]{bokeh(0xFFFFD27A), bokeh(0xFFFFB3D9), bokeh(0xFF9FD8FF), bokeh(0xFFFFFFFF)};
                break;
            case 2:
                r = new Bitmap[]{star(0xFFFFFFFF), star(0xFFFFF0B8), star(0xFFCFE6FF)};
                break;
            case 3:
                r = new Bitmap[]{heart(0xFFFF8FB8, 0xFFFF2D6F), heart(0xFFFF6B8E, 0xFFE0103F), heart(0xFFFFB3C9, 0xFFFF5C93)};
                break;
            case 4: {
                r = new Bitmap[emojis.length];
                for (int i = 0; i < r.length; i++) r[i] = emoji(emojis[i]);
                break;
            }
            case 5:
                r = new Bitmap[]{snow(), snow()};
                break;
            case 6:
                r = new Bitmap[]{petal(0xFFFFD1E3, 0xFFFF9EC4), petal(0xFFFFE4EE, 0xFFFFB3CF), petal(0xFFFFC2DA, 0xFFFF7FB0)};
                break;
            case 7:
                r = new Bitmap[]{bubble()};
                break;
            default:
                r = new Bitmap[]{firefly(0xFFF4FF8A), firefly(0xFFB8FF9A)};
        }
        spr[fx] = r;
        return r;
    }

    private static final int SZ = 96;

    private Bitmap make() {
        return Bitmap.createBitmap(SZ, SZ, Bitmap.Config.ARGB_8888);
    }

    private Bitmap sparkle(int core, int glow) {
        Bitmap b = make();
        Canvas c = new Canvas(b);
        float m = SZ / 2f;
        sp.setStyle(Paint.Style.FILL);
        sp.setShader(new RadialGradient(m, m, m, (glow & 0xFFFFFF) | 0x77000000, 0x00000000, Shader.TileMode.CLAMP));
        c.drawCircle(m, m, m, sp);
        // estrella de 4 puntas con lados cóncavos
        path.reset();
        float R = m * 0.92f, k = 0.1f;
        for (int i = 0; i < 4; i++) {
            double a = i * Math.PI / 2;
            double a2 = a + Math.PI / 4;
            float px = m + (float) Math.cos(a) * R, py = m + (float) Math.sin(a) * R;
            float qx = m + (float) Math.cos(a2) * R * k * 1.6f, qy = m + (float) Math.sin(a2) * R * k * 1.6f;
            if (i == 0) path.moveTo(px, py);
            else path.lineTo(px, py);
            path.lineTo(qx, qy);
        }
        path.close();
        sp.setShader(new RadialGradient(m, m, R, new int[]{0xFFFFFFFF, core, glow & 0x00FFFFFF | 0x00000000},
                new float[]{0f, 0.45f, 1f}, Shader.TileMode.CLAMP));
        c.drawPath(path, sp);
        sp.setShader(null);
        sp.setColor(0xFFFFFFFF);
        c.drawCircle(m, m, m * 0.09f, sp);
        return b;
    }

    private Bitmap bokeh(int col) {
        Bitmap b = make();
        Canvas c = new Canvas(b);
        float m = SZ / 2f, rgb = col & 0xFFFFFF;
        sp.setStyle(Paint.Style.FILL);
        sp.setShader(new RadialGradient(m, m, m * 0.94f, new int[]{(int) rgb | 0x22000000, (int) rgb | 0x33000000, (int) rgb | 0x66000000, (int) rgb},
                new float[]{0f, 0.6f, 0.9f, 1f}, Shader.TileMode.CLAMP));
        c.drawCircle(m, m, m * 0.94f, sp);
        sp.setShader(null);
        sp.setStyle(Paint.Style.STROKE);
        sp.setStrokeWidth(SZ * 0.025f);
        sp.setColor(0x99FFFFFF);
        c.drawCircle(m, m, m * 0.9f, sp);
        sp.setStyle(Paint.Style.FILL);
        return b;
    }

    private Bitmap star(int col) {
        Bitmap b = make();
        Canvas c = new Canvas(b);
        float m = SZ / 2f;
        sp.setStyle(Paint.Style.FILL);
        sp.setShader(new RadialGradient(m, m, m * 0.7f, (col & 0xFFFFFF) | 0x66000000, 0x00000000, Shader.TileMode.CLAMP));
        c.drawCircle(m, m, m * 0.7f, sp);
        sp.setShader(null);
        path.reset();
        float R = m * 0.55f, r0 = R * 0.42f;
        for (int i = 0; i < 10; i++) {
            double a = -Math.PI / 2 + i * Math.PI / 5;
            float rr = (i % 2 == 0) ? R : r0;
            float px = m + (float) Math.cos(a) * rr, py = m + (float) Math.sin(a) * rr;
            if (i == 0) path.moveTo(px, py);
            else path.lineTo(px, py);
        }
        path.close();
        sp.setColor(col);
        sp.setStrokeJoin(Paint.Join.ROUND);
        c.drawPath(path, sp);
        sp.setStyle(Paint.Style.STROKE);
        sp.setStrokeWidth(SZ * 0.05f);
        c.drawPath(path, sp);
        sp.setStyle(Paint.Style.FILL);
        return b;
    }

    private void heartPath(float cx, float cy, float s) {
        path.reset();
        path.moveTo(cx, cy + s * 0.9f);
        path.cubicTo(cx - s * 1.35f, cy + s * 0.05f, cx - s * 0.95f, cy - s * 0.95f, cx, cy - s * 0.38f);
        path.cubicTo(cx + s * 0.95f, cy - s * 0.95f, cx + s * 1.35f, cy + s * 0.05f, cx, cy + s * 0.9f);
        path.close();
    }

    private Bitmap heart(int c1, int c2) {
        Bitmap b = make();
        Canvas c = new Canvas(b);
        float m = SZ / 2f, s = SZ * 0.33f;
        sp.setStyle(Paint.Style.FILL);
        sp.setShader(new RadialGradient(m, m, m, (c2 & 0xFFFFFF) | 0x44000000, 0x00000000, Shader.TileMode.CLAMP));
        c.drawCircle(m, m, m, sp);
        heartPath(m, m + s * 0.05f, s);
        sp.setShader(new LinearGradient(m - s, m - s, m + s, m + s, c1, c2, Shader.TileMode.CLAMP));
        c.drawPath(heartPath2(m, s), sp);
        sp.setShader(null);
        // brillo
        sp.setColor(0x88FFFFFF);
        rf.set(m - s * 0.78f, m - s * 0.62f, m - s * 0.3f, m - s * 0.3f);
        c.save();
        c.rotate(-30, m - s * 0.55f, m - s * 0.45f);
        c.drawOval(rf, sp);
        c.restore();
        return b;
    }

    private Path heartPath2(float m, float s) {
        heartPath(m, m + s * 0.05f, s);
        return path;
    }

    private Bitmap emoji(String e) {
        Bitmap b = make();
        Canvas c = new Canvas(b);
        Paint t = new Paint(Paint.ANTI_ALIAS_FLAG);
        t.setTextAlign(Paint.Align.CENTER);
        t.setTextSize(SZ * 0.74f);
        Paint.FontMetrics fm = t.getFontMetrics();
        c.drawText(e, SZ / 2f, SZ / 2f - (fm.ascent + fm.descent) / 2f, t);
        return b;
    }

    private Bitmap snow() {
        Bitmap b = make();
        Canvas c = new Canvas(b);
        float m = SZ / 2f;
        sp.setStyle(Paint.Style.FILL);
        sp.setShader(new RadialGradient(m, m, m * 0.5f, new int[]{0xFFFFFFFF, 0xCCFFFFFF, 0x00FFFFFF}, new float[]{0f, 0.55f, 1f}, Shader.TileMode.CLAMP));
        c.drawCircle(m, m, m * 0.5f, sp);
        sp.setShader(null);
        return b;
    }

    private Bitmap petal(int c1, int c2) {
        Bitmap b = make();
        Canvas c = new Canvas(b);
        float m = SZ / 2f;
        path.reset();
        path.moveTo(m, m - SZ * 0.34f);
        path.cubicTo(m + SZ * 0.34f, m - SZ * 0.3f, m + SZ * 0.3f, m + SZ * 0.22f, m, m + SZ * 0.34f);
        path.cubicTo(m - SZ * 0.3f, m + SZ * 0.22f, m - SZ * 0.34f, m - SZ * 0.3f, m, m - SZ * 0.34f);
        path.close();
        sp.setStyle(Paint.Style.FILL);
        sp.setShader(new LinearGradient(m, m - SZ * 0.34f, m, m + SZ * 0.34f, c1, c2, Shader.TileMode.CLAMP));
        c.drawPath(path, sp);
        sp.setShader(null);
        sp.setStyle(Paint.Style.STROKE);
        sp.setStrokeWidth(SZ * 0.012f);
        sp.setColor(0x55FFFFFF);
        c.drawLine(m, m - SZ * 0.26f, m, m + SZ * 0.24f, sp);
        sp.setStyle(Paint.Style.FILL);
        return b;
    }

    private Bitmap bubble() {
        Bitmap b = make();
        Canvas c = new Canvas(b);
        float m = SZ / 2f;
        sp.setStyle(Paint.Style.FILL);
        sp.setShader(new RadialGradient(m, m, m * 0.85f, new int[]{0x00BFE8FF, 0x14BFE8FF, 0x66CFF0FF, 0xCCFFFFFF},
                new float[]{0f, 0.6f, 0.92f, 1f}, Shader.TileMode.CLAMP));
        c.drawCircle(m, m, m * 0.85f, sp);
        sp.setShader(null);
        sp.setColor(0xCCFFFFFF);
        rf.set(m - m * 0.55f, m - m * 0.6f, m - m * 0.2f, m - m * 0.38f);
        c.save();
        c.rotate(-35, m - m * 0.38f, m - m * 0.5f);
        c.drawOval(rf, sp);
        c.restore();
        sp.setColor(0x55FFFFFF);
        c.drawCircle(m + m * 0.38f, m + m * 0.4f, m * 0.07f, sp);
        return b;
    }

    private Bitmap firefly(int col) {
        Bitmap b = make();
        Canvas c = new Canvas(b);
        float m = SZ / 2f, rgb = col & 0xFFFFFF;
        sp.setStyle(Paint.Style.FILL);
        sp.setShader(new RadialGradient(m, m, m, new int[]{0xFFFFFFFF, col, (int) rgb | 0x44000000, (int) rgb},
                new float[]{0f, 0.12f, 0.45f, 1f}, Shader.TileMode.CLAMP));
        c.drawCircle(m, m, m, sp);
        sp.setShader(null);
        return b;
    }

    // ───────────────────────── partículas ─────────────────────────

    private int target(int fx) {
        int base;
        switch (fx) {
            case 0: base = 12; break;
            case 1: base = 9; break;
            case 2: base = 22; break;
            case 3: base = 8; break;
            case 4: base = 7; break;
            case 5: base = 30; break;
            case 6: base = 12; break;
            case 7: base = 9; break;
            default: base = 14;
        }
        float k = amount == 0 ? 0.55f : amount == 1 ? 1f : 1.7f;
        return Math.round(base * k);
    }

    private P spawn(int fx, boolean first) {
        P p = new P();
        p.fx = fx;
        p.spr = rnd.nextInt(sprites(fx).length);
        p.ph = rnd.nextFloat() * 6.28f;
        p.x = rnd.nextFloat() * W;
        p.y = rnd.nextFloat() * H;
        p.sp = 0.7f + rnd.nextFloat() * 0.9f;
        p.rot = 0;
        p.vr = 0;
        p.max = 0;
        p.life = 0;
        switch (fx) {
            case 0: // destellos que aparecen y se apagan en su sitio
                p.s = d * (14 + rnd.nextFloat() * 26);
                p.max = 1.6f + rnd.nextFloat() * 2.2f;
                p.life = first ? rnd.nextFloat() * p.max : 0;
                p.vr = (rnd.nextFloat() - 0.5f) * 40;
                p.rot = rnd.nextFloat() * 90;
                break;
            case 1: // luces suaves que flotan hacia arriba
                p.s = d * (46 + rnd.nextFloat() * 70);
                p.vy = -d * (6 + rnd.nextFloat() * 12);
                p.vx = d * (rnd.nextFloat() - 0.5f) * 8;
                if (!first) p.y = H + p.s;
                break;
            case 2: // estrellas fijas que titilan
                p.s = d * (7 + rnd.nextFloat() * 15);
                p.max = 2f + rnd.nextFloat() * 3f;
                p.life = first ? rnd.nextFloat() * p.max : 0;
                p.rot = rnd.nextFloat() * 36;
                break;
            case 3: // corazones suben meciéndose
                p.s = d * (20 + rnd.nextFloat() * 24);
                p.vy = -d * (36 + rnd.nextFloat() * 40);
                p.rot = (rnd.nextFloat() - 0.5f) * 30;
                if (!first) p.y = H + p.s;
                break;
            case 4: // emojis suben
                p.s = d * (24 + rnd.nextFloat() * 20);
                p.vy = -d * (30 + rnd.nextFloat() * 36);
                p.rot = (rnd.nextFloat() - 0.5f) * 24;
                if (!first) p.y = H + p.s;
                break;
            case 5: // nieve cae
                p.s = d * (6 + rnd.nextFloat() * 12);
                p.vy = d * (24 + rnd.nextFloat() * 40) * (p.s / (d * 12));
                if (!first) p.y = -p.s;
                break;
            case 6: // pétalos caen girando
                p.s = d * (16 + rnd.nextFloat() * 14);
                p.vy = d * (28 + rnd.nextFloat() * 30);
                p.vx = d * (8 + rnd.nextFloat() * 18);
                p.vr = (rnd.nextFloat() - 0.5f) * 140;
                p.rot = rnd.nextFloat() * 360;
                if (!first) {
                    p.y = -p.s;
                    p.x = rnd.nextFloat() * W * 0.9f - W * 0.1f;
                }
                break;
            case 7: // burbujas suben
                p.s = d * (14 + rnd.nextFloat() * 30);
                p.vy = -d * (22 + rnd.nextFloat() * 34);
                if (!first) p.y = H + p.s;
                break;
            default: // luciérnagas vagan
                p.s = d * (14 + rnd.nextFloat() * 14);
                p.vx = d * (rnd.nextFloat() - 0.5f) * 14;
                p.vy = d * (rnd.nextFloat() - 0.5f) * 14;
                p.y = H * (0.35f + rnd.nextFloat() * 0.65f);
        }
        return p;
    }

    /** Ráfaga al tocar: sale un puñado de las mismas figuras desde el dedo. */
    public void burst(float x, float y) {
        if (!tapFx || mask == 0 || paused || getVisibility() != VISIBLE) return;
        List<Integer> on = new ArrayList<>();
        for (int i = 0; i < N; i++) if ((mask & (1 << i)) != 0) on.add(i);
        if (on.isEmpty()) return;
        int n = 9;
        for (int i = 0; i < n; i++) {
            int fx = on.get(rnd.nextInt(on.size()));
            P p = spawn(fx, true);
            p.burst = true;
            p.x = x;
            p.y = y;
            double a = rnd.nextDouble() * Math.PI * 2;
            float v = d * (70 + rnd.nextFloat() * 150);
            p.vx = (float) Math.cos(a) * v;
            p.vy = (float) Math.sin(a) * v - d * 40;
            p.s = d * (12 + rnd.nextFloat() * 16);
            p.max = 0.9f + rnd.nextFloat() * 0.7f;
            p.life = 0;
            ps.add(p);
        }
        invalidate();
    }

    private void fill() {
        for (int fx = 0; fx < N; fx++) {
            if ((mask & (1 << fx)) == 0) continue;
            int have = 0;
            for (P p : ps) if (p.fx == fx && !p.burst) have++;
            int want = target(fx);
            for (int i = have; i < want; i++) ps.add(spawn(fx, true));
        }
        for (int i = ps.size() - 1; i >= 0; i--) {
            P p = ps.get(i);
            if (!p.burst && (mask & (1 << p.fx)) == 0) ps.remove(i);
        }
    }

    @Override
    protected void onDraw(Canvas c) {
        if (mask == 0 || W <= 0 || paused || !running) return;
        long now = SystemClock.uptimeMillis();
        float dt = last == 0 ? 0.016f : Math.min(0.05f, (now - last) / 1000f);
        last = now;
        fill();
        float t = now / 1000f;
        for (int i = ps.size() - 1; i >= 0; i--) {
            P p = ps.get(i);
            Bitmap[] sb = sprites(p.fx);
            Bitmap bm = sb[Math.min(p.spr, sb.length - 1)];
            float a = 1f, sc = p.s / SZ, x, y = p.y, rot = p.rot;
            x = p.x;
            boolean dead = false;
            if (p.burst) {
                p.life += dt;
                p.vx *= 1f - 1.6f * dt;
                p.vy = p.vy * (1f - 1.6f * dt) + d * 60f * dt;
                p.x += p.vx * dt;
                p.y += p.vy * dt;
                float k = p.life / p.max;
                a = k < 0.15f ? k / 0.15f : Math.max(0f, 1f - (k - 0.15f) / 0.85f);
                sc *= 0.8f + 0.5f * (1f - k);
                x = p.x;
                y = p.y;
                dead = k >= 1f;
            } else {
                switch (p.fx) {
                    case 0: {
                        p.life += dt * p.sp;
                        float k = p.life / p.max;
                        if (k >= 1f) {
                            P n = spawn(0, false);
                            n.life = 0;
                            ps.set(i, n);
                            continue;
                        }
                        a = (float) Math.sin(Math.PI * k);
                        a = a * a;
                        sc *= 0.55f + 0.6f * a;
                        rot += p.vr * p.life;
                        break;
                    }
                    case 1: {
                        p.x += p.vx * dt;
                        p.y += p.vy * dt;
                        x = p.x + (float) Math.sin(t * 0.4f * p.sp + p.ph) * d * 14;
                        a = 0.55f + 0.35f * (float) Math.sin(t * 0.7f * p.sp + p.ph);
                        float edge = Math.min(1f, Math.max(0f, (p.y + p.s) / (H * 0.2f)));
                        a *= edge;
                        if (p.y < -p.s * 1.2f) {
                            ps.set(i, spawn(1, false));
                            continue;
                        }
                        break;
                    }
                    case 2: {
                        p.life += dt * p.sp;
                        float k = (p.life / p.max) % 1f;
                        a = 0.35f + 0.65f * (0.5f + 0.5f * (float) Math.sin(t * 1.6f * p.sp + p.ph));
                        sc *= 0.85f + 0.25f * a;
                        if (p.life > p.max * 3.2f) {
                            ps.set(i, spawn(2, false));
                            continue;
                        }
                        float fade = Math.min(1f, Math.min(p.life * 1.5f, (p.max * 3.2f - p.life) * 1.5f));
                        a *= Math.max(0f, fade);
                        break;
                    }
                    case 3:
                    case 4: {
                        p.y += p.vy * dt;
                        x = p.x + (float) Math.sin(t * 0.9f * p.sp + p.ph) * d * 22;
                        rot = p.rot + (float) Math.sin(t * 1.1f * p.sp + p.ph) * 12;
                        float top = Math.min(1f, Math.max(0f, p.y / (H * 0.16f)));
                        float bot = Math.min(1f, Math.max(0f, (H - p.y + p.s) / (H * 0.08f)));
                        a = 0.92f * Math.min(top, bot);
                        if (p.y < -p.s) {
                            ps.set(i, spawn(p.fx, false));
                            continue;
                        }
                        break;
                    }
                    case 5: {
                        p.y += p.vy * dt;
                        x = p.x + (float) Math.sin(t * 0.6f * p.sp + p.ph) * d * 18;
                        a = 0.85f;
                        if (p.y > H + p.s) {
                            ps.set(i, spawn(5, false));
                            continue;
                        }
                        break;
                    }
                    case 6: {
                        p.y += p.vy * dt;
                        p.x += p.vx * dt;
                        x = p.x + (float) Math.sin(t * 1.0f * p.sp + p.ph) * d * 20;
                        rot = p.rot + p.vr * t;
                        // gira en 3D: aplasta el ancho
                        a = 0.9f;
                        if (p.y > H + p.s || p.x > W + p.s) {
                            ps.set(i, spawn(6, false));
                            continue;
                        }
                        break;
                    }
                    case 7: {
                        p.y += p.vy * dt;
                        x = p.x + (float) Math.sin(t * 0.8f * p.sp + p.ph) * d * 16;
                        a = 0.9f;
                        if (p.y < -p.s) {
                            ps.set(i, spawn(7, false));
                            continue;
                        }
                        break;
                    }
                    default: {
                        p.vx += (rnd.nextFloat() - 0.5f) * d * 30 * dt;
                        p.vy += (rnd.nextFloat() - 0.5f) * d * 30 * dt;
                        p.vx = Math.max(-d * 16, Math.min(d * 16, p.vx));
                        p.vy = Math.max(-d * 16, Math.min(d * 16, p.vy));
                        p.x += p.vx * dt;
                        p.y += p.vy * dt;
                        if (p.x < 0) p.x += W;
                        if (p.x > W) p.x -= W;
                        if (p.y < H * 0.2f) p.vy = Math.abs(p.vy);
                        if (p.y > H) p.vy = -Math.abs(p.vy);
                        x = p.x;
                        float pulse = 0.5f + 0.5f * (float) Math.sin(t * 2.1f * p.sp + p.ph);
                        a = 0.25f + 0.75f * pulse * pulse;
                        sc *= 0.7f + 0.4f * pulse;
                    }
                }
            }
            if (dead) {
                ps.remove(i);
                continue;
            }
            if (a <= 0.01f) continue;
            bp.setAlpha(Math.round(255 * Math.min(1f, a)));
            c.save();
            c.translate(x, y);
            c.rotate(rot);
            float sx = sc;
            if (p.fx == 6 && !p.burst) sx = sc * (0.35f + 0.65f * Math.abs((float) Math.cos(t * 1.6f * p.sp + p.ph)));
            c.scale(sx, sc);
            c.drawBitmap(bm, -SZ / 2f, -SZ / 2f, bp);
            c.restore();
        }
        // estrellas fugaces
        if ((mask & 4) != 0) shooting(c, t);
        bp.setAlpha(255);
        if (isShown()) postInvalidateDelayed(33); // 30 fps: suave y la mitad de trabajo
    }

    private float shootAt = -1, shootX, shootY, shootLen;

    private void shooting(Canvas c, float t) {
        if (shootAt < 0) {
            shootAt = t + 2f + rnd.nextFloat() * 4f;
            shootX = W * (0.2f + rnd.nextFloat() * 0.8f);
            shootY = H * (0.05f + rnd.nextFloat() * 0.35f);
            shootLen = d * (110 + rnd.nextFloat() * 80);
        }
        float k = (t - shootAt) / 0.9f;
        if (k < 0) return;
        if (k > 1f) {
            shootAt = -1;
            return;
        }
        float dx = -0.82f, dy = 0.57f, dist = shootLen * 3.2f * k;
        float hx = shootX + dx * dist, hy = shootY + dy * dist;
        float tail = shootLen * (1f - k * 0.4f);
        float a = (float) Math.sin(Math.PI * k);
        sp.setStyle(Paint.Style.STROKE);
        sp.setStrokeCap(Paint.Cap.ROUND);
        sp.setStrokeWidth(d * 2.2f);
        sp.setShader(new LinearGradient(hx, hy, hx - dx * tail, hy - dy * tail, Math.round(255 * a) << 24 | 0xFFFFFF, 0x00FFFFFF, Shader.TileMode.CLAMP));
        c.drawLine(hx, hy, hx - dx * tail, hy - dy * tail, sp);
        sp.setShader(null);
        sp.setStyle(Paint.Style.FILL);
        sp.setColor(Math.round(255 * a) << 24 | 0xFFFFFF);
        c.drawCircle(hx, hy, d * 2.4f, sp);
    }
}
