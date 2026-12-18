package com.aura.launcher;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.ColorMatrix;
import android.graphics.ColorMatrixColorFilter;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.os.SystemClock;
import android.view.HapticFeedbackConstants;
import android.view.MotionEvent;
import android.view.View;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.Random;

/**
 * Pantallas de bloqueo de Aura (12 estilos). Dibuja todo en una vista; en modo siempre visible (AOD)
 * pinta la misma escena en negro (los estilos claros se invierten), más tenue y movida unos píxeles
 * cada minuto para no marcar la pantalla.
 */
public class LockStylesView extends View {
    public static final String[] NAMES = {"Árbol y búho", "Dunas", "Reloj de marcas", "Curva 3·1", "Números grandes",
            "Arco de horas", "Verde mínimo", "Calendario de bolsillo", "Calendario café", "Mes en cursiva",
            "Anillo de batería", "Calendario oscuro", "Reloj de tarjeta", "Gato pescador", "Columna", "Aura de color", "Carga",
            "Puntos del año", "Cristal vino", "Menos es más", "Cristal",
            "Conejo enojado", "Árbol en la niebla", "Montañas de cristal", "Hojas verdes", "Pájaro en vuelo", "Verde creativo",
            "Once", "Patrón oscuro", "Buen día", "Curva S", "Año en colores"};
    static final boolean[] LIGHT = {true, false, false, false, false, true, false, true, false, false, false, false, false, false, false, true, true, false, false, true, true,
            false, true, false, false, false, false, false, false, false, false, false};
    /** Contraste extra para el AOD: el fondo medio se va a negro y solo queda lo que resalta. */
    static final float[] AOD_K = {2f, 1, 1, 1, 1, 1, 1, 1, 2.4f, 1.4f, 1.4f, 1.4f, 1.5f, 1, 1.2f, 1.2f, 1.2f, 2.5f, 1.4f, 1.2f, 1.2f,
            1.6f, 2f, 1.5f, 1.5f, 1.5f, 1.5f, 1.3f, 1.3f, 1.3f, 1.2f, 1};
    static final float[] AOD_OFF = {-190, 0, 0, 0, 0, 0, 0, 0, -370, -100, -75, -65, -45, 0, -20, -20, -20, -470, -110, -20, -25,
            -60, -190, -40, -40, -60, -60, -20, -10, -10, -10, 0};
    public static final int[] ACCENT = {0xFF7FB8AE, 0xFFE0A77A, 0xFFFFFFFF, 0xFFE53935, 0xFFFFFFFF, 0xFF333333,
            0xFF2BE39A, 0xFFE53935, 0xFFFFFFFF, 0xFFFFFFFF, 0xFFFFFFFF, 0xFFE06666,
            0xFFF5C518, 0xFF2F6FD8, 0xFFFFFFFF, 0xFF9B7BFF, 0xFFFF6A2B, 0xFFE5484D, 0xFFE6B87A, 0xFFF26A21, 0xFFFF6B35,
            0xFFFFFFFF, 0xFF1E3A8A, 0xFFBFD4EA, 0xFF2FA3A3, 0xFFFFFFFF, 0xFFB6E34A, 0xFFCBC5C5, 0xFFFFFFFF, 0xFFFFFFFF, 0xFFFFFFFF, 0xFFFFB238};

    public interface Listener {
        void onUnlock();

        void onAction(int a); // A_PHONE, A_CAMERA, A_CHAT, A_MUSIC, A_PLAY
    }

    public static final int A_PHONE = 1, A_CAMERA = 2, A_CHAT = 3, A_MUSIC = 4, A_PLAY = 5, A_UNLOCK = 6, A_TORCH = 7, A_CALC = 8;
    /** Acciones 20+i: abren una app (tras el desbloqueo). Se prueba cada paquete de la lista. */
    public static final int A_APP = 20;
    public static final String[][] APPS = {{"com.zhiliaoapp.musically", "com.ss.android.ugc.trill"}, {"com.whatsapp.w4b", "com.whatsapp"},
            {"com.spotify.music"}, {"com.instagram.android"}, {"org.telegram.messenger", "org.telegram.messenger.web"},
            {"com.android.chrome"}, {"com.google.android.youtube"}, {"com.android.vending"}, {"com.google.android.gm"},
            {"com.pinterest"}, {"com.reddit.frontpage"}, {"com.google.android.apps.youtube.music"}, {"com.facebook.katana", "com.facebook.lite"},
            {"com.google.android.apps.photos", "com.sec.android.gallery3d"}, {"com.android.settings"}, {"com.openai.chatgpt"}};
    static final int AP_CHROME = 5, AP_YT = 6, AP_PLAY = 7, AP_GMAIL = 8, AP_PIN = 9, AP_REDDIT = 10, AP_YTM = 11, AP_FB = 12,
            AP_PHOTOS = 13, AP_SETTINGS = 14, AP_GPT = 15, AP_TIKTOK = 0, AP_WA = 1, AP_SPOT = 2, AP_IG = 3, AP_TG = 4;

    public static class Data {
        public int hour, minute, second, day, month, year;
        public boolean h24;
        public String weekday = "", weekdayShort = "", monthName = "";
        public boolean hasWeather;
        public int temp;
        public String weatherDesc = "";
        public int batt = 100;
        public boolean charging, playing, torch;
        public String name = "";
        public int accent;
    }

    private final float d;
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint st = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint tp = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint bp = new Paint(Paint.FILTER_BITMAP_FLAG);
    private final Path path = new Path();
    private final RectF r = new RectF();
    private final Random rnd = new Random();

    private final Typeface thin = Typeface.create("sans-serif-thin", Typeface.NORMAL);
    private final Typeface light = Typeface.create("sans-serif-light", Typeface.NORMAL);
    private final Typeface reg = Typeface.create("sans-serif", Typeface.NORMAL);
    private final Typeface med = Typeface.create("sans-serif-medium", Typeface.NORMAL);
    private final Typeface bold = Typeface.create("sans-serif", Typeface.BOLD);
    private final Typeface black = Typeface.create("sans-serif-black", Typeface.NORMAL);
    private final Typeface script = Typeface.create("cursive", Typeface.NORMAL);
    private final Typeface mono = Typeface.create("monospace", Typeface.BOLD);

    private int style;
    private Data data = new Data();
    private boolean aod;
    private Listener listener;
    private float W, H, u = 1f;
    private Bitmap buf;
    private Canvas bufC;

    private final List<RectF> regR = new ArrayList<>();
    private final List<Integer> regA = new ArrayList<>();
    private float downX, downY;
    private int downA;

    // ── huella: zona fija; mantener el dedo ~0,25 s abre el desbloqueo del sistema (huella/PIN) ──
    private boolean fpOn = true;
    private float fpY = 0.88f;
    private long fpShown = System.currentTimeMillis(), fpDownAt;
    private boolean fpHold;

    public void setFingerprint(boolean on, float yFrac) {
        fpOn = on;
        fpY = Math.max(0.6f, Math.min(0.95f, yFrac));
        wakeFp();
    }

    /** Muestra el indicador (se apaga solo a los ~3 s). */
    public void wakeFp() {
        fpShown = System.currentTimeMillis();
        invalidate();
    }

    private boolean inFp(float x, float y) {
        return false;
    }

    /** Guía de desbloqueo: dos flechas que suben y la huella; desliza hacia arriba y aparece el lector del sistema. */
    private void drawFp(Canvas c) {
        if (!fpOn || aod) return;
        long now = System.currentTimeMillis();
        int acc = data.accent != 0 ? data.accent : 0xFFFFFFFF;
        float cx = W / 2f, cy = H * fpY, R = d * 24f;
        float ph = (now % 1500) / 1500f;
        float lift = fpLift;
        // halo
        p.setShader(new RadialGradient(cx, cy, R * 2.1f, al(acc, 0.20f), 0x00000000, Shader.TileMode.CLAMP));
        c.drawCircle(cx, cy, R * 2.1f, p);
        p.setShader(null);
        p.setColor(al(0xFF000000, 0.32f));
        c.drawCircle(cx, cy, R, p);
        st.setStrokeWidth(d * 1.2f);
        st.setColor(al(0xFFFFFFFF, 0.5f));
        c.drawCircle(cx, cy, R, st);
        IconPack.glyph(c, "fingerprint", true, cx, cy, R * 1.0f, 0xFFFFFFFF);
        // flechas que suben una tras otra
        st.setStrokeWidth(d * 2.2f);
        for (int i = 0; i < 2; i++) {
            float k = (ph + i * 0.28f) % 1f;
            float a = (float) Math.sin(Math.PI * k);
            float y = cy - R - d * 10 - d * 16 * i - d * 8 * k - lift;
            st.setColor(al(0xFFFFFFFF, 0.85f * a));
            c.drawLine(cx - d * 9, y + d * 5, cx, y - d * 3, st);
            c.drawLine(cx + d * 9, y + d * 5, cx, y - d * 3, st);
        }
        tp.setStyle(Paint.Style.FILL);
        tp.setShader(null);
        tp.setTypeface(Typeface.create("sans-serif", Typeface.NORMAL));
        tp.setTextSize(d * 11.5f);
        tp.setTextAlign(Paint.Align.CENTER);
        tp.setLetterSpacing(0.04f);
        tp.setColor(al(0xFFFFFFFF, 0.7f));
        c.drawText("Desliza hacia arriba", cx, cy + R + d * 22, tp);
        if (!aod && isShown()) postInvalidateDelayed(33); // 30 fps; en AOD solo redibuja el reloj (cada 30 s)
    }

    private float fpLift;

    public LockStylesView(Context c) {
        super(c);
        d = c.getResources().getDisplayMetrics().density;
        Bg.init(c);
        Fx.init(c);
        st.setStyle(Paint.Style.STROKE);
        st.setStrokeCap(Paint.Cap.ROUND);
        st.setStrokeJoin(Paint.Join.ROUND);
    }

    public void setListener(Listener l) {
        listener = l;
    }

    public void setLockStyle(int s) {
        s = Math.max(0, Math.min(NAMES.length - 1, s));
        if (s != style) dotsAt = SystemClock.uptimeMillis();
        style = s;
        invalidate();
    }

    public void setData(Data dt) {
        data = dt;
        invalidate();
    }

    private boolean amoled;

    /** Fondo negro AMOLED: el mismo tratamiento del modo siempre visible, pero a brillo completo. */
    public void setAmoled(boolean a) {
        amoled = a;
        invalidate();
    }

    /** Estilos con foto oscura: ya son AMOLED y se dejan intactos. */
    private static final boolean[] AMO_KEEP = new boolean[40];
    /** Estilos claros (fondo blanco, gris claro o foto clara): se invierten solo los grises, los colores se respetan. */
    private static final boolean[] AMO_LIGHT = new boolean[40];

    static {
        for (int i : new int[]{1, 21, 23, 24, 25, 26}) AMO_KEEP[i] = true;
        for (int i : new int[]{5, 7, 15, 16, 19, 20}) AMO_LIGHT[i] = true;
        AMO_KEEP[22] = true; // usa su versión nocturna
        AMO_KEEP[8] = true;
        AMO_KEEP[31] = true;
    }

    private int[] amoRow;

    /**
     * Fondo negro puro respetando el diseño:
     * · estilos oscuros: el color de fondo exacto (y los grises casi negros) pasa a negro; tarjetas, textos y colores quedan igual.
     * · estilos claros: los grises se voltean (blanco → negro, texto oscuro → claro) y todo lo que tiene color se deja como está.
     * Se procesa por franjas para no duplicar la memoria de la pantalla.
     */
    private void amoledize() {
        if (style >= 0 && style < AMO_KEEP.length && AMO_KEEP[style]) return;
        int w = buf.getWidth(), h = buf.getHeight();
        boolean light = style >= 0 && style < AMO_LIGHT.length && AMO_LIGHT[style];
        boolean bgLight = style == 17;
        int crushTo = style == 18 ? 190 : 0;
        boolean noCrush = style == 17; // sus tarjetas negras se distinguen apenas del fondo
        int bg = 0;
        if (!light && crushTo == 0) {
            int[] sm = {buf.getPixel(3, h / 3), buf.getPixel(w - 4, h / 3), buf.getPixel(3, h / 2), buf.getPixel(w - 4, h / 2), buf.getPixel(3, h / 5), buf.getPixel(w - 4, h / 5)};
            for (int a : sm) {
                int n = 0;
                for (int b : sm) if (cdist(a, b) < 10) n++;
                if (n >= 3) {
                    bg = a;
                    break;
                }
            }
        }
        int strip = 64;
        if (amoRow == null || amoRow.length < w * strip) amoRow = new int[w * strip];
        int[] px = amoRow;
        for (int y0 = 0; y0 < h; y0 += strip) {
            int n = Math.min(strip, h - y0);
            buf.getPixels(px, 0, w, 0, y0, w, n);
            for (int i = 0, e = w * n; i < e; i++) {
                int c = px[i];
                int a = c >>> 24;
                if (a == 0) {
                    px[i] = 0xFF000000;
                    continue;
                }
                int r = (c >> 16) & 255, g = (c >> 8) & 255, b = c & 255;
                int mx = Math.max(r, Math.max(g, b)), mn = Math.min(r, Math.min(g, b));
                if (light) {
                    if (mx - mn <= mx * 0.2f + 8) { // gris: se voltea su claridad
                        int dd = 255 - mx - mn;
                        r += dd;
                        g += dd;
                        b += dd;
                        mx += dd;
                    }
                } else if (bg != 0) {
                    int dist = cdist(c, bg);
                    if (dist < 44) {
                        float k = dist <= 22 ? 0f : (dist - 22) / 22f;
                        r = (int) (r * k);
                        g = (int) (g * k);
                        b = (int) (b * k);
                        mx = (int) (mx * k);
                    }
                }
                if (bgLight && mx - mn < 24 && mx > 120 && mx < 236) { // fondo claro de un estilo oscuro (17); el blanco se queda
                    float k = mx < 150 ? (150 - mx) / 30f : mx > 224 ? (mx - 224) / 12f : 0f;
                    r = (int) (r * k);
                    g = (int) (g * k);
                    b = (int) (b * k);
                    mx = (int) (mx * k);
                }
                if (crushTo > 40 && mx < crushTo) { // degradados oscuros de color (18) → negro
                    float k = mx / (float) crushTo;
                    k *= k;
                    r = (int) (r * k);
                    g = (int) (g * k);
                    b = (int) (b * k);
                    mx = (int) (mx * k);
                }
                if (mx < 40 && !noCrush) { // casi negro → negro puro (los píxeles AMOLED se apagan)
                    float k = mx / 40f;
                    k *= k;
                    r = (int) (r * k);
                    g = (int) (g * k);
                    b = (int) (b * k);
                }
                px[i] = 0xFF000000 | (clamp8(r) << 16) | (clamp8(g) << 8) | clamp8(b);
            }
            buf.setPixels(px, 0, w, 0, y0, w, n);
        }
    }

    private static int clamp8(int v) {
        return v < 0 ? 0 : v > 255 ? 255 : v;
    }

    private static int cdist(int a, int b) {
        return Math.abs(((a >> 16) & 255) - ((b >> 16) & 255)) + Math.abs(((a >> 8) & 255) - ((b >> 8) & 255)) + Math.abs((a & 255) - (b & 255));
    }

    public void setAod(boolean a) {
        aod = a;
        invalidate();
    }

    public boolean isAod() {
        return aod;
    }

    @Override
    protected void onSizeChanged(int w, int h, int ow, int oh) {
        W = w;
        H = h;
        u = 1.28f * Math.max(0.8f, Math.min(1.1f, Math.min(h / (d * 760f), w / (d * 350f))));
        buf = null;
    }

    // ───────────────────────── utilidades ─────────────────────────

    static final float[] STYLE_U = {0.85f, 1, 1, 0.85f, 1, 0.85f, 0.9f, 0.9f, 1, 1, 0.8f, 1,
            0.9f, 1, 1, 1, 0.92f, 0.9f, 0.88f, 1, 0.85f, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1};

    private float dp(float v) {
        return v * d * u * (style >= 0 && style < STYLE_U.length ? STYLE_U[style] : 1f);
    }

    private void t(Canvas c, String s, float x, float y, float sz, Typeface tf, int col, Paint.Align al, float sp) {
        if (s == null) return;
        tp.setStyle(Paint.Style.FILL);
        tp.setShader(null);
        tp.setTypeface(tf);
        tp.setTextSize(dp(ts(sz)));
        tp.setColor(col);
        tp.setTextAlign(al);
        tp.setLetterSpacing(sp);
        c.drawText(s, x, y, tp);
    }

    /** Lo pequeño se agranda para que se lea (mínimo ~10 sp); lo grande queda igual. */
    static float ts(float sz) {
        if (sz >= 16 || sz < 6.5f) return sz;
        return Math.min(Math.max(10f, sz * 1.1f), 16f);
    }

    private float tw(String s, float sz, Typeface tf, float sp) {
        tp.setTypeface(tf);
        tp.setTextSize(dp(ts(sz)));
        tp.setLetterSpacing(sp);
        return tp.measureText(s);
    }

    private void reg(float l, float tt, float rr, float b, int a) {
        regR.add(new RectF(l, tt, rr, b));
        regA.add(a);
    }

    private static int al(int c, float a) {
        return (Math.round((c >>> 24) * Math.max(0, Math.min(1, a))) << 24) | (c & 0xFFFFFF);
    }

    private String two(int n) {
        return (n < 10 ? "0" : "") + n;
    }

    private int h12() {
        return data.h24 ? data.hour : (data.hour % 12 == 0 ? 12 : data.hour % 12);
    }

    private String time() {
        return (data.h24 ? two(data.hour) : String.valueOf(h12())) + ":" + two(data.minute);
    }

    private String ampm() {
        return data.hour < 12 ? "am" : "pm";
    }

    private String weather() {
        return data.hasWeather ? data.temp + "°C" : "--°";
    }

