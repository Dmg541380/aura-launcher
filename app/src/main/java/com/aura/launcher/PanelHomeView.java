package com.aura.launcher;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapShader;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.view.MotionEvent;
import android.view.View;

import java.util.ArrayList;
import java.util.List;

/**
 * Inicio en panel: barra lateral con accesos de línea fina y, a la derecha, secciones separadas por
 * líneas: hora, fecha, clima, búsqueda y música. Todo se dibuja aquí (una sola vista, sin hijos).
 */
public class PanelHomeView extends View {
    public interface Listener {
        void onSlot(int i);

        void onSlotLong(int i);

        void onName();

        void onNameLong();

        void onSearch();

        void onWeather();

        void onTitle();

        void onArt();

        void onMedia(int what); // 0 anterior · 1 play/pausa · 2 siguiente

        void onSeek(float frac);

        void onLong();

        default void onBattery() {
        }

        /** Widget de cristal (estilo 46) tocado o mantenido: abre su menú de edición. */
        default void onWidgetLong(int idx) {
        }

        default void onVolume(float frac) {
        }

        default void onLetter(char l) {
        }

        default void onFeed() {
        }

        default void onVoice() {
        }

        default void onClock() {
        }

        default void onApps() {
        }

        default void onCalendar() {
        }

        /** 0 sonido · 1 wifi · 2 modo avión · 3 bluetooth */
        default void onSystem(int what) {
        }
    }

    public static class Slot {
        public int glyph;      // 0..7 dibujo propio · 8 letra
        public String initial = "";
        public boolean ok = true;
        public Bitmap icon;     // glifo 9: ícono de la app
        public boolean mono;
        public String pkg, label;  // para el paquete de íconos mínimos
        public int cat = -1;
    }

    private static final int REG_NONE = -1, REG_NAME = 100, REG_SEARCH = 101, REG_WEATHER = 102, REG_TITLE = 103,
            REG_ART = 104, REG_PREV = 105, REG_PLAY = 106, REG_NEXT = 107, REG_BAR = 108;

    private final float d;
    private final Paint fillP = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint line = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint stroke = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint solid = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint txt = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint artP = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path path = new Path();
    private final RectF rf = new RectF();
    private final Path clip = new Path();
    private final Typeface thin = Typeface.create("sans-serif-thin", Typeface.NORMAL);
    private final Typeface light = Typeface.create("sans-serif-light", Typeface.NORMAL);
    private final Typeface med = Typeface.create("sans-serif-medium", Typeface.NORMAL);
    private final Handler ui = new Handler(Looper.getMainLooper());

    private Listener listener;
    private Slot[] slots = new Slot[0];
    private String time = "--:--", day = "", weekday = "", month = "", weather = "", name = "DIEGO G";
    private String title = null, artist = null, track = "";
    private boolean playing;
    private Bitmap art;
    private BitmapShader artShader;
    private long posMs = -1, posAt, durMs;
    private float speed = 1f;
    private float seekDrag = -1f;

    private float sw, colL, colR, w, h;
    private final float[] ly = new float[6];
    private final RectF[] slotR = new RectF[8];
    private final RectF nameR = new RectF(), searchR = new RectF(), weatherR = new RectF(), titleR = new RectF(),
            artR = new RectF(), prevR = new RectF(), playR = new RectF(), nextR = new RectF(), barR = new RectF();
    private final List<RectF> floors = new ArrayList<>();

    private int downReg = REG_NONE;
    private float downX, downY;
    private boolean longFired;
    private final Runnable longRun = () -> {
        longFired = true;
        performHapticFeedback(android.view.HapticFeedbackConstants.LONG_PRESS);
        if (listener == null) return;
        if (downReg >= 0 && downReg < 8) listener.onSlotLong(downReg);
        else if (downReg == REG_NAME) listener.onNameLong();
        else listener.onLong();
    };

