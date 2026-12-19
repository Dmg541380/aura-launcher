package com.aura.launcher;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapShader;
import android.graphics.Canvas;
import android.graphics.ColorMatrix;
import android.graphics.ColorMatrixColorFilter;
import android.graphics.LinearGradient;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffColorFilter;
import android.graphics.RadialGradient;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.SweepGradient;
import android.graphics.Typeface;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.view.HapticFeedbackConstants;
import android.view.MotionEvent;
import android.view.View;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.Random;

/**
 * Estilos de inicio a pantalla completa (además del panel). Cada estilo se dibuja aquí con
 * zonas táctiles propias; todos comparten los mismos datos y los 8 accesos del estilo.
 */
public class HomeStylesView extends View {
    public static final int BURBUJAS = 1, ANALOGICO = 2, DIAGONAL = 3, CALENDARIO = 4, BARRA_ROJA = 5,
            LUNA = 6, NEUMORFICO = 7, PASTEL = 8, EDITORIAL = 9;

    public static class Slot {
        public Bitmap icon, color;
        /** Ícono propio de esta carátula (galería, paquete de otra app u original); null = el de Aura. */
        public Bitmap custom;
        public int badge;
        public boolean mono, ok = true;
        public String label = "";
        public String pkg;
        public int cat = -1;
    }

    public static class Data {
        public int hour, minute, day, year, dow, month;
        public boolean h24;
        public String ampm = "", weekday = "", weekdayShort = "", monthName = "", monthShort = "";
        public boolean hasWeather;
        public int temp;
        public String weatherDesc = "";
        public int batt = 100;
        public boolean charging;
        public String name = "";
        public String title, artist;
        public boolean playing;
        public Bitmap art;
        public long pos = -1, posAt, dur;
        public float speed = 1f;
        public int accent = 0xFFDDB8FF;
        public int notifs;
        public String musicApp;
        // datos extra para las carátulas nuevas
        public boolean wifiOn, btOn, wifiLinked;
        public String wifiName;
        public String alarmTime, alarmAmPm, alarmDay;
        public float vol = -1f;
        public String alarm;
        public String[] nApp = new String[0], nTitle = new String[0], nText = new String[0];
        public long[] nTime = new long[0];
        public int wCode = -1, hum = -1, wind = -1;
        public int[] dMax = new int[0], dMin = new int[0], dCode = new int[0];
    }

    /** Cuántos accesos tiene cada estilo (los nuevos traen más). */
    public static int slotCount(int st) {
        final int[] n = {4, 7, 20, 9, 12, 6, 3, 9, 10, 4, 6, 4, 9, 7, 9, 12, 20, 4, 5, 5, 5};
        return st >= 30 && st < 30 + n.length ? n[st - 30] : 8;
    }

    static final int A_VOL = 50, A_SEEK = 51, A_FEED = 52, A_VOICE = 53, A_LETTER = 60;

    static final int A_SEARCH = 20, A_WEATHER = 21, A_MUSIC = 22, A_PREV = 23, A_PLAY = 24, A_NEXT = 25, A_NAME = 26,
            A_BATT = 27, A_CLOCK = 28, A_APPS = 29, A_CAL = 30, A_SETTINGS = 31;

    final float d;
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint st = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint tp = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint bp = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    private final Path path = new Path();
    private final RectF r = new RectF();
    private final Handler ui = new Handler(Looper.getMainLooper());
    private final ColorMatrixColorFilter grayF;

    private final Typeface thin = Typeface.create("sans-serif-thin", Typeface.NORMAL);
    private final Typeface light = Typeface.create("sans-serif-light", Typeface.NORMAL);
    private final Typeface reg = Typeface.create("sans-serif", Typeface.NORMAL);
    private final Typeface med = Typeface.create("sans-serif-medium", Typeface.NORMAL);
    private final Typeface bold = Typeface.create("sans-serif", Typeface.BOLD);
    private final Typeface black = Typeface.create("sans-serif-black", Typeface.NORMAL);
    private final Typeface cond = Typeface.create("sans-serif-condensed-light", Typeface.NORMAL);
    private final Typeface script = Typeface.create("cursive", Typeface.BOLD);
    private final Typeface casual = Typeface.create("casual", Typeface.NORMAL);
    private final Typeface mono = Typeface.create("monospace", Typeface.NORMAL);
    private final Typeface condB = Typeface.create("sans-serif-condensed", Typeface.BOLD);
    private final Typeface serifB = Typeface.create("serif", Typeface.BOLD);
    private final Typeface serif = Typeface.create("serif", Typeface.NORMAL);

    private int style = BURBUJAS;
    Data data = new Data();
    private Slot[] slots = new Slot[0];
    private PanelHomeView.Listener listener;
    float W, H, u = 1f, insetB;

    private final List<RectF> regR = new ArrayList<>();
    private final List<Integer> regA = new ArrayList<>();
    private final List<RectF> floors = new ArrayList<>();

    private int downA = -1;
    private float downX, downY;
    private boolean longFired;
    private final Runnable longRun = () -> {
        longFired = true;
        performHapticFeedback(HapticFeedbackConstants.LONG_PRESS);
        if (listener == null) return;
        if (style == 46) {
            int wi = GlassHome.widgetAt(downX, downY);
            if (wi >= 0 && (downA < 0 || downA >= 20)) {
                listener.onWidgetLong(wi);
                return;
            }
        }
        if (downA >= NewFaces.A_TASK && downA < NewFaces.A_TASK + 10) {
            listener.onWidgetLong(downA - NewFaces.A_TASK);
            return;
        }
        if (downA >= 0 && downA < 20) listener.onSlotLong(downA);
        else if (downA == A_NAME) listener.onNameLong();
        else listener.onLong();
    };

    /** Aura 5.6: con el cajón abierto el inicio queda difuminado detrás; se congela para no repetir el desenfoque. */
    private boolean covered;

    void setCovered(boolean on) {
        if (covered == on) return;
        covered = on;
        if (!on) invalidate();
    }

    public HomeStylesView(Context c) {
        super(c);
        d = c.getResources().getDisplayMetrics().density;
        Bg.init(c);
        Fx.init(c);
        IconPack.init(c);
        ColorMatrix cm = new ColorMatrix();
        cm.setSaturation(0f);
        grayF = new ColorMatrixColorFilter(cm);
        st.setStyle(Paint.Style.STROKE);
        st.setStrokeCap(Paint.Cap.ROUND);
        st.setStrokeJoin(Paint.Join.ROUND);
        setClickable(true);
    }

    public void setListener(PanelHomeView.Listener l) {
        listener = l;
    }

    public void setStyle(int s) {
        if (s != style) playEnter();
        style = s;
        invalidate();
    }

    // ───────── ayudas para las carátulas de NewFaces ─────────

    long enterAt = SystemClock.uptimeMillis();

    /** Repite la entrada animada de la carátula (al volver al inicio o al elegirla). */
    public void playEnter() {
        enterAt = SystemClock.uptimeMillis();
        invalidate();
    }

    /** Avance 0→1 de una pieza de la entrada, con suavizado; sigue pidiendo cuadros mientras dure. */
    float enter(long delay, long dur) {
        // las miniaturas del selector se dibujan fuera de pantalla: siempre completas
        if (!isAttachedToWindow()) return 1f;
        float t = (SystemClock.uptimeMillis() - enterAt - delay) / (float) dur;
        if (t < 1f) postInvalidateOnAnimation();
        if (t <= 0f) return 0f;
        if (t >= 1f) return 1f;
        float q = 1f - t;
        return 1f - q * q * q * q;
    }

    void appButton(Canvas c, int i, float cx, float cy, float size) {
        cicon(c, i, cx, cy, size);
        slotReg(i, cx, cy, Math.max(size * 0.6f, d * 22));
    }

    void appGlyph(Canvas c, int i, float cx, float cy, float size, int col) {
        glyphIcon(c, i, cx, cy, size, col);
        slotReg(i, cx, cy, Math.max(size * 0.8f, d * 22));
    }

    void mediaGlyph(Canvas c, int kind, float cx, float cy, float s, int col) {
        glyph(c, kind, cx, cy, s, col);
    }

    void floorAt(float l, float top, float rr) {
        floor(l, top, rr);
    }

    float musicProgress() {
        return progress();
    }

    String musicLine() {
        return musicTitle();
    }

    String musicSubLine() {
        return musicSub();
    }

    String clockText() {
        return timeStr();
    }

    public int getStyle() {
        return style;
    }

    public void setData(Data dt) {
        data = dt;
        invalidate();
    }

    public void setSlots(Slot[] s) {
        slots = s;
        invalidate();
    }

    public void setInsetBottom(float b) {
        insetB = b;
        invalidate();
    }


    // ── textos dibujados: Auri no se para donde taparía letras ──
    static HomeStylesView drawing;
    private final List<RectF> textBoxes = new ArrayList<>();
    private int textN;
    private final Matrix baseInv = new Matrix(), curM = new Matrix();

    /** Dibuja un texto y anota su caja para que Auri no se pare encima de él. */
    static void dt(Canvas c, String s, float x, float y, Paint tp) {
        c.drawText(s, x, y, tp);
        HomeStylesView v = drawing;
        if (v != null && s != null && !s.isEmpty()) v.noteText(c, s, x, y, tp);
    }

    @SuppressWarnings("deprecation")
    private void noteText(Canvas c, String s, float x, float y, Paint tp) {
        float w = tp.measureText(s);
        Paint.Align a = tp.getTextAlign();
        float l = a == Paint.Align.CENTER ? x - w / 2f : a == Paint.Align.RIGHT ? x - w : x;
        RectF r;
        if (textN < textBoxes.size()) r = textBoxes.get(textN);
        else {
            r = new RectF();
            textBoxes.add(r);
        }
        textN++;
        r.set(l, y + tp.ascent(), l + w, y + tp.descent());
        c.getMatrix(curM);
        curM.postConcat(baseInv);
        curM.mapRect(r);
    }

    /** Quita de los pisos de Auri los tramos donde su cuerpo taparía un texto. */
    private void pruneFloors() {
        if (floors.isEmpty() || textN == 0) return;
        float zone = d * 58, pad = d * 4, minW = d * 64;
        List<RectF> out = new ArrayList<>();
        List<float[]> segs = new ArrayList<>();
        for (RectF f : floors) {
            segs.clear();
            segs.add(new float[]{f.left, f.right});
            for (int i = 0; i < textN; i++) {
                RectF t = textBoxes.get(i);
                if (t.bottom <= f.top - zone || t.top >= f.top - d * 2) continue;
                float cl = t.left - pad, cr = t.right + pad;
                for (int k = segs.size() - 1; k >= 0; k--) {
                    float[] sg = segs.get(k);
                    if (cr <= sg[0] || cl >= sg[1]) continue;
                    segs.remove(k);
                    if (cl - sg[0] >= minW) segs.add(new float[]{sg[0], cl});
                    if (sg[1] - cr >= minW) segs.add(new float[]{cr, sg[1]});
                }
                if (segs.isEmpty()) break;
            }
            for (float[] sg : segs) out.add(new RectF(sg[0], f.top, sg[1], f.bottom));
        }
        if (out.isEmpty()) return; // sin un sitio libre, Auri conserva sus pisos de siempre
        floors.clear();
        floors.addAll(out);
    }

    public List<RectF> floorRects() {
        return floors;
    }

    @Override
    protected void onSizeChanged(int w, int h, int ow, int oh) {
        W = w;
        H = h;
        u = 1.28f * Math.max(0.8f, Math.min(1.1f, Math.min(h / (d * 760f), w / (d * 350f))));
    }

    // ───────────────────────── utilidades ─────────────────────────

    /** Ajuste de escala por estilo: los diseños muy cargados se encogen un poco para que todo quepa. */
    static final float[] STYLE_U = {1, 0.95f, 1, 1, 0.9f, 0.92f, 1, 0.88f, 1, 1,
            1, 1, 0.82f, 0.92f, 1, 0.85f, 1, 1, 1, 1,
            0.9f, 1, 1, 1, 1, 1, 1, 1, 1, 1,
            1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1};

    private float dp(float v) {
        return v * d * u * (style >= 0 && style < STYLE_U.length ? STYLE_U[style] : 1f);
    }

    /** Tamaño real del texto: lo pequeño se agranda (mínimo legible ~11 sp), lo grande queda igual. */
    static float ts(float sz) {
        if (sz >= 16) return sz;
        if (sz < 6.5f) return sz * 1.15f;
        return Math.min(Math.max(10f, sz * 1.12f), 16f);
    }

    private void t(Canvas c, String s, float x, float y, float sz, Typeface tf, int col, Paint.Align al, float sp) {
        if (s == null) return;
        tp.setStyle(Paint.Style.FILL);
        tp.setTypeface(tf);
        tp.setTextSize(dp(ts(sz)));
        tp.setColor(col);
        tp.setTextAlign(al);
        tp.setLetterSpacing(sp);
        dt(c, s, x, y, tp);
    }

    private float tw(String s, float sz, Typeface tf, float sp) {
        tp.setTypeface(tf);
        tp.setTextSize(dp(ts(sz)));
        tp.setLetterSpacing(sp);
        return s == null ? 0 : tp.measureText(s);
    }

    /** Ajusta el tamaño para que el texto quepa en maxW. */
    private float fit(String s, float sz, Typeface tf, float sp, float maxW) {
        while (sz > 8 && tw(s, sz, tf, sp) > maxW) sz -= 0.5f;
        return sz;
    }

    private String ell(String s, float sz, Typeface tf, float maxW) {
        if (s == null) return "";
        if (tw(s, sz, tf, 0) <= maxW) return s;
        int k = s.length();
        while (k > 1 && tw(s.substring(0, k) + "…", sz, tf, 0) > maxW) k--;
        return s.substring(0, k) + "…";
    }

    /** Zoom de un estilo compacto: las zonas táctiles y los suelos siguen al dibujo ampliado. */
    private float zs = 1f, zx, zy;

    private float zX(float x) {
        return zx + (x - zx) * zs;
    }

    private float zY(float y) {
        return zy + (y - zy) * zs;
    }

    void reg(float l, float tt, float rr, float b, int a) {
        regR.add(new RectF(zX(l), zY(tt), zX(rr), zY(b)));
        regA.add(a);
    }

    private void floor(float l, float top, float rr) {
        if (rr - l > dp(60)) floors.add(new RectF(zX(l), zY(top), zX(rr), zY(top) + 1));
    }

    private static int al(int c, float a) {
        return (Math.round((c >>> 24) * Math.max(0, Math.min(1, a))) << 24) | (c & 0xFFFFFF);
    }

    private static int mix(int a, int b, float t) {
        return AuriPainter.mix(a, b, t);
    }

    Slot slot(int i) {
        return i < slots.length ? slots[i] : null;
    }

    /**
     * Ícono de un acceso con el paquete mínimo de Aura: botón blanco redondo con el glifo azul
     * pizarra (el mismo en todas las carátulas). col solo tiñe el punto de un acceso vacío.
     */
    private void icon(Canvas c, int i, float cx, float cy, float size, int col) {
        float dd = Math.max(size * 1.3f, d * 34f) * iconK;
        Slot s = slot(i);
        if (s == null || !s.ok) {
            p.setColor(al(col, 0.3f));
            c.drawCircle(cx, cy, dd * 0.1f, p);
            return;
        }
        if (s.custom != null) custom(c, s.custom, cx, cy, dd * 0.92f);
        else IconPack.button(c, s.pkg, s.label, s.cat, s.icon, s.mono, cx, cy, dd);
    }

    /** Tamaño de los íconos de esta carátula (editor de íconos), 1 = el del diseño. */
    float iconK = 1f;

    public void setIconScale(float k) {
        iconK = Math.max(0.5f, Math.min(1.8f, k));
        invalidate();
    }

    private final RectF customR = new RectF();
    private final Paint customP = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);

    /** Ícono propio con una sombra suave para que se lea sobre cualquier fondo. */
    private void custom(Canvas c, Bitmap b, float cx, float cy, float size) {
        if (b.isRecycled()) return;
        float h = size / 2f;
        p.setColor(0x26000000);
        c.drawCircle(cx, cy + size * 0.05f, h * 0.9f, p);
        customR.set(cx - h, cy - h, cx + h, cy + h);
        c.drawBitmap(b, null, customR, customP);
    }

    /** Solo el glifo del paquete (para baldosas o fondos de color que ya trae el diseño). */
    void glyphIcon(Canvas c, int i, float cx, float cy, float size, int col) {
        Slot s = slot(i);
        if (s == null || !s.ok) {
            p.setColor(al(col, 0.3f));
            c.drawCircle(cx, cy, size * 0.12f, p);
            return;
        }
        if (s.custom != null) custom(c, s.custom, cx, cy, size * 1.05f * iconK);
        else IconPack.mark(c, s.pkg, s.label, s.cat, s.icon, s.mono, false, cx, cy, size * 1.15f * iconK, col);
    }

    /** Ícono solo de contorno (sin disco), como en las referencias de línea fina. */
    private void lineSlotF(Canvas c, int i, float fx, float fy, float fsize, int col) {
        float cx = X(fx), cy = Y(fy), sz = S(fsize) * iconK;
        Slot sl = slot(i);
        if (sl == null || !sl.ok) {
            p.setColor(al(col, 0.3f));
            c.drawCircle(cx, cy, sz * 0.1f, p);
        } else if (sl.custom != null) custom(c, sl.custom, cx, cy, sz * 1.05f);
        else IconPack.mark(c, sl.pkg, sl.label, sl.cat, sl.icon, sl.mono, true, cx, cy, sz * 1.1f, col);
        slotReg(i, cx, cy, Math.max(sz * 0.8f, d * 22));
    }

    /** Estilos que muestran una foto y aceptan una foto propia. */
    static boolean takesPhoto(int st) {
        switch (st) {
            case 6: case 8: case 9: case 11: case 17: case 18: case 19: case 20: case 21: case 23: case 24:
            case 28: case 31: case 33: case 34: case 35: case 36: case 37: case 38: case 39: case 41: case 42: case 46: case 47:
                return true;
        }
        return false;
    }

    void slotReg(int i, float cx, float cy, float half) {
        reg(cx - half, cy - half, cx + half, cy + half, i);
    }

    /** 0 anterior · 1 play · 2 pausa · 3 siguiente · 4 nota */
    private void glyph(Canvas c, int kind, float cx, float cy, float s, int col) {
        p.setColor(col);
        path.reset();
        switch (kind) {
            case 1:
                path.moveTo(cx - s * 0.35f, cy - s * 0.5f);
                path.lineTo(cx + s * 0.5f, cy);
                path.lineTo(cx - s * 0.35f, cy + s * 0.5f);
                path.close();
                c.drawPath(path, p);
                break;
            case 2:
                c.drawRect(cx - s * 0.4f, cy - s * 0.48f, cx - s * 0.1f, cy + s * 0.48f, p);
                c.drawRect(cx + s * 0.1f, cy - s * 0.48f, cx + s * 0.4f, cy + s * 0.48f, p);
                break;
            case 0:
            case 3: {
                float dir = kind == 0 ? -1f : 1f;
                c.drawRect(cx + dir * s * 0.42f - s * 0.08f, cy - s * 0.45f, cx + dir * s * 0.42f + s * 0.08f, cy + s * 0.45f, p);
                path.moveTo(cx - dir * s * 0.45f, cy - s * 0.45f);
                path.lineTo(cx + dir * s * 0.3f, cy);
                path.lineTo(cx - dir * s * 0.45f, cy + s * 0.45f);
                path.close();
                c.drawPath(path, p);
                break;
            }
            default:
                c.drawCircle(cx - s * 0.18f, cy + s * 0.3f, s * 0.18f, p);
                st.setColor(col);
                st.setStrokeWidth(s * 0.1f);
                c.drawLine(cx, cy + s * 0.3f, cx, cy - s * 0.45f, st);
                c.drawLine(cx, cy - s * 0.45f, cx + s * 0.32f, cy - s * 0.3f, st);
        }
    }

    private void controls(Canvas c, float x0, float cy, float s, float gap, int col) {
        s = Math.max(s, dp(12));
        gap = Math.max(gap, dp(30));
        glyph(c, 0, x0, cy, s, col);
        glyph(c, data.playing ? 2 : 1, x0 + gap, cy, s, col);
        glyph(c, 3, x0 + 2 * gap, cy, s, col);
        reg(x0 - gap / 2f, cy - gap / 2f, x0 + gap / 2f, cy + gap / 2f, A_PREV);
        reg(x0 + gap / 2f, cy - gap / 2f, x0 + gap * 1.5f, cy + gap / 2f, A_PLAY);
        reg(x0 + gap * 1.5f, cy - gap / 2f, x0 + gap * 2.5f, cy + gap / 2f, A_NEXT);
    }

    private float progress() {
        if (data.dur <= 0 || data.pos < 0) return 0f;
        long ps = data.pos;
        if (data.playing) ps += (long) ((SystemClock.elapsedRealtime() - data.posAt) * data.speed);
        return Math.max(0f, Math.min(1f, ps / (float) data.dur));
    }

    private void art(Canvas c, float cx, float cy, float rad, int fallback, boolean round) {
        if (data.art != null) {
            BitmapShader sh = new BitmapShader(data.art, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP);
            Matrix m = new Matrix();
            float sc = rad * 2f / Math.min(data.art.getWidth(), data.art.getHeight());
            m.setScale(sc, sc);
            m.postTranslate(cx - data.art.getWidth() * sc / 2f, cy - data.art.getHeight() * sc / 2f);
            sh.setLocalMatrix(m);
            p.setShader(sh);
            if (round) c.drawCircle(cx, cy, rad, p);
            else {
                r.set(cx - rad, cy - rad, cx + rad, cy + rad);
                c.drawRoundRect(r, rad * 0.25f, rad * 0.25f, p);
            }
            p.setShader(null);
        } else {
            p.setAlpha(255);
            p.setShader(new LinearGradient(cx - rad, cy - rad, cx + rad, cy + rad, fallback, mix(fallback, 0xFF000000, 0.5f), Shader.TileMode.CLAMP));
            if (round) c.drawCircle(cx, cy, rad, p);
            else {
                r.set(cx - rad, cy - rad, cx + rad, cy + rad);
                c.drawRoundRect(r, rad * 0.25f, rad * 0.25f, p);
            }
            p.setShader(null);
            glyph(c, 4, cx, cy, rad * 0.9f, 0xEEFFFFFF);
        }
    }

    private String musicTitle() {
        return data.title != null && !data.title.isEmpty() ? data.title : "Pon música";
    }

    private String musicSub() {
        if (data.title == null) return "Toca para abrir DMG Sound";
        return data.artist != null ? data.artist : data.playing ? "Sonando" : "En pausa";
    }

    private String timeStr() {
        int h = data.h24 ? data.hour : (data.hour % 12 == 0 ? 12 : data.hour % 12);
        return (h < 10 && data.h24 ? "0" : "") + h + ":" + (data.minute < 10 ? "0" : "") + data.minute;
    }

    private String hh() {
        int h = data.h24 ? data.hour : (data.hour % 12 == 0 ? 12 : data.hour % 12);
        return (h < 10 ? "0" : "") + h;
    }

    private String mm() {
        return (data.minute < 10 ? "0" : "") + data.minute;
    }

    private String weatherShort() {
        return data.hasWeather ? data.temp + "°" : "--°";
    }

    static final String[] UNI = {"cero", "uno", "dos", "tres", "cuatro", "cinco", "seis", "siete", "ocho", "nueve", "diez",
            "once", "doce", "trece", "catorce", "quince", "dieciséis", "diecisiete", "dieciocho", "diecinueve", "veinte",
            "veintiuno", "veintidós", "veintitrés", "veinticuatro", "veinticinco", "veintiséis", "veintisiete", "veintiocho", "veintinueve"};

    static String words(int n) {
        if (n < 30) return UNI[n];
        if (n >= 100) return "cien";
        String[] dec = {"treinta", "cuarenta", "cincuenta", "sesenta", "setenta", "ochenta", "noventa"};
        String t = dec[n / 10 - 3];
        return n % 10 == 0 ? t : t + " y " + UNI[n % 10];
    }

    private String hourWords() {
        int h = data.hour % 12 == 0 ? 12 : data.hour % 12;
        return h == 1 ? "una" : words(h);
    }

    private String minuteWords() {
        return data.minute == 0 ? "en punto" : words(data.minute);
    }

    private String dayAt(int offset, boolean shortName) {
        Calendar k = Calendar.getInstance();
        k.add(Calendar.DAY_OF_MONTH, offset);
        if (!shortName) return String.valueOf(k.get(Calendar.DAY_OF_MONTH));
        String[] n = {"Dom.", "Lun.", "Mar.", "Mié.", "Jue.", "Vie.", "Sáb."};
        return n[k.get(Calendar.DAY_OF_WEEK) - 1];
    }

    // ───────────────────────── dibujo ─────────────────────────

    @Override
    protected void onDraw(Canvas c) {
        if (W <= 0) return;
        regR.clear();
        regA.clear();
        floors.clear();
        textN = 0;
        c.getMatrix(curM);
        curM.invert(baseInv);
        drawing = this;
        zs = 1f;
        // las carátulas nuevas copian widgets pequeños: permiten letra algo menor para que nada se monte
        minSp = style >= 30 || style == 11 ? 7.5f : 10.5f;
        switch (style) {
            case ANALOGICO:
                drawAnalog(c);
                break;
            case DIAGONAL:
                drawDiagonal(c);
                break;
            case CALENDARIO:
                drawCalendar(c);
                break;
            case BARRA_ROJA:
                drawRedBar(c);
                break;
            case LUNA:
                drawMoon(c);
                break;
            case NEUMORFICO:
                drawNeu(c);
                break;
            case PASTEL:
                drawPastel(c);
                break;
            case EDITORIAL:
                drawEditorial(c);
                break;
            case 10: drawSoftCards(c); break;
            case 11: drawRedNight(c); break;
            case 12: drawTodayOrange(c); break;
            case 13: drawPixelNight(c); break;
            case 14: drawBlueGradient(c); break;
            case 15: drawWelcome(c); break;
            case 16: drawInk(c); break;
            case 17: drawMountains(c); break;
            case 18: drawSunsetSea(c); break;
            case 19: drawCardStack(c); break;
            case 20: drawLeaf(c); break;
            case 21: drawTulip(c); break;
            case 22: drawYellowSplit(c); break;
            case 23: drawTulipBouquet(c); break;
            case 24: drawHex(c); break;
            case 25: drawTeal(c); break;
            case 26: drawYouCan(c); break;
            case 27: drawWindmills(c); break;
            case 28: drawNothing(c); break;
            case 29: drawCat(c); break;
            case 30: drawNeuSoft(c); break;
            case 31: drawMaple(c); break;
            case 32: drawMetro(c); break;
            case 33: drawNeoTactile(c); break;
            case 34: drawSwirl(c); break;
            case 35: drawSplitHero(c); break;
            case 36: drawRedRail(c); break;
            case 37: drawKatana(c); break;
            case 38: drawRose(c); break;
            case 39: drawRedHair(c); break;
            case 40: drawHs0209(c); break;
            case 41: drawStreet(c); break;
            case 42: drawHello(c); break;
            case 43: drawWaves(c); break;
            case 44: drawDotList(c); break;
            case 45: drawThursday(c); break;
            case 46: GlassHome.draw(this, c); break;
            case 47: case 48: case 49: case 50: {
                // si una carátula nueva falla al dibujar, se avisa en el registro y el launcher sigue vivo
                int sv = c.save();
                try {
                    if (style == 47) NewFaces.home(this, c);
                    else if (style == 48) NewFaces.assistant(this, c);
                    else if (style == 49) NewFaces.blocks(this, c);
                    else NewFaces.wave(this, c);
                } catch (RuntimeException e) {
                    android.util.Log.e("Aura", "carátula " + style, e);
                } finally {
                    c.restoreToCount(sv);
                }
                break;
            }
            default:
                drawBubbles(c);
        }
        drawing = null;
        pruneFloors();
        if (!covered && data.playing && isShown()) Frames.later(this, 500);
    }

    // 1 · Burbujas: fondo claro, círculos de color, hora en palabras
    private void drawBubbles(Canvas c) {
        c.drawColor(0xFFEDEEF0);
        int acc = data.accent, ink = 0xFF3A3A3E, gray = 0xFFB9BABD;
        int[] cols = {0xFFE9508E, 0xFF8C5BD3, 0xFF5B8FDB, 0xFF4FA9CB, 0xFFA9D3EE};
        float[] cyF = {-0.031f, 0.084f, 0.244f, 0.429f, 0.599f};
        for (int i = 0; i < 5; i++) {
            p.setColor(al(cols[i], 0.78f));
            c.drawCircle(X(0.925f), Y(cyF[i] + (i == 0 ? 0 : 0)), S(0.37f), p);
        }
        // clima
        st(acc, S(0.006f));
        r.set(X(0.07f), Y(0.197f), X(0.07f) + S(0.04f), Y(0.197f) + S(0.04f));
        c.drawArc(r, 70, 250, false, st);
        tx(c, weatherShort(), 0.115f, 0.211f, 0.034f, reg, ink, Paint.Align.LEFT, 0);
        regF(0.05f, 0.185f, 0.3f, 0.22f, A_WEATHER);
        // hora en palabras, letra condensada
        String l1 = hourWords().toUpperCase(), l2 = minuteWords().toUpperCase();
        float sz1 = txShrink(l2, 0.088f, cond, 0.12f, 0.5f);
        float szH = Math.min(0.088f, txShrink(l1, 0.088f, cond, 0.12f, 0.5f));
        tx(c, l1, 0.07f, 0.263f, szH, cond, ink, Paint.Align.LEFT, 0.12f);
        tx(c, l2, 0.07f, 0.305f, sz1, cond, ink, Paint.Align.LEFT, 0.12f);
        tx(c, data.ampm == null ? "" : data.ampm.toUpperCase(), 0.07f, 0.346f, 0.088f, cond, gray, Paint.Align.LEFT, 0.12f);
        regF(0.05f, 0.23f, 0.55f, 0.35f, A_CLOCK);
        floor(X(0.07f), Y(0.263f) - txSize(szH) * 0.75f, X(0.3f));
        // fecha vertical
        c.save();
        c.rotate(90, X(0.14f), Y(0.41f));
        tx(c, data.day + ". " + data.monthName + " " + data.year, 0.14f, 0.41f, 0.036f, reg, ink, Paint.Align.LEFT, 0);
        c.restore();
        c.save();
        c.rotate(90, X(0.085f), Y(0.41f));
        tx(c, data.weekday, 0.085f, 0.41f, 0.036f, reg, gray, Paint.Align.LEFT, 0);
        c.restore();
        regF(0.04f, 0.4f, 0.18f, 0.56f, A_CAL);
        st(acc, S(0.004f));
        c.drawLine(X(0.195f), Y(0.41f), X(0.195f), Y(0.55f), st);
        circF(c, 0.195f, 0.555f, 0.008f, acc);
        tx(c, data.batt + "%", 0.24f, 0.464f, 0.1f, light, ink, Paint.Align.LEFT, 0);
        regF(0.22f, 0.42f, 0.55f, 0.48f, A_BATT);
        // música
        art(c, X(0.11f), Y(0.632f), S(0.055f), acc, true);
        st(0xFFBDBDC2, S(0.004f));
        c.drawCircle(X(0.11f), Y(0.632f), S(0.068f), st);
        circF(c, 0.11f, 0.632f - 0.031f, 0.008f, acc);
        st(0xFFBDBDC2, S(0.003f));
        c.drawLine(X(0.21f), Y(0.62f), X(0.21f), Y(0.644f), st);
        tx(c, txFit(musicTitle(), 0.03f, reg, 0, 0.24f), 0.225f, 0.629f, 0.03f, reg, ink, Paint.Align.LEFT, 0);
        tx(c, txFit(data.playing ? musicSub() : "Toca para reproducir", 0.026f, reg, 0, 0.24f), 0.225f, 0.644f, 0.026f, reg, gray, Paint.Align.LEFT, 0);
        regF(0.04f, 0.6f, 0.46f, 0.67f, A_MUSIC);
        glyph(c, 0, X(0.5f), Y(0.632f), S(0.03f), acc);
        glyph(c, data.playing ? 2 : 1, X(0.565f), Y(0.632f), S(0.03f), acc);
        glyph(c, 3, X(0.63f), Y(0.632f), S(0.03f), acc);
        regF(0.47f, 0.612f, 0.53f, 0.652f, A_PREV);
        regF(0.535f, 0.612f, 0.595f, 0.652f, A_PLAY);
        regF(0.6f, 0.612f, 0.67f, 0.652f, A_NEXT);
        // íconos de color
        float by = Math.min(0.728f, (H - insetB) / H - 0.12f);
        for (int i = 0; i < 8; i++)
            slotF(c, i, 0.1f + (i % 4) * 0.15f, by + (i / 4) * 0.04f, 0.075f, TINTS[i % TINTS.length]);
    }

    // 2 · Analógico: reloj de agujas, riel naranja y círculos a la derecha
    private void drawAnalog(Canvas c) {
        c.drawColor(0xFF171717);
        int acc = data.accent, wht = 0xFFF2F2F2;
        // nombre en letra a mano
        float nsz = txShrink(data.name, 0.1f, casual, 0.01f, 0.6f);
        tx(c, data.name, 0.398f, 0.176f, nsz, casual, wht, Paint.Align.CENTER, 0.01f);
        regF(0.1f, 0.12f, 0.7f, 0.2f, A_NAME);
        floor(X(0.2f), Y(0.135f), X(0.6f));
        float cx = X(0.395f), cy = Y(0.39f), R = S(0.26f);
        st(0xFFEDEDED, S(0.008f));
        for (int i = 0; i < 12; i++) {
            if (i == 6) continue;
            double a = Math.toRadians(i * 30);
            float r1 = R * 0.84f;
            c.drawLine(cx + (float) Math.sin(a) * r1, cy - (float) Math.cos(a) * r1, cx + (float) Math.sin(a) * R, cy - (float) Math.cos(a) * R, st);
        }
        double ha = Math.toRadians((data.hour % 12 + data.minute / 60f) * 30), ma = Math.toRadians(data.minute * 6);
        st(wht, S(0.014f));
        c.drawLine(cx - (float) Math.sin(ha) * R * 0.1f, cy + (float) Math.cos(ha) * R * 0.1f, cx + (float) Math.sin(ha) * R * 0.48f, cy - (float) Math.cos(ha) * R * 0.48f, st);
        st(wht, S(0.007f));
        c.drawLine(cx - (float) Math.sin(ma) * R * 0.18f, cy + (float) Math.cos(ma) * R * 0.18f, cx + (float) Math.sin(ma) * R * 0.74f, cy - (float) Math.cos(ma) * R * 0.74f, st);
        circF(c, 0.395f, 0.39f, 0.012f, wht);
        regF(0.12f, 0.27f, 0.67f, 0.43f, A_CLOCK);
        // día de la semana
        String wd = data.weekdayShort.toUpperCase();
        r.set(X(0.322f), Y(0.428f), X(0.47f), Y(0.452f));
        p.setColor(0xFF3B3B3B);
        c.drawRoundRect(r, r.height() / 2, r.height() / 2, p);
        tx(c, wd, 0.396f, 0.4455f, 0.036f, med, 0xFFD6D6D6, Paint.Align.CENTER, 0.04f);
        // hilo y día del mes
        st(acc, S(0.0065f));
        c.drawLine(cx, Y(0.5f), cx, Y(0.648f), st);
        p.setColor(0xFF171717);
        c.drawCircle(cx, Y(0.68f), S(0.075f), p);
        st(0xFF4A4A4A, S(0.005f));
        c.drawCircle(cx, Y(0.68f), S(0.075f), st);
        tx(c, String.valueOf(data.day), 0.395f, 0.688f, 0.05f, med, wht, Paint.Align.CENTER, 0);
        regF(0.3f, 0.64f, 0.5f, 0.72f, A_CAL);
        tx(c, "por " + data.name.toLowerCase(), 0.395f, 0.827f, 0.05f, script, 0xFFC4C4C4, Paint.Align.CENTER, 0.02f);
        // riel de batería
        float rx = X(0.83f), kt = Y(0.33f), kb = Y(0.42f);
        st(0xFF4D4D4D, S(0.008f));
        c.drawLine(rx - S(0.03f), 0, rx - S(0.03f), kt, st);
        c.drawLine(rx + S(0.03f), 0, rx + S(0.03f), kt, st);
        float lvl = kt * (0.12f + 0.88f * data.batt / 100f);
        st(acc, S(0.027f));
        st.setStrokeCap(Paint.Cap.BUTT);
        c.drawLine(rx, kt - lvl, rx, kb - S(0.05f), st);
        st.setStrokeCap(Paint.Cap.ROUND);
        r.set(rx - S(0.056f), kt, rx + S(0.056f), kb);
        p.setColor(0xFF3E3E3E);
        c.drawRoundRect(r, S(0.056f), S(0.056f), p);
        st(acc, S(0.017f));
        c.drawCircle(rx, kb - S(0.056f), S(0.036f), st);
        tx(c, data.batt + "%", 0.83f, 0.355f, 0.03f, med, 0xFFE0E0E0, Paint.Align.CENTER, 0);
        regF(0.75f, 0f, 0.92f, 0.42f, A_BATT);
        float[] ys = {0.485f, 0.571f, 0.655f, 0.741f, 0.827f, 0.913f};
        float bottom = (H - insetB) / H - 0.04f;
        float sc = Math.min(1f, (bottom - 0.485f) / (0.913f - 0.485f));
        for (int i = 0; i < 6; i++) {
            float fy = 0.485f + (ys[i] - 0.485f) * sc;
            slotF(c, i, 0.83f, fy, 0.08f, 0xFFF5F5F5);
        }
    }

    // 3 · Diagonal: gris claro con banda naranja, lista de apps con nombre
    private void drawDiagonal(Canvas c) {
        int acc = data.accent, ink = 0xFF141414, gold = 0xFFC99A4A;
        c.drawColor(0xFFC9CBCE);
        // franja vertical naranja que baja a gris oscuro
        p.setAlpha(255);
        p.setShader(new LinearGradient(0, Y(0.62f), 0, Y(0.72f), mix(acc, 0xFF000000, 0.15f), 0xFF1E2830, Shader.TileMode.CLAMP));
        c.drawRect(X(0.87f), 0, W, H, p);
        p.setShader(null);
        // panel gris de los círculos
        path.reset();
        path.moveTo(X(0.71f), Y(0.6f));
        path.lineTo(X(0.86f), Y(0.535f));
        path.lineTo(X(0.86f), H);
        path.lineTo(X(0.71f), H);
        path.close();
        p.setColor(0xFF9EA0A4);
        c.drawPath(path, p);
        // día grande y día de la semana en cursiva
        String dd = String.valueOf(data.day);
        float big = txShrink(dd, 0.5f, black, -0.04f, 0.62f);
        tx(c, dd, 0.38f, 0.2f, big, black, ink, Paint.Align.CENTER, -0.04f);
        float wks = txShrink(data.weekday.toLowerCase(), 0.13f, script, 0, 0.6f);
        tx(c, data.weekday.toLowerCase(), 0.42f, 0.16f, wks, script, gold, Paint.Align.CENTER, 0);
        regF(0.05f, 0.03f, 0.75f, 0.22f, A_CAL);
        floor(X(0.12f), Y(0.2f) - txSize(big) * 0.7f, X(0.65f));
        String hw = hourWords().toUpperCase() + " ", mw = minuteWords().toUpperCase();
        float wsz = txShrink(hw + mw, 0.036f, bold, 0, 0.8f);
        float w1 = txW(hw, wsz, bold, 0), w2 = txW(mw, wsz, bold, 0), x0 = 0.41f - (w1 + w2) / 2f;
        tx(c, hw, x0, 0.278f, wsz, bold, ink, Paint.Align.LEFT, 0);
        tx(c, mw, x0 + w1, 0.278f, wsz, bold, acc, Paint.Align.LEFT, 0);
        regF(0.05f, 0.255f, 0.8f, 0.29f, A_CLOCK);
        p.setColor(ink);
        path.reset();
        path.moveTo(X(0.39f), Y(0.314f));
        path.lineTo(X(0.43f), Y(0.314f));
        path.lineTo(X(0.41f), Y(0.326f));
        path.close();
        c.drawPath(path, p);
        String desc = data.hasWeather ? data.weatherDesc.toUpperCase() : "CLIMA";
        float dsz = txShrink(desc, 0.065f, reg, 0, 0.8f);
        tx(c, desc, 0.41f, 0.367f, dsz, reg, ink, Paint.Align.CENTER, 0);
        tx(c, "TEMP " + (data.hasWeather ? data.temp + "°" : "--"), 0.41f, 0.395f, 0.036f, bold, ink, Paint.Align.CENTER, 0);
        regF(0.1f, 0.33f, 0.75f, 0.4f, A_WEATHER);
        // banda amarilla de búsqueda
        p.setColor(0xFFF5A742);
        c.drawRect(0, Y(0.402f), X(0.87f), Y(0.462f), p);
        tx(c, "B U S C A R", 0.41f, 0.443f, 0.046f, black, ink, Paint.Align.CENTER, 0.35f);
        regF(0, 0.402f, 0.87f, 0.462f, A_SEARCH);
        // lista de apps
        for (int i = 0; i < 6; i++) {
            float y = 0.495f + i * 0.09f;
            if (Y(y) > H - insetB - S(0.04f)) break;
            slotF(c, i, 0.14f, y, 0.075f, ink);
            tx(c, txFit(label(i), 0.06f, med, 0, 0.42f), 0.27f, y + 0.009f, 0.06f, med, ink, Paint.Align.LEFT, 0);
            regF(0.05f, y - 0.035f, 0.69f, y + 0.035f, i);
        }
        // círculos laterales
        float[] cy = {0.6f, 0.685f, 0.77f, 0.855f};
        for (int k = 0; k < 4; k++) {
            if (Y(cy[k]) > H - insetB - S(0.05f)) break;
            circF(c, 0.785f, cy[k], 0.05f, 0xFF2C2C2C);
            circF(c, 0.785f, cy[k], 0.042f, 0xFFF0B04A);
            if (k < 2) slotF(c, 6 + k, 0.785f, cy[k], 0.062f, 0xFF1F5C62);
            else if (k == 2) {
                for (int a = 0; a < 3; a++)
                    for (int b = 0; b < 3; b++) circF(c, 0.77f + a * 0.015f, cy[k] - 0.007f + b * 0.007f, 0.0045f, 0xFF1F5C62);
                regF(0.72f, cy[k] - 0.03f, 0.85f, cy[k] + 0.03f, A_APPS);
            } else {
                st(0xFF1F5C62, S(0.006f));
                c.drawCircle(X(0.785f), Y(cy[k]), S(0.014f), st);
                regF(0.72f, cy[k] - 0.03f, 0.85f, cy[k] + 0.03f, A_SETTINGS);
            }
        }
    }

    // 4 · Calendario: blanco, rueda de días, tarjetas y esquina de apps
    private void drawCalendar(Canvas c) {
        int red = 0xFFE5392B, ink = 0xFF1E1E22;
        c.drawColor(0xFFF6F6F6);
        // arco tenue de fondo arriba
        st(0xFFF0F0F0, S(0.035f));
        c.drawCircle(X(0.6f), Y(0.0f), S(0.4f), st);
        // píldora del mes
        r.set(X(0.09f), Y(0.058f), X(0.61f), Y(0.168f));
        p.setColor(0x22000000);
        p.setShadowLayer(S(0.03f), 0, S(0.012f), 0x33000000);
        c.drawRoundRect(r, r.height() / 2, r.height() / 2, p);
        p.clearShadowLayer();
        p.setAlpha(255);
        p.setShader(new LinearGradient(0, r.top, 0, r.bottom, 0xFF2E2E30, 0xFF1C1C1E, Shader.TileMode.CLAMP));
        c.drawRoundRect(r, r.height() / 2, r.height() / 2, p);
        p.setShader(null);
        tx(c, "Calendario semanal", 0.35f, 0.1f, 0.022f, reg, 0xFFCFCFCF, Paint.Align.CENTER, 0.3f);
        tx(c, txFit(data.monthName + " , " + data.year, 0.05f, reg, 0, 0.44f), 0.35f, 0.138f, 0.05f, reg, 0xFFFFFFFF, Paint.Align.CENTER, 0);
        regF(0.09f, 0.058f, 0.61f, 0.168f, A_CAL);
        floor(X(0.16f), Y(0.058f), X(0.54f));
        // panel y palabra fantasma vertical
        p.setColor(0xFFF1F1F1);
        c.drawRect(X(0.05f), Y(0.33f), X(0.2f), Y(0.655f), p);
        c.save();
        c.rotate(-90, X(0.165f), Y(0.645f));
        tx(c, txFit("CALENDARIO", 0.085f, light, 0.04f, 0.6f * H / W), 0.165f, 0.645f, txShrink("CALENDARIO", 0.085f, light, 0.04f, 0.29f * H / W), light, 0xFFE0E0E0, Paint.Align.LEFT, 0.04f);
        c.restore();
        // rueda de la semana alrededor de hoy
        java.util.Calendar q = java.util.Calendar.getInstance();
        q.set(data.year, data.month, data.day);
        String[] wn = {"Dom.", "Lun.", "Mar.", "Mié.", "Jue.", "Vie.", "Sáb."};
        float[] ys = {0.216f, 0.262f, 0.318f, 0, 0.522f, 0.578f, 0.624f};
        float[] sz = {0.032f, 0.048f, 0.064f, 0, 0.064f, 0.048f, 0.032f};
        int[] cl = {0xFFB3B3B3, 0xFF7A7A7A, 0xFF3A3A3A, 0, 0xFF3A3A3A, 0xFF7A7A7A, 0xFFB3B3B3};
        for (int k = -3; k <= 3; k++) {
            if (k == 0) continue;
            java.util.Calendar o = (java.util.Calendar) q.clone();
            o.add(java.util.Calendar.DAY_OF_MONTH, k);
            int i = k + 3;
            tx(c, String.valueOf(o.get(java.util.Calendar.DAY_OF_MONTH)), 0.455f, ys[i], sz[i], light, cl[i], Paint.Align.RIGHT, 0);
            tx(c, wn[o.get(java.util.Calendar.DAY_OF_WEEK) - 1], 0.475f, ys[i] - sz[i] * 0.12f, Math.max(0.02f, sz[i] * 0.42f), reg, cl[i], Paint.Align.LEFT, 0);
        }
        float ccx = X(0.43f), ccy = Y(0.42f);
        p.setColor(0x33000000);
        p.setShadowLayer(S(0.03f), 0, S(0.012f), 0x40B71C1C);
        c.drawCircle(ccx, ccy, S(0.1f), p);
        p.clearShadowLayer();
        p.setColor(red);
        c.drawCircle(ccx, ccy, S(0.1f), p);
        String dd0 = String.valueOf(data.day);
        tx(c, dd0, 0.43f, 0.42f + 0.0145f, txShrink(dd0, 0.088f, reg, 0, 0.15f), reg, 0xFFFFFFFF, Paint.Align.CENTER, 0);
        tx(c, wn[q.get(java.util.Calendar.DAY_OF_WEEK) - 1], 0.55f, 0.415f, 0.036f, reg, ink, Paint.Align.LEFT, 0);
        p.setColor(0xFF2A2A2A);
        path.reset();
        path.moveTo(X(0.245f), Y(0.4225f) - S(0.011f));
        path.lineTo(X(0.245f) + S(0.016f), Y(0.4225f));
        path.lineTo(X(0.245f), Y(0.4225f) + S(0.011f));
        path.close();
        c.drawPath(path, p);
        regF(0.22f, 0.19f, 0.75f, 0.65f, A_CLOCK);
        // próximas fiestas en tarjetas pequeñas
        float by = Math.min(0.955f, (H - insetB) / H - 0.03f);
        float c1 = Math.min(0.745f, by - 0.205f), c2 = c1 + 0.115f;
        int shown = 0;
        java.util.Calendar o = (java.util.Calendar) q.clone();
        String[] full = {"Domingo", "Lunes", "Martes", "Miércoles", "Jueves", "Viernes", "Sábado"};
        for (int g = 0; g < 370 && shown < 2; g++) {
            int mo = o.get(java.util.Calendar.MONTH) + 1, dd = o.get(java.util.Calendar.DAY_OF_MONTH);
            for (int f = 0; f < LockStylesView.FIESTAS.length && shown < 2; f++) {
                if (LockStylesView.FIESTAS[f][0] == mo && LockStylesView.FIESTAS[f][1] == dd) {
                    float cy = shown == 0 ? c1 : c2, l = 0.3f, rr = 0.82f, hh2 = 0.034f;
                    r.set(X(l), Y(cy - hh2), X(rr), Y(cy + hh2));
                    p.setColor(0xFFFFFFFF);
                    p.setShadowLayer(S(0.025f), S(0.006f), S(0.01f), 0x26000000);
                    c.drawRect(r, p);
                    p.clearShadowLayer();
                    float q0 = S(0.1f), sx = X(l) - S(0.045f), sy = Y(cy) - q0 * 0.32f;
                    r.set(sx, sy, sx + q0, sy + q0);
                    p.setColor(0xFFE9E9E9);
                    r.inset(-S(0.008f), -S(0.008f));
                    c.drawRoundRect(r, S(0.03f), S(0.03f), p);
                    r.inset(S(0.008f), S(0.008f));
                    p.setColor(0xFF1C1C1E);
                    c.drawRoundRect(r, S(0.024f), S(0.024f), p);
                    tx(c, String.valueOf(dd), (r.centerX()) / W, (r.centerY() / H) + 0.0065f, 0.036f, med, 0xFFFFFFFF, Paint.Align.CENTER, 0);
                    // marca de lápiz
                    st(ink, S(0.006f));
                    c.drawLine(X(l) - S(0.002f), Y(cy - hh2) - S(0.03f), X(l) + S(0.01f), Y(cy - hh2) - S(0.052f), st);
                    String tl = full[o.get(java.util.Calendar.DAY_OF_WEEK) - 1] + (mo == data.month + 1 ? "" : " " + dd + "/" + mo);
                    float tw = txW(tl, 0.03f, reg, 0);
                    tx(c, tl, l + 0.11f, cy - 0.008f, 0.03f, reg, ink, Paint.Align.LEFT, 0);
                    p.setColor(ink);
                    c.drawRect(X(l + 0.11f), Y(cy - 0.008f) + S(0.006f), X(l + 0.11f + tw), Y(cy - 0.008f) + S(0.009f), p);
                    tx(c, txFit(LockStylesView.FIESTA_N[f], 0.026f, reg, 0, rr - l - 0.14f), l + 0.11f, cy + 0.02f, 0.026f, reg, 0xFF444444, Paint.Align.LEFT, 0);
                    regF(l - 0.06f, cy - hh2, rr, cy + hh2, A_CAL);
                    shown++;
                }
            }
            o.add(java.util.Calendar.DAY_OF_MONTH, 1);
        }
        // accesos discretos de línea abajo a la izquierda
        for (int i = 0; i < 5; i++) lineSlotF(c, i, 0.1f + i * 0.115f, by, 0.06f, 0xFF2A2A2A);
        // esquina negra hacia las apps
        float cyb = Math.min(H, Y(by) + S(0.13f));
        p.setColor(0xFF1C1C1E);
        p.setShadowLayer(S(0.03f), 0, 0, 0x30000000);
        c.drawCircle(W, cyb, S(0.2f), p);
        p.clearShadowLayer();
        float ax = W - S(0.085f), ay = cyb - S(0.105f);
        st(0xFFFFFFFF, S(0.008f));
        r.set(ax - S(0.02f), ay - S(0.006f), ax + S(0.03f), ay + S(0.044f));
        c.drawArc(r, 270, 110, false, st);
        p.setColor(0xFFFFFFFF);
        path.reset();
        path.moveTo(ax - S(0.032f), ay - S(0.006f));
        path.lineTo(ax + S(0.004f), ay - S(0.026f));
        path.lineTo(ax + S(0.004f), ay + S(0.014f));
        path.close();
        c.drawPath(path, p);
        tx(c, "APPS", (W - S(0.08f)) / W, (cyb - S(0.035f)) / H, 0.024f, med, 0xFFFFFFFF, Paint.Align.CENTER, 0.08f);
        reg(W - S(0.2f), cyb - S(0.2f), W, H, A_APPS);
    }

    private void card(Canvas c, float x, float y, int num, String title, String sub, int act) {
        int ink = 0xFF1E1E22;
        r.set(x + dp(18), y, W * 0.88f, y + dp(46));
        p.setColor(0xFFFFFFFF);
        p.setShadowLayer(dp(6), 0, dp(2), 0x18000000);
        c.drawRect(r, p);
        p.clearShadowLayer();
        r.set(x - dp(6), y + dp(14), x + dp(22), y + dp(42));
        p.setColor(0xFF1E1E1E);
        c.drawRoundRect(r, dp(5), dp(5), p);
        if (num > 0) t(c, String.valueOf(num), r.centerX(), r.centerY() + dp(4), 11, med, 0xFFFFFFFF, Paint.Align.CENTER, 0);
        else glyph(c, 4, r.centerX(), r.centerY(), dp(13), 0xFFFFFFFF);
        t(c, title, x + dp(30), y + dp(19), 11, med, ink, Paint.Align.LEFT, 0);
        t(c, ell(sub, 9, reg, W * 0.5f), x + dp(30), y + dp(34), 9, reg, 0xFF6A6A70, Paint.Align.LEFT, 0);
        reg(x - dp(8), y, W * 0.88f, y + dp(46), act);
    }

    // 5 · Barra roja: secciones con marcador y columna de íconos
    private void drawRedBar(Canvas c) {
        c.drawColor(0xFF1E1E1E);
        int acc = data.accent, wht = 0xFFF2F2F2, sub = 0xFFD0D0D0;
        r.set(X(0.77f), -S(0.1f), W, H + S(0.1f));
        p.setColor(al(acc, 0.86f));
        c.drawRect(r, p);
        tx(c, "Buscar en Google", 0.117f, 0.098f, 0.045f, med, wht, Paint.Align.LEFT, 0);
        regF(0.08f, 0.07f, 0.6f, 0.11f, A_SEARCH);
        float[] by = {0.29f, 0.462f, 0.68f};
        p.setColor(acc);
        for (float b : by) c.drawRoundRect(X(0.098f), Y(b), X(0.11f), Y(b + 0.036f), S(0.006f), S(0.006f), p);
        tx(c, timeStr(), 0.153f, 0.304f, 0.072f, bold, wht, Paint.Align.LEFT, 0);
        tx(c, data.weekday.toLowerCase() + " " + data.day, 0.153f, 0.342f, 0.042f, reg, sub, Paint.Align.LEFT, 0);
        regF(0.08f, 0.26f, 0.7f, 0.35f, A_CLOCK);
        floor(X(0.15f), Y(0.255f), X(0.55f));
        tx(c, "Pronóstico", 0.153f, 0.44f, 0.042f, med, wht, Paint.Align.LEFT, 0);
        tx(c, data.hasWeather ? data.temp + "°" : "--°", 0.153f, 0.5f, 0.072f, bold, wht, Paint.Align.LEFT, 0);
        String w1 = data.hasWeather ? "Hoy estará " + data.weatherDesc.toLowerCase() : "Sin datos del clima";
        tx(c, txFit(w1, 0.036f, reg, 0, 0.58f), 0.153f, 0.533f, 0.036f, reg, sub, Paint.Align.LEFT, 0);
        tx(c, "con " + data.temp + " grados", 0.153f, 0.552f, 0.036f, reg, sub, Paint.Align.LEFT, 0);
        regF(0.08f, 0.41f, 0.7f, 0.56f, A_WEATHER);
        tx(c, "Batería", 0.153f, 0.658f, 0.042f, med, wht, Paint.Align.LEFT, 0);
        tx(c, data.batt + "%", 0.153f, 0.707f, 0.072f, bold, wht, Paint.Align.LEFT, 0);
        tx(c, data.charging ? "cargando" : "se descarga a lo largo del día", 0.153f, 0.744f, 0.036f, reg, sub, Paint.Align.LEFT, 0);
        regF(0.08f, 0.63f, 0.7f, 0.76f, A_BATT);
        float fy = Math.min(0.93f, (H - insetB) / H - 0.03f);
        circF(c, 0.142f, fy - 0.006f, 0.026f, wht);
        circF(c, 0.142f, fy - 0.006f, 0.014f, 0xFF1E1E1E);
        tx(c, "por " + data.name, 0.19f, fy, 0.034f, med, sub, Paint.Align.LEFT, 0);
        regF(0.08f, fy - 0.03f, 0.6f, fy + 0.015f, A_NAME);
        float[] iy = {0.291f, 0.347f, 0.40f, 0.457f, 0.513f, 0.569f, 0.624f, 0.677f, 0.731f};
        for (int i = 0; i < 8; i++) lineSlotF(c, i, 0.883f, iy[i], 0.064f, wht);
        // ajustes del inicio como noveno acceso
        float sx = X(0.883f), sy = Y(iy[8]), s = S(0.026f);
        st(wht, S(0.006f));
        c.drawCircle(sx, sy, s * 0.55f, st);
        for (int k = 0; k < 8; k++) {
            double a = Math.PI * k / 4;
            c.drawLine(sx + (float) Math.cos(a) * s * 0.75f, sy + (float) Math.sin(a) * s * 0.75f, sx + (float) Math.cos(a) * s, sy + (float) Math.sin(a) * s, st);
        }
        regF(0.8f, iy[8] - 0.025f, 0.97f, iy[8] + 0.025f, A_SETTINGS);
    }

    private void section(Canvas c, float x, float y, String label, String big, String small, int act) {
        int acc = data.accent;
        float by = y;
        if (label != null) {
            t(c, label, x, y, 11, reg, 0xFFDADADA, Paint.Align.LEFT, 0.02f);
            by = y + dp(24);
        }
        p.setColor(acc);
        c.drawRect(x - dp(12), by - dp(18), x - dp(8), by + dp(6), p);
        t(c, big, x, by + dp(4), 22, bold, 0xFFFFFFFF, Paint.Align.LEFT, 0);
        t(c, small, x, by + dp(24), 10, reg, 0xFFC8C8C8, Paint.Align.LEFT, 0.01f);
        floor(x, y - dp(16), x + dp(160));
        reg(x - dp(14), y - dp(16), W * 0.75f, by + dp(30), act);
    }

    // 6 · Luna: hora grande, luna roja y barra de íconos cuadrados
    private final Random rnd = new Random();

    private void drawMoon(Canvas c) {
        if (!Bg.draw(c, Bg.userOr("s6", "h6"), W, H)) c.drawColor(0xFF2B2B2B);
        int acc = data.accent, ink = 0xFF141414, gray = 0xFF3C3C3C;
        // barra roja
        p.setColor(0xFF1F1F1F);
        c.drawRect(X(0.7f), 0, X(0.735f), H, p);
        p.setAlpha(255);
        p.setShader(new LinearGradient(0, 0, 0, H, mix(acc, 0xFFFFFFFF, 0.06f), mix(acc, 0xFF000000, 0.3f), Shader.TileMode.CLAMP));
        c.drawRect(X(0.735f), 0, W, H, p);
        p.setShader(null);
        // hora fina superpuesta
        float hs = 0.375f;
        tx(c, hh(), 0.07f, 0.19f, hs, light, ink, Paint.Align.LEFT, -0.02f);
        p.setColor(gray);
        c.drawRect(X(0.065f), Y(0.222f), X(0.14f), Y(0.222f) + S(0.007f), p);
        tx(c, mm(), 0.27f, 0.285f, hs, light, 0xFF333333
, Paint.Align.LEFT, -0.02f);
        regF(0.05f, 0.05f, 0.68f, 0.29f, A_CLOCK);
        floor(X(0.1f), Y(0.19f) - txSize(hs) * 0.72f, X(0.45f));
        p.setColor(ink);
        c.drawRect(X(0.14f), Y(0.268f), X(0.14f) + S(0.006f), Y(0.312f), p);
        tx(c, data.weekday.toLowerCase(), 0.16f, 0.282f, 0.03f, reg, ink, Paint.Align.LEFT, 0);
        tx(c, data.day + ". " + data.monthName.toLowerCase(), 0.16f, 0.306f, 0.03f, reg, ink, Paint.Align.LEFT, 0);
        regF(0.12f, 0.26f, 0.5f, 0.32f, A_CAL);
        // anillo de batería
        st(0xFF3E3E3E, S(0.012f));
        c.drawCircle(X(0.2f), Y(0.37f), S(0.068f), st);
        st(0xFF111111, S(0.012f));
        r.set(X(0.2f) - S(0.068f), Y(0.37f) - S(0.068f), X(0.2f) + S(0.068f), Y(0.37f) + S(0.068f));
        c.drawArc(r, -90, 360f * data.batt / 100f, false, st);
        tx(c, data.batt + "%", 0.2f, 0.376f, 0.038f, med, ink, Paint.Align.CENTER, 0);
        regF(0.1f, 0.33f, 0.3f, 0.41f, A_BATT);
        tx(c, "por " + data.name, 0.1f, 0.49f, 0.045f, med, gray, Paint.Align.LEFT, 0);
        regF(0.08f, 0.46f, 0.5f, 0.5f, A_NAME);
        // íconos en cuadros oscuros
        float[] ys = {0.095f, 0.19f, 0.285f, 0.38f, 0.66f, 0.755f, 0.85f, 0.945f};
        float bottom = (H - insetB) / H - 0.04f, sc = Math.min(1f, (bottom - 0.095f) / (0.945f - 0.095f));
        for (int i = 0; i < 8; i++) {
            float fy = 0.095f + (ys[i] - 0.095f) * sc;
            slotF(c, i, 0.868f, fy, 0.088f, 0xFFE2452E);
        }
        float ly = 0.095f + (0.52f - 0.095f) * sc;
        circF(c, 0.868f, ly, 0.055f, 0xFF111111);
        st(0xFFF0F0F0, S(0.006f));
        float lx = X(0.868f), lyy = Y(ly), q = S(0.022f);
        path.reset();
        path.moveTo(lx, lyy - q);
        path.lineTo(lx + q, lyy - q * 0.4f);
        path.lineTo(lx, lyy + q * 0.2f);
        path.lineTo(lx - q, lyy - q * 0.4f);
        path.close();
        c.drawPath(path, st);
        c.drawLine(lx - q, lyy + q * 0.2f, lx, lyy + q * 0.8f, st);
        c.drawLine(lx + q, lyy + q * 0.2f, lx, lyy + q * 0.8f, st);
        regF(0.79f, ly - 0.03f, 0.95f, ly + 0.03f, A_APPS);
    }

    // 7 · Neumórfico: claro, saludo, reloj circular y tarjetas suaves
    private void soft(Canvas c, RectF rr, float rad, int base) {
        p.setColor(base);
        p.setShadowLayer(dp(10), dp(4), dp(4), 0x33A3B1C6);
        c.drawRoundRect(rr, rad, rad, p);
        p.setShadowLayer(dp(10), -dp(4), -dp(4), 0xCCFFFFFF);
        c.drawRoundRect(rr, rad, rad, p);
        p.clearShadowLayer();
    }

    private void drawNeu(Canvas c) {
        c.drawColor(0xFFE6ECF5);
        int navy = 0xFF2B3A67, ink = 0xFF111318, acc = data.accent;
        tx(c, "¡Hola!", 0.09f, 0.125f, 0.085f, script, navy, Paint.Align.LEFT, 0);
        String fn = firstName();
        float ns = txShrink(fn, 0.2f, bold, -0.01f, 0.37f);

        tx(c, fn, 0.09f, 0.215f, ns, bold, ink, Paint.Align.LEFT, -0.01f);
        regF(0.05f, 0.1f, 0.55f, 0.27f, A_NAME);
        floor(X(0.1f), Y(0.215f) - txSize(ns) * 0.72f, X(0.09f + txW(fn, ns, bold, -0.01f)));
        tx(c, "Launcher Aura", 0.09f, 0.255f, 0.055f, script, navy, Paint.Align.LEFT, 0);
        st(navy, S(0.003f));
        c.drawLine(X(0.09f), Y(0.262f), X(0.4f), Y(0.262f), st);
        tx(c, greeting(), 0.09f, 0.305f, 0.035f, med, navy, Paint.Align.LEFT, 0);
        tx(c, "¡Que tengas un buen día!", 0.09f, 0.327f, 0.035f, reg, ink, Paint.Align.LEFT, 0);
        // fecha
        neuCard(c, 0.47f, 0.16f, 0.97f, 0.225f, 0.05f);
        st(navy, S(0.005f));
        r.set(X(0.515f), Y(0.18f), X(0.565f), Y(0.205f));
        c.drawRoundRect(r, S(0.008f), S(0.008f), st);
        c.drawLine(r.left, r.top + S(0.016f), r.right, r.top + S(0.016f), st);
        tx(c, txFit(data.weekday, 0.032f, med, 0, 0.16f), 0.59f, 0.2f, 0.032f, med, navy, Paint.Align.LEFT, 0);
        c.drawLine(X(0.76f), Y(0.183f), X(0.76f), Y(0.205f), st);
        tx(c, String.format(java.util.Locale.US, "%02d-%02d-%d", data.day, data.month + 1, data.year), 0.78f, 0.2f, 0.03f, med, navy, Paint.Align.LEFT, 0);
        regF(0.47f, 0.16f, 0.97f, 0.225f, A_CAL);
        // columna de navegación
        neuCard(c, 0.15f, 0.37f, 0.29f, 0.705f, 0.07f);
        String[] nl = {"Inicio", "Perfil", "Ajustes", "Apps"};
        int[] na = {A_SEARCH, A_NAME, A_SETTINGS, A_APPS};
        for (int k = 0; k < 4; k++) {
            float y = 0.41f + k * 0.08f;
            circF(c, 0.22f, y, 0.043f, ink);
            float gx = X(0.22f), gy = Y(y), g = S(0.022f);
            p.setColor(0xFFFFFFFF);
            st(0xFFFFFFFF, S(0.005f));
            if (k == 0) {
                path.reset();
                path.moveTo(gx - g, gy);
                path.lineTo(gx, gy - g);
                path.lineTo(gx + g, gy);
                path.lineTo(gx + g * 0.7f, gy);
                path.lineTo(gx + g * 0.7f, gy + g);
                path.lineTo(gx - g * 0.7f, gy + g);
                path.lineTo(gx - g * 0.7f, gy);
                path.close();
                c.drawPath(path, p);
            } else if (k == 1) {
                c.drawCircle(gx, gy - g * 0.35f, g * 0.38f, st);
                r.set(gx - g * 0.75f, gy + g * 0.2f, gx + g * 0.75f, gy + g * 1.3f);
                c.drawArc(r, 180, 180, false, st);
            } else if (k == 2) {
                c.drawCircle(gx, gy, g * 0.4f, st);
                for (int a = 0; a < 8; a++) {
                    double an = Math.PI * a / 4;
                    c.drawLine(gx + (float) Math.cos(an) * g * 0.62f, gy + (float) Math.sin(an) * g * 0.62f, gx + (float) Math.cos(an) * g * 0.9f, gy + (float) Math.sin(an) * g * 0.9f, st);
                }
            } else {
                for (int a = 0; a < 2; a++)
                    for (int b = 0; b < 2; b++)
                        c.drawRoundRect(gx - g * 0.8f + a * g * 0.9f, gy - g * 0.8f + b * g * 0.9f, gx - g * 0.1f + a * g * 0.9f, gy - g * 0.1f + b * g * 0.9f, g * 0.2f, g * 0.2f, st);
            }
            tx(c, nl[k], 0.22f, y + 0.032f, 0.028f, med, ink, Paint.Align.CENTER, 0);
            regF(0.15f, y - 0.03f, 0.29f, y + 0.04f, na[k]);
        }
        // anillo y reloj
        float cx = X(0.82f), cy = Y(0.555f);
        p.setColor(0x26556688);
        c.drawCircle(cx + S(0.015f), cy + S(0.02f), S(0.5f), p);
        p.setColor(0xFFF2F6FB);
        c.drawCircle(cx, cy, S(0.5f), p);
        p.setColor(0xFFDDE5F0);
        c.drawCircle(cx, cy, S(0.42f), p);
        st(navy, S(0.009f));
        r.set(cx - S(0.45f), cy - S(0.45f), cx + S(0.45f), cy + S(0.45f));
        float sw = 100f * data.batt / 100f;
        c.drawArc(r, 200, sw, false, st);
        double ea = Math.toRadians(200 + sw);
        p.setColor(navy);
        c.drawCircle(cx + (float) Math.cos(ea) * S(0.45f), cy + (float) Math.sin(ea) * S(0.45f), S(0.014f), p);
        circF(c, 0.82f, 0.555f, 0.37f, 0xFF0B0E14);
        tx(c, data.weekday, 0.8f, 0.43f, 0.05f, script, 0xFF9DBAF0, Paint.Align.CENTER, 0);
        tx(c, hh(), 0.73f, 0.535f, 0.2f, med, 0xFF8CB4F5, Paint.Align.CENTER, 0);
        tx(c, mm(), 0.73f, 0.635f, 0.2f, med, 0xFFFFFFFF, Paint.Align.CENTER, 0);
        if (data.ampm != null) tx(c, data.ampm.toUpperCase(), 0.9f, 0.535f, 0.03f, med, 0xFF8CB4F5, Paint.Align.LEFT, 0);
        tx(c, String.format(java.util.Locale.US, "%02d-%02d-%d", data.day, data.month + 1, data.year), 0.74f, 0.656f, 0.035f, reg, 0xFF9DBAF0, Paint.Align.CENTER, 0);
        tx(c, data.name, 0.76f, 0.7f, 0.035f, med, 0xFF9DBAF0, Paint.Align.CENTER, 0);
        regF(0.5f, 0.38f, 1f, 0.73f, A_CLOCK);
        // clima
        neuCard(c, 0.05f, 0.745f, 0.39f, 0.86f, 0.05f);
        weatherIcon(c, X(0.17f), Y(0.776f), S(0.07f), 0xFF3D7BD8);
        tx(c, weatherShort(), 0.3f, 0.797f, 0.06f, bold, ink, Paint.Align.LEFT, 0);
        String wd2 = data.hasWeather ? data.weatherDesc : "Clima";
        tx(c, txFit(wd2, 0.03f, med, 0, 0.3f), 0.22f, 0.826f, 0.03f, med, navy, Paint.Align.CENTER, 0);
        regF(0.05f, 0.745f, 0.39f, 0.86f, A_WEATHER);
        // música
        neuCard(c, 0.42f, 0.745f, 0.97f, 0.86f, 0.05f);
        RectF ar = new RectF(X(0.455f), Y(0.755f), X(0.64f), Y(0.85f));
        p.setColor(0xFF1B1E26);
        c.drawRoundRect(ar, S(0.025f), S(0.025f), p);
        art(c, ar.centerX(), ar.centerY(), Math.min(ar.width(), ar.height()) / 2f, acc, false);
        tx(c, txFit(musicTitle(), 0.034f, med, 0, 0.27f), 0.67f, 0.779f, 0.034f, med, ink, Paint.Align.LEFT, 0);
        tx(c, txFit(musicSub(), 0.028f, reg, 0, 0.27f), 0.67f, 0.794f, 0.028f, reg, navy, Paint.Align.LEFT, 0);
        st(0xFFB9C3D3, S(0.004f));
        c.drawLine(X(0.67f), Y(0.812f), X(0.93f), Y(0.812f), st);
        st(navy, S(0.004f));
        c.drawLine(X(0.67f), Y(0.812f), X(0.67f + 0.26f * progress()), Y(0.812f), st);
        glyph(c, 0, X(0.7f), Y(0.842f), S(0.03f), ink);
        circF(c, 0.785f, 0.842f, 0.04f, ink);
        glyph(c, data.playing ? 2 : 1, X(0.787f), Y(0.842f), S(0.03f), 0xFFFFFFFF);
        glyph(c, 3, X(0.875f), Y(0.842f), S(0.03f), ink);
        regF(0.42f, 0.745f, 0.66f, 0.86f, A_MUSIC);
        regF(0.66f, 0.825f, 0.74f, 0.86f, A_PREV);
        regF(0.74f, 0.825f, 0.83f, 0.86f, A_PLAY);
        regF(0.83f, 0.825f, 0.95f, 0.86f, A_NEXT);
        // dock y búsqueda
        float by = Math.min(0.905f, (H - insetB) / H - 0.075f);
        neuCard(c, 0.1f, by - 0.035f, 0.92f, by + 0.035f, 0.06f);
        float[] dx = {0.22f, 0.41f, 0.6f, 0.79f};
        for (int i = 0; i < 4; i++) {
            slotF(c, i, dx[i], by, 0.08f, 0xFFFFFFFF);
        }
        float sy = by + 0.055f;
        neuCard(c, 0.12f, sy - 0.018f, 0.88f, sy + 0.018f, 0.04f);
        st(navy, S(0.005f));
        c.drawCircle(X(0.18f), Y(sy) - S(0.004f), S(0.014f), st);
        c.drawLine(X(0.19f), Y(sy) + S(0.006f), X(0.2f), Y(sy) + S(0.016f), st);
        tx(c, "Buscar", 0.23f, sy + 0.006f, 0.03f, reg, 0xFF8890A0, Paint.Align.LEFT, 0);
        regF(0.12f, sy - 0.018f, 0.88f, sy + 0.018f, A_SEARCH);
    }

    // 8 · Pastel: degradado suave, reloj de agujas y tarjetas oscuras
    private void drawPastel(Canvas c) {
        p.setAlpha(255);
        p.setShader(new LinearGradient(0, 0, 0, H, new int[]{0xFF9FE3E0, 0xFFA9C9EC, 0xFFA4A6E6}, new float[]{0, 0.55f, 1}, Shader.TileMode.CLAMP));
        c.drawRect(0, 0, W, H, p);
        p.setShader(null);
        int navy = 0xFF2E3550, rim = 0xFF9FA9D6, light = 0xFFC6D6F7, acc = data.accent;
        // reloj
        float cx = X(0.3f), cy = Y(0.17f), R = S(0.21f);
        circF(c, 0.3f, 0.17f, 0.225f, rim);
        circF(c, 0.3f, 0.17f, 0.21f, navy);
        double ha = Math.toRadians((data.hour % 12 + data.minute / 60f) * 30), ma = Math.toRadians(data.minute * 6);
        st(light, S(0.028f));
        c.drawLine(cx, cy, cx + (float) Math.sin(ha) * R * 0.5f, cy - (float) Math.cos(ha) * R * 0.5f, st);
        st(light, S(0.014f));
        c.drawLine(cx, cy, cx + (float) Math.sin(ma) * R * 0.85f, cy - (float) Math.cos(ma) * R * 0.85f, st);
        circF(c, 0.3f, 0.17f, 0.012f, navy);
        regF(0.08f, 0.06f, 0.52f, 0.28f, A_CLOCK);
        // fecha con letra gorda contorneada
        String[] ln = {data.day + "", data.monthShort.toUpperCase().replace(".", ""), data.weekdayShort.toUpperCase().replace(".", "")};
        float[] ly = {0.125f, 0.19f, 0.255f};
        for (int k = 0; k < 3; k++) {
            Typeface bub = Fx.f("bowlby_400");
            if (bub == null) bub = black;
            float fs = txShrink(ln[k], 0.115f, bub, 0.01f, 0.34f);
            tp.setStyle(Paint.Style.STROKE);
            tp.setStrokeWidth(S(0.022f));
            tp.setStrokeJoin(Paint.Join.ROUND);
            tp.setTypeface(bub);
            tp.setTextSize(txSize(fs));
            tp.setTextAlign(Paint.Align.CENTER);
            tp.setLetterSpacing(0.01f);
            tp.setColor(0xFFE9EEFB);
            dt(c, ln[k], X(0.74f), Y(ly[k]), tp);
            tp.setStyle(Paint.Style.FILL);
            tx(c, ln[k], 0.74f, ly[k], fs, bub, navy, Paint.Align.CENTER, 0.01f);
        }
        regF(0.55f, 0.06f, 0.95f, 0.27f, A_CAL);
        // píldoras
        for (int k = 0; k < 2; k++) {
            float l = k == 0 ? 0.11f : 0.51f, rr2 = k == 0 ? 0.46f : 0.83f;
            r.set(X(l), Y(0.3f), X(rr2), Y(0.36f));
            p.setColor(rim);
            c.drawRoundRect(r, r.height() / 2, r.height() / 2, p);
            r.inset(S(0.012f), S(0.012f));
            p.setColor(navy);
            c.drawRoundRect(r, r.height() / 2, r.height() / 2, p);
        }
        circF(c, 0.185f, 0.33f, 0.05f, 0xFF4A5275);
        p.setColor(light);
        path.reset();
        float bx = X(0.185f), byy = Y(0.33f), q = S(0.025f);
        path.moveTo(bx + q * 0.2f, byy - q);
        path.lineTo(bx - q * 0.5f, byy + q * 0.1f);
        path.lineTo(bx, byy + q * 0.1f);
        path.lineTo(bx - q * 0.2f, byy + q);
        path.lineTo(bx + q * 0.5f, byy - q * 0.1f);
        path.lineTo(bx, byy - q * 0.1f);
        path.close();
        c.drawPath(path, p);
        tx(c, data.batt + "%", 0.26f, 0.328f, 0.035f, bold, 0xFFE4E8F6, Paint.Align.LEFT, 0);
        tx(c, data.charging ? "Cargando" : "Batería", 0.26f, 0.346f, 0.026f, reg, 0xFFB9C1E0, Paint.Align.LEFT, 0);
        regF(0.11f, 0.3f, 0.46f, 0.36f, A_BATT);
        tx(c, "Buscar", 0.55f, 0.338f, 0.032f, med, 0xFFE4E8F6, Paint.Align.LEFT, 0);
        circF(c, 0.71f, 0.333f, 0.014f, 0xFFE53935);
        circF(c, 0.745f, 0.333f
, 0.014f, 0xFFFBC02D);
        circF(c, 0.78f, 0.333f, 0.014f, 0xFF43A047);
        regF(0.51f, 0.3f, 0.83f, 0.36f, A_SEARCH);
        // ilustración (la de la referencia o la foto propia de la persona)
        RectF ill = new RectF(X(0.04f), Y(0.385f), X(0.96f), Y(0.6f));
        if (Bg.hasUser("s8")) {
            c.save();
            path.reset();
            path.addRoundRect(ill, S(0.06f), S(0.06f), Path.Direction.CW);
            c.clipPath(path);
            Bg.drawFocus(c, Bg.userOr("s8", null), ill, 0.5f, 0.45f);
            c.restore();
        } else if (!Bg.drawFit(c, "h8f", ill, 1f, null)) {
            p.setColor(0xF2FFFFFF);
            for (int k = 0; k < 6; k++) {
                float x0 = 0.04f + k * 0.16f;
                path.reset();
                path.moveTo(X(x0 + 0.03f), Y(0.555f));
                path.lineTo(X(x0 + 0.12f), Y(0.555f));
                path.lineTo(X(x0 + 0.09f), Y(0.58f));
                path.lineTo(X(x0), Y(0.58f));
                path.close();
                c.drawPath(path, p);
            }
        }
        floor(X(0.12f), Y(0.56f), X(0.88f));
        // clima
        r.set(X(0.1f), Y(0.62f), X(0.86f), Y(0.73f));
        p.setColor(0xFF4E5578);
        c.drawRoundRect(r, r.height() / 2, r.height() / 2, p);
        r.inset(S(0.01f), S(0.01f));
        p.setColor(navy);
        c.drawRoundRect(r, r.height() / 2, r.height() / 2, p);
        scallop(c, X(0.205f), Y(0.675f), S(0.08f), 0xFFC9CFE8);
        weatherIcon(c, X(0.205f), Y(0.675f), S(0.06f), navy);
        tx(c, txFit((data.name) + " " + weatherShort(), 0.038f, bold, 0, 0.4f), 0.33f, 0.658f, 0.038f, bold, 0xFFE4E8F6, Paint.Align.LEFT, 0);
        tx(c, txFit(data.hasWeather ? data.weatherDesc : "Sin datos", 0.034f, reg, 0, 0.42f), 0.33f, 0.69f, 0.034f, reg, 0xFFC6CCE6, Paint.Align.LEFT, 0);
        tx(c, "Actualizado hace un momento", 0.33f, 0.708f, 0.024f, reg, 0xFF8F97BD, Paint.Align.LEFT, 0);
        circF(c, 0.77f, 0.675f, 0.045f, 0xFFC9CFE8);
        st(navy, S(0.006f));
        r.set(X(0.77f) - S(0.022f), Y(0.675f) - S(0.022f), X(0.77f) + S(0.022f), Y(0.675f) + S(0.022f));
        c.drawArc(r, -60, 290, false, st);
        regF(0.1f, 0.62f, 0.86f, 0.73f, A_WEATHER);
        // música
        r.set(X(0.1f), Y(0.755f), X(0.86f), Y(0.86f));
        p.setColor(0x804E5578);
        c.drawRoundRect(r, r.height() / 2, r.height() / 2, p);
        scallop(c, X(0.22f), Y(0.807f), S(0.075f), 0xFF3B4263);
        p.setColor(0xFFC9CFE8);
        c.drawRect(X(0.217f), Y(0.796f), X(0.224f), Y(0.818f), p);
        tx(c, data.playing ? "Sonando" : "En pausa", 0.36f, 0.785f, 0.036f, bold, navy, Paint.Align.LEFT, 0);
        tx(c, txFit(musicTitle(), 0.034f, med, 0, 0.36f), 0.36f, 0.823f, 0.034f, med, 0xFF3B4263, Paint.Align.LEFT, 0);
        tx(c, txFit("de " + musicSub(), 0.024f, reg, 0, 0.36f), 0.36f, 0.841f, 0.024f, reg, 0xFF5A6286, Paint.Align.LEFT, 0);
        circF(c, 0.77f, 0.807f, 0.045f, navy);
        glyph(c, data.playing ? 2 : 1, X(0.772f), Y(0.807f), S(0.03f), 0xFFC9CFE8);
        regF(0.1f, 0.755f, 0.7f, 0.86f, A_MUSIC);
        regF(0.7f, 0.755f, 0.86f, 0.86f, A_PLAY);
        // dock
        float by = Math.min(0.935f, (H - insetB) / H - 0.045f);
        float[] dx = {0.085f, 0.275f, 0.475f, 0.68f, 0.885f};
        for (int i = 0; i < 5; i++) {
            slotF(c, i, dx[i], by, 0.095f, 0xFFDCE2F5);
        }
    }

    private void r2arc(Canvas c, float cx, float cy) {
        st.setColor(0xFFE8ECFA);
        st.setStrokeWidth(dp(1.8f));
        r.set(cx - dp(7), cy - dp(7), cx + dp(7), cy + dp(7));
        c.drawArc(r, -60, 290, false, st);
    }

    // 9 · Editorial: oscuro, mes grande, abanico de color y líneas finas
    private void drawEditorial(Canvas c) {
        if (!Bg.draw(c, Bg.userOr("s9", "h9"), W, H)) c.drawColor(0xFF262729);
        int wht = 0xFFF5F5F5, soft = 0xFFB8B8B8, acc = data.accent;
        // música
        circF(c, 0.11f, 0.12f, 0.04f, wht);
        glyph(c, data.playing ? 2 : 1, X(0.113f), Y(0.12f), S(0.03f), 0xFF1A1A1A);
        regF(0.05f, 0.1f, 0.17f, 0.14f, A_PLAY);
        String tt = musicTitle();
        float tsz = 0.034f;
        String l1 = txFit(tt, tsz, bold, 0, 0.62f);
        tx(c, l1, 0.08f, 0.178f, tsz, bold, wht, Paint.Align.LEFT, 0);
        tx(c, txFit(musicSub().toUpperCase(), 0.03f, bold, 0, 0.6f), 0.08f, 0.203f, 0.03f, bold, 0xFF8E8E8E, Paint.Align.LEFT, 0);
        regF(0.05f, 0.15f, 0.7f, 0.215f, A_MUSIC);
        // mes enorme
        String mo = data.monthName.length() > 3 ? data.monthName.substring(0, 3) : data.monthName;
        tx(c, mo, 0.07f, 0.53f, 0.25f, bold, wht, Paint.Align.LEFT, -0.02f);
        float mw = txW(mo, 0.25f, bold, -0.02f);
        circF(c, 0.07f + mw + 0.045f, 0.52f, 0.025f, wht);
        regF(0.05f, 0.44f, 0.7f, 0.54f, A_CAL);
        floor(X(0.1f), Y(0.53f) - txSize(0.25f) * 0.7f, X(0.07f + mw));
        st(0xFF8A8A8A, S(0.003f));
        c.drawLine(X(0.135f), Y(0.565f), X(0.135f), Y(0.985f), st);
        // hoy
        tx(c, "Hoy", 0.21f, 0.582f, 0.045f, bold, soft, Paint.Align.LEFT, 0);
        String w1 = data.hasWeather ? "ahora, " + data.weatherDesc.toLowerCase() + " afuera" : "sin datos del clima";
        tx(c, txFit(w1, 0.028f, reg, 0, 0.62f), 0.21f, 0.61f, 0.028f, reg, wht, Paint.Align.LEFT, 0);
        tx(c, data.hasWeather ? "con temperatura de " + data.temp + "°C" : "", 0.21f, 0.623f, 0.028f, reg, wht, Paint.Align.LEFT, 0);
        regF(0.15f, 0.56f, 0.85f, 0.63f, A_WEATHER);
        // fecha
        tx(c, "Fecha", 0.21f, 0.68f, 0.045f, bold, soft, Paint.Align.LEFT, 0);
        tx(c, data.weekday.toLowerCase() + " " + timeStr() + " · que tengas un buen día", 0.21f, 0.705f, 0.028f, reg, wht, Paint.Align.LEFT, 0);
        float[] dx = {0.25f, 0.37f, 0.53f, 0.69f, 0.82f};
        java.util.Calendar q = java.util.Calendar.getInstance();
        q.set(data.year, data.month, data.day);
        q.add(java.util.Calendar.DAY_OF_MONTH, -2);
        for (int k = 0; k < 5; k++) {
            tx(c, String.valueOf(q.get(java.util.Calendar.DAY_OF_MONTH)), dx[k], 0.751f, 0.032f, bold, wht, Paint.Align.CENTER, 0);
            q.add(java.util.Calendar.DAY_OF_MONTH, 1);
        }
        st(0xFFBDBDBD, S(0.005f));
        c.drawCircle(X(0.53f), Y(0.745f), S(0.048f), st);
        regF(0.15f, 0.66f, 0.9f, 0.77f, A_CAL);
        // batería
        tx(c, "Batería", 0.21f, 0.83f, 0.045f, bold, soft, Paint.Align.LEFT, 0);
        tx(c, data.batt + "% restante" + (data.charging ? ", cargando" : ""), 0.21f, 0.855f, 0.028f, reg, wht, Paint.Align.LEFT, 0);
        st(0xFF777777, S(0.004f));
        c.drawLine(X(0.23f), Y(0.874f), X(0.62f), Y(0.874f), st);
        st(wht, S(0.006f));
        float bx = 0.23f + 0.39f * data.batt / 100f;
        c.drawLine(X(0.23f), Y(0.874f), X(bx), Y(0.874f), st);
        circF(c, bx, 0.874f, 0.008f, wht);
        regF(0.15f, 0.8f, 0.7f, 0.89f, A_BATT);
        c.save();
        c.rotate(-90, X(0.175f), Y(0.968f));
        tx(c, data.weekday.toUpperCase(), 0.175f, 0.968f, 0.034f, bold, wht, Paint.Align.LEFT, 0);
        c.restore();
        float by = Math.min(0.955f, (H - insetB) / H - 0.03f);
        float[] ix = {0.33f, 0.5f, 0.67f, 0.85f};
        for (int i = 0; i < 4; i++) slotF(c, i, ix[i], by, 0.065f, wht);
        
    }

    // ═════════════════════════ estilos 10–29 ═════════════════════════

    static final int A_SOUND = 40, A_WIFI = 41, A_AIR = 42, A_BT = 43;

    private void rr(Canvas c, float l, float tt, float rr2, float b, float rad, int col) {
        r.set(l, tt, rr2, b);
        p.setShader(null);
        p.setColor(col);
        c.drawRoundRect(r, rad, rad, p);
    }

    private void rrS(Canvas c, float l, float tt, float rr2, float b, float rad, int col, float sw) {
        r.set(l, tt, rr2, b);
        st.setColor(col);
        st.setStrokeWidth(sw);
        c.drawRoundRect(r, rad, rad, st);
    }

    private static final int[] TINTS = {0xFF25D366, 0xFFD97757, 0xFFB98CFF, 0xFF1877F2, 0xFFE0218A, 0xFF2BB673, 0xFF4FC3F7, 0xFFFFB74D};

    private String subtitle(int i) {
        Slot s = slot(i);
        String k = s == null || s.pkg == null ? "" : s.pkg;
        if (k.contains("whatsapp")) return "Chatea con tus amigos";
        if (k.contains("anthropic") || k.contains("claude")) return "Pregúntale lo que sea";
        if (k.contains("openai")) return "Tu asistente";
        if (k.contains("facebook")) return "Mira qué hay de nuevo";
        if (k.contains("nequi")) return "Tu plata al día";
        if (k.contains("instagram")) return "Comparte tus momentos";
        if (k.contains("camera")) return "Captura el momento";
        if (k.contains("dial") || k.equals("dial")) return "Llama a alguien";
        if (k.contains("chrome") || k.contains("browser")) return "Navega y descubre";
        if (k.contains("youtube")) return "Videos para pasar el rato";
        String l = s == null ? "" : s.label.toLowerCase();
        if (l.contains("dmg") || k.contains("music") || k.contains("spotify")) return "Descubre música nueva";
        return "Toca para abrir";
    }

    private String label(int i) {
        Slot s = slot(i);
        return s == null ? "" : s.label;
    }

    /** Texto solo con contorno (para relojes huecos y brillos). */
    private void txStroke(Canvas c, String s, float fx0, float fy0, float fsz, Typeface tf, int col, Paint.Align al, float sp, float width) {
        tp.setShader(null);
        tp.setTypeface(tf);
        tp.setTextSize(txSize(fsz));
        tp.setColor(col);
        tp.setTextAlign(al);
        tp.setLetterSpacing(sp);
        tp.setStyle(Paint.Style.STROKE);
        tp.setStrokeWidth(width);
        tp.setStrokeJoin(Paint.Join.ROUND);
        dt(c, s, fx0 * W, fy0 * H, tp);
        tp.setStyle(Paint.Style.FILL);
    }

    private String ampmS() {
        return data.h24 ? "" : " " + (data.ampm == null ? "" : data.ampm.replace(".", "").replace(" ", ""));
    }

    private String hhmm() {
        return hh() + ":" + mm();
    }

    private String dateLong() {
        return data.weekday + " " + data.day + " de " + data.monthName.toLowerCase();
    }

    private String weatherLine() {
        return data.hasWeather ? "Hoy " + data.weatherDesc.toLowerCase() + ", " + data.temp + "°C" : "Toca para activar el clima";
    }

    private final Path cloudU = new Path(), cloudP = new Path();

    private void cloudPart(Path part) {
        cloudU.op(part, Path.Op.UNION);
        part.reset();
    }

    /** Nube: rellena o solo contorno (el contorno se une para que no se vean los círculos por dentro). */
    private void cloud(Canvas c, float cx, float cy, float s, int col, boolean fill) {
        cloudU.reset();
        cloudP.reset();
        cloudP.addCircle(cx - s * 0.35f, cy + s * 0.05f, s * 0.32f, Path.Direction.CW);
        cloudPart(cloudP);
        cloudP.addCircle(cx + s * 0.05f, cy - s * 0.15f, s * 0.42f, Path.Direction.CW);
        cloudPart(cloudP);
        cloudP.addCircle(cx + s * 0.45f, cy + s * 0.08f, s * 0.3f, Path.Direction.CW);
        cloudPart(cloudP);
        r.set(cx - s * 0.67f, cy + s * 0.05f, cx + s * 0.75f, cy + s * 0.38f);
        cloudP.addRoundRect(r, s * 0.17f, s * 0.17f, Path.Direction.CW);
        cloudPart(cloudP);
        if (fill) {
            p.setColor(col);
            c.drawPath(cloudU, p);
        } else {
            st.setColor(col);
            st.setStrokeWidth(s * 0.09f);
            c.drawPath(cloudU, st);
        }
    }

    private void sun(Canvas c, float cx, float cy, float s, int col) {
        st.setColor(col);
        st.setStrokeWidth(s * 0.1f);
        c.drawCircle(cx, cy, s * 0.32f, st);
        for (int i = 0; i < 8; i++) {
            double a = Math.toRadians(i * 45);
            c.drawLine(cx + (float) Math.cos(a) * s * 0.5f, cy + (float) Math.sin(a) * s * 0.5f,
                    cx + (float) Math.cos(a) * s * 0.7f, cy + (float) Math.sin(a) * s * 0.7f, st);
        }
    }

    private void weatherIcon(Canvas c, float cx, float cy, float s, int col) {
        if (!data.hasWeather) {
            cloud(c, cx, cy, s, col, false);
            return;
        }
        String w = data.weatherDesc.toLowerCase();
        if (w.contains("despejado") || w.contains("sol")) sun(c, cx, cy, s, col);
        else cloud(c, cx, cy, s, col, false);
    }

    private void initials(Canvas c, float cx, float cy, float rad, int bg, int fg) {
        p.setColor(bg);
        c.drawCircle(cx, cy, rad, p);
        String[] w = data.name.trim().split("\\s+");
        String in = (w.length > 0 && !w[0].isEmpty() ? w[0].substring(0, 1) : "") + (w.length > 1 ? w[1].substring(0, 1) : "");
        tp.setTypeface(bold);
        tp.setTextSize(rad * 0.8f);
        tp.setTextAlign(Paint.Align.CENTER);
        tp.setLetterSpacing(0);
        tp.setColor(fg);
        dt(c, in.toUpperCase(), cx, cy + rad * 0.28f, tp);
    }

    private String firstName() {
        String[] w = data.name.trim().split("\\s+");
        String f = w.length > 0 ? w[0] : data.name;
        return f.isEmpty() ? "" : f.substring(0, 1).toUpperCase() + f.substring(1).toLowerCase();
    }

    /** prefijo + primer nombre, o nada si aún no hay nombre. */
    private String fnOr(String pre) {
        String f = firstName();
        return f.isEmpty() ? "" : pre + f;
    }

    private String greeting() {
        return data.hour < 12 ? "Buenos días" : data.hour < 19 ? "Buenas tardes" : "Buenas noches";
    }

    // 10 · Tarjetas suaves
    private void drawSoftCards(Canvas c) {
        c.drawColor(0xFFE6E7E8);
        p.setColor(0x14000000);
        float g = S(0.012f);
        for (float y = g / 2; y < H; y += g)
            for (float x = g / 2; x < W; x += g) c.drawCircle(x, y, g * 0.18f, p);
        int ink = 0xFF2D2F33, gray = 0xFF8A8D92, acc = data.accent;
        // hora con degradado rosa → azul
        String tm = hhmm() + (data.h24 ? "" : " " + data.ampm.toUpperCase());
        tp.setTypeface(reg);
        tp.setTextSize(txSize(0.09f));
        float tw0 = tp.measureText(tm);
        p.setShader(null);
        tp.setAlpha(255);
        tp.setShader(new LinearGradient(X(0.07f), 0, X(0.07f) + tw0, 0, new int[]{0xFFF0509A, 0xFF35A7E8, 0xFF2FB9D9}, new float[]{0, 0.35f, 1}, Shader.TileMode.CLAMP));
        tx(c, tm, 0.07f, 0.285f, 0.09f, reg, 0xFFFFFFFF, Paint.Align.LEFT, 0);
        tp.setShader(null);
        float dx = 0.07f + tw0 / W + 0.025f;
        tx(c, data.weekday, dx, 0.272f, 0.045f, med, ink, Paint.Align.LEFT, 0);
        tx(c, data.monthName + " " + data.day, dx, 0.29f, 0.03f, reg, gray, Paint.Align.LEFT, 0);
        st(ink, S(0.004f));
        c.drawCircle(X(0.865f), Y(0.278f), S(0.014f), st);
        c.drawCircle(X(0.905f), Y(0.278f), S(0.014f), st);
        circF(c, 0.905f, 0.278f, 0.007f, ink);
        regF(0.05f, 0.24f, 0.95f, 0.3f, A_CLOCK);
        floor(X(0.07f), Y(0.285f) - txSize(0.09f) * 0.72f, X(0.07f) + tw0);
        // clima
        softCard(c, 0.06f, 0.307f, 0.94f, 0.357f);
        tx(c, data.hasWeather ? data.weatherDesc : "Clima", 0.1f, 0.338f, 0.034f, reg, ink, Paint.Align.LEFT, 0);
        tx(c, weatherShort(), 0.9f, 0.338f, 0.034f, reg, ink, Paint.Align.RIGHT, 0);
        regF(0.06f, 0.307f, 0.94f, 0.357f, A_WEATHER);
        // tres tarjetas pequeñas
        float[] sx = {0.06f, 0.37f, 0.68f};
        for (int i = 0; i < 3; i++) {
            softCard(c, sx[i], 0.38f, sx[i] + 0.26f, 0.465f);
            slotF(c, i, sx[i] + 0.055f, 0.405f, 0.045f, TINTS[i]);
            tx(c, txFit(label(i), 0.034f, med, 0, 0.22f), sx[i] + 0.04f, 0.453f, 0.034f, med, ink, Paint.Align.LEFT, 0);
            regF(sx[i], 0.38f, sx[i] + 0.26f, 0.465f, i);
        }
        // menú y batería
        st(ink, S(0.005f));
        for (int k = 0; k < 3; k++) c.drawLine(X(0.085f), Y(0.484f) + k * S(0.012f), X(0.12f), Y(0.484f) + k * S(0.012f), st);
        regF(0.05f, 0.475f, 0.2f, 0.505f, A_APPS);
        tx(c, data.batt + "%", 0.9f, 0.495f, 0.03f, med, ink, Paint.Align.RIGHT, 0);
        regF(0.75f, 0.475f, 0.95f, 0.505f, A_BATT);
        // tarjetas anchas con subtítulo
        float bottom = (H - insetB) / H - 0.01f;
        float[] ly = {0.515f, 0.625f, 0.73f, 0.835f};
        float sc = Math.min(1f, (bottom - 0.515f) / (0.92f - 0.515f));
        for (int k = 0; k < 4; k++) {
            float t0 = 0.515f + (ly[k] - 0.515f) * sc, b0 = t0 + 0.083f * sc;
            softCard(c, 0.06f, t0, 0.62f, b0);
            float cy = (t0 + b0) / 2f;
            if (k < 3) {
                slotF(c, 3 + k, 0.15f, cy, 0.06f, TINTS[(3 + k) % TINTS.length]);
                tx(c, txFit(label(3 + k), 0.04f, med, 0, 0.32f), 0.25f, cy, 0.04f, med, ink, Paint.Align.LEFT, 0);
                tx(c, txFit(subtitle(3 + k), 0.027f, reg, 0, 0.34f), 0.25f, cy + 0.02f, 0.027f, reg, gray, Paint.Align.LEFT, 0);
            } else {
                st(ink, S(0.005f));
                c.drawCircle(X(0.15f), Y(cy), S(0.03f), st);
                glyph(c, data.playing ? 2 : 1, X(0.153f), Y(cy), S(0.025f), ink);
                tx(c, txFit(musicTitle(), 0.04f, med, 0, 0.28f), 0.25f, cy, 0.04f, med, ink, Paint.Align.LEFT, 0);
                tx(c, txFit(musicSub(), 0.027f, reg, 0, 0.28f), 0.25f, cy + 0.02f, 0.027f, reg, gray, Paint.Align.LEFT, 0);
                glyph(c, 3, X(0.56f), Y(cy) - S(0.01f), S(0.025f), ink);
                regF(0.06f, t0, 0.24f, b0, A_PLAY);
                regF(0.24f, t0, 0.52f, b0, A_MUSIC);
                regF(0.52f, t0, 0.62f, b0, A_NEXT);
            }
        }
        float[] ry = {0.515f, 0.675f, 0.83f};
        float[] rb = {0.65f, 0.8f, 0.92f};
        String[] rs = {null, null, "Todas tus apps"};
        for (int k = 0; k < 3; k++) {
            float t0 = 0.515f + (ry[k] - 0.515f) * sc, b0 = 0.515f + (rb[k] - 0.515f) * sc, cy = (t0 + b0) / 2f;
            softCard(c, 0.66f, t0, 0.94f, b0);
            if (k < 2) {
                slotF(c, 6 + k, 0.8f, cy - 0.015f, 0.06f, TINTS[(6 + k) % TINTS.length]);
                tx(c, txFit(label(6 + k), 0.03f, reg, 0, 0.25f), 0.8f, cy + 0.035f, 0.03f, reg, gray, Paint.Align.CENTER, 0);
            } else {
                for (int a = 0; a < 3; a++)
                    for (int b = 0; b < 3; b++) circF(c, 0.775f + a * 0.025f, cy - 0.02f + b * 0.011f, 0.0065f, acc);
                tx(c, rs[k], 0.8f, cy + 0.032f, 0.028f, reg, gray, Paint.Align.CENTER, 0);
                regF(0.66f, t0, 0.94f, b0, A_APPS);
            }
        }
    }

    // 11 · Noche roja
    private void drawRedNight(Canvas c) {
        final int wht = 0xFFF4F4F4, gry = 0xFF8F8F8F, pk = 0xFFEF5D76, glow = 0xFFE0304C;
        // fondo: la ilustración de la referencia, limpia y ampliada, sobre negro que se aclara abajo
        if (!Bg.draw(c, Bg.userOr("s11", "h11"), W, H)) {
            p.setAlpha(255);
            p.setShader(new LinearGradient(0, 0, 0, H, new int[]{0xFF050505, 0xFF0B0B0C, 0xFF38383A}, new float[]{0, 0.6f, 1}, Shader.TileMode.CLAMP));
            c.drawRect(0, 0, W, H, p);
            p.setShader(null);
        }
        // hora pequeña arriba a la derecha
        String ap = data.h24 ? "" : data.ampm.toUpperCase().replace(".", "").replace(" ", "");
        fx(c, timeStr() + ap, 0.79f, 0.064f, 0.037f, "josefinsans_600", wht, Paint.Align.RIGHT, 0);
        regF(0.55f, 0.035f, 0.85f, 0.075f, A_CLOCK);
        // "HOY" hecho con líneas, como el "NOW" de la referencia (palos simples y bandas huecas)
        final float ty = Y(0.0996f);
        Paint ln = st(gry, S(0.0084f));
        // H: dos palos y una banda hueca un poco inclinada
        c.drawLine(X(0.166f), ty, X(0.166f), ty + S(0.2f), ln);
        c.drawLine(X(0.314f), ty, X(0.314f), ty + S(0.2f), ln);
        c.drawLine(X(0.166f), ty + S(0.0698f), X(0.314f), ty + S(0.0958f), ln);
        c.drawLine(X(0.166f), ty + S(0.1075f), X(0.314f), ty + S(0.1335f), ln);
        // O: círculo con una banda hueca diagonal
        float ocx = X(0.464f), ocy = ty + S(0.1f), oR = S(0.0923f);
        c.drawCircle(ocx, ocy, oR, ln);
        float[][] sl = {{0.417f, 0.0872f}, {0.462f, 0.0764f}};
        for (float[] q : sl) {
            float px = X(q[0]), py = ty + S(q[1]), dx = 0.418f, dy = -0.908f;
            float ox = px - ocx, oy = py - ocy, bq = 2 * (ox * dx + oy * dy), cq = ox * ox + oy * oy - oR * oR, disc = bq * bq - 4 * cq;
            if (disc <= 0) continue;
            float t1 = (-bq - (float) Math.sqrt(disc)) / 2f, t2 = (-bq + (float) Math.sqrt(disc)) / 2f;
            c.drawLine(px + t1 * dx, py + t1 * dy, px + t2 * dx, py + t2 * dy, ln);
        }
        // Y: triángulo invertido (como el de la referencia) y su palo
        path.reset();
        path.moveTo(X(0.585f), ty);
        path.lineTo(X(0.772f), ty);
        path.lineTo(X(0.6785f), ty + S(0.11f));
        path.close();
        c.drawPath(path, ln);
        c.drawLine(X(0.6785f), ty + S(0.11f), X(0.6785f), ty + S(0.2f), ln);
        // día en letra a mano, rosa neón con resplandor
        String day = data.weekday == null || data.weekday.isEmpty() ? "Hoy" : data.weekday.substring(0, 1).toUpperCase() + data.weekday.substring(1).toLowerCase();
        float dz = fshrink(day, 0.104f, "mrdafoe_400", 0, 0.42f), dyb = ty + S(0.127f);
        for (int k = 4; k >= 1; k--)
            txStroke(c, day, 0.47f, dyb / H, dz, F("mrdafoe_400"), al(glow, 0.085f), Paint.Align.CENTER, 0, S(0.0055f) * k);
        txStroke(c, day, 0.47f, dyb / H, dz, F("mrdafoe_400"), al(glow, 0.55f), Paint.Align.CENTER, 0, S(0.0035f));
        fx(c, day, 0.47f, dyb / H, dz, "mrdafoe_400", pk, Paint.Align.CENTER, 0);
        regF(0.12f, 0.085f, 0.82f, 0.2f, A_CAL);
        // clima en tres líneas pequeñas, como la referencia
        // la frase se acorta (quitando datos del final) hasta caber en tres líneas
        java.util.List<String> opts = new java.util.ArrayList<>();
        if (data.hasWeather) {
            String base = "EL CLIMA HOY ES " + data.weatherDesc.toUpperCase() + ", " + data.temp + "°C";
            String mm = data.dMin.length > 0 && data.dMax.length > 0 ? ", CON MÍNIMA DE " + data.dMin[0] + "°C Y MÁXIMA DE " + data.dMax[0] + "°C" : "";
            String vw = data.wind >= 0 ? "VIENTO DE " + data.wind + " KM/H" : "";
            String hu = data.hum >= 0 ? "HUMEDAD DEL " + data.hum + "%" : "";
            String tail = vw.isEmpty() ? hu : hu.isEmpty() ? vw : vw + " Y " + hu;
            if (!tail.isEmpty()) opts.add(base + mm + ". " + tail + ".");
            if (!hu.isEmpty()) opts.add(base + mm + ". " + hu + ".");
            opts.add(base + mm + ".");
            opts.add(base + ".");
        } else opts.add("TOCA AQUÍ PARA VER EL CLIMA DE HOY.");
        float wz = 0.0195f;
        String[] wl = null;
        for (String o : opts) {
            wl = wrap(o, wz, "montserrat_800", 0.52f, 9);
            if (wl.length <= 3) break;
        }
        if (wl.length > 3) wl = wrap(opts.get(opts.size() - 1), wz, "montserrat_800", 0.52f, 3);
        for (int k = 0; k < wl.length; k++)
            fx(c, wl[k], 0.497f, 0.2165f + k * 0.0108f, wz, "montserrat_800", wht, Paint.Align.CENTER, 0);
        regF(0.2f, 0.205f, 0.8f, 0.245f, A_WEATHER);
        // avisos
        String nt = data.notifs <= 0 ? "No tienes notificaciones" : data.notifs == 1 ? "Tienes 1 notificación" : "Tienes " + data.notifs + " notificaciones";
        float nz = 0.025f, nw = fw(nt, nz, "poppins_400", 0), nx = 0.5f - (nw + 0.035f) / 2f + 0.035f, ny = 0.2565f;
        bell(c, X(nx - 0.025f), Y(ny) - S(0.0085f), S(0.026f), wht);
        fx(c, nt, nx, ny, nz, "poppins_400", 0xFF8C8C8C, Paint.Align.LEFT, 0);
        regF(0.2f, 0.245f, 0.8f, 0.265f, A_FEED);
        p.setColor(wht);
        c.drawRoundRect(X(0.452f), Y(0.2705f), X(0.51f), Y(0.2705f) + S(0.0075f), S(0.004f), S(0.004f), p);
        floor(X(0.3f), Y(0.33f), X(0.72f));
        // reproductor
        float hx = X(0.5f), hy = Y(0.669f), hs = S(0.024f);
        st(pk, S(0.0048f));
        r.set(hx - hs, hy - hs, hx + hs, hy + hs * 0.9f);
        c.drawArc(r, 180, 180, false, st);
        r.set(hx - hs - S(0.004f), hy, hx - hs + S(0.009f), hy + hs * 0.95f);
        c.drawRoundRect(r, S(0.004f), S(0.004f), st);
        r.set(hx + hs - S(0.009f), hy, hx + hs + S(0.004f), hy + hs * 0.95f);
        c.drawRoundRect(r, S(0.004f), S(0.004f), st);
        String app = musicApp().toUpperCase();
        float az = fshrink(app, 0.03f, "montserrat_700", 0, 0.5f);
        fx(c, app, 0.5f, 0.712f, az, "montserrat_700", wht, Paint.Align.CENTER, 0);
        String sub = data.title != null && !data.title.isEmpty() ? data.title : "Toca para reproducir";
        fx(c, ffit(sub, 0.0195f, "poppins_400", 0, 0.34f), 0.5f, 0.7325f, 0.0195f, "poppins_400", 0xFFCFCFCF, Paint.Align.CENTER, 0);
        regF(0.2f, 0.65f, 0.8f, 0.74f, A_MUSIC);
        float pr = progress(), sx0 = 0.27f, sx1 = 0.75f, sy = 0.7575f;
        st(0xFF6E6E6E, S(0.0028f));
        c.drawLine(X(sx0), Y(sy), X(sx1), Y(sy), st);
        st(wht, S(0.0028f));
        c.drawLine(X(sx0), Y(sy), X(sx0 + (sx1 - sx0) * pr), Y(sy), st);
        circF(c, sx0 + (sx1 - sx0) * pr, sy, 0.0075f, wht);
        regF(sx0, sy - 0.012f, sx1, sy + 0.012f, A_SEEK);
        long cur = data.dur > 0 ? (long) (data.dur * pr) : 0;
        fx(c, mmss(cur), 0.232f, sy + 0.004f, 0.0195f, "poppins_400", 0xFFBDBDBD, Paint.Align.CENTER, 0);
        fx(c, mmss(data.dur), 0.79f, sy + 0.004f, 0.0195f, "poppins_400", 0xFFBDBDBD, Paint.Align.CENTER, 0);
        float by = 0.786f;
        dblTri(c, X(0.41f), Y(by), S(0.013f), 0xFFE2E2E2, -1);
        st(pk, S(0.0048f));
        c.drawCircle(X(0.512f), Y(by), S(0.021f), st);
        if (data.playing) glyph(c, 2, X(0.512f), Y(by), S(0.016f), pk);
        dblTri(c, X(0.614f), Y(by), S(0.013f), 0xFFE2E2E2, 1);
        regF(0.33f, by - 0.02f, 0.46f, by + 0.02f, A_PREV);
        regF(0.46f, by - 0.02f, 0.565f, by + 0.02f, A_PLAY);
        regF(0.565f, by - 0.02f, 0.7f, by + 0.02f, A_NEXT);
        // fila de accesos: botones claros neumórficos
        float iy = Math.min(0.95f, (H - insetB) / H - 0.035f);
        for (int i = 0; i < 7; i++) neuBtn(c, i, 0.098f + i * 0.134f, iy, 0.104f);
    }

    /** Dos triángulos de contorno (retroceder / avanzar) como los de la referencia. */
    private void dblTri(Canvas c, float cx, float cy, float s, int col, int dir) {
        st(col, Math.max(1.2f, s * 0.16f));
        for (int k = 0; k < 2; k++) {
            float ox = cx + dir * (k - 0.5f) * s * 0.95f;
            path.reset();
            path.moveTo(ox - dir * s * 0.45f, cy - s * 0.55f);
            path.lineTo(ox + dir * s * 0.5f, cy);
            path.lineTo(ox - dir * s * 0.45f, cy + s * 0.55f);
            path.close();
            c.drawPath(path, st);
        }
    }

    /** Acceso de la fila inferior: botón del paquete mínimo. */
    private void neuBtn(Canvas c, int i, float fx0, float fy0, float fd) {
        float cx = X(fx0), cy = Y(fy0), R = S(fd) / 2f;
        Slot s = slot(i);
        if (s == null || !s.ok) {
            p.setColor(0x55FFFFFF);
            c.drawCircle(cx, cy, R * 0.16f, p);
        } else if (s.custom != null) custom(c, s.custom, cx, cy, R * 1.84f * iconK);
        else IconPack.button(c, s.pkg, s.label, s.cat, s.icon, s.mono, cx, cy, R * 2f * iconK);
        slotReg(i, cx, cy, Math.max(R, d * 22));
    }

    private String mmss(long ms) {
        if (ms <= 0) return "0:00";
        long s = ms / 1000;
        return (s / 60) + ":" + (s % 60 < 10 ? "0" : "") + (s % 60);
    }

    // 12 · Hoy naranja
    private void drawTodayOrange(Canvas c) {
        c.drawColor(0xFF050505);
        int acc = data.accent, wht = 0xFFFFFFFF;
        // formas de color
        float bx = X(0.05f), byy = Y(0.64f), br = S(0.55f);
        p.setAlpha(255);
        p.setShader(new LinearGradient(0, byy - br, 0, byy + br, new int[]{0xFFFF2A1A, mix(acc, 0xFFE0401A, 0.5f), 0xFFB8350E}, new float[]{0, 0.5f, 1}, Shader.TileMode.CLAMP));
        c.drawCircle(bx, byy, br, p);
        float tx0 = X(0.88f), ty0 = Y(0.26f), tr = S(0.43f);
        p.setAlpha(255);
        p.setShader(new RadialGradient(tx0 - tr * 0.3f, ty0 + tr * 0.3f, tr * 1.3f, new int[]{0xFF7A2A10, 0xFFC0441C, 0xFFE8562E}, new float[]{0, 0.6f, 1}, Shader.TileMode.CLAMP));
        c.drawCircle(tx0, ty0, tr, p);
        p.setAlpha(255);
        p.setShader(new RadialGradient(X(0.96f), Y(0.12f), S(0.22f), new int[]{0xFFF0907A, 0xFFE8644A, 0x00E8644A}, new float[]{0, 0.7f, 1}, Shader.TileMode.CLAMP));
        c.drawCircle(X(0.96f), Y(0.12f), S(0.22f), p);
        p.setShader(null);
        // encabezado
        p.setColor(acc);
        c.drawRoundRect(X(0.09f), Y(0.081f), X(0.14f), Y(0.081f) + S(0.018f), S(0.009f), S(0.009f), p);
        tx(c, timeStr().toUpperCase().replace(" ", ""), 0.19f, 0.091f, 0.03f, bold, wht, Paint.Align.LEFT, 0.02f);
        tx(c, "hoy", 0.12f, 0.14f, 0.095f, black, wht, Paint.Align.LEFT, -0.01f);
        String wl = data.hasWeather ? data.weatherDesc.toLowerCase() + " " + data.temp + "°" : "toca para ver el clima";
        float wsz = txShrink(wl, 0.065f, light, 0, 0.8f);
        tx(c, wl, 0.12f, 0.183f, wsz, light, wht, Paint.Align.LEFT, 0);
        regF(0.08f, 0.07f, 0.9f, 0.19f, A_WEATHER);
        floor(X(0.12f), Y(0.14f) - txSize(0.095f) * 0.72f, X(0.4f));
        p.setColor(0xFFDDDDDD);
        c.drawRoundRect(X(0.12f), Y(0.203f), X(0.145f), Y(0.214f), S(0.004f), S(0.004f), p);
        tx(c, txFit(data.weekdayShort + " " + data.day + " " + data.monthShort + " · " + dateLineEvent(), 0.027f, reg, 0, 0.75f), 0.17f, 0.213f, 0.027f, reg, 0xFFE6E6E6, Paint.Align.LEFT, 0);
        regF(0.1f, 0.195f, 0.9f, 0.22f, A_CAL);
        tx(c, "Ubicación", 0.82f, 0.247f, 0.025f, reg, 0xFFDDDDDD, Paint.Align.RIGHT, 0);
        tx(c, data.name, 0.62f, 0.27f, 0.034f, med, wht, Paint.Align.LEFT, 0);
        tx(c, "Colombia", 0.62f, 0.291f, 0.034f, med, wht, Paint.Align.LEFT, 0);
        regF(0.55f, 0.23f, 0.9f, 0.3f, A_NAME);
        // tarjeta del clima
        glass(c, 0.12f, 0.25f, 0.46f, 0.39f, 0.05f, 0x40FFFFFF);
        tx(c, "temp " + weatherShort(), 0.2f, 0.27f, 0.022f, reg, wht, Paint.Align.LEFT, 0);
        cloud(c, X(0.29f), Y(0.33f), S(0.09f), wht, false);
        r.set(X(0.17f), Y(0.37f), X(0.42f), Y(0.405f));
        p.setColor(wht);
        c.drawRoundRect(r, r.height() / 2, r.height() / 2, p);
        tx(c, data.batt + "%", 0.31f, 0.393f, 0.028f, bold, 0xFF111111, Paint.Align.CENTER, 0);
        circF(c, 0.24f, 0.388f, 0.008f, 0xFF111111);
        regF(0.12f, 0.25f, 0.46f, 0.41f, A_BATT);
        // calendario mini
        glass(c, 0.54f, 0.31f, 0.87f, 0.43f, 0.05f, 0x40FFFFFF);
        java.util.Calendar q = java.util.Calendar.getInstance();
        q.set(data.year, data.month, 1);
        int off = (q.get(java.util.Calendar.DAY_OF_WEEK) + 5) % 7, days = q.getActualMaximum(java.util.Calendar.DAY_OF_MONTH);
        String[] wn = {"L", "M", "M", "J", "V", "S", "D"};
        for (int k = 0; k < 7; k++) tx(c, wn[k], 0.585f + k * 0.04f, 0.33f, 0.018f, reg, 0xFFBDBDBD, Paint.Align.CENTER, 0);
        for (int dd = 1; dd <= days; dd++) {
            int cell = off + dd - 1;
            float cx = 0.585f + (cell % 7) * 0.04f, cy = 0.346f + (cell / 7) * 0.014f;
            if (dd == data.day) circF(c, cx, cy - 0.003f, 0.012f, acc);
            tx(c, String.valueOf(dd), cx, cy, 0.018f, reg, wht, Paint.Align.CENTER, 0);
        }
        r.set(X(0.58f), Y(0.43f), X(0.83f), Y(0.47f));
        p.setColor(wht);
        c.drawRoundRect(r, r.height() / 2, r.height() / 2, p);
        tx(c, data.monthName, 0.705f, 0.455f, 0.028f, bold, 0xFF111111, Paint.Align.CENTER, 0);
        regF(0.54f, 0.31f, 0.87f, 0.47f, A_CAL);
        tx(c, "buscar", 0.19f, 0.457f, 0.03f, reg, wht, Paint.Align.LEFT, 0);
        circF(c, 0.375f, 0.45f, 0.042f, wht);
        st(0xFF111111, S(0.005f));
        c.drawCircle(X(0.372f), Y(0.448f), S(0.012f), st);
        c.drawLine(X(0.381f), Y(0.448f) + S(0.009f), X(0.388f), Y(0.448f) + S(0.016f), st);
        regF(0.15f, 0.43f, 0.45f, 0.47f, A_SEARCH);
        // música
        glass(c, 0.15f, 0.49f, 0.86f, 0.8f, 0.06f, 0x3DFFFFFF);
        glyph(c, 4, X(0.23f), Y(0.521f), S(0.03f), wht);
        tx(c, data.playing ? "SONANDO" : "EN PAUSA", 0.27f, 0.527f, 0.033f, bold, wht, Paint.Align.LEFT, 0);
        st(0x99FFFFFF, S(0.004f));
        c.drawLine(X(0.6f), Y(0.523f), X(0.79f), Y(0.523f), st);
        st(wht, S(0.004f));
        c.drawLine(X(0.6f), Y(0.523f), X(0.6f + 0.19f * progress()), Y(0.523f), st);
        circF(c, 0.6f + 0.19f * progress(), 0.523f, 0.01f, wht);
        tx(c, txFit(musicTitle(), 0.03f, med, 0, 0.6f), 0.5f, 0.57f, 0.03f, med, 0xFFEFEFEF, Paint.Align.CENTER, 0);
        glass(c, 0.4f, 0.595f, 0.62f, 0.69f, 0.03f, 0x40FFFFFF);
        gSpeaker(c, X(0.51f), Y(0.643f), S(0.08f), wht);
        st(wht, S(0.006f));
        for (int k = 0; k < 2; k++) {
            float x = X(0.34f) + k * S(0.025f);
            c.drawLine(x, Y(0.758f), x + S(0.015f), Y(0.758f) + S(0.016f), st);
            c.drawLine(x, Y(0.758f), x + S(0.015f), Y(0.758f) - S(0.016f), st);
            float x2 = X(0.65f) + k * S(0.025f);
            c.drawLine(x2 + S(0.015f), Y(0.758f), x2, Y(0.758f) + S(0.016f), st);
            c.drawLine(x2 + S(0.015f), Y(0.758f), x2, Y(0.758f) - S(0.016f), st);

        }
        glyph(c, data.playing ? 2 : 1, X(0.5f), Y(0.758f), S(0.035f), wht);
        regF(0.15f, 0.49f, 0.86f, 0.73f, A_MUSIC);
        regF(0.25f, 0.73f, 0.42f, 0.8f, A_PREV);
        regF(0.42f, 0.73f, 0.58f, 0.8f, A_PLAY);
        regF(0.58f, 0.73f, 0.78f, 0.8f, A_NEXT);
        // búsqueda y accesos
        float sb = Math.min(0.862f, (H - insetB) / H - 0.1f);
        r.set(X(0.17f), Y(sb) - S(0.06f), X(0.84f), Y(sb) + S(0.06f));
        st(0x99FFFFFF, S(0.005f));
        c.drawRoundRect(r, r.height() / 2, r.height() / 2, st);
        tx(c, "buscar", 0.24f, sb + 0.006f, 0.033f, reg, wht, Paint.Align.LEFT, 0);
        st(wht, S(0.006f));
        c.drawCircle(X(0.77f), Y(sb) - S(0.003f), S(0.016f), st);
        c.drawLine(X(0.782f), Y(sb) + S(0.009f), X(0.792f), Y(sb) + S(0.019f), st);
        regF(0.17f, sb - 0.03f, 0.84f, sb + 0.03f, A_SEARCH);
        float iy = sb + 0.078f;
        float[] ix = {0.26f, 0.42f, 0.58f, 0.75f};
        for (int i = 0; i < 4; i++) slotF(c, i, ix[i], iy, 0.07f, wht);
        if (data.notifs > 0) {
            r.set(X(0.77f), Y(iy) - S(0.075f), X(0.86f), Y(iy) - S(0.035f));
            p.setColor(0xFF8A8A8A);
            c.drawRoundRect(r, S(0.008f), S(0.008f), p);
            tx(c, String.valueOf(data.notifs), 0.815f, (r.bottom - S(0.01f)) / H, 0.028f, med, wht, Paint.Align.CENTER, 0);
        }
    }

    // 13 · Noche pixel
    private void drawPixelNight(Canvas c) {
        c.drawColor(0xFF000000);
        int wht = 0xFFFFFFFF, acc = data.accent;
        java.util.Random rnd = new java.util.Random(7);
        p.setColor(0xCCFFFFFF);
        for (int k = 0; k < 60; k++) c.drawCircle(rnd.nextFloat() * W, rnd.nextFloat() * H * 0.62f, S(0.003f + rnd.nextFloat() * 0.003f), p);
        tx(c, data.monthName.toUpperCase() + " / " + data.year, 0.15f, 0.085f, 0.025f, reg, wht, Paint.Align.LEFT, 0.25f);
        tx(c, data.weekday.toUpperCase() + String.format(java.util.Locale.US, " %02d", data.day), 0.15f, 0.113f, 0.046f, reg, wht, Paint.Align.LEFT, 0.18f);
        regF(0.1f, 0.06f, 0.65f, 0.12f, A_CAL);
        r.set(X(0.67f), Y(0.078f), X(0.86f), Y(0.115f));
        st(wht, S(0.004f));
        c.drawRoundRect(r, r.height() / 2, r.height() / 2, st);
        c.drawCircle(X(0.815f), Y(0.095f), S(0.013f), st);
        c.drawLine(X(0.825f), Y(0.095f) + S(0.01f), X(0.833f), Y(0.095f) + S(0.018f), st);
        regF(0.67f, 0.07f, 0.86f, 0.12f, A_SEARCH);
        sun(c, X(0.21f), Y(0.245f), S(0.07f), wht);
        st(0x88FFFFFF, S(0.004f));
        r.set(X(0.37f), Y(0.18f), X(0.86f), Y(0.31f));
        c.drawRoundRect(r, S(0.045f), S(0.045f), st);
        tx(c, weatherShort(), 0.84f, 0.282f, 0.2f, black, wht, Paint.Align.RIGHT, 0);
        tx(c, "CLIMA  –", 0.15f, 0.362f, 0.022f, reg, wht, Paint.Align.LEFT, 0.3f);
        String w1 = data.hasWeather ? "Condición: " + data.weatherDesc.toLowerCase() + ", " + data.temp + "°" : "Toca para activar el clima";
        tx(c, txFit(w1, 0.027f, reg, 0, 0.75f), 0.15f, 0.385f, 0.027f, reg, 0xFFE0E0E0, Paint.Align.LEFT, 0);
        tx(c, "batería al " + data.batt + "%" + (data.charging ? ", cargando" : ""), 0.15f, 0.4f, 0.027f, reg, 0xFFE0E0E0, Paint.Align.LEFT, 0);
        tx(c, "tienes " + data.notifs + (data.notifs == 1 ? " aviso pendiente" : " avisos pendientes"), 0.15f, 0.415f, 0.027f, reg, 0xFFE0E0E0, Paint.Align.LEFT, 0);
        regF(0.1f, 0.17f, 0.9f, 0.42f, A_WEATHER);
        tx(c, "que tengas buen día ;)", 0.15f, 0.484f, 0.038f, bold, wht, Paint.Align.LEFT, 0);
        r.set(X(0.6f), Y(0.45f), X(0.9f), Y(0.5f));
        p.setColor(wht);
        c.drawRoundRect(r, r.height() / 2, r.height() / 2, p);
        tx(c, hh() + " : " + mm(), 0.75f, 0.487f, 0.06f, bold, 0xFF000000, Paint.Align.CENTER, 0.02f);
        regF(0.6f, 0.45f, 0.9f, 0.5f, A_CLOCK);
        // suelo y cactus (Auri corre aquí)
        st(wht, S(0.005f));
        float gy = Y(0.61f);
        path.reset();
        path.moveTo(X(0.05f), gy);
        path.lineTo(X(0.4f), gy);
        path.lineTo(X(0.43f), gy - S(0.012f));
        path.lineTo(X(0.47f), gy - S(0.012f));
        path.lineTo(X(0.5f), gy);
        path.lineTo(X(0.55f), gy + S(0.008f));
        path.lineTo(X(0.6f), gy);
        path.lineTo(X(0.95f), gy);
        c.drawPath(path, st);
        p.setColor(wht);
        for (int k = 0; k < 18; k++) c.drawRect(X(0.07f + k * 0.05f), gy + S(0.02f + (k % 3) * 0.008f), X(0.07f + k * 0.05f) + S(0.012f), gy + S(0.024f + (k % 3) * 0.008f), p);
        float px = S(0.011f), cx0 = X(0.74f), cy0 = gy;
        int[][] cac = {{2, 0}, {2, 1}, {2, 2}, {2, 3}, {2, 4}, {2, 5}, {2, 6}, {2, 7}, {3, 0}, {3, 1}, {3, 2}, {3, 3}, {3, 4}, {3, 5}, {3, 6}, {3, 7},
                {0, 2}, {0, 3}, {0, 4}, {1, 4}, {5, 1}, {5, 2}, {5, 3}, {4, 3}};
        for (int[] q : cac) c.drawRect(cx0 + q[0] * px, cy0 - (8 - q[1]) * px, cx0 + q[0] * px + px * 0.95f, cy0 - (8 - q[1]) * px + px * 0.95f, p);
        floor(X(0.08f), gy, X(0.6f));
        // anillo de accesos
        float ry = Math.min(1f, ((H - insetB) / H - 0.03f - 0.69f) / (0.925f - 0.69f));
        float[][] pos = {{0.5f, 0.69f}, {0.33f, 0.725f}, {0.67f, 0.725f}, {0.23f, 0.81f}, {0.77f, 0.81f}, {0.33f, 0.895f}, {0.67f, 0.895f}};
        for (int i = 0; i < 7; i++) {
            float fy = 0.69f + (pos[i][1] - 0.69f) * ry;
            slotF(c, i, pos[i][0], fy, 0.085f, wht);
        }
        float ay = 0.69f + (0.925f - 0.69f) * ry;
        st(wht, S(0.005f));
        c.drawCircle(X(0.5f), Y(ay), S(0.055f), st);
        for (int a = 0; a < 2; a++)
            for (int b = 0; b < 2; b++) c.drawCircle(X(0.485f + a * 0.03f), Y(ay) - S(0.015f) + b * S(0.03f), S(0.011f), st);
        regF(0.44f, ay - 0.03f, 0.56f, ay + 0.03f, A_APPS);
    }

    // 14 · Degradado azul
    private void drawBlueGradient(Canvas c) {
        float cx = X(0.48f), cy = Y(0.5f);
        sweep(c, cx, cy, new int[]{0xFFE8A313, 0xFFB89A30, 0xFF5C6E62, 0xFF24507E, 0xFF1F4F7C, 0xFF2A7FA0, 0xFF8CC3B8, 0xFFC9E3C6},
                new float[]{0, 0.12f, 0.3f, 0.45f, 0.55f, 0.72f, 0.9f, 1f}, 90);

        p.setAlpha(255);

        p.setShader(new RadialGradient(cx, cy, S(0.6f), new int[]{0x55102A50, 0x00102A50}, null, Shader.TileMode.CLAMP));
        c.drawCircle(cx, cy, S(0.6f), p);
        p.setShader(null);
        int wht = 0xFFFFFFFF, tile = 0x33102030, acc = data.accent;
        // semana en baldosas
        tx(c, String.valueOf(data.year), 0.215f, 0.08f, 0.032f, bold, 0x99FFFFFF, Paint.Align.CENTER, 0);
        tx(c, data.monthName.toLowerCase(), 0.215f, 0.1f, 0.026f, bold, wht, Paint.Align.CENTER, 0);
        java.util.Calendar q = java.util.Calendar.getInstance();
        q.set(data.year, data.month, data.day);
        int dow = (q.get(java.util.Calendar.DAY_OF_WEEK) + 5) % 7;
        q.add(java.util.Calendar.DAY_OF_MONTH, -dow);
        String[] wn = {"LUN", "MAR", "MIÉ", "JUE", "VIE", "SÁB", "DOM"};
        float[][] cells = {{0.4f, 0.085f}, {0.6f, 0.085f}, {0.8f, 0.085f}, {0.2f, 0.165f}, {0.4f, 0.165f}, {0.6f, 0.165f}, {0.8f, 0.165f}};
        for (int k = 0; k < 7; k++) {
            boolean today = k == dow;
            glass(c, cells[k][0] - 0.075f, cells[k][1] - 0.032f, cells[k][0] + 0.075f, cells[k][1] + 0.032f, 0.008f, today ? 0x55FFFFFF : tile);
            tx(c, wn[k], cells[k][0], cells[k][1] - 0.005f, 0.022f, bold, wht, Paint.Align.CENTER, 0);
            tx(c, String.format(java.util.Locale.US, "%02d", q.get(java.util.Calendar.DAY_OF_MONTH)), cells[k][0], cells[k][1] + 0.016f, 0.03f, bold, today ? wht : 0x99FFFFFF, Paint.Align.CENTER, 0);
            q.add(java.util.Calendar.DAY_OF_MONTH, 1);
        }
        regF(0.1f, 0.05f, 0.9f, 0.2f, A_CAL);
        // próximo evento
        glass(c, 0.12f, 0.225f, 0.88f, 0.3f, 0.01f, tile);
        tx(c, "Próximo", 0.16f, 0.25f, 0.022f, reg, wht, Paint.Align.LEFT, 0);
        st(wht, S(0.004f));
        r.set(X(0.165f), Y(0.262f), X(0.205f), Y(0.28f));
        c.drawRect(r, st);
        circF(c, 0.27f, 0.283f, 0.022f, 0xFF9CCB5A);
        circF(c, 0.262f, 0.283f, 0.022f, 0xAA2E8FCB);
        String ev = "Sin fiestas cercanas";
        java.util.Calendar o = java.util.Calendar.getInstance();
        o.set(data.year, data.month, data.day);
        outer:
        for (int g = 0; g < 370; g++) {
            for (int f = 0; f < LockStylesView.FIESTAS.length; f++)
                if (LockStylesView.FIESTAS[f][0] == o.get(java.util.Calendar.MONTH) + 1 && LockStylesView.FIESTAS[f][1] == o.get(java.util.Calendar.DAY_OF_MONTH)) {
                    ev = LockStylesView.FIESTA_N[f] + " · " + o.get(java.util.Calendar.DAY_OF_MONTH) + " " + (o.get(java.util.Calendar.MONTH) == data.month ? data.monthShort : "");
                    break outer;
                }
            o.add(java.util.Calendar.DAY_OF_MONTH, 1);
        }
        tx(c, txFit(ev, 0.03f, med, 0, 0.5f), 0.33f, 0.283f, 0.03f, med, wht, Paint.Align.LEFT, 0);
        tx(c, "toca para abrir el calendario", 0.33f, 0.296f, 0.02f, reg, 0xBBFFFFFF, Paint.Align.LEFT, 0);
        regF(0.12f, 0.225f, 0.88f, 0.3f, A_CAL);
        // saludo y hora en baldosas
        glass(c, 0.12f, 0.325f, 0.88f, 0.405f, 0.01f, tile);
        initials(c, X(0.2f), Y(0.365f), S(0.06f), acc, wht);
        tx(c, "Hola" + fnOr(", "), 0.29f, 0.36f, 0.028f, bold, wht, Paint.Align.LEFT, 0);
        tx(c, greeting(), 0.29f, 0.377f, 0.024f, reg, 0xBBFFFFFF, Paint.Align.LEFT, 0);
        regF(0.12f, 0.325f, 0.53f, 0.405f, A_NAME);
        for (int k = 0; k < 2; k++) {
            float l = k == 0 ? 0.55f : 0.72f;
            r.set(X(l), Y(0.332f), X(l + 0.14f), Y(0.398f));
            p.setAlpha(255);
            p.setShader(new LinearGradient(r.left, 0, r.right, 0, new int[]{0xFFD6A21E, 0xFF2D9BB5}, null, Shader.TileMode.CLAMP));
            c.drawRect(r, p);
            p.setShader(null);
            tx(c, k == 0 ? hh() : mm(), l + 0.07f, 0.379f, 0.075f, light, wht, Paint.Align.CENTER, 0);
        }
        tx(c, ":", 0.705f, 0.375f, 0.04f, bold, wht, Paint.Align.CENTER, 0);
        regF(0.53f, 0.325f, 0.88f, 0.405f, A_CLOCK);
        tx(c, "por " + data.name.toLowerCase(), 0.94f, 0.47f, 0.055f, casual, wht, Paint.Align.RIGHT, 0);
        floor(X(0.55f), Y(0.425f), X(0.92f));
        // apps
        float bottom = (H - insetB) / H - 0.03f, sc = Math.min(1f, (bottom - 0.555f) / (0.935f - 0.555f));
        for (int k = 0; k < 5; k++) {
            float y = 0.555f + k * 0.095f * sc;
            glass(c, 0.06f, y - 0.036f, 0.4f, y + 0.036f, 0.004f, 0x44262013);
            tx(c, txFit(label(k), 0.05f, reg, 0, 0.31f), 0.23f, y + 0.009f, 0.05f, reg, wht, Paint.Align.CENTER, 0);
            regF(0.06f, y - 0.036f, 0.4f, y + 0.036f, k);
            glass(c, 0.665f, y - 0.036f, 0.835f, y + 0.036f, 0.004f, 0x33263030);
            if (k < 3) slotF(c, 5 + k, 0.75f, y, 0.085f, wht);
            else if (k == 3) {
                for (int a = 0; a < 3; a++)
                    for (int b = 0; b < 3; b++) circF(c, 0.72f + a * 0.03f, y - 0.014f + b * 0.014f, 0.008f, wht);
                regF(0.665f, y - 0.036f, 0.835f, y + 0.036f, A_APPS);
            } else {
                st(wht, S(0.007f));
                c.drawCircle(X(0.75f), Y(y), S(0.022f), st);
                for (int a = 0; a < 8; a++) {
                    double an = Math.PI * a / 4;
                    c.drawLine(X(0.75f) + (float) Math.cos(an) * S(0.03f), Y(y) + (float) Math.sin(an) * S(0.03f), X(0.75f) + (float) Math.cos(an) * S(0.04f), Y(y) + (float) Math.sin(an) * S(0.04f), st);
                }
                regF(0.665f, y - 0.036f, 0.835f, y + 0.036f, A_SETTINGS);
            }
        }
    }

    private Paint white() {
        p.setShader(null);
        p.setColor(0xFFFFFFFF);
        return p;
    }

    // 15 · Bienvenido (neumórfico claro)
    private void drawWelcome(Canvas c) {
        c.drawColor(0xFFE8EDF2);
        int ink = 0xFF2A2F36, gray = 0xFF8B9198, acc = data.accent;
        tx(c, data.name, 0.05f, 0.03f, 0.026f, bold, ink, Paint.Align.LEFT, 0);
        tx(c, timeStr(), 0.05f, 0.043f, 0.02f, reg, gray, Paint.Align.LEFT, 0);
        p.setColor(ink);
        c.drawRect(X(0.86f), Y(0.02f), X(0.86f + 0.08f * data.batt / 100f), Y(0.02f) + S(0.02f), p);
        st(ink, S(0.003f));
        c.drawRect(X(0.86f), Y(0.02f), X(0.94f), Y(0.02f) + S(0.02f), st);
        tx(c, data.batt + "%", 0.94f, 0.043f, 0.02f, reg, gray, Paint.Align.RIGHT, 0);
        regF(0.8f, 0.01f, 0.97f, 0.05f, A_BATT);
        neuCard(c, 0.07f, 0.1f, 0.94f, 0.28f, 0.05f);
        tx(c, data.monthName + ", " + data.year, 0.12f, 0.142f, 0.03f, bold, ink, Paint.Align.LEFT, 0);
        tx(c, timeStr().toUpperCase(), 0.91f, 0.142f, 0.03f, bold, ink, Paint.Align.RIGHT, 0);
        circF(c, 0.5f, 0.118f, 0.12f, 0xFFF6F8FB);
        art(c, X(0.5f), Y(0.118f), S(0.1f), acc, true);
        if (data.art == null) initials(c, X(0.5f), Y(0.118f), S(0.1f), acc, 0xFFFFFFFF);
        tx(c, data.weekday + ", " + data.day, 0.5f, 0.2f, 0.026f, bold, ink, Paint.Align.CENTER, 0);
        tx(c, "Launcher Aura", 0.5f, 0.213f, 0.022f, reg, gray, Paint.Align.CENTER, 0);
        float bs = txShrink("Bienvenido", 0.08f, black, 0, 0.8f);
        tx(c, "Bienvenido", 0.5f, 0.248f, bs, black, ink, Paint.Align.CENTER, 0);
        regF(0.07f, 0.1f, 0.94f, 0.28f, A_CLOCK);
        floor(X(0.2f), Y(0.248f) - txSize(bs) * 0.72f, X(0.8f));
        // música
        neuCard(c, 0.07f, 0.3f, 0.43f, 0.475f, 0.04f);
        RectF ar = new RectF(X(0.11f), Y(0.31f), X(0.39f), Y(0.44f));
        p.setColor(0xFFCAD3DC);
        c.drawRoundRect(ar, S(0.03f), S(0.03f), p);
        art(c, ar.centerX(), ar.centerY(), Math.min(ar.width(), ar.height()) / 2f, acc, false);
        tx(c, "Música", 0.25f, 0.465f, 0.05f, black, ink, Paint.Align.CENTER, 0);
        regF(0.07f, 0.3f, 0.43f, 0.475f, A_MUSIC);
        neuCard(c, 0.53f, 0.3f, 0.94f, 0.395f, 0.04f);
        tx(c, txFit(musicTitle(), 0.026f, bold, 0, 0.36f), 0.735f, 0.333f, 0.026f, bold, gray, Paint.Align.CENTER, 0);
        tx(c, txFit(musicSub(), 0.022f, reg, 0, 0.36f), 0.735f, 0.348f, 0.022f, reg, gray, Paint.Align.CENTER, 0);
        st(0xFFC2C8D0, S(0.004f));
        c.drawLine(X(0.58f), Y(0.375f), X(0.89f), Y(0.375f), st);
        st(ink, S(0.004f));
        c.drawLine(X(0.58f), Y(0.375f), X(0.58f + 0.31f * progress()), Y(0.375f), st);
        neuCard(c, 0.53f, 0.415f, 0.94f, 0.48f, 0.04f);
        glyph(c, 0, X(0.63f), Y(0.4475f), S(0.03f), ink);
        st(ink, S(0.005f));
        c.drawCircle(X(0.735f), Y(0.4475f), S(0.032f), st);
        glyph(c, data.playing ? 2 : 1, X(0.737f), Y(0.4475f), S(0.024f), ink);
        glyph(c, 3, X(0.84f), Y(0.4475f), S(0.03f), ink);
        regF(0.53f, 0.415f, 0.68f, 0.48f, A_PREV);
        regF(0.68f, 0.415f, 0.79f, 0.48f, A_PLAY);
        regF(0.79f, 0.415f, 0.94f, 0.48f, A_NEXT);
        // pendientes
        neuCard(c, 0.07f, 0.5f, 0.43f, 0.6f, 0.04f);
        tx(c, "Pendientes", 0.12f, 0.528f, 0.028f, bold, ink, Paint.Align.LEFT, 0);
        String[] pend = {data.notifs + (data.notifs == 1 ? " aviso nuevo" : " avisos nuevos"), "Batería al " + data.batt + "%", data.weekday + " " + data.day};
        for (int k = 0; k < 3; k++) tx(c, "• " + pend[k], 0.12f, 0.547f + k * 0.016f, 0.022f, reg, gray, Paint.Align.LEFT, 0);
        regF(0.07f, 0.5f, 0.43f, 0.6f, A_CAL);
        // clima
        neuCard(c, 0.53f, 0.5f, 0.94f, 0.69f, 0.04f);
        cloud(c, X(0.735f), Y(0.56f), S(0.15f), ink, false);
        tx(c, txFit(data.hasWeather ? data.weatherDesc : "Clima", 0.022f, reg, 0, 0.36f), 0.735f, 0.605f, 0.022f, reg, gray, Paint.Align.CENTER, 0);
        tx(c, data.hasWeather ? data.temp + "°C" : "--°C", 0.735f, 0.645f, 0.055f, black, ink, Paint.Align.CENTER, 0);
        regF(0.53f, 0.5f, 0.94f, 0.69f, A_WEATHER);
        neuCard(c, 0.07f, 0.62f, 0.43f, 0.69f, 0.04f);
        tx(c, "Buscar", 0.25f, 0.665f, 0.05f, black, ink, Paint.Align.CENTER, 0);
        regF(0.07f, 0.62f, 0.43f, 0.69f, A_SEARCH);
        neuCard(c, 0.07f, 0.72f, 0.43f, 0.8f, 0.04f);
        tx(c, "Batería al " + data.batt + "%,", 0.12f, 0.748f, 0.022f, reg, ink, Paint.Align.LEFT, 0);
        tx(c, data.charging ? "cargando ahora" : "desconectado", 0.12f, 0.763f, 0.022f, reg, ink, Paint.Align.LEFT, 0);
        tx(c, "hora: " + timeStr(), 0.12f, 0.778f, 0.022f, reg, ink, Paint.Align.LEFT, 0);
        regF(0.07f, 0.72f, 0.43f, 0.8f, A_BATT);
        neuCard(c, 0.53f, 0.72f, 0.94f, 0.8f, 0.04f);
        tx(c, "Apps", 0.735f, 0.772f, 0.06f, black, ink, Paint.Align.CENTER, 0);
        regF(0.53f, 0.72f, 0.94f, 0.8f, A_APPS);
        circF(c, 0.49f, 0.843f, 0.009f, ink);
        st(ink, S(0.004f));
        c.drawCircle(X(0.515f), Y(0.843f), S(0.008f), st);
        float by = Math.min(0.893f, (H - insetB) / H - 0.045f);
        float[] dx = {0.15f, 0.38f, 0.62f, 0.85f};
        for (int i = 0; i < 4; i++) {
            slotF(c, i, dx[i], by, 0.1f, ink);
        }
    }

    // 16 · Blanco y negro
    private void drawInk(Canvas c) {
        int ink = 0xFF111111;
        c.drawColor(0xFFFFFFFF);
        // clima arriba a la derecha
        p.setColor(ink);
        c.drawRect(X(0.915f), Y(0.14f), X(0.93f), Y(0.2f), p);
        String l1 = "MÁX " + (data.hasWeather ? (data.temp + 4) + "°C" : "--") + "   MÍN " + (data.hasWeather ? (data.temp - 5) + "°C" : "--");
        tx(c, l1, 0.89f, 0.158f, 0.035f, light, ink, Paint.Align.RIGHT, 0);
        String l2 = (data.hasWeather ? data.weatherDesc.toUpperCase() : "CLIMA");
        tx(c, txFit(l2, 0.035f, light, 0, 0.7f), 0.89f, 0.18f, 0.035f, light, ink, Paint.Align.RIGHT, 0);
        tx(c, "BATERÍA " + data.batt + "%", 0.89f, 0.202f, 0.035f, light, ink, Paint.Align.RIGHT, 0);
        regF(0.2f, 0.13f, 0.95f, 0.21f, A_WEATHER);
        // hora
        String h = hh() + ":";
        tx(c, h, 0.03f, 0.315f, 0.075f, light, ink, Paint.Align.LEFT, 0);
        float hw = txW(h, 0.075f, light, 0);
        tx(c, mm(), 0.03f + hw, 0.315f, 0.075f, black, ink, Paint.Align.LEFT, 0);
        float mw = txW(mm(), 0.075f, black, 0);
        if (!data.h24) tx(c, data.ampm.toUpperCase(), 0.05f + hw + mw, 0.298f, 0.026f, bold, ink, Paint.Align.LEFT, 0);
        // sin segundos
        tx(c, (data.weekdayShort.replace(".", "") + ", " + data.day + " DE " + data.monthName).toUpperCase(), 0.03f, 0.336f, 0.031f, bold, ink, Paint.Align.LEFT, 0);
        String wl = (data.hasWeather ? data.weatherDesc.toUpperCase() : "CLIMA");
        tx(c, txFit(wl, 0.031f, bold, 0, 0.55f), 0.03f, 0.357f, 0.031f, bold, ink, Paint.Align.LEFT, 0);
        float ww = txW(txFit(wl, 0.031f, bold, 0, 0.55f), 0.031f, bold, 0);
        cloud(c, X(0.075f + ww), Y(0.352f), S(0.035f), ink, false);
        tx(c, weatherShort() + "C", 0.11f + ww
, 0.357f, 0.031f, bold, ink, Paint.Align.LEFT, 0);
        regF(0.02f, 0.28f, 0.7f, 0.36f, A_CLOCK);
        floor(X(0.04f), Y(0.315f) - txSize(0.075f) * 0.72f, X(0.03f + hw + mw));
        // accesos: botones del paquete
        for (int i = 0; i < 5; i++) {
            slotF(c, i, 0.1f + i * 0.2f, 0.42f, 0.1f, 0xFF2A2A2A);
        }
        // ilustración propia a tinta (ensō) donde va el dibujo de la referencia
        float ecx = X(0.45f), ecy = Y(0.72f), er = S(0.27f);
        for (int k = 0; k < 30; k++) {
            float a0 = 110 + k * 10.5f;
            st(al(ink, 0.25f + 0.75f * (float) Math.sin(Math.PI * k / 30f)), S(0.012f + 0.025f * (float) Math.sin(Math.PI * k / 30f)));
            r.set(ecx - er, ecy - er, ecx + er, ecy + er);
            c.drawArc(r, a0, 11, false, st);
        }
        floor(ecx - er * 0.6f, ecy - er, ecx + er * 0.6f);
        regF(0.18f, 0.6f, 0.72f, 0.85f, A_APPS);
        float cy = Math.min(0.935f, (H - insetB) / H - 0.02f);
        tx(c, data.name.toUpperCase().replace(" ", "  "), 0.5f, cy, 0.05f, casual, ink, Paint.Align.CENTER, 0.15f);
        regF(0.25f, cy - 0.03f, 0.75f, cy + 0.01f, A_NAME);
        for (int i = 5; i < 8; i++) slotF(c, i, 0.86f, 0.62f + (i - 5) * 0.08f, 0.065f, ink);
    }

    // 17 · Montañas
    private void drawMountains(Canvas c) {
        int wht = 0xFFFFFFFF, acc = data.accent;
        // ilustración de la referencia (o la foto propia); el dibujo vectorial queda de respaldo
        if (!Bg.draw(c, Bg.userOr("s17", "h17"), W, H)) {
        p.setAlpha(255);
        p.setShader(new LinearGradient(0, 0, 0, Y(0.45f), 0xFF8D9399, 0xFFA4A6A8, Shader.TileMode.CLAMP));
        c.drawRect(0, 0, W, Y(0.62f), p);
        p.setShader(null);
        // nubes planas
        p.setColor(0xFFF2F2F2);
        float[][] cl = {{0.08f, 0.248f, 0.21f}, {0.2f, 0.36f, 0.26f}, {0.62f, 0.425f, 0.22f}};
        for (float[] k : cl) {
            r.set(X(k[0]), Y(k[1]) - S(0.03f), X(k[0] + k[2]), Y(k[1]));
            c.drawRoundRect(r, S(0.03f), S(0.03f), p);
            c.drawCircle(X(k[0] + k[2] * 0.6f), Y(k[1]) - S(0.03f), S(0.04f), p);
        }
        // montañas
        path.reset();
        path.moveTo(X(0.1f), Y(0.5f));
        path.lineTo(X(0.66f), Y(0.31f));
        path.lineTo(X(0.86f), Y(0.27f));
        path.lineTo(X(1.0f), Y(0.32f));
        path.lineTo(W, Y(0.62f));
        path.lineTo(X(0.1f), Y(0.62f));
        path.close();
        p.setColor(0xFF8A5644);
        c.drawPath(path, p);
        path.reset();
        path.moveTo(X(0.66f), Y(0.31f));
        path.lineTo(X(0.86f), Y(0.27f));
        path.lineTo(X(0.78f), Y(0.36f));
        path.lineTo(X(0.7f), Y(0.4f));
        path.close();
        p.setColor(0xFFA0695A);
        c.drawPath(path, p);
        path.reset();
        path.moveTo(X(0.86f), Y(0.27f));
        path.lineTo(X(1f), Y(0.32f));
        path.lineTo(X(1f), Y(0.4f));
        path.lineTo(X(0.9f), Y(0.34f));
        path.close();
        p.setColor(0xFF6E4033);
        c.drawPath(path, p);
        p.setColor(0x33000000);
        c.drawRect(0, Y(0.43f), W, Y(0.5f), p);
        // bosque
        p.setColor(0xFF4A3B37);
        java.util.Random rnd = new java.util.Random(3);
        for (int k = 0; k < 26; k++) {
            float x = X(-0.02f + k * 0.04f), top = Y(0.44f + rnd.nextFloat() * 0.06f);
            path.reset();
            path.moveTo(x, top);
            path.lineTo(x + S(0.035f), Y(0.6f));
            path.lineTo(x - S(0.035f), Y(0.6f));
            path.close();
            c.drawPath(path, p);
        }
        p.setColor(0xFF2A2526);
        for (int k = 0; k < 22; k++) {
            float x = X(0.0f + k * 0.05f), top = Y(0.5f + rnd.nextFloat() * 0.07f);
            path.reset();
            path.moveTo(x, top);
            path.lineTo(x + S(0.04f), Y(0.64f));
            path.lineTo(x - S(0.04f), Y(0.64f));
            path.close();
            c.drawPath(path, p);
        }
        p.setColor(0xFF1C1D1F);
        c.drawRect(0, Y(0.62f), W, H, p);
        // tronco a la izquierda
        p.setColor(0xFF1E1A1A);
        c.drawRect(X(0.05f), 0, X(0.095f), Y(0.52f), p);
        path.reset();
        path.moveTo(X(0.06f), Y(0.21f));
        path.lineTo(X(0.3f), Y(0.255f));
        path.lineTo(X(0.3f), Y(0.262f));
        path.lineTo(X(0.06f), Y(0.225f));
        path.close();
        c.drawPath(path, p);
        }
        // hora
        String hs = hh() + ".";
        float hsz = 0.28f;
        tx(c, hs, 0.06f, 0.49f, hsz, med, wht, Paint.Align.LEFT, -0.03f);
        float hw = txW(hs, hsz, med, -0.03f);
        tx(c, txFit(minuteWords(), 0.05f, light, 0, 0.92f - 0.06f - hw), 0.07f + hw, 0.465f, 0.05f, light, wht, Paint.Align.LEFT, 0);
        p.setColor(wht);
        c.drawCircle(X(0.085f + hw), Y(0.488f), S(0.012f), p);
        c.drawRoundRect(X(0.11f + hw), Y(0.488f) - S(0.012f), X(0.22f + hw), Y(0.488f) + S(0.012f), S(0.012f), S(0.012f), p);
        regF(0.04f, 0.39f, 0.95f, 0.5f, A_CLOCK);
        floor(X(0.08f), Y(0.49f) - txSize(hsz) * 0.72f, X(0.04f + hw));
        tx(c, data.weekdayShort.toUpperCase().replace(".", ""), 0.06f, 0.556f, 0.075f, med, wht, Paint.Align.LEFT, 0.02f);
        tx(c, (data.day < 10 ? "0" : "") + data.day + " " + data.monthName.toUpperCase() + " " + data.year, 0.06f, 0.577f, 0.026f, reg, 0xFFDDDDDD, Paint.Align.LEFT, 0);
        regF(0.04f, 0.52f, 0.7f, 0.585f, A_CAL);
        String w1 = data.hasWeather ? "hoy está " + data.weatherDesc.toLowerCase() + " afuera" : "toca para activar el clima";
        tx(c, txFit(w1, 0.026f, bold, 0, 0.6f), 0.06f, 0.626f, 0.026f, bold, wht, Paint.Align.LEFT, 0);
        tx(c, data.hasWeather ? "con " + data.temp + "° de temperatura y la batería" : "y conocer la temperatura", 0.06f, 0.641f, 0.026f, bold, wht, Paint.Align.LEFT, 0);
        tx(c, "al " + data.batt + " por ciento.", 0.06f, 0.656f, 0.026f, bold, wht, Paint.Align.LEFT, 0);
        regF(0.04f, 0.6f, 0.7f, 0.665f, A_WEATHER);
        r.set(X(0.05f), Y(0.685f), X(0.39f), Y(0.73f));
        p.setColor(wht);
        c.drawRoundRect(r, r.height() / 2, r.height() / 2, p);
        tx(c, "buscar...", 0.22f, 0.713f, 0.032f, bold, 0xFF151515, Paint.Align.CENTER, 0);
        regF(0.05f, 0.685f, 0.39f, 0.73f, A_SEARCH);
        float bottom = (H - insetB) / H - 0.03f, y1 = Math.min(0.865f, bottom), y0 = y1 - 0.065f;
        float[] ix = {0.15f, 0.31f, 0.47f, 0.63f, 0.8f};
        for (int i = 0; i < 10; i++) {
            float fx = ix[i % 5], fy = i < 5 ? y0 : y1;
            if (i < 8) slotF(c, i, fx, fy, 0.075f, TINTS[i % TINTS.length]);
            else if (i == 8) {
                for (int a = 0; a < 3; a++)
                    for (int b = 0; b < 3; b++) circF(c, fx - 0.025f + a * 0.025f, fy - 0.011f + b * 0.011f, 0.007f, acc);
                regF(fx - 0.06f, fy - 0.03f, fx + 0.06f, fy + 0.03f, A_APPS);
            } else {
                st(0xFFAAAAAA, S(0.007f));
                c.drawCircle(X(fx), Y(fy), S(0.022f), st);
                for (int a = 0; a < 8; a++) {
                    double an = Math.PI * a / 4;
                    c.drawLine(X(fx) + (float) Math.cos(an) * S(0.03f), Y(fy) + (float) Math.sin(an) * S(0.03f), X(fx) + (float) Math.cos(an) * S(0.04f), Y(fy) + (float) Math.sin(an) * S(0.04f), st);
                }
                regF(fx - 0.06f, fy - 0.03f, fx + 0.06f, fy + 0.03f, A_SETTINGS);
            }
        }
    }

    // 18 · Es jueves
    private void drawSunsetSea(Canvas c) {
        if (!Bg.draw(c, Bg.userOr("s18", "h18"), W, H)) c.drawColor(0xFF101211);
        p.setAlpha(255);
        p.setShader(new LinearGradient(0, Y(0.5f), 0, H, 0x00000000, 0x99000000, Shader.TileMode.CLAMP));
        c.drawRect(0, Y(0.5f), W, H, p);
        p.setShader(null);
        int wht = 0xFFFFFFFF, red = mix(data.accent, 0xFFE8434C, 0.6f);
        tx(c, "Es ", 0.153f, 0.62f, 0.055f, bold, wht, Paint.Align.LEFT, 0);
        float ew = txW("Es ", 0.055f, bold, 0);
        tx(c, txFit(data.weekday, 0.055f, bold, 0, 0.8f - ew), 0.153f + ew, 0.62f, 0.055f, bold, red, Paint.Align.LEFT, 0);
        regF(0.12f, 0.58f, 0.9f, 0.63f, A_CAL);
        floor(X(0.153f), Y(0.62f) - txSize(0.055f) * 0.75f, X(0.6f));
        r.set(X(0.153f), Y(0.663f), X(0.29f), Y(0.684f));
        p.setColor(red);
        c.drawRoundRect(r, S(0.008f), S(0.008f), p);
        tx(c, hhmm(), 0.2215f, 0.679f, 0.03f, med, wht, Paint.Align.CENTER, 0);
        regF(0.14f, 0.655f, 0.3f, 0.69f, A_CLOCK);
        circF(c, 0.31f, 0.674f, 0.009f, wht);
        tx(c, data.monthName + ", " + data.day, 0.335f, 0.679f, 0.032f, med, wht, Paint.Align.LEFT, 0);
        st(0xFF5E5E5E, S(0.004f));
        c.drawLine(X(0.153f), Y(0.7f), X(0.514f), Y(0.7f), st);
        st(wht, S(0.004f));
        c.drawLine(X(0.153f), Y(0.7f), X(0.153f + 0.361f * progress()), Y(0.7f), st);
        String mt = txFit(musicTitle(), 0.026f, bold, 0, 0.3f);
        tx(c, mt, 0.153f, 0.721f, 0.026f, bold, wht, Paint.Align.LEFT, 0);
        float mw = txW(mt, 0.026f, bold, 0);
        tx(c, txFit(" · " + musicSub(), 0.026f, reg, 0, 0.6f - mw), 0.153f + mw, 0.721f, 0.026f, reg, red, Paint.Align.LEFT, 0);
        regF(0.12f, 0.705f, 0.74f, 0.73f, A_MUSIC);
        glyph(c, data.playing ? 2 : 1, X(0.787f), Y(0.716f), S(0.028f), wht);
        glyph(c, 3, X(0.896f), Y(0.716f), S(0.028f), wht);
        regF(0.74f, 0.7f, 0.84f, 0.735f, A_PLAY);
        regF(0.84f, 0.7f, 0.96f, 0.735f, A_NEXT);
        float[] ix = {0.197f, 0.36f, 0.525f, 0.689f, 0.852f};
        for (int i = 0; i < 5; i++) slotF(c, i, ix[i], 0.779f, 0.08f, TINTS[i]);
        float sy = Math.min(0.851f, (H - insetB) / H - 0.04f);
        p.setColor(red);
        c.drawRect(X(0.135f), Y(sy) - S(0.03f), X(0.142f), Y(sy) + S(0.025f), p);
        tx(c, "toca aquí para buscar...", 0.16f, sy + 0.005f, 0.03f, reg, wht, Paint.Align.LEFT, 0);
        regF(0.12f, sy - 0.02f, 0.72f, sy + 0.02f, A_SEARCH);
        tx(c, weatherShort(), 0.83f, sy + 0.005f, 0.028f, reg, wht, Paint.Align.CENTER, 0);
        r.set(X(0.875f), Y(sy) - S(0.024f), X(0.918f), Y(sy) + S(0.024f));
        p.setColor(0xFF3A4450);
        c.drawRoundRect(r, S(0.008f), S(0.008f), p);
        tx(c, "C", 0.8965f, sy + 0.005f, 0.026f, bold, wht, Paint.Align.CENTER, 0);
        regF(0.76f, sy - 0.02f, 0.94f, sy + 0.02f, A_WEATHER);
        for (int i = 5; i < 8; i++) slotF(c, i, 0.36f + (i - 5) * 0.165f, sy + 0.05f, 0.06f, al(wht, 0.8f));
    }

    // 19 · Tarjeta
    private void drawCardStack(Canvas c) {
        if (!Bg.draw(c, Bg.userOr("s19", "h19"), W, H)) c.drawColor(0xFF2E3338);
        int wht = 0xFFFFFFFF, ink = 0xFF111111, gray = 0xFF55595E, acc = data.accent;
        // barra superior
        p.setColor(wht);
        float bx = X(0.075f), by = Y(0.027f);
        path.reset();
        path.moveTo(bx - S(0.018f), by + S(0.01f));
        path.lineTo(bx + S(0.018f), by + S(0.01f));
        path.lineTo(bx + S(0.013f), by);
        path.lineTo(bx + S(0.013f), by - S(0.008f));
        path.quadTo(bx, by - S(0.026f), bx - S(0.013f), by - S(0.008f));
        path.lineTo(bx - S(0.013f), by);
        path.close();
        c.drawPath(path, p);
        tx(c, data.notifs == 0 ? "Sin notificaciones" : data.notifs == 1 ? "1 notificación" : data.notifs + " notificaciones", 0.13f, 0.033f, 0.036f, med, wht, Paint.Align.LEFT, 0);
        r.set(X(0.78f), Y(0.02f), X(0.86f), Y(0.02f) + S(0.03f));
        c.drawRoundRect(r, r.height() / 2, r.height() / 2, p);
        tx(c, data.batt + "%", 0.94f, 0.033f, 0.032f, bold, wht, Paint.Align.RIGHT, 0);
        regF(0.05f, 0.01f, 0.97f, 0.05f, A_BATT);
        // tarjeta oscura inferior
        r.set(X(0.105f), Y(0.49f), X(0.895f), Y(0.62f));
        p.setColor(0xFF1C2326);
        c.drawRect(r, p);
        // panel blanco de hora
        path.reset();
        RectF pr = new RectF(X(0.6f), Y(0.215f), X(0.895f), Y(0.49f));
        float rad = S(0.05f);
        path.moveTo(pr.left, pr.top);
        path.lineTo(pr.right - rad, pr.top);
        path.quadTo(pr.right, pr.top, pr.right, pr.top + rad);
        path.lineTo(pr.right, pr.bottom);
        path.lineTo(pr.left, pr.bottom);
        path.close();
        p.setColor(0xFFFBFBFB);
        c.drawPath(path, p);
        tx(c, hh(), 0.7475f, 0.277f, 0.11f, black, ink, Paint.Align.CENTER, 0);
        tx(c, mm(), 0.7475f, 0.332f, 0.11f, black, 0xFF5E6266, Paint.Align.CENTER, 0);
        regF(0.6f, 0.215f, 0.895f, 0.34f, A_CLOCK);
        st(ink, S(0.004f));
        c.drawCircle(X(0.7475f), Y(0.366f), S(0.01f), st);
        r.set(X(0.7475f) - S(0.02f), Y(0.372f), X(0.7475f) + S(0.02f), Y(0.372f) + S(0.03f));
        c.drawArc(r, 180, 180, false, st);
        String hi = "¡Hola" + fnOr(" ") + "!";
        tx(c, hi, 0.7475f, 0.4f, txShrink(hi, 0.033f, bold, 0, 0.27f), bold, ink, Paint.Align.CENTER, 0);
        regF(0.6f, 0.355f, 0.895f, 0.41f, A_NAME);
        r.set(X(0.7475f) - S(0.016f), Y(0.425f), X(0.7475f) + S(0.016f), Y(0.425f) + S(0.03f));
        c.drawRoundRect(r, S(0.004f), S(0.004f), st);
        tx(c, data.day + " " + data.monthName, 0.7475f, 0.463f, txShrink(data.day + " " + data.monthName, 0.033f, reg, 0, 0.27f), reg, ink, Paint.Align.CENTER, 0);
        regF(0.6f, 0.415f, 0.895f, 0.49f, A_CAL);
        floor(X(0.62f), Y(0.215f), X(0.88f));
        // clima
        weatherIcon(c, X(0.18f), Y(0.555f), S(0.08f), wht);
        tx(c, data.hasWeather ? String.valueOf(data.temp) : "--", 0.255f, 0.57f, 0.075f, black, wht, Paint.Align.LEFT, 0);
        float tw2 = txW(data.hasWeather ? String.valueOf(data.temp) : "--", 0.075f, black, 0);
        tx(c, "°C", 0.27f + tw2, 0.55f, 0.026f, bold, wht, Paint.Align.LEFT, 0);
        tx(c, txFit(data.hasWeather ? data.weatherDesc : "Clima", 0.032f, reg, 0, 0.55f - tw2), 0.27f + tw2, 0.573f, 0.032f, reg, wht, Paint.Align.LEFT, 0);
        regF(0.1f, 0.52f, 0.9f, 0.6f, A_WEATHER);
        // música
        path.reset();
        RectF mr = new RectF(X(0.105f), Y(0.6f), X(0.895f), Y(0.695f));
        path.moveTo(mr.left, mr.top);
        path.lineTo(mr.right, mr.top);
        path.lineTo(mr.right, mr.bottom - rad);
        path.quadTo(mr.right, mr.bottom, mr.right - rad, mr.bottom);
        path.lineTo(mr.left + rad, mr.bottom);
        path.quadTo(mr.left, mr.bottom, mr.left, mr.bottom - rad);
        path.close();
        p.setColor(0xFFF1F2F3);
        c.drawPath(path, p);
        art(c, X(0.2f), Y(0.648f), S(0.06f), acc, true);
        tx(c, txFit(musicTitle(), 0.032f, bold, 0, 0.36f), 0.32f, 0.636f, 0.032f, bold, ink, Paint.Align.LEFT, 0);
        tx(c, txFit(musicSub(), 0.03f, reg, 0, 0.36f), 0.32f, 0.662f, 0.03f, reg, gray, Paint.Align.LEFT, 0);
        circF(c, 0.73f, 0.645f, 0.027f, ink);
        glyph(c, data.playing ? 2 : 1, X(0.732f), Y(0.645f), S(0.02f), wht);
        glyph(c, 3, X(0.81f), Y(0.645f), S(0.03f), ink);
        regF(0.105f, 0.6f, 0.68f, 0.695f, A_MUSIC);
        regF(0.68f, 0.6f, 0.77f, 0.695f, A_PLAY);
        regF(0.77f, 0.6f, 0.895f, 0.695f, A_NEXT);
        // dock
        float dy = Math.min(0.815f, (H - insetB) / H - 0.06f);
        r.set(X(0.105f), Y(dy) - S(0.095f), X(0.895f), Y(dy) + S(0.095f));
        p.setColor(0x40FFFFFF);
        c.drawRoundRect(r, S(0.07f), S(0.07f), p);
        float[] dx = {0.2f, 0.355f, 0.51f, 0.66f, 0.81f};
        for (int i = 0; i < 5; i++) slotF(c, i, dx[i], dy, 0.075f, TINTS[i]);
    }

    // 20 · Hoja
    private void drawLeaf(Canvas c) {
        if (!Bg.draw(c, Bg.userOr("s20", "h20"), W, H)) c.drawColor(0xFFDADFDF);
        int ink = 0xFF161616, wht = 0xFFFFFFFF;
        glassBtn(c, 0.155f, 0.2f, 0.052f);
        st(wht, S(0.005f));
        c.drawCircle(X(0.155f), Y(0.2f), S(0.022f), st);
        c.drawLine(X(0.155f), Y(0.2f), X(0.155f), Y(0.2f) - S(0.014f), st);
        c.drawLine(X(0.155f), Y(0.2f), X(0.155f) + S(0.01f), Y(0.2f), st);
        glassBtn(c, 0.155f, 0.27f, 0.052f);
        cloud(c, X(0.155f), Y(0.27f), S(0.045f), wht, false);
        glassBtn(c, 0.155f, 0.335f, 0.052f);
        p.setColor(wht);
        path.reset();
        float bx = X(0.155f), by = Y(0.335f), q = S(0.022f);
        path.moveTo(bx + q * 0.2f, by - q);
        path.lineTo(bx - q * 0.5f, by + q * 0.1f);
        path.lineTo(bx, by + q * 0.1f);
        path.lineTo(bx - q * 0.2f, by + q);
        path.lineTo(bx + q * 0.5f, by - q * 0.1f);
        path.lineTo(bx, by - q * 0.1f);
        path.close();
        c.drawPath(path, p);
        String tm = hh() + ":" + mm() + (data.h24 ? "" : " " + data.ampm.toUpperCase());
        tx(c, tm, 0.27f, 0.21f, 0.042f, mono, ink, Paint.Align.LEFT, 0.45f);
        regF(0.08f, 0.17f, 0.95f, 0.23f, A_CLOCK);
        String wl = data.hasWeather ? data.temp + "°C " + data.weatherDesc.toLowerCase() : "toca para ver el clima";
        tx(c, wl, 0.27f, 0.28f, txShrink(wl, 0.034f, mono, 0.3f, 0.7f), mono, ink, Paint.Align.LEFT, 0.3f);
        regF(0.08f, 0.24f, 0.95f, 0.3f, A_WEATHER);
        tx(c, data.batt + "%", 0.27f, 0.345f, 0.034f, mono, ink, Paint.Align.LEFT, 0.3f);
        regF(0.08f, 0.31f, 0.6f, 0.36f, A_BATT);
        floor(X(0.27f), Y(0.21f) - txSize(0.042f) * 0.8f, X(0.8f));
        float bar = Math.min(0.935f, (H - insetB) / H - 0.025f);
        tx(c, data.weekdayShort.replace(".", "") + " " + data.monthShort.replace(".", "") + " " + data.day, 0.03f, bar - 0.058f, 0.032f, mono, wht, Paint.Align.LEFT, 0.55f);
        regF(0f, bar - 0.08f, 0.6f, bar - 0.045f, A_CAL);
        r.set(0, Y(bar) - S(0.045f), W, Y(bar) + S(0.045f));
        p.setColor(0xF0F4F4F4);
        c.drawRect(r, p);
        float[] ix = {0.07f, 0.33f, 0.66f, 0.92f};
        for (int i = 0; i < 4; i++) slotF(c, i, ix[i], bar, 0.06f, ink);
    }

    // 21 · Tulipán
    private void drawTulip(Canvas c) {
        if (!Bg.draw(c, Bg.userOr("s21", "h21"), W, H)) c.drawColor(0xFF202020);
        // con el tulipán rojo sobre cielo claro el texto va oscuro; con foto propia vuelve a blanco
        boolean mine = Bg.hasUser("s21");
        int wht = mine ? 0xFFF2F2F2 : 0xFF2B2D33, acc = mine ? data.accent : 0xFFD8323F;
        tx(c, "Bienvenido de nuevo", 0.11f, 0.141f, 0.03f, reg, wht, Paint.Align.LEFT, 0.2f);
        st(wht, S(0.004f));
        c.drawLine(X(0.12f), Y(0.165f), X(0.89f), Y(0.165f), st);
        c.drawCircle(X(0.12f), Y(0.165f), S(0.013f), st);
        String hd = ("Es " + data.weekday + ", " + data.day + " " + data.monthShort.replace(".", "")).toUpperCase();
        tx(c, hd, 0.11f, 0.2f, txShrink(hd, 0.042f, bold, 0.1f, 0.8f), bold, acc, Paint.Align.LEFT, 0.1f);
        regF(0.08f, 0.13f, 0.92f, 0.21f, A_CAL);
        floor(X(0.12f), Y(0.165f), X(0.88f));
        String w1 = data.hasWeather ? data.weatherDesc.toLowerCase() + " afuera, con temperatura" : "toca aquí para activar el clima";
        String w2 = data.hasWeather ? "de " + data.temp + "°C. Tienes " + data.notifs + (data.notifs == 1 ? " aviso" : " avisos") : "y ver la temperatura de hoy";
        tx(c, txFit(w1, 0.03f, reg, 0, 0.8f), 0.11f, 0.236f, 0.03f, reg, wht, Paint.Align.LEFT, 0);
        tx(c, txFit(w2, 0.03f, reg, 0, 0.8f), 0.11f, 0.252f, 0.03f, reg, wht, Paint.Align.LEFT, 0);
        tx(c, "pendientes y son las " + timeStr() + ".", 0.11f, 0.268f, 0.03f, reg, wht, Paint.Align.LEFT, 0);
        regF(0.08f, 0.22f, 0.92f, 0.28f, A_WEATHER);
        c.drawLine(X(0.12f), Y(0.31f), X(0.89f), Y(0.31f), st);
        c.drawCircle(X(0.12f), Y(0.31f), S(0.013f), st);
        tx(c, "Tu batería está al " + data.batt + " por ciento.", 0.11f, 0.355f, 0.03f, reg, wht, Paint.Align.LEFT, 0);
        tx(c, data.charging ? "Estado: cargando" : "Estado: descargando", 0.11f, 0.371f, 0.03f, reg, wht, Paint.Align.LEFT, 0);
        regF(0.08f, 0.33f, 0.92f, 0.38f, A_BATT);
        float bottom = (H - insetB) / H - 0.03f, sc = Math.min(1f, (bottom - 0.478f) / (0.88f - 0.478f));
        for (int i = 0; i < 7; i++) slotF(c, i, 0.125f, 0.478f + i * 0.067f * sc, 0.06f, 0xFFF2F2F2);
    }

    // 22 · Amarillo
    private void drawYellowSplit(Canvas c) {
        int ink = 0xFF1A1A1A, wht = 0xFFFFFFFF, yel = data.accent;
        c.drawColor(0xFF27282A);
        path.reset();
        path.moveTo(X(0.48f), 0);
        path.lineTo(X(0.6f), 0);
        path.lineTo(X(0.82f), H);
        path.lineTo(X(0.7f), H);
        path.close();
        p.setColor(0x10FFFFFF);
        c.drawPath(path, p);
        p.setColor(yel);
        c.drawRect(0, 0, X(0.46f), H, p);
        // textos girados
        c.save();
        c.rotate(-90, X(0.12f), Y(0.95f));
        String mo = data.monthName.toUpperCase();
        StringBuilder sp = new StringBuilder();
        for (int k = 0; k < mo.length(); k++) sp.append(mo.charAt(k)).append(k < mo.length() - 1 ? "  " : "");
        tp.setTypeface(condB);
        tp.setTextSize(txSize(0.048f));
        tp.setTextAlign(Paint.Align.LEFT);
        tp.setColor(ink);
        tp.setLetterSpacing(0);
        float w0 = tp.measureText(mo);
        tp.setLetterSpacing(Math.max(0, (Y(0.87f) - w0) / (mo.length() * tp.getTextSize())));
        dt(c, mo, X(0.12f), Y(0.95f), tp);
        c.restore();
        c.save();
        c.rotate(-90, X(0.36f), Y(0.83f));
        String big = data.weekday.toUpperCase() + "  " + data.day;
        tp.setTextSize(txSize(0.15f));
        tp.setLetterSpacing(0);
        float bw0 = tp.measureText(big);
        if (bw0 > Y(0.74f)) {
            tp.setTextSize(tp.getTextSize() * Y(0.74f) / bw0);
            bw0 = tp.measureText(big);
        }
        tp.setLetterSpacing(Math.max(0, (Y(0.74f) - bw0) / (big.length() * tp.getTextSize())));
        dt(c, big, X(0.36f), Y(0.83f), tp);

        c.restore();
        regF(0f, 0.05f, 0.46f, 0.97f, A_CAL);
        // hora
        tx(c, hh(), 0.74f, 0.21f, 0.27f, condB, wht, Paint.Align.CENTER, 0);
        tx(c, mm(), 0.74f, 0.33f, 0.27f, condB, wht, Paint.Align.CENTER, 0);
        p.setColor(wht);
        c.drawRect(X(0.57f), Y(0.362f), X(0.93f), Y(0.362f) + S(0.009f), p);
        regF(0.5f, 0.08f, 0.98f, 0.37f, A_CLOCK);
        floor(X(0.6f), Y(0.362f), X(0.92f));
        for (int i = 0; i < 4; i++) {
            float y = 0.56f + i * 0.075f;
            slotF(c, i, 0.73f, y, 0.08f, ink);
        }
        float ay = Math.min(0.937f, (H - insetB) / H - 0.03f);
        r.set(X(0.54f), Y(ay) - S(0.048f), X(0.93f), Y(ay) + S(0.048f));
        p.setColor(wht);
        c.drawRoundRect(r, r.height() / 2, r.height() / 2, p);
        tx(c, "Aplicaciones", 0.735f, ay + 0.007f, 0.042f, bold, ink, Paint.Align.CENTER, 0);
        regF(0.54f, ay - 0.025f, 0.93f, ay + 0.025f, A_APPS);
    }

    // 23 · Tulipanes
    private void drawTulipBouquet(Canvas c) {
        if (!Bg.draw(c, Bg.userOr("s23", "h23"), W, H)) c.drawColor(0xFF1F2123);
        int wht = 0xFFF4F4F4, soft = 0xFFB9BCC0, acc = data.accent;
        // luna
        float mx = X(0.145f), my = Y(0.088f), mr = S(0.065f);
        p.setColor(mix(acc, 0xFFA78BFA, 0.5f));
        path.reset();
        path.addCircle(mx, my, mr, Path.Direction.CW);
        c.save();
        c.clipPath(path);
        c.drawCircle(mx, my, mr, p);
        p.setColor(0xFF1E2123);
        c.drawCircle(mx + mr * 0.55f, my - mr * 0.45f, mr * 0.85f, p);
        c.restore();
        regF(0.05f, 0.04f, 0.3f, 0.14f, A_NAME);
        tx(c, data.weekdayShort.replace(".", "").toLowerCase() + ", " + data.day + " " + data.monthShort.replace(".", "") + " " + data.year, 0.08f, 0.19f, 0.038f, bold, wht, Paint.Align.LEFT, 0);
        tx(c, timeStr(), 0.08f, 0.211f, 0.03f, reg, soft, Paint.Align.LEFT, 0);
        regF(0.05f, 0.16f, 0.6f, 0.22f, A_CAL);
        floor(X(0.08f), Y(0.19f) - txSize(0.038f), X(0.45f));
        String wl = data.hasWeather ? data.weatherDesc + ", " + data.temp + "°C" : "Clima";
        float wls = txShrink(wl, 0.038f, bold, 0, 0.42f);
        tx(c, txFit(wl, wls, bold, 0, 0.42f), 0.08f, 0.267f, wls
, bold, wht, Paint.Align.LEFT, 0);
        tx(c, data.name, 0.08f, 0.29f, 0.03f, reg, soft, Paint.Align.LEFT, 0);
        regF(0.05f, 0.24f, 0.6f, 0.3f, A_WEATHER);
        tx(c, "Nivel de batería", 0.08f, 0.343f, 0.038f, bold, wht, Paint.Align.LEFT, 0);
        String bw = words(data.batt);
        tx(c, txFit(bw.substring(0, 1).toUpperCase() + bw.substring(1) + "%", 0.03f, reg, 0, 0.55f), 0.08f, 0.367f, 0.03f, reg, soft, Paint.Align.LEFT, 0);
        regF(0.05f, 0.32f, 0.6f, 0.375f, A_BATT);
        float sx = X(0.145f), sy = Y(0.462f), sr = S(0.065f);
        p.setAlpha(255);
        p.setShader(new LinearGradient(sx - sr, sy - sr, sx + sr, sy + sr, 0xFF2BC4B4, 0xFF2D8FD8, Shader.TileMode.CLAMP));
        c.drawCircle(sx, sy, sr, p);
        p.setShader(null);
        st(wht, S(0.006f));
        c.drawCircle(sx - S(0.004f), sy - S(0.004f), S(0.019f), st);
        c.drawLine(sx + S(0.01f), sy + S(0.01f), sx + S(0.022f), sy + S(0.022f), st);
        regF(0.07f, 0.43f, 0.22f, 0.495f, A_SEARCH);
        float bottom = (H - insetB) / H - 0.12f, sc = Math.min(1f, (bottom - 0.575f) / (0.82f - 0.575f));
        for (int i = 0; i < 8; i++) slotF(c, i, i % 2 == 0 ? 0.13f : 0.31f, 0.575f + (i / 2) * 0.081f * sc, 0.065f, wht);
        float ny = Math.min(0.93f, (H - insetB) / H - 0.045f);
        tx(c, data.name, 0.22f, ny, txShrink(data.name, 0.07f, serifB, 0, 0.4f), serifB, wht, Paint.Align.CENTER, 0);
        tx(c, "por Aura", 0.22f, ny + 0.035f, 0.048f, serifB, wht, Paint.Align.CENTER, 0);
        regF(0.03f, ny - 0.04f, 0.42f, ny + 0.04f, A_APPS);
    }

    // 24 · Hexágonos
    private void hexagon(Canvas c, float cx, float cy, float rad, int fill, int stroke) {
        path.reset();
        for (int i = 0; i < 6; i++) {
            double a = Math.toRadians(60 * i - 90);
            float px = cx + (float) Math.cos(a) * rad, py = cy + (float) Math.sin(a) * rad;
            if (i == 0) path.moveTo(px, py);
            else path.lineTo(px, py);
        }
        path.close();
        p.setShader(null);
        p.setColor(fill);
        c.drawPath(path, p);
        if (stroke != 0) {
            st.setColor(stroke);
            st.setStrokeWidth(dp(1.2f));
            c.drawPath(path, st);
        }
    }

    private void drawHex(Canvas c) {
        c.drawColor(0xFF000000);
        int wht = 0xFFF2F2F2, hexc = 0xFF1E1E1E, acc = data.accent;
        // barras de la derecha
        float[][] bars = {{0.57f, 0.01f, 0.83f}, {0.68f, 0.01f, 0.995f}, {0.8f, 0.04f, 0.83f}};
        for (float[] b : bars) {
            p.setAlpha(255);
            p.setShader(new LinearGradient(0, Y(b[1]), 0, Y(b[2]), new int[]{0xFF8A8A8A, 0xFF4A4A4A, 0xFF9A9A9A, 0xFF3A3A3A}, new float[]{0, 0.4f, 0.75f, 1}, Shader.TileMode.CLAMP));
            c.drawRect(X(b[0]), Y(b[1]), X(b[0] + 0.05f), Y(b[2]), p);
        }
        p.setShader(null);
        float ky = 0.15f + 0.7f * (1f - data.batt / 100f);
        p.setColor(0xFF3C3C3C);
        c.drawRoundRect(X(0.61f), Y(ky) - S(0.05f), X(0.71f), Y(ky) + S(0.05f), S(0.03f), S(0.03f), p);
        regF(0.55f, 0f, 0.87f, 1f, A_SOUND);
        // avatar
        hexF(c, 0.27f, 0.2f, 0.13f, 0xFF3A3A3A);
        hexF(c, 0.27f, 0.2f, 0.118f, acc);
        if (Bg.hasUser("s24")) {
            c.save();
            c.clipPath(path);
            float hr0 = S(0.118f);
            Bg.drawFocus(c, Bg.userOr("s24", null), new RectF(X(0.27f) - hr0, Y(0.2f) - hr0, X(0.27f) + hr0, Y(0.2f) + hr0), 0.5f, 0.4f);
            c.restore();
        } else tx(c, initialsOf(data.name), 0.27f, 0.212f, 0.075f, black, 0xFF1A1A1A, Paint.Align.CENTER, 0);
        regF(0.15f, 0.13f, 0.39f, 0.27f, A_NAME);
        floor(X(0.2f), Y(0.2f) - S(0.13f), X(0.34f));
        float hr = 0.098f;
        hexF(c, 0.165f, 0.315f, hr, hexc);
        tx(c, hh(), 0.165f, 0.307f, 0.042f, reg, wht, Paint.Align.CENTER, 0);
        tx(c, mm(), 0.165f, 0.333f, 0.042f, reg, wht, Paint.Align.CENTER, 0);
        regF(0.07f, 0.28f, 0.26f, 0.35f, A_CLOCK);
        hexF(c, 0.395f, 0.31f, hr, hexc);
        tx(c, data.weekdayShort.replace(".", "").toUpperCase(), 0.395f, 0.32f, 0.042f, reg, wht, Paint.Align.CENTER, 0);
        hexF(c, 0.28f, 0.4f, hr, hexc);
        tx(c, data.monthShort.replace(".", "").toUpperCase(), 0.28f, 0.41f, 0.042f, reg, wht, Paint.Align.CENTER, 0);
        regF(0.19f, 0.27f, 0.5f, 0.44f, A_CAL);
        hexF(c, 0.165f, 0.485f, hr, hexc);
        tx(c, weatherShort(), 0.165f, 0.495f, 0.042f, reg, wht, Paint.Align.CENTER, 0);
        regF(0.07f, 0.45f, 0.26f, 0.52f, A_WEATHER);
        hexF(c, 0.395f, 0.485f, hr, hexc);
        tx(c, data.batt + "%", 0.395f, 0.495f, 0.042f, reg, wht, Paint.Align.CENTER, 0);
        p.setColor(0xFF5BEA92);
        path.reset();
        path.moveTo(X(0.31f), Y(0.52f));
        path.lineTo(X(0.48f), Y(0.52f));
        path.lineTo(X(0.395f), Y(0.548f));
        path.close();
        c.drawPath(path, p);
        regF(0.3f, 0.45f, 0.5f, 0.55f, A_BATT);
        hexF(c, 0.28f, 0.57f, hr, hexc);
        st(wht, S(0.007f));
        c.drawCircle(X(0.275f), Y(0.567f), S(0.018f), st);
        c.drawLine(X(0.288f), Y(0.567f) + S(0.013f), X(0.3f), Y(0.567f) + S(0.025f), st);
        regF(0.19f, 0.54f, 0.37f, 0.6f, A_SEARCH);
        // racimo de accesos
        float bottom = (H - insetB) / H - 0.04f, sh = Math.min(0f, bottom - 0.855f);
        float[][] pos = {{0.28f, 0.71f}, {0.135f, 0.745f}, {0.425f, 0.745f}, {0.135f, 0.82f}, {0.425f, 0.82f}, {0.28f, 0.855f}};
        for (int i = 0; i < 6; i++) lineSlotF(c, i, pos[i][0], pos[i][1] + sh, 0.075f, wht);
        for (int a = 0; a < 2; a++)
            for (int b = 0; b < 2; b++) circF(c, 0.265f + a * 0.03f, 0.773f + sh + b * 0.014f, 0.008f, wht);
        regF(0.22f, 0.755f + sh, 0.34f, 0.805f + sh, A_APPS);
    }

    // 25 · Azul petróleo
    private void drawTeal(Canvas c) {
        p.setAlpha(255);
        p.setShader(new LinearGradient(0, 0, 0, H, new int[]{0xFF0C7D90, 0xFF0A6378, 0xFF053A4E}, new float[]{0, 0.5f, 1}, Shader.TileMode.CLAMP));
        c.drawRect(0, 0, W, H, p);
        p.setAlpha(255);
        p.setShader(new RadialGradient(X(0.6f), Y(0.3f), S(0.7f), new int[]{0x2EFFFFFF, 0x00FFFFFF}, null, Shader.TileMode.CLAMP));
        c.drawRect(0, 0, W, H, p);
        p.setShader(null);
        int wht = 0xFFFFFFFF, soft = 0xCCFFFFFF;
        tx(c, "¡Hola" + fnOr(" ") + "!... " + greeting(), 0.5f, 0.178f, 0.03f, reg, soft, Paint.Align.CENTER, 0);
        r.set(X(0.31f), Y(0.198f), X(0.69f), Y(0.242f));
        st(wht, S(0.006f));
        c.drawRoundRect(r, r.height() / 2, r.height() / 2, st);
        tx(c, "Buscar", 0.47f, 0.229f, 0.05f, bold, wht, Paint.Align.CENTER, 0);
        c.drawCircle(X(0.62f), Y(0.218f), S(0.014f), st);
        c.drawLine(X(0.63f), Y(0.218f) + S(0.01f), X(0.64f), Y(0.218f) + S(0.02f), st);
        regF(0.31f, 0.198f, 0.69f, 0.242f, A_SEARCH);
        tx(c, hhmm(), 0.5f, 0.3f, 0.11f, light, wht, Paint.Align.CENTER, 0);
        regF(0.25f, 0.25f, 0.75f, 0.31f, A_CLOCK);
        floor(X(0.32f), Y(0.198f), X(0.68f));
        tx(c, data.monthShort.replace(".", "") + " " + data.day + ", " + data.weekday, 0.5f, 0.332f, 0.036f, reg, wht, Paint.Align.CENTER, 0);
        tx(c, data.hasWeather ? data.weatherDesc : "Clima", 0.5f, 0.353f, 0.028f, reg, soft, Paint.Align.CENTER, 0);
        weatherIcon(c, X(0.5f), Y(0.378f), S(0.06f), wht);
        regF(0.25f, 0.315f, 0.75f, 0.39f, A_WEATHER);
        // batería rayada
        float bl = 0.27f, br2 = 0.73f, by = 0.413f;
        st(0x66FFFFFF, S(0.003f));
        for (float x = bl; x < br2; x += 0.012f) c.drawLine(X(x), Y(by) + S(0.008f), X(x + 0.008f), Y(by) - S(0.008f), st);
        st(wht, S(0.003f));
        for (float x = bl; x < bl + (br2 - bl) * data.batt / 100f; x += 0.012f) c.drawLine(X(x), Y(by) + S(0.008f), X(x + 0.008f), Y(by) - S(0.008f), st);
        p.setColor(wht);
        c.drawRoundRect(X(0.27f), Y(0.428f) - S(0.01f), X(0.3f), Y(0.428f) + S(0.01f), S(0.004f), S(0.004f), p);
        tx(c, data.batt + "%", 0.315f, 0.433f, 0.026f, reg, wht, Paint.Align.LEFT, 0);
        tx(c, data.charging ? "Cargando" : "Descargando", 0.73f, 0.433f, 0.026f, reg, wht, Paint.Align.RIGHT, 0);
        regF(0.25f, 0.4f, 0.75f, 0.44f, A_BATT);
        // accesos
        float[] x1 = {0.3f, 0.43f, 0.57f, 0.7f}, x2 = {0.37f, 0.5f, 0.63f};
        for (int i = 0; i < 4; i++) slotF(c, i, x1[i], 0.505f, 0.085f, wht);
        for (int i = 0; i < 3; i++) slotF(c, 4 + i, x2[i], 0.595f, 0.085f, wht);
        // música
        tx(c, txFit(musicTitle(), 0.032f, reg, 0, 0.45f), 0.25f, 0.69f, 0.032f, reg, wht, Paint.Align.LEFT, 0);
        tx(c, txFit(musicSub(), 0.024f, reg, 0, 0.45f), 0.25f, 0.706f, 0.024f, reg, soft, Paint.Align.LEFT, 0);
        st(0x66FFFFFF, S(0.003f));
        for (float x = 0.25f; x < 0.53f; x += 0.012f) c.drawLine(X(x), Y(0.718f) + S(0.007f), X(x + 0.008f), Y(0.718f) - S(0.007f), st);
        st(wht, S(0.003f));
        for (float x = 0.25f; x < 0.25f + 0.28f * progress(); x += 0.012f) c.drawLine(X(x), Y(0.718f) + S(0.007f), X(x + 0.008f), Y(0.718f) - S(0.007f), st);
        long cur = data.dur > 0 ? (long) (data.dur * progress()) : 0;
        tx(c, mmss(cur) + " / " + mmss(data.dur), 0.77f, 0.716f, 0.024f, reg, wht, Paint.Align.CENTER, 0);
        glyph(c, data.playing ? 2 : 1, X(0.27f), Y(0.74f), S(0.028f), wht);
        st(wht, S(0.005f));
        c.drawLine(X(0.62f), Y(0.74f), X(0.635f), Y(0.74f) - S(0.015f), st);
        c.drawLine(X(0.62f), Y(0.74f), X(0.635f), Y(0.74f) + S(0.015f), st);
        c.drawLine(X(0.775f), Y(0.74f), X(0.76f), Y(0.74f) - S(0.015f), st);
        c.drawLine(X(0.775f), Y(0.74f), X(0.76f), Y(0.74f) + S(0.015f), st);
        regF(0.2f, 0.67f, 0.55f, 0.71f, A_MUSIC);
        regF(0.2f, 0.725f, 0.35f, 0.76f, A_PLAY);
        regF(0.55f, 0.725f, 0.69f, 0.76f, A_PREV);
        regF(0.69f, 0.725f, 0.85f, 0.76f, A_NEXT);
        float dy = Math.min(0.83f, (H - insetB) / H - 0.04f);
        float[] dx = {0.32f, 0.45f, 0.58f, 0.71f};
        slotF(c, 7, dx[0], dy, 0.065f, wht);
        for (int a = 0; a < 3; a++)
            for (int b = 0; b < 3; b++) circF(c, dx[1] - 0.02f + a * 0.02f, dy - 0.009f + b * 0.009f, 0.0055f, wht);
        regF(dx[1] - 0.06f, dy - 0.025f, dx[1] + 0.06f, dy + 0.025f, A_APPS);
        st(wht, S(0.005f));
        c.drawCircle(X(dx[2]), Y(dy), S(0.022f), st);
        c.drawLine(X(dx[2]) - S(0.022f), Y(dy), X(dx[2]) + S(0.022f), Y(dy), st);
        c.drawOval(new RectF(X(dx[2]) - S(0.01f), Y(dy) - S(0.022f), X(dx[2]) + S(0.01f), Y(dy) + S(0.022f)), st);
        regF(dx[2] - 0.06f, dy - 0.025f, dx[2] + 0.06f, dy + 0.025f, A_WIFI);
        c.drawCircle(X(dx[3]), Y(dy), S(0.018f), st);
        for (int a = 0; a < 8; a++) {
            double an = Math.PI * a / 4;
            c.drawLine(X(dx[3]) + (float) Math.cos(an) * S(0.025f), Y(dy) + (float) Math.sin(an) * S(0.025f), X(dx[3]) + (float) Math.cos(an) * S(0.033f), Y(dy) + (float) Math.sin(an) * S(0.033f), st);
        }
        regF(dx[3] - 0.06f, dy - 0.025f, dx[3] + 0.06f, dy + 0.025f, A_SETTINGS);
    }

    private void drawTealBody(Canvas c) {
        float cx = W / 2f, y = H * 0.17f;
        t(c, "¡Hola" + fnOr(", ") + "! " + greeting(), cx, y, 8.5f, reg, 0xFFFFFFFF, Paint.Align.CENTER, 0);
        rrS(c, cx - dp(46), y + dp(10), cx + dp(46), y + dp(32), dp(11), 0xFFFFFFFF, dp(1.4f));
        t(c, "Google", cx - dp(8), y + dp(26), 11, bold, 0xFFFFFFFF, Paint.Align.CENTER, 0);
        st.setStrokeWidth(dp(1.3f));
        c.drawCircle(cx + dp(30), y + dp(20), dp(4), st);
        c.drawLine(cx + dp(33), y + dp(23), cx + dp(36), y + dp(26), st);
        reg(cx - dp(50), y + dp(8), cx + dp(50), y + dp(34), A_SEARCH);
        t(c, hhmm(), cx, y + dp(64), 26, med, 0xFFFFFFFF, Paint.Align.CENTER, 0.02f);
        t(c, data.monthName.substring(0, Math.min(3, data.monthName.length())) + " " + data.day + ", " + data.weekday, cx, y + dp(80), 9, reg, 0xFFFFFFFF, Paint.Align.CENTER, 0);
        t(c, data.hasWeather ? data.weatherDesc : "Clima", cx, y + dp(96), 7, reg, 0xFFDDEEEE, Paint.Align.CENTER, 0);
        weatherIcon(c, cx, y + dp(114), dp(16), 0xFFFFFFFF);
        reg(cx - dp(80), y + dp(40), cx + dp(80), y + dp(124), A_CLOCK);
        float by = y + dp(148), b0 = W * 0.23f, b1 = W * 0.77f;
        floor(b0, by - dp(16), b1);
        for (float bx = b0; bx < b1; bx += dp(2.2f)) {
            boolean on = (bx - b0) / (b1 - b0) <= data.batt / 100f;
            p.setColor(on ? 0xFFFFFFFF : 0x44FFFFFF);
            c.drawRect(bx, by, bx + dp(1.2f), by + dp(6), p);
        }
        t(c, data.batt + "%", b0, by + dp(18), 7, reg, 0xFFFFFFFF, Paint.Align.LEFT, 0);
        t(c, data.charging ? "Cargando" : "Descargando", b1, by - dp(3), 7, reg, 0xFFFFFFFF, Paint.Align.RIGHT, 0);
        reg(b0, by - dp(12), b1, by + dp(22), A_BATT);
        float iy = by + dp(60);
        for (int i = 0; i < 7; i++) {
            float ix = i < 4 ? W * (0.29f + i * 0.14f) : W * (0.36f + (i - 4) * 0.14f), cy = iy + (i < 4 ? 0 : dp(48));
            icon(c, i, ix, cy, dp(20), 0xFFFFFFFF);
            slotReg(i, ix, cy, dp(18));
        }
        float my = iy + dp(110), m0 = W * 0.26f, m1 = W * 0.74f;
        t(c, ell(data.title != null ? data.title : "Nada sonando", 8.5f, reg, m1 - m0 - dp(40)), m0, my, 8.5f, reg, 0xFFFFFFFF, Paint.Align.LEFT, 0);
        t(c, ell(musicSub(), 7, reg, m1 - m0 - dp(70)), m0, my + dp(15), 7, reg, 0xFFDDEEEE, Paint.Align.LEFT, 0);
        t(c, mmss(data.dur > 0 ? (long) (data.dur * progress()) : 0) + " / " + mmss(data.dur), m1, my + dp(15), 6.5f, reg, 0xFFFFFFFF, Paint.Align.RIGHT, 0);
        reg(m0, my - dp(12), m1, my + dp(18), A_MUSIC);
        for (float bx = m0; bx < m1 - dp(70); bx += dp(2.2f)) {
            boolean on = (bx - m0) / (m1 - dp(70) - m0) <= progress();
            p.setColor(on ? 0xFFFFFFFF : 0x44FFFFFF);
            c.drawRect(bx, my + dp(22), bx + dp(1.2f), my + dp(27), p);
        }
        float cy = my + dp(46);
        glyph(c, data.playing ? 2 : 1, m0 + dp(4), cy, dp(8), 0xFFFFFFFF);
        st.setColor(0xFFFFFFFF);
        st.setStrokeWidth(dp(1.4f));
        c.drawLine(m1 - dp(46), cy - dp(4), m1 - dp(50), cy, st);
        c.drawLine(m1 - dp(46), cy + dp(4), m1 - dp(50), cy, st);
        c.drawLine(m1 - dp(4), cy - dp(4), m1, cy, st);
        c.drawLine(m1 - dp(4), cy + dp(4), m1, cy, st);
        reg(m0 - dp(8), cy - dp(14), m0 + dp(20), cy + dp(14), A_PLAY);
        reg(m1 - dp(60), cy - dp(14), m1 - dp(30), cy + dp(14), A_PREV);
        reg(m1 - dp(20), cy - dp(14), m1 + dp(8), cy + dp(14), A_NEXT);
        float dy = Math.min(cy + dp(52), zy + (H - insetB - dp(30) - zy) / zs);
        int[] sl = {7, 6, 5, 4};
        for (int i = 0; i < 4; i++) {
            float ix = W * (0.29f + i * 0.14f);
            icon(c, i == 3 ? 4 : sl[i], ix, dy, dp(16), 0xFFFFFFFF);
            slotReg(i == 3 ? 4 : sl[i], ix, dy, dp(16));
        }
    }

    // 26 · Sí puedes
    private void drawYouCan(Canvas c) {
        c.drawColor(0xFF7B7B7B);
        int wht = 0xFFFFFFFF, red = mix(data.accent, 0xFFE53935, 0.5f), dim = 0xFF5A5A5A;
        p.setColor(0xFF3A3A3A);
        path.reset();
        path.moveTo(0, Y(0.47f));
        path.cubicTo(X(0.3f), Y(0.43f), X(0.55f), Y(0.36f), W, Y(0.36f));
        path.lineTo(W, H);
        path.lineTo(0, H);
        path.close();
        c.drawPath(path, p);
        p.setColor(0xFF070707);
        path.reset();
        path.moveTo(0, Y(0.5f));
        path.cubicTo(X(0.25f), Y(0.4f), X(0.55f), Y(0.335f), X(0.75f), Y(0.335f));
        path.cubicTo(X(0.88f), Y(0.335f), X(0.95f), Y(0.36f), W, Y(0.37f));
        path.lineTo(W, H);
        path.lineTo(0, H);
        path.close();
        c.drawPath(path, p);
        floor(X(0.55f), Y(0.337f), X(0.85f));
        // frase
        float fs = 0.2f;
        tx(c, "SÍ", 0.1f, 0.545f, fs, black, wht, Paint.Align.LEFT, -0.02f);
        float w1 = txW("SÍ", fs, black, -0.02f);
        tx(c, "NO", 0.1f + w1 + 0.03f, 0.545f, fs, black, dim, Paint.Align.LEFT, -0.02f);
        float w2 = txW("NO", fs, black, -0.02f);
        p.setColor(red);
        c.drawRect(X(0.1f + w1 + 0.02f), Y(0.52f), X(0.1f + w1 + 0.05f + w2), Y(0.52f) + S(0.018f), p);
        float ps = txShrink("PUEDES", 0.2f, black, -0.02f, 0.82f);
        tx(c, "PUEDES", 0.1f, 0.655f, ps, black, wht, Paint.Align.LEFT, -0.02f);
        regF(0.05f, 0.47f, 0.95f, 0.665f, A_CLOCK);
        String d1 = ("Hoy es " + data.weekday).toUpperCase(), d2 = (data.monthShort.replace(".", "") + "." + data.day + ", " + data.year).toUpperCase() + "   " + timeStr();
        c.save();
        c.skew(-0.2f, 0);
        tx(c, d1, 0.1f + 0.2f * 0.715f * H / W, 0.715f, 0.034f, bold, wht, Paint.Align.LEFT, 0.15f);
        tx(c, d2, 0.1f + 0.2f * 0.735f * H / W, 0.735f, 0.034f, bold, wht, Paint.Align.LEFT, 0.15f);
        c.restore();
        regF(0.05f, 0.69f, 0.9f, 0.745f, A_CAL);
        int[] cols = {0xFFF28B8B, 0xFFF5D48B, 0xFFF0A07A, 0xFF8FC8F5, 0xFF8FE0B0, 0xFFF28B9B, 0xFFA99BF0, 0xFF8FE0B0};
        float bottom = (H - insetB) / H - 0.04f, y2 = Math.min(0.935f, bottom), y1 = y2 - 0.09f;
        float[] xs = {0.23f, 0.4f, 0.565f, 0.73f};
        for (int i = 0; i < 8; i++) {
            float fx = xs[i % 4], fy = i < 4 ? y1 : y2;
            circF(c, fx, fy, 0.052f, cols[i]);
            slotF(c, i, fx, fy, 0.064f, 0xFF262626);
        }
    }

    private Paint st(int col, float w) {
        st.setColor(col);
        st.setStrokeWidth(w);
        return st;
    }

    // 27 · Molinos
    private void drawWindmills(Canvas c) {
        int yel = data.accent, wht = 0xFFF2F2F2;
        c.drawColor(yel);
        float t = (System.currentTimeMillis() % 12000L) / 12000f * 360f;
        float[] mx = {0.1f, 0.31f, 0.51f, 0.73f};
        for (int k = 0; k < 4; k++) windmill(c, mx[k], 0.435f, 0.56f, 0.095f, t + k * 37);
        p.setColor(0xFF000000);
        path.reset();
        path.moveTo(0, Y(0.558f));
        path.quadTo(X(0.5f), Y(0.548f), W, Y(0.56f));
        path.lineTo(W, H);
        path.lineTo(0, H);
        path.close();
        c.drawPath(path, p);
        floor(X(0.15f), Y(0.553f), X(0.85f));
        String wd = data.weekday;
        float ws = txShrink(wd, 0.085f, thin, 0.35f, 0.84f);
        tx(c, wd, 0.08f, 0.65f, ws, thin, wht, Paint.Align.LEFT, 0.35f);
        regF(0.05f, 0.6f, 0.95f, 0.66f, A_CAL);
        st(wht, S(0.004f));
        for (int k = 0; k < 3; k++) {
            float y = Y(0.678f) + k * S(0.01f);
            path.reset();
            path.moveTo(X(0.17f), y);
            path.quadTo(X(0.19f), y - S(0.008f), X(0.21f), y);
            path.quadTo(X(0.23f), y + S(0.008f), X(0.25f), y);
            c.drawPath(path, st);
        }
        String wl = (data.hasWeather ? data.temp + "°C " + data.weatherDesc.toUpperCase() : "CLIMA") + " " + timeStr() + " | " + data.monthShort.replace(".", "") + " " + data.day;
        tx(c, wl, 0.27f, 0.688f, txShrink(wl, 0.03f, reg, 0, 0.68f), reg, wht, Paint.Align.LEFT, 0);
        regF(0.1f, 0.665f, 0.95f, 0.7f, A_WEATHER);
        float bottom = (H - insetB) / H - 0.05f, y2 = Math.min(0.795f, bottom), y1 = y2 - 0.055f;
        float[] xs = {0.1f, 0.26f, 0.41f, 0.57f, 0.72f};
        for (int i = 0; i < 10; i++) {
            float fx = xs[i % 5], fy = i < 5 ? y1 : y2;
            if (i < 8) slotF(c, i, fx, fy, 0.07f, wht);
            else if (i == 8) {
                for (int a = 0; a < 3; a++)
                    for (int b = 0; b < 3; b++) circF(c, fx - 0.022f + a * 0.022f, fy - 0.01f + b * 0.01f, 0.006f, wht);
                regF(fx - 0.06f, fy - 0.025f, fx + 0.06f, fy + 0.025f, A_APPS);
            } else {
                st(wht, S(0.006f));
                c.drawCircle(X(fx), Y(fy), S(0.018f), st);
                for (int a = 0; a < 8; a++) {
                    double an = Math.PI * a / 4;
                    c.drawLine(X(fx) + (float) Math.cos(an) * S(0.025f), Y(fy) + (float) Math.sin(an) * S(0.025f), X(fx) + (float) Math.cos(an) * S(0.033f), Y(fy) + (float) Math.sin(an) * S(0.033f), st);
                }
                regF(fx - 0.06f, fy - 0.025f, fx + 0.06f, fy + 0.025f, A_SETTINGS);
            }
        }
        if (!covered && isShown() && hasWindowFocus()) Frames.later(this, 100);
    }

    // 28 · Nothing (puntos y conmutadores)
    private void dotDigit(Canvas c, char ch, float x, float y, float cell, int col) {
        String[] g;
        switch (ch) {
            case '0': g = new String[]{"111", "101", "101", "101", "111"}; break;
            case '1': g = new String[]{"010", "110", "010", "010", "111"}; break;
            case '2': g = new String[]{"111", "001", "111", "100", "111"}; break;
            case '3': g = new String[]{"111", "001", "111", "001", "111"}; break;
            case '4': g = new String[]{"101", "101", "111", "001", "001"}; break;
            case '5': g = new String[]{"111", "100", "111", "001", "111"}; break;
            case '6': g = new String[]{"111", "100", "111", "101", "111"}; break;
            case '7': g = new String[]{"111", "001", "010", "010", "010"}; break;
            case '8': g = new String[]{"111", "101", "111", "101", "111"}; break;
            default: g = new String[]{"111", "101", "111", "001", "111"};
        }
        p.setColor(col);
        for (int ry = 0; ry < 5; ry++)
            for (int rx = 0; rx < 3; rx++)
                if (g[ry].charAt(rx) == '1')
                    for (int sy = 0; sy < 2; sy++)
                        for (int sx = 0; sx < 2; sx++)
                            c.drawRect(x + (rx * 2 + sx) * cell, y + (ry * 2 + sy) * cell, x + (rx * 2 + sx) * cell + cell * 0.72f, y + (ry * 2 + sy) * cell + cell * 0.72f, p);
    }

    // ───────── carátulas calcadas de la referencia: posiciones en fracción de la pantalla ─────────
    private float X(float f) {
        return f * W;
    }

    private float Y(float f) {
        return f * H;
    }

    private float S(float f) {
        return f * W;
    }

    private float minSp = 10.5f;

    private float txSize(float fsz) {
        return Math.max(fsz * W, d * minSp);
    }

    /** Texto con tamaño en fracción del ancho (nunca menor de 10.5 sp). */
    private void tx(Canvas c, String s, float fx, float fy, float fsz, Typeface tf, int col, Paint.Align al, float sp) {
        if (s == null) return;
        tp.setStyle(Paint.Style.FILL);
        tp.setTypeface(tf);
        tp.setTextSize(txSize(fsz));
        tp.setColor(col);
        tp.setTextAlign(al);
        tp.setLetterSpacing(sp);
        dt(c, s, fx * W, fy * H, tp);
    }

    private float txW(String s, float fsz, Typeface tf, float sp) {
        tp.setTypeface(tf);
        tp.setTextSize(txSize(fsz));
        tp.setLetterSpacing(sp);
        return s == null ? 0 : tp.measureText(s) / W;
    }

    /** Recorta con "…" para que quepa en maxF (fracción del ancho). */
    private String txFit(String s, float fsz, Typeface tf, float sp, float maxF) {
        if (s == null) return "";
        if (txW(s, fsz, tf, sp) <= maxF) return s;
        int k = s.length();
        while (k > 1 && txW(s.substring(0, k) + "…", fsz, tf, sp) > maxF) k--;
        return s.substring(0, k).trim() + "…";
    }

    /** Achica el tamaño hasta que quepa. */
    private float txShrink(String s, float fsz, Typeface tf, float sp, float maxF) {
        while (fsz * W > d * minSp && txW(s, fsz, tf, sp) > maxF) fsz *= 0.95f;
        return fsz;
    }

    private void regF(float l, float t, float rr2, float b, int a) {
        reg(l * W, t * H, rr2 * W, b * H, a);
    }

    private void circF(Canvas c, float fx, float fy, float fr, int col) {
        p.setColor(col);
        c.drawCircle(fx * W, fy * H, fr * W, p);
    }

    private void slotF(Canvas c, int i, float fx, float fy, float fsize, int col) {
        icon(c, i, fx * W, fy * H, fsize * W, col);
        slotReg(i, fx * W, fy * H, Math.max(fsize * W * 0.8f, d * 22));
    }

    /** Fuente de puntos 5×7 (dígitos y unos signos). */
    static final String DOT_CH = "0123456789%°:.-/";
    static final int[][] DOT5 = {
            {14, 17, 19, 21, 25, 17, 14}, {4, 12, 4, 4, 4, 4, 14}, {14, 17, 1, 2, 4, 8, 31}, {31, 2, 4, 2, 1, 17, 14},
            {2, 6, 10, 18, 31, 2, 2}, {31, 16, 30, 1, 1, 17, 14}, {6, 8, 16, 30, 17, 17, 14}, {31, 1, 2, 4, 8, 8, 8},
            {14, 17, 17, 14, 17, 17, 14}, {14, 17, 17, 15, 1, 2, 12}, {25, 26, 2, 4, 8, 11, 19}, {12, 18, 18, 12, 0, 0, 0},
            {0, 4, 4, 0, 4, 4, 0}, {0, 0, 0, 0, 0, 12, 12}, {0, 0, 0, 31, 0, 0, 0}, {1, 1, 2, 4, 8, 16, 16}};

    /** Dibuja texto en puntos; (x,y) = esquina superior izquierda en px. Devuelve el ancho. */
    private float dots(Canvas c, String s, float x, float y, float pitch, int col, boolean round) {
        p.setColor(col);
        float cx = x, dsz = pitch * 0.74f;
        for (int k = 0; k < s.length(); k++) {
            int idx = DOT_CH.indexOf(s.charAt(k));
            if (idx < 0) {
                cx += pitch * 4;
                continue;
            }
            int[] g = DOT5[idx];
            for (int ry = 0; ry < 7; ry++)
                for (int rx = 0; rx < 5; rx++)
                    if ((g[ry] >> (4 - rx) & 1) == 1) {
                        float px = cx + rx * pitch, py = y + ry * pitch;
                        if (round) c.drawCircle(px + dsz / 2, py + dsz / 2, dsz / 2, p);
                        else c.drawRoundRect(px, py, px + dsz, py + dsz, dsz * 0.18f, dsz * 0.18f, p);
                    }
            cx += pitch * 6;
        }
        return cx - x - pitch;
    }

    private float dotsW(String s, float pitch) {
        float w = 0;
        for (int k = 0; k < s.length(); k++) w += DOT_CH.indexOf(s.charAt(k)) < 0 ? pitch * 4 : pitch * 6;
        return w - pitch;
    }

    // glifos rellenos sencillos (estilo de las referencias)
    private void gSpeaker(Canvas c, float cx, float cy, float s, int col) {
        p.setColor(col);
        path.reset();
        path.moveTo(cx - s * 0.45f, cy - s * 0.16f);
        path.lineTo(cx - s * 0.2f, cy - s * 0.16f);
        path.lineTo(cx + s * 0.05f, cy - s * 0.4f);
        path.lineTo(cx + s * 0.05f, cy + s * 0.4f);
        path.lineTo(cx - s * 0.2f, cy + s * 0.16f);
        path.lineTo(cx - s * 0.45f, cy + s * 0.16f);
        path.close();
        c.drawPath(path, p);
        st(col, s * 0.08f);
        r.set(cx - s * 0.1f, cy - s * 0.22f, cx + s * 0.32f, cy + s * 0.22f);
        c.drawArc(r, -55, 110, false, st);
        r.set(cx - s * 0.2f, cy - s * 0.4f, cx + s * 0.5f, cy + s * 0.4f);
        c.drawArc(r, -55, 110, false, st);
    }

    private void gPlane(Canvas c, float cx, float cy, float s, int col) {
        p.setColor(col);
        path.reset();
        path.moveTo(cx, cy - s * 0.5f);
        path.quadTo(cx + s * 0.08f, cy - s * 0.45f, cx + s * 0.07f, cy - s * 0.2f);
        path.lineTo(cx + s * 0.5f, cy + s * 0.08f);
        path.lineTo(cx + s * 0.5f, cy + s * 0.18f);
        path.lineTo(cx + s * 0.07f, cy + s * 0.04f);
        path.lineTo(cx + s * 0.06f, cy + s * 0.32f);
        path.lineTo(cx + s * 0.2f, cy + s * 0.44f);
        path.lineTo(cx + s * 0.2f, cy + s * 0.5f);
        path.lineTo(cx, cy + s * 0.45f);
        path.lineTo(cx - s * 0.2f, cy + s * 0.5f);
        path.lineTo(cx - s * 0.2f, cy + s * 0.44f);
        path.lineTo(cx - s * 0.06f, cy + s * 0.32f);
        path.lineTo(cx - s * 0.07f, cy + s * 0.04f);
        path.lineTo(cx - s * 0.5f, cy + s * 0.18f);
        path.lineTo(cx - s * 0.5f, cy + s * 0.08f);
        path.lineTo(cx - s * 0.07f, cy - s * 0.2f);
        path.quadTo(cx - s * 0.08f, cy - s * 0.45f, cx, cy - s * 0.5f);
        path.close();
        c.drawPath(path, p);
    }

    private void gWifiWedge(Canvas c, float cx, float cy, float s, int col) {
        st(col, s * 0.11f);
        path.reset();
        path.moveTo(cx - s * 0.5f, cy - s * 0.22f);
        path.quadTo(cx, cy - s * 0.48f, cx + s * 0.5f, cy - s * 0.22f);
        path.lineTo(cx, cy + s * 0.32f);
        path.close();
        c.drawPath(path, st);
    }

    private void gBt(Canvas c, float cx, float cy, float s, int col) {
        st(col, s * 0.1f);
        path.reset();
        path.moveTo(cx - s * 0.25f, cy - s * 0.22f);
        path.lineTo(cx + s * 0.25f, cy + s * 0.2f);
        path.lineTo(cx, cy + s * 0.42f);
        path.lineTo(cx, cy - s * 0.42f);
        path.lineTo(cx + s * 0.25f, cy - s * 0.2f);
        path.lineTo(cx - s * 0.25f, cy + s * 0.22f);
        c.drawPath(path, st);
    }

    private void gArrowsUD(Canvas c, float cx, float cy, float s, int col) {
        st(col, s * 0.1f);
        float a = cx - s * 0.16f, b = cx + s * 0.16f;
        c.drawLine(a, cy + s * 0.38f, a, cy - s * 0.38f, st);
        c.drawLine(a, cy - s * 0.38f, a - s * 0.14f, cy - s * 0.22f, st);
        c.drawLine(b, cy - s * 0.38f, b, cy + s * 0.38f, st);
        c.drawLine(b, cy + s * 0.38f, b + s * 0.14f, cy + s * 0.22f, st);
    }

    private void gUmbrella(Canvas c, float cx, float cy, float s, int col) {
        p.setColor(col);
        path.reset();
        path.moveTo(cx - s * 0.5f, cy);
        path.quadTo(cx - s * 0.48f, cy - s * 0.5f, cx, cy - s * 0.5f);
        path.quadTo(cx + s * 0.48f, cy - s * 0.5f, cx + s * 0.5f, cy);
        path.quadTo(cx + s * 0.33f, cy - s * 0.1f, cx + s * 0.17f, cy);
        path.quadTo(cx, cy - s * 0.1f, cx - s * 0.17f, cy);
        path.quadTo(cx - s * 0.33f, cy - s * 0.1f, cx - s * 0.5f, cy);
        path.close();
        c.drawPath(path, p);
        st(col, s * 0.08f);
        c.drawLine(cx, cy - s * 0.05f, cx, cy + s * 0.38f, st);
        r.set(cx - s * 0.18f, cy + s * 0.26f, cx, cy + s * 0.48f);
        c.drawArc(r, 0, 180, false, st);
    }

    /** Ícono de clima relleno: paraguas si llueve o está nublado, sol si no. */
    private void gWeather(Canvas c, float cx, float cy, float s, int col) {
        String w = data.weatherDesc == null ? "" : data.weatherDesc.toLowerCase();
        if (!data.hasWeather || w.contains("lluv") || w.contains("torm") || w.contains("nub") || w.contains("llov"))
            gUmbrella(c, cx, cy, s, col);
        else sun(c, cx, cy, s * 0.7f, col);
    }

    private String dateEs() {
        return data.weekday + ", " + data.day + " " + data.monthName;
    }

    // 28 · Nothing: fondo del paraguas de la referencia, conmutadores redondos y reloj de puntos
    private void drawNothing(Canvas c) {
        if (!Bg.draw(c, Bg.userOr("s28", "h28"), W, H)) {
            p.setAlpha(255);
            p.setShader(new RadialGradient(W * 0.45f, H * 0.45f, H * 0.6f, new int[]{0xFF5F6265, 0xFF3E4144, 0xFF2A2C2E}, new float[]{0, 0.5f, 1}, Shader.TileMode.CLAMP));
            c.drawRect(0, 0, W, H, p);
            p.setShader(null);
        }
        int white = 0xFFFFFFFF, chip = 0xFFE6E6E6, ink = 0xFF111111, red = 0xFFE5332A;
        // reloj de puntos
        float pitch = S(0.025f);
        String h = hh(), m = mm();
        dots(c, h.substring(0, 1), X(0.071f), Y(0.1008f), pitch, white, false);
        dots(c, h.substring(1, 2), X(0.2415f), Y(0.1008f), pitch, white, false);
        dots(c, m.substring(0, 1), X(0.071f), Y(0.215f), pitch, white, false);
        dots(c, m.substring(1, 2), X(0.2415f), Y(0.215f), pitch, white, false);
        p.setColor(red);
        for (float fx : new float[]{0.166f, 0.235f}) {
            float cx = X(fx), cy = Y(0.196f), a = S(0.011f), b = S(0.0035f);
            c.drawRect(cx - a, cy - b, cx + a, cy + b, p);
            c.drawRect(cx - b, cy - a, cx + b, cy + a, p);
        }
        regF(0.06f, 0.095f, 0.42f, 0.29f, A_CLOCK);
        String dl = "Hoy " + dateEs();
        float dsz = txShrink(dl, 0.033f, mono, 0, 0.45f);
        tx(c, txFit(dl, dsz, mono, 0, 0.45f), 0.08f, 0.324f, dsz, mono, 0xFFEDEDED, Paint.Align.LEFT, 0);
        regF(0.06f, 0.3f, 0.5f, 0.33f, A_CAL);
        // chips
        r.set(X(0.076f), Y(0.345f), X(0.251f), Y(0.371f));
        p.setColor(0x66B9B9B9);
        c.drawRoundRect(r, r.height() / 2, r.height() / 2, p);
        float cy0 = r.centerY(), ic = S(0.03f);
        p.setColor(white);
        c.drawRoundRect(X(0.105f) - ic * 0.5f, cy0 - ic * 0.35f, X(0.105f) + ic * 0.3f, cy0 + ic * 0.3f, ic * 0.08f, ic * 0.08f, p);
        c.drawRect(X(0.105f) - ic * 0.5f, cy0 + ic * 0.38f, X(0.105f) + ic * 0.5f, cy0 + ic * 0.48f, p);
        for (int a = 0; a < 3; a++)
            for (int b = 0; b < 3; b++) c.drawCircle(X(0.163f) - ic * 0.3f + a * ic * 0.3f, cy0 - ic * 0.3f + b * ic * 0.3f, ic * 0.07f, p);
        path.reset();
        path.moveTo(X(0.222f), cy0 - ic * 0.45f);
        path.quadTo(X(0.222f) + ic * 0.42f, cy0, X(0.222f), cy0 + ic * 0.42f);
        path.quadTo(X(0.222f) - ic * 0.42f, cy0, X(0.222f), cy0 - ic * 0.45f);
        c.drawPath(path, p);
        regF(0.07f, 0.34f, 0.26f, 0.376f, A_CAL);
        // volumen
        r.set(X(0.532f), Y(0.176f), X(0.94f), Y(0.269f));
        p.setColor(0xFF141516);
        c.drawRoundRect(r, r.height() / 2, r.height() / 2, p);
        st(0xFF2C2D2F, S(0.006f));
        c.drawRoundRect(r, r.height() / 2, r.height() / 2, st);
        circF(c, 0.636f, 0.2223f, 0.006f, 0xFF3A3B3D);
        circF(c, 0.734f, 0.2223f, 0.006f, 0xFF3A3B3D);
        circF(c, 0.837f, 0.2223f, 0.093f, 0xFFEFEFEF);
        gSpeaker(c, X(0.837f), Y(0.2223f), S(0.06f), ink);
        regF(0.532f, 0.176f, 0.94f, 0.269f, A_SOUND);
        floor(X(0.56f), Y(0.176f), X(0.92f));
        // wifi / avión
        circF(c, 0.618f, 0.3352f, 0.0774f, chip);
        gWifiWedge(c, X(0.618f), Y(0.3352f), S(0.052f), ink);
        circF(c, 0.854f, 0.3352f, 0.0774f, chip);
        gPlane(c, X(0.854f), Y(0.3352f), S(0.052f), ink);
        regF(0.54f, 0.3f, 0.7f, 0.37f, A_WIFI);
        regF(0.77f, 0.3f, 0.94f, 0.37f, A_AIR);
        // música
        r.set(X(0.537f), Y(0.392f), X(0.927f), Y(0.48f));
        p.setColor(0xFFF4F4F4);
        c.drawRoundRect(r, r.height() / 2, r.height() / 2, p);
        circF(c, 0.827f, 0.4353f, 0.09f, 0xFF161718);
        st(0xFFF4F4F4, S(0.008f));
        c.drawCircle(X(0.827f), Y(0.4353f), S(0.086f), st);
        glyph(c, 4, X(0.827f), Y(0.4353f), S(0.05f), white);
        glyph(c, data.playing ? 2 : 1, X(0.641f), Y(0.4353f), S(0.045f), red);
        regF(0.537f, 0.392f, 0.72f, 0.48f, A_PLAY);
        regF(0.72f, 0.392f, 0.927f, 0.48f, A_MUSIC);
        // datos / bluetooth
        circF(c, 0.618f, 0.5497f, 0.0774f, red);
        gArrowsUD(c, X(0.618f), Y(0.5497f), S(0.05f), white);
        circF(c, 0.854f, 0.5497f, 0.0774f, chip);
        gBt(c, X(0.854f), Y(0.5497f), S(0.05f), ink);
        regF(0.54f, 0.515f, 0.7f, 0.585f, A_WIFI);
        regF(0.77f, 0.515f, 0.94f, 0.585f, A_BT);
        // píldora diagonal de batería
        float ax = X(0.186f), ay = Y(0.5225f), half = S(0.116f), len = S(0.24f);
        c.save();
        c.rotate(-41, ax, ay);
        r.set(ax - half, ay - half, ax + len + half, ay + half);
        p.setColor(0xFFF4F4F4);
        c.drawRoundRect(r, half, half, p);
        c.restore();
        circF(c, 0.186f, 0.5225f, 0.096f, 0xFF161718);
        String bs = data.charging ? "CARGANDO" : "BATERÍA";
        tx(c, bs, 0.186f, 0.5225f + 0.006f, 0.022f, mono, red, Paint.Align.CENTER, 0);
        String pct = data.batt + "%";
        float pp = S(0.0062f);
        dots(c, pct, X(0.331f) - dotsW(pct, pp) / 2f, Y(0.4579f) - pp * 3.5f, pp, 0xFF2A2A2A, true);
        regF(0.08f, 0.42f, 0.5f, 0.6f, A_BATT);
        // accesos
        float[] axs = {0.141f, 0.378f};
        float[] ays = {0.657f, 0.763f};
        for (int i = 0; i < 4; i++) {
            slotF(c, i, axs[i % 2], ays[i / 2], 0.115f, ink);
        }
        // insignia del clima (galleta)
        float wcx = X(0.734f), wcy = Y(0.7048f), wr = S(0.201f);
        path.reset();
        for (int i = 0; i <= 120; i++) {
            double a = Math.PI * 2 * i / 120.0;
            float rad = wr * (1f - 0.045f * (float) (0.5 + 0.5 * Math.cos(a * 12)));
            float px = wcx + (float) Math.cos(a) * rad, py = wcy + (float) Math.sin(a) * rad;
            if (i == 0) path.moveTo(px, py);
            else path.lineTo(px, py);
        }
        path.close();
        p.setColor(0xFFF7F7F7);
        c.drawPath(path, p);
        String tmp = data.hasWeather ? data.temp + "°" : "--°";
        float tpch = S(0.0072f);
        dots(c, tmp, wcx - dotsW(tmp, tpch) / 2f, Y(0.6365f), tpch, 0xFF2A2A2A, true);
        gWeather(c, wcx, wcy, S(0.085f), ink);
        String desc = data.hasWeather && data.weatherDesc != null ? data.weatherDesc.toUpperCase() : "CLIMA";
        float wsz = txShrink(desc, 0.026f, mono, 0, 0.3f);
        tx(c, txFit(desc, wsz, mono, 0, 0.3f), 0.734f, 0.7605f, wsz, mono, 0xFF555555, Paint.Align.CENTER, 0);
        tx(c, (data.name == null ? "" : data.name), 0.734f, 0.7745f, 0.02f, mono, red, Paint.Align.CENTER, 0.05f);
        regF(0.54f, 0.62f, 0.94f, 0.79f, A_WEATHER);
        // flecha a las apps y dock
        st(white, S(0.006f));
        float cx = X(0.498f), cy = Y(0.8385f), s = S(0.02f);
        c.drawLine(cx - s, cy + s * 0.5f, cx, cy - s * 0.5f, st);
        c.drawLine(cx + s, cy + s * 0.5f, cx, cy - s * 0.5f, st);
        regF(0.4f, 0.815f, 0.6f, 0.86f, A_APPS);
        float dyF = Math.min(0.919f, (H - insetB - S(0.09f)) / H);
        float[] dxs = {0.141f, 0.378f, 0.618f, 0.854f};
        for (int i = 0; i < 4; i++) {
            slotF(c, 4 + i, dxs[i], dyF, 0.115f, ink);
        }
    }

    // 29 · Gato
    private void drawCat(Canvas c) {
        int ink = 0xFF111111;
        c.drawColor(0xFFFDFDFD);
        // nube en relieve de la referencia (se multiplica: el blanco desaparece)
        RectF cl = new RectF(X(0.57f), Y(0.07f), X(0.93f), Y(0.07f) + S(0.325f));
        if (!Bg.drawMultiply(c, "h29c", cl)) {
            cloud(c, X(0.72f), Y(0.16f), S(0.17f), 0xFFE6E6E6, true);
            cloud(c, X(0.7f), Y(0.156f), S(0.11f), 0xFFFFFFFF, true);
        }
        Typeface cond = Fx.f("anton_400"), srf = Fx.f("playfair_400");
        if (cond == null) cond = condB;
        if (srf == null) srf = serif;
        // fecha en dos renglones apretados, letra condensada inclinada
        String mn = data.monthName.length() <= 5 ? data.monthName : data.monthShort.replace(".", "");
        String d1 = data.weekday.toUpperCase(), d2 = data.day + " " + mn.toUpperCase();
        c.save();
        c.skew(-0.06f, 0);
        float sk = 0.06f * H / W;
        float ds = Math.min(txShrink(d1, 0.072f, cond, -0.02f, 0.26f), txShrink(d2, 0.072f, cond, -0.02f, 0.24f));
        tx(c, d1, 0.16f + sk * 0.098f, 0.098f, ds, cond, ink, Paint.Align.LEFT, -0.02f);
        tx(c, d2, 0.185f + sk * 0.132f, 0.132f, ds, cond, ink, Paint.Align.LEFT, -0.02f);
        c.restore();
        regF(0.12f, 0.06f, 0.44f, 0.14f, A_CAL);
        tx(c, weatherShort() + "C", 0.455f, 0.128f, 0.042f, cond, ink, Paint.Align.LEFT, 0);
        regF(0.44f, 0.07f, 0.9f, 0.22f, A_WEATHER);
        tx(c, hhmm(), 0.16f, 0.175f, 0.044f, reg, ink, Paint.Align.LEFT, -0.02f);
        regF(0.12f, 0.15f, 0.4f, 0.185f, A_CLOCK);
        String gr = greeting();
        float gs = txShrink(gr, 0.085f, srf, -0.01f, 0.4f);
        tx(c, gr, 0.16f, 0.236f, gs, srf, ink, Paint.Align.LEFT, -0.01f);
        p.setColor(ink);
        c.drawRect(X(0.16f), Y(0.253f), X(0.54f), Y(0.253f) + S(0.004f), p);
        floor(X(0.16f), Y(0.253f), X(0.54f));
        String[] ln = {txFit(weatherLine(), 0.026f, reg, 0, 0.44f), txFit("Batería al " + data.batt + "% · " + (data.charging ? "cargando" : "descargando"), 0.026f, reg, 0, 0.44f), "Hecho para " + data.name};
        for (int k = 0; k < 3; k++) tx(c, ln[k], 0.16f, 0.272f + k * 0.0145f, 0.026f, reg, ink, Paint.Align.LEFT, 0);
        // gato de la referencia
        float bot = Math.min(Y(0.992f), H - insetB * 0.35f);
        float ch = Math.min(Y(0.6f), bot - Y(0.36f));
        float cw = ch * 827f / 1688f;
        RectF cat = new RectF(X(0.975f) - cw, bot - ch, X(0.975f), bot);
        if (!Bg.drawFit(c, "h29f", cat, 1f, null)) {
            p.setColor(ink);
            r.set(cat.left + cw * 0.3f, cat.top, cat.right - cw * 0.2f, cat.top + cw * 0.5f);
            c.drawOval(r, p);
            r.set(cat.left + cw * 0.25f, cat.top + cw * 0.4f, cat.right - cw * 0.1f, cat.bottom);
            c.drawRoundRect(r, cw * 0.3f, cw * 0.3f, p);
        }
        reg(cat.left + cw * 0.2f, cat.top, cat.right, cat.bottom, A_NAME);
        floor(cat.left + cw * 0.3f, cat.top + ch * 0.03f, cat.right - cw * 0.1f);
        // apps.
        tx(c, "apps.", 0.16f, 0.508f, 0.068f, black, ink, Paint.Align.LEFT, -0.01f);
        regF(0.12f, 0.475f, 0.42f, 0.52f, A_APPS);
        float bottom = (H - insetB) / H - 0.04f, sc = Math.min(1f, (bottom - 0.6f) / (0.855f - 0.6f));
        for (int i = 0; i < 4; i++) {
            float y = 0.6f + i * 0.085f * sc;
            circF(c, 0.19f, y, 0.032f, ink);
            glyphIcon(c, i, X(0.19f), Y(y), S(0.034f), 0xFFFFFFFF);
            slotReg(i, X(0.19f), Y(y), S(0.05f));
            tx(c, txFit(label(i), 0.038f, med, 0, 0.27f), 0.25f, y + 0.0065f, 0.038f, med, ink, Paint.Align.LEFT, 0);
            regF(0.12f, y - 0.035f, 0.5f, y + 0.035f, i);
        }
    }

    // ───────────────────────── toque ─────────────────────────

    private RectF rectOf(int a, float x, float y) {
        for (int i = regR.size() - 1; i >= 0; i--) if (regA.get(i) == a && regR.get(i).contains(x, y)) return regR.get(i);
        return null;
    }

    private int actionAt(float x, float y) {
        for (int i = regR.size() - 1; i >= 0; i--) if (regR.get(i).contains(x, y)) return regA.get(i);
        return -1;
    }

    @Override
    public boolean onTouchEvent(MotionEvent e) {
        float x = e.getX(), y = e.getY();
        switch (e.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                downA = actionAt(x, y);
                downX = x;
                downY = y;
                if (style == 50) NewFaces.kick(this);
                longFired = false;
                ui.postDelayed(longRun, 480);
                return true;
            case MotionEvent.ACTION_MOVE:
                if (Math.abs(x - downX) > d * 14f || Math.abs(y - downY) > d * 14f) {
                    ui.removeCallbacks(longRun);
                    downA = -2;
                }
                return true;
            case MotionEvent.ACTION_UP: {
                ui.removeCallbacks(longRun);
                int a = downA;
                downA = -1;
                if (longFired || listener == null || a < 0 || a != actionAt(x, y)) return true;
                performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY);
                if (a == GlassHome.A_DICE) {
                    GlassHome.roll(this);
                    return true;
                }
                if (a >= NewFaces.A_BASE && a < NewFaces.A_BASE + 100) {
                    NewFaces.tap(this, a);
                    return true;
                }
                if (a >= GlassHome.A_WTAP && a < GlassHome.A_WTAP + 64) {
                    listener.onWidgetLong(a - GlassHome.A_WTAP);
                    return true;
                }
                if (a < 20) listener.onSlot(a);
                else if (a == A_VOL || a == A_SEEK) {
                    RectF rr0 = rectOf(a, x, y);
                    float fr = rr0 == null ? 0.5f : Math.max(0f, Math.min(1f, (x - rr0.left) / Math.max(1f, rr0.width())));
                    if (a == A_VOL) listener.onVolume(fr);
                    else listener.onSeek(fr);
                } else if (a >= A_LETTER && a <= A_LETTER + 26) listener.onLetter(a == A_LETTER + 26 ? '*' : (char) ('A' + a - A_LETTER));
                else if (a == A_FEED) listener.onFeed();
                else if (a == A_VOICE) listener.onVoice();
                else if (a == A_SEARCH) listener.onSearch();
                else if (a == A_WEATHER) listener.onWeather();
                else if (a == A_MUSIC) listener.onTitle();
                else if (a == A_PREV) listener.onMedia(0);
                else if (a == A_PLAY) listener.onMedia(1);
                else if (a == A_NEXT) listener.onMedia(2);
                else if (a == A_NAME) listener.onName();
                else if (a == A_BATT) listener.onBattery();
                else if (a == A_CLOCK) listener.onClock();
                else if (a == A_APPS) listener.onApps();
                else if (a == A_CAL) listener.onCalendar();
                else if (a == A_SETTINGS) listener.onLong();
                else if (a >= A_SOUND && a <= A_BT) listener.onSystem(a - A_SOUND);
                return true;
            }
            case MotionEvent.ACTION_CANCEL:
                ui.removeCallbacks(longRun);
                downA = -1;
                return true;
        }
        return super.onTouchEvent(e);
    }
    private void neuCard(Canvas c, float l, float t, float rr2, float b, float rad) {
        r.set(X(l), Y(t), X(rr2), Y(b));
        p.setColor(0x22556688);
        c.drawRoundRect(r.left + S(0.012f), r.top + S(0.016f), r.right + S(0.012f), r.bottom + S(0.016f), S(rad), S(rad), p);
        p.setColor(0xCCFFFFFF);
        c.drawRoundRect(r.left - S(0.008f), r.top - S(0.008f), r.right - S(0.004f), r.bottom - S(0.004f), S(rad), S(rad), p);
        p.setColor(0xFFEDF2F9);
        c.drawRoundRect(r, S(rad), S(rad), p);
    }

    private void scallop(Canvas c, float cx, float cy, float rad, int col) {
        path.reset();
        for (int i = 0; i <= 96; i++) {
            double a = Math.PI * 2 * i / 96.0;
            float rr2 = rad * (1f - 0.07f * (float) (0.5 + 0.5 * Math.cos(a * 9)));
            float px = cx + (float) Math.cos(a) * rr2, py = cy + (float) Math.sin(a) * rr2;
            if (i == 0) path.moveTo(px, py);
            else path.lineTo(px, py);
        }
        path.close();
        p.setColor(col);
        c.drawPath(path, p);
    }

    private void softCard(Canvas c, float l, float t, float rr2, float b) {
        r.set(X(l), Y(t), X(rr2), Y(b));
        p.setColor(0x1A000000);
        c.drawRoundRect(r.left + S(0.006f), r.top + S(0.012f), r.right + S(0.006f), r.bottom + S(0.014f), S(0.035f), S(0.035f), p);
        p.setColor(0xFFF8F8F8);
        c.drawRoundRect(r.left - S(0.004f), r.top - S(0.004f), r.right, r.bottom, S(0.035f), S(0.035f), p);
        p.setColor(0xFFE9EAEB);
        c.drawRoundRect(r, S(0.035f), S(0.035f), p);
    }

    private void glass(Canvas c, float l, float t, float rr2, float b, float rad, int col) {
        r.set(X(l), Y(t), X(rr2), Y(b));
        p.setColor(col);
        c.drawRoundRect(r, S(rad), S(rad), p);
    }

    private String dateLineEvent() {
        return data.playing ? "sonando " + musicTitle() : "día libre, sin pendientes";
    }

    private void sweep(Canvas c, float cx, float cy, int[] cols, float[] pos, float start) {
        float R = (float) Math.hypot(W, H) * 1.2f;
        int n = 240;
        p.setShader(null);
        for (int i = 0; i < n; i++) {
            float t = (i + 0.5f) / n;
            int k = 0;
            while (k < pos.length - 2 && t > pos[k + 1]) k++;
            float f = (t - pos[k]) / Math.max(1e-4f, pos[k + 1] - pos[k]);
            p.setColor(mix(cols[k], cols[k + 1], Math.max(0, Math.min(1, f))));
            double a0 = Math.toRadians(start + 360.0 * i / n), a1 = Math.toRadians(start + 360.0 * (i + 1.2) / n);
            path.reset();
            path.moveTo(cx, cy);
            path.lineTo(cx + (float) Math.cos(a0) * R, cy + (float) Math.sin(a0) * R);
            path.lineTo(cx + (float) Math.cos(a1) * R, cy + (float) Math.sin(a1) * R);
            path.close();
            c.drawPath(path, p);
        }
    }

    private void glassBtn(Canvas c, float fx, float fy, float fr) {
        float cx = X(fx), cy = Y(fy), rr2 = S(fr);
        p.setColor(0x33000000);
        c.drawCircle(cx, cy + rr2 * 0.08f, rr2 * 1.02f, p);
        p.setAlpha(255);
        p.setShader(new LinearGradient(0, cy - rr2, 0, cy + rr2, 0xFFF2F4F5, 0xFF9AA0A3, Shader.TileMode.CLAMP));
        c.drawCircle(cx, cy, rr2, p);
        p.setAlpha(255);
        p.setShader(new LinearGradient(0, cy - rr2, 0, cy + rr2, 0xFF7E8487, 0xFFE4E7E8, Shader.TileMode.CLAMP));
        c.drawCircle(cx, cy, rr2 * 0.8f, p);
        p.setShader(null);
    }

    private void hexF(Canvas c, float fx, float fy, float fr, int fill) {
        float cx = X(fx), cy = Y(fy), rad = S(fr);
        path.reset();
        for (int k = 0; k < 6; k++) {
            double a = Math.toRadians(60 * k - 90);
            float px = cx + (float) Math.cos(a) * rad, py = cy + (float) Math.sin(a) * rad;
            if (k == 0) path.moveTo(px, py);
            else path.lineTo(px, py);
        }
        path.close();
        p.setColor(fill);
        c.drawPath(path, p);
    }

    private String initialsOf(String n) {
        if (n == null || n.trim().isEmpty()) return "A";
        String[] w = n.trim().split("\\s+");
        return (w[0].substring(0, 1) + (w.length > 1 ? w[1].substring(0, 1) : "")).toUpperCase();
    }

    private void windmill(Canvas c, float fx, float hubY, float groundY, float bl, float rot) {
        float hx = X(fx), hy = Y(hubY);
        p.setColor(0xFF0A0A0A);
        path.reset();
        path.moveTo(hx - S(0.006f), hy);
        path.lineTo(hx + S(0.006f), hy);
        path.lineTo(hx + S(0.01f), Y(groundY));
        path.lineTo(hx - S(0.01f), Y(groundY));
        path.close();
        c.drawPath(path, p);
        for (int k = 0; k < 3; k++) {
            double a = Math.toRadians(rot + k * 120);
            float ex = hx + (float) Math.cos(a) * S(bl), ey = hy + (float) Math.sin(a) * S(bl);
            float nx = -(float) Math.sin(a) * S(0.007f), ny = (float) Math.cos(a) * S(0.007f);
            path.reset();
            path.moveTo(hx + nx, hy + ny);
            path.lineTo(ex, ey);
            path.lineTo(hx - nx, hy - ny);
            path.close();
            c.drawPath(path, p);
        }
        c.drawCircle(hx, hy, S(0.009f), p);
    }

    // ═════════════════════ carátulas nuevas (30–45) ═════════════════════

    private Typeface F(String n) {
        return Fx.f(n);
    }

    private void fx(Canvas c, String s, float fx, float fy, float fsz, String font, int col, Paint.Align al, float sp) {
        tx(c, s, fx, fy, fsz, Fx.f(font), col, al, sp);
    }

    private float fw(String s, float fsz, String font, float sp) {
        return txW(s, fsz, Fx.f(font), sp);
    }

    private String ffit(String s, float fsz, String font, float sp, float maxF) {
        return txFit(s, fsz, Fx.f(font), sp, maxF);
    }

    private float fshrink(String s, float fsz, String font, float sp, float maxF) {
        return txShrink(s, fsz, Fx.f(font), sp, maxF);
    }

    /** Sombra suave hecha con capas (se ve igual en todos los teléfonos). */
    private void soft(Canvas c, RectF b, float rad, int col, float blur, float dx, float dy) {
        int a0 = col >>> 24, n = 7;
        int a = Math.max(1, Math.round(a0 * 1.8f / n));
        p.setShader(null);
        p.setColor((a << 24) | (col & 0xFFFFFF));
        for (int k = n; k >= 1; k--) {
            float e = blur * k / n;
            c.drawRoundRect(b.left + dx - e, b.top + dy - e, b.right + dx + e, b.bottom + dy + e, rad + e, rad + e, p);
        }
    }

    /** Ícono de acceso en las carátulas nuevas: el mismo botón del paquete mínimo, a tamaño completo. */
    private void cicon(Canvas c, int i, float cx, float cy, float size) {
        Slot s = slot(i);
        if (s == null || !s.ok) {
            p.setColor(0x55FFFFFF);
            c.drawCircle(cx, cy, size * 0.08f, p);
            return;
        }
        if (s.custom != null) custom(c, s.custom, cx, cy, size * 0.92f * iconK);
        else IconPack.button(c, s.pkg, s.label, s.cat, s.icon, s.mono, cx, cy, size * iconK);
    }

    private void cslotF(Canvas c, int i, float fx, float fy, float fsize) {
        cicon(c, i, X(fx), Y(fy), S(fsize));
        slotReg(i, X(fx), Y(fy), Math.max(S(fsize) * 0.75f, d * 22));
    }

    /** Carátula del disco dentro de un rectángulo; si no hay, una imagen de respaldo o un degradado. */
    private void artIn(Canvas c, RectF box, float rad, String fallback, int tint) {
        c.save();
        path.reset();
        path.addRoundRect(box, rad, rad, Path.Direction.CW);
        c.clipPath(path);
        if (data.art != null) {
            float bw = data.art.getWidth(), bh = data.art.getHeight();
            float sc = Math.max(box.width() / bw, box.height() / bh);
            float cw = box.width() / sc, ch = box.height() / sc;
            Rect sr = new Rect(Math.round((bw - cw) / 2f), Math.round((bh - ch) / 2f), Math.round((bw + cw) / 2f), Math.round((bh + ch) / 2f));
            c.drawBitmap(data.art, sr, box, bp);
        } else if (fallback == null || !Bg.drawIn(c, fallback, box)) {
            p.setAlpha(255);
            p.setShader(new LinearGradient(box.left, box.top, box.right, box.bottom, tint, mix(tint, 0xFF000000, 0.6f), Shader.TileMode.CLAMP));
            c.drawRect(box, p);
            p.setShader(null);
            glyph(c, 4, box.centerX(), box.centerY(), Math.min(box.width(), box.height()) * 0.3f, 0xCCFFFFFF);
        }
        c.restore();
    }

    private String two(int v) {
        return v < 10 ? "0" + v : String.valueOf(v);
    }

    private String nT(int i) {
        return i < data.nTitle.length ? data.nTitle[i] : null;
    }

    private String nX(int i) {
        return i < data.nText.length ? data.nText[i] : null;
    }

    private String ago(int i) {
        if (i >= data.nTime.length) return "";
        java.util.Calendar k = java.util.Calendar.getInstance();
        k.setTimeInMillis(data.nTime[i]);
        int h = k.get(java.util.Calendar.HOUR_OF_DAY);
        return data.h24 ? two(h) + ":" + two(k.get(java.util.Calendar.MINUTE))
                : ((h % 12 == 0) ? 12 : h % 12) + ":" + two(k.get(java.util.Calendar.MINUTE));
    }

    private String dayMax(int i) {
        return i < data.dMax.length ? data.dMax[i] + "°" : "--";
    }

    private String dayMin(int i) {
        return i < data.dMin.length ? data.dMin[i] + "°" : "--";
    }

    private String dayName(int plus) {
        String[] n = {"Dom", "Lun", "Mar", "Mié", "Jue", "Vie", "Sáb"};
        java.util.Calendar k = java.util.Calendar.getInstance();
        k.set(data.year, data.month, data.day);
        k.add(java.util.Calendar.DAY_OF_MONTH, plus);
        return n[k.get(java.util.Calendar.DAY_OF_WEEK) - 1];
    }

    private String musicApp() {
        return data.musicApp == null || data.musicApp.isEmpty() ? "DMG Sound" : data.musicApp;
    }

    private boolean rainy() {
        String w = data.weatherDesc == null ? "" : data.weatherDesc.toLowerCase();
        return w.contains("lluv") || w.contains("llov") || w.contains("torm") || w.contains("chubas") || w.contains("llovizna");
    }

    private void toggle(Canvas c, RectF b, boolean on, int track, int knob, int onCol) {
        float rad = b.height() / 2f;
        p.setColor(on ? onCol : track);
        c.drawRoundRect(b, rad, rad, p);
        float kx = on ? b.right - rad : b.left + rad;
        p.setColor(0x22000000);
        c.drawCircle(kx + rad * 0.05f, b.centerY() + rad * 0.1f, rad * 0.86f, p);
        p.setColor(knob);
        c.drawCircle(kx, b.centerY(), rad * 0.8f, p);
    }

    // 30 · Neumórfico suave
    private void neuBox(Canvas c, RectF b, float rad, int base) {
        soft(c, b, rad, 0x40A9B6C9, S(0.03f), S(0.012f), S(0.016f));
        soft(c, b, rad, 0xEEFFFFFF, S(0.026f), -S(0.01f), -S(0.012f));
        p.setColor(base);
        c.drawRoundRect(b, rad, rad, p);
    }

    private void neuInset(Canvas c, RectF b, float rad, int base) {
        p.setColor(mix(base, 0xFF9AA6B8, 0.18f));
        c.drawRoundRect(b, rad, rad, p);
        p.setColor(base);
        c.drawRoundRect(b.left + S(0.006f), b.top + S(0.007f), b.right, b.bottom, rad, rad, p);
    }

    private void drawNeuSoft(Canvas c) {
        int base = 0xFFEEEFF3, ink = 0xFF4A5160, soft = 0xFF9AA1AD, mid = 0xFF6C7584;
        c.drawColor(base);
        // barra superior
        fx(c, "× " + data.name + " ×", 0.075f, 0.042f, 0.026f, "montserrat_700", 0xFF8E95A3, Paint.Align.LEFT, 0);
        st(mid, S(0.0035f));
        float iy = Y(0.0375f);
        c.drawCircle(X(0.62f), iy, S(0.011f), st);
        c.drawArc(new RectF(X(0.62f) - S(0.011f), iy - S(0.011f), X(0.62f) + S(0.011f), iy + S(0.011f)), -90, 3.6f * data.batt, true, st);
        fx(c, data.batt + "%", 0.64f, 0.0415f, 0.021f, "montserrat_600", mid, Paint.Align.LEFT, 0);
        cloud(c, X(0.742f), iy, S(0.028f), mid, false);
        fx(c, data.hasWeather ? data.temp + "°" : "--", 0.776f, 0.0415f, 0.021f, "montserrat_600", mid, Paint.Align.LEFT, 0);
        bell(c, X(0.85f), iy, S(0.024f), mid);
        fx(c, String.valueOf(data.notifs), 0.872f, 0.0415f, 0.021f, "montserrat_600", mid, Paint.Align.LEFT, 0);
        regF(0.56f, 0.02f, 0.95f, 0.06f, A_FEED);
        // encabezado
        p.setColor(mid);
        for (int k = 0; k < 3; k++) {
            float y = Y(0.084f) + k * S(0.016f);
            c.drawCircle(X(0.085f), y, S(0.0045f), p);
            c.drawRoundRect(X(0.1f), y - S(0.003f), X(0.125f), y + S(0.003f), S(0.003f), S(0.003f), p);
        }
        regF(0.04f, 0.065f, 0.18f, 0.115f, A_APPS);
        String wd = data.weekday;
        fx(c, wd, 0.5f, 0.089f, fshrink(wd, 0.062f, "varelaround_400", 0, 0.5f), "varelaround_400", 0xFFA9AEB8, Paint.Align.CENTER, 0);
        fx(c, (data.monthShort + " " + data.day).toUpperCase(), 0.5f, 0.106f, 0.03f, "montserrat_700", ink, Paint.Align.CENTER, 0.02f);
        regF(0.3f, 0.06f, 0.7f, 0.115f, A_CAL);
        bell(c, X(0.885f), Y(0.09f), S(0.04f), mid);
        if (data.notifs > 0) circF(c, 0.9f, 0.081f, 0.008f, 0xFFF06292);
        regF(0.82f, 0.065f, 0.96f, 0.115f, A_FEED);
        // batería deslizable
        RectF tr = new RectF(X(0.065f), Y(0.163f), X(0.935f), Y(0.216f));
        float rad = tr.height() / 2f;
        neuBox(c, tr, rad, 0xFFEDEFF6);
        float frac = Math.max(0f, Math.min(1f, data.batt / 100f));
        float kx = X(0.12f + 0.7f * frac), kr = rad * 1.02f;
        p.setAlpha(255);
        p.setShader(new LinearGradient(tr.left, 0, kx, 0, 0xFFBDF5F7, 0xFF97BFDA, Shader.TileMode.CLAMP));
        c.drawRoundRect(tr.left, tr.top, kx, tr.bottom, rad, rad, p);
        p.setShader(null);
        st(0xFFC9CED8, S(0.004f));
        for (float tx0 : new float[]{0.65f, 0.72f, 0.77f})
            if (X(tx0) > kx + kr + S(0.02f)) c.drawLine(X(tx0), tr.centerY() - S(0.014f), X(tx0), tr.centerY() + S(0.014f), st);
        if (kx + kr < X(0.8f)) fx(c, "100%", 0.84f, (tr.centerY() + S(0.01f)) / H, 0.026f, "montserrat_500", 0xFFC9CED8, Paint.Align.CENTER, 0);
        String bs = data.batt + "%";
        boolean inside = kx - kr - X(0.08f) > S(0.11f);
        fx(c, bs, inside ? 0.15f : (kx + kr) / W + 0.06f, (tr.centerY() + S(0.01f)) / H, 0.026f, "montserrat_600", inside ? 0xFFE9FAFB : 0xFF7E8C9C, Paint.Align.CENTER, 0);
        soft(c, new RectF(kx - kr, tr.centerY() - kr, kx + kr, tr.centerY() + kr), kr, 0x40A9B6C9, S(0.02f), S(0.008f), S(0.01f));
        p.setColor(0xFFF5F6F9);
        c.drawCircle(kx, tr.centerY(), kr, p);
        st(0xFFD8DCE4, S(0.003f));
        for (int k = -1; k <= 1; k++) c.drawLine(kx + k * S(0.012f), tr.centerY() - S(0.012f), kx + k * S(0.012f), tr.centerY() + S(0.012f), st);
        regF(0.04f, 0.15f, 0.96f, 0.23f, A_BATT);
        // perfil
        RectF pc = new RectF(X(0.065f), Y(0.265f), X(0.47f), Y(0.495f));
        neuBox(c, pc, S(0.06f), base);
        float ax = X(0.268f), ay = Y(0.355f);
        soft(c, new RectF(ax - S(0.08f), ay - S(0.08f), ax + S(0.08f), ay + S(0.08f)), S(0.08f), 0x40A9B6C9, S(0.02f), S(0.008f), S(0.01f));
        circF(c, 0.268f, 0.355f, 0.08f, 0xFFF4F5F8);
        circF(c, 0.268f, 0.355f, 0.062f, 0xFFE3E7EE);
        fx(c, initialsOf(data.name), 0.268f, 0.355f + 0.0085f, 0.05f, "montserrat_800", 0xFF3A4150, Paint.Align.CENTER, 0);
        String hi = "¡Hola" + fnOr(", ") + "!";
        fx(c, hi, 0.268f, 0.43f, fshrink(hi, 0.032f, "montserrat_700", 0, 0.36f), "montserrat_700", ink, Paint.Align.CENTER, 0);
        fx(c, ffit(greeting(), 0.021f, "montserrat_500", 0, 0.36f), 0.268f, 0.447f, 0.021f, "montserrat_500", soft, Paint.Align.CENTER, 0);
        regF(0.065f, 0.265f, 0.47f, 0.495f, A_NAME);
        // wifi
        RectF wc = new RectF(X(0.515f), Y(0.265f), X(0.935f), Y(0.375f));
        neuBox(c, wc, S(0.05f), base);
        fx(c, "WI-FI", 0.565f, 0.303f, 0.03f, "montserrat_700", ink, Paint.Align.LEFT, 0);
        fx(c, data.wifiOn ? "on" : "off", 0.66f, 0.352f, 0.022f, "montserrat_500", 0xFFB3B9C4, Paint.Align.CENTER, 0);
        wifiGlyph(c, X(0.725f), Y(0.348f), S(0.03f), 0xFFB3B9C4);
        RectF tg = new RectF(X(0.775f), Y(0.338f), X(0.885f), Y(0.358f));
        neuInset(c, tg, tg.height() / 2f, base);
        float tk = data.wifiOn ? tg.right - tg.height() / 2f : tg.left + tg.height() / 2f;
        circF(c, tk / W, tg.centerY() / H, 0.011f, 0xFFFFFFFF);
        circF(c, tk / W, tg.centerY() / H, 0.004f, data.wifiOn ? data.accent : 0xFF9AA6B8);
        regF(0.515f, 0.265f, 0.935f, 0.375f, A_WIFI);
        // bluetooth
        RectF bc = new RectF(X(0.515f), Y(0.395f), X(0.935f), Y(0.5f));
        neuBox(c, bc, S(0.05f), base);
        fx(c, "Bluetooth", 0.565f, 0.428f, 0.03f, "montserrat_700", ink, Paint.Align.LEFT, 0);
        fx(c, data.btOn ? "Encendido" : "Apagado", 0.565f, 0.443f, 0.019f, "montserrat_500", soft, Paint.Align.LEFT, 0);
        fx(c, data.btOn ? "on" : "off", 0.66f, 0.477f, 0.022f, "montserrat_500", 0xFFB3B9C4, Paint.Align.CENTER, 0);
        st(0xFFB3B9C4, S(0.004f));
        float gx = X(0.725f), gy = Y(0.473f), gs = S(0.01f);
        c.drawLine(gx - gs * 0.3f, gy - gs, gx - gs * 1.3f, gy, st);
        c.drawLine(gx - gs * 1.3f, gy, gx - gs * 0.3f, gy + gs, st);
        c.drawLine(gx + gs * 0.3f, gy - gs, gx + gs * 1.3f, gy, st);
        c.drawLine(gx + gs * 1.3f, gy, gx + gs * 0.3f, gy + gs, st);
        RectF tb = new RectF(X(0.775f), Y(0.463f), X(0.885f), Y(0.483f));
        neuInset(c, tb, tb.height() / 2f, base);
        tk = data.btOn ? tb.right - tb.height() / 2f : tb.left + tb.height() / 2f;
        circF(c, tk / W, tb.centerY() / H, 0.011f, 0xFFFFFFFF);
        circF(c, tk / W, tb.centerY() / H, 0.004f, data.btOn ? data.accent : 0xFF9AA6B8);
        regF(0.515f, 0.395f, 0.935f, 0.5f, A_BT);
        // reproductor
        circF(c, 0.115f, 0.572f, 0.014f, 0xFF1ED760);
        glyph(c, 4, X(0.115f), Y(0.572f), S(0.016f), 0xFFFFFFFF);
        fx(c, ffit(musicApp(), 0.022f, "montserrat_700", 0, 0.4f), 0.14f, 0.5755f, 0.022f, "montserrat_700", 0xFF1ED760, Paint.Align.LEFT, 0);
        fx(c, "REPRODUCTOR", 0.075f, 0.6f, 0.028f, "montserrat_500", 0xFFA4AAB5, Paint.Align.LEFT, 0.28f);
        regF(0.05f, 0.55f, 0.6f, 0.61f, A_MUSIC);
        fx(c, "Habla con Aura", 0.79f, 0.569f, 0.022f, "montserrat_500", 0xFFA4AAB5, Paint.Align.RIGHT, 0);
        RectF mic = new RectF(X(0.875f) - S(0.06f), Y(0.566f) - S(0.06f), X(0.875f) + S(0.06f), Y(0.566f) + S(0.06f));
        neuBox(c, mic, S(0.06f), 0xFFF2F3F7);
        float mx0 = X(0.875f), my0 = Y(0.566f), q = S(0.014f);
        p.setColor(0xFF4285F4);
        c.drawCircle(mx0 - q * 0.9f, my0 - q * 0.9f, q * 1.05f, p);
        p.setColor(0xFFEA4335);
        c.drawCircle(mx0 + q * 1.1f, my0 - q * 0.25f, q * 0.55f, p);
        p.setColor(0xFFFBBC05);
        c.drawCircle(mx0 + q * 0.75f, my0 + q * 1.05f, q * 0.45f, p);
        p.setColor(0xFF34A853);
        c.drawCircle(mx0 + q * 1.75f, my0 + q * 0.2f, q * 0.38f, p);
        regF(0.79f, 0.53f, 0.96f, 0.605f, A_VOICE);
        // onda con carátula
        RectF wv = new RectF(X(0.065f), Y(0.64f), X(0.935f), Y(0.715f));
        neuBox(c, wv, wv.height() / 2f, base);
        RectF ab = new RectF(wv.left, wv.top, X(0.29f), wv.bottom);
        c.save();
        path.reset();
        path.addRoundRect(wv, wv.height() / 2f, wv.height() / 2f, Path.Direction.CW);
        c.clipPath(path);
        artIn(c, ab, 0, null, 0xFFB7D5E6);
        p.setAlpha(255);
        p.setShader(new LinearGradient(ab.left + ab.width() * 0.35f, 0, ab.right, 0, 0x00EEEFF3, base, Shader.TileMode.CLAMP));
        c.drawRect(ab, p);
        p.setShader(null);
        p.setColor(0x55EEEFF3);
        c.drawRect(ab, p);
        c.restore();
        long cur = data.dur > 0 ? (long) (data.dur * progress()) : 0;
        fx(c, mmss(cur), 0.335f, 0.6825f, 0.022f, "montserrat_500", 0xFF8E95A3, Paint.Align.CENTER, 0);
        fx(c, mmss(data.dur), 0.815f, 0.6825f, 0.022f, "montserrat_500", 0xFF8E95A3, Paint.Align.CENTER, 0);
        float wl = X(0.4f), wr = X(0.755f), wy = Y(0.6775f);
        int nb = 46;
        long seed = data.title == null ? 7 : data.title.hashCode();
        java.util.Random rnd = new java.util.Random(seed);
        float pr = progress();
        for (int k = 0; k < nb; k++) {
            float t = k / (float) (nb - 1), x = wl + (wr - wl) * t;
            float env = (float) Math.exp(-Math.pow((t - 0.55f) / 0.22f, 2));
            float hgt = S(0.004f) + S(0.03f) * (0.15f + 0.85f * env) * (0.35f + 0.65f * rnd.nextFloat());
            st(t <= pr ? 0xFF6F8FB3 : 0xFFB0C4D6, S(0.0035f));
            c.drawLine(x, wy - hgt / 2f, x, wy + hgt / 2f, st);
        }
        regF(0.38f, 0.64f, 0.78f, 0.715f, A_SEEK);
        regF(0.065f, 0.64f, 0.3f, 0.715f, A_MUSIC);
        // controles
        RectF cc = new RectF(X(0.065f), Y(0.75f), X(0.935f), Y(0.825f));
        neuBox(c, cc, cc.height() / 2f, base);
        String tt = musicTitle();
        fx(c, ffit(tt, 0.03f, "montserrat_700", 0, 0.31f), 0.13f, 0.787f, 0.03f, "montserrat_700", 0xFF3F4655, Paint.Align.LEFT, 0);
        fx(c, ffit(musicSub(), 0.02f, "montserrat_500", 0, 0.31f), 0.13f, 0.802f, 0.02f, "montserrat_500", soft, Paint.Align.LEFT, 0);
        regF(0.065f, 0.75f, 0.45f, 0.825f, A_MUSIC);
        dbl(c, X(0.495f), Y(0.7875f), S(0.016f), 0xFFA9AFBA, -1);
        float px0 = X(0.62f), py0 = Y(0.7875f);
        soft(c, new RectF(px0 - S(0.055f), py0 - S(0.055f), px0 + S(0.055f), py0 + S(0.055f)), S(0.055f), 0x40A9B6C9, S(0.016f), S(0.006f), S(0.008f));
        circF(c, 0.62f, 0.7875f, 0.055f, 0xFFF4F5F8);
        circF(c, 0.62f, 0.7875f, 0.044f, 0xFFA3A8B0);
        glyph(c, data.playing ? 2 : 1, px0 + (data.playing ? 0 : S(0.003f)), py0, S(0.03f), 0xFFFFFFFF);
        dbl(c, X(0.745f), Y(0.7875f), S(0.016f), 0xFFA9AFBA, 1);
        st(0xFFA9AFBA, S(0.0035f));
        float sx = X(0.835f), sy = Y(0.7875f), sq = S(0.013f);
        c.drawLine(sx - sq, sy - sq * 0.6f, sx + sq, sy + sq * 0.6f, st);
        c.drawLine(sx - sq, sy + sq * 0.6f, sx + sq, sy - sq * 0.6f, st);
        c.drawLine(sx + sq, sy - sq * 0.6f, sx + sq * 0.5f, sy - sq * 0.75f, st);
        c.drawLine(sx + sq, sy + sq * 0.6f, sx + sq * 0.5f, sy + sq * 0.75f, st);
        regF(0.46f, 0.75f, 0.56f, 0.825f, A_PREV);
        regF(0.56f, 0.75f, 0.68f, 0.825f, A_PLAY);
        regF(0.68f, 0.75f, 0.79f, 0.825f, A_NEXT);
        regF(0.79f, 0.75f, 0.935f, 0.825f, A_MUSIC);
        // apps
        fx(c, "MIS APPS", 0.5f, 0.878f, 0.028f, "montserrat_600", 0xFFB6BCC6, Paint.Align.CENTER, 0.55f);
        float by = Math.min(0.95f, (H - insetB) / H - 0.04f);
        float[] bx = {0.17f, 0.39f, 0.61f, 0.83f};
        for (int i = 0; i < 4; i++) {
            slotF(c, i, bx[i], by, 0.1f, 0xFF7D8594);
        }
        floor(X(0.3f), Y(0.865f) - S(0.02f), X(0.7f));
    }

    private void bell(Canvas c, float cx, float cy, float s, int col) {
        st(col, Math.max(d, s * 0.11f));
        path.reset();
        path.moveTo(cx - s * 0.42f, cy + s * 0.3f);
        path.lineTo(cx - s * 0.32f, cy + s * 0.15f);
        path.lineTo(cx - s * 0.32f, cy - s * 0.1f);
        path.quadTo(cx - s * 0.32f, cy - s * 0.45f, cx, cy - s * 0.45f);
        path.quadTo(cx + s * 0.32f, cy - s * 0.45f, cx + s * 0.32f, cy - s * 0.1f);
        path.lineTo(cx + s * 0.32f, cy + s * 0.15f);
        path.lineTo(cx + s * 0.42f, cy + s * 0.3f);
        path.close();
        c.drawPath(path, st);
        c.drawLine(cx - s * 0.1f, cy + s * 0.45f, cx + s * 0.1f, cy + s * 0.45f, st);
    }

    private void wifiGlyph(Canvas c, float cx, float cy, float s, int col) {
        st(col, Math.max(d, s * 0.1f));
        for (int k = 1; k <= 3; k++) {
            float rr2 = s * 0.18f * k;
            c.drawArc(new RectF(cx - rr2, cy + s * 0.25f - rr2, cx + rr2, cy + s * 0.25f + rr2), 225, 90, false, st);
        }
        p.setColor(col);
        c.drawCircle(cx, cy + s * 0.25f, s * 0.07f, p);
    }

    /** Doble triángulo (anterior/siguiente). */
    private void dbl(Canvas c, float cx, float cy, float s, int col, int dir) {
        p.setColor(col);
        for (int k = 0; k < 2; k++) {
            float ox = cx + (k - 0.5f) * s * 0.9f * dir;
            path.reset();
            path.moveTo(ox - dir * s * 0.45f, cy - s * 0.5f);
            path.lineTo(ox + dir * s * 0.45f, cy);
            path.lineTo(ox - dir * s * 0.45f, cy + s * 0.5f);
            path.close();
            c.drawPath(path, p);
        }
    }

    // 31 · Hoja de arce
    private void drawMaple(Canvas c) {
        if (!Bg.draw(c, Bg.userOr("s31", "h31"), W, H)) c.drawColor(0xFFDBDBDB);
        floor(X(0.1f), Y(0.14f), X(0.6f));
        // hora y teléfonos
        fx(c, hh(), 0.437f, 0.481f, 0.075f, "poppins_700", 0xFF1C1C1C, Paint.Align.LEFT, 0);
        fx(c, mm(), 0.437f, 0.53f, 0.075f, "poppins_700", 0xFF555555, Paint.Align.LEFT, 0);
        regF(0.4f, 0.44f, 0.57f, 0.54f, A_CLOCK);
        float[] px = {0.63f, 0.755f};
        int[] sc = {0xFF4DE3AB, 0xFFFE4C74};
        for (int k = 0; k < 2; k++) {
            RectF bdy = new RectF(X(px[k]) - S(0.047f), Y(0.4425f), X(px[k]) + S(0.047f), Y(0.508f));
            soft(c, bdy, S(0.012f), 0x50000000, S(0.012f), S(0.006f), S(0.008f));
            p.setColor(0xFF161616);
            c.drawRoundRect(bdy, S(0.012f), S(0.012f), p);
            RectF scr = new RectF(bdy.left + S(0.01f), bdy.top + S(0.012f), bdy.right - S(0.01f), bdy.bottom - S(0.03f));
            p.setColor(sc[k]);
            c.drawRoundRect(scr, S(0.008f), S(0.008f), p);
            st(0xFFBDBDBD, S(0.0025f));
            float gy = bdy.bottom - S(0.016f), gx = bdy.centerX();
            if (k == 0) {
                c.drawLine(gx + S(0.008f), gy - S(0.004f), gx - S(0.006f), gy - S(0.004f), st);
                c.drawLine(gx - S(0.006f), gy - S(0.004f), gx - S(0.003f), gy - S(0.008f), st);
            } else {
                c.drawLine(gx - S(0.007f), gy - S(0.006f), gx + S(0.007f), gy - S(0.006f), st);
                c.drawLine(gx - S(0.007f), gy, gx + S(0.007f), gy, st);
            }
            slotReg(5 + k, bdy.centerX(), bdy.centerY(), S(0.06f));
        }
        // bloque del clima (derecho, para que los textos se lean sin torcerse)
        c.save();
        // sin inclinación
        String wd = data.weekdayShort.replace(".", "");
        fx(c, wd, 0.195f, 0.6125f, 0.105f, "poppins_800", 0xFF111111, Paint.Align.LEFT, -0.01f);
        String dl = "Hoy es " + data.day + " de " + data.monthName.toLowerCase() + " de " + data.year;
        fx(c, ffit(dl, 0.022f, "poppins_600", 0, 0.5f), 0.2f, 0.6305f, 0.022f, "poppins_600", 0xFF333333, Paint.Align.LEFT, 0);
        regF(0.17f, 0.57f, 0.65f, 0.635f, A_CAL);
        float sx = X(0.775f), sy = Y(0.595f), sr = S(0.047f);
        p.setAlpha(255);
        if (rainy()) {
            cloud(c, sx, sy, sr * 2.1f, 0xFF7FA6D9, true);
        } else {
            p.setShader(new LinearGradient(sx - sr, sy - sr, sx + sr, sy + sr, 0xFFF8CF55, 0xFFF0A63A, Shader.TileMode.CLAMP));
            c.drawCircle(sx, sy, sr, p);
            p.setShader(null);
        }
        RectF card = new RectF(X(0.195f), Y(0.64f), X(0.805f), Y(0.758f));
        soft(c, card, S(0.045f), 0x40000000, S(0.02f), S(0.008f), S(0.012f));
        p.setColor(0xFF2E2E2E);
        c.drawRoundRect(card, S(0.045f), S(0.045f), p);
        RectF wf = new RectF(X(0.57f), Y(0.648f), X(0.78f), Y(0.6655f));
        p.setColor(0xFFFFFFFF);
        c.drawRoundRect(wf, wf.height() / 2f, wf.height() / 2f, p);
        fx(c, "Pronóstico", wf.centerX() / W, (wf.centerY() + S(0.0065f)) / H, 0.019f, "poppins_500", 0xFF222222, Paint.Align.CENTER, 0);
        fx(c, "Hoy", 0.245f, 0.677f, 0.021f, "poppins_500", 0xFFEAEAEA, Paint.Align.LEFT, 0);
        String t1 = data.hasWeather ? data.temp + "°" : "--°";
        fx(c, t1, 0.24f, 0.7065f, 0.058f, "poppins_700", 0xFFFFFFFF, Paint.Align.LEFT, 0);
        fx(c, data.dMin.length > 0 ? dayMin(0) : "", 0.245f + fw(t1, 0.058f, "poppins_700", 0), 0.7065f, 0.058f, "poppins_700", 0xFF6A6A6A, Paint.Align.LEFT, 0);
        fx(c, ffit(data.hasWeather ? data.weatherDesc : "Toca para el clima", 0.02f, "poppins_500", 0, 0.22f), 0.245f, 0.724f, 0.02f, "poppins_500", 0xFFEAEAEA, Paint.Align.LEFT, 0);
        int[][] pc = {{0xFFF8B4C0, 0xFFF38C9F}, {0xFFA2F2D3, 0xFF5FE0B2}, {0xFFD7C7F7, 0xFFA48DEB}};
        float[] pxs = {0.51f, 0.63f, 0.75f};
        for (int k = 0; k < 3; k++) {
            RectF pl = new RectF(X(pxs[k]) - S(0.045f), Y(0.685f), X(pxs[k]) + S(0.045f), Y(0.79f));
            soft(c, pl, S(0.045f), 0x38000000, S(0.012f), S(0.004f), S(0.008f));
            p.setAlpha(255);
            p.setShader(new LinearGradient(0, pl.top, 0, pl.bottom, pc[k][0], pc[k][1], Shader.TileMode.CLAMP));
            c.drawRoundRect(pl, S(0.045f), S(0.045f), p);
            p.setShader(null);
            fx(c, dayName(k + 1), pxs[k], 0.704f, 0.019f, "poppins_600", 0xFF2A2A2A, Paint.Align.CENTER, 0);
            circF(c, pxs[k], 0.735f, 0.0175f, 0xFFF6B93B);
            fx(c, dayMax(k + 1) + "/" + dayMin(k + 1), pxs[k], 0.772f, 0.0145f, "poppins_500", 0xFF3A3A3A, Paint.Align.CENTER, 0);
        }
        regF(0.195f, 0.64f, 0.85f, 0.79f, A_WEATHER);
        c.restore();
        // dock de colores
        float dy = Math.min(0.852f, (H - insetB) / H - 0.06f);
        float[] dxs = {0.25f, 0.385f, 0.52f, 0.655f, 0.79f};
        for (int i = 0; i < 5; i++) {
            float cx = X(dxs[i]), cy = Y(dy - i * 0.004f), s = S(0.088f);
            soft(c, new RectF(cx - s / 2, cy - s / 2, cx + s / 2, cy + s / 2), s * 0.3f, 0x30000000, S(0.012f), S(0.004f), S(0.01f));
            cicon(c, i, cx, cy, s);
            slotReg(i, cx, cy, s * 0.7f);
        }
    }

    // 32 · Mosaico de baldosas
    private void tile(Canvas c, RectF b, int col) {
        p.setShader(null);
        p.setColor(col);
        c.drawRect(b, p);
    }

    private void appTile(Canvas c, int i, RectF b, int col, boolean label) {
        tile(c, b, col);
        float g = Math.min(b.width(), b.height());
        boolean big = g > S(0.2f);
        glyphIcon(c, i, b.centerX(), b.centerY() - (big && label ? g * 0.06f : 0), big ? g * 0.34f : g * 0.42f, 0xFFFFFFFF);
        if (label && big) {
            String l = label(i);
            fx(c, ffit(l, 0.026f, "opensans_400", 0, b.width() / W - 0.05f), b.left / W + 0.025f, (b.bottom - S(0.025f)) / H, 0.026f, "opensans_400", 0xFFFFFFFF, Paint.Align.LEFT, 0);
        }
        Slot s = slot(i);
        if (s != null && s.badge > 0) {
            String n = s.badge > 9 ? "9+" : String.valueOf(s.badge);
            fx(c, n, (b.right - S(0.02f)) / W, (b.top + S(0.045f)) / H, big ? 0.028f : 0.022f, "opensans_600", 0xFFFFFFFF, Paint.Align.RIGHT, 0);
        }
        reg(b.left, b.top, b.right, b.bottom, i);
    }

    private void drawMetro(Canvas c) {
        c.drawColor(0xFF090909);
        float m = X(0.045f), g = S(0.012f);
        float T = (W - 2 * m - 2 * g) / 3f, sm = (T - g) / 2f;
        float y0 = Y(0.05f);
        float need = 6 * (T + g) + sm, room = H - insetB - y0 - S(0.015f);
        float k = Math.min(1f, room / need);
        T *= k;
        sm *= k;
        g *= k;
        float left = (W - (3 * T + 2 * g)) / 2f;
        float[] cx = {left, left + T + g, left + 2 * (T + g)};
        float step = T + g;
        int org = 0xFFF4881C, red = 0xFFD71619, cyan = 0xFF3FD4FF;
        // fila 1
        appTile(c, 0, new RectF(cx[0], y0, cx[0] + T, y0 + T), red, true);
        RectF wt = new RectF(cx[1], y0, cx[1] + T, y0 + T);
        tile(c, wt, org);
        weatherIcon(c, wt.centerX(), wt.centerY() - T * 0.06f, T * 0.36f, 0xFFFFFFFF);
        fx(c, data.hasWeather ? data.temp + "°C" : "Clima", wt.left / W + 0.025f, (wt.bottom - S(0.025f)) / H, 0.026f, "opensans_400", 0xFFFFFFFF, Paint.Align.LEFT, 0);
        reg(wt.left, wt.top, wt.right, wt.bottom, A_WEATHER);
        appTile(c, 1, new RectF(cx[2], y0, cx[2] + T, y0 + T), cyan, true);
        // fila 2: música
        float y1 = y0 + step;
        RectF mu = new RectF(cx[0], y1, cx[1] + T, y1 + T);
        artIn(c, mu, 0, null, 0xFF3A3A3A);
        p.setAlpha(255);
        p.setShader(new LinearGradient(0, mu.top, 0, mu.bottom, new int[]{0x99000000, 0x00000000, 0xB3000000}, new float[]{0, 0.45f, 1}, Shader.TileMode.CLAMP));
        c.drawRect(mu, p);
        p.setShader(null);
        fx(c, data.playing ? "Sonando" : "Detenido", mu.left / W + 0.02f, (mu.top + S(0.04f)) / H, 0.024f, "opensans_400", 0xFFFFFFFF, Paint.Align.LEFT, 0);
        fx(c, ffit(musicTitle(), 0.024f, "opensans_600", 0, mu.width() / W - 0.05f), mu.left / W + 0.02f, (mu.bottom - S(0.05f)) / H, 0.024f, "opensans_600", 0xFFFFFFFF, Paint.Align.LEFT, 0);
        fx(c, ffit(musicSub(), 0.024f, "opensans_400", 0, mu.width() / W - 0.05f), mu.left / W + 0.02f, (mu.bottom - S(0.02f)) / H, 0.024f, "opensans_400", 0xFFDDDDDD, Paint.Align.LEFT, 0);
        reg(mu.left, mu.top, mu.right, mu.bottom, A_MUSIC);
        appTile(c, 2, new RectF(cx[2], y1, cx[2] + T, y1 + T), org, true);
        // fila 3: cuatro pequeñas + fotos
        float y2 = y1 + step;
        appTile(c, 8, new RectF(cx[0], y2, cx[0] + sm, y2 + sm), 0xFFFEE401, false);
        appTile(c, 9, new RectF(cx[0] + sm + g, y2, cx[0] + T, y2 + sm), 0xFFF1891E, false);
        appTile(c, 10, new RectF(cx[0], y2 + sm + g, cx[0] + sm, y2 + T), 0xFFF1891E, false);
        appTile(c, 11, new RectF(cx[0] + sm + g, y2 + sm + g, cx[0] + T, y2 + T), 0xFFF1891E, false);
        RectF ph = new RectF(cx[1], y2, cx[2] + T, y2 + T);
        p.setAlpha(255);
        p.setShader(new RadialGradient(ph.left + ph.width() * 0.3f, ph.bottom, ph.width() * 0.8f, new int[]{0xFFF7A23B, 0xFFB8380F, 0xFF2A0E07}, new float[]{0, 0.45f, 1}, Shader.TileMode.CLAMP));
        c.drawRect(ph, p);
        p.setShader(null);
        icon(c, 19, ph.centerX() + ph.width() * 0.22f, ph.centerY(), T * 0.34f, 0xEEFFFFFF);
        fx(c, ffit(label(19), 0.024f, "opensans_400", 0, 0.3f), ph.left / W + 0.02f, (ph.top + S(0.04f)) / H, 0.024f, "opensans_400", 0xFFFFFFFF, Paint.Align.LEFT, 0);
        reg(ph.left, ph.top, ph.right, ph.bottom, 19);
        // fila 4
        float y3 = y2 + step;
        appTile(c, 3, new RectF(cx[0], y3, cx[0] + T, y3 + T), cyan, true);
        appTile(c, 4, new RectF(cx[1], y3, cx[1] + T, y3 + T), 0xFF4785FE, true);
        appTile(c, 12, new RectF(cx[2], y3, cx[2] + sm, y3 + sm), 0xFFF1891E, false);
        appTile(c, 13, new RectF(cx[2] + sm + g, y3, cx[2] + T, y3 + sm), 0xFFF1891E, false);
        appTile(c, 14, new RectF(cx[2], y3 + sm + g, cx[2] + sm, y3 + T), 0xFFF1891E, false);
        appTile(c, 15, new RectF(cx[2] + sm + g, y3 + sm + g, cx[2] + T, y3 + T), 0xFF698EE8, false);
        // fila 5: YouTube + avisos
        float y4 = y3 + step;
        appTile(c, 5, new RectF(cx[0], y4, cx[0] + T, y4 + T), 0xFFD61619, true);
        RectF nw = new RectF(cx[1], y4, cx[2] + T, y4 + T);
        String a0 = nT(0), x0 = nX(0);
        float lw = nw.width() / W - 0.04f;
        if (a0 == null) {
            fx(c, "Sin avisos nuevos", nw.left / W + 0.02f, (nw.top + S(0.05f)) / H, 0.022f, "opensans_400", 0xFFBBBBBB, Paint.Align.LEFT, 0);
        } else {
            fx(c, ffit(x0 == null ? "" : x0, 0.021f, "opensans_400", 0, lw), nw.left / W + 0.02f, (nw.top + S(0.03f)) / H, 0.021f, "opensans_400", 0xFFCFCFCF, Paint.Align.LEFT, 0);
            String l2 = nX(1) == null ? "" : nT(1) + ": " + nX(1);
            fx(c, ffit(l2, 0.021f, "opensans_400", 0, lw), nw.left / W + 0.02f, (nw.top + S(0.06f)) / H, 0.021f, "opensans_400", 0xFF9FB7D9, Paint.Align.LEFT, 0);
        }
        fx(c, "Avisos", nw.left / W + 0.0f, (nw.top + S(0.115f)) / H, 0.024f, "opensans_400", 0xFFFFFFFF, Paint.Align.LEFT, 0);
        fx(c, a0 == null ? "Todo al día" : ffit("Lee: " + a0, 0.021f, "opensans_400", 0, lw - 0.12f), nw.left / W + 0.12f, (nw.top + S(0.115f)) / H, 0.021f, "opensans_400", 0xFFDDDDDD, Paint.Align.LEFT, 0);
        RectF im = new RectF(nw.left + S(0.07f), nw.top + S(0.14f), nw.right - S(0.012f), nw.bottom - S(0.012f));
        p.setAlpha(255);
        p.setShader(new LinearGradient(im.left, im.top, im.right, im.bottom, 0xFFC9A93A, 0xFF7A6A1E, Shader.TileMode.CLAMP));
        c.drawRoundRect(im, S(0.008f), S(0.008f), p);
        p.setShader(null);
        bell(c, im.centerX(), im.centerY() - S(0.012f), S(0.05f), 0xFF1A1A1A);
        fx(c, data.notifs + (data.notifs == 1 ? " aviso nuevo" : " avisos nuevos"), im.centerX() / W, (im.centerY() + S(0.05f)) / H, 0.022f, "opensans_600", 0xFF1A1A1A, Paint.Align.CENTER, 0);
        reg(nw.left, nw.top, nw.right, nw.bottom, A_FEED);
        // fila 6
        float y5 = y4 + step;
        appTile(c, 6, new RectF(cx[0], y5, cx[0] + T, y5 + T), 0xFFC826FE, true);
        float sw4 = (2 * T + g - 3 * g) / 4f;
        int[] sc4 = {0xFF3DD2FE, 0xFFF4881C, 0xFFF4881C, 0xFF45CC78};
        int[] si4 = {16, 17, 7, 18};
        for (int q = 0; q < 4; q++) {
            float l = cx[1] + q * (sw4 + g);
            appTile(c, si4[q], new RectF(l, y5, l + sw4, y5 + sw4), sc4[q], false);
        }
        RectF cal = new RectF(cx[1], y5 + sw4 + g, cx[2] + T, y5 + sw4 + g + T);
        tile(c, cal, org);
        fx(c, timeStr(), cal.left / W + 0.025f, (cal.top + S(0.05f)) / H, 0.026f, "opensans_400", 0xFFFFFFFF, Paint.Align.LEFT, 0);
        fx(c, "Calendario", cal.left / W + 0.025f, (cal.bottom - S(0.025f)) / H, 0.026f, "opensans_400", 0xFFFFFFFF, Paint.Align.LEFT, 0);
        String dn = String.valueOf(data.day);
        fx(c, dn, (cal.right - S(0.02f)) / W, (cal.bottom - S(0.022f)) / H, 0.06f, "opensans_400", 0xFFFFFFFF, Paint.Align.RIGHT, 0);
        fx(c, data.weekdayShort.replace(".", ""), (cal.right - S(0.025f)) / W - fw(dn, 0.06f, "opensans_400", 0), (cal.bottom - S(0.025f)) / H, 0.026f, "opensans_400", 0xFFFFFFFF, Paint.Align.RIGHT, 0);
        reg(cal.left, cal.top, cal.right, cal.bottom, A_CAL);
        float y6 = y5 + T + g;
        RectF wn = new RectF(cx[0], y6, cx[0] + sm, y6 + sm);
        tile(c, wn, org);
        p.setColor(0xFFFFFFFF);
        float q0 = sm * 0.14f, gg = sm * 0.025f, wcx = wn.centerX(), wcy = wn.centerY();
        for (int a = 0; a < 2; a++)
            for (int b = 0; b < 2; b++)
                c.drawRect(wcx - q0 - gg + a * (q0 + 2 * gg), wcy - q0 - gg + b * (q0 + 2 * gg), wcx - gg + a * (q0 + 2 * gg), wcy - gg + b * (q0 + 2 * gg), p);
        reg(wn.left, wn.top, wn.right, wn.bottom, A_APPS);
        RectF se = new RectF(cx[0] + sm + g, y6, cx[0] + T, y6 + sm);
        tile(c, se, org);
        gear(c, se.centerX(), se.centerY(), sm * 0.2f, 0xFFFFFFFF);
        reg(se.left, se.top, se.right, se.bottom, A_SETTINGS);
    }

    private void gear(Canvas c, float cx, float cy, float s, int col) {
        p.setColor(col);
        for (int a = 0; a < 8; a++) {
            c.save();
            c.rotate(a * 45, cx, cy);
            c.drawRoundRect(cx - s * 0.22f, cy - s * 1.15f, cx + s * 0.22f, cy - s * 0.6f, s * 0.08f, s * 0.08f, p);
            c.restore();
        }
        c.drawCircle(cx, cy, s * 0.82f, p);
        p.setColor(0xFFF4881C);
        c.drawCircle(cx, cy, s * 0.36f, p);
    }

    // 33 · Cristal táctil
    private void glassCard(Canvas c, RectF b, float rad, int fill) {
        soft(c, b, rad, 0x30000000, S(0.03f), S(0.006f), S(0.02f));
        p.setColor(fill);
        c.drawRoundRect(b, rad, rad, p);
        st(0x99FFFFFF, S(0.003f));
        c.drawRoundRect(b, rad, rad, st);
    }

    private void drawNeoTactile(Canvas c) {
        if (!Bg.draw(c, Bg.userOr("s33", "h33"), W, H)) c.drawColor(0xFF7C8A98);
        p.setColor(0x26FFFFFF);
        c.drawRect(0, 0, W, H, p);
        int ink = 0xFF1E2530, gray = 0xFF8A97A6;
        // cabecera
        float ax = X(0.115f), ay = Y(0.066f), ar = S(0.042f);
        p.setAlpha(255);
        p.setShader(new LinearGradient(ax - ar, ay - ar, ax + ar, ay + ar, mix(data.accent, 0xFFFFFFFF, 0.3f), data.accent, Shader.TileMode.CLAMP));
        c.drawCircle(ax, ay, ar, p);
        p.setShader(null);
        fx(c, initialsOf(data.name), 0.115f, 0.0725f, 0.028f, "inter_700", 0xFFFFFFFF, Paint.Align.CENTER, 0);
        fx(c, ffit(data.name, 0.05f, "inter_700", 0, 0.6f), 0.17f, 0.0745f, 0.05f, "inter_700", ink, Paint.Align.LEFT, -0.01f);
        regF(0.05f, 0.04f, 0.75f, 0.1f, A_NAME);
        st(0xFF8C99A8, S(0.007f));
        for (int k = 0; k < 3; k++) c.drawLine(X(0.82f), Y(0.057f) + k * S(0.02f), X(0.89f), Y(0.057f) + k * S(0.02f), st);
        regF(0.78f, 0.04f, 0.95f, 0.1f, A_APPS);
        // botones
        RectF b1 = new RectF(X(0.1f), Y(0.132f), X(0.455f), Y(0.19f));
        glassCard(c, b1, b1.height() / 2f, 0xF2F4F7FB);
        fx(c, ffit(label(0), 0.037f, "inter_600", 0, 0.3f), b1.centerX() / W, (b1.centerY() + S(0.013f)) / H, 0.037f, "inter_600", ink, Paint.Align.CENTER, 0);
        reg(b1.left, b1.top, b1.right, b1.bottom, 0);
        RectF b2 = new RectF(X(0.515f), Y(0.132f), X(0.89f), Y(0.19f));
        soft(c, b2, b2.height() / 2f, 0x553D7CF5, S(0.03f), 0, S(0.02f));
        p.setAlpha(255);
        p.setShader(new LinearGradient(b2.left, 0, b2.right, 0, 0xFF3A78F2, 0xFF5B93F7, Shader.TileMode.CLAMP));
        c.drawRoundRect(b2, b2.height() / 2f, b2.height() / 2f, p);
        p.setShader(null);
        fx(c, ffit(label(1), 0.037f, "inter_600", 0, 0.32f), b2.centerX() / W, (b2.centerY() + S(0.013f)) / H, 0.037f, "inter_600", 0xFFFFFFFF, Paint.Align.CENTER, 0);
        reg(b2.left, b2.top, b2.right, b2.bottom, 1);
        // tarjeta del clima
        RectF dc = new RectF(X(0.1f), Y(0.224f), X(0.885f), Y(0.36f));
        glassCard(c, dc, S(0.04f), 0xEDECF1F7);
        fx(c, "Clima", 0.165f, 0.27f, 0.036f, "inter_600", ink, Paint.Align.LEFT, 0);
        chev(c, X(0.8f), Y(0.262f), S(0.018f), 0xFF3B4552, true);
        RectF fi = new RectF(X(0.15f), Y(0.3f), X(0.835f), Y(0.34f));
        p.setColor(0xFFD9DFE7);
        c.drawRoundRect(fi, fi.height() / 2f, fi.height() / 2f, p);
        String wl = data.hasWeather ? data.weatherDesc + " · " + data.temp + "°C" : "Toca para activar el clima";
        fx(c, ffit(wl, 0.03f, "inter_400", 0, 0.56f), 0.185f, (fi.centerY() + S(0.011f)) / H, 0.03f, "inter_400", gray, Paint.Align.LEFT, 0);
        chev(c, X(0.79f), fi.centerY(), S(0.013f), gray, true);
        reg(dc.left, dc.top, dc.right, dc.bottom, A_WEATHER);
        // tira de controles
        RectF ct = new RectF(X(0.1f), Y(0.392f), X(0.9f), Y(0.475f));
        soft(c, ct, S(0.035f), 0x40000000, S(0.025f), 0, S(0.015f));
        p.setColor(0xF0323E4B);
        c.drawRoundRect(ct, S(0.035f), S(0.035f), p);
        float[] cxs = {0.2f, 0.333f, 0.466f, 0.6f};
        for (int i = 0; i < 4; i++) {
            slotF(c, 2 + i, cxs[i], 0.4335f, 0.07f, 0xFFF2F5F8);
        }
        float rx = X(0.79f), ry = Y(0.4335f), rr2 = S(0.083f);
        for (int k = 4; k >= 1; k--) {
            st(al(0xFF35E6FF, 0.07f * k), S(0.006f) + k * S(0.012f));
            c.drawArc(new RectF(rx - rr2, ry - rr2, rx + rr2, ry + rr2), -90, 3.6f * data.batt, false, st);
        }
        st(0xFF8FF4FF, S(0.008f));
        c.drawArc(new RectF(rx - rr2, ry - rr2, rx + rr2, ry + rr2), -90, 3.6f * data.batt, false, st);
        st(0x3335E6FF, S(0.006f));
        c.drawCircle(rx, ry, rr2 * 0.72f, st);
        fx(c, String.valueOf(data.batt), 0.79f, 0.4335f + 0.0065f, 0.03f, "inter_600", 0xFF9FEFFF, Paint.Align.CENTER, 0);
        regF(0.7f, 0.39f, 0.9f, 0.48f, A_BATT);
        // volumen
        fx(c, "Volumen", 0.105f, 0.534f, 0.032f, "inter_500", 0xFFF2F5F8, Paint.Align.LEFT, 0);
        float vf = data.vol < 0 ? 0.4f : data.vol;
        float vl = X(0.105f), vr = X(0.585f), vy = Y(0.563f), vk = vl + (vr - vl) * vf;
        st(0x66DCE3EC, S(0.008f));
        c.drawLine(vl, vy, vr, vy, st);
        p.setAlpha(255);
        p.setShader(new LinearGradient(vl, 0, vk, 0, 0xFF2F6BFF, 0xFF6C9BFF, Shader.TileMode.CLAMP));
        st.setShader(p.getShader());
        st.setColor(0xFFFFFFFF);
        st.setStrokeWidth(S(0.008f));
        c.drawLine(vl, vy, vk, vy, st);
        st.setShader(null);
        p.setShader(null);
        soft(c, new RectF(vk - S(0.03f), vy - S(0.03f), vk + S(0.03f), vy + S(0.03f)), S(0.03f), 0x40000000, S(0.01f), 0, S(0.006f));
        circF(c, vk / W, vy / H, 0.03f, 0xFFF4F6F9);
        regF(0.07f, 0.54f, 0.62f, 0.59f, A_VOL);
        RectF tgl = new RectF(X(0.635f), Y(0.533f), X(0.885f), Y(0.591f));
        soft(c, tgl, tgl.height() / 2f, 0x553D7CF5, S(0.025f), 0, S(0.012f));
        p.setColor(data.playing ? 0xFF3A78F2 : 0xFF7E8C9B);
        c.drawRoundRect(tgl, tgl.height() / 2f, tgl.height() / 2f, p);
        float tkx = data.playing ? tgl.right - tgl.height() / 2f : tgl.left + tgl.height() / 2f;
        soft(c, new RectF(tkx - tgl.height() * 0.45f, tgl.centerY() - tgl.height() * 0.45f, tkx + tgl.height() * 0.45f, tgl.centerY() + tgl.height() * 0.45f), tgl.height() * 0.45f, 0x40000000, S(0.01f), 0, S(0.004f));
        circF(c, tkx / W, tgl.centerY() / H, tgl.height() * 0.45f / W, 0xFFF1F3F6);
        reg(tgl.left, tgl.top, tgl.right, tgl.bottom, A_PLAY);
        // canción
        fx(c, ffit(musicTitle(), 0.032f, "inter_500", 0, 0.75f), 0.105f, 0.624f, 0.032f, "inter_500", 0xFFF2F5F8, Paint.Align.LEFT, 0);
        regF(0.08f, 0.6f, 0.9f, 0.632f, A_MUSIC);
        float sl = X(0.105f), sr2 = X(0.875f), sy = Y(0.652f), sk = sl + (sr2 - sl) * progress();
        st(0x66DCE3EC, S(0.008f));
        c.drawLine(sl, sy, sr2, sy, st);
        p.setShader(new LinearGradient(sl, 0, Math.max(sl + 1, sk), 0, 0xFF2F6BFF, 0xFF7FE3FF, Shader.TileMode.CLAMP));
        st.setShader(p.getShader());
        st.setColor(0xFFFFFFFF);
        st.setStrokeWidth(S(0.008f));
        c.drawLine(sl, sy, Math.max(sl + 1, sk), sy, st);
        st.setShader(null);
        p.setShader(null);
        circF(c, sk / W, sy / H, 0.03f, 0xFFF4F6F9);
        long cur = data.dur > 0 ? (long) (data.dur * progress()) : 0;
        fx(c, mmss(cur), 0.105f, 0.688f, 0.028f, "inter_500", 0xFFDCE3EC, Paint.Align.LEFT, 0);
        fx(c, mmss(data.dur), 0.875f, 0.688f, 0.028f, "inter_500", 0xFFDCE3EC, Paint.Align.RIGHT, 0);
        st(0x88DCE3EC, S(0.003f));
        for (float t : new float[]{0.3f, 0.65f}) c.drawLine(X(t), Y(0.679f), X(t), Y(0.689f), st);
        regF(0.08f, 0.635f, 0.9f, 0.67f, A_SEEK);
        // ventana de accesos
        RectF md = new RectF(X(0.1f), Y(0.728f), X(0.885f), Y(0.945f));
        glassCard(c, md, S(0.04f), 0xF0E8ECF2);
        circF(c, 0.17f, 0.762f, 0.025f, data.accent);
        fx(c, initialsOf(data.name).substring(0, 1), 0.17f, 0.7665f, 0.022f, "inter_700", 0xFFFFFFFF, Paint.Align.CENTER, 0);
        fx(c, "Accesos", 0.215f, 0.7685f, 0.035f, "inter_600", ink, Paint.Align.LEFT, 0);
        fx(c, "···", 0.82f, 0.766f, 0.035f, "inter_700", 0xFF8A97A6, Paint.Align.CENTER, 0);
        for (int k = 0; k < 3; k++) {
            float y = 0.817f + k * 0.0475f;
            if (k > 0) {
                st(0x22000000, S(0.002f));
                c.drawLine(X(0.14f), Y(y - 0.024f), X(0.845f), Y(y - 0.024f), st);
            }
            icon(c, 6 + k, X(0.17f), Y(y), S(0.034f), 0xFF7E8A97);
            fx(c, ffit(label(6 + k), 0.03f, "inter_500", 0, 0.52f), 0.215f, y + 0.0055f, 0.03f, "inter_500", 0xFF6A7480, Paint.Align.LEFT, 0);
            chev(c, X(0.83f), Y(y), S(0.014f), 0xFF7E8A97, true);
            regF(0.1f, y - 0.023f, 0.885f, y + 0.023f, 6 + k);
        }
        // brillo cian del borde
        for (int k = 5; k >= 1; k--) {
            st.setShader(new LinearGradient(W * 0.3f, H * 0.4f, W, H, 0x0035E6FF, al(0xFF35E6FF, 0.09f * k), Shader.TileMode.CLAMP));
            st.setColor(0xFFFFFFFF);
            st.setStrokeWidth(S(0.004f) * k * 1.6f);
            c.drawRoundRect(S(0.004f), S(0.004f), W - S(0.004f), H - S(0.004f), S(0.08f), S(0.08f), st);
        }
        st.setShader(null);
    }

    private void chev(Canvas c, float cx, float cy, float s, int col, boolean down) {
        st(col, Math.max(d, s * 0.25f));
        float dy = down ? s * 0.4f : -s * 0.4f;
        c.drawLine(cx - s, cy - dy, cx, cy + dy, st);
        c.drawLine(cx, cy + dy, cx + s, cy - dy, st);
    }













    // 34 · Ondas oscuras
    private void drawSwirl(Canvas c) {
        if (!Bg.draw(c, Bg.userOr("s34", "h34"), W, H)) c.drawColor(0xFF141519);
        int wht = 0xFFF2F2F2;
        // clima: anillo amarillo con nube y lluvia
        float cx = X(0.295f), cy = Y(0.143f), R = S(0.068f);
        st(0xFFF3DD7A, S(0.009f));
        c.drawArc(new RectF(cx - R, cy - R, cx + R, cy + R), 115, 255, false, st);
        cloud(c, cx + S(0.006f), cy + S(0.004f), S(0.085f), 0xFFCFD2D8, true);
        st(0xFF46A8F0, S(0.0035f));
        for (int k = 0; k < 7; k++) {
            float x = cx - S(0.024f) + k * S(0.008f);
            c.drawLine(x, cy + S(0.03f), x, cy + S(0.047f), st);
        }
        String wl = data.hasWeather ? (data.temp + "° " + data.weatherDesc).toUpperCase() : "TOCA PARA VER EL CLIMA";
        fx(c, ffit(wl, 0.026f, "montserrat_600", 0.02f, 0.5f), 0.41f, 0.149f, 0.026f, "montserrat_600", wht, Paint.Align.LEFT, 0.02f);
        regF(0.2f, 0.1f, 0.95f, 0.19f, A_WEATHER);
        // hora y fecha
        String tm = hhmm() + (data.h24 ? "" : " " + data.ampm.toUpperCase().replace(".", ""));
        fx(c, tm, 0.215f, 0.262f, 0.033f, "sharetechmono_400", wht, Paint.Align.LEFT, 0.04f);
        p.setColor(wht);
        c.drawRect(X(0.215f), Y(0.274f), X(0.29f), Y(0.274f) + S(0.004f), p);
        regF(0.19f, 0.24f, 0.6f, 0.28f, A_CLOCK);
        String l1 = data.weekday.toUpperCase(), l2 = (data.day + " DE " + data.monthName).toUpperCase();
        float bs = Math.min(fshrink(l1, 0.08f, "sharetechmono_400", 0.02f, 0.62f), fshrink(l2, 0.08f, "sharetechmono_400", 0.02f, 0.62f));
        fx(c, l1, 0.215f, 0.324f, bs, "sharetechmono_400", wht, Paint.Align.LEFT, 0.02f);
        fx(c, l2, 0.215f, 0.365f, bs, "sharetechmono_400", wht, Paint.Align.LEFT, 0.02f);
        regF(0.19f, 0.29f, 0.85f, 0.37f, A_CAL);
        floor(X(0.215f), Y(0.324f) - txSize(bs) * 0.72f, X(0.215f) + fw(l1, bs, "sharetechmono_400", 0.02f) * W);
        c.drawRect(X(0.215f), Y(0.385f), X(0.24f), Y(0.385f) + S(0.003f), p);
        String s1 = (data.charging ? "ESTÁS CARGANDO Y LA BATERÍA VA EN" : "HOLA" + fnOr(" ").toUpperCase() + ", TU BATERÍA ESTÁ AL");
        fx(c, ffit(s1, 0.026f, "montserrat_500", 0, 0.6f), 0.215f, 0.404f, 0.026f, "montserrat_500", wht, Paint.Align.LEFT, 0);
        fx(c, data.batt + "%", 0.215f, 0.418f, 0.026f, "montserrat_500", wht, Paint.Align.LEFT, 0);
        regF(0.19f, 0.39f, 0.85f, 0.425f, A_BATT);
        // íconos
        float[] ix = {0.23f, 0.417f, 0.583f, 0.76f}, iy = {0.519f, 0.608f, 0.69f};
        for (int i = 0; i < 12; i++) cslotF(c, i, ix[i % 4], iy[i / 4], 0.13f);
        // ecualizador
        float el = X(0.348f), er = X(0.652f), eb = Y(0.803f);
        int nb = 22;
        float bw = (er - el) / nb;
        long tt = data.playing ? SystemClock.uptimeMillis() / 140 : 0;
        java.util.Random rnd = new java.util.Random(31 + tt);
        float pr = data.playing ? progress() : 0.35f;
        for (int k = 0; k < nb; k++) {
            float hgt = S(0.012f) + S(0.04f) * (data.playing ? rnd.nextFloat() : (float) (0.35 + 0.3 * Math.sin(k * 1.7)));
            p.setColor(k / (float) nb <= pr ? 0xFF3F63F2 : 0xFFF2F2F2);
            c.drawRect(el + k * bw + bw * 0.18f, eb - hgt, el + (k + 1) * bw - bw * 0.18f, eb, p);
        }
        regF(0.3f, 0.76f, 0.7f, 0.81f, A_MUSIC);
        String ttl = data.title == null ? "PON MÚSICA" : data.title.toUpperCase();
        fx(c, ffit(ttl, 0.035f, "montserrat_800", 0, 0.8f), 0.5f, 0.838f, 0.035f, "montserrat_800", wht, Paint.Align.CENTER, 0);
        fx(c, ffit(musicSub(), 0.028f, "montserrat_400", 0, 0.8f), 0.5f, 0.859f, 0.028f, "montserrat_400", 0xFFE0E0E0, Paint.Align.CENTER, 0);
        regF(0.1f, 0.815f, 0.9f, 0.865f, A_MUSIC);
        float by = Math.min(0.911f, (H - insetB) / H - 0.035f);
        float[] bx = {0.329f, 0.496f, 0.667f};
        int pur = 0xFF6F5BD9;
        for (int k = 0; k < 3; k++) {
            circF(c, bx[k], by, 0.036f, 0xFFF2F4F1);
            float gx = X(bx[k]), gy = Y(by), g = S(0.014f);
            st(pur, S(0.006f));
            if (k == 0) {
                c.drawLine(gx + g * 0.4f, gy - g, gx - g * 0.5f, gy, st);
                c.drawLine(gx - g * 0.5f, gy, gx + g * 0.4f, gy + g, st);
            } else if (k == 2) {
                c.drawLine(gx - g * 0.4f, gy - g, gx + g * 0.5f, gy, st);
                c.drawLine(gx + g * 0.5f, gy, gx - g * 0.4f, gy + g, st);
            } else if (data.playing) {
                c.drawLine(gx - g * 0.4f, gy - g, gx - g * 0.4f, gy + g, st);
                c.drawLine(gx + g * 0.4f, gy - g, gx + g * 0.4f, gy + g, st);
            } else {
                path.reset();
                path.moveTo(gx - g * 0.55f, gy - g);
                path.lineTo(gx + g * 0.85f, gy);
                path.lineTo(gx - g * 0.55f, gy + g);
                path.close();
                c.drawPath(path, st);
            }
        }
        regF(0.27f, by - 0.03f, 0.41f, by + 0.03f, A_PREV);
        regF(0.42f, by - 0.03f, 0.58f, by + 0.03f, A_PLAY);
        regF(0.59f, by - 0.03f, 0.73f, by + 0.03f, A_NEXT);
        if (!covered && data.playing && isShown()) Frames.later(this, 140);
    }

    // 35 · Pantalla partida
    private void drawSplitHero(Canvas c) {
        if (!Bg.draw(c, Bg.userOr("s35", "h35"), W, H)) {
            p.setAlpha(255);
            p.setShader(new LinearGradient(0, 0, W, H, 0xFF1F9C8A, 0xFFE24A5A, Shader.TileMode.CLAMP));
            c.drawRect(0, 0, W, H, p);
            p.setShader(null);
        }
        int wht = 0xFFFFFFFF;
        fx(c, two(data.day) + "/" + two(data.month + 1), 0.125f, 0.082f, 0.062f, "poppins_600", wht, Paint.Align.LEFT, 0);
        String wd = data.weekdayShort.replace(".", "").toUpperCase() + ".";
        fx(c, wd, 0.118f, 0.202f, fshrink(wd, 0.235f, "bebasneue_400", 0, 0.34f), "bebasneue_400", wht, Paint.Align.LEFT, 0);
        regF(0.08f, 0.04f, 0.47f, 0.21f, A_CAL);
        floor(X(0.12f), Y(0.202f) - S(0.16f), X(0.42f));
        p.setColor(wht);
        c.drawRect(X(0.127f), Y(0.284f), X(0.127f) + S(0.006f), Y(0.5f), p);
        String[] vl = {timeStr() + ampmS(), data.hasWeather ? data.weatherDesc.toLowerCase() + " con " + data.temp + "°C" : "toca para ver el clima",
                data.batt + "% · " + (data.charging ? "cargando" : "descargando")};
        float[] vx = {0.262f, 0.21f, 0.158f};
        float maxLen = (0.5f - 0.286f) * H / W;
        for (int k = 0; k < 3; k++) {
            c.save();
            c.rotate(90, X(vx[k]), Y(0.286f));
            float fs = fshrink(vl[k], 0.042f, "roboto_400", 0, maxLen);
            fx(c, vl[k], vx[k], 0.286f, fs, "roboto_400", wht, Paint.Align.LEFT, 0);
            c.restore();
        }
        regF(0.12f, 0.28f, 0.3f, 0.5f, A_WEATHER);
        float bottom = (H - insetB) / H - 0.035f, top0 = 0.601f;
        float step = Math.min(0.066f, (bottom - top0) / 5f);
        for (int i = 0; i < 6; i++) slotF(c, i, 0.15f, top0 + i * step, 0.075f, wht);
        // abecedario
        float a0 = 0.346f, a1 = Math.min(0.992f, (H - insetB) / H - 0.02f);
        float sp = (a1 - a0) / 26f;
        star(c, X(0.9375f), Y(a0) - S(0.012f), S(0.02f), wht);
        reg(X(0.88f), Y(a0 - sp * 0.5f), W, Y(a0 + sp * 0.5f), A_LETTER + 26);
        String abc = "ABCDEFGHIJKLMNOPRSTUVWYZ";
        String all = "ABCDEFGHIJKLMNOPQRSTUVWXYZ";
        for (int k = 0; k < abc.length(); k++) {
            float y = a0 + (k + 1) * sp * 26f / abc.length();
            String l = String.valueOf(abc.charAt(k));
            fx(c, l, 0.9375f, y, 0.04f, "josefinsans_400", wht, Paint.Align.CENTER, 0);
            reg(X(0.88f), Y(y - sp * 0.85f), W, Y(y + sp * 0.2f), A_LETTER + all.indexOf(l));
        }
    }

    private void star(Canvas c, float cx, float cy, float s, int col) {
        st(col, Math.max(d, s * 0.1f));
        path.reset();
        for (int k = 0; k < 10; k++) {
            double a = Math.toRadians(-90 + k * 36);
            float rr2 = k % 2 == 0 ? s * 0.55f : s * 0.24f;
            float px = cx + (float) Math.cos(a) * rr2, py = cy + (float) Math.sin(a) * rr2;
            if (k == 0) path.moveTo(px, py);
            else path.lineTo(px, py);
        }
        path.close();
        c.drawPath(path, st);
    }

    // 36 · Riel rojo
    private void drawRedRail(Canvas c) {
        c.drawColor(0xFF161616);
        float rw = X(0.19f);
        // foto con su leyenda
        RectF ph = new RectF(rw, 0, W, Y(0.375f));
        if (!Bg.drawIn(c, Bg.userOr("s36", "h36p"), ph)) {
            p.setColor(0xFF6E665C);
            c.drawRect(ph, p);
        }
        p.setAlpha(255);
        p.setShader(new LinearGradient(0, Y(0.3f), 0, Y(0.42f), 0x00161616, 0xFF262626, Shader.TileMode.CLAMP));
        c.drawRect(rw, Y(0.3f), W, Y(0.42f), p);
        p.setShader(new LinearGradient(0, Y(0.42f), 0, Y(0.56f), 0xFF262626, 0xFF141414, Shader.TileMode.CLAMP));
        c.drawRect(rw, Y(0.42f), W, Y(0.56f), p);
        p.setShader(null);
        p.setColor(0xFF141414);
        c.drawRect(rw, Y(0.56f), W, H, p);
        mesh(c, rw, Y(0.5f), W, H, S(0.008f), 0x0AFFFFFF);
        int red = 0xFFE25555, wht = 0xFFF5F5F5;
        // riel
        float[] cut = {0, 0.12f, 0.27f, 0.385f, 0.5f, 0.62f, 0.74f, 0.865f, 1f};
        for (int k = 0; k < 8; k++) {
            float t = k / 7f;
            p.setColor(mix(mix(0xFFE86A66, 0xFFC94A4A, Math.min(1f, t * 1.6f)), 0xFF3E1416, Math.max(0f, t - 0.35f) / 0.65f));
            c.drawRect(0, Y(cut[k]), rw, Y(cut[k + 1]), p);
            p.setColor(0x22000000);
            c.drawRect(0, Y(cut[k + 1]) - S(0.004f), rw, Y(cut[k + 1]), p);
        }
        p.setColor(0x26FFFFFF);
        c.drawRect(rw - S(0.004f), 0, rw, H, p);
        // avatar
        circF(c, 0.095f, 0.058f, 0.06f, 0xFFF7F7F7);
        circF(c, 0.095f, 0.058f, 0.052f, 0xFFE9E9E9);
        fx(c, initialsOf(data.name), 0.095f, 0.0645f, 0.04f, "ubuntu_500", 0xFFD94848, Paint.Align.CENTER, 0);
        fx(c, "+", 0.15f, 0.097f, 0.026f, "ubuntu_500", 0xFFF5F5F5, Paint.Align.CENTER, 0);
        regF(0, 0, 0.19f, 0.12f, A_NAME);
        // música
        float mx = X(0.095f), my = Y(0.18f), mr = S(0.042f);
        st(wht, S(0.006f));
        c.drawCircle(mx, my, mr, st);
        c.drawCircle(mx, my, mr * 0.35f, st);
        c.drawLine(mx + mr * 0.2f, my + mr * 0.2f, mx + mr * 1.05f, my - mr * 0.75f, st);
        chev(c, X(0.095f), Y(0.236f), S(0.012f), wht, true);
        regF(0, 0.12f, 0.19f, 0.27f, A_MUSIC);
        // apps
        c.drawCircle(X(0.095f), Y(0.31f), S(0.042f), st);
        p.setColor(wht);
        for (int a = 0; a < 3; a++)
            for (int b = 0; b < 2; b++) c.drawCircle(X(0.095f) + (a - 1) * S(0.018f), Y(0.31f) + (b - 0.5f) * S(0.018f), S(0.0055f), p);
        chev(c, X(0.095f), Y(0.36f), S(0.012f), wht, true);
        regF(0, 0.27f, 0.19f, 0.385f, A_APPS);
        // rodillo: personalizar
        float rx = X(0.095f), ry = Y(0.43f), q = S(0.012f);
        st(wht, S(0.006f));
        c.drawRoundRect(rx - q * 2.2f, ry - q * 1.4f, rx + q * 1.8f, ry + q * 0.2f, q * 0.4f, q * 0.4f, st);
        c.drawLine(rx + q * 1.8f, ry - q * 0.6f, rx + q * 2.6f, ry - q * 0.6f, st);
        c.drawLine(rx + q * 2.6f, ry - q * 0.6f, rx + q * 2.6f, ry + q * 1.0f, st);
        c.drawLine(rx + q * 2.6f, ry + q * 1.0f, rx, ry + q * 1.0f, st);
        p.setColor(wht);
        c.drawRect(rx - q * 0.4f, ry + q * 1.0f, rx + q * 0.4f, ry + q * 3.2f, p);
        chev(c, X(0.095f), Y(0.48f), S(0.012f), wht, true);
        regF(0, 0.385f, 0.19f, 0.5f, A_SETTINGS);
        // teléfono, mensajes, correo con su contador
        float[] sy = {0.56f, 0.68f, 0.805f};
        for (int i = 0; i < 3; i++) {
            slotF(c, i, 0.095f, sy[i], 0.07f, wht);
            Slot s = slot(i);
            fx(c, String.valueOf(s == null ? 0 : s.badge), 0.162f, sy[i] + 0.047f, 0.022f, "ubuntu_400", wht, Paint.Align.CENTER, 0);
            regF(0, sy[i] - 0.06f, 0.19f, sy[i] + 0.06f, i);
        }
        float pwy = Math.min(0.93f, (H - insetB) / H - 0.04f);
        st(wht, S(0.006f));
        c.drawArc(new RectF(X(0.095f) - S(0.03f), Y(pwy) - S(0.03f), X(0.095f) + S(0.03f), Y(pwy) + S(0.03f)), -60, 300, false, st);
        c.drawLine(X(0.095f), Y(pwy) - S(0.04f), X(0.095f), Y(pwy) - S(0.005f), st);
        regF(0, 0.865f, 0.19f, 1f, A_BATT);
        // encabezado sobre la foto
        String dl = data.weekday + ", " + data.day + " de " + data.monthName.toLowerCase();
        fx(c, ffit(dl, 0.03f, "ubuntu_400", 0, 0.5f), 0.758f, 0.072f, 0.03f, "ubuntu_400", red, Paint.Align.RIGHT, 0);
        String wl = data.hasWeather ? data.weatherDesc.toLowerCase() + ", " + data.temp + "°C" : "toca para ver el clima";
        fx(c, ffit(wl, 0.03f, "ubuntu_400", 0, 0.5f), 0.758f, 0.09f, 0.03f, "ubuntu_400", red, Paint.Align.RIGHT, 0);
        regF(0.25f, 0.05f, 0.76f, 0.1f, A_WEATHER);
        String hm = hhmm();
        fx(c, hm, 0.77f, 0.096f, fshrink(hm, 0.088f, "ubuntu_300", 0, 0.2f), "ubuntu_300", red, Paint.Align.LEFT, 0);
        regF(0.76f, 0.045f, 1f, 0.105f, A_CLOCK);
        fx(c, "Alarma", 0.84f, 0.128f, 0.029f, "ubuntu_400", wht, Paint.Align.RIGHT, 0);
        fx(c, data.alarm == null ? "Sin alarma" : data.alarm, 0.84f, 0.146f, 0.029f, "ubuntu_400", wht, Paint.Align.RIGHT, 0);
        float ax = X(0.91f), ay = Y(0.137f);
        st(red, S(0.006f));
        c.drawCircle(ax, ay, S(0.03f), st);
        c.drawLine(ax, ay, ax, ay - S(0.015f), st);
        c.drawLine(ax, ay, ax + S(0.011f), ay + S(0.004f), st);
        regF(0.5f, 0.107f, 1f, 0.157f, A_CLOCK);
        String src = nT(0) == null ? "Avisos" : data.nApp[0];
        fx(c, ffit(src, 0.031f, "ubuntu_400", 0, 0.5f), 0.94f, 0.18f, 0.031f, "ubuntu_400", wht, Paint.Align.RIGHT, 0);
        String body = nT(0) == null ? "No tienes avisos nuevos. Todo al día." : nT(0) + ": " + nX(0);
        String[] ln = wrap(body, 0.022f, "ubuntu_400", 0.6f, 2);
        for (int k = 0; k < ln.length; k++) fx(c, ln[k], 0.94f, 0.199f + k * 0.0165f, 0.022f, "ubuntu_400", wht, Paint.Align.RIGHT, 0);
        if (nT(0) != null) fx(c, ago(0), 0.94f, 0.199f + ln.length * 0.0165f, 0.02f, "ubuntu_400", wht, Paint.Align.RIGHT, 0);
        regF(0.25f, 0.16f, 1f, 0.25f, A_FEED);
        chev(c, X(0.84f), Y(0.27f), S(0.014f), red, false);
        chev(c, X(0.9f), Y(0.27f), S(0.014f), wht, true);
        regF(0.8f, 0.25f, 0.95f, 0.29f, A_FEED);
        st(wht, S(0.005f));
        c.drawArc(new RectF(X(0.73f) - S(0.022f), Y(0.31f) - S(0.022f), X(0.73f) + S(0.022f), Y(0.31f) + S(0.022f)), 20, 300, false, st);
        regF(0.69f, 0.29f, 0.77f, 0.33f, A_WEATHER);
        c.drawCircle(X(0.83f), Y(0.31f), S(0.024f), st);
        c.drawLine(X(0.806f), Y(0.31f), X(0.854f), Y(0.31f), st);
        c.drawOval(new RectF(X(0.83f) - S(0.011f), Y(0.31f) - S(0.024f), X(0.83f) + S(0.011f), Y(0.31f) + S(0.024f)), st);
        regF(0.79f, 0.29f, 0.87f, 0.33f, A_SEARCH);
        st(red, S(0.005f));
        c.drawCircle(X(0.91f), Y(0.31f), S(0.024f), st);
        fx(c, String.valueOf(data.notifs), 0.91f, 0.316f, 0.024f, "ubuntu_400", wht, Paint.Align.CENTER, 0);
        regF(0.87f, 0.29f, 0.96f, 0.33f, A_FEED);
        // búsqueda
        RectF sb = new RectF(X(0.225f), Y(0.405f), X(0.955f), Y(0.478f));
        p.setColor(0xFF2D2D2D);
        c.drawRoundRect(sb, sb.height() / 2f, sb.height() / 2f, p);
        st(0x33FFFFFF, S(0.003f));
        c.drawRoundRect(sb, sb.height() / 2f, sb.height() / 2f, st);
        fx(c, "Buscar en Google", 0.29f, 0.452f, 0.045f, "ubuntu_400", red, Paint.Align.LEFT, 0);
        regF(0.225f, 0.405f, 0.78f, 0.478f, A_SEARCH);
        st(wht, S(0.005f));
        float vx0 = X(0.79f);
        float[] vh = {0.022f, 0.032f, 0.044f, 0.032f};
        for (int k = 0; k < 4; k++) {
            float x = vx0 + k * S(0.03f), h2 = S(vh[k]) / 2f;
            c.drawRoundRect(x - S(0.011f), Y(0.4415f) - h2, x + S(0.011f), Y(0.4415f) + h2, S(0.011f), S(0.011f), st);
        }
        regF(0.78f, 0.405f, 0.955f, 0.478f, A_VOICE);
        // último aviso
        String t2 = nT(1) == null ? "Aura está al día" : nT(1) + " · " + data.nApp[1];
        fx(c, ffit(t2, 0.029f, "ubuntu_400", 0, 0.58f), 0.255f, 0.537f, 0.029f, "ubuntu_400", wht, Paint.Align.LEFT, 0);
        fx(c, ffit(nX(1) == null ? "Toca para ver tus avisos." : nX(1), 0.021f, "ubuntu_400", 0, 0.58f), 0.255f, 0.553f, 0.021f, "ubuntu_400", 0xFFBDBDBD, Paint.Align.LEFT, 0);
        bell(c, X(0.9f), Y(0.545f), S(0.04f), red);
        regF(0.22f, 0.515f, 0.96f, 0.565f, A_FEED);
        // batería
        fx(c, "Batería", 0.84f, 0.613f, 0.029f, "ubuntu_400", wht, Paint.Align.RIGHT, 0);
        fx(c, data.charging ? "cargando ahora" : "desconectado del cargador", 0.84f, 0.631f, 0.022f, "ubuntu_400", wht, Paint.Align.RIGHT, 0);
        float bxx = X(0.9f), byy = Y(0.62f), br = S(0.04f);
        st(0x33FFFFFF, S(0.007f));
        c.drawCircle(bxx, byy, br, st);
        st.setShader(new SweepGradient(bxx, byy, 0xFFE25555, 0xFFF0A040));
        st.setColor(0xFFFFFFFF);
        c.drawArc(new RectF(bxx - br, byy - br, bxx + br, byy + br), -90, 3.6f * data.batt, false, st);
        st.setShader(null);
        fx(c, data.batt + "%", 0.9f, 0.6265f, 0.022f, "ubuntu_500", wht, Paint.Align.CENTER, 0);
        regF(0.5f, 0.59f, 0.96f, 0.65f, A_BATT);
        // fiestas
        fx(c, "Festivos", 0.94f, 0.686f, 0.042f, "ubuntu_400", red, Paint.Align.RIGHT, 0);
        java.util.Calendar o = java.util.Calendar.getInstance();
        o.set(data.year, data.month, data.day);
        String[] wn = {"Dom", "Lun", "Mar", "Mié", "Jue", "Vie", "Sáb"};
        int shown = 0;
        float evy = 0.717f, lim = (H - insetB) / H - 0.01f;
        for (int gday = 0; gday < 370 && shown < 3; gday++) {
            int mo = o.get(java.util.Calendar.MONTH) + 1, dd = o.get(java.util.Calendar.DAY_OF_MONTH);
            for (int f = 0; f < LockStylesView.FIESTAS.length && shown < 3; f++) {
                if (LockStylesView.FIESTAS[f][0] != mo || LockStylesView.FIESTAS[f][1] != dd) continue;
                if (Y(evy + 0.06f) > H * lim) break;
                fx(c, ffit(LockStylesView.FIESTA_N[f], 0.032f, "ubuntu_400", 0, 0.7f), 0.94f, evy, 0.032f, "ubuntu_400", wht, Paint.Align.RIGHT, 0);
                fx(c, "Festivo en Colombia", 0.94f, evy + 0.021f, 0.032f, "ubuntu_400", wht, Paint.Align.RIGHT, 0);
                fx(c, wn[o.get(java.util.Calendar.DAY_OF_WEEK) - 1] + ", " + dd + " " + MES[mo - 1], 0.94f, evy + 0.039f, 0.022f, "ubuntu_400", wht, Paint.Align.RIGHT, 0);
                fx(c, "Todo el día", 0.94f, evy + 0.054f, 0.018f, "ubuntu_400", wht, Paint.Align.RIGHT, 0);
                evy += 0.08f;
                shown++;
            }
            o.add(java.util.Calendar.DAY_OF_MONTH, 1);
        }
        regF(0.3f, 0.66f, 0.96f, Math.min(evy, 0.98f), A_CAL);
    }

    static final String[] MES = {"ene", "feb", "mar", "abr", "may", "jun", "jul", "ago", "sep", "oct", "nov", "dic"};

    /** Parte un texto en renglones que quepan en maxF. */
    private String[] wrap(String s, float fsz, String font, float maxF, int maxLines) {
        java.util.List<String> out = new java.util.ArrayList<>();
        String[] w = s.split(" ");
        StringBuilder cur = new StringBuilder();
        for (String word : w) {
            String t = cur.length() == 0 ? word : cur + " " + word;
            if (fw(t, fsz, font, 0) <= maxF) cur = new StringBuilder(t);
            else {
                if (cur.length() > 0) out.add(cur.toString());
                cur = new StringBuilder(word);
                if (out.size() == maxLines) break;
            }
        }
        if (out.size() < maxLines && cur.length() > 0) out.add(cur.toString());
        if (out.size() > maxLines) out = out.subList(0, maxLines);
        String[] r = out.toArray(new String[0]);
        if (r.length > 0) r[r.length - 1] = ffit(r[r.length - 1], fsz, font, 0, maxF);
        return r;
    }

    // 37 · Katana
    private void drawKatana(Canvas c) {
        if (!Bg.draw(c, Bg.userOr("s37", "h37"), W, H)) c.drawColor(0xFF0C0C0C);
        int wht = 0xFFFFFFFF;
        String h = two(data.h24 ? data.hour : (data.hour % 12 == 0 ? 12 : data.hour % 12));
        float hs = fshrink(h, 0.255f, "inter_800", -0.04f, 0.29f);
        fx(c, h, 0.358f, 0.154f, hs, "inter_800", wht, Paint.Align.RIGHT, -0.04f);
        p.setColor(wht);
        c.drawRect(X(0.374f), Y(0.075f), X(0.374f) + S(0.005f), Y(0.165f), p);
        circF(c, 0.415f, 0.0765f, 0.01f, 0xFFF5C518);
        fx(c, data.hasWeather ? data.temp + "°" : "--°", 0.433f, 0.083f, 0.03f, "inter_700", wht, Paint.Align.LEFT, 0);
        regF(0.38f, 0.06f, 0.6f, 0.09f, A_WEATHER);
        fx(c, mm(), 0.393f, 0.137f, 0.11f, "inter_800", 0xFF8A8A8A, Paint.Align.LEFT, 0);
        if (!data.h24) {
            RectF pl = new RectF(X(0.393f), Y(0.142f), X(0.5f), Y(0.162f));
            p.setColor(wht);
            c.drawRoundRect(pl, pl.height() / 2f, pl.height() / 2f, p);
            fx(c, data.ampm.toUpperCase().replace(".", "").replace(" ", ""), pl.centerX() / W, (pl.centerY() + S(0.01f)) / H, 0.028f, "inter_600", 0xFF111111, Paint.Align.CENTER, 0);
        }
        regF(0.05f, 0.05f, 0.52f, 0.17f, A_CLOCK);
        floor(X(0.12f), Y(0.075f), X(0.35f));
        String wd = data.weekday.toUpperCase();
        fx(c, wd, 0.07f, 0.184f, fshrink(wd, 0.046f, "montserrat_800", 0, 0.45f), "montserrat_800", wht, Paint.Align.LEFT, 0);
        fx(c, (data.day + " " + data.monthName + " " + data.year).toUpperCase(), 0.07f, 0.205f, 0.027f, "montserrat_700", wht, Paint.Align.LEFT, 0);
        regF(0.05f, 0.165f, 0.52f, 0.215f, A_CAL);
        float bottom = (H - insetB) / H - 0.045f, y2 = Math.min(0.92f, bottom);
        float[] ix = {0.11f, 0.27f, 0.42f}, iy = {y2 - 0.13f, y2 - 0.065f, y2};
        for (int i = 0; i < 9; i++) {
            float cx = X(ix[i % 3]), cy = Y(iy[i / 3]), s = S(0.108f);
            soft(c, new RectF(cx - s / 2, cy - s / 2, cx + s / 2, cy + s / 2), s / 2, 0x55000000, S(0.012f), 0, S(0.008f));
            c.save();
            path.reset();
            path.addCircle(cx, cy, s / 2f, Path.Direction.CW);
            c.clipPath(path);
            circF(c, ix[i % 3], iy[i / 3], 0.054f, 0xFFF4F4F4);
            cicon(c, i, cx, cy, s * 1.02f);
            c.restore();
            st(0x66FFFFFF, S(0.003f));
            c.drawCircle(cx, cy, s / 2f, st);
            slotReg(i, cx, cy, s * 0.6f);
        }
    }

    /** Malla fina (textura de tela) con líneas muy suaves. */
    private void mesh(Canvas c, float l, float t, float rr2, float b, float g, int col) {
        st(col, Math.max(1f, d * 0.4f));
        st.setStrokeCap(Paint.Cap.BUTT);
        for (float x = l; x <= rr2; x += g) c.drawLine(x, t, x, b, st);
        for (float y = t; y <= b; y += g) c.drawLine(l, y, rr2, y, st);
        st.setStrokeCap(Paint.Cap.ROUND);
    }

    // 38 · Rosa
    private void drawRose(Canvas c) {
        float split = X(0.487f), dockTop = Y(0.765f);
        c.drawColor(0xFF373737);
        RectF ill = new RectF(0, 0, split, dockTop);
        p.setColor(0xFFFFFFFF);
        c.drawRect(ill, p);
        if (!Bg.drawIn(c, Bg.userOr("s38", "h38p"), ill)) {
            p.setColor(0xFF8D9294);
            c.drawRect(ill, p);
        }
        // panel derecho con malla
        p.setColor(0xFF363636);
        c.drawRect(split, 0, W, dockTop, p);
        mesh(c, split, 0, W, dockTop, S(0.0075f), 0x14000000);
        mesh(c, split + S(0.0037f), S(0.0037f), W, dockTop, S(0.0075f), 0x0AFFFFFF);
        p.setColor(0xFF66737A);
        c.drawRect(split, 0, split + S(0.007f), dockTop, p);
        int wht = 0xFFFFFFFF;
        String h = two(data.h24 ? data.hour : (data.hour % 12 == 0 ? 12 : data.hour % 12)), m0 = mm();
        float hsz = 0.205f, msz = 0.1f;
        float tot = fw(h, hsz, "montserrat_800", -0.03f) + 0.012f + Math.max(0.12f, fw(m0, msz, "montserrat_800", -0.02f));
        if (tot > 0.415f) { hsz *= 0.415f / tot; msz *= 0.415f / tot; }
        fx(c, h, 0.555f, 0.139f, hsz, "montserrat_800", wht, Paint.Align.LEFT, -0.03f);
        float hx = 0.555f + fw(h, hsz, "montserrat_800", -0.03f) + 0.012f;
        float pw = Math.min(0.125f, Math.max(0.09f, fw(m0, msz, "montserrat_800", -0.02f)));
        RectF pill = new RectF(X(hx + 0.004f), Y(0.07f), X(hx + 0.004f + pw), Y(0.0905f));
        p.setColor(0xFF2E4A39);
        c.drawRoundRect(pill, pill.height() / 2f, pill.height() / 2f, p);
        p.setAlpha(255);
        p.setShader(new LinearGradient(pill.left, 0, pill.right, 0, 0xFFB9FFCB, 0xFF8BF3A8, Shader.TileMode.CLAMP));
        c.drawRoundRect(pill.left, pill.top, pill.left + Math.max(pill.height(), pill.width() * data.batt / 100f), pill.bottom, pill.height() / 2f, pill.height() / 2f, p);
        p.setShader(null);
        regF(hx, 0.065f, hx + 0.13f, 0.1f, A_BATT);
        fx(c, m0, hx, 0.139f, msz, "montserrat_800", wht, Paint.Align.LEFT, -0.02f);
        regF(0.5f, 0.06f, 0.97f, 0.145f, A_CLOCK);
        floor(X(0.56f), Y(0.139f) - txSize(hsz) * 0.72f, X(0.95f));
        // textos verticales
        String big = (ordinal(data.day) + "  —  " + MES[data.month]).toUpperCase();
        vtext(c, big, 0.618f, 0.39f, 0.044f, "montserrat_700", wht, 0.35f, 0.225f);
        vtext(c, ("¡Hola" + fnOr(", ") + "!").toUpperCase(), 0.652f, 0.39f, 0.02f, "montserrat_600", 0xFFBDBDBD, 0.5f, 0.225f);
        vtext(c, data.weekdayShort.replace(".", "").toUpperCase(), 0.727f, 0.245f, 0.044f, "montserrat_700", wht, 0.35f, 0.1f);
        regF(0.57f, 0.16f, 0.76f, 0.4f, A_CAL);
        // Google
        gLogo(c, X(0.585f), Y(0.494f), S(0.045f));
        p.setColor(0xFF8F8F8F);
        c.drawRect(X(0.584f), Y(0.515f), X(0.584f) + S(0.004f), Y(0.553f), p);
        fx(c, "Busca", 0.562f, 0.6f, 0.055f, "poppins_600", wht, Paint.Align.LEFT, 0);
        fx(c, "con", 0.562f, 0.639f, 0.048f, "poppins_500", 0xFFA9A9A9, Paint.Align.LEFT, 0);
        fx(c, "Google", 0.562f + fw("con ", 0.048f, "poppins_500", 0), 0.639f, 0.055f, "poppins_600", wht, Paint.Align.LEFT, 0);
        regF(0.5f, 0.46f, 0.98f, 0.66f, A_SEARCH);
        // dock
        p.setAlpha(255);
        p.setShader(new LinearGradient(0, dockTop, 0, H, 0xFF4A4A4A, 0xFF3A3A3A, Shader.TileMode.CLAMP));
        c.drawRect(0, dockTop, W, H, p);
        p.setShader(null);
        p.setColor(0x40000000);
        c.drawRect(0, dockTop, W, dockTop + S(0.012f), p);
        float bottom = (H - insetB) / H - 0.045f, r2 = Math.min(0.92f, bottom), r1 = r2 - 0.09f;
        float[] dx = {0.098f, 0.296f, 0.49f, 0.68f, 0.88f};
        for (int i = 0; i < 10; i++) {
            float fx0 = dx[i % 5], fy0 = i < 5 ? r1 : r2;
            slotF(c, i, fx0, fy0, 0.092f, wht);
        }
    }

    private String ordinal(int n) {
        String[] o = {"", "1RO", "2DO", "3RO", "4TO", "5TO", "6TO", "7MO", "8VO", "9NO", "10MO"};
        return n >= 1 && n <= 10 ? o[n] : String.valueOf(n);
    }

    /** Texto vertical que se lee de abajo hacia arriba; se encoge para caber entre yBottom y yTop. */
    private void vtext(Canvas c, String s, float fx0, float yBottom, float fsz, String font, int col, float sp, float yTop) {
        float maxLen = (yBottom - yTop) * H / W;
        float f = fshrink(s, fsz, font, sp, maxLen);
        s = ffit(s, f, font, sp, maxLen);
        c.save();
        c.rotate(-90, X(fx0), Y(yBottom));
        fx(c, s, fx0, yBottom, f, font, col, Paint.Align.LEFT, sp);
        c.restore();
    }

    private void gLogo(Canvas c, float cx, float cy, float s) {
        float rr2 = s * 0.42f;
        RectF b = new RectF(cx - rr2, cy - rr2, cx + rr2, cy + rr2);
        st.setStrokeCap(Paint.Cap.BUTT);
        float sw = s * 0.17f;
        int[] cols = {0xFFEA4335, 0xFFFBBC05, 0xFF34A853, 0xFF4285F4};
        float[] st0 = {-150, 150, 60, -15};
        float[] sw0 = {110, 60, 90, -0};
        st(cols[0], sw);
        st.setStrokeCap(Paint.Cap.BUTT);
        c.drawArc(b, -140, 95, false, st);
        st.setColor(cols[1]);
        c.drawArc(b, 150, 70, false, st);
        st.setColor(cols[2]);
        c.drawArc(b, 45, 105, false, st);
        st.setColor(cols[3]);
        c.drawArc(b, 0, 45, false, st);
        p.setColor(cols[3]);
        c.drawRect(cx, cy - sw / 2f, cx + rr2 + sw / 2f, cy + sw / 2f, p);
        st.setStrokeCap(Paint.Cap.ROUND);
    }

    // 39 · Pelirroja
    private void widgetBox(Canvas c, float l, float t, float rr2, float b) {
        RectF wb = new RectF(X(l), Y(t), X(rr2), Y(b));
        p.setColor(0xFF1B1B1B);
        c.drawRoundRect(wb, S(0.04f), S(0.04f), p);
    }

    private void drawRedHair(Canvas c) {
        float split = X(0.488f);
        c.drawColor(0xFF0F0F0F);
        RectF ph = new RectF(split, 0, W, H);
        if (!Bg.drawIn(c, Bg.userOr("s39", "h39p"), ph)) {
            p.setColor(0xFF3A0B0B);
            c.drawRect(ph, p);
        }
        p.setAlpha(255);
        p.setShader(new LinearGradient(split - S(0.03f), 0, split + S(0.05f), 0, 0xFF0F0F0F, 0x000F0F0F, Shader.TileMode.CLAMP));
        c.drawRect(split - S(0.03f), 0, split + S(0.05f), H, p);
        p.setShader(null);
        p.setColor(0xFF0F0F0F);
        c.drawRect(0, 0, split - S(0.03f), H, p);
        int wht = 0xFFFFFFFF, lab = 0xFFE6E6E6;
        // reloj analógico (esfera cuadrada como el widget de referencia)
        final float L = 0.065f, R0 = 0.355f, CX = (L + R0) / 2f;
        float cx = X(CX), cy = Y(0.13f), R = S((R0 - L) / 2f);
        p.setColor(0xFF000000);
        c.drawRoundRect(cx - R, cy - R, cx + R, cy + R, S(0.045f), S(0.045f), p);
        st(0xFF2A2A2A, S(0.003f));
        c.drawRoundRect(cx - R, cy - R, cx + R, cy + R, S(0.045f), S(0.045f), st);
        // esfera redonda limpia: marcas en el borde, números pequeños bien adentro (no se cruzan)
        int redA = 0xFFE53935;
        for (int k = 0; k < 60; k++) {
            double a = Math.toRadians(k * 6);
            float sx = (float) Math.sin(a), cy0 = (float) -Math.cos(a);
            boolean hr = k % 5 == 0;
            float o = R * 0.9f, in = o - R * (hr ? 0.12f : 0.05f);
            st(hr ? wht : 0xFF6E6E6E, S(hr ? 0.0055f : 0.0025f));
            c.drawLine(cx + sx * in, cy + cy0 * in, cx + sx * o, cy + cy0 * o, st);
        }
        for (int k = 1; k <= 12; k++) {
            double a = Math.toRadians(k * 30);
            float sx = (float) Math.sin(a), cy0 = (float) -Math.cos(a), rr0 = R * 0.6f;
            boolean big = k % 3 == 0;
            float fs0 = big ? 0.032f : 0.024f;
            fx(c, String.valueOf(k), (cx + sx * rr0) / W, (cy + cy0 * rr0) / H + txSize(fs0) * 0.36f / H, fs0, big ? "inter_700" : "inter_500", big ? wht : 0xFFB8B8B8, Paint.Align.CENTER, 0);
        }
        double ha = Math.toRadians((data.hour % 12 + data.minute / 60f) * 30), ma = Math.toRadians(data.minute * 6);
        st(wht, S(0.012f));
        c.drawLine(cx, cy, cx + (float) Math.sin(ha) * R * 0.45f, cy - (float) Math.cos(ha) * R * 0.45f, st);
        st(wht, S(0.0065f));
        c.drawLine(cx, cy, cx + (float) Math.sin(ma) * R * 0.74f, cy - (float) Math.cos(ma) * R * 0.74f, st);
        circF(c, CX, 0.13f, 0.012f, redA);
        circF(c, CX, 0.13f, 0.0045f, 0xFF000000);
        fx(c, "Reloj", CX, 0.21f, 0.024f, "inter_600", lab, Paint.Align.CENTER, 0);
        regF(L, 0.06f, R0, 0.215f, A_CLOCK);
        // calendario
        widgetBox(c, L, 0.24f, R0, 0.372f);
        fx(c, data.monthName, 0.09f, 0.257f, 0.02f, "inter_700", 0xFFE53935, Paint.Align.LEFT, 0);
        String[] wn = {"L", "M", "M", "J", "V", "S", "D"};
        float cw = 0.037f, c0 = 0.1f;
        for (int k = 0; k < 7; k++) fx(c, wn[k], c0 + cw * k, 0.274f, 0.02f, "inter_500", 0xFF8A8A8A, Paint.Align.CENTER, 0);
        java.util.Calendar q = java.util.Calendar.getInstance();
        q.set(data.year, data.month, 1);
        int off = (q.get(java.util.Calendar.DAY_OF_WEEK) + 5) % 7, days = q.getActualMaximum(java.util.Calendar.DAY_OF_MONTH);
        int rows = (off + days + 6) / 7;
        float rs = rows > 5 ? 0.0136f : 0.0163f;
        for (int dd = 1; dd <= days; dd++) {
            int cell = off + dd - 1;
            float fx0 = c0 + cw * (cell % 7), fy0 = 0.291f + (cell / 7) * rs;
            if (dd == data.day) circF(c, fx0, fy0 - 0.0035f, 0.0155f, wht);
            fx(c, String.valueOf(dd), fx0, fy0, 0.02f, "inter_600", dd == data.day ? 0xFF111111 : 0xFFD8D8D8, Paint.Align.CENTER, 0);
        }
        fx(c, "Calendario", CX, 0.388f, 0.024f, "inter_600", lab, Paint.Align.CENTER, 0);
        regF(L, 0.235f, R0, 0.395f, A_CAL);
        // clima
        widgetBox(c, L, 0.42f, R0, 0.548f);
        if (rainy()) cloud(c, X(CX), Y(0.457f), S(0.07f), 0xFFDDDDDD, true);
        else {
            p.setAlpha(255);
            p.setShader(new RadialGradient(X(CX + 0.012f), Y(0.452f), S(0.04f), 0xFFFFD84A, 0xFFF2B01E, Shader.TileMode.CLAMP));
            c.drawCircle(X(CX + 0.012f), Y(0.452f), S(0.04f), p);
            p.setShader(null);
            cloud(c, X(CX - 0.012f), Y(0.462f), S(0.045f), 0xFFF4F4F4, true);
        }
        fx(c, data.weekdayShort.replace(".", "").toUpperCase(), 0.085f, 0.501f, 0.022f, "inter_700", 0xFFDADADA, Paint.Align.LEFT, 0);
        fx(c, data.hasWeather ? data.temp + "°" : "--°", 0.082f, 0.528f, 0.075f, "inter_600", wht, Paint.Align.LEFT, 0);
        fx(c, ffit(data.hasWeather ? data.weatherDesc : "Sin datos", 0.02f, "inter_400", 0, 0.16f), 0.085f, 0.541f, 0.02f, "inter_400", 0xFF7A7A7A, Paint.Align.LEFT, 0);
        for (int k = 0; k < 4; k++) {
            float y = 0.496f + k * 0.0118f;
            fx(c, dayName(k + 1).substring(0, 1), 0.285f, y, 0.0195f, "inter_600", 0xFF8A8A8A, Paint.Align.CENTER, 0);
            fx(c, dayMax(k + 1), 0.342f, y, 0.0195f, "inter_600", wht, Paint.Align.RIGHT, 0);
        }
        fx(c, "Clima", CX, 0.566f, 0.024f, "inter_600", lab, Paint.Align.CENTER, 0);
        regF(L, 0.415f, R0, 0.575f, A_WEATHER);
        // música
        widgetBox(c, L, 0.598f, R0, 0.724f);
        circF(c, 0.1f, 0.612f, 0.011f, 0xFF1ED760);
        st(0xFF0F0F0F, S(0.0025f));
        for (int k = 0; k < 3; k++) c.drawArc(new RectF(X(0.1f) - S(0.006f + k * 0f), Y(0.612f) - S(0.004f) + S(0.0035f) * k, X(0.1f) + S(0.006f), Y(0.612f) + S(0.006f) + S(0.0035f) * k), 200, 140, false, st);
        fx(c, ffit(musicApp(), 0.021f, "inter_600", 0, 0.17f), 0.34f, 0.616f, 0.021f, "inter_600", 0xFFBDBDBD, Paint.Align.RIGHT, 0);
        fx(c, ffit(musicSub(), 0.0195f, "inter_500", 0, 0.26f), CX, 0.634f, 0.0195f, "inter_500", 0xFF2FA866, Paint.Align.CENTER, 0);
        String[] tl = wrap(musicTitle(), 0.021f, "inter_700", 0.26f, 2);
        for (int k = 0; k < tl.length; k++) fx(c, tl[k], CX, 0.648f + k * 0.0115f, 0.021f, "inter_700", wht, Paint.Align.CENTER, 0);
        regF(L, 0.598f, R0, 0.665f, A_MUSIC);
        float pyy = 0.692f;
        circF(c, 0.098f, pyy, 0.025f, 0xFF262626);
        dbl(c, X(0.098f), Y(pyy), S(0.011f), wht, -1);
        float pcx = X(CX), pcy = Y(pyy);
        soft(c, new RectF(pcx - S(0.05f), pcy - S(0.05f), pcx + S(0.05f), pcy + S(0.05f)), S(0.05f), 0x7036E0B0, S(0.02f), 0, 0);
        p.setAlpha(255);
        p.setShader(new LinearGradient(pcx, pcy - S(0.05f), pcx, pcy + S(0.05f), 0xFF2CC8B0, 0xFFC9F28E, Shader.TileMode.CLAMP));
        c.drawCircle(pcx, pcy, S(0.05f), p);
        p.setShader(null);
        glyph(c, data.playing ? 2 : 1, pcx + (data.playing ? 0 : S(0.004f)), pcy, S(0.03f), 0xFF0F2E26);
        circF(c, 0.322f, pyy, 0.025f, 0xFF262626);
        dbl(c, X(0.322f), Y(pyy), S(0.011f), wht, 1);
        regF(L, 0.665f, 0.15f, 0.724f, A_PREV);
        regF(0.15f, 0.665f, 0.27f, 0.724f, A_PLAY);
        regF(0.27f, 0.665f, R0, 0.724f, A_NEXT);
        fx(c, ffit(musicApp(), 0.024f, "inter_600", 0, 0.28f), CX, 0.742f, 0.024f, "inter_600", lab, Paint.Align.CENTER, 0);
        // apps
        float bottom = (H - insetB) / H - 0.045f, r2 = Math.min(0.918f, bottom), r1 = r2 - 0.103f;
        cslotF(c, 0, 0.117f, r1, 0.12f);
        cslotF(c, 1, 0.305f, r1, 0.12f);
        cslotF(c, 2, 0.117f, r2, 0.12f);
        cslotF(c, 3, 0.305f, r2, 0.12f);
        // firma
        float bx = X(0.6f), by = Y(r2);
        circF(c, 0.6f, r2, 0.042f, 0xFFC62828);
        st(wht, S(0.005f));
        c.drawRoundRect(bx - S(0.016f), by - S(0.016f), bx + S(0.016f), by + S(0.016f), S(0.006f), S(0.006f), st);
        c.drawLine(bx - S(0.008f), by, bx + S(0.008f), by, st);
        fx(c, "por " + data.name, 0.66f, r2 + 0.006f, 0.036f, "inter_500", wht, Paint.Align.LEFT, 0);
        regF(0.54f, r2 - 0.03f, 0.98f, r2 + 0.03f, A_NAME);
        floor(split + S(0.05f), Y(0.86f), W - S(0.05f));
    }

    // 40 · Columnas (homescreen0209)
    private void drawHs0209(Canvas c) {
        c.drawColor(0xFF292927);
        p.setColor(0x14000000);
        c.drawRect(0, 0, X(0.36f), H, p);
        p.setColor(0x10FFFFFF);
        c.drawRect(X(0.36f), 0, X(0.36f) + S(0.004f), H, p);
        int wht = 0xFFF5F5F5, gray = 0xFF8E8E8C;
        // título vertical
        String title = (data.name.replace(" ", "") + two(data.day) + two(data.month + 1) + "!").toUpperCase();
        vtext(c, title, 0.268f, 0.475f, 0.07f, "montserrat_800", wht, 0, 0.02f);
        String[] dn = {"DOM.", "LUN.", "MAR.", "MIÉ.", "JUE.", "VIE.", "SÁB."};
        float maxLen = (0.475f - 0.02f) * H / W, used = 0;
        float ds = 0.038f;
        String all = "";
        for (String x : dn) all += x + "  ";
        ds = fshrink(all.trim(), ds, "montserrat_500", 0, maxLen);
        c.save();
        c.rotate(-90, X(0.165f), Y(0.475f));
        float xx = 0.165f;
        for (int k = 0; k < 7; k++) {
            boolean today = k == data.dow - 1;
            fx(c, dn[k], xx, 0.475f, ds, "montserrat_500", today ? 0xFFE53935 : gray, Paint.Align.LEFT, 0);
            xx += fw(dn[k] + "  ", ds, "montserrat_500", 0);
        }
        c.restore();
        regF(0.1f, 0.02f, 0.32f, 0.48f, A_CAL);
        // lista de apps
        float bottom = (H - insetB) / H - 0.035f, y0 = 0.537f;
        float step = Math.min(0.0715f, (bottom - y0) / 5f);
        for (int i = 0; i < 6; i++) {
            float y = y0 + i * step;
            icon(c, i, X(0.075f), Y(y), S(0.052f), wht);
            float lz = Math.max(0.031f, fshrink(label(i), 0.038f, "montserrat_500", 0, 0.195f));
            fx(c, ffit(label(i), lz, "montserrat_500", 0, 0.195f), 0.15f, y + 0.007f, lz, "montserrat_500", wht, Paint.Align.LEFT, 0);
            regF(0.02f, y - step / 2, 0.36f, y + step / 2, i);
        }
        // tarjeta de música
        RectF mc = new RectF(X(0.465f), Y(0.025f), X(0.945f), Y(0.42f));
        st(0xFFB5B5B5, S(0.006f));
        c.save();
        path.reset();
        path.addRoundRect(mc, S(0.06f), S(0.06f), Path.Direction.CW);
        c.clipPath(path);
        if (data.art != null) artIn(c, mc, 0, null, 0xFF7A3A2A);
        else {
            p.setAlpha(255);
            p.setShader(new LinearGradient(0, mc.top, 0, mc.bottom, new int[]{0xFF4A3A52, 0xFFB5604A, 0xFF7A2E2E, 0xFF2A2230}, new float[]{0, 0.45f, 0.7f, 1}, Shader.TileMode.CLAMP));
            c.drawRect(mc, p);
            p.setShader(null);
        }
        p.setColor(0x55000000);
        c.drawRect(mc, p);
        c.restore();
        c.drawRoundRect(mc, S(0.06f), S(0.06f), st);
        // onda en contorno
        float wl = X(0.54f), wr = X(0.87f), wy = Y(0.12f);
        int nb = 11;
        java.util.Random rnd = new java.util.Random(data.title == null ? 5 : data.title.hashCode());
        st(wht, S(0.004f));
        for (int k = 0; k < nb; k++) {
            float x = wl + (wr - wl) * k / (nb - 1f), hh0 = S(0.03f + 0.075f * rnd.nextFloat()) * (0.5f + 0.5f * (float) Math.sin(Math.PI * (k + 0.5f) / nb));
            c.drawRoundRect(x - S(0.011f), wy - hh0, x + S(0.011f), wy + hh0, S(0.011f), S(0.011f), st);
        }
        String tt = (data.title == null ? "Pon música" : data.title).toUpperCase();
        fx(c, ffit(tt, 0.028f, "montserrat_700", 0, 0.42f), 0.705f, 0.235f, 0.028f, "montserrat_700", wht, Paint.Align.CENTER, 0);
        fx(c, ffit(musicSub(), 0.022f, "montserrat_500", 0, 0.42f), 0.705f, 0.255f, 0.022f, "montserrat_500", 0xFFDADADA, Paint.Align.CENTER, 0);
        long cur = data.dur > 0 ? (long) (data.dur * progress()) : 0;
        fx(c, mmss(cur), 0.705f, 0.29f, 0.02f, "montserrat_500", 0xFFCFCFCF, Paint.Align.CENTER, 0);
        regF(0.465f, 0.025f, 0.945f, 0.31f, A_MUSIC);
        float cy = Y(0.36f);
        st(wht, S(0.004f));
        c.drawLine(X(0.585f), cy - S(0.012f), X(0.585f), cy + S(0.012f), st);
        c.drawLine(X(0.6f), cy - S(0.012f), X(0.588f), cy, st);
        c.drawLine(X(0.588f), cy, X(0.6f), cy + S(0.012f), st);
        c.drawLine(X(0.825f), cy - S(0.012f), X(0.825f), cy + S(0.012f), st);
        c.drawLine(X(0.81f), cy - S(0.012f), X(0.822f), cy, st);
        c.drawLine(X(0.822f), cy, X(0.81f), cy + S(0.012f), st);
        glyph(c, data.playing ? 2 : 1, X(0.705f), cy, S(0.045f), wht);
        regF(0.53f, 0.33f, 0.64f, 0.39f, A_PREV);
        regF(0.64f, 0.33f, 0.77f, 0.39f, A_PLAY);
        regF(0.77f, 0.33f, 0.9f, 0.39f, A_NEXT);
        // reloj en contorno
        String tm = hh() + " " + mm();
        float ts = fshrink(tm, 0.15f, "fredoka_600", 0, 0.47f);
        txStroke(c, tm, 0.7f, 0.523f, ts, F("fredoka_600"), 0xFFE6E6E6, Paint.Align.CENTER, 0, S(0.013f));
        tx(c, tm, 0.7f, 0.523f, ts, F("fredoka_600"), 0xFF292927, Paint.Align.CENTER, 0);
        regF(0.45f, 0.43f, 0.95f, 0.53f, A_CLOCK);
        // clima
        cloud(c, X(0.425f), Y(0.548f), S(0.045f), 0xFFF2F2F2, true);
        circF(c, 0.415f, 0.542f, 0.012f, 0xFFF6B93B);
        cloud(c, X(0.43f), Y(0.551f), S(0.04f), 0xFFF2F2F2, true);
        fx(c, data.hasWeather ? data.temp + "°C" : "--°C", 0.46f, 0.556f, 0.034f, "montserrat_600", wht, Paint.Align.LEFT, 0);
        fx(c, data.weekdayShort.replace(".", "").toLowerCase() + "., " + MES[data.month] + ". " + data.day, 0.395f, 0.583f, 0.034f, "montserrat_700", wht, Paint.Align.LEFT, 0);
        regF(0.38f, 0.53f, 0.95f, 0.595f, A_WEATHER);
        // tarjeta de saludo
        RectF pc = new RectF(X(0.385f), Y(0.612f), X(0.74f), Y(0.722f));
        p.setColor(0xFF6A99AD);
        c.drawRoundRect(pc, S(0.05f), S(0.05f), p);
        circF(c, 0.48f, 0.667f, 0.065f, 0xFF4F7B8C);
        fx(c, initialsOf(data.name), 0.48f, 0.675f, 0.05f, "montserrat_800", wht, Paint.Align.CENTER, 0);
        circF(c, 0.535f, 0.708f, 0.017f, 0xFF4F7B8C);
        st(wht, S(0.0035f));
        c.drawCircle(X(0.535f), Y(0.708f), S(0.011f), st);
        String hi = ("¡Hola! " + firstName()).trim();
        float hz = Math.max(0.016f, fshrink(hi, 0.022f, "montserrat_700", 0, 0.148f));
        fx(c, ffit(hi, hz, "montserrat_700", 0, 0.148f), 0.575f, 0.66f, hz, "montserrat_700", 0xFF203038, Paint.Align.LEFT, 0);
        fx(c, "disfruta tu", 0.575f, 0.678f, 0.02f, "montserrat_600", wht, Paint.Align.LEFT, 0);
        fx(c, greetingWord() + "!", 0.575f, 0.694f, 0.02f, "montserrat_600", wht, Paint.Align.LEFT, 0);
        regF(0.385f, 0.612f, 0.74f, 0.722f, A_NAME);
        // batería
        RectF bc = new RectF(X(0.37f), Y(0.732f), X(0.56f), Y(0.865f));
        p.setColor(0xFF4C6E79);
        c.drawRoundRect(bc, S(0.04f), S(0.04f), p);
        float dcx = bc.centerX(), dcy = Y(0.78f), dr = S(0.05f);
        st(0xFF1E2B30, S(0.012f));
        c.drawCircle(dcx, dcy, dr, st);
        st(0xFF95C6D4, S(0.012f));
        c.drawArc(new RectF(dcx - dr, dcy - dr, dcx + dr, dcy + dr), -90, 3.6f * data.batt, false, st);
        fx(c, data.batt + "%", dcx / W, 0.836f, 0.024f, "montserrat_700", 0xFF1E2B30, Paint.Align.CENTER, 0);
        fx(c, data.charging ? "Cargando" : "Descargando", dcx / W, 0.85f, 0.016f, "montserrat_500", 0xFF1E2B30, Paint.Align.CENTER, 0);
        regF(0.37f, 0.732f, 0.56f, 0.865f, A_BATT);
        // último aviso
        RectF oc = new RectF(X(0.575f), Y(0.74f), X(0.94f), Y(Math.min(0.935f, bottom + 0.02f)));
        p.setColor(0xFFFA6A55);
        c.drawRoundRect(oc, S(0.05f), S(0.05f), p);
        circF(c, 0.635f, 0.795f, 0.045f, 0xFFD24F3D);
        fx(c, nT(0) == null ? "A" : nT(0).substring(0, 1).toUpperCase(), 0.635f, 0.801f, 0.04f, "montserrat_800", wht, Paint.Align.CENTER, 0);
        RectF bdg = new RectF(X(0.84f), Y(0.764f), X(0.9f), Y(0.784f));
        p.setColor(0xFF4C3B3B);
        c.drawRoundRect(bdg, bdg.height() / 2f, bdg.height() / 2f, p);
        fx(c, String.valueOf(data.notifs), bdg.centerX() / W, (bdg.centerY() + S(0.008f)) / H, 0.02f, "montserrat_700", wht, Paint.Align.CENTER, 0);
        fx(c, ffit(nT(0) == null ? "Aura" : nT(0), 0.024f, "montserrat_700", 0, 0.3f), 0.605f, 0.862f, 0.024f, "montserrat_700", 0xFF3A1D18, Paint.Align.LEFT, 0);
        String[] nl = wrap(nX(0) == null ? "No hay mensajes nuevos" : nX(0), 0.019f, "montserrat_600", 0.3f, 2);
        for (int k = 0; k < nl.length; k++) fx(c, nl[k], 0.605f, 0.882f + k * 0.016f, 0.019f, "montserrat_600", wht, Paint.Align.LEFT, 0);
        reg(oc.left, oc.top, oc.right, oc.bottom, A_FEED);
    }

    private String greetingWord() {
        int h = data.hour;
        return h < 12 ? "mañana" : h < 19 ? "tarde" : "noche";
    }

    // 41 · Retrato urbano
    private void drawStreet(Canvas c) {
        c.drawColor(0xFFFFFFFF);
        float ih = W * 1492f / 1080f;
        RectF top = new RectF(0, 0, W, Math.min(ih, Y(0.66f)));
        if (!Bg.drawIn(c, Bg.userOr("s41", "h41p"), top)) {
            p.setColor(0xFF262626);
            c.drawRect(0, 0, W, Y(0.47f), p);
        }
        float base = top.bottom / H + 0.004f;
        int ink = 0xFF333333;
        fx(c, hhmm(), 0.08f, base + 0.054f, 0.085f, "robotocondensed_700", ink, Paint.Align.LEFT, 0);
        fx(c, data.weekday + ", " + data.day + " " + data.monthName, 0.08f, base + 0.08f, 0.033f, "nunito_800", ink, Paint.Align.LEFT, 0);
        regF(0.05f, base + 0.01f, 0.6f, base + 0.088f, A_CLOCK);
        p.setColor(0xFF8A8A8A);
        c.drawRect(X(0.06f), Y(base + 0.089f), X(0.93f), Y(base + 0.089f) + S(0.0025f), p);
        if (rainy() || !data.hasWeather) {
            cloud(c, X(0.885f), Y(base + 0.028f), S(0.085f), ink, false);
            st(ink, S(0.005f));
            for (int k = 0; k < 4; k++) {
                float x = X(0.86f) + k * S(0.015f);
                c.drawLine(x, Y(base + 0.045f), x - S(0.004f), Y(base + 0.055f), st);
            }
        } else sun(c, X(0.885f), Y(base + 0.03f), S(0.06f), ink);
        fx(c, "Temp: " + (data.hasWeather ? data.temp + "°C" : "--"), 0.83f, base + 0.083f, 0.031f, "nunito_800", ink, Paint.Align.RIGHT, 0);
        regF(0.6f, base, 0.95f, base + 0.09f, A_WEATHER);
        float iy = Math.min(base + 0.167f, (H - insetB) / H - 0.15f);
        float[] ix = {0.26f, 0.423f, 0.58f, 0.746f};
        for (int i = 0; i < 4; i++) {
            float cx = X(ix[i]), cy = Y(iy), s = S(0.095f);
            soft(c, new RectF(cx - s * 0.42f, cy - s * 0.42f, cx + s * 0.42f, cy + s * 0.42f), s * 0.42f, 0x33000000, S(0.012f), 0, S(0.012f));
            cicon(c, i, cx, cy, s);
            slotReg(i, cx, cy, s * 0.7f);
        }
        float dy = Math.min(base + 0.28f, (H - insetB) / H - 0.04f);
        fx(c, "APPS", 0.5f, dy + 0.007f, 0.03f, "montserrat_500", 0xFF222222, Paint.Align.RIGHT, 0.04f);
        p.setColor(0xFF111111);
        float bx = X(0.53f);
        float[] bh = {0.032f, 0.022f, 0.032f, 0.026f, 0.032f};
        for (int k = 0; k < 5; k++) c.drawRect(bx + k * S(0.013f), Y(dy) - S(bh[k]) / 2f + S(0.003f), bx + k * S(0.013f) + S(0.006f), Y(dy) + S(bh[k]) / 2f + S(0.003f), p);
        regF(0.3f, dy - 0.025f, 0.7f, dy + 0.025f, A_APPS);
        floor(X(0.08f), Y(base + 0.089f), X(0.93f));
    }

    // 42 · Hola
    private void drawHello(Canvas c) {
        int bg = 0xFF2E3138, yel = 0xFFFFD43B, wht = 0xFFF5F5F5, gry = 0xFF8C9098;
        c.drawColor(bg);
        float ih = W * 861f / 1080f;
        RectF top = new RectF(0, 0, W, Math.min(ih, Y(0.38f)));
        if (!Bg.drawIn(c, Bg.userOr("s42", "h42p"), top)) {
            p.setAlpha(255);
            p.setShader(new LinearGradient(0, 0, 0, top.bottom, 0xFF4C5A78, bg, Shader.TileMode.CLAMP));
            c.drawRect(top, p);
            p.setShader(null);
        }
        p.setAlpha(255);
        p.setShader(new LinearGradient(0, top.bottom - S(0.06f), 0, top.bottom, al(bg, 0f), bg, Shader.TileMode.CLAMP));
        c.drawRect(0, top.bottom - S(0.06f), W, top.bottom + 1, p);
        p.setShader(null);
        float b0 = top.bottom / H;
        // fila superior
        float x = 0.19f, y = b0 + 0.039f, fs = 0.031f;
        String[] parts = {hhmm(), "  |  ", data.weekdayShort.replace(".", "").toUpperCase(), "  |  ", two(data.day) + " " + MES[data.month].toUpperCase()};
        int[] cols = {wht, gry, yel, gry, wht};
        for (int k = 0; k < parts.length; k++) {
            fx(c, parts[k], x, y, fs, "fredoka_600", cols[k], Paint.Align.LEFT, 0.02f);
            x += fw(parts[k], fs, "fredoka_600", 0.02f);
        }
        regF(0.15f, b0 + 0.015f, 0.85f, b0 + 0.045f, A_CLOCK);
        // HOLA con brillo
        for (int k = 3; k >= 1; k--)
            txStroke(c, "HOLA", 0.19f, b0 + 0.094f, 0.078f, F("fredoka_600"), al(yel, 0.07f), Paint.Align.LEFT, 0.02f, S(0.006f) * k);
        fx(c, "HOLA", 0.19f, b0 + 0.094f, 0.078f, "fredoka_600", yel, Paint.Align.LEFT, 0.02f);
        regF(0.15f, b0 + 0.05f, 0.6f, b0 + 0.1f, A_NAME);
        floor(X(0.19f), Y(b0 + 0.094f) - txSize(0.078f) * 0.7f, X(0.5f));
        String wline = "CLIMA  |  " + (data.hasWeather ? data.temp + "°C" : "--");
        fx(c, wline, 0.19f, b0 + 0.122f, 0.03f, "fredoka_600", wht, Paint.Align.LEFT, 0.02f);
        String para = data.hasWeather ? "Hoy está " + data.weatherDesc.toLowerCase() + ", con " + data.temp + "°C afuera."
                + (data.wind >= 0 ? " Viento de " + data.wind + " km/h" : "") + (data.hum >= 0 ? " y humedad del " + data.hum + "%" : "") + " en tu zona."
                : "Activa el clima para ver la temperatura, el viento y la humedad de tu zona.";
        String[] pl = wrap(para, 0.022f, "inter_400", 0.62f, 3);
        for (int k = 0; k < pl.length; k++) fx(c, pl[k], 0.19f, b0 + 0.149f + k * 0.0155f, 0.022f, "inter_400", gry, Paint.Align.LEFT, 0);
        regF(0.15f, b0 + 0.105f, 0.85f, b0 + 0.2f, A_WEATHER);
        // íconos
        float bottom = (H - insetB) / H - 0.06f;
        float g0 = b0 + 0.228f, step = Math.min(0.081f, (bottom - 0.05f - g0) / 2f);
        float[] ix = {0.245f, 0.5f, 0.755f};
        for (int i = 0; i < 9; i++) cslotF(c, i, ix[i % 3], g0 + (i / 3) * step, 0.13f);
        float by = Math.min(g0 + 2 * step + 0.086f, bottom + 0.03f);
        fx(c, "Nivel de batería", 0.525f, by, 0.038f, "robotocondensed_700", wht, Paint.Align.RIGHT, 0);
        p.setColor(0xFF6B6F78);
        c.drawRect(X(0.575f), Y(by) - S(0.034f), X(0.575f) + S(0.005f), Y(by) + S(0.004f), p);
        fx(c, data.batt + "%", 0.62f, by, 0.038f, "robotocondensed_700", yel, Paint.Align.LEFT, 0);
        regF(0.15f, by - 0.03f, 0.85f, by + 0.01f, A_BATT);
    }

    // 43 · Viernes (ondas de líneas)
    private void drawWaves(Canvas c) {
        p.setAlpha(255);
        p.setShader(new RadialGradient(X(0.35f), Y(0.45f), S(1.1f), new int[]{0xFF43474A, 0xFF2E3235, 0xFF1A1D20}, new float[]{0, 0.55f, 1}, Shader.TileMode.CLAMP));
        c.drawRect(0, 0, W, H, p);
        p.setShader(null);
        int wht = 0xFFF2F2F2;
        // cinta de líneas vista en perspectiva: a la izquierda un haz delgado que se tuerce; desde el pellizco central
        // la cinta se ensancha y gira, así las líneas de arriba suben en arcos y las de abajo bajan en valles anidados
        int n = 24;
        float xc = 0.5f, kap = -0.15f * H / W;
        for (int k = 0; k < n; k++) {
            float sk = -1f + 2f * k / (n - 1f);
            path.reset();
            for (int sI = 0; sI <= 240; sI++) {
                float x = -0.05f + 1.15f * sI / 240f, th, w, yc;
                if (x < xc) {
                    float xx = Math.max(0f, x);
                    th = (float) (Math.PI / 2 + Math.PI * (x - xc) / 0.23f);
                    w = 0.03f * (0.6f + 0.4f * (float) Math.sin(Math.PI * xx / xc));
                    yc = 0.385f + 0.055f * xx / xc;
                } else {
                    float u = (x - xc) / (1f - xc), t = Math.min(1f, u / 0.7f);
                    th = (float) (Math.PI / 2 + 2.0f * u);
                    w = 0.03f + 0.29f * t * t * (3f - 2f * t);
                    yc = 0.44f;
                }
                float X0 = x + kap * sk * w * (float) Math.sin(th), Y0 = yc + sk * w * (float) Math.cos(th);
                if (sI == 0) path.moveTo(X(X0), Y(Y0));
                else path.lineTo(X(X0), Y(Y0));
            }
            st(al(wht, 0.6f + 0.35f * (1f - Math.abs(sk))), S(0.0028f));
            c.drawPath(path, st);
        }
        // título
        String l1 = data.weekday.toUpperCase() + " &", l2 = greetingWord().toUpperCase();
        float ts = Math.min(fshrink(l1, 0.08f, "tektur_500", 0.02f, 0.8f), fshrink(l2, 0.08f, "tektur_500", 0.02f, 0.8f));
        fx(c, l1, 0.09f, 0.125f, ts, "tektur_500", wht, Paint.Align.LEFT, 0.02f);
        fx(c, l2, 0.09f, 0.172f, ts, "tektur_500", wht, Paint.Align.LEFT, 0.02f);
        regF(0.05f, 0.08f, 0.9f, 0.18f, A_CAL);
        floor(X(0.09f), Y(0.125f) - txSize(ts) * 0.72f, X(0.09f) + fw(l1, ts, "tektur_500", 0.02f) * W);
        StringBuilder sb = new StringBuilder("Hoy ");
        if (data.hasWeather) {
            sb.append("está ").append(data.weatherDesc.toLowerCase()).append(" con ").append(data.temp).append("°C");
            if (data.hum >= 0) sb.append(", humedad del ").append(data.hum).append("%");
            if (data.wind >= 0) sb.append(" y viento de ").append(data.wind).append(" km/h");
            sb.append(".");
        } else sb.append("es ").append(data.weekday.toLowerCase()).append(" ").append(data.day).append(" de ").append(data.monthName.toLowerCase()).append(".");
        sb.append(" Tienes ").append(data.notifs).append(data.notifs == 1 ? " aviso" : " avisos").append(" y la batería va en ").append(data.batt).append("%.");
        String[] pl = wrap(sb.toString(), 0.026f, "quicksand_600", 0.56f, 5);
        for (int k = 0; k < pl.length; k++) fx(c, pl[k], 0.09f, 0.238f + k * 0.0182f, 0.026f, "quicksand_600", 0xFFD6D8DA, Paint.Align.LEFT, 0);
        regF(0.05f, 0.22f, 0.9f, 0.3f, A_WEATHER);
        RectF pill = new RectF(X(0.09f), Y(0.33f), X(0.35f), Y(0.367f));
        p.setColor(0xFF4B4F52);
        c.drawRoundRect(pill, pill.height() / 2f, pill.height() / 2f, p);
        fx(c, two(data.day) + "/" + two(data.month + 1) + "  " + data.batt + "%", pill.centerX() / W, (pill.centerY() + S(0.011f)) / H, 0.03f, "tektur_500", wht, Paint.Align.CENTER, 0);
        reg(pill.left, pill.top, pill.right, pill.bottom, A_BATT);
        float bottom = (H - insetB) / H - 0.03f, y0 = 0.605f;
        float step = Math.min(0.0535f, (bottom - y0) / 6f);
        for (int i = 0; i < 7; i++) {
            float y = y0 + i * step;
            lineSlotF(c, i, 0.13f, y, 0.05f, wht);
            fx(c, ffit(label(i), 0.03f, "quicksand_600", 0, 0.45f), 0.215f, y + 0.0055f, 0.03f, "quicksand_600", wht, Paint.Align.LEFT, 0);
            regF(0.05f, y - step / 2, 0.6f, y + step / 2, i);
        }
    }

    // 44 · Reloj de puntos
    private void drawDotList(Canvas c) {
        c.drawColor(0xFF0B0B0B);
        p.setAlpha(255);
        p.setShader(new RadialGradient(X(0.5f), Y(1.05f), S(1.1f), new int[]{0xFF5A5A5A, 0xFF262626, 0xFF0B0B0B}, new float[]{0, 0.5f, 1}, Shader.TileMode.CLAMP));
        c.drawRect(0, 0, W, H, p);
        p.setShader(null);
        int wht = 0xFFF2F2F2;
        RectF box = new RectF(X(0.06f), Y(0.12f), X(0.96f), Y(0.33f));
        p.setAlpha(255);
        p.setShader(new LinearGradient(0, box.top, 0, box.bottom, 0xFF1F1F1F, 0xFF161616, Shader.TileMode.CLAMP));
        c.drawRoundRect(box, S(0.07f), S(0.07f), p);
        p.setShader(null);
        st(0x14FFFFFF, S(0.003f));
        c.drawRoundRect(box, S(0.07f), S(0.07f), st);
        RectF pl = new RectF(X(0.08f), Y(0.135f), X(0.245f), Y(0.315f));
        p.setColor(0xFF2E2E2E);
        c.drawRoundRect(pl, S(0.08f), S(0.08f), p);
        weatherIcon(c, pl.centerX(), Y(0.178f), S(0.075f), wht);
        p.setColor(wht);
        for (int k = 0; k < 3; k++) c.drawCircle(pl.centerX() - S(0.016f) + k * S(0.016f), Y(0.2f), S(0.0035f), p);
        fx(c, data.hasWeather ? data.temp + "°" : "--°", pl.centerX() / W, 0.278f, 0.042f, "quicksand_600", wht, Paint.Align.CENTER, 0);
        circF(c, pl.centerX() / W, 0.299f, 0.006f, wht);
        reg(pl.left, pl.top, pl.right, pl.bottom, A_WEATHER);
        // reloj de matriz de puntos: rejilla completa tenue y puntos encendidos con halo
        String tm = hh() + ":" + mm();
        float tx0 = X(0.31f), tx1 = X(0.92f);
        int cols = 0;
        for (int k = 0; k < tm.length(); k++) cols += (tm.charAt(k) == ':' ? 3 : 5) + (k < tm.length() - 1 ? 1 : 0);
        float pitch = Math.min((tx1 - tx0) / cols, (box.height() * 0.5f) / 7f);
        float gx = tx0 + ((tx1 - tx0) - cols * pitch) / 2f, gy = Y(0.205f) - pitch * 3.5f;
        float cxp = gx;
        for (int k = 0; k < tm.length(); k++) {
            char ch = tm.charAt(k);
            int idx = DOT_CH.indexOf(ch);
            int c0 = ch == ':' ? 1 : 0, cw = ch == ':' ? 3 : 5;
            for (int row = 0; row < 7; row++)
                for (int col = 0; col < cw; col++) {
                    boolean on = idx >= 0 && ((DOT5[idx][row] >> (4 - (col + c0))) & 1) == 1;
                    float px = cxp + col * pitch + pitch / 2f, py = gy + row * pitch + pitch / 2f;
                    if (on) {
                        p.setColor(0x30FFFFFF);
                        c.drawCircle(px, py, pitch * 0.5f, p);
                        p.setColor(wht);
                        c.drawCircle(px, py, pitch * 0.36f, p);
                    } else {
                        p.setColor(0x1AFFFFFF);
                        c.drawCircle(px, py, pitch * 0.2f, p);
                    }
                }
            cxp += (cw + 1) * pitch;
        }
        String dl = (data.weekdayShort.replace(".", "") + "  " + two(data.day) + "  " + MES[data.month]).toUpperCase();
        fx(c, dl, (gx + cols * pitch / 2f) / W, (gy + 7 * pitch) / H + 0.032f, 0.026f, "quicksand_700", 0xFF9A9A9A, Paint.Align.CENTER, 0.25f);
        if (!data.h24) fx(c, data.ampm.toUpperCase().replace(".", "").replace(" ", ""), (gx + cols * pitch) / W, gy / H - 0.008f, 0.02f, "quicksand_700", 0xFF9A9A9A, Paint.Align.RIGHT, 0.1f);
        reg(X(0.28f), box.top, box.right, box.bottom, A_CLOCK);
        float bottom = (H - insetB) / H - 0.03f, y0 = 0.413f;
        float step = Math.min(0.057f, (bottom - y0) / 8f);
        for (int i = 0; i < 9; i++) {
            float y = y0 + i * step;
            icon(c, i, X(0.155f), Y(y), S(0.045f), wht);
            fx(c, ffit(label(i), 0.029f, "quicksand_600", 0, 0.5f), 0.255f, y + 0.0055f, 0.029f, "quicksand_600", wht, Paint.Align.LEFT, 0);
            regF(0.08f, y - step / 2, 0.8f, y + step / 2, i);
        }
        float a0 = 0.42f, a1 = Math.min(0.935f, bottom);
        star(c, X(0.945f), Y(a0) - S(0.008f), S(0.034f), wht);
        reg(X(0.9f), Y(a0 - 0.015f), W, Y(a0 + 0.006f), A_LETTER + 26);
        String abc = "ABCDEFGHIJKLMNOPQRSTUVWXYZ";
        float sp = (a1 - a0 - 0.02f) / 26f;
        for (int k = 0; k < 26; k++) {
            float y = a0 + 0.025f + k * sp;
            fx(c, String.valueOf(abc.charAt(k)), 0.945f, y, 0.031f, "quicksand_700", wht, Paint.Align.CENTER, 0);
            reg(X(0.9f), Y(y - sp * 0.8f), W, Y(y + sp * 0.2f), A_LETTER + k);
        }
        circF(c, 0.945f, a1 + 0.01f, 0.004f, wht);
        floor(X(0.12f), box.top, X(0.94f));
    }

    // 45 · Jueves (círculo con anillos de color)
    private static int blend(int a, int b, float t) {
        int ar = (a >> 16) & 255, ag = (a >> 8) & 255, ab = a & 255, br = (b >> 16) & 255, bg = (b >> 8) & 255, bb = b & 255;
        return 0xFF000000 | (Math.round(ar + (br - ar) * t) << 16) | (Math.round(ag + (bg - ag) * t) << 8) | Math.round(ab + (bb - ab) * t);
    }

    private void drawThursday(Canvas c) {
        // fondo de Windows 11 (flor azul) y colores Fluent: azul 0078D4, tinta azul marino, vidrio claro
        if (!Bg.draw(c, Bg.userOr("s45", "h45"), W, H)) {
            p.setAlpha(255);
            p.setShader(new LinearGradient(0, 0, W, H, 0xFFDDE7F2, 0xFF1F6FE0, Shader.TileMode.CLAMP));
            c.drawRect(0, 0, W, H, p);
            p.setShader(null);
        }
        int ink = 0xFF0F2A4A, sub = 0xFF35557C, blue = 0xFF0078D4, sky = 0xFF4CC2FF, wht = 0xFFFFFFFF;
        // día del mes gigante, blanco translúcido como marca de agua
        String dd = two(data.day);
        float dsz = 0.46f, dwid = fw(dd, dsz, "montserrat_800", -0.04f) * 1.35f;
        if (dwid > 0.9f) dsz *= 0.9f / dwid;
        c.save();
        c.scale(1.35f, 1f, X(0.06f), 0);
        fx(c, dd, 0.06f, 0.31f, dsz, "montserrat_800", 0x4DFFFFFF, Paint.Align.LEFT, -0.04f);
        c.restore();
        // batería: anillo pequeño arriba a la derecha
        float bx = X(0.83f), by = Y(0.1f), br = S(0.075f);
        RectF ring = new RectF(bx - br, by - br, bx + br, by + br);
        p.setColor(0x8CFFFFFF);
        c.drawCircle(bx, by, br + S(0.02f), p);
        st(0x2E0F2A4A, S(0.011f));
        c.drawArc(ring, 0, 360, false, st);
        st(blue, S(0.012f));
        c.drawArc(ring, -90, 3.6f * Math.max(1, data.batt), false, st);
        fx(c, data.batt + "%", 0.83f, 0.104f, 0.03f, "inter_700", ink, Paint.Align.CENTER, 0);
        regF(0.7f, 0.05f, 0.96f, 0.15f, A_BATT);
        // fecha con su línea
        String wd = data.weekday.substring(0, 1).toUpperCase() + data.weekday.substring(1).toLowerCase();
        fx(c, wd, 0.08f, 0.205f, fshrink(wd, 0.11f, "inter_700", -0.01f, 0.62f), "inter_700", ink, Paint.Align.LEFT, -0.01f);
        fx(c, (data.day + " de " + data.monthName.toLowerCase() + " " + data.year).toUpperCase(), 0.082f, 0.236f, 0.026f, "inter_600", sub, Paint.Align.LEFT, 0.22f);
        RectF ln = new RectF(X(0.082f), Y(0.249f), X(0.38f), Y(0.249f) + S(0.007f));
        p.setAlpha(255);
        p.setShader(new LinearGradient(ln.left, 0, ln.right, 0, blue, sky, Shader.TileMode.CLAMP));
        c.drawRoundRect(ln, ln.height() / 2f, ln.height() / 2f, p);
        p.setShader(null);
        regF(0.05f, 0.15f, 0.65f, 0.26f, A_CAL);
        floor(X(0.08f), Y(0.205f) - txSize(0.1f) * 0.72f, X(0.5f));
        String wl = data.hasWeather ? "El clima de hoy · " + data.temp + "°C y " + data.weatherDesc.toLowerCase() : "Toca para ver el clima";
        fx(c, ffit(wl, 0.026f, "inter_500", 0, 0.62f), 0.082f, 0.281f, 0.026f, "inter_500", sub, Paint.Align.LEFT, 0);
        regF(0.05f, 0.26f, 0.7f, 0.295f, A_WEATHER);
        // botón de voz azul Fluent y hora al lado
        float mx = X(0.15f), my = Y(0.345f);
        p.setColor(0x330078D4);
        c.drawCircle(mx, my, S(0.072f), p);
        p.setAlpha(255);
        p.setShader(new LinearGradient(mx, my - S(0.06f), mx, my + S(0.06f), 0xFF2B90E8, 0xFF0063B1, Shader.TileMode.CLAMP));
        c.drawCircle(mx, my, S(0.06f), p);
        p.setShader(null);
        st(wht, S(0.006f));
        c.drawRoundRect(mx - S(0.011f), my - S(0.026f), mx + S(0.011f), my + S(0.006f), S(0.011f), S(0.011f), st);
        c.drawArc(new RectF(mx - S(0.02f), my - S(0.012f), mx + S(0.02f), my + S(0.016f)), 0, 180, false, st);
        c.drawLine(mx, my + S(0.016f), mx, my + S(0.024f), st);
        regF(0.07f, 0.31f, 0.23f, 0.38f, A_VOICE);
        fx(c, (timeStr() + ampmS()).toUpperCase().replace(" ", ""), 0.25f, 0.357f, 0.07f, "inter_600", ink, Paint.Align.LEFT, -0.01f);
        regF(0.24f, 0.32f, 0.62f, 0.37f, A_CLOCK);
        // íconos
        float[] ix = {0.219f, 0.354f, 0.496f, 0.635f, 0.775f};
        float taskTop = Math.min(0.93f, (H - insetB) / H - 0.07f);
        float r1 = Math.min(0.68f, taskTop - 0.16f), r2 = r1 + 0.082f;
        for (int i = 0; i < 10; i++) {
            float fx0 = ix[i % 5], fy0 = i < 5 ? r1 : r2;
            slotF(c, i, fx0, fy0, 0.068f, 0xFFFFFFFF);
        }
        // barra de tareas
        float tb = Y(taskTop);
        p.setColor(0xE6F3F6FA);
        c.drawRect(0, tb, W, H, p);
        p.setColor(0x14000000);
        c.drawRect(0, tb, W, tb + S(0.003f), p);
        float ty = (tb + Math.min(H - insetB, tb + S(0.15f))) / 2f, tyF = ty / H;
        float wlx = X(0.07f), q = S(0.018f), gg = S(0.003f);
        p.setColor(0xFF0078D4);
        for (int a = 0; a < 2; a++)
            for (int b = 0; b < 2; b++) c.drawRect(wlx - q - gg + a * (q + 2 * gg), ty - q - gg + b * (q + 2 * gg), wlx - gg + a * (q + 2 * gg), ty - gg + b * (q + 2 * gg), p);
        reg(X(0.02f), tb, X(0.12f), H, A_APPS);
        st(0xFF2B2B2B, S(0.005f));
        c.drawCircle(X(0.155f), ty - S(0.004f), S(0.016f), st);
        c.drawLine(X(0.155f) - S(0.011f), ty + S(0.009f), X(0.155f) - S(0.02f), ty + S(0.018f), st);
        reg(X(0.12f), tb, X(0.2f), H, A_SEARCH);
        cicon(c, 10, X(0.255f), ty, S(0.06f));
        reg(X(0.21f), tb, X(0.3f), H, 10);
        cicon(c, 11, X(0.355f), ty, S(0.06f));
        reg(X(0.31f), tb, X(0.4f), H, 11);
        st(0xFF2B2B2B, S(0.004f));
        c.drawRoundRect(X(0.645f), ty - S(0.01f), X(0.68f), ty + S(0.01f), S(0.004f), S(0.004f), st);
        p.setColor(0xFF2B2B2B);
        c.drawRect(X(0.649f), ty - S(0.006f), X(0.649f) + (X(0.676f) - X(0.649f)) * data.batt / 100f, ty + S(0.006f), p);
        reg(X(0.62f), tb, X(0.7f), H, A_BATT);
        wifiGlyph(c, X(0.735f), ty - S(0.006f), S(0.04f), data.wifiOn ? 0xFF2B2B2B : 0xFF9A9A9A);
        reg(X(0.7f), tb, X(0.78f), H, A_WIFI);
        fx(c, (timeStr() + ampmS()).toUpperCase().replace(" ", ""), 0.85f, tyF - 0.003f, 0.024f, "inter_500", 0xFF2B2B2B, Paint.Align.CENTER, 0);
        fx(c, two(data.day) + "/" + two(data.month + 1) + "/" + data.year, 0.85f, tyF + 0.013f, 0.018f, "inter_400", 0xFF5A5A5A, Paint.Align.CENTER, 0);
        reg(X(0.78f), tb, X(0.92f), H, A_CAL);
        st(0xFF4A4A4A, S(0.0045f));
        c.drawArc(new RectF(X(0.955f) - S(0.016f), ty - S(0.016f), X(0.955f) + S(0.016f), ty + S(0.016f)), -60, 300, false, st);
        c.drawLine(X(0.955f), ty - S(0.022f), X(0.955f), ty - S(0.004f), st);
        reg(X(0.92f), tb, W, H, A_SETTINGS);
    }

}