    /** Íconos de línea propios: 0 teléfono · 1 cámara · 2 chat · 3 nota · 4 sobre · 5 ajustes. */
    private void glyph(Canvas c, int k, float cx, float cy, float s, int col, boolean fill) {
        st.setColor(col);
        st.setStrokeWidth(s * 0.11f);
        p.setColor(col);
        switch (k) {
            case 0: {
                path.reset();
                path.moveTo(cx - s * 0.42f, cy - s * 0.38f);
                path.quadTo(cx - s * 0.5f, cy + s * 0.05f, cx - s * 0.05f, cy + s * 0.42f);
                path.quadTo(cx + s * 0.25f, cy + s * 0.55f, cx + s * 0.42f, cy + s * 0.35f);
                st.setStrokeWidth(s * 0.2f);
                c.drawPath(path, st);
                break;
            }
            case 1: {
                r.set(cx - s * 0.48f, cy - s * 0.3f, cx + s * 0.48f, cy + s * 0.38f);
                if (fill) c.drawRoundRect(r, s * 0.1f, s * 0.1f, p);
                else c.drawRoundRect(r, s * 0.1f, s * 0.1f, st);
                r.set(cx - s * 0.18f, cy - s * 0.42f, cx + s * 0.18f, cy - s * 0.25f);
                c.drawRect(r, p);
                p.setColor(fill ? 0xFF000000 : col);
                st.setColor(fill ? 0xFF000000 : col);
                c.drawCircle(cx, cy + s * 0.04f, s * 0.17f, st);
                break;
            }
            case 2: {
                r.set(cx - s * 0.45f, cy - s * 0.38f, cx + s * 0.45f, cy + s * 0.22f);
                if (fill) c.drawRoundRect(r, s * 0.12f, s * 0.12f, p);
                else c.drawRoundRect(r, s * 0.12f, s * 0.12f, st);
                path.reset();
                path.moveTo(cx - s * 0.2f, cy + s * 0.2f);
                path.lineTo(cx - s * 0.3f, cy + s * 0.45f);
                path.lineTo(cx + s * 0.05f, cy + s * 0.2f);
                path.close();
                c.drawPath(path, p);
                break;
            }
            case 3: {
                c.drawCircle(cx - s * 0.18f, cy + s * 0.28f, s * 0.16f, p);
                c.drawLine(cx - s * 0.03f, cy + s * 0.28f, cx - s * 0.03f, cy - s * 0.42f, st);
                c.drawLine(cx - s * 0.03f, cy - s * 0.42f, cx + s * 0.3f, cy - s * 0.25f, st);
                break;
            }
            case 4: {
                r.set(cx - s * 0.45f, cy - s * 0.3f, cx + s * 0.45f, cy + s * 0.3f);
                c.drawRect(r, p);
                st.setColor(0xFF000000);
                c.drawLine(r.left, r.top, cx, cy + s * 0.05f, st);
                c.drawLine(r.right, r.top, cx, cy + s * 0.05f, st);
                break;
            }
            default: {
                for (int i = 0; i < 3; i++) {
                    float y = cy - s * 0.3f + i * s * 0.3f;
                    c.drawLine(cx - s * 0.4f, y, cx + s * 0.4f, y, st);
                    c.drawCircle(cx + (i == 1 ? -s * 0.15f : s * 0.15f), y, s * 0.09f, p);
                }
            }
        }
    }

    private void hint(Canvas c, int col) {
        if (aod) return;
        float y = H - dp(26);
        st.setColor(al(col, 0.55f));
        st.setStrokeWidth(dp(1.6f));
        c.drawLine(W / 2f - dp(8), y, W / 2f, y - dp(5), st);
        c.drawLine(W / 2f + dp(8), y, W / 2f, y - dp(5), st);
    }

    // ───────────────────────── dibujo ─────────────────────────

    @Override
    protected void onDraw(Canvas c) {
        if (W <= 0) return;
        if (!aod && !amoled) {
            regR.clear();
            regA.clear();
            scene(c);
            // sin guía de huella: se desbloquea deslizando hacia arriba
            return;
        }
        if (buf == null) {
            buf = Bitmap.createBitmap((int) W, (int) H, Bitmap.Config.ARGB_8888);
            bufC = new Canvas(buf);
        }
        regR.clear();
        regA.clear();
        buf.eraseColor(0);
        scene(bufC);
        if (!aod) {
            // AMOLED sin dañar el skin: no se invierte nada de color; solo el fondo pasa a negro
            amoledize();
            c.drawBitmap(buf, 0, 0, null);
            return;
        }
        c.drawColor(0xFF000000);
        ColorMatrix cm = new ColorMatrix();
        if (LIGHT[style]) {
            cm.set(new float[]{-1, 0, 0, 0, 255, 0, -1, 0, 0, 255, 0, 0, -1, 0, 255, 0, 0, 0, 1, 0});
            ColorMatrix sat = new ColorMatrix();
            sat.setSaturation(0.4f);
            cm.postConcat(sat);
        }
        float k = AOD_K[style], off = AOD_OFF[style];
        if (k != 1f || off != 0f) {
            ColorMatrix ct = new ColorMatrix();
            ct.set(new float[]{k, 0, 0, 0, off, 0, k, 0, 0, off, 0, 0, k, 0, off, 0, 0, 0, 1, 0});
            cm.postConcat(ct);
        }
        if (aod) {
            ColorMatrix dim = new ColorMatrix();
            dim.setScale(0.8f, 0.8f, 0.8f, 1f);
            cm.postConcat(dim);
        }
        bp.setColorFilter(new ColorMatrixColorFilter(cm));
        if (!aod) {
            c.drawBitmap(buf, 0, 0, bp);
            return;
        }
        int m = data.minute;
        float sx = ((m * 37) % 9 - 4) * d, sy = ((m * 53) % 9 - 4) * d;
        c.drawBitmap(buf, sx, sy, bp);
    }

    /** Estilos con el contenido muy pegado arriba: se achican hacia abajo para dejar aire bajo la cámara. */
    private float topK() {
        switch (style) {
            case 5: case 6: case 7: case 19:
                return 0.92f;
            default:
                return 1f;
        }
    }

    /** Estilos que dejaban mucho vacío abajo: todo el bloque baja para quedar centrado en la pantalla. */
    private float downY() {
        switch (style) {
            case 16: return H * 0.085f;
            case 17: return H * 0.1f;
            case 20: return H * 0.12f;
            default: return 0;
        }
    }

    private void scene(Canvas c) {
        float k = topK(), dy = downY();
        if (k != 1f || dy != 0) {
            c.save();
            if (dy != 0) c.translate(0, dy);
            if (k != 1f) c.scale(k, k, W / 2f, H);
            scene0(c);
            c.restore();
        } else scene0(c);
    }

    private void scene0(Canvas c) {
        switch (style) {
            case 1:
                dunes(c);
                break;
            case 2:
                ticks(c);
                break;
            case 3:
                curve(c);
                break;
            case 4:
                bigNumbers(c);
                break;
            case 5:
                hoursArc(c);
                break;
            case 6:
                green(c);
                break;
            case 7:
                pocketCal(c);
                break;
            case 8:
                coffeeCal(c);
                break;
            case 9:
                scriptMonth(c);
                break;
            case 10:
                ring(c);
                break;
            case 11:
                darkCal(c);
                break;
            case 12: flipCard(c); break;
            case 13: fishCat(c); break;
            case 14: column(c); break;
            case 15: colorAura(c); break;
            case 16: charging(c); break;
            case 17: yearDots(c); break;
            case 18: wineGlass(c); break;
            case 19: lessBetter(c); break;
            case 20: glassUi(c); break;
            case 21: bunny(c); break;
            case 22: treeMist(c); break;
            case 23: mountains(c); break;
            case 24: leaves(c); break;
            case 25: bird(c); break;
            case 26: poster(c); break;
            case 27: once(c); break;
            case 28: pattern(c); break;
            case 29: goodDay(c); break;
            case 30: curveS(c); break;
            case 31: yearColors(c); break;
            default:
                tree(c);
        }
    }

    // 0 · Árbol y búho
    private void tree(Canvas c) {
        boolean amo = amoled && !aod;
        int ink = 0xFF0E0E0E;
        if (!Bg.draw(c, amo ? "l0k" : "l0", W, H)) {
            p.setAlpha(255);
            p.setShader(new LinearGradient(0, 0, 0, H, 0xFFC4D9CF, 0xFF6E9C97, Shader.TileMode.CLAMP));
            c.drawRect(0, 0, W, H, p);
            p.setShader(null);
        }
        p.setColor(ink);
        // reloj circular
        float ccx = W * 0.21f, ccy = H * 0.78f, R = W * 0.2f;
        st.setColor(amo ? 0xFFF0EEEA : ink);
        st.setStrokeWidth(dp(1.1f));
        c.drawLine(W * 0.208f, H * 0.6f, W * 0.208f, ccy - R + dp(2), st);
        c.drawCircle(ccx, ccy, R, p);
        if (amo) {
            st.setColor(0x59FFFFFF);
            c.drawCircle(ccx, ccy, R, st);
        }
        t(c, data.weekdayShort.toLowerCase() + " " + data.monthName.substring(0, Math.min(3, data.monthName.length())).toLowerCase() + " " + two(data.day),
                ccx, ccy - R * 0.62f, 12, light, 0xFFFFFFFF, Paint.Align.CENTER, 0);
        t(c, two(h12()), ccx - R * 0.12f, ccy + R * 0.32f, 64, thin, 0xFFFFFFFF, Paint.Align.CENTER, -0.02f);
        t(c, two(data.minute), ccx + R * 0.62f, ccy + R * 0.05f, 22, light, 0xFFFFFFFF, Paint.Align.CENTER, 0);
        if (!data.h24) t(c, ampm(), ccx + R * 0.62f, ccy + R * 0.28f, 16, light, 0xFFFFFFFF, Paint.Align.CENTER, 0);
        t(c, data.batt + "%", ccx, ccy + R * 0.72f, 13, light, 0xFFFFFFFF, Paint.Align.CENTER, 0);
        int seg = 13, on = Math.round(seg * data.batt / 100f);
        for (int i = 0; i < seg; i++) {
            float a = (float) Math.toRadians(180 - i * 10);
            float rr = R * 0.86f;
            float x = ccx + (float) Math.cos(a) * rr, y = ccy + (float) Math.sin(a) * rr;
            p.setColor(i < on ? 0xFFFFFFFF : i == on ? data.accent : 0xFF3A3A3A);
            c.save();
            c.rotate(90 + (180 - i * 10), x, y);
            r.set(x - dp(5), y - dp(4), x + dp(5), y + dp(4));
            c.drawRect(r, p);
            c.restore();
        }
        p.setColor(ink);
        // accesos
        int[] gl = {0, 1, 2, 3};
        int[] ac = {A_PHONE, A_CAMERA, A_CHAT, A_MUSIC};
        for (int i = 0; i < 4; i++) {
            float x = W * (0.48f + i * 0.13f), y = H * 0.9f;
            p.setColor(0xFF000000);
            c.drawCircle(x, y, dp(22), p);
            if (amo) {
                st.setColor(0x40FFFFFF);
                c.drawCircle(x, y, dp(22), st);
            }
            glyph(c, gl[i], x, y, dp(20), 0xFFFFFFFF, true);
            reg(x - dp(26), y - dp(26), x + dp(26), y + dp(26), ac[i]);
        }
    }

    // 1 · Dunas
    private void dunes(Canvas c) {
        if (!Bg.draw(c, "l1", W, H)) c.drawColor(0xFF1A1A1A);
        t(c, time(), W / 2f, H * 0.205f, 58, script, 0xFFFFFFFF, Paint.Align.CENTER, 0.04f);
        t(c, two(data.month + 1) + "." + two(data.day) + " " + data.weekday, W / 2f, H * 0.87f, 20, script, 0xFFFFFFFF, Paint.Align.CENTER, 0);
        hint(c, 0xFFFFFFFF);
    }

    // 2 · Reloj de marcas
    private void ticks(Canvas c) {
        c.drawColor(0xFF000000);
        float cx = W / 2f, cy = H * 0.5f, R = W * 0.36f;
        float mAng = data.minute * 6 + data.second * 0.1f;
        st.setStrokeWidth(dp(5));
        for (int i = 0; i < 12; i++) {
            float ang = i * 30;
            float behind = ((mAng - ang) % 360 + 360) % 360;
            float a = 1f - behind / 360f * 0.95f;
            st.setColor(al(0xFFEDEDED, a));
            double rad = Math.toRadians(ang);
            c.drawLine(cx + (float) Math.sin(rad) * R * 0.86f, cy - (float) Math.cos(rad) * R * 0.86f,
                    cx + (float) Math.sin(rad) * R, cy - (float) Math.cos(rad) * R, st);
        }
        double ha = Math.toRadians((data.hour % 12 + data.minute / 60f) * 30), ma = Math.toRadians(mAng);
        st.setColor(0xFFE8E8E8);
        st.setStrokeWidth(dp(2.2f));
        c.drawLine(cx, cy, cx + (float) Math.sin(ha) * R * 0.6f, cy - (float) Math.cos(ha) * R * 0.6f, st);
        st.setStrokeWidth(dp(1.8f));
        c.drawLine(cx, cy, cx + (float) Math.sin(ma) * R * 0.82f, cy - (float) Math.cos(ma) * R * 0.82f, st);
        p.setAlpha(255);
        p.setShader(new RadialGradient(cx - dp(2), cy - dp(2), dp(6), 0xFFFFFFFF, 0xFF6A6A6A, Shader.TileMode.CLAMP));
        c.drawCircle(cx, cy, dp(5), p);
        p.setShader(null);
        t(c, data.weekday.toLowerCase() + " " + data.day, cx, H * 0.86f, 12, light, 0xFF6A6A6A, Paint.Align.CENTER, 0.2f);
        hint(c, 0xFFFFFFFF);
    }

    /** Borde izquierdo de la curva blanca del estilo 3 a la altura y. */
    private float curveLeft(float y) {
        float bx = W * 0.4f;
        for (int i = 0; i <= 80; i++) {
            float t = i / 80f, u = 1 - t;
            float py = u * u * u * H * 0.80f + 3 * u * u * t * H * 0.74f + 3 * u * t * t * H * 0.36f;
            if (py <= y) {
                bx = u * u * u * W + 3 * u * u * t * W * 0.3f + t * t * t * W * 0.40f;
                break;
            }
        }
        return bx;
    }

    // 3 · Curva 3·1
    private void curve(Canvas c) {
        c.drawColor(0xFF000000);
        path.reset();
        path.moveTo(W * 0.40f, 0);
        path.lineTo(W, 0);
        path.lineTo(W, H * 0.80f);
        path.cubicTo(W * 0.3f, H * 0.74f, W * 0.0f, H * 0.36f, W * 0.40f, 0);
        if (aod) {
            st.setColor(0xFF3A3A3A);
            st.setStrokeWidth(dp(1.5f));
            c.drawPath(path, st);
        } else {
            p.setAlpha(255);
            p.setShader(new LinearGradient(W * 0.3f, 0, W, H * 0.8f, 0xFFF4F4F4, 0xFFD6D6D6, Shader.TileMode.CLAMP));
            c.drawPath(path, p);
            p.setShader(null);
        }
        st.setColor(aod ? 0x22FFFFFF : 0x22000000);
        st.setStrokeWidth(dp(14));
        Path p2 = new Path();
        p2.moveTo(W * 0.55f, 0);
        p2.cubicTo(W * 0.25f, H * 0.3f, W * 0.55f, H * 0.62f, W, H * 0.68f);
        c.drawPath(p2, st);
        String dd = two(data.day);
        int ink = aod ? 0xFFFFFFFF : 0xFF000000, sub = aod ? 0xFFBBBBBB : 0xFF333333;
        float base = H * 0.53f;
        t(c, dd.substring(0, 1), W * 0.48f, base, 140, black, ink, Paint.Align.CENTER, 0);
        t(c, dd.substring(1), W * 0.79f, base + dp(26), 140, black, ink, Paint.Align.CENTER, 0);
        float x = W * 0.38f;
        float ty = base - dp(150);
        p.setColor(data.accent);
        c.drawRect(x - dp(6), ty - dp(10), x - dp(4.5f), ty + dp(14), p);
        String w1 = data.hasWeather ? data.weatherDesc.toUpperCase() : "CLIMA SIN ACTIVAR";
        t(c, w1, x, ty, 8, bold, sub, Paint.Align.LEFT, 0.04f);
        t(c, "TEMPERATURA " + weather(), x, ty + dp(12), 8, bold, sub, Paint.Align.LEFT, 0.04f);
        t(c, data.weekday.toUpperCase(), x, ty + dp(36), 16, bold, ink, Paint.Align.LEFT, 0.02f);
        float my = base + dp(58);
        // la curva blanca se corre a la derecha al bajar: el bloque inferior empieza dentro de ella
        x = Math.max(x, curveLeft(my + dp(32)) + dp(16));
        t(c, data.monthName.toUpperCase(), x, my, 15, bold, ink, Paint.Align.LEFT, 0.02f);
        t(c, "HORA " + time() + (data.h24 ? "" : " " + ampm().toUpperCase()), x, my + dp(16), 8, bold, sub, Paint.Align.LEFT, 0.04f);
        t(c, data.name, x, my + dp(28), 8, bold, sub, Paint.Align.LEFT, 0.04f);
        p.setColor(data.accent);
        c.drawRect(x - dp(9), my + dp(6), x - dp(7.5f), my + dp(30), p);
        int[] gl = {0, 1, 3};
        int[] ac = {A_PHONE, A_CAMERA, A_MUSIC};
        for (int i = 0; i < 3; i++) {
            float ix = W * (0.18f + i * 0.32f), iy = H * 0.92f;
            glyph(c, gl[i], ix, iy, dp(20), 0xFFFFFFFF, true);
            reg(ix - dp(24), iy - dp(24), ix + dp(24), iy + dp(24), ac[i]);
        }
    }

    // 4 · Números grandes
    private void bigNumbers(Canvas c) {
        c.drawColor(0xFF000000);
        String hh = two(h12()), mm = two(data.minute);
        float[][] pos = {{0.24f, 0.46f, 0.35f}, {0.66f, 0.38f, 0.3f}, {0.52f, 0.56f, 0.95f}, {0.74f, 0.66f, 0.45f}};
        String[] dg = {hh.substring(0, 1), hh.substring(1), mm.substring(0, 1), mm.substring(1)};
        float[] sz = {170, 190, 120, 200};
        for (int i = 0; i < 4; i++) {
            float x = W * pos[i][0], y = H * pos[i][1];
            tp.setTypeface(black);
            tp.setTextSize(dp(sz[i]));
            tp.setTextAlign(Paint.Align.CENTER);
            tp.setLetterSpacing(0);
            tp.setStyle(Paint.Style.FILL);
            int top = al(0xFFFFFFFF, pos[i][2]);
            tp.setAlpha(255);
            tp.setShader(new LinearGradient(x - dp(60), y - dp(sz[i]) * 0.7f, x + dp(40), y, top, 0x10FFFFFF, Shader.TileMode.CLAMP));
            c.drawText(dg[i], x, y, tp);
            tp.setShader(null);
        }
        t(c, data.weekday + " " + data.day + " · " + data.batt + "%", W / 2f, H * 0.86f, 11, med, 0xFF7A7A7A, Paint.Align.CENTER, 0.15f);
        hint(c, 0xFFFFFFFF);
    }