    public PanelHomeView(Context c) {
        super(c);
        IconPack.init(c);
        d = c.getResources().getDisplayMetrics().density;
        for (int i = 0; i < slotR.length; i++) slotR[i] = new RectF();
        line.setStrokeWidth(Math.max(1f, d * 0.8f));
        stroke.setStyle(Paint.Style.STROKE);
        stroke.setStrokeCap(Paint.Cap.ROUND);
        stroke.setStrokeJoin(Paint.Join.ROUND);
        txt.setTextAlign(Paint.Align.LEFT);
        setClickable(true);
    }

    private int bgCol = 0xFF0C0E12, sideCol = 0xFF3E444B, fgCol = 0xFFFFFFFF, accent = 0xFFDDB8FF;
    private float radius = 0f;

    public void setColors(int bg, int side, int fg, int accent) {
        bgCol = bg | 0xFF000000;
        sideCol = side | 0xFF000000;
        fgCol = fg | 0xFF000000;
        this.accent = accent | 0xFF000000;
        invalidate();
    }

    private float insetB;
    public final RectF eqRect = new RectF();

    public void setInsetBottom(float b) {
        insetB = b;
        requestLayout();
        invalidate();
    }

    public void setRadius(float px) {
        radius = px;
        invalidate();
    }

    private int fgA(int a) {
        return (a << 24) | (fgCol & 0xFFFFFF);
    }

    public void setListener(Listener l) {
        listener = l;
    }

    public void setSlots(Slot[] s) {
        slots = s;
        invalidate();
    }

    public void setInfo(String time, String day, String weekday, String month, String weather, String name) {
        this.time = time;
        this.day = day;
        this.weekday = weekday;
        this.month = month;
        this.weather = weather;
        this.name = name;
        invalidate();
    }

    public void setMedia(String title, String artist, String track, boolean playing, Bitmap art,
                         long posMs, long posAt, float speed, long durMs) {
        this.title = title;
        this.artist = artist;
        this.track = track == null ? "" : track;
        this.playing = playing;
        if (art != this.art) {
            this.art = art;
            artShader = art == null ? null : new BitmapShader(art, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP);
        }
        this.posMs = posMs;
        this.posAt = posAt;
        this.speed = speed;
        this.durMs = durMs;
        invalidate();
    }

    /** Suelos por donde puede caminar la mascota (coordenadas de esta vista). */
    public List<RectF> floorRects() {
        return floors;
    }

    @Override
    protected void onSizeChanged(int W, int H, int ow, int oh) {
        w = W;
        h = H;
        sw = d * 60f;
        colL = sw + d * 20f;
        colR = w - d * 20f;
        float[] fr = {0f, 0.20f, 0.354f, 0.507f, 0.66f, 1f};
        for (int i = 0; i < 6; i++) ly[i] = h * fr[i];
        floors.clear();
        for (int i = 1; i <= 4; i++) floors.add(new RectF(sw + d * 14f, ly[i], w - d * 14f, ly[i] + 1f));
        float secTop = ly[4], secH = ly[5] - ly[4];
        float eb = Math.min(secTop + secH * 0.965f, H - insetB - d * 8f);
        eqRect.set(colL, eb - d * 22f, colR, eb);
    }

    private float u() {
        return Math.max(0.78f, Math.min(1.12f, h / (d * 700f)));
    }

    // ───────────────────────── dibujo ─────────────────────────

    @Override
    protected void onDraw(Canvas c) {
        if (w <= 0) return;
        float u = u();
        float rad = radius;
        clip.reset();
        rf.set(0, 0, w, h);
        if (rad > 0) clip.addRoundRect(rf, rad, rad, Path.Direction.CW);
        else clip.addRect(rf, Path.Direction.CW);
        c.save();
        c.clipPath(clip);

        // fondo del panel principal y barra lateral más clara
        fillP.setShader(null);
        fillP.setColor(bgCol);
        c.drawRect(0, 0, w, h, fillP);
        fillP.setShader(new LinearGradient(0, 0, 0, h, sideCol, AuriPainter.mix(sideCol, 0xFF000000, 0.22f), Shader.TileMode.CLAMP));
        c.drawRect(0, 0, sw, h, fillP);
        fillP.setShader(null);

        // líneas entre secciones (también cruzan la barra, más oscuras)
        for (int i = 1; i <= 4; i++) {
            line.setColor(fgA(0x2E));
            c.drawLine(sw, ly[i], w, ly[i], line);
            line.setColor(0x38000000);
            c.drawLine(0, ly[i], sw, ly[i], line);
        }

        drawSidebar(c, u);
        drawClock(c, u);
        drawDate(c, u);
        drawWeather(c, u);
        drawSearch(c, u);
        drawMusic(c, u);
        c.restore();

        if (playing && isShown()) postInvalidateDelayed(66);
    }

    private void text(Canvas c, String s, float x, float y, float size, Typeface tf, int color, float spacing, Paint.Align al) {
        txt.setTypeface(tf);
        txt.setTextSize(size);
        txt.setColor(color);
        txt.setLetterSpacing(spacing);
        txt.setTextAlign(al);
        c.drawText(s, x, y, txt);
    }

    private float measure(String s, float size, Typeface tf, float spacing) {
        txt.setTypeface(tf);
        txt.setTextSize(size);
        txt.setLetterSpacing(spacing);
        return txt.measureText(s);
    }

    private void drawSidebar(Canvas c, float u) {
        float cx = sw / 2f;
        for (int g = 0; g < 4; g++) {
            float top = ly[g], bot = ly[g + 1], mid = (top + bot) / 2f;
            float gap = Math.min(d * 46f, (bot - top) * 0.42f);
            for (int k = 0; k < 2; k++) {
                int i = g * 2 + k;
                float cy = mid + (k == 0 ? -gap / 2f : gap / 2f);
                slotR[i].set(0, cy - gap / 2f, sw, cy + gap / 2f);
                Slot s = i < slots.length ? slots[i] : null;
                if (s == null) continue;
                int a = s.ok ? (downReg == i ? 255 : 232) : 80;
                stroke.setColor(fgA(0xFF));
                stroke.setAlpha(a);
                stroke.setStrokeWidth(d * 1.55f);
                glyph(c, s, cx, cy, d * 10.5f * Math.min(1.1f, u));
            }
        }
        // nombre en vertical, letras de contorno
        String n = name == null ? "" : name.toUpperCase();
        float top = ly[4], bot = ly[5];
        float step = d * 23f * Math.min(1.05f, u);
        int cnt = n.length();
        float total = step * (cnt - 1);
        float y0 = (top + bot) / 2f - total / 2f;
        txt.setStyle(Paint.Style.STROKE);
        txt.setStrokeWidth(d * 1.15f);
        for (int i = 0; i < cnt; i++) {
            char ch = n.charAt(i);
            if (ch == ' ') continue;
            float y = y0 + i * step;
            txt.setTypeface(med);
            txt.setTextSize(d * 17f * Math.min(1.05f, u));
            txt.setColor(fgA(0xFF));
            txt.setAlpha(downReg == REG_NAME ? 255 : 225);
            txt.setLetterSpacing(0f);
            txt.setTextAlign(Paint.Align.CENTER);
            c.drawText(String.valueOf(ch), cx, y + d * 6f, txt);
        }
        txt.setStyle(Paint.Style.FILL);
        txt.setAlpha(255);
        nameR.set(0, top, sw, bot);
    }