    // 5 · Arco de horas
    private void hoursArc(Canvas c) {
        c.drawColor(0xFFF1F1F1);
        int ink = 0xFF333333;
        t(c, data.name, W * 0.08f, H * 0.065f, 18, light, ink, Paint.Align.LEFT, 0.12f);
        st.setColor(ink);
        st.setStrokeWidth(dp(1.4f));
        float xx = W * 0.9f, xy = H * 0.055f;
        c.drawLine(xx - dp(12), xy - dp(12), xx + dp(12), xy + dp(12), st);
        c.drawLine(xx + dp(12), xy - dp(12), xx - dp(12), xy + dp(12), st);
        reg(xx - dp(30), xy - dp(30), xx + dp(30), xy + dp(30), A_UNLOCK);
        float cx = -W * 0.3f, cy = H * 0.5f, R = W * 0.6f;
        st.setColor(0xFFCFCFCF);
        st.setStrokeWidth(dp(1));
        c.drawCircle(cx, cy, R, st);
        for (int k = -2; k <= 2; k++) {
            double a = Math.toRadians(k * 20);
            float px = cx + (float) Math.cos(a) * R, py = cy + (float) Math.sin(a) * R;
            p.setColor(k == 0 ? ink : 0xFFCFCFCF);
            c.drawCircle(px, py, dp(k == 0 ? 3.5f : 3), p);
            if (k == 0) continue;
            int hv = ((h12() + k - 1) % 12 + 12) % 12 + 1;
            float lx = cx + (float) Math.cos(a) * (R + dp(44)), ly = cy + (float) Math.sin(a) * (R + dp(44));
            c.save();
            c.rotate(k * 20 + 30, lx, ly);
            t(c, two(hv), lx, ly + dp(10), 30, mono, 0xFFD2D2D2, Paint.Align.CENTER, 0);
            c.restore();
        }
        float bx = cx + R + dp(30);
        t(c, two(h12()), bx, cy + dp(22), 60, mono, ink, Paint.Align.LEFT, -0.02f);
        float tx = bx + tw(two(h12()), 60, mono, -0.02f) + dp(18);
        t(c, ":" + two(data.minute) + (data.h24 ? "" : " " + ampm()), tx, cy - dp(16), 14, bold, ink, Paint.Align.LEFT, 0);
        t(c, data.weekday + " " + data.day, tx, cy + dp(4), 13, light, 0xFF777777, Paint.Align.LEFT, 0);
        t(c, "batería " + data.batt + "%", tx, cy + dp(22), 13, light, 0xFF777777, Paint.Align.LEFT, 0);
        st.setColor(0xFFAAAAAA);
        c.drawLine(W * 0.62f, H * 0.93f, W * 0.72f, H * 0.93f, st);
        t(c, "Hecho por", W * 0.6f, H * 0.935f, 11, light, 0xFFAAAAAA, Paint.Align.RIGHT, 0);
        t(c, data.name, W * 0.74f, H * 0.935f, 11, reg, 0xFF222222, Paint.Align.LEFT, 0);
        t(c, "© " + data.year + " Aura. Desliza hacia arriba para entrar.", W * 0.92f, H * 0.958f, 9, light, 0xFFAAAAAA, Paint.Align.RIGHT, 0);
    }

    // 6 · Verde mínimo
    private void green(Canvas c) {
        c.drawColor(0xFF121212);
        path.reset();
        path.moveTo(W * 0.62f, 0);
        path.lineTo(W, 0);
        path.lineTo(W, H * 0.5f);
        path.close();
        p.setAlpha(255);
        p.setShader(new LinearGradient(W * 0.7f, 0, W, H * 0.4f, 0x55FFFFFF, 0x05FFFFFF, Shader.TileMode.CLAMP));
        c.drawPath(path, p);
        p.setShader(null);
        t(c, String.valueOf(data.day), W * 0.47f, H * 0.32f, 140, thin, data.accent, Paint.Align.CENTER, 0);
        t(c, data.monthName.toUpperCase(), W * 0.47f, H * 0.52f, 13, reg, 0xFF555555, Paint.Align.CENTER, 0.55f);
        t(c, data.weekday.toUpperCase(), W * 0.47f, H * 0.555f, 13, reg, 0xFF555555, Paint.Align.CENTER, 0.55f);
        float y = H * 0.595f;
        t(c, time(), W * 0.47f - dp(18), y, 15, reg, data.accent, Paint.Align.RIGHT, 0.35f);
        p.setColor(0xFF4A4A4A);
        c.drawCircle(W * 0.47f, y - dp(6), dp(9), p);
        c.drawCircle(W * 0.47f + dp(8), y - dp(9), dp(7), p);
        t(c, data.batt + "%", W * 0.47f + dp(24), y, 15, reg, data.accent, Paint.Align.LEFT, 0.35f);
        hint(c, data.accent);
    }

    // 7 · Calendario de bolsillo
    private void monthGrid(Canvas c, float x0, float y0, float cw, float ch, int style) {
        Calendar k = Calendar.getInstance();
        k.set(Calendar.DAY_OF_MONTH, 1);
        int first = k.get(Calendar.DAY_OF_WEEK) - 1; // domingo = 0
        int days = k.getActualMaximum(Calendar.DAY_OF_MONTH);
        for (int dd = 1; dd <= days; dd++) {
            int cell = first + dd - 1;
            float x = x0 + (cell % 7) * cw, y = y0 + (cell / 7) * ch;
            boolean today = dd == data.day, past = dd < data.day;
            if (style == 0) { // bolsillo
                r.set(x + dp(2), y + dp(2), x + cw - dp(2), y + ch - dp(2));
                p.setColor(today ? 0xFFD9D9D9 : past ? 0xFFEAEAEA : 0xFFFFFFFF);
                c.drawRoundRect(r, dp(10), dp(10), p);
                st.setColor(today ? 0xFF111111 : past ? 0xFF777777 : 0xFFE6E6E6);
                st.setStrokeWidth(dp(today ? 2.2f : past ? 1.6f : 1f));
                c.drawRoundRect(r, dp(10), dp(10), st);
                t(c, String.valueOf(dd), r.left + dp(6), r.top + dp(17), 13, bold, past || today ? 0xFF111111 : 0xFF333333, Paint.Align.LEFT, 0);
            } else if (style == 1) { // café
                float cx = x + cw / 2f, cy = y + ch / 2f, s = Math.min(cw, ch) * 0.3f;
                r.set(cx - s, cy - s, cx + s, cy + s);
                if (today) {
                    p.setColor(0xF2FFFFFF);
                    c.drawRoundRect(r, s * 0.45f, s * 0.45f, p);
                }
                st.setColor(0xCCFFFFFF);
                st.setStrokeWidth(dp(1));
                c.drawRoundRect(r, s * 0.45f, s * 0.45f, st);
                t(c, String.valueOf(dd), cx, cy + dp(3.5f), 9, light, today ? 0xFF5E665C : 0xFFFFFFFF, Paint.Align.CENTER, 0);
            }
        }
    }

    private void pocketCal(Canvas c) {
        c.drawColor(0xFFFFFFFF);
        t(c, data.monthName, W / 2f, H * 0.19f, 36, bold, 0xFF111111, Paint.Align.CENTER, -0.01f);
        p.setColor(data.accent);
        c.drawCircle(W / 2f + tw(data.monthName, 36, bold, -0.01f) / 2f + dp(8), H * 0.19f - dp(4), dp(5), p);
        String[] hd = {"DOM", "LUN", "MAR", "MIÉ", "JUE", "VIE", "SÁB"};
        float x0 = W * 0.05f, cw = W * 0.9f / 7f, y0 = H * 0.27f;
        for (int i = 0; i < 7; i++) t(c, hd[i], x0 + cw * (i + 0.5f), y0 - dp(10), 10, med, 0xFF888888, Paint.Align.CENTER, 0.05f);
        monthGrid(c, x0, y0, cw, cw * 1.15f, 0);
        float py = H * 0.8f;
        String[] chips = {"Todo", data.name, data.batt + "% batería", time()};
        float x = W * 0.06f;
        for (int i = 0; i < chips.length; i++) {
            float w = tw(chips[i], 11, med, 0) + dp(24);
            r.set(x, py, x + w, py + dp(28));
            p.setColor(i == 1 ? 0xFFDDDDDD : 0xFFFFFFFF);
            c.drawRoundRect(r, dp(14), dp(14), p);
            st.setColor(i == 1 ? 0xFF555555 : 0xFFE0E0E0);
            st.setStrokeWidth(dp(1));
            c.drawRoundRect(r, dp(14), dp(14), st);
            t(c, chips[i], r.centerX(), r.centerY() + dp(4), 11, med, 0xFF333333, Paint.Align.CENTER, 0);
            x += w + dp(8);
        }
        hint(c, 0xFF333333);
    }

    // 8 · Calendario café
    private void coffeeCal(Canvas c) {
        if (!Bg.draw(c, amoled && !aod ? "l8k" : "l8", W, H)) c.drawColor(0xFF9AA196);
        float x0 = W * 0.17f, x1 = W * 0.83f, y = H * 0.35f;
        t(c, two(data.day), x0, y - dp(22), 16, light, 0xFFFFFFFF, Paint.Align.LEFT, 0.02f);
        t(c, data.monthName, x0, y, 17, light, 0xFFFFFFFF, Paint.Align.LEFT, 0.02f);
        String yr = String.valueOf(data.year);
        t(c, yr.substring(0, 2), x1, y - dp(16), 11, light, 0xFFFFFFFF, Paint.Align.RIGHT, 0);
        t(c, yr.substring(2), x1, y - dp(4), 11, light, 0xFFFFFFFF, Paint.Align.RIGHT, 0);
        String[] hd = {"Do", "Lu", "Ma", "Mi", "Ju", "Vi", "Sá"};
        float cw = (x1 - x0) / 7f;
        for (int i = 0; i < 7; i++) t(c, hd[i], x0 + cw * (i + 0.5f), H * 0.415f, 9, light, 0xFFFFFFFF, Paint.Align.CENTER, 0);
        monthGrid(c, x0, H * 0.44f, cw, cw * 1.15f, 1);
        t(c, time() + "  ·  " + data.batt + "%", W / 2f, H * 0.09f, 14, light, 0xFFFFFFFF, Paint.Align.CENTER, 0.1f);
    }

    // 9 · Mes en cursiva
    private void scriptMonth(Canvas c) {
        p.setAlpha(255);
        if (amoled && !aod) c.drawColor(0xFF000000);
        else {
            p.setShader(new RadialGradient(W * 0.6f, H * 0.2f, H * 0.8f, 0xFF4A4A4A, 0xFF1E1E1E, Shader.TileMode.CLAMP));
            c.drawRect(0, 0, W, H, p);
            p.setShader(null);
        }
        float lx = W * 0.5f;
        st.setColor(0xFFFFFFFF);
        st.setStrokeWidth(dp(2));
        c.drawLine(lx, H * 0.1f, lx, H * 0.43f, st);
        c.save();
        c.rotate(90, lx + dp(18), H * 0.22f);
        t(c, data.hasWeather ? data.weatherDesc.toUpperCase() : "CLIMA", lx + dp(18), H * 0.22f, 11, bold, 0xFFFFFFFF, Paint.Align.LEFT, 0.04f);
        c.restore();
        c.save();
        c.rotate(90, lx - dp(6), H * 0.22f);
        t(c, weather(), lx - dp(6), H * 0.22f, 9, reg, 0xFFDDDDDD, Paint.Align.LEFT, 0);
        c.restore();
        t(c, two(data.day), W * 0.62f, H * 0.6f, 110, black, 0x22FFFFFF, Paint.Align.CENTER, 0);
        t(c, data.monthName, W / 2f, H * 0.56f, 54, script, 0xFFFFFFFF, Paint.Align.CENTER, 0);
        t(c, data.weekday.toLowerCase(), W * 0.56f, H * 0.6f, 22, script, 0xFFFFFFFF, Paint.Align.CENTER, 0);
        String hw = HomeStylesView.words(h12() == 1 ? 1 : h12());
        if (h12() == 1) hw = "una";
        String mw = data.minute == 0 ? "en punto" : HomeStylesView.words(data.minute);
        float w1 = tw(hw.toUpperCase() + " ", 15, reg, 0), w2 = tw(mw.toUpperCase(), 15, bold, 0);
        float sx = W / 2f - (w1 + w2) / 2f;
        t(c, hw.toUpperCase() + " ", sx, H * 0.67f, 15, reg, 0xFFFFFFFF, Paint.Align.LEFT, 0);
        t(c, mw.toUpperCase(), sx + w1, H * 0.67f, 15, bold, 0xFFFFFFFF, Paint.Align.LEFT, 0);
        t(c, data.name, W / 2f, H * 0.695f, 10, med, 0xFFDDDDDD, Paint.Align.CENTER, 0.05f);
        t(c, "desliza para entrar", W / 2f, H * 0.78f, 10, reg, 0xFFBBBBBB, Paint.Align.CENTER, 0.05f);
        c.drawLine(lx, H * 0.86f, lx, H * 0.93f, st);
    }

    // 10 · Anillo de batería
    private void ring(Canvas c) {
        c.drawColor(0xFF000000);
        float cy = H * 0.5f;
        // arco de segundos: marcas fijas, sin cruzar el círculo de los segundos
        float acx = W * 0.45f, R = W * 0.33f;
        st.setStrokeCap(Paint.Cap.ROUND);
        for (int i = 0; i <= 32; i++) {
            float ang = 130 + i * 100f / 32f;
            if (Math.abs(ang - 180) < 9.5f) continue;
            double a = Math.toRadians(ang);
            float fade = 1f - Math.abs(i - 16) / 16f;
            st.setColor(al(0xFFFFFFFF, 0.1f + 0.5f * fade));
            st.setStrokeWidth(Math.max(d * 1.1f, W * 0.0028f));
            float r1 = R, r2 = R - W * 0.028f;
            c.drawLine(acx + (float) Math.cos(a) * r1, cy + (float) Math.sin(a) * r1, acx + (float) Math.cos(a) * r2, cy + (float) Math.sin(a) * r2, st);
        }
        float sx = acx - R + W * 0.004f, br = W * 0.036f;
        p.setColor(0xFF000000);
        c.drawCircle(sx, cy, br + d * 3, p);
        st.setColor(0xFFEDEDED);
        st.setStrokeWidth(Math.max(d * 1.2f, W * 0.003f));
        c.drawCircle(sx, cy, br, st);
        if (!aod) {
            tp.setTypeface(reg);
            tp.setTextSize(fsz(0.03f));
            Paint.FontMetrics fm = tp.getFontMetrics();
            float base = cy - (fm.ascent + fm.descent) / 2f;
            tf(c, two(data.second), sx / W, base / H, 0.03f, reg, 0xFFEDEDED, Paint.Align.CENTER, 0);
        }
        // hora
        tp.setTypeface(light);
        tp.setTextSize(fsz(0.06f));
        Paint.FontMetrics fm2 = tp.getFontMetrics();
        float tb = cy - (fm2.ascent + fm2.descent) / 2f;
        tf(c, time(), 0.2f, tb / H, 0.06f, light, 0xFFF2F2F2, Paint.Align.LEFT, 0);
        // batería
        float bx = W * 0.49f, brr = W * 0.083f, sw = W * 0.03f;
        st.setStrokeCap(Paint.Cap.BUTT);
        st.setStrokeWidth(sw);
        st.setColor(0xFF5A5A5A);
        c.drawCircle(bx, cy, brr, st);
        st.setColor(0xFFFFFFFF);
        r.set(bx - brr, cy - brr, bx + brr, cy + brr);
        c.drawArc(r, -90 + 3.6f * (100 - data.batt), 3.6f * data.batt, false, st);
        st.setStrokeCap(Paint.Cap.ROUND);
        tp.setTypeface(med);
        tp.setTextSize(fsz(0.032f));
        Paint.FontMetrics fm3 = tp.getFontMetrics();
        tf(c, data.batt + "%", 0.49f, (cy - (fm3.ascent + fm3.descent) / 2f) / H, 0.032f, med, 0xFFFFFFFF, Paint.Align.CENTER, 0);
        // accesos en círculos iguales, con aire entre ellos
        int[] gl = {0, 2, 1};
        int[] ac = {A_PHONE, A_CHAT, A_CAMERA};
        float ir = W * 0.045f;
        for (int i = 0; i < 3; i++) {
            float x = W * (0.665f + i * 0.115f);
            st.setColor(0xFFD6D6D6);
            st.setStrokeWidth(Math.max(d * 1.2f, W * 0.003f));
            c.drawCircle(x, cy, ir, st);
            glyph(c, gl[i], x, cy, ir * 0.95f, 0xFFB0B0B0, true);
            reg(x - ir * 1.25f, cy - ir * 1.25f, x + ir * 1.25f, cy + ir * 1.25f, ac[i]);
        }
        // música: tres cuadros quietos; llenos si suena, vacíos si está en pausa
        float my = H * 0.432f, q = W * 0.026f, gap = W * 0.007f, right = W * 0.94f;
        for (int i = 0; i < 3; i++) {
            float l = right - (3 - i) * q - (2 - i) * gap;
            r.set(l, my - q, l + q, my);
            if (data.playing) {
                p.setColor(0xFFFFFFFF);
                c.drawRect(r, p);
            } else {
                st.setColor(0xFFFFFFFF);
                st.setStrokeWidth(d * 1.2f);
                c.drawRect(r, st);
            }
        }
        float lx = right - 3 * q - 2 * gap - W * 0.022f;
        tf(c, "MÚSICA", lx / W, (my - q * 0.08f) / H, 0.034f, reg, 0xFFFFFFFF, Paint.Align.RIGHT, 0.02f);
        reg(lx - W * 0.22f, my - q * 2.2f, right + W * 0.02f, my + q * 0.8f, A_PLAY);
        tf(c, data.weekday + " " + data.day + "  ·  " + data.name, 0.5f, 0.585f, 0.03f, reg, 0xFF8E8E8E, Paint.Align.CENTER, 0.1f);
        hint(c, 0xFFFFFFFF);
    }

    // 11 · Calendario oscuro
    private void darkCal(Canvas c) {
        int bg = 0xFF2D2E30;
        c.drawColor(bg);
        t(c, time(), W / 2f, H * 0.2f, 54, thin, 0xFFEDEDED, Paint.Align.CENTER, 0);
        t(c, data.weekday + " " + data.day + " · " + data.batt + "%", W / 2f, H * 0.245f, 12, reg, 0xFF9A9A9A, Paint.Align.CENTER, 0.05f);
        float l = W * 0.12f, rr = W * 0.88f, top = H * 0.36f, bot = H * 0.76f;
        r.set(l, top, rr, bot);
        p.setColor(bg);
        p.setShadowLayer(dp(14), dp(6), dp(6), 0x99000000);
        c.drawRoundRect(r, dp(34), dp(34), p);
        p.setShadowLayer(dp(14), -dp(5), -dp(5), 0x22FFFFFF);
        c.drawRoundRect(r, dp(34), dp(34), p);
        p.clearShadowLayer();
        t(c, data.monthName + " " + data.year, W / 2f, top + dp(40), 15, med, 0xFFDDDDDD, Paint.Align.CENTER, 0.04f);
        String[] hd = {"L", "M", "M", "J", "V", "S", "D"};
        float cw = (rr - l - dp(36)) / 7f, x0 = l + dp(18);
        for (int i = 0; i < 7; i++)
            t(c, hd[i], x0 + cw * (i + 0.5f), top + dp(74), 11, med, i == 6 ? data.accent : 0xFFEEEEEE, Paint.Align.CENTER, 0);
        st.setColor(0xFF444548);
        st.setStrokeWidth(dp(1));
        c.drawLine(x0, top + dp(88), rr - dp(18), top + dp(88), st);
        Calendar k = Calendar.getInstance();
        k.set(Calendar.DAY_OF_MONTH, 1);
        int first = (k.get(Calendar.DAY_OF_WEEK) + 5) % 7; // lunes = 0
        k.add(Calendar.DAY_OF_MONTH, -first);
        float rowH = (bot - top - dp(110)) / 6f;
        for (int i = 0; i < 42; i++) {
            int dd = k.get(Calendar.DAY_OF_MONTH);
            boolean inMonth = k.get(Calendar.MONTH) == data.month;
            int col = i % 7;
            float x = x0 + cw * (col + 0.5f), y = top + dp(112) + (i / 7) * rowH;
            int color = !inMonth ? 0xFF5E5F62 : col == 6 ? data.accent : 0xFFEEEEEE;
            if (inMonth && dd == data.day) {
                p.setColor(0x33FFFFFF);
                c.drawCircle(x, y - dp(4), dp(13), p);
            }
            t(c, String.valueOf(dd), x, y, 12, med, color, Paint.Align.CENTER, 0);
            k.add(Calendar.DAY_OF_MONTH, 1);
        }
        StringBuilder sb = new StringBuilder();
        for (char ch : data.name.toCharArray()) sb.append(ch).append(' ');
        t(c, sb.toString().trim(), W / 2f, H * 0.9f, 22, light, 0xFFEEEEEE, Paint.Align.CENTER, 0.2f);
    }

    // ═════════════════════════ bloqueos 12–20 ═════════════════════════

    private void rrect(Canvas c, float l, float tt, float rr2, float b, float rad, int col) {
        r.set(l, tt, rr2, b);
        p.setShader(null);
        p.setColor(col);
        c.drawRoundRect(r, rad, rad, p);
    }

    private void rstroke(Canvas c, float l, float tt, float rr2, float b, float rad, int col, float sw) {
        r.set(l, tt, rr2, b);
        st.setColor(col);
        st.setStrokeWidth(sw);
        c.drawRoundRect(r, rad, rad, st);
    }

    private String mon3() {
        return data.monthName.substring(0, Math.min(3, data.monthName.length()));
    }

    private void cloudL(Canvas c, float cx, float cy, float s, int col) {
        st.setColor(col);
        st.setStrokeWidth(s * 0.1f);
        path.reset();
        path.addCircle(cx - s * 0.3f, cy + s * 0.05f, s * 0.28f, Path.Direction.CW);
        path.addCircle(cx + s * 0.08f, cy - s * 0.12f, s * 0.36f, Path.Direction.CW);
        path.addCircle(cx + s * 0.42f, cy + s * 0.08f, s * 0.26f, Path.Direction.CW);
        c.drawPath(path, st);
    }

    // 12 · Reloj de tarjeta
    private void flipCard(Canvas c) {
        int acc = data.accent;
        c.drawColor(0xFF1E1E1F);
        p.setColor(0x0DFFFFFF);
        for (float y = 0; y < H; y += dp(3)) for (float x = (y / dp(3)) % 2 == 0 ? 0 : dp(1.5f); x < W; x += dp(3)) c.drawRect(x, y, x + dp(1), y + dp(1), p);
        float cx = W / 2f, top = H * 0.1f;
        rrect(c, W * 0.18f, top + dp(10), W * 0.82f, top + dp(96), dp(10), 0xFF151516);
        r.set(W * 0.25f, top, W * 0.75f, top + dp(62));
        p.setAlpha(255);
        p.setShader(new LinearGradient(0, r.top, 0, r.bottom, 0xFFFFFFFF, 0xFFD9D9D9, Shader.TileMode.CLAMP));
        c.drawRoundRect(r, dp(4), dp(4), p);
        p.setShader(null);
        st.setColor(0xFF9A9A9A);
        st.setStrokeWidth(dp(1));
        c.drawRoundRect(r, dp(4), dp(4), st);
        st.setColor(0x22000000);
        c.drawLine(r.left, r.centerY(), r.right, r.centerY(), st);
        Typeface cond = Typeface.create("sans-serif-condensed", Typeface.BOLD);
        String tm = data.h24 ? two(data.hour) + ":" + two(data.minute) : time();
        float sz = 46;
        while (tw(tm, sz, cond, 0) > r.width() * 0.88f && sz > 20) sz -= 1;
        t(c, tm, cx, r.centerY() + dp(sz) * 0.36f, sz, cond, 0xFF111111, Paint.Align.CENTER, 0);
        t(c, mon3().toLowerCase() + " " + data.day + ", " + data.weekday.toLowerCase(), W * 0.27f, top + dp(84), 11, light, 0xFFBBBBBB, Paint.Align.LEFT, 0.02f);
        float y = H * 0.56f, x0 = W * 0.27f, x1 = W * 0.73f;
        st.setColor(0xFFDDDDDD);
        st.setStrokeWidth(dp(1));
        c.drawLine(W * 0.12f, y, W * 0.5f, y, st);
        diamond(c, W * 0.52f, y, dp(3), 0xFFFFFFFF);
        t(c, data.weekday.toLowerCase(), W * 0.88f, y + dp(2), 20, med, acc, Paint.Align.RIGHT, 0);
        t(c, data.name, W * 0.12f, y + dp(18), 7.5f, reg, 0xFFBBBBBB, Paint.Align.LEFT, 0.3f);
        float ry = y + dp(40), bl = W * 0.42f;
        t(c, two(data.day) + "  |  " + String.valueOf(data.year).substring(2), bl - dp(12), ry + dp(18), 9, light, 0xFFDDDDDD, Paint.Align.RIGHT, 0.1f);
        rrect(c, bl, ry, W * 0.88f, ry + dp(28), 0, 0xFF444446);
        rstroke(c, bl + dp(10), ry + dp(9), bl + dp(20), ry + dp(19), dp(1.5f), 0xFFDDDDDD, dp(1));
        t(c, data.monthName.toLowerCase(), W * 0.86f, ry + dp(18), 12, light, 0xFFEEEEEE, Paint.Align.RIGHT, 0);
        float wy = ry + dp(40);
        t(c, (data.hasWeather ? data.temp + "°" : "--°") + "  |  " + data.batt + "%", bl - dp(12), wy + dp(18), 9, light, 0xFFDDDDDD, Paint.Align.RIGHT, 0.1f);
        rrect(c, bl, wy, W * 0.88f, wy + dp(28), 0, 0xFF444446);
        cloudL(c, bl + dp(15), wy + dp(14), dp(10), 0xFFDDDDDD);
        String wd = data.hasWeather ? data.weatherDesc.toLowerCase() + ", " + data.temp + "°c" : "sin clima";
        float ws = 12;
        while (tw(wd, ws, light, 0) > W * 0.88f - bl - dp(36) && ws > 7) ws -= 0.5f;
        t(c, wd, W * 0.86f, wy + dp(18), ws, light, 0xFFEEEEEE, Paint.Align.RIGHT, 0);
        float ly = wy + dp(46);
        diamond(c, W * 0.47f, ly, dp(3), 0xFFFFFFFF);
        st.setColor(0xFFDDDDDD);
        c.drawLine(W * 0.49f, ly, W * 0.88f, ly, st);
        float band = H * 0.83f;
        p.setAlpha(255);
        p.setShader(new LinearGradient(0, band, 0, H, 0xFF262627, 0xFF1A1A1B, Shader.TileMode.CLAMP));
        c.drawRect(0, band, W, H, p);
        p.setShader(null);
        int[] gl = {1, 2, 0};
        int[] ac = {A_CAMERA, A_CHAT, A_PHONE};
        for (int i = 0; i < 3; i++) {
            float ix = W * (0.62f + i * 0.12f), iy = band + dp(44);
            r.set(ix - dp(18), iy - dp(18), ix + dp(18), iy + dp(18));
            p.setAlpha(255);
            p.setShader(new LinearGradient(0, r.top, 0, r.bottom, 0xFF2E2E30, 0xFF0E0E0F, Shader.TileMode.CLAMP));
            c.drawRoundRect(r, dp(9), dp(9), p);
            p.setShader(null);
            glyph(c, gl[i], ix, iy, dp(18), 0xFFFFFFFF, true);
            reg(ix - dp(22), iy - dp(22), ix + dp(22), iy + dp(22), ac[i]);
        }
    }

    private void diamond(Canvas c, float cx, float cy, float s, int col) {
        path.reset();
        path.moveTo(cx, cy - s);
        path.lineTo(cx + s, cy);
        path.lineTo(cx, cy + s);
        path.lineTo(cx - s, cy);
        path.close();
        p.setColor(col);
        c.drawPath(path, p);
    }

    // 13 · Gato pescador
    private void fishCat(Canvas c) {
        int ink = aod || amoled ? 0xFFE6E6E6 : 0xFF111111;
        if (aod || amoled) {
            c.drawColor(0xFF000000);
            Bg.draw(c, "l13a", W, H);
        } else if (!Bg.draw(c, "l13", W, H)) {
            c.drawColor(0xFFF6F3EA);
            p.setColor(0xFF2F7BDB);
            c.drawRect(0, H * 0.6f, W, H, p);
        }
        String dl = data.weekday + ", " + data.day + " de " + data.monthName.toLowerCase();
        float ds = tfShrink(dl, 0.058f, bold, 0, 0.82f);
        tf(c, dl, 0.5f, 0.1f, ds, bold, ink, Paint.Align.CENTER, 0);
        String tm = time();
        float ts2 = tfShrink(tm, 0.26f, bold, -0.02f, 0.8f);
        tf(c, tm, 0.5f, 0.205f, ts2, bold, ink, Paint.Align.CENTER, -0.02f);
        if (aod) return;
        float by = Math.min(H * 0.917f, H - d * 64), rr2 = W * 0.06f;
        float[] bxs = {W * 0.18f, W * 0.806f};
        for (int k = 0; k < 2; k++) {
            boolean on = k == 0 && data.torch;
            p.setColor(on ? 0xFFFFFFFF : 0x661A3A66);
            c.drawCircle(bxs[k], by, rr2, p);
            int gc = on ? 0xFF1A3A66 : 0xFFFFFFFF;
            if (k == 0) {
                // linterna
                float x = bxs[k], s = rr2 * 0.9f;
                p.setColor(gc);
                r.set(x - s * 0.22f, by - s * 0.5f, x + s * 0.22f, by - s * 0.2f);
                c.drawRoundRect(r, s * 0.06f, s * 0.06f, p);
                path.reset();
                path.moveTo(x - s * 0.22f, by - s * 0.18f);
                path.lineTo(x + s * 0.22f, by - s * 0.18f);
                path.lineTo(x + s * 0.13f, by + s * 0.02f);
                path.lineTo(x - s * 0.13f, by + s * 0.02f);
                path.close();
                c.drawPath(path, p);
                r.set(x - s * 0.13f, by + s * 0.02f, x + s * 0.13f, by + s * 0.55f);
                c.drawRoundRect(r, s * 0.05f, s * 0.05f, p);
                p.setColor(on ? 0xFFFFFFFF : 0xFF1A3A66);
                c.drawCircle(x, by + s * 0.2f, s * 0.045f, p);
                reg(x - rr2 * 1.4f, by - rr2 * 1.4f, x + rr2 * 1.4f, by + rr2 * 1.4f, A_TORCH);
            } else {
                glyph(c, 1, bxs[k], by, rr2 * 0.85f, gc, true);
                reg(bxs[k] - rr2 * 1.4f, by - rr2 * 1.4f, bxs[k] + rr2 * 1.4f, by + rr2 * 1.4f, A_CAMERA);
            }
        }
        p.setColor(0xFFFFFFFF);
        float hy = H - d * 14;
        r.set(W * 0.32f, hy - d * 2.5f, W * 0.68f, hy + d * 2.5f);
        c.drawRoundRect(r, d * 2.5f, d * 2.5f, p);
    }

    private void fish(Canvas c, float x, float y, float s, int col, boolean left) {
        float d2 = left ? -1 : 1;
        p.setColor(col);
        r.set(x - s, y - s * 0.45f, x + s, y + s * 0.45f);
        c.drawOval(r, p);
        path.reset();
        path.moveTo(x - d2 * s * 0.8f, y);
        path.lineTo(x - d2 * s * 1.5f, y - s * 0.5f);
        path.lineTo(x - d2 * s * 1.5f, y + s * 0.5f);
        path.close();
        c.drawPath(path, p);
        p.setColor(col == 0xFFFFFFFF ? 0xFF111111 : 0xFFFFFFFF);
        c.drawCircle(x + d2 * s * 0.5f, y - s * 0.08f, s * 0.1f, p);
    }

    // 14 · Columna
    private void column(Canvas c) {
        c.drawColor(0xFF0E0E0F);
        float l = W * 0.24f, rr2 = W * 0.76f;
        p.setAlpha(255);
        p.setShader(new LinearGradient(l, 0, rr2, 0, new int[]{0xFF1A1A1B, 0xFF222224, 0xFF1A1A1B}, null, Shader.TileMode.CLAMP));
        c.drawRect(l, 0, rr2, H, p);
        p.setShader(null);
        st.setColor(0xFF000000);
        st.setStrokeWidth(dp(3));
        c.drawLine(l, 0, l, H, st);
        c.drawLine(rr2, 0, rr2, H, st);
        float cx = W / 2f, y = H * 0.12f;
        p.setColor(0xFFFFFFFF);
        c.drawCircle(cx, y, dp(36), p);
        st.setColor(0xFF000000);
        st.setStrokeWidth(dp(2));
        c.drawCircle(cx, y, dp(36), st);
        t(c, data.batt + "%", cx, y + dp(7), 19, bold, 0xFF111111, Paint.Align.CENTER, 0);
        p.setColor(0xFF000000);
        c.drawCircle(cx + dp(34), y + dp(28), dp(18), p);
        st.setColor(0xFFFFFFFF);
        st.setStrokeWidth(dp(1.5f));
        c.drawCircle(cx + dp(34), y + dp(28), dp(16), st);
        t(c, data.hasWeather ? data.temp + "°C" : "--°", cx + dp(34), y + dp(32), 9, bold, 0xFFFFFFFF, Paint.Align.CENTER, 0);
        t(c, two(h12()) + ":", cx, y + dp(102), 36, bold, 0xFFFFFFFF, Paint.Align.CENTER, 0);
        t(c, two(data.minute), cx, y + dp(150), 36, bold, 0xFFFFFFFF, Paint.Align.CENTER, 0);
        Typeface serif = Typeface.create("serif", Typeface.BOLD);
        t(c, "-" + data.weekday.toUpperCase() + "-", cx, y + dp(200), 17, serif, 0xFFFFFFFF, Paint.Align.CENTER, 0.08f);
        t(c, "-" + data.day + " " + mon3().toUpperCase() + "-", cx, y + dp(220), 11, serif, 0xFFFFFFFF, Paint.Align.CENTER, 0.3f);
        int[] gl = {1, 3, 2, 0};
        int[] ac = {A_CAMERA, A_MUSIC, A_CHAT, A_PHONE};
        for (int i = 0; i < 4; i++) {
            float iy = H * 0.6f + i * dp(54);
            p.setColor(0xFFEDE8EE);
            c.drawCircle(cx, iy, dp(16), p);
            glyph(c, gl[i], cx, iy, dp(14), 0xFF111111, true);
            reg(cx - dp(22), iy - dp(22), cx + dp(22), iy + dp(22), ac[i]);
        }
    }

    // 15 · Aura de color
    private void colorAura(Canvas c) {
        int ink = 0xFF23232B, soft = 0xFF5A5A66;
        c.drawColor(0xFFE9EAEC);
        p.setColor(0x12000000);
        float g = Math.max(d * 3.2f, W * 0.0075f);
        for (float y = g / 2; y < H; y += g) for (float x = g / 2; x < W; x += g) c.drawCircle(x, y, g * 0.13f, p);
        tf(c, data.name, 0.5f, 0.062f, 0.022f, med, ink, Paint.Align.CENTER, 0.15f);
        // resplandor de colores detrás del cuadro de cristal
        float cx = W * 0.5f, cy = H * 0.271f, half = W * 0.138f;
        float[][] bl = {{-0.085f, -0.022f, 0.15f}, {-0.1f, 0.008f, 0.13f}, {0.1f, 0.0f, 0.14f}, {0.0f, 0.03f, 0.15f}, {0.0f, -0.035f, 0.12f}};
        int[] cols = {0xFF6FE6E0, 0xFF8FF0B4, 0xFFF27AE0, 0xFF7A4FF2, 0xFF7FB8FF};
        if (!aod) for (int k = 0; k < bl.length; k++) {
            float bx = cx + W * bl[k][0], byy = cy + H * bl[k][1], rad = W * bl[k][2] * 1.18f;
            p.setAlpha(255);
            p.setShader(new RadialGradient(bx, byy, rad, new int[]{al(cols[k], 0.9f), al(cols[k], 0.42f), al(cols[k], 0f)}, new float[]{0, 0.5f, 1}, Shader.TileMode.CLAMP));
            c.drawCircle(bx, byy, rad, p);
        }
        p.setShader(null);
        r.set(cx - half, cy - half, cx + half, cy + half);
        p.setAlpha(255);
        p.setShader(new LinearGradient(0, r.top, 0, r.bottom, 0xA6F6F4FD, 0x8CBCAAF6, Shader.TileMode.CLAMP));
        c.drawRoundRect(r, W * 0.06f, W * 0.06f, p);
        p.setShader(null);
        st.setColor(0xB3FFFFFF);
        st.setStrokeWidth(Math.max(d, W * 0.003f));
        c.drawRoundRect(r, W * 0.06f, W * 0.06f, st);
        tf(c, mon3().toUpperCase(), 0.5f, 0.249f, 0.022f, med, 0xFF3A3A55, Paint.Align.CENTER, 0.4f);
        String dd = String.valueOf(data.day);
        tp.setTypeface(reg);
        tp.setTextSize(fsz(0.095f));
        tp.setTextAlign(Paint.Align.CENTER);
        tp.setLetterSpacing(0);
        Paint.FontMetrics fm = tp.getFontMetrics();
        float base = H * 0.291f;
        tp.setAlpha(255);
        tp.setShader(new LinearGradient(0, base + fm.ascent * 0.75f, 0, base, 0xFF4E3FB0, 0xFF3B4FBE, Shader.TileMode.CLAMP));
        tp.setStyle(Paint.Style.FILL);
        c.drawText(dd, cx, base, tp);
        tp.setShader(null);
        // día y clima
        String wd = data.weekday.toUpperCase();
        float ws = tfShrink(wd, 0.046f, med, 0.8f, 0.86f);
        tf(c, wd, 0.5f, 0.5f, ws, med, ink, Paint.Align.CENTER, 0.8f);
        String desc = (data.hasWeather ? data.weatherDesc : "sin clima").toUpperCase();
        tf(c, desc, 0.5f, 0.522f, tfShrink(desc, 0.022f, reg, 0.55f, 0.86f), reg, soft, Paint.Align.CENTER, 0.55f);
        float iy = H * 0.582f, isz = W * 0.03f;
        String wl = desc.toLowerCase();
        boolean rain = wl.contains("lluv") || wl.contains("llov") || wl.contains("torm") || wl.contains("chubas");
        String[] tx3 = {weather(), data.batt + "%", rain ? "lluvia" : "seco"};
        float[] ix = {0.29f, 0.46f, 0.645f};
        for (int k = 0; k < 3; k++) {
            float x = W * ix[k];
            if (k == 0) { // termómetro
                p.setColor(0xFFE8457C);
                r.set(x - isz * 0.12f, iy - isz * 0.75f, x + isz * 0.12f, iy - isz * 0.05f);
                c.drawRoundRect(r, isz * 0.12f, isz * 0.12f, p);
                c.drawCircle(x, iy, isz * 0.22f, p);
            } else if (k == 1) { // rayo
                p.setColor(0xFF4F8CFF);
                path.reset();
                path.moveTo(x + isz * 0.12f, iy - isz * 0.8f);
                path.lineTo(x - isz * 0.3f, iy - isz * 0.2f);
                path.lineTo(x, iy - isz * 0.2f);
                path.lineTo(x - isz * 0.12f, iy + isz * 0.3f);
                path.lineTo(x + isz * 0.3f, iy - isz * 0.35f);
                path.lineTo(x, iy - isz * 0.35f);
                path.close();
                c.drawPath(path, p);
            } else { // paraguas
                p.setColor(0xFF8A5CFF);
                r.set(x - isz * 0.45f, iy - isz * 0.8f, x + isz * 0.45f, iy - isz * 0.05f);
                c.drawArc(r, 180, 180, true, p);
                st.setColor(0xFF8A5CFF);
                st.setStrokeWidth(isz * 0.1f);
                c.drawLine(x, iy - isz * 0.45f, x, iy + isz * 0.15f, st);
            }
            tf(c, tx3[k], ix[k] + 0.028f, 0.582f, 0.024f, reg, ink, Paint.Align.LEFT, 0);
        }
        tf(c, time() + (data.h24 ? "" : " " + ampm().toUpperCase()), 0.5f, 0.705f, 0.034f, med, ink, Paint.Align.CENTER, 0);
        float dy = H * 0.808f, dr = W * 0.0095f;
        st.setColor(ink);
        st.setStrokeWidth(Math.max(d * 1.1f, W * 0.0025f));
        c.drawCircle(cx - dr * 2.6f, dy, dr, st);
        c.drawCircle(cx + dr * 2.6f, dy, dr, st);
        p.setColor(ink);
        c.drawCircle(cx + dr * 2.6f, dy, dr * 0.5f, p);
        float by = Math.min(H * 0.922f, H - d * 60);
        tf(c, "LLAMAR", 0.33f, (by + W * 0.01f) / H, 0.022f, med, ink, Paint.Align.CENTER, 0.35f);
        tf(c, "CHAT", 0.67f, (by + W * 0.01f) / H, 0.022f, med, ink, Paint.Align.CENTER, 0.35f);
        int[] qc = {0xFFF48FD0, 0xFF6EE0D8, 0xFF8A63F5, 0xFF8DB6F7};
        float qs = W * 0.019f, qg = W * 0.004f;
        for (int k = 0; k < 4; k++) {
            float l = cx - qs - qg / 2 + (k % 2) * (qs + qg), tt = by - qs - qg / 2 + (k / 2) * (qs + qg);
            p.setColor(qc[k]);
            c.drawRoundRect(l, tt, l + qs, tt + qs, qs * 0.15f, qs * 0.15f, p);
        }
        reg(W * 0.18f, by - W * 0.06f, W * 0.45f, by + W * 0.06f, A_PHONE);
        reg(W * 0.55f, by - W * 0.06f, W * 0.82f, by + W * 0.06f, A_CHAT);
        reg(cx - W * 0.05f, by - W * 0.06f, cx + W * 0.05f, by + W * 0.06f, A_UNLOCK);
    }