    private void glyph(Canvas c, Slot s, float cx, float cy, float r) {
        if (s.pkg != null) {
            // paquete de íconos mínimos: botón blanco con glifo, igual que en las demás carátulas
            IconPack.button(c, s.pkg, s.label, s.cat, s.icon, s.mono, cx, cy, r * 2.6f);
            return;
        }
        switch (s.glyph) {
            case 0: { // hexágono con nudo
                hex(c, cx, cy, r, 0f);
                hex(c, cx, cy, r * 0.55f, 30f);
                break;
            }
            case 1: { // círculo con P
                c.drawCircle(cx, cy, r, stroke);
                rf.set(cx - r * 0.28f, cy - r * 0.52f, cx + r * 0.48f, cy + r * 0.2f);
                c.drawArc(rf, -90f, 180f, false, stroke);
                c.drawLine(cx - r * 0.28f, cy - r * 0.52f, cx - r * 0.5f, cy + r * 0.72f, stroke);
                break;
            }
            case 2: { // reddit
                rf.set(cx - r * 0.8f, cy - r * 0.1f, cx + r * 0.8f, cy + r * 0.78f);
                c.drawOval(rf, stroke);
                c.drawCircle(cx - r * 0.82f, cy - r * 0.02f, r * 0.17f, stroke);
                c.drawCircle(cx + r * 0.82f, cy - r * 0.02f, r * 0.17f, stroke);
                solid.setColor(fgA(0xFF));
                solid.setAlpha(stroke.getAlpha());
                c.drawCircle(cx - r * 0.33f, cy + r * 0.3f, r * 0.1f, solid);
                c.drawCircle(cx + r * 0.33f, cy + r * 0.3f, r * 0.1f, solid);
                c.drawLine(cx, cy - r * 0.1f, cx + r * 0.2f, cy - r * 0.75f, stroke);
                c.drawCircle(cx + r * 0.45f, cy - r * 0.8f, r * 0.15f, stroke);
                break;
            }
            case 3: { // avión de papel
                path.reset();
                path.moveTo(cx - r * 0.95f, cy - r * 0.05f);
                path.lineTo(cx + r * 0.95f, cy - r * 0.85f);
                path.lineTo(cx + r * 0.42f, cy + r * 0.85f);
                path.lineTo(cx - r * 0.1f, cy + r * 0.22f);
                path.close();
                c.drawPath(path, stroke);
                c.drawLine(cx - r * 0.1f, cy + r * 0.22f, cx + r * 0.95f, cy - r * 0.85f, stroke);
                path.reset();
                path.moveTo(cx - r * 0.1f, cy + r * 0.22f);
                path.lineTo(cx - r * 0.12f, cy + r * 0.8f);
                path.lineTo(cx + r * 0.22f, cy + r * 0.45f);
                c.drawPath(path, stroke);
                break;
            }
            case 4: { // cámara
                rf.set(cx - r * 0.88f, cy - r * 0.88f, cx + r * 0.88f, cy + r * 0.88f);
                c.drawRoundRect(rf, r * 0.5f, r * 0.5f, stroke);
                c.drawCircle(cx, cy, r * 0.42f, stroke);
                solid.setColor(fgA(0xFF));
                solid.setAlpha(stroke.getAlpha());
                c.drawCircle(cx + r * 0.52f, cy - r * 0.52f, r * 0.08f, solid);
                break;
            }
            case 5: { // molinete
                for (int k = 0; k < 4; k++) {
                    c.save();
                    c.rotate(90f * k, cx, cy);
                    path.reset();
                    path.moveTo(cx, cy);
                    path.lineTo(cx, cy - r);
                    path.cubicTo(cx + r * 0.95f, cy - r * 0.98f, cx + r * 0.98f, cy - r * 0.1f, cx, cy);
                    c.drawPath(path, stroke);
                    c.restore();
                }
                break;
            }
            case 6: { // mensajes
                rf.set(cx - r * 0.88f, cy - r * 0.78f, cx + r * 0.88f, cy + r * 0.42f);
                c.drawRoundRect(rf, r * 0.28f, r * 0.28f, stroke);
                path.reset();
                path.moveTo(cx - r * 0.4f, cy + r * 0.42f);
                path.lineTo(cx - r * 0.5f, cy + r * 0.88f);
                path.lineTo(cx + r * 0.05f, cy + r * 0.42f);
                c.drawPath(path, stroke);
                c.drawLine(cx - r * 0.45f, cy - r * 0.32f, cx + r * 0.45f, cy - r * 0.32f, stroke);
                c.drawLine(cx - r * 0.45f, cy + r * 0.02f, cx + r * 0.15f, cy + r * 0.02f, stroke);
                break;
            }
            case 7: { // teléfono
                rf.set(cx - r * 0.95f, cy - r * 0.95f, cx + r * 0.75f, cy + r * 0.75f);
                c.drawArc(rf, 92f, 86f, false, stroke);
                c.drawLine(cx - r * 0.93f, cy - r * 0.1f, cx - r * 0.5f, cy - r * 0.38f, stroke);
                c.drawLine(cx - r * 0.17f, cy + r * 0.76f, cx + r * 0.1f, cy + r * 0.36f, stroke);
                break;
            }
            case 9: { // ícono de la app (monocromo o en gris)
                if (s.icon != null) {
                    RectF ir = new RectF(cx - r * 1.15f, cy - r * 1.15f, cx + r * 1.15f, cy + r * 1.15f);
                    if (s.mono) artP.setColorFilter(new android.graphics.PorterDuffColorFilter(fgCol, android.graphics.PorterDuff.Mode.SRC_IN));
                    else {
                        android.graphics.ColorMatrix cm = new android.graphics.ColorMatrix();
                        cm.setSaturation(0f);
                        artP.setColorFilter(new android.graphics.ColorMatrixColorFilter(cm));
                    }
                    artP.setShader(null);
                    artP.setAlpha(stroke.getAlpha());
                    c.drawBitmap(s.icon, null, ir, artP);
                    artP.setColorFilter(null);
                    artP.setAlpha(255);
                    break;
                }
                // sin ícono todavía: letra
            }
            default: { // letra de la app
                c.drawCircle(cx, cy, r, stroke);
                String t = s.initial == null || s.initial.isEmpty() ? "·" : s.initial.substring(0, 1).toUpperCase();
                txt.setStyle(Paint.Style.FILL);
                txt.setTypeface(light);
                txt.setTextSize(r * 1.05f);
                txt.setColor(fgA(0xFF));
                txt.setAlpha(stroke.getAlpha());
                txt.setLetterSpacing(0f);
                txt.setTextAlign(Paint.Align.CENTER);
                c.drawText(t, cx, cy + r * 0.36f, txt);
                txt.setAlpha(255);
            }
        }
    }

    private void hex(Canvas c, float cx, float cy, float r, float rot) {
        path.reset();
        for (int i = 0; i < 6; i++) {
            double a = Math.toRadians(60 * i - 90 + rot);
            float x = cx + (float) Math.cos(a) * r, y = cy + (float) Math.sin(a) * r;
            if (i == 0) path.moveTo(x, y);
            else path.lineTo(x, y);
        }
        path.close();
        c.drawPath(path, stroke);
    }

    private void drawClock(Canvas c, float u) {
        float secH = ly[1] - ly[0];
        float size = Math.min(d * 66f * u, secH * 0.56f);
        float maxW = (colR - colL) * 0.92f;
        while (measure(time, size, thin, 0.02f) > maxW && size > d * 30f) size -= d;
        float cx = (colL + colR) / 2f;
        text(c, time, cx, (ly[0] + ly[1]) / 2f + size * 0.34f, size, thin, fgA(0xF5), 0.02f, Paint.Align.CENTER);
    }

    private void drawDate(Canvas c, float u) {
        float top = ly[1], bot = ly[2], mid = (top + bot) / 2f;
        float size = Math.min(d * 62f * u, (bot - top) * 0.7f);
        float numW = measure(day, size, thin, 0f);
        float small = d * 12f * u, big = d * 14f * u;
        float wdW = measure(weekday, small, light, 0.12f);
        float moW = measure(month, big, light, 0.1f);
        float gap = d * 10f;
        float total = numW + gap + Math.max(wdW, moW);
        float x0 = (colL + colR) / 2f - total / 2f;
        float base = mid + size * 0.34f;
        text(c, day, x0, base, size, thin, fgA(0xF5), 0f, Paint.Align.LEFT);
        float capTop = base - size * 0.70f;
        text(c, weekday, x0 + numW + gap, capTop + small + d * 1f, small, light, fgA(0xB0), 0.12f, Paint.Align.LEFT);
        text(c, month, x0 + numW + gap, capTop + small + d * 1f + big + d * 4f, big, light, fgA(0xE6), 0.1f, Paint.Align.LEFT);
        weatherR.set(0, 0, 0, 0);
    }