    // 16 · Carga
    private void dotNumber(Canvas c, String s, float x, float y, float cell, int col) {
        String[][] f = {
                {"0111110", "1100011", "1100011", "1100011", "1100011", "1100011", "0111110"},
                {"0011000", "0111000", "0011000", "0011000", "0011000", "0011000", "0111110"},
                {"0111110", "1100011", "0000011", "0011110", "0110000", "1100000", "1111111"},
                {"1111110", "0000011", "0000011", "0111110", "0000011", "0000011", "1111110"},
                {"1100011", "1100011", "1100011", "1111111", "0000011", "0000011", "0000011"},
                {"1111111", "1100000", "1111110", "0000011", "0000011", "1100011", "0111110"},
                {"0111110", "1100000", "1111110", "1100011", "1100011", "1100011", "0111110"},
                {"1111111", "0000011", "0000110", "0001100", "0011000", "0011000", "0011000"},
                {"0111110", "1100011", "1100011", "0111110", "1100011", "1100011", "0111110"},
                {"0111110", "1100011", "1100011", "0111111", "0000011", "0000011", "0111110"}};
        p.setColor(col);
        float cx = x;
        for (char ch : s.toCharArray()) {
            if (ch < '0' || ch > '9') continue;
            String[] g = f[ch - '0'];
            for (int ry = 0; ry < 7; ry++)
                for (int rx = 0; rx < 7; rx++)
                    if (g[ry].charAt(rx) == '1')
                        for (int sy = 0; sy < 2; sy++)
                            for (int sx = 0; sx < 2; sx++)
                                c.drawRect(cx + (rx * 2 + sx) * cell, y + (ry * 2 + sy) * cell, cx + (rx * 2 + sx) * cell + cell * 0.7f, y + (ry * 2 + sy) * cell + cell * 0.7f, p);
            cx += cell * 16;
        }
    }

    private void charging(Canvas c) {
        int acc = data.accent, ink = 0xFF2A2A2A;
        c.drawColor(0xFFF1F1F1);
        float x0 = W * 0.07f, x1 = W * 0.93f, y = H * 0.06f;
        rstroke(c, x0, y, x1, y + dp(34), dp(17), 0xFF666666, dp(1));
        st.setStrokeWidth(dp(1));
        c.drawCircle(x0 + dp(17), y + dp(17), dp(12), st);
        c.drawLine(x0 + dp(12), y + dp(17), x0 + dp(22), y + dp(17), st);
        c.drawLine(x0 + dp(12), y + dp(17), x0 + dp(16), y + dp(13), st);
        c.drawLine(x0 + dp(12), y + dp(17), x0 + dp(16), y + dp(21), st);
        c.drawCircle(x1 - dp(17), y + dp(17), dp(12), st);
        for (int k = -1; k <= 1; k++) c.drawLine(x1 - dp(23), y + dp(17) + k * dp(4), x1 - dp(11), y + dp(17) + k * dp(4), st);
        t(c, data.charging ? "Cargando" : "Batería", W / 2f, y + dp(21), 11, reg, ink, Paint.Align.CENTER, 0);
        reg(x0, y, x0 + dp(34), y + dp(34), A_UNLOCK);
        float cy = H * 0.3f, R = W * 0.3f;
        st.setColor(acc);
        st.setStrokeWidth(dp(1.6f));
        r.set(W / 2f - R, cy - R, W / 2f + R, cy + R);
        c.drawArc(r, -85, 170, false, st);
        String n = String.valueOf(data.batt);
        float cell = dp(2.6f), nw = n.length() * cell * 16;
        dotNumber(c, n, W / 2f - nw / 2f - dp(6), cy - cell * 9, cell, acc);
        p.setColor(acc);
        float px = W / 2f + nw / 2f - dp(2), py = cy - cell * 9;
        for (int k = 0; k < 4; k++) c.drawRect(px + k * cell * 1.4f, py + (3 - k) * cell * 1.4f, px + k * cell * 1.4f + cell, py + (3 - k) * cell * 1.4f + cell, p);
        t(c, data.charging ? "cargando ⚡" : "descargando", W / 2f, cy + dp(40), 10, reg, acc, Paint.Align.CENTER, 0);
        float gy = H * 0.5f, cw = (x1 - x0 - dp(10)) / 2f, ch = dp(56);
        String[][] cards = {{"Hora", time() + (data.h24 ? "" : " " + ampm())}, {"Hoy", data.weekday + " " + data.day},
                {"Clima", data.hasWeather ? data.temp + "°C" : "--"}, {"Dueño", data.name}};
        for (int i = 0; i < 4; i++) {
            float l = x0 + (i % 2) * (cw + dp(10)), tt = gy + (i / 2) * (ch + dp(10));
            rstroke(c, l, tt, l + cw, tt + ch, dp(10), 0xFF777777, dp(1));
            t(c, cards[i][0], l + dp(10), tt + dp(18), 9, reg, ink, Paint.Align.LEFT, 0);
            float vs = 15;
            while (tw(cards[i][1], vs, reg, 0) > cw - dp(20) && vs > 8) vs -= 0.5f;
            t(c, cards[i][1], l + dp(10), tt + dp(42), vs, reg, ink, Paint.Align.LEFT, 0);
            p.setColor(ink);
            for (int k = 0; k < 3; k++) c.drawCircle(l + cw - dp(10), tt + dp(12) + k * dp(3.5f), dp(1), p);
        }
        float sy = gy + 2 * ch + dp(44);
        rstroke(c, x0 + dp(6), sy, x1 - dp(6), sy + dp(30), dp(15), 0xFF777777, dp(1));
        t(c, "desliza hacia arriba para desbloquear", x0 + dp(20), sy + dp(19), 8, reg, 0xFF999999, Paint.Align.LEFT, 0);
        rrect(c, x1 - dp(58), sy - dp(2), x1 - dp(2), sy + dp(32), dp(17), acc);
        reg(x0, sy - dp(6), x1, sy + dp(36), A_UNLOCK);
    }

    // 17 · Puntos del año
    private void yearDots(Canvas c) {
        p.setAlpha(255);
        p.setShader(new LinearGradient(0, -downY(), 0, H - downY(), 0xFFD9DADC, 0xFF8E9096, Shader.TileMode.CLAMP));
        c.drawPaint(p);
        p.setShader(null);
        float m = W * 0.07f, gap = dp(14), sw = (W - 2 * m - gap) / 2f, top = H * 0.06f;
        rrect(c, m, top, m + sw, top + sw, dp(26), 0xFF1C1C1E);
        t(c, data.weekdayShort, m + dp(16), top + dp(36), 22, bold, data.accent, Paint.Align.LEFT, 0);
        t(c, mon3(), m + dp(16) + tw(data.weekdayShort + " ", 22, bold, 0), top + dp(36), 22, bold, 0xFF8E8E93, Paint.Align.LEFT, 0);
        float ns = 70;
        while (tw(String.valueOf(data.day), ns, med, 0) > sw - dp(30) && ns > 30) ns -= 2;
        t(c, String.valueOf(data.day), m + sw / 2f, top + sw - dp(22), ns, med, 0xFFFFFFFF, Paint.Align.CENTER, -0.02f);
        t(c, "Calendario", m + sw / 2f, top + sw + dp(18), 10, med, 0xFFFFFFFF, Paint.Align.CENTER, 0);
        float l2 = m + sw + gap;
        rrect(c, l2, top, l2 + sw, top + sw, dp(26), 0xFF000000);
        float dr = dp(4.6f), dx = (sw - dp(40)) / 5f;
        for (int i = 0; i < 24; i++) {
            p.setColor(i < data.hour ? 0xFF444446 : 0xFFFFFFFF);
            c.drawCircle(l2 + dp(20) + (i % 6) * dx + dx / 2f - dp(1), top + dp(28) + (i / 6) * dp(17), dr, p);
        }
        int left = 24 - data.hour;
        t(c, left + (left == 1 ? " hora restante" : " horas restantes"), l2 + sw / 2f, top + sw - dp(22), 9.5f, mono, 0xFFFFFFFF, Paint.Align.CENTER, 0);
        t(c, "Restante", l2 + sw / 2f, top + sw + dp(18), 10, med, 0xFFFFFFFF, Paint.Align.CENTER, 0);
        float bt = top + sw + dp(36), bh = Math.min(W - 2 * m, H - insetGuess() - bt - dp(40));
        rrect(c, m, bt, W - m, bt + bh, dp(28), 0xFF000000);
        Calendar k = Calendar.getInstance();
        int doy = k.get(Calendar.DAY_OF_YEAR), days = k.getActualMaximum(Calendar.DAY_OF_YEAR);
        int cols = 20, rows = (days + cols - 1) / cols;
        float gx0 = m + dp(26), gx1 = W - m - dp(26), gy0 = bt + dp(36);
        float cs = (gx1 - gx0) / cols, rs = Math.min(cs, (bh - dp(90)) / rows);
        for (int i = 0; i < days; i++) {
            p.setColor(i < doy - 1 ? 0xFF444446 : 0xFFFFFFFF);
            c.drawCircle(gx0 + (i % cols) * cs + cs / 2f, gy0 + (i / cols) * rs + rs / 2f, Math.min(cs, rs) * 0.36f, p);
        }
        t(c, String.valueOf(data.year), m + dp(22), bt + bh - dp(20), 10, mono, 0xFFFFFFFF, Paint.Align.LEFT, 0);
        int dl = days - doy;
        t(c, dl + (dl == 1 ? " día restante" : " días restantes"), W - m - dp(22), bt + bh - dp(20), 10, mono, 0xFFFFFFFF, Paint.Align.RIGHT, 0);
        t(c, time() + " · " + data.batt + "% · " + data.name, W / 2f, bt + bh + dp(22), 10, med, 0xFFFFFFFF, Paint.Align.CENTER, 0);
    }

    // 31 · Año en colores: cada día del año es un punto; el color dice el mes, lo vivido se enciende.
    static final int[] MONTH_COL = {0xFF34C759, 0xFF63CF4C, 0xFF9AD33C, 0xFFD0D43A, 0xFFFFD23F, 0xFFFFB238,
            0xFFFF9330, 0xFFFF6E36, 0xFFF5484D, 0xFFE23B6E, 0xFFB44BD6, 0xFF8A5CF6};
    static final String[] YEAR_QUOTES = {"Disciplina hoy. Libertad mañana.", "Constancia hoy. Fruto mañana.", "Paso a paso. Día a día.",
            "Siembra hoy. Cosecha mañana.", "Fe hoy. Paz siempre."};
    private long dotsAt = SystemClock.uptimeMillis();

    @Override
    protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        dotsAt = SystemClock.uptimeMillis();
    }

    @Override
    protected void onWindowVisibilityChanged(int v) {
        super.onWindowVisibilityChanged(v);
        if (v == VISIBLE) dotsAt = SystemClock.uptimeMillis();
    }

    private void yearColors(Canvas c) {
        c.drawColor(0xFF1B1B1D);
        boolean live = !aod && isAttachedToWindow();
        long now = SystemClock.uptimeMillis();
        float el = live ? (now - dotsAt) : 1e9f;
        Typeface semi = Fx.f("inter_600"), i4 = Fx.f("inter_400"), i5 = Fx.f("inter_500");
        Calendar k = Calendar.getInstance();
        int doy = k.get(Calendar.DAY_OF_YEAR), days = k.getActualMaximum(Calendar.DAY_OF_YEAR);
        Calendar j1 = Calendar.getInstance();
        j1.set(Calendar.DAY_OF_YEAR, 1);
        int off = (j1.get(Calendar.DAY_OF_WEEK) + 5) % 7;
        // cabecera: fecha chica y hora grande en gris claro
        float head = Math.min(1f, el / 520f);
        float hq = 1f - (1f - head) * (1f - head) * (1f - head);
        float top = H * 0.075f;
        String date = cap1(data.weekdayShort) + " " + data.day + " " + cap1(mon3());
        t(c, date, W / 2f, top + dp(18) - (1f - hq) * dp(10), 16, i5, al(0xFFE5E5EA, hq), Paint.Align.CENTER, 0.01f);
        String tm = time();
        if (tm.startsWith("0") && tm.length() > 4) tm = tm.substring(1);
        float ts0 = 96;
        while (tw(tm, ts0, semi, -0.03f) > W * 0.62f && ts0 > 44) ts0 -= 2;
        t(c, tm, W / 2f, top + dp(104) - (1f - hq) * dp(16), ts0, semi, al(0xE0D1D1D6, hq), Paint.Align.CENTER, -0.03f);
        // rejilla: dos semanas por fila, como en la referencia
        int cols = 14, rows = (off + days + cols - 1) / cols;
        float gx0 = W * 0.14f, gx1 = W * 0.86f;
        float gy0 = top + dp(140), gy1 = H * 0.815f;
        float cs = (gx1 - gx0) / cols, rs = Math.min(cs, (gy1 - gy0 - dp(22)) / rows);
        String[] hd = {"L", "M", "M", "J", "V", "S", "D"};
        for (int i = 0; i < 7; i++)
            t(c, hd[i], gx0 + cs * (2 * i + 1f), gy0 + dp(8), 12, i5, al(0xFFE5E5EA, hq), Paint.Align.CENTER, 0);
        float gy = gy0 + dp(22), dr = Math.min(cs, rs) * 0.34f;
        int todayCell = off + doy - 1;
        float tcx = gx0 + cs * (todayCell % cols + 0.5f), tcy = gy + rs * (todayCell / cols + 0.5f);
        float maxD = (float) Math.hypot(W, H * 0.7f);
        boolean anim = false;
        Calendar mc = Calendar.getInstance();
        mc.set(Calendar.DAY_OF_YEAR, 1);
        for (int i = 0; i < days; i++) {
            int month = mc.get(Calendar.MONTH), dom = mc.get(Calendar.DAY_OF_MONTH);
            mc.add(Calendar.DAY_OF_YEAR, 1);
            int cell = off + i;
            float cx = gx0 + cs * (cell % cols + 0.5f), cy = gy + rs * (cell / cols + 0.5f);
            // onda que sale desde hoy
            float dist = (float) Math.hypot(cx - tcx, cy - tcy) / maxD;
            float tt = (el - 120 - dist * 700f) / 420f;
            if (tt < 1f) anim = true;
            if (tt <= 0f) continue;
            tt = Math.min(1f, tt);
            float q = tt - 1f;
            float pop = 1f + q * q * (2.6f * q + 1.6f);
            float fa = Math.min(1f, tt * 1.4f);
            boolean past = i < doy - 1, today = i == doy - 1;
            boolean fest = isFiesta(month + 1, dom);
            p.setStyle(Paint.Style.FILL);
            p.setShader(null);
            if (today) continue; // hoy va como anillo, abajo
            if (fest) {
                // festivo: estrellita (de color si ya pasó, clara si viene)
                p.setColor(al(past ? MONTH_COL[month] : 0xFF3A3A3C, fa));
                c.drawCircle(cx, cy, dr * pop, p);
                star(c, cx, cy, dr * 0.72f * pop, al(past ? 0xFFFFFFFF : 0xFFEDEDF2, fa));
            } else {
                p.setColor(al(past ? MONTH_COL[month] : 0xFF3A3A3C, fa));
                c.drawCircle(cx, cy, dr * pop, p);
            }
        }
        // hoy: anillo hueco del color del mes; respira unos segundos y luego queda quieto
        float br = live ? Math.max(0f, 1f - el / 7000f) : 0f;
        float ph = (float) (0.5 + 0.5 * Math.sin((el / 1400.0) * Math.PI * 2));
        int mcol = MONTH_COL[k.get(Calendar.MONTH)];
        st.setStyle(Paint.Style.STROKE);
        st.setStrokeWidth(Math.max(1.5f, dr * 0.26f));
        st.setColor(al(mcol, Math.min(1f, el / 900f)));
        c.drawCircle(tcx, tcy, dr * (0.9f + 0.18f * ph * br), st);
        if (br > 0f) {
            st.setStrokeWidth(Math.max(1f, dr * 0.16f));
            st.setColor(al(mcol, 0.45f * (1f - ph) * br));
            c.drawCircle(tcx, tcy, dr * (1.5f + 0.9f * ph), st);
            anim = true;
        }
        // frase: primeras palabras de cada parte en color
        float qy = Math.max(gy + rs * rows + dp(36), H * 0.865f);
        float qa = Math.min(1f, Math.max(0f, (el - 700) / 600f));
        String qt = YEAR_QUOTES[(data.year * 7 + doy / 7) % YEAR_QUOTES.length];
        float qs = 14.5f;
        while (tw(qt, qs, i5, 0) > W * 0.86f && qs > 10) qs -= 0.5f;
        twoTone(c, qt, W / 2f, qy + (1f - qa) * dp(8), qs, i5, qa);
        // abajo: linterna, días que quedan y cámara
        int left = days - doy;
        int pct = Math.round(100f * doy / days);
        space(c);
        roundBtn(c, "flashlight", 150, 2170, 64, data.torch, A_TORCH);
        roundBtn(c, "camera", 930, 2170, 64, false, A_CAMERA);
        c.restore();
        float sy = Bg.oy(W, H) + 2180 * Bg.sc(W, H);
        t(c, left + "d restantes · " + pct + "%", W / 2f, sy, 11, i5, al(0xFFE5E5EA, qa), Paint.Align.CENTER, 0.01f);
        if (anim && live) postInvalidateOnAnimation();
    }

    private static String cap1(String s) {
        if (s == null || s.isEmpty()) return "";
        s = s.replace(".", "");
        return Character.toUpperCase(s.charAt(0)) + s.substring(1);
    }

    private static boolean isFiesta(int m, int d) {
        for (int[] f : FIESTAS) if (f[0] == m && f[1] == d) return true;
        return false;
    }

    /** Estrella de cinco puntas. */
    private void star(Canvas c, float cx, float cy, float r, int col) {
        Path sp = new Path();
        for (int i = 0; i < 10; i++) {
            double ang = -Math.PI / 2 + i * Math.PI / 5;
            float rr = i % 2 == 0 ? r : r * 0.45f;
            float x = cx + (float) Math.cos(ang) * rr, y = cy + (float) Math.sin(ang) * rr;
            if (i == 0) sp.moveTo(x, y);
            else sp.lineTo(x, y);
        }
        sp.close();
        p.setShader(null);
        p.setColor(col);
        c.drawPath(sp, p);
    }

    /** Frase centrada: la primera palabra de cada parte (separadas por punto o coma) va en color, el resto en blanco. */
    private void twoTone(Canvas c, String q, float cx, float y, float sz, Typeface tf, float a) {
        int[] accent = {0xFF30D158, 0xFF7D7AFF};
        java.util.List<String> seg = new java.util.ArrayList<>();
        java.util.List<Integer> col = new java.util.ArrayList<>();
        String[] words = q.split(" ");
        boolean start = true;
        int part = 0;
        for (int i = 0; i < words.length; i++) {
            String w = words[i] + (i < words.length - 1 ? " " : "");
            seg.add(w);
            col.add(start ? accent[part % 2] : 0xFFF2F2F7);
            if (start) part++;
            start = words[i].endsWith(".") || words[i].endsWith(",");
        }
        tp.setStyle(Paint.Style.FILL);
        tp.setShader(null);
        tp.setTypeface(tf);
        tp.setTextSize(dp(ts(sz)));
        tp.setLetterSpacing(0);
        tp.setTextAlign(Paint.Align.LEFT);
        float tot = tp.measureText(q);
        float x = cx - tot / 2f;
        for (int i = 0; i < seg.size(); i++) {
            tp.setColor(al(col.get(i), a));
            c.drawText(seg.get(i), x, y, tp);
            x += tp.measureText(seg.get(i));
        }
    }

    private float insetGuess() {
        return dp(24);
    }

    // 18 · Cristal vino
    static final int[][] FIESTAS = {{1, 1}, {1, 6}, {3, 19}, {5, 1}, {7, 20}, {8, 7}, {10, 12}, {11, 1}, {11, 11}, {12, 7}, {12, 8}, {12, 24}, {12, 25}, {12, 31}};
    static final String[] FIESTA_N = {"Año nuevo", "Reyes Magos", "San José", "Día del trabajo", "Independencia", "Batalla de Boyacá",
            "Día de la Raza", "Todos los santos", "Independencia de Cartagena", "Noche de velitas", "Inmaculada Concepción", "Nochebuena", "Navidad", "Fin de año"};

    private void wineGlass(Canvas c) {
        int gold = data.accent;
        p.setAlpha(255);
        p.setShader(new LinearGradient(0, 0, W, H, new int[]{0xFF8E3E52, 0xFF4E1F35, 0xFF5A2236, 0xFFB86A48}, new float[]{0, 0.4f, 0.7f, 1}, Shader.TileMode.CLAMP));
        c.drawRect(0, 0, W, H, p);
        p.setAlpha(255);
        p.setShader(new RadialGradient(W * 0.8f, H * 0.22f, W * 0.24f, new int[]{0xFFE8C9A6, 0xAAB07A6A, 0x00000000}, new float[]{0, 0.7f, 1}, Shader.TileMode.CLAMP));
        c.drawCircle(W * 0.8f, H * 0.22f, W * 0.24f, p);
        p.setAlpha(255);
        p.setShader(new RadialGradient(W * 0.25f, H * 0.82f, W * 0.34f, new int[]{0xFFE8C9A6, 0xAAA0606A, 0x00000000}, new float[]{0, 0.7f, 1}, Shader.TileMode.CLAMP));
        c.drawCircle(W * 0.25f, H * 0.82f, W * 0.34f, p);
        p.setShader(null);
        float l = W * 0.14f, rr2 = W * 0.86f, top = H * 0.13f, bot = H * 0.87f;
        r.set(l, top, rr2, bot);
        p.setColor(0x40FFFFFF);
        c.drawRoundRect(r, dp(22), dp(22), p);
        p.setColor(0x55301020);
        c.drawRoundRect(r, dp(22), dp(22), p);
        st.setColor(0x66FFFFFF);
        st.setStrokeWidth(dp(0.8f));
        c.drawRoundRect(r, dp(22), dp(22), st);
        float x = l + dp(18), x2 = rr2 - dp(18);
        int cream = 0xFFF5E8DC;
        t(c, time() + (data.h24 ? "" : " " + ampm().toUpperCase()), x, top + dp(32), 11, reg, cream, Paint.Align.LEFT, 0);
        t(c, data.weekday.toUpperCase(), x2, top + dp(32), 8, reg, 0xCCF5E8DC, Paint.Align.RIGHT, 0.05f);
        t(c, data.monthName, x, top + dp(84), 34, light, cream, Paint.Align.LEFT, 0);
        t(c, String.valueOf(data.year), x2, top + dp(78), 14, reg, gold, Paint.Align.RIGHT, 0);
        String[] hd = {"L", "M", "M", "J", "V", "S", "D"};
        float cw = (x2 - x) / 7f, hy = top + dp(122);
        for (int i = 0; i < 7; i++) t(c, hd[i], x + cw * (i + 0.5f), hy, 10, reg, 0xCCF5E8DC, Paint.Align.CENTER, 0);
        Calendar k = Calendar.getInstance();
        k.set(Calendar.DAY_OF_MONTH, 1);
        int first = (k.get(Calendar.DAY_OF_WEEK) + 5) % 7, days = k.getActualMaximum(Calendar.DAY_OF_MONTH);
        float rh = dp(36);
        for (int dd = 1; dd <= days; dd++) {
            int cell = first + dd - 1;
            float cx = x + cw * (cell % 7 + 0.5f), cy = hy + dp(34) + (cell / 7) * rh;
            if (dd == data.day) rrect(c, cx - dp(14), cy - dp(17), cx + dp(14), cy + dp(9), dp(9), gold);
            t(c, String.valueOf(dd), cx, cy, 13, reg, dd == data.day ? 0xFF3A1A22 : cream, Paint.Align.CENTER, 0);
            for (int[] f : FIESTAS) if (f[0] == data.month + 1 && f[1] == dd && dd != data.day) rrect(c, cx - dp(5), cy + dp(5), cx + dp(5), cy + dp(7), dp(1), gold);
        }
        float dvy = hy + dp(34) + 6 * rh - dp(8);
        st.setColor(0x55FFFFFF);
        c.drawLine(x, dvy, x2, dvy, st);
        t(c, "PRÓXIMAMENTE", x, dvy + dp(24), 8.5f, med, gold, Paint.Align.LEFT, 0.04f);
        Calendar now = Calendar.getInstance();
        int shown = 0;
        for (int add = 0; add < 400 && shown < 3; add++) {
            Calendar q = (Calendar) now.clone();
            q.add(Calendar.DAY_OF_MONTH, add);
            for (int f = 0; f < FIESTAS.length; f++) {
                if (FIESTAS[f][0] == q.get(Calendar.MONTH) + 1 && FIESTAS[f][1] == q.get(Calendar.DAY_OF_MONTH)) {
                    float ry = dvy + dp(52) + shown * dp(30);
                    if (ry > bot - dp(10)) break;
                    t(c, String.valueOf(q.get(Calendar.DAY_OF_MONTH)), x, ry, 15, reg, gold, Paint.Align.LEFT, 0);
                    t(c, FIESTA_N[f], x + dp(28), ry, 11, reg, cream, Paint.Align.LEFT, 0);
                    t(c, add == 0 ? "Hoy" : add == 1 ? "Mañana" : "en " + add + " días", x2, ry, 8.5f, reg, 0xBBF5E8DC, Paint.Align.RIGHT, 0);
                    shown++;
                }
            }
        }
        t(c, data.name + " · " + data.batt + "%", W / 2f, bot + dp(26), 9, med, 0xCCF5E8DC, Paint.Align.CENTER, 0.2f);
    }

    // 19 · Menos es más
    private void lessBetter(Canvas c) {
        int ink = 0xFF141414;
        c.drawColor(0xFFE9E7E4);
        float x = W * 0.07f, x1 = W * 0.93f;
        t(c, String.valueOf(data.day), x - dp(4), H * 0.22f, 110, bold, ink, Paint.Align.LEFT, -0.04f);
        t(c, data.monthName.toUpperCase(), x, H * 0.3f, 22, reg, ink, Paint.Align.LEFT, 0);
        t(c, String.valueOf(data.year), x, H * 0.335f, 22, reg, 0xFF8A8A8A, Paint.Align.LEFT, 0);
        t(c, data.weekdayShort, x1, H * 0.335f, 22, reg, ink, Paint.Align.RIGHT, 0);
        t(c, time() + (data.h24 ? "" : " " + ampm()), x1, H * 0.3f, 13, reg, 0xFF8A8A8A, Paint.Align.RIGHT, 0);
        st.setColor(ink);
        st.setStrokeWidth(dp(1.6f));
        float ay = H * 0.4f;
        c.drawLine(x + dp(14), ay - dp(6), x + dp(8), ay, st);
        c.drawLine(x + dp(14), ay + dp(6), x + dp(8), ay, st);
        c.drawLine(x + dp(38), ay - dp(6), x + dp(44), ay, st);
        c.drawLine(x + dp(38), ay + dp(6), x + dp(44), ay, st);
        String[] hd = {"L", "M", "M", "J", "V", "S", "D"};
        float cw = (x1 - x) / 7f, hy = H * 0.465f;
        for (int i = 0; i < 7; i++) t(c, hd[i], x + cw * (i + 0.5f), hy, 10, reg, 0xFF777777, Paint.Align.CENTER, 0);
        Calendar k = Calendar.getInstance();
        k.set(Calendar.DAY_OF_MONTH, 1);
        int first = (k.get(Calendar.DAY_OF_WEEK) + 5) % 7, days = k.getActualMaximum(Calendar.DAY_OF_MONTH);
        float rad = Math.min(cw * 0.36f, dp(17));
        for (int dd = 1; dd <= days; dd++) {
            int cell = first + dd - 1;
            float cx = x + cw * (cell % 7 + 0.5f), cy = hy + dp(30) + (cell / 7) * (rad * 2.4f);
            if (dd < data.day) {
                p.setColor(ink);
                c.drawCircle(cx, cy, rad, p);
            } else if (dd == data.day) {
                p.setColor(data.accent);
                c.drawCircle(cx, cy, rad, p);
            } else {
                st.setColor(0xFFC9C6C2);
                st.setStrokeWidth(dp(1.4f));
                c.drawCircle(cx, cy, rad, st);
            }
        }
        t(c, "MENOS, PERO MEJOR · " + data.name, W / 2f, H * 0.93f, 9, reg, 0xFF777777, Paint.Align.CENTER, 0.18f);
    }

    // 20 · Cristal
    private void glass(Canvas c, float l, float tt, float rr2, float b, float rad, int tint) {
        r.set(l, tt, rr2, b);
        p.setShader(null);
        p.setColor(0x22000000);
        RectF sh = new RectF(l + dp(2), tt + dp(5), rr2 + dp(2), b + dp(5));
        c.drawRoundRect(sh, rad, rad, p);
        p.setAlpha(255);
        p.setShader(new LinearGradient(0, tt, 0, b, tint == 0 ? 0xE6FFFFFF : AuriPainter.mix(tint, 0xFFFFFFFF, 0.25f), tint == 0 ? 0xB3E4E7EC : tint, Shader.TileMode.CLAMP));
        c.drawRoundRect(r, rad, rad, p);
        p.setShader(null);
        st.setColor(0xCCFFFFFF);
        st.setStrokeWidth(dp(1.6f));
        c.drawRoundRect(r, rad, rad, st);
        st.setColor(0x33000000);
        st.setStrokeWidth(dp(0.7f));
        RectF in = new RectF(l + dp(3), tt + dp(3), rr2 - dp(3), b - dp(3));
        c.drawRoundRect(in, rad - dp(3), rad - dp(3), st);
        p.setAlpha(255);
        p.setShader(new LinearGradient(rr2 - dp(40), b - dp(10), rr2, b, new int[]{0x00FFFFFF, 0x66FFC46B, 0x6688E0FF, 0x00FFFFFF}, null, Shader.TileMode.CLAMP));
        c.drawRect(rr2 - dp(40), b - dp(6), rr2 - dp(4), b - dp(2), p);
        p.setShader(null);
    }

    private void glassUi(Canvas c) {
        int ink = 0xFF2A2E38, acc = data.accent;
        c.drawColor(0xFFEEF0F3);
        float x0 = W * 0.08f, x1 = W * 0.92f, y = H * 0.1f;
        glass(c, x0, y, x0 + W * 0.4f, y + dp(50), dp(25), acc);
        t(c, time(), x0 + W * 0.2f, y + dp(33), 22, med, 0xFFFFFFFF, Paint.Align.CENTER, 0);
        glass(c, x0 + W * 0.44f, y + dp(4), x0 + W * 0.7f, y + dp(46), dp(21), 0);
        t(c, data.weekdayShort + " " + data.day, x0 + W * 0.57f, y + dp(31), 13, reg, ink, Paint.Align.CENTER, 0);
        glass(c, x1 - dp(44), y + dp(3), x1, y + dp(47), dp(12), 0);
        glyph(c, 1, x1 - dp(22), y + dp(25), dp(18), ink, false);
        reg(x1 - dp(48), y, x1 + dp(4), y + dp(50), A_CAMERA);
        float sy = y + dp(76);
        glass(c, x0, sy, x1, sy + dp(50), dp(25), 0);
        st.setColor(ink);
        st.setStrokeWidth(dp(1.6f));
        c.drawCircle(x0 + dp(26), sy + dp(23), dp(7), st);
        c.drawLine(x0 + dp(31), sy + dp(28), x0 + dp(36), sy + dp(33), st);
        t(c, "Desliza hacia arriba", x0 + dp(48), sy + dp(30), 13, reg, ink, Paint.Align.LEFT, 0);
        st.setColor(0x33000000);
        st.setStrokeWidth(dp(1));
        c.drawLine(x1 - dp(48), sy + dp(6), x1 - dp(48), sy + dp(44), st);
        st.setColor(ink);
        st.setStrokeWidth(dp(1.6f));
        c.drawLine(x1 - dp(24), sy + dp(16), x1 - dp(24), sy + dp(34), st);
        c.drawLine(x1 - dp(33), sy + dp(25), x1 - dp(15), sy + dp(25), st);
        reg(x0, sy, x1, sy + dp(50), A_UNLOCK);
        float ry = sy + dp(76);
        glass(c, x0, ry, x0 + W * 0.56f, ry + dp(46), dp(23), 0);
        t(c, "Batería " + data.batt + "%", x0 + dp(20), ry + dp(28), 13, reg, ink, Paint.Align.LEFT, 0);
        rrect(c, x0 + W * 0.56f - dp(36), ry + dp(12), x0 + W * 0.56f - dp(14), ry + dp(34), dp(4), data.charging ? 0xFF3FBF94 : 0xFFB0B5BE);
        st.setColor(0xFFFFFFFF);
        st.setStrokeWidth(dp(2));
        if (data.charging) {
            c.drawLine(x0 + W * 0.56f - dp(30), ry + dp(23), x0 + W * 0.56f - dp(26), ry + dp(27), st);
            c.drawLine(x0 + W * 0.56f - dp(26), ry + dp(27), x0 + W * 0.56f - dp(19), ry + dp(18), st);
        }
        float tx = x1 - dp(80);
        glass(c, tx, ry + dp(4), x1, ry + dp(42), dp(19), data.playing ? 0xFF3FBF94 : 0xFFC9CDD4);
        p.setColor(0xFFFFFFFF);
        c.drawCircle(data.playing ? x1 - dp(19) : tx + dp(19), ry + dp(23), dp(15), p);
        glyph(c, 3, data.playing ? x1 - dp(19) : tx + dp(19), ry + dp(23), dp(12), ink, true);
        reg(tx, ry, x1, ry + dp(46), A_PLAY);
        float ty = ry + dp(68);
        glass(c, x0, ty, x0 + W * 0.4f, ty + dp(44), dp(22), 0);
        cloudL(c, x0 + dp(24), ty + dp(22), dp(14), ink);
        t(c, data.hasWeather ? data.temp + "°C" : "Clima", x0 + dp(44), ty + dp(27), 13, reg, ink, Paint.Align.LEFT, 0);
        glass(c, x0 + W * 0.45f, ty, x1, ty + dp(44), dp(22), 0);
        rstroke(c, x0 + W * 0.45f + dp(4), ty + dp(4), x1 - dp(4), ty + dp(40), dp(18), 0x99FF9A5A, dp(1.2f));
        t(c, data.name, x0 + W * 0.45f + dp(26), ty + dp(27), 13, reg, ink, Paint.Align.LEFT, 0);
        float cy = ty + dp(68), ch = dp(130);
        glass(c, x0, cy, x0 + W * 0.4f, cy + ch, dp(18), 0);
        t(c, data.monthName, x0 + W * 0.4f - dp(14), cy + ch - dp(16), 13, reg, ink, Paint.Align.RIGHT, 0);
        t(c, String.valueOf(data.day), x0 + dp(16), cy + dp(54), 40, light, ink, Paint.Align.LEFT, 0);
        glass(c, x0 + W * 0.45f, cy, x1, cy + ch, dp(18), 0);
        float gx = x0 + W * 0.45f + dp(16);
        t(c, "Música", gx, cy + dp(30), 14, med, ink, Paint.Align.LEFT, 0);
        t(c, data.playing ? "Sonando ahora" : "Nada sonando", gx, cy + dp(52), 11, reg, 0xFF6A7080, Paint.Align.LEFT, 0);
        st.setColor(ink);
        st.setStrokeWidth(dp(1.4f));
        c.drawLine(x1 - dp(26), cy + dp(18), x1 - dp(16), cy + dp(28), st);
        c.drawLine(x1 - dp(16), cy + dp(18), x1 - dp(26), cy + dp(28), st);
        glass(c, gx, cy + ch - dp(46), x1 - dp(16), cy + ch - dp(14), dp(16), 0xFF2A64D8);
        t(c, "Abrir DMG Sound", (gx + x1 - dp(16)) / 2f, cy + ch - dp(25), 11, med, 0xFFFFFFFF, Paint.Align.CENTER, 0);
        reg(gx - dp(16), cy, x1, cy + ch, A_MUSIC);
    }

    // ───────────── pantallas con foto: espacio del fondo (1080x2340), digitos altos, capas delanteras ─────────────

    private final float[] dots = new float[12];

    private void space(Canvas c) {
        float sc = Bg.sc(W, H);
        c.save();
        c.translate(Bg.ox(W, H), Bg.oy(W, H));
        c.scale(sc, sc);
    }

    private float bx(float x) {
        return x * Bg.sc(W, H) + Bg.ox(W, H);
    }

    private float by(float y) {
        return y * Bg.sc(W, H) + Bg.oy(W, H);
    }

    /** Texto en unidades del fondo (el lienzo ya está escalado por space()). */
    private void tr(Canvas c, String s, float x, float y, float px, Typeface tfc, int col, Paint.Align al, float sp) {
        if (s == null) return;
        tp.setStyle(Paint.Style.FILL);
        tp.setShader(null);
        tp.setTypeface(tfc);
        tp.setTextSize(px);
        tp.setColor(col);
        tp.setTextAlign(al);
        tp.setLetterSpacing(sp);
        c.drawText(s, x, y, tp);
    }

    private float trw(String s, float px, Typeface tfc, float sp) {
        tp.setTypeface(tfc);
        tp.setTextSize(px);
        tp.setLetterSpacing(sp);
        return tp.measureText(s);
    }

    private String shortDate() {
        String m = data.monthName == null ? "" : data.monthName;
        return (data.weekdayShort == null ? "" : data.weekdayShort) + " " + data.day + " " + (m.length() > 3 ? m.substring(0, 3) : m);
    }

    /** Dígitos altos centrados en cx. fill y rim se pintan sobre el mismo trazo. */
    private void tallDraw(Canvas c, String s, float cx, float top, float wMax, float h, float swK, float gapK, float maxSpan, int fill, Shader sh, int rim, float rimW) {
        float unit = TallDigits.width(s, 1f, gapK);
        float w = Math.min(wMax, maxSpan / unit);
        float sw = w * swK, gap = w * gapK;
        float total = TallDigits.width(s, w, gap);
        path.reset();
        int n = TallDigits.addText(path, dots, s, cx - total / 2f, top, w, h, sw, gap);
        Paint.Cap cap = st.getStrokeCap();
        Paint.Join jn = st.getStrokeJoin();
        st.setStrokeCap(Paint.Cap.BUTT);
        st.setStrokeJoin(Paint.Join.MITER);
        st.setStrokeMiter(4f);
        if (rimW > 0) {
            st.setShader(null);
            st.setColor(rim);
            st.setStrokeWidth(sw + rimW * 2);
            c.drawPath(path, st);
            p.setShader(null);
            p.setColor(rim);
            for (int i = 0; i < n; i += 3) c.drawCircle(dots[i], dots[i + 1], dots[i + 2] + rimW, p);
        }
        st.setShader(sh);
        st.setColor(fill);
        st.setStrokeWidth(sw);
        c.drawPath(path, st);
        p.setShader(sh);
        p.setColor(fill);
        for (int i = 0; i < n; i += 3) c.drawCircle(dots[i], dots[i + 1], dots[i + 2], p);
        st.setShader(null);
        p.setShader(null);
        st.setStrokeCap(cap);
        st.setStrokeJoin(jn);
    }

    /** Botón redondo translúcido con ícono de la colección (usa el espacio del fondo). */
    private void roundBtn(Canvas c, String glyphKey, float cx, float cy, float r, boolean on, int act) {
        p.setShader(null);
        p.setColor(on ? 0xFFFFFFFF : 0x30FFFFFF);
        c.drawCircle(cx, cy, r, p);
        st.setStrokeWidth(r * 0.03f);
        st.setColor(on ? 0xFFFFFFFF : 0x55FFFFFF);
        c.drawCircle(cx, cy, r - r * 0.015f, st);
        IconPack.glyph(c, glyphKey, true, cx, cy, r * 0.62f, on ? 0xFF111111 : 0xFFFFFFFF);
        reg(bx(cx - r), by(cy - r), bx(cx + r), by(cy + r), act);
    }

    private String weatherLine() {
        return data.hasWeather ? data.weatherDesc : "";
    }

    // 21 · Conejo enojado
    private void bunny(Canvas c) {
        if (!Bg.draw(c, "l21", W, H)) c.drawColor(0xFF15171B);
        space(c);
        tr(c, shortDate(), 540, 272, 60, med, 0xFFF0F0F2, Paint.Align.CENTER, 0.01f);
        Shader sh = new LinearGradient(0, 300, 0, 1000, 0x88B9BDC4, 0x70A3A8B0, Shader.TileMode.CLAMP);
        tallDraw(c, time(), 540, 318, 218, 680, 0.31f, 0.12f, 930, 0x88AEB2BA, sh, 0x1CFFFFFF, 2.5f);
        c.restore();
        Bg.layer(c, "l21f", W, H, 0.2705f, null);
        space(c);
        roundBtn(c, "flashlight", 205, 2150, 80, data.torch, A_TORCH);
        roundBtn(c, "calculator", 875, 2150, 80, false, A_CALC);
        c.restore();
    }

    // 22 · Árbol en la niebla: números azul marino detrás del paisaje
    private void treeMist(Canvas c) {
        if (!Bg.draw(c, amoled && !aod ? "l22k" : "l22", W, H)) c.drawColor(0xFFB9D0EA);
        int navy = amoled && !aod ? 0xFFE9EEF7 : 0xFF02013D;
        c.saveLayer(0, 0, W, H, null);
        space(c);
        tr(c, shortDate(), 540, 282, 50, med, navy, Paint.Align.CENTER, 0.01f);
        tallDraw(c, time(), 540, 332, 218, 1045, 0.29f, 0.17f, 1030, navy, null, 0, 0);
        c.restore();
        Paint m = new Paint(Paint.FILTER_BITMAP_FLAG);
        m.setXfermode(new android.graphics.PorterDuffXfermode(android.graphics.PorterDuff.Mode.DST_IN));
        Bg.layer(c, "l22m", W, H, 0.1282f, m);
        c.restore();
    }

    // 23 · Montañas de cristal
    private void mountains(Canvas c) {
        if (!Bg.draw(c, "l23", W, H)) c.drawColor(0xFF0B1118);
        space(c);
        tr(c, shortDate(), 540, 150, 54, med, 0xFFF4F6FA, Paint.Align.CENTER, 0.01f);
        Shader sh = new LinearGradient(0, 190, 0, 1190, 0x7A9AA2AE, 0xD8DCE4EC, Shader.TileMode.CLAMP);
        tallDraw(c, time(), 540, 190, 224, 1000, 0.29f, 0.12f, 1000, 0xAAC8D0DA, sh, 0x40FFFFFF, 3f);
        c.restore();
        Bg.layer(c, "l23f", W, H, 0.3735f, null);
        space(c);
        float y = 1650;
        tr(c, weather(), 112, y, 54, med, 0xFFFFFFFF, Paint.Align.LEFT, 0);
        tr(c, weatherLine(), 112, y + 62, 50, reg, 0xFFFFFFFF, Paint.Align.LEFT, 0);
        tr(c, data.hasWeather ? "Hoy " + data.temp + "°" : "", 112, y + 124, 46, reg, 0xA0FFFFFF, Paint.Align.LEFT, 0);
        roundBtn(c, "flashlight", 205, 2150, 80, data.torch, A_TORCH);
        roundBtn(c, "camera", 875, 2150, 80, false, A_CAMERA);
        c.restore();
    }

    /** Texto con espaciado ajustado para ocupar exactamente "ancho" (en unidades del fondo). */
    private void trFit(Canvas c, String s, float cx, float y, float px, Typeface tfc, int col, float width) {
        float base = trw(s, px, tfc, 0);
        float sp = s.length() > 1 ? (width - base) / (s.length() * px) : 0;
        tr(c, s, cx + sp * px / 2f, y, px, tfc, col, Paint.Align.CENTER, sp);
    }

    // 24 · Hojas verdes: números condensados con degradado, hojas por delante
    private void leaves(Canvas c) {
        if (!Bg.draw(c, "l24", W, H)) c.drawColor(0xFF020807);
        Typeface bebas = Fx.f("bebasneue_400"), osw = Fx.f("oswald_300");
        space(c);
        float px = 560;
        Shader g1 = new LinearGradient(0, 640, 0, 1060, new int[]{0xFFF4F6F7, 0xFFD2D8DA, 0x30606868}, new float[]{0f, 0.55f, 1f}, Shader.TileMode.CLAMP);
        Shader g2 = new LinearGradient(0, 1180, 0, 1600, new int[]{0xFFF4F6F7, 0xFFC9CFD2, 0xAA5E6666}, new float[]{0f, 0.6f, 1f}, Shader.TileMode.CLAMP);
        tp.setStyle(Paint.Style.FILL);
        tp.setTypeface(bebas);
        tp.setTextSize(px);
        tp.setTextAlign(Paint.Align.LEFT);
        tp.setLetterSpacing(0);
        tp.setShader(g1);
        c.drawText(two(data.h24 ? data.hour : h12()), 118, 1052, tp);
        tp.setShader(g2);
        c.drawText(two(data.minute), 520, 1595, tp);
        tp.setShader(null);
        if (!data.h24) tr(c, ampm(), 602, 888, 92, osw, 0xFFF2F4F5, Paint.Align.LEFT, 0.02f);
        // diagonal
        st.setStrokeCap(Paint.Cap.ROUND);
        st.setStrokeWidth(7);
        st.setShader(new LinearGradient(470, 1200, 830, 845, new int[]{0x00FFFFFF, 0xFFFFFFFF, 0xCCFFFFFF, 0x00FFFFFF}, new float[]{0f, 0.35f, 0.8f, 1f}, Shader.TileMode.CLAMP));
        c.drawLine(470, 1200, 830, 845, st);
        st.setShader(null);
        tr(c, data.weekdayShort + " " + two(data.day), 545, 1765, 134, bebas, 0xFF1B7F8F, Paint.Align.LEFT, 0.01f);
        c.restore();
        Bg.layer(c, "l24f", W, H, 277f / 2340f, null);
        space(c);
        if (data.hasWeather) tr(c, data.temp + "°C  " + data.weatherDesc, 540, 1895, 46, osw, 0xB0FFFFFF, Paint.Align.CENTER, 0.03f);
        roundBtn(c, "flashlight", 205, 2170, 76, data.torch, A_TORCH);
        roundBtn(c, "camera", 875, 2170, 76, false, A_CAMERA);
        c.restore();
    }

    // 25 · Pájaro en vuelo: números de contorno detrás del ave y fila de apps
    private void bird(Canvas c) {
        if (!Bg.draw(c, "l25", W, H)) c.drawColor(0xFF1A2A26);
        space(c);
        Typeface f = Fx.f("montserrat_800");
        tp.setTypeface(f);
        tp.setTextAlign(Paint.Align.CENTER);
        tp.setLetterSpacing(0);
        String[] lines = {two(data.h24 ? data.hour : h12()), two(data.minute)};
        float[] tops = {191, 1152};
        for (int i = 0; i < 2; i++) {
            float size = 930;
            tp.setTextSize(size);
            tp.setTextScaleX(1f);
            float wid = tp.measureText(lines[i]);
            tp.setTextScaleX(Math.min(1f, 650f / wid));
            tp.setStyle(Paint.Style.STROKE);
            tp.setStrokeWidth(5.5f);
            tp.setStrokeJoin(Paint.Join.ROUND);
            tp.setColor(0xFFFFFFFF);
            Paint.FontMetrics fm = tp.getFontMetrics();
            // la altura del dígito en Montserrat ≈ 0,70 em
            float base = tops[i] + 0.70f * size;
            c.drawText(lines[i], 545, base, tp);
        }
        tp.setTextScaleX(1f);
        tp.setStyle(Paint.Style.FILL);
        c.restore();
        Bg.layer(c, "l25f", W, H, 612f / 2340f, null);
        space(c);
        // fila de apps con marco de neón
        String[] keys = {"tiktok", "whatsapp", "spotify", "instagram"};
        int[] fills = {0xFF0B0F17, 0xFF1FA855, 0xFF0B0F17, 0xFFC2327D};
        int[] glyphs = {0xFFFFFFFF, 0xFFFFFFFF, 0xFF1ED760, 0xFFFFFFFF};
        float[] xs = {161, 414, 666, 918};
        for (int i = 0; i < 4; i++) {
            float cx = xs[i], cy = 2225, hs = 78;
            r.set(cx - hs - 5, cy - hs - 5, cx + hs + 5, cy + hs + 5);
            p.setColor(0x4422D3EE);
            c.drawRoundRect(r, 48, 48, p);
            r.set(cx - hs, cy - hs, cx + hs, cy + hs);
            p.setColor(fills[i]);
            c.drawRoundRect(r, 44, 44, p);
            st.setStrokeWidth(5);
            st.setColor(0xFF2ED8E8);
            c.drawRoundRect(r, 44, 44, st);
            IconPack.glyph(c, keys[i], true, cx, cy, hs * 0.95f, glyphs[i]);
            reg(bx(cx - hs), by(cy - hs), bx(cx + hs), by(cy + hs), A_APP + i);
        }
        c.restore();
    }


    // ───────── 27–30: diseñados en 1080×2340 y ajustados (sin recortar) a la pantalla real ─────────
    private float fS = 1, fOx, fOy;

    private void spaceFit(Canvas c) {
        fS = Math.min(W / 1080f, H / 2340f);
        fOx = (W - 1080 * fS) / 2f;
        fOy = (H - 2340 * fS) / 2f;
        c.save();
        c.translate(fOx, fOy);
        c.scale(fS, fS);
    }

    private void regFit(float l, float tt, float rr, float b, int a) {
        reg(l * fS + fOx, tt * fS + fOy, rr * fS + fOx, b * fS + fOy, a);
    }

    private void glyphBtn(Canvas c, String key, float cx, float cy, float sz, int col, float hit, int act) {
        IconPack.glyph(c, key, true, cx, cy, sz, col);
        regFit(cx - hit, cy - hit, cx + hit, cy + hit, act);
    }

    private String hh() {
        return data.h24 ? two(data.hour) : two(h12());
    }

    private String amPm() {
        return data.hour < 12 ? "AM" : "PM";
    }

    private String cap(String x) {
        return x == null || x.isEmpty() ? "" : x.substring(0, 1).toUpperCase() + x.substring(1).toLowerCase();
    }

    // 27 · Once: número redondo gigante, mes en minúscula y franja blanca con accesos
    private void once(Canvas c) {
        c.drawColor(0xFF3A3A3A);
        Typeface rnd = Fx.f("comfortaa_700"), pB = Fx.f("poppins_700"), pR = Fx.f("poppins_400");
        int soft = 0xFFCBC5C5;
        spaceFit(c);
        tr(c, String.valueOf(data.day), 62, 860, 430, rnd, soft, Paint.Align.LEFT, -0.04f);
        String mo = data.monthName.toLowerCase();
        float ms = Math.min(168, 168 * 1010 / Math.max(1f, trw(mo, 168, rnd, 0)));
        tr(c, mo, 22, 1048, ms, rnd, soft, Paint.Align.LEFT, 0);
        // hora | día
        String tm = data.h24 ? data.hour + ":" + two(data.minute) : h12() + ":" + two(data.minute) + amPm();
        tr(c, tm, 66, 1958, 64, pB, 0xFFFFFFFF, Paint.Align.LEFT, -0.01f);
        float tw0 = trw(tm, 64, pB, -0.01f);
        tr(c, " | " + cap(data.weekday), 66 + tw0, 1958, 64, pR, 0xFFFFFFFF, Paint.Align.LEFT, 0);
        // franja blanca con joroba a la derecha
        p.setShader(null);
        p.setColor(0xFFFFFFFF);
        c.drawRect(0, 2030, 1080, 2400, p);
        c.drawCircle(958, 2030, 142, p);
        p.setColor(0xFF8D8D8D);
        c.drawCircle(868, 1992, 92, p);
        p.setColor(0xFFFFFFFF);
        for (int i = 0; i < 3; i++)
            for (int j = 0; j < 3; j++) c.drawCircle(868 - 24 + j * 24, 1992 - 24 + i * 24, 5.5f, p);
        regFit(776, 1900, 960, 2084, A_UNLOCK);
        String[] k = {"chrome", "phone", "youtube"};
        int[] a = {A_APP + AP_CHROME, A_PHONE, A_APP + AP_YT};
        for (int i = 0; i < 3; i++) {
            float cx = 148 + i * 158, cy = 2178;
            p.setColor(0xFF0E0E0E);
            c.drawCircle(cx, cy, 70, p);
            glyphBtn(c, k[i], cx, cy, 72, 0xFFFFFFFF, 74, a[i]);
        }
        c.restore();
        if (fOy > 0) {
            p.setColor(0xFFFFFFFF);
            c.drawRect(0, H - fOy - 1, W, H, p);
        }
    }

    // 28 · Patrón oscuro: panel superior con reloj y fondo de figuras entrelazadas
    private void pattern(Canvas c) {
        c.drawColor(0xFF1A1A1A);
        Typeface rob = Fx.f("roboto_400"), robB = Fx.f("roboto_700"), mB = Fx.f("montserrat_800"), m7 = Fx.f("montserrat_700");
        spaceFit(c);
        // figuras: anillos y triángulos redondeados en rejilla escalonada
        c.save();
        c.clipRect(0, 990, 1080, 2400);
        st.setShader(null);
        st.setStyle(Paint.Style.STROKE);
        st.setStrokeWidth(4.5f);
        st.setStrokeJoin(Paint.Join.ROUND);
        st.setColor(0xFF2B2B2B);
        float a = 150;
        st.setPathEffect(new android.graphics.CornerPathEffect(a * 0.12f));
        for (int row = 0; row < 12; row++) {
            float y = 1010 + row * a * 0.866f;
            for (int col = -1; col < 9; col++) {
                float x = col * a + (row % 2 == 0 ? 0 : a / 2f);
                c.drawCircle(x, y, a * 0.2f, st);
                // triángulo redondeado entre anillos, alternando hacia arriba y abajo
                for (int sgn = -1; sgn <= 1; sgn += 2) {
                    float tx = x + a / 2f, ty = y + sgn * a * 0.29f, rr = a * 0.24f;
                    path.reset();
                    for (int v = 0; v < 3; v++) {
                        double an = Math.toRadians((sgn > 0 ? 90 : -90) + v * 120);
                        float vx = tx + (float) Math.cos(an) * rr, vy = ty + (float) Math.sin(an) * rr;
                        if (v == 0) path.moveTo(vx, vy);
                        else path.lineTo(vx, vy);
                    }
                    path.close();
                    c.drawPath(path, st);
                }
            }
        }
        st.setPathEffect(null);
        c.restore();
        // panel con sombra
        p.setShader(new LinearGradient(0, 995, 0, 1060, 0x99000000, 0x00000000, Shader.TileMode.CLAMP));
        c.drawRect(0, 995, 1080, 1060, p);
        p.setShader(new LinearGradient(1050, 0, 1080, 0, 0x88000000, 0x00000000, Shader.TileMode.CLAMP));
        c.drawRect(1050, -10, 1080, 995, p);
        p.setShader(null);
        p.setColor(0xFF1F1F1F);
        c.drawRect(-10, -10, 1052, 995, p);
        int wht = 0xFFFFFFFF, sub = 0xFFDADADA;
        tr(c, hh(), 205, 367, 104, rob, wht, Paint.Align.LEFT, 0);
        tr(c, two(data.minute), 205, 476, 104, rob, wht, Paint.Align.LEFT, 0);
        IconPack.glyph(c, "weather", false, 398, 318, 74, wht);
        // AM / PM
        boolean am = data.hour < 12;
        String[] lb = {"AM", "PM"};
        for (int i = 0; i < 2; i++) {
            boolean on = data.h24 ? i == 0 : (i == 0) == am;
            r.set(352, 362 + i * 70, 452, 404 + i * 70);
            if (on) {
                p.setColor(wht);
                c.drawRect(r, p);
            } else {
                st.setStrokeWidth(3.5f);
                st.setColor(wht);
                c.drawRect(r, st);
            }
            tr(c, data.h24 && i == 1 ? "24" : lb[i], r.centerX(), r.bottom - 10, 33, robB, on ? 0xFF1F1F1F : wht, Paint.Align.CENTER, 0.08f);
        }
        tr(c, data.hasWeather ? data.weatherDesc.toUpperCase() : "SIN DATOS DEL CLIMA", 474, 395, 27, rob, sub, Paint.Align.LEFT, 0.02f);
        tr(c, data.hasWeather ? data.temp + "°C" : "--°C", 474, 463, 31, rob, sub, Paint.Align.LEFT, 0);
        tr(c, (data.day + " " + data.weekday).toUpperCase(), 208, 520, 26, rob, sub, Paint.Align.LEFT, 0.02f);
        tr(c, "GoOgLe", 208, 726, 36, mB, wht, Paint.Align.LEFT, 0);
        tr(c, "por " + data.name, 208 + trw("GoOgLe", 36, mB, 0) + 26, 726, 26, m7, wht, Paint.Align.LEFT, 0);
        // accesos 4×3 de línea fina
        String[] k = {"reddit", "telegram", "pinterest", "openai", "whatsapp", "chrome", "youtube", "playstore", "phone", "chat", "gphotos", "camera"};
        int[] ac = {A_APP + AP_REDDIT, A_APP + AP_TG, A_APP + AP_PIN, A_APP + AP_GPT, A_APP + AP_WA, A_APP + AP_CHROME, A_APP + AP_YT, A_APP + AP_PLAY,
                A_PHONE, A_CHAT, A_APP + AP_PHOTOS, A_CAMERA};
        float[] gx = {364, 478, 602, 720};
        for (int i = 0; i < 12; i++) glyphBtn(c, k[i], gx[i % 4], 1500 + (i / 4) * 113, 56, wht, 52, ac[i]);
        tr(c, "Aura Launcher", 540, 2074, 40, m7, wht, Paint.Align.CENTER, 0);
        c.restore();
    }

    // 29 · Buen día: línea de tiempo vertical, frase grande y accesos en tres columnas
    private void goodDay(Canvas c) {
        c.drawColor(0xFF272727);
        Typeface lxB = Fx.f("lexend_700"), lxL = Fx.f("lexend_300"), lxS = Fx.f("lexend_600"), cav = Fx.f("caveat_500"), ws = Fx.f("worksans_400");
        int wht = 0xFFFFFFFF, sub = 0xFFD8D8D8;
        spaceFit(c);
        // textura: líneas horizontales muy suaves
        st.setShader(null);
        st.setStyle(Paint.Style.STROKE);
        st.setStrokeWidth(1.5f);
        st.setColor(0x0BFFFFFF);
        for (float y = 1100; y < 2400; y += 7) c.drawLine(0, y, 1080, y, st);
        p.setShader(null);
        p.setColor(0xFF474747);
        c.drawRect(436, 1088, 657, 2400, p);
        p.setColor(0xFF1B1B1B);
        c.drawRect(-10, -10, 1090, 1088, p);
        // línea de tiempo
        st.setColor(0xB3FFFFFF);
        st.setStrokeWidth(3);
        c.drawLine(221, 128, 221, 470, st);
        c.drawLine(221, 622, 221, 955, st);
        p.setColor(wht);
        c.drawCircle(221, 546, 22, p);
        c.drawCircle(221, 489, 9, p);
        c.drawCircle(221, 603, 9, p);
        vText(c, data.h24 ? data.hour + ":" + two(data.minute) : h12() + ":" + two(data.minute), 205, 300, 58, ws, wht);
        vText(c, data.h24 ? "h" : amPm().toLowerCase(), 268, 300, 30, ws, 0xB3FFFFFF);
        vText(c, (data.day + " " + mon3()).toUpperCase(), 205, 955, 58, ws, wht);
        vText(c, String.valueOf(data.year), 268, 955, 30, ws, 0xB3FFFFFF);
        // frase
        float rx = 937;
        String a1 = "ten", a2 = " un";
        float w1 = trw(a1, 124, lxB, -0.01f), w2 = trw(a2, 124, lxL, 0);
        tr(c, a1, rx - w2 - w1, 292, 124, lxB, wht, Paint.Align.LEFT, -0.01f);
        tr(c, a2, rx - w2, 292, 124, lxL, wht, Paint.Align.LEFT, 0);
        String b1 = "buen ", b2 = "día";
        float v2 = trw(b2, 100, lxB, 0), v1 = trw(b1, 100, lxL, 0);
        tr(c, b1, rx - v2 - v1, 426, 100, lxL, wht, Paint.Align.LEFT, 0);
        tr(c, b2, rx - v2, 426, 100, lxB, wht, Paint.Align.LEFT, 0);
        st.setColor(0x80FFFFFF);
        st.setStrokeWidth(2.5f);
        c.drawLine(688, 470, rx + 2, 470, st);
        tr(c, "¡hoy!", rx, 578, 96, cav, wht, Paint.Align.RIGHT, 0);
        c.drawLine(760, 624, rx + 2, 624, st);
        String wd = data.weekday.toUpperCase();
        float ws0 = Math.min(128, 128 * 640 / Math.max(1f, trw(wd, 128, lxS, -0.01f)));
        tr(c, wd, rx, 794, ws0, lxS, wht, Paint.Align.RIGHT, -0.01f);
        tr(c, data.hasWeather ? "temperatura de " + data.temp + "°C" : "batería al " + data.batt + "%", rx, 874, 37, ws, sub, Paint.Align.RIGHT, 0);
        tr(c, data.hasWeather ? data.weatherDesc.toLowerCase() : data.name, rx, 945, 37, ws, sub, Paint.Align.RIGHT, 0);
        // accesos
        String[] lt = {"Chrome", "Gmail", "Pinterest", "Reddit", "Telegram"};
        int[] la = {A_APP + AP_CHROME, A_APP + AP_GMAIL, A_APP + AP_PIN, A_APP + AP_REDDIT, A_APP + AP_TG};
        String[] ck = {"camera", "gphotos", "whatsapp", "chats", "phone"};
        int[] ca = {A_CAMERA, A_APP + AP_PHOTOS, A_APP + AP_WA, A_CHAT, A_PHONE};
        String[] rt = {"Play Store", "YT Music", "YouTube", "Instagram", "Facebook"};
        int[] ra = {A_APP + AP_PLAY, A_APP + AP_YTM, A_APP + AP_YT, A_APP + AP_IG, A_APP + AP_FB};
        for (int i = 0; i < 5; i++) {
            float y = 1282 + i * 216;
            tr(c, lt[i], 107, y + 16, 46, ws, sub, Paint.Align.LEFT, 0);
            regFit(60, y - 70, 430, y + 70, la[i]);
            glyphBtn(c, ck[i], 546, y, 94, wht, 80, ca[i]);
            tr(c, rt[i], 1004, y + 16, 46, ws, sub, Paint.Align.RIGHT, 0);
            regFit(662, y - 70, 1060, y + 70, ra[i]);
        }
        c.restore();
    }


    /** Texto vertical que se lee de abajo hacia arriba; (x, y) = inicio sobre la línea base. */
    private void vText(Canvas c, String s, float x, float y, float px, Typeface tf, int col) {
        c.save();
        c.rotate(-90, x, y);
        tr(c, s, x, y, px, tf, col, Paint.Align.LEFT, 0.02f);
        c.restore();
    }

    // 30 · Curva S: dos discos negros que forman una S con su borde de luz
    private void curveS(Canvas c) {
        p.setShader(new RadialGradient(W / 2f, H * 0.5f, Math.max(W, H) * 0.7f, 0xFF4A4A4A, 0xFF2C2C2C, Shader.TileMode.CLAMP));
        c.drawRect(0, 0, W, H, p);
        p.setShader(null);
        Typeface slab = Fx.f("robotoslab_700"), rb = Fx.f("roboto_700");
        int wht = 0xFFFFFFFF;
        spaceFit(c);
        float cx = 540, c1 = 681, c2 = 1667, R = 497;
        // sombras suaves y discos
        p.setColor(0xFF000000);
        p.setShadowLayer(46, 14, 22, 0xAA000000);
        c.drawCircle(cx, c2, R, p);
        c.drawCircle(cx, c1, R, p);
        p.clearShadowLayer();
        c.drawCircle(cx, c2, R, p);
        c.drawCircle(cx, c1, R, p);
        // borde de luz en S: izquierda del disco de arriba y derecha del de abajo
        st.setShader(null);
        st.setStyle(Paint.Style.STROKE);
        st.setStrokeCap(Paint.Cap.ROUND);
        int seg = 48;
        for (int i = 0; i < seg; i++) {
            float f0 = i / (float) seg, f1 = (i + 1) / (float) seg, fm = (f0 + f1) / 2f;
            float aL = (float) Math.sin(Math.PI * fm);
            st.setColor(al(0xFFE6E6E6, 0.15f + 0.85f * aL));
            st.setStrokeWidth(4 + 3 * aL);
            if (fm < 0.5f) {
                float a0 = 212 - (f0 / 0.5f) * 122, a1 = 212 - (Math.min(f1, 0.5f) / 0.5f) * 122;
                r.set(cx - R, c1 - R, cx + R, c1 + R);
                c.drawArc(r, a1, a0 - a1, false, st);
            } else {
                float a0 = 270 + ((Math.max(f0, 0.5f) - 0.5f) / 0.5f) * 125, a1 = 270 + ((f1 - 0.5f) / 0.5f) * 125;
                r.set(cx - R, c2 - R, cx + R, c2 + R);
                c.drawArc(r, a0, a1 - a0, false, st);
            }
        }
        st.setStrokeCap(Paint.Cap.BUTT);
        // reloj en óvalo
        r.set(cx - 122, 289, cx + 122, 639);
        st.setColor(wht);
        st.setStrokeWidth(6);
        c.drawOval(r, st);
        tr(c, hh() + ":", cx + 6, 452, 104, slab, wht, Paint.Align.CENTER, 0);
        tr(c, two(data.minute), cx, 597, 104, slab, wht, Paint.Align.CENTER, 0);
        regFit(cx - 130, 280, cx + 130, 650, A_UNLOCK);
        // día y banda curva con el mes
        float bt = 742, ro = 192, ri = 112;
        path.reset();
        path.moveTo(cx - ro, bt);
        path.lineTo(cx - ri, bt);
        r.set(cx - ri, bt - ri, cx + ri, bt + ri);
        path.arcTo(r, 180, -180, false);
        path.lineTo(cx + ro, bt);
        r.set(cx - ro, bt - ro, cx + ro, bt + ro);
        path.arcTo(r, 0, 180, false);
        path.close();
        p.setColor(0xFF000000);
        c.drawPath(path, p);
        st.setStrokeWidth(5);
        c.drawPath(path, st);
        tr(c, String.valueOf(data.day), cx, 765, 104, slab, wht, Paint.Align.CENTER, 0);
        String mo = cap(data.monthName);
        float rm = (ro + ri) / 2f, arcLen = (float) (Math.PI * rm);
        float mp = Math.min(46, 46 * arcLen * 0.86f / Math.max(1f, trw(mo, 46, slab, 0.02f)));
        Path tpth = new Path();
        r.set(cx - rm, bt - rm, cx + rm, bt + rm);
        tpth.addArc(r, 180, -180);
        tp.setTypeface(slab);
        tp.setTextSize(mp);
        tp.setLetterSpacing(0.02f);
        tp.setColor(wht);
        tp.setTextAlign(Paint.Align.LEFT);
        float tw0 = tp.measureText(mo);
        c.drawTextOnPath(mo, tpth, (arcLen - tw0) / 2f, mp * 0.36f, tp);
        String wd = data.weekdayShort.replace(".", "").toUpperCase();
        tr(c, wd, cx, 1023, 86, rb, wht, Paint.Align.CENTER, 0.02f);
        // rueda de accesos en el disco de abajo
        String[] k = {"gear", "gphotos", "camera", "phone", "chats", "playstore"};
        int[] ac = {A_APP + AP_SETTINGS, A_APP + AP_PHOTOS, A_CAMERA, A_PHONE, A_CHAT, A_APP + AP_PLAY};
        for (int i = 0; i < 6; i++) {
            double an = Math.toRadians(-90 + i * 60);
            glyphBtn(c, k[i], cx + (float) Math.cos(an) * 215, c2 + (float) Math.sin(an) * 215, 66, wht, 62, ac[i]);
        }
        String[] mk = {"chrome", "google", "youtube", "gmail"};
        int[] ma = {A_APP + AP_CHROME, A_UNLOCK, A_APP + AP_YT, A_APP + AP_GMAIL};
        for (int i = 0; i < 4; i++) glyphBtn(c, mk[i], cx - 30 + (i % 2) * 60, c2 - 26 + (i / 2) * 56, 34, wht, 26, ma[i]);
        c.restore();
    }

    // 26 · Verde creativo: póster tipográfico
    private void poster(Canvas c) {
        if (!Bg.draw(c, "l26", W, H)) c.drawColor(0xFF07120C);
        Typeface inter = Fx.f("inter_500"), interB = Fx.f("inter_700"), osw = Fx.f("robotocondensed_700"), scr = Fx.f("mrdafoe_400");
        space(c);
        trFit(c, "TIPOGRAFÍA CREATIVA", 540, 222, 27, inter, 0xFFFFFFFF, 740);
        // accesos
        IconPack.glyph(c, "instagram", true, 275, 1259, 52, 0xFFFFFFFF);
        reg(bx(225), by(1209), bx(325), by(1309), A_APP + 3);
        IconPack.glyph(c, "telegram", true, 835, 1259, 54, 0xFFFFFFFF);
        reg(bx(785), by(1209), bx(885), by(1309), A_APP + 4);
        // píldora con la hora
        r.set(323, 1330, 757, 1384);
        st.setStrokeWidth(4);
        st.setColor(0xFFFFFFFF);
        c.drawRoundRect(r, 27, 27, st);
        c.drawLine(663, 1332, 663, 1382, st);
        tr(c, time() + (data.h24 ? "" : " " + ampm()), 350, 1366, 38, interB, 0xFFFFFFFF, Paint.Align.LEFT, 0.04f);
        st.setStrokeWidth(4.5f);
        c.drawCircle(709, 1355, 11, st);
        c.drawLine(717, 1363, 727, 1373, st);
        reg(bx(323), by(1330), bx(757), by(1384), A_UNLOCK);
        // título
        tr(c, "Sobre", 232, 1428, 62, scr, 0xFFFFFFFF, Paint.Align.LEFT, 0);
        tr(c, "Verde", 154, 1520, 112, osw, 0xFF8CC63F, Paint.Align.LEFT, 0.01f);
        st.setStrokeWidth(4);
        st.setColor(0xFFFFFFFF);
        c.drawLine(392, 1514, 905, 1514, st);
        p.setColor(0xFFFFFFFF);
        c.drawCircle(917, 1514, 8, p);
        c.drawCircle(934, 1514, 5, p);
        tr(c, "No todo lo verde tiene", 540, 1584, 27, Fx.f("inter_400"), 0xFFEDEDED, Paint.Align.CENTER, 0.02f);
        tr(c, "que ser Green Day ni Hulk", 540, 1616, 27, Fx.f("inter_400"), 0xFFEDEDED, Paint.Align.CENTER, 0.02f);
        // créditos
        tr(c, "Creado por", 204, 1700, 27, inter, 0xFFE8C14A, Paint.Align.CENTER, 0.06f);
        tr(c, data.name, 204, 1748, 46, scr, 0xFFFFFFFF, Paint.Align.CENTER, 0.02f);
        tr(c, "Hoy", 897, 1700, 27, inter, 0xFFE8C14A, Paint.Align.CENTER, 0.06f);
        trFit(c, shortDate().toUpperCase(), 897, 1744, 27, interB, 0xFFFFFFFF, 190);
        c.restore();
    }

    // ───────────────────────── toque ─────────────────────────

    @Override
    public boolean onTouchEvent(MotionEvent e) {
        float x = e.getX(), y = e.getY();
        switch (e.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                downX = x;
                downY = y;
                downA = -1;
                wakeFp();
                if (inFp(x, y)) {
                    fpHold = true;
                    fpDownAt = System.currentTimeMillis();
                    performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY);
                    invalidate();
                    return true;
                }
                for (int i = regR.size() - 1; i >= 0; i--) if (!aod && regR.get(i).contains(W / 2f + (x - W / 2f) / topK(), H + (y - downY() - H) / topK())) {
                    downA = regA.get(i);
                    break;
                }
                return true;
            case MotionEvent.ACTION_MOVE:
                if (fpHold) return true;
                if (downY - y > d * 30f) setTranslationY(Math.max(-d * 120f, (y - downY) * 0.5f));
                return true;
            case MotionEvent.ACTION_UP: {
                if (fpHold) {
                    fpHold = false;
                    boolean ok = System.currentTimeMillis() - fpDownAt >= 250 && listener != null;
                    fpShown = System.currentTimeMillis();
                    invalidate();
                    if (ok) listener.onUnlock();
                    return true;
                }
                float dy = downY - y;
                animate().translationY(0).setDuration(200).start();
                if (listener == null) return true;
                if (dy > d * 70f) {
                    performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY);
                    listener.onUnlock();
                } else if (Math.abs(dy) < d * 12f && Math.abs(x - downX) < d * 12f) {
                    if (downA == A_UNLOCK) listener.onUnlock();
                    else if (downA > 0) {
                        performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY);
                        listener.onAction(downA);
                    } else listener.onAction(0); // toque normal: despierta del AOD
                }
                return true;
            }
            case MotionEvent.ACTION_CANCEL:
                fpHold = false;
                animate().translationY(0).setDuration(200).start();
                return true;
        }
        return super.onTouchEvent(e);
    }
    private float fsz(float f) {
        return Math.max(f * W, d * 10.5f);
    }

    private void tf(Canvas c, String s, float fx, float fy, float f, Typeface tfc, int col, Paint.Align al, float sp) {
        if (s == null) return;
        tp.setStyle(Paint.Style.FILL);
        tp.setShader(null);
        tp.setTypeface(tfc);
        tp.setTextSize(fsz(f));
        tp.setColor(col);
        tp.setTextAlign(al);
        tp.setLetterSpacing(sp);
        c.drawText(s, fx * W, fy * H, tp);
    }

    private float tfw(String s, float f, Typeface tfc, float sp) {
        tp.setTypeface(tfc);
        tp.setTextSize(fsz(f));
        tp.setLetterSpacing(sp);
        return tp.measureText(s) / W;
    }

    private float tfShrink(String s, float f, Typeface tfc, float sp, float maxF) {
        while (f * W > d * 10.5f && tfw(s, f, tfc, sp) > maxF) f *= 0.95f;
        return f;
    }

}