    private void drawWeather(Canvas c, float u) {
        float top = ly[2], bot = ly[3];
        float size = Math.min(d * 29f * u, (bot - top) * 0.4f);
        String s = weather == null ? "" : weather;
        float maxW = (colR - colL) * 0.94f;
        while (measure(s, size, thin, 0.02f) > maxW && size > d * 14f) size -= d * 0.5f;
        text(c, s, (colL + colR) / 2f, (top + bot) / 2f + size * 0.34f, size, thin, fgA(0xEE), 0.02f, Paint.Align.CENTER);
        weatherR.set(colL, top, colR, bot);
    }

    private void drawSearch(Canvas c, float u) {
        float top = ly[3], bot = ly[4], mid = (top + bot) / 2f;
        float size = Math.min(d * 17f * u, (bot - top) * 0.3f);
        float cx = (colL + colR - d * 36f) / 2f;
        text(c, "buscar algo", cx, mid + size * 0.2f, size, thin, fgA(0xEE), 0.22f, Paint.Align.CENTER);
        // puntos bajo el texto
        solid.setColor(fgA(0xFF));
        solid.setAlpha(190);
        for (int i = 0; i < 6; i++) c.drawCircle(cx - d * 22.5f + i * d * 9f, mid + size * 0.2f + d * 14f, d * 1.25f, solid);
        // lupa
        float ix = colR - d * 18f, iy = mid;
        stroke.setColor(fgA(0xFF));
        stroke.setAlpha(downReg == REG_SEARCH ? 255 : 235);
        stroke.setStrokeWidth(d * 2f);
        c.drawCircle(ix - d * 2f, iy - d * 2f, d * 8f, stroke);
        c.drawLine(ix + d * 3.8f, iy + d * 3.8f, ix + d * 9f, iy + d * 9f, stroke);
        searchR.set(colL, top, colR, bot);
    }

    private void drawMusic(Canvas c, float u) {
        float top = ly[4], bot = ly[5], secH = bot - top;
        // sin ecualizador: el contenido se reparte en la parte visible (sobre la barra de gestos)
        float eh = Math.max(secH * 0.6f, Math.min(bot, h - insetB - d * 10f) - top);
        float x = colL;
        float tSize = Math.min(d * 31f * u, secH * 0.16f);
        float artD = Math.min(Math.min(d * 86f * u, (colR - colL) * 0.3f), secH * 0.42f);
        float textMaxW = colR - colL - artD - d * 12f;
        String head = "pon música.";
        while (measure(head, tSize, thin, 0.01f) > textMaxW && tSize > d * 16f) tSize -= d * 0.5f;
        float ty = top + eh * 0.22f + tSize * 0.5f;
        text(c, head, x, ty, tSize, thin, downReg == REG_TITLE ? fgA(0xFF) : fgA(0xF2), 0.01f, Paint.Align.LEFT);
        titleR.set(x, top + d * 6f, x + textMaxW, ty + d * 40f);

        // artista y tema
        float s1 = d * 12.5f * u;
        String a1 = artist != null && !artist.isEmpty() ? artist : (title == null ? "DMG Sound" : "");
        String a2 = title != null ? title : "toca para abrir tu música";
        text(c, ellip(a1, s1, textMaxW), x, ty + d * 24f * u, s1, light, fgA(0xA6), 0.04f, Paint.Align.LEFT);
        text(c, ellip(a2, s1 * 0.92f, textMaxW), x, ty + d * 41f * u, s1 * 0.92f, light, fgA(0x80), 0.03f, Paint.Align.LEFT);

        // controles: tres círculos blancos
        float cy = top + eh * 0.67f;
        float cd = d * 26f * Math.min(1.05f, u);
        float gap = d * 12f;
        float cx0 = x + cd / 2f;
        float[] cxs = {cx0, cx0 + cd + gap, cx0 + 2 * (cd + gap)};
        RectF[] rs = {prevR, playR, nextR};
        for (int i = 0; i < 3; i++) {
            solid.setColor(fgA(0xFF));
            solid.setAlpha(downReg == REG_PREV + i ? 255 : 240);
            c.drawCircle(cxs[i], cy, cd / 2f, solid);
            rs[i].set(cxs[i] - cd / 2f - gap / 2f, cy - cd / 2f - d * 8f, cxs[i] + cd / 2f + gap / 2f, cy + cd / 2f + d * 8f);
            solid.setColor(bgCol);
            float g = cd * 0.2f;
            path.reset();
            if (i == 1) {
                if (playing) {
                    c.drawRect(cxs[i] - g * 0.95f, cy - g * 1.05f, cxs[i] - g * 0.2f, cy + g * 1.05f, solid);
                    c.drawRect(cxs[i] + g * 0.2f, cy - g * 1.05f, cxs[i] + g * 0.95f, cy + g * 1.05f, solid);
                } else {
                    path.moveTo(cxs[i] - g * 0.7f, cy - g * 1.15f);
                    path.lineTo(cxs[i] + g * 1.1f, cy);
                    path.lineTo(cxs[i] - g * 0.7f, cy + g * 1.15f);
                    path.close();
                    c.drawPath(path, solid);
                }
            } else {
                float dir = i == 0 ? -1f : 1f;
                // barra + triángulo
                c.drawRect(cxs[i] + dir * g * 0.95f - g * 0.18f, cy - g * 0.95f, cxs[i] + dir * g * 0.95f + g * 0.18f, cy + g * 0.95f, solid);
                path.moveTo(cxs[i] - dir * g * 0.9f, cy - g * 0.95f);
                path.lineTo(cxs[i] + dir * g * 0.7f, cy);
                path.lineTo(cxs[i] - dir * g * 0.9f, cy + g * 0.95f);
                path.close();
                c.drawPath(path, solid);
            }
        }

        // barra de progreso
        float by = top + eh * 0.86f;
        float bw = Math.min(d * 118f, textMaxW);
        float frac = seekDrag >= 0 ? seekDrag : progress();
        fillP.setShader(null);
        fillP.setColor(fgA(0x66));
        rf.set(x, by - d * 2f, x + bw, by + d * 2f);
        c.drawRoundRect(rf, d * 2f, d * 2f, fillP);
        fillP.setColor(accent);
        rf.set(x, by - d * 2f, x + Math.max(d * 6f, bw * frac), by + d * 2f);
        c.drawRoundRect(rf, d * 2f, d * 2f, fillP);
        fillP.setColor(accent);
        float kx = x + Math.max(d * 3f, bw * frac);
        c.drawRect(kx - d * 3f, by - d * 3.5f, kx + d * 3f, by + d * 3.5f, fillP);
        barR.set(x - d * 6f, by - d * 16f, x + bw + d * 6f, by + d * 16f);

        // disco / carátula
        float acx = colR - artD / 2f - d * 4f, acy = top + eh * 0.58f;
        artR.set(acx - artD / 2f, acy - artD / 2f, acx + artD / 2f, acy + artD / 2f);
        c.save();
        if (playing) c.rotate((SystemClock.uptimeMillis() % 24000L) / 24000f * 360f, acx, acy);
        if (artShader != null && art != null) {
            Matrix m = new Matrix();
            float sc = artD / Math.min(art.getWidth(), art.getHeight());
            m.setScale(sc, sc);
            m.postTranslate(acx - art.getWidth() * sc / 2f, acy - art.getHeight() * sc / 2f);
            artShader.setLocalMatrix(m);
            artP.setShader(artShader);
            c.drawCircle(acx, acy, artD / 2f, artP);
        } else {
            solid.setColor(0xFFF1F1EE);
            solid.setAlpha(255);
            c.drawCircle(acx, acy, artD / 2f, solid);
            stroke.setColor(0x33000000);
            stroke.setStrokeWidth(d * 0.8f);
            for (int i = 1; i <= 4; i++) c.drawCircle(acx, acy, artD / 2f * (0.3f + i * 0.14f), stroke);
            solid.setColor(0xFF15181D);
            c.drawCircle(acx, acy, artD * 0.11f, solid);
        }
        c.restore();
    }

    private float progress() {
        if (durMs <= 0 || posMs < 0) return 0f;
        long p = posMs;
        if (playing) p += (long) ((SystemClock.elapsedRealtime() - posAt) * speed);
        return Math.max(0f, Math.min(1f, p / (float) durMs));
    }

    private String ellip(String s, float size, float maxW) {
        if (s == null) return "";
        txt.setTypeface(light);
        txt.setTextSize(size);
        txt.setLetterSpacing(0.04f);
        if (txt.measureText(s) <= maxW) return s;
        int n = s.length();
        while (n > 1 && txt.measureText(s.substring(0, n) + "…") > maxW) n--;
        return s.substring(0, n) + "…";
    }

    // ───────────────────────── toque ─────────────────────────

    private int regionAt(float x, float y) {
        for (int i = 0; i < 8; i++) if (slotR[i].contains(x, y)) return i;
        if (nameR.contains(x, y)) return REG_NAME;
        if (prevR.contains(x, y)) return REG_PREV;
        if (playR.contains(x, y)) return REG_PLAY;
        if (nextR.contains(x, y)) return REG_NEXT;
        if (barR.contains(x, y)) return REG_BAR;
        if (artR.contains(x, y)) return REG_ART;
        if (titleR.contains(x, y)) return REG_TITLE;
        if (searchR.contains(x, y)) return REG_SEARCH;
        if (weatherR.contains(x, y)) return REG_WEATHER;
        return REG_NONE;
    }

    @Override
    public boolean onTouchEvent(MotionEvent e) {
        float x = e.getX(), y = e.getY();
        switch (e.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                downReg = regionAt(x, y);
                downX = x;
                downY = y;
                longFired = false;
                ui.postDelayed(longRun, 480);
                if (downReg == REG_BAR) seekDrag = fracAt(x);
                invalidate();
                return true;
            case MotionEvent.ACTION_MOVE:
                if (downReg == REG_BAR) {
                    seekDrag = fracAt(x);
                    ui.removeCallbacks(longRun);
                    invalidate();
                } else if (Math.abs(x - downX) > d * 14f || Math.abs(y - downY) > d * 14f) {
                    ui.removeCallbacks(longRun);
                    // el deslizamiento lo resuelve el lanzador (cambiar de página, abrir apps…)
                    downReg = REG_NONE;
                    invalidate();
                }
                return true;
            case MotionEvent.ACTION_UP: {
                ui.removeCallbacks(longRun);
                int reg = downReg;
                downReg = REG_NONE;
                if (reg == REG_BAR) {
                    float f = fracAt(x);
                    seekDrag = -1f;
                    if (listener != null) listener.onSeek(f);
                    invalidate();
                    return true;
                }
                invalidate();
                if (longFired || listener == null) return true;
                if (reg != regionAt(x, y)) return true;
                performHapticFeedback(android.view.HapticFeedbackConstants.VIRTUAL_KEY);
                if (reg >= 0 && reg < 8) listener.onSlot(reg);
                else if (reg == REG_NAME) listener.onName();
                else if (reg == REG_SEARCH) listener.onSearch();
                else if (reg == REG_WEATHER) listener.onWeather();
                else if (reg == REG_TITLE) listener.onTitle();
                else if (reg == REG_ART) listener.onArt();
                else if (reg == REG_PREV) listener.onMedia(0);
                else if (reg == REG_PLAY) listener.onMedia(1);
                else if (reg == REG_NEXT) listener.onMedia(2);
                return true;
            }
            case MotionEvent.ACTION_CANCEL:
                ui.removeCallbacks(longRun);
                downReg = REG_NONE;
                seekDrag = -1f;
                invalidate();
                return true;
        }
        return super.onTouchEvent(e);
    }

    private float fracAt(float x) {
        float bw = barR.width() - d * 12f;
        return Math.max(0f, Math.min(1f, (x - (barR.left + d * 6f)) / bw));
    }
}
