package com.aura.launcher;

import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.BlurMaskFilter;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.CornerPathEffect;
import android.graphics.LinearGradient;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffColorFilter;
import android.graphics.PorterDuffXfermode;
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Estilo 46 · Cristal: widgets de vidrio líquido (estilo iOS) que se agregan, quitan, ordenan, cambian de
 * tamaño y de color. El vidrio es real: el fondo se desenfoca, se refracta un poco hacia el centro del panel,
 * lleva velo, brillo interior y borde especular en dos esquinas. Lo que no cambia con el minuto se dibuja una
 * sola vez en una capa (por eso no gasta batería); encima solo se pintan horas, fecha, clima y avisos.
 */
final class GlassHome {
    private GlassHome() {
    }

    static final String[] TYPES = {"notes", "weather", "clock", "date", "photo", "battery", "music", "dice", "chrome", "glow", "apps", "search"};
    static final String[] TYPE_NAMES = {"Notas", "Clima", "Reloj", "Calendario", "Foto", "Batería", "Música", "Dado de cristal",
            "Frase cromada", "Frase con brillo", "Fila de 4 apps", "Buscar"};
    static final int[] TINTS = {0x00FFFFFF, 0xFFB49CFF, 0xFF7FB8FF, 0xFFFF9CCB, 0xFF8CF0C8, 0xFFFFC46B, 0xFF262A33};
    static final String[] TINT_NAMES = {"Cristal claro", "Lila", "Azul", "Rosa", "Menta", "Ámbar", "Cristal oscuro"};
    static final String[] SIZE_NAMES = {"Pequeño", "Mediano", "Grande"};
    static final String DEF = "notes,0,0,1;weather,0,0,2;apps,1,0,3;apps,1,0,4;apps,1,0,5;apps,1,0,6";
    static final int A_DICE = 98, A_WTAP = 200;

    static final class Wd {
        String type;
        int size, tint, id;
        final RectF r = new RectF();
    }

    // ───────── modelo (guardado en prefs "gw") ─────────
    private static String parsedFrom;
    private static final List<Wd> list = new ArrayList<>();

    static synchronized List<Wd> widgets(SharedPreferences p) {
        String raw = p.getString("gw", DEF);
        if (raw.equals(parsedFrom)) return list;
        list.clear();
        for (String part : raw.split(";")) {
            String[] f = part.split(",");
            if (f.length < 4 || indexOf(f[0]) < 0) continue;
            Wd w = new Wd();
            w.type = f[0];
            try {
                w.size = Integer.parseInt(f[1]);
                w.tint = Integer.parseInt(f[2]);
                w.id = Integer.parseInt(f[3]);
            } catch (Exception e) {
                continue;
            }
            w.size = fixSize(w.type, w.size);
            w.tint = Math.max(0, Math.min(TINTS.length - 1, w.tint));
            list.add(w);
        }
        parsedFrom = raw;
        return list;
    }

    static int indexOf(String t) {
        for (int i = 0; i < TYPES.length; i++) if (TYPES[i].equals(t)) return i;
        return -1;
    }

    static int[] sizesOf(String t) {
        switch (t) {
            case "chrome": case "photo": case "notes": return new int[]{0, 1, 2};
            case "glow": return new int[]{1, 2};
            case "clock": return new int[]{0, 2};
            case "dice": case "date": case "weather": return new int[]{0, 1};
            case "battery": return new int[]{0};
            default: return new int[]{1};
        }
    }

    static int fixSize(String t, int s) {
        int[] ok = sizesOf(t);
        for (int v : ok) if (v == s) return s;
        return ok[0];
    }

    private static void save(SharedPreferences p, List<Wd> ws) {
        StringBuilder b = new StringBuilder();
        for (Wd w : ws) {
            if (b.length() > 0) b.append(';');
            b.append(w.type).append(',').append(w.size).append(',').append(w.tint).append(',').append(w.id);
        }
        p.edit().putString("gw", b.toString()).apply();
    }

    private static List<Wd> copy(SharedPreferences p) {
        List<Wd> out = new ArrayList<>();
        for (Wd w : widgets(p)) {
            Wd c = new Wd();
            c.type = w.type;
            c.size = w.size;
            c.tint = w.tint;
            c.id = w.id;
            out.add(c);
        }
        return out;
    }

    static void add(SharedPreferences p, String type) {
        List<Wd> ws = copy(p);
        int id = 1;
        for (Wd w : ws) id = Math.max(id, w.id + 1);
        Wd n = new Wd();
        n.type = type;
        n.size = sizesOf(type)[0];
        n.id = id;
        n.tint = "glow".equals(type) ? 1 : 0;
        ws.add(n);
        save(p, ws);
    }

    static void remove(SharedPreferences p, int i) {
        List<Wd> ws = copy(p);
        if (i >= 0 && i < ws.size()) ws.remove(i);
        save(p, ws);
    }

    static void move(SharedPreferences p, int i, int dir) {
        List<Wd> ws = copy(p);
        int j = i + dir;
        if (i < 0 || i >= ws.size() || j < 0 || j >= ws.size()) return;
        Wd t = ws.get(i);
        ws.set(i, ws.get(j));
        ws.set(j, t);
        save(p, ws);
    }

    static void cycleSize(SharedPreferences p, int i) {
        List<Wd> ws = copy(p);
        if (i < 0 || i >= ws.size()) return;
        int[] ok = sizesOf(ws.get(i).type);
        int k = 0;
        for (int a = 0; a < ok.length; a++) if (ok[a] == ws.get(i).size) k = a;
        ws.get(i).size = ok[(k + 1) % ok.length];
        save(p, ws);
    }

    static void setTint(SharedPreferences p, int i, int t) {
        List<Wd> ws = copy(p);
        if (i < 0 || i >= ws.size()) return;
        ws.get(i).tint = t;
        save(p, ws);
    }

    static String title(SharedPreferences p, Wd w) {
        String t = p.getString("gwT" + w.id, "");
        if (!t.isEmpty()) return t;
        if ("notes".equals(w.type)) return "Pendientes de hoy\nPedido de pantallas\nLlamar a cliente";
        return "glow".equals(w.type) ? "Persistencia" : "persevera";
    }

    static String sub(SharedPreferences p, Wd w) {
        String t = p.getString("gwS" + w.id, "");
        if (t.isEmpty() && "notes".equals(w.type)) return new java.text.SimpleDateFormat("d/MM/yy", new java.util.Locale("es")).format(new java.util.Date());
        return t.isEmpty() ? "Siempre parece imposible hasta que se hace." : t;
    }

    // ───────── toques ─────────
    private static final List<RectF> hitR = new ArrayList<>();

    static synchronized int widgetAt(float x, float y) {
        for (int i = hitR.size() - 1; i >= 0; i--) if (hitR.get(i).contains(x, y)) return i;
        return -1;
    }

    private static int diceSeed = 7;

    static void roll(HomeStylesView v) {
        diceSeed = new Random().nextInt(100000);
        v.performHapticFeedback(android.view.HapticFeedbackConstants.CONFIRM);
        v.invalidate();
    }

    // ───────── caché ─────────
    private static Bitmap layer, blur;
    private static String layerKey, blurKey;

    private static final Paint bp = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    private static final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private static final Paint st = new Paint(Paint.ANTI_ALIAS_FLAG);
    private static final Paint tp = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.SUBPIXEL_TEXT_FLAG);
    private static final Path path = new Path();
    private static final RectF rf = new RectF();
    private static final Matrix mx = new Matrix();

    // ───────── cuadrícula tipo iPhone ─────────
    static final float[] COLX = {0.160f, 0.388f, 0.616f, 0.844f};
    static final float ICON = 0.152f;

    static String widgetLabel(Wd w) {
        switch (w.type) {
            case "notes": return "Notas";
            case "weather": return "Clima";
            case "clock": return "Reloj";
            case "date": return "Calendario";
            case "photo": return "Fotos";
            case "battery": return "Batería";
            case "music": return "Música";
            case "dice": return "Dado";
            default: return "";
        }
    }

    /** Coloca widgets e íconos como en el iPhone y reparte el alto sobrante entre las filas. */
    private static void layout(HomeStylesView v, List<Wd> ws, float W, float H, float d) {
        float top = Math.max(H * 0.045f, d * 34);
        float ic = W * ICON, lab = W * 0.07f;
        float sx0 = W * (COLX[0] - ICON / 2), sx1 = W * (COLX[1] + ICON / 2), dx0 = W * (COLX[2] - ICON / 2), dx1 = W * (COLX[3] + ICON / 2);
        float sw = sx1 - sx0;
        float dockH = ic + W * 0.075f, dockTop = H - v.insetB - H * 0.012f - dockH;
        float searchH = W * 0.075f, searchTop = dockTop - W * 0.05f - searchH;
        // filas: cada una con sus widgets
        List<List<Integer>> rows = new ArrayList<>();
        List<Float> rowH = new ArrayList<>();
        List<Integer> open = null;
        for (int i = 0; i < ws.size(); i++) {
            Wd w = ws.get(i);
            if ("search".equals(w.type)) continue;
            boolean half = w.size == 0 && !"apps".equals(w.type) && !"glow".equals(w.type) && !"music".equals(w.type);
            float h = "apps".equals(w.type) ? ic + lab : "glow".equals(w.type) ? (w.size == 2 ? W * 0.42f : W * 0.28f)
                    : "music".equals(w.type) ? W * 0.3f + lab : (w.size == 2 ? W * 0.84f : sw) + lab;
            if (half && open != null) {
                open.add(i);
                rowH.set(rowH.size() - 1, Math.max(rowH.get(rowH.size() - 1), h));
                open = null;
                continue;
            }
            List<Integer> row = new ArrayList<>();
            row.add(i);
            rows.add(row);
            rowH.add(h);
            open = half ? row : null;
        }
        float gap = W * 0.03f, total = 0;
        for (float h : rowH) total += h;
        total += gap * Math.max(0, rows.size() - 1);
        float avail = searchTop - W * 0.03f - top;
        float k = Math.min(1f, avail / Math.max(1, total));
        float extra = k < 1f || rows.isEmpty() ? 0 : Math.min((avail - total) / Math.max(1, rows.size()), W * 0.1f);
        float y = top + extra * 0.35f;
        synchronized (GlassHome.class) {
            hitR.clear();
            for (int ri = 0; ri < rows.size(); ri++) {
                List<Integer> row = rows.get(ri);
                for (int c2 = 0; c2 < row.size(); c2++) {
                    Wd w = ws.get(row.get(c2));
                    float l, rr, h;
                    if ("apps".equals(w.type)) {
                        l = sx0;
                        rr = dx1;
                        h = ic;
                    } else if ("glow".equals(w.type) || "music".equals(w.type) || w.size > 0) {
                        l = sx0;
                        rr = dx1;
                        h = "glow".equals(w.type) ? rowH.get(ri) : "music".equals(w.type) ? W * 0.3f : (w.size == 2 ? W * 0.84f : sw);
                    } else {
                        boolean right = c2 == 1;
                        l = right ? dx0 : sx0;
                        rr = right ? dx1 : sx1;
                        h = sw;
                    }
                    // escala solo si no cabe
                    float cx = W / 2f;
                    w.r.set(cx + (l - cx) * k, y, cx + (rr - cx) * k, y + h * k);
                }
                y += rowH.get(ri) * k + gap * k + extra;
            }
            for (Wd w : ws) hitR.add(new RectF(w.r));
        }
        lay[0] = dockTop;
        lay[1] = dockH;
        lay[2] = searchTop;
        lay[3] = searchH;
        lay[4] = k;
    }

    private static final float[] lay = new float[5];

    static void draw(HomeStylesView v, Canvas c) {
        SharedPreferences pr = Hub.prefs(v.getContext());
        float W = v.W, H = v.H, d = v.d;
        String bgName = Bg.userOr("s46", "h46");
        if (!Bg.draw(c, bgName, W, H)) {
            p.setShader(new LinearGradient(0, 0, 0, H, 0xFF8C6A4E, 0xFF5D7FA8, Shader.TileMode.CLAMP));
            c.drawRect(0, 0, W, H, p);
            p.setShader(null);
        }
        int lvl = Math.max(0, Math.min(2, pr.getInt("glassLvl", 0)));
        List<Wd> ws = widgets(pr);
        layout(v, ws, W, H, d);
        float dockTop = lay[0], dockH = lay[1], k = lay[4];

        StringBuilder key = new StringBuilder();
        key.append(bgName).append(bgName.startsWith("/") ? new java.io.File(bgName).lastModified() : 0).append('|')
                .append(pr.getString("gw", DEF)).append('|').append(lvl).append('|').append((int) W).append('x').append((int) H)
                .append('|').append((int) v.insetB).append('|').append(v.data.accent).append('|').append(diceSeed).append('|').append(v.data.name);
        for (Wd w : ws) {
            if ("chrome".equals(w.type) || "glow".equals(w.type) || "notes".equals(w.type)) key.append('|').append(title(pr, w)).append('~').append(sub(pr, w));
            if ("photo".equals(w.type) && Bg.hasUser("s46p" + w.id)) key.append("|p").append(Bg.userFile("s46p" + w.id).lastModified());
        }
        for (int i = 0; i < 20; i++) {
            HomeStylesView.Slot sl = v.slot(i);
            key.append('|').append(sl == null || !sl.ok ? "-" : sl.pkg + sl.label + (sl.icon != null ? sl.icon.hashCode() : 0) + "c" + (sl.custom != null ? sl.custom.hashCode() : 0));
        }
        key.append("|k").append(v.iconK);
        String kk = key.toString();
        if (layer == null || layer.isRecycled() || !kk.equals(layerKey) || layer.getWidth() != (int) W || layer.getHeight() != (int) H) {
            try {
                buildLayer(v, pr, ws, bgName, lvl, W, H, d);
                layerKey = kk;
            } catch (Throwable oom) {
                layer = null;
            }
        }
        if (layer != null) c.drawBitmap(layer, 0, 0, null);
        clearMode = lvl == 0;

        // ── encima: lo que cambia con el tiempo ──
        Typeface i4 = Fx.f("inter_400"), i6 = Fx.f("inter_600"), i7 = Fx.f("inter_700");
        HomeStylesView.Data dt = v.data;
        for (int i = 0; i < ws.size(); i++) {
            Wd w = ws.get(i);
            RectF r = w.r;
            switch (w.type) {
                case "clock": {
                    hands(c, r.centerX(), r.centerY(), Math.min(r.width(), r.height()) * 0.44f, dt, d);
                    v.reg(r.left, r.top, r.right, r.bottom, HomeStylesView.A_CLOCK);
                    break;
                }
                case "date": {
                    text(c, dt.weekday.toUpperCase(), r.left + r.width() * 0.1f, r.top + r.height() * 0.2f, r.width() * 0.085f, i7, 0xFFFF6B5E, Paint.Align.LEFT, 0.04f, r.width() * 0.8f);
                    glowNum(c, String.valueOf(dt.day), r.left + r.width() * 0.08f, r.top + r.height() * 0.62f, r.height() * 0.42f, i4, Paint.Align.LEFT);
                    text(c, dt.monthName + " " + dt.year, r.left + r.width() * 0.1f, r.bottom - r.height() * 0.1f, r.width() * 0.07f, i6, 0xE6FFFFFF, Paint.Align.LEFT, 0, r.width() * 0.8f);
                    v.reg(r.left, r.top, r.right, r.bottom, HomeStylesView.A_CAL);
                    break;
                }
                case "weather": {
                    String t = dt.hasWeather ? dt.temp + "°" : "--°";
                    text(c, "Mi ubicación", r.left + r.width() * 0.1f, r.top + r.height() * 0.17f, r.width() * 0.07f, i7, 0xFFFFFFFF, Paint.Align.LEFT, 0, r.width() * 0.8f);
                    glowNum(c, t, r.left + r.width() * 0.08f, r.top + r.height() * 0.5f, r.height() * 0.3f, i4, Paint.Align.LEFT);
                    IconPack.glyph(c, "weather", false, r.left + r.width() * 0.18f, r.top + r.height() * 0.68f, r.width() * 0.13f, ink());
                    text(c, dt.hasWeather ? dt.weatherDesc : "Toca para el clima", r.left + r.width() * 0.1f, r.bottom - r.height() * 0.1f, r.width() * 0.07f, i6, 0xF2FFFFFF, Paint.Align.LEFT, 0, r.width() * 0.82f);
                    v.reg(r.left, r.top, r.right, r.bottom, HomeStylesView.A_WEATHER);
                    break;
                }
                case "battery": {
                    float cx = r.centerX(), cy = r.centerY() - r.height() * 0.04f, R = r.width() * 0.3f;
                    rf.set(cx - R, cy - R, cx + R, cy + R);
                    st.setStyle(Paint.Style.STROKE);
                    st.setShader(null);
                    st.setStrokeCap(Paint.Cap.ROUND);
                    st.setStrokeWidth(R * 0.16f);
                    st.setColor(0x40FFFFFF);
                    c.drawArc(rf, 0, 360, false, st);
                    st.setColor(dt.batt <= 20 ? 0xFFFF5A4E : 0xFF4CE07A);
                    c.drawArc(rf, -90, 3.6f * Math.max(1, dt.batt), false, st);
                    text(c, dt.batt + "%", cx, cy + R * 0.18f, R * 0.5f, i7, 0xFFFFFFFF, Paint.Align.CENTER, 0, R * 1.6f);
                    v.reg(r.left, r.top, r.right, r.bottom, HomeStylesView.A_BATT);
                    break;
                }
                case "music": {
                    float ah = r.height() * 0.64f, ax = r.left + r.height() * 0.18f, ay = r.centerY() - ah / 2f;
                    rf.set(ax, ay, ax + ah, ay + ah);
                    p.setShader(null);
                    p.setColor(0x33FFFFFF);
                    c.drawRoundRect(rf, ah * 0.22f, ah * 0.22f, p);
                    IconPack.glyph(c, "music", false, rf.centerX(), rf.centerY(), ah * 0.5f, ink());
                    float tx = rf.right + r.height() * 0.16f, tw = r.right - tx - r.height() * 0.75f;
                    text(c, dt.title != null && !dt.title.isEmpty() ? dt.title : "Pon música", tx, r.centerY() - r.height() * 0.02f, r.height() * 0.17f, i7, 0xFFFFFFFF, Paint.Align.LEFT, 0, tw);
                    text(c, dt.artist != null && !dt.artist.isEmpty() ? dt.artist : "Toca para abrir", tx, r.centerY() + r.height() * 0.2f, r.height() * 0.13f, i4, 0xE6FFFFFF, Paint.Align.LEFT, 0, tw);
                    float bx = r.right - r.height() * 0.42f, by = r.centerY(), br = r.height() * 0.24f;
                    p.setColor(0x40FFFFFF);
                    c.drawCircle(bx, by, br, p);
                    p.setColor(0xFFFFFFFF);
                    if (dt.playing) {
                        c.drawRect(bx - br * 0.32f, by - br * 0.38f, bx - br * 0.1f, by + br * 0.38f, p);
                        c.drawRect(bx + br * 0.1f, by - br * 0.38f, bx + br * 0.32f, by + br * 0.38f, p);
                    } else {
                        path.reset();
                        path.moveTo(bx - br * 0.26f, by - br * 0.4f);
                        path.lineTo(bx + br * 0.42f, by);
                        path.lineTo(bx - br * 0.26f, by + br * 0.4f);
                        path.close();
                        c.drawPath(path, p);
                    }
                    v.reg(r.left, r.top, r.right, r.bottom, HomeStylesView.A_MUSIC);
                    v.reg(bx - br * 1.4f, by - br * 1.4f, bx + br * 1.4f, by + br * 1.4f, HomeStylesView.A_PLAY);
                    break;
                }
                case "apps": {
                    int base = appRowIndex(ws, i) * 4;
                    for (int j = 0; j < 4; j++) {
                        int si = base + j;
                        if (si >= 16) continue;
                        float cx = W / 2f + (W * COLX[j] - W / 2f) * k, ic = W * ICON * k;
                        liveIcon(v, c, si, cx, r.centerY(), ic, dt, d);
                        badge(v, c, si, cx + ic / 2f, r.top, ic);
                        v.slotReg(si, cx, r.centerY() + ic * 0.15f, ic * 0.65f);
                    }
                    break;
                }
                case "dice":
                    v.reg(r.left, r.top, r.right, r.bottom, A_DICE);
                    break;
                case "search":
                    break;
                default:
                    v.reg(r.left, r.top, r.right, r.bottom, A_WTAP + i);
            }
        }
        // buscar y muelle
        float sTop = lay[2], sH = lay[3], sw = W * 0.27f;
        v.reg(W / 2f - sw / 2f, sTop, W / 2f + sw / 2f, sTop + sH, HomeStylesView.A_SEARCH);
        for (int j = 0; j < 4; j++) {
            float cx = W * COLX[j], ic = W * ICON;
            liveIcon(v, c, 16 + j, cx, dockTop + dockH / 2f, ic, dt, d);
            badge(v, c, 16 + j, cx + ic / 2f, dockTop + (dockH - ic) / 2f, ic);
            v.slotReg(16 + j, cx, dockTop + dockH / 2f, ic / 2f);
        }
    }

    /** Íconos que muestran algo vivo: calendario (día) y reloj (agujas). */
    private static void liveIcon(HomeStylesView v, Canvas c, int slot, float cx, float cy, float ic, HomeStylesView.Data dt, float d) {
        HomeStylesView.Slot sl = v.slot(slot);
        if (sl == null || !sl.ok || sl.pkg == null) return;
        String pk = sl.pkg.toLowerCase();
        if (pk.contains("calendar")) {
            text(c, dt.weekdayShort.replace(".", ""), cx, cy - ic * 0.2f, ic * 0.17f, Fx.f("inter_600"), 0xE6FFFFFF, Paint.Align.CENTER, 0, ic * 0.8f);
            glowNum(c, String.valueOf(dt.day), cx, cy + ic * 0.3f, ic * 0.5f, Fx.f("inter_400"));
        } else if (pk.contains("clock") || pk.contains("alarm")) {
            hands(c, cx, cy, ic * 0.38f, dt, d);
        }
    }

    private static void hands(Canvas c, float cx, float cy, float R, HomeStylesView.Data dt, float d) {
        double ha = Math.toRadians((dt.hour % 12 + dt.minute / 60f) * 30), ma = Math.toRadians(dt.minute * 6);
        st.setStyle(Paint.Style.STROKE);
        st.setStrokeCap(Paint.Cap.ROUND);
        st.setShader(null);
        st.setColor(ink());
        if (!darkInk) st.setShadowLayer(Math.max(1, R * 0.05f), 0, R * 0.02f, 0x66000000);
        st.setStrokeWidth(R * 0.075f);
        c.drawLine(cx, cy, cx + (float) Math.sin(ha) * R * 0.5f, cy - (float) Math.cos(ha) * R * 0.5f, st);
        st.setStrokeWidth(R * 0.05f);
        c.drawLine(cx, cy, cx + (float) Math.sin(ma) * R * 0.86f, cy - (float) Math.cos(ma) * R * 0.86f, st);
        st.clearShadowLayer();
        p.setShader(null);
        p.setColor(ink());
        c.drawCircle(cx, cy, R * 0.07f, p);
    }

    static int appRowIndex(List<Wd> ws, int i) {
        int n = 0;
        for (int k = 0; k < i; k++) if ("apps".equals(ws.get(k).type)) n++;
        return n;
    }

    // ───────── capa fija ─────────
    private static void buildLayer(HomeStylesView v, SharedPreferences pr, List<Wd> ws, String bgName, int lvl, float W, float H, float d) {
        if (layer == null || layer.isRecycled() || layer.getWidth() != (int) W || layer.getHeight() != (int) H) {
            if (layer != null) layer.recycle();
            layer = Bitmap.createBitmap((int) W, (int) H, Bitmap.Config.ARGB_8888);
        }
        layer.eraseColor(0);
        Canvas c = new Canvas(layer);
        Bitmap bl = blurOf(bgName, W, H);
        sharp = lvl == 0 ? Bg.get(bgName, (int) W, (int) H) : null;
        clearMode = lvl == 0;
        decideInk(bl, blurKey == null ? bgName : blurKey);
        Typeface goth = Fx.f("pirata_400"), i4 = Fx.f("inter_400"), i5 = Fx.f("inter_500"), i6 = Fx.f("inter_600"), i7 = Fx.f("inter_700");
        if (goth == null) goth = Typeface.SERIF;
        if (i5 == null) i5 = i6;
        float k = lay[4], lab = W * 0.034f * Math.max(0.85f, k);
        for (int i = 0; i < ws.size(); i++) {
            Wd w = ws.get(i);
            RectF r = w.r;
            float rad = Math.min(W * 0.075f, Math.min(r.width(), r.height()) * 0.2f);
            switch (w.type) {
                case "glow": {
                    int tint = w.tint == 0 ? v.data.accent : TINTS[w.tint] | 0xFF000000;
                    glowWord(c, title(pr, w), r, goth, tint, d);
                    text(c, "“" + sub(pr, w) + "”", r.centerX(), r.bottom - r.height() * 0.04f, W * 0.026f, i4, 0xE6FFFFFF, Paint.Align.CENTER, 0.02f, r.width() * 0.9f);
                    break;
                }
                case "apps": {
                    int base = appRowIndex(ws, i) * 4;
                    for (int j = 0; j < 4; j++) {
                        if (base + j >= 16) continue;
                        float cx = W / 2f + (W * COLX[j] - W / 2f) * k, ic = W * ICON * k;
                        appIcon(v, c, base + j, cx, r.centerY(), ic, w.tint, lvl, bl, W, H, d, lab, i5);
                    }
                    break;
                }
                case "search":
                    break;
                default:
                    panel(c, r, rad, w.tint, lvl, bl, W, H, d);
                    String lb = widgetLabel(w);
                    if (!lb.isEmpty()) text(c, lb, r.centerX(), r.bottom + lab * 1.55f, lab, i5, 0xFFFFFFFF, Paint.Align.CENTER, 0, r.width());
            }
            switch (w.type) {
                case "chrome":
                    chrome(c, title(pr, w), r, goth, d);
                    float sy = r.bottom - r.height() * (w.size == 0 ? 0.1f : 0.08f);
                    text(c, v.data.name.toUpperCase(), r.centerX(), sy - W * 0.034f, W * 0.025f, i7, 0xFFFFFFFF, Paint.Align.CENTER, 0.08f, r.width() * 0.9f);
                    text(c, "“" + sub(pr, w) + "”", r.centerX(), sy, W * 0.022f, i4, 0xF2FFFFFF, Paint.Align.CENTER, 0.02f, r.width() * 0.9f);
                    break;
                case "notes": {
                    float pad = r.width() * 0.09f;
                    IconPack.glyph(c, "folder", true, r.left + pad + r.width() * 0.05f, r.top + pad + r.width() * 0.04f, r.width() * 0.11f, ink());
                    text(c, "Notas", r.left + pad + r.width() * 0.15f, r.top + pad + r.width() * 0.075f, r.width() * 0.085f, i7, 0xFFFFFFFF, Paint.Align.LEFT, 0, r.width() * 0.6f);
                    // línea punteada
                    p.setShader(null);
                    p.setColor(0x66FFFFFF);
                    for (float x = r.left + pad; x < r.right - pad; x += d * 5) c.drawCircle(x, r.top + r.height() * 0.27f, d * 0.9f, p);
                    String[] ln = title(pr, w).split("\\n");
                    for (int q = 0; q < Math.min(3, ln.length); q++)
                        text(c, ln[q], r.left + pad, r.top + r.height() * (0.42f + q * 0.13f), r.width() * (q == 0 ? 0.08f : 0.07f), q == 0 ? i6 : i4, q == 0 ? 0xFFFFFFFF : 0xD9FFFFFF, Paint.Align.LEFT, 0, r.width() - 2 * pad);
                    text(c, sub(pr, w), r.left + pad, r.bottom - pad * 0.8f, r.width() * 0.065f, i4, 0xB3FFFFFF, Paint.Align.LEFT, 0, r.width() - 2 * pad);
                    break;
                }
                case "dice":
                    dice(c, r, diceSeed, d);
                    break;
                case "clock":
                    clockFace(c, r, i6, d);
                    break;
                case "photo": {
                    String key = "s46p" + w.id;
                    RectF in = new RectF(r);
                    in.inset(d * 6, d * 6);
                    float ir = Math.max(d * 8, rad - d * 6);
                    if (Bg.hasUser(key)) {
                        c.save();
                        path.reset();
                        path.addRoundRect(in, ir, ir, Path.Direction.CW);
                        c.clipPath(path);
                        Bg.drawFocus(c, Bg.userOr(key, null), in, 0.5f, 0.45f);
                        p.setShader(new LinearGradient(in.left, in.top, in.left, in.top + in.height() * 0.45f, 0x40FFFFFF, 0x00FFFFFF, Shader.TileMode.CLAMP));
                        c.drawRect(in, p);
                        p.setShader(null);
                        c.restore();
                    } else {
                        IconPack.glyph(c, "images", true, r.centerX(), r.centerY() - r.height() * 0.08f, r.height() * 0.26f, ink());
                        text(c, "Toca para poner tu foto", r.centerX(), r.centerY() + r.height() * 0.2f, Math.min(W * 0.03f, r.width() * 0.07f), i6, 0xF2FFFFFF, Paint.Align.CENTER, 0, r.width() * 0.86f);
                    }
                    break;
                }
            }
        }
        // buscar
        float sTop = lay[2], sH = lay[3], sw = W * 0.27f;
        RectF sp = new RectF(W / 2f - sw / 2f, sTop, W / 2f + sw / 2f, sTop + sH);
        panel(c, sp, sH / 2f, 0, lvl, bl, W, H, d);
        IconPack.glyph(c, "search", true, sp.left + sH * 0.75f, sp.centerY(), sH * 0.42f, ink());
        text(c, "Buscar", sp.left + sH * 1.15f, sp.centerY() + sH * 0.15f, sH * 0.42f, i5, 0xFFFFFFFF, Paint.Align.LEFT, 0, sw * 0.7f);
        // muelle
        float dockTop = lay[0], dockH = lay[1];
        RectF plate = new RectF(W * 0.035f, dockTop, W * 0.965f, dockTop + dockH);
        panel(c, plate, dockH * 0.36f, 0, lvl, bl, W, H, d);
        for (int j = 0; j < 4; j++) appIcon(v, c, 16 + j, W * COLX[j], dockTop + dockH / 2f, W * ICON, 0, lvl, bl, W, H, d, 0, i5);
    }

    /** Ícono de vidrio: placa transparente con refracción + dibujo de vidrio blanco + nombre debajo. */
    private static void appIcon(HomeStylesView v, Canvas c, int slot, float cx, float cy, float ic, int tint, int lvl, Bitmap bl,
                                float W, float H, float d, float lab, Typeface tf) {
        RectF t = new RectF(cx - ic / 2f, cy - ic / 2f, cx + ic / 2f, cy + ic / 2f);
        panel(c, t, ic * 0.24f, tint, lvl, bl, W, H, d);
        HomeStylesView.Slot sl = v.slot(slot);
        String pk = sl == null || sl.pkg == null ? "" : sl.pkg.toLowerCase();
        boolean live = pk.contains("calendar") || pk.contains("clock") || pk.contains("alarm");
        if (pk.contains("clock") || pk.contains("alarm")) clockFace(c, new RectF(t.left + ic * 0.06f, t.top + ic * 0.06f, t.right - ic * 0.06f, t.bottom - ic * 0.06f), Fx.f("inter_600"), d);
        if (!live) glassGlyph(v, c, slot, cx, cy, ic * 0.56f);
        if (lab > 0 && sl != null && sl.ok) text(c, sl.label, cx, t.bottom + lab * 1.55f, lab, tf, 0xFFFFFFFF, Paint.Align.CENTER, 0, ic * 1.45f);
    }

    /** Dibujo de la app hecho de vidrio blanco: cuerpo translúcido, luz arriba, sombra suave. */
    static void glassGlyph(HomeStylesView v, Canvas c, int slot, float cx, float cy, float size) {
        HomeStylesView.Slot sl = v.slot(slot);
        if (sl == null || !sl.ok) {
            p.setShader(null);
            p.setColor(0x66FFFFFF);
            c.drawCircle(cx, cy, size * 0.08f, p);
            return;
        }
        int S = Math.max(8, (int) (size * 1.5f));
        Bitmap g = Bitmap.createBitmap(S, S, Bitmap.Config.ARGB_8888);
        Canvas gc = new Canvas(g);
        v.glyphIcon(gc, slot, S / 2f, S / 2f, size, 0xFFFFFFFF);
        Paint sp = new Paint(Paint.FILTER_BITMAP_FLAG);
        sp.setColorFilter(new PorterDuffColorFilter(0x4D10141C, PorterDuff.Mode.SRC_IN));
        sp.setMaskFilter(new BlurMaskFilter(Math.max(1, size * 0.06f), BlurMaskFilter.Blur.NORMAL));
        c.drawBitmap(g, cx - S / 2f, cy - S / 2f + size * 0.06f, sp);
        Paint gp = new Paint();
        gp.setShader(new LinearGradient(0, S * 0.2f, 0, S * 0.8f, darkInk ? new int[]{0xE62C2C30, 0xD91C1C1E, 0xCC111114} : new int[]{0xFAFFFFFF, 0xEBF6F7FA, 0xD9E9EBF1},
                new float[]{0, 0.5f, 1}, Shader.TileMode.CLAMP));
        gp.setXfermode(new PorterDuffXfermode(PorterDuff.Mode.SRC_IN));
        gc.drawRect(0, 0, S, S, gp);
        c.drawBitmap(g, cx - S / 2f, cy - S / 2f, bp);
        g.recycle();
    }

    /** Fondo a un cuarto de tamaño con desenfoque de caja de 3 pasadas (equivale a gaussiano). */
    private static Bitmap blurOf(String name, float W, float H) {
        String k = name + (name.startsWith("/") ? new java.io.File(name).lastModified() : 0) + "|" + (int) W;
        if (blur != null && !blur.isRecycled() && k.equals(blurKey)) return blur;
        Bitmap src = Bg.get(name, (int) (W / 4), (int) (H / 4));
        if (src == null) return null;
        int bw = Math.max(16, (int) (W / 5)), bh = Math.max(16, Math.round(bw * src.getHeight() / (float) src.getWidth()));
        Bitmap s2 = Bitmap.createScaledBitmap(src, bw, bh, true);
        int[] px = new int[bw * bh];
        s2.getPixels(px, 0, bw, 0, 0, bw, bh);
        int rad = Math.max(2, bw / 22);
        for (int pass = 0; pass < 3; pass++) boxBlur(px, bw, bh, rad);
        Bitmap out = Bitmap.createBitmap(bw, bh, Bitmap.Config.ARGB_8888);
        out.setPixels(px, 0, bw, 0, 0, bw, bh);
        if (s2 != src) s2.recycle();
        if (blur != null && !blur.isRecycled()) blur.recycle();
        blur = out;
        blurKey = k;
        return out;
    }

    private static void boxBlur(int[] px, int w, int h, int r) {
        int[] tmp = new int[px.length];
        int div = r * 2 + 1;
        for (int y = 0; y < h; y++) {
            int rs = 0, gs = 0, bs = 0, row = y * w;
            for (int i = -r; i <= r; i++) {
                int c = px[row + Math.max(0, Math.min(w - 1, i))];
                rs += (c >> 16) & 255;
                gs += (c >> 8) & 255;
                bs += c & 255;
            }
            for (int x = 0; x < w; x++) {
                tmp[row + x] = 0xFF000000 | ((rs / div) << 16) | ((gs / div) << 8) | (bs / div);
                int a = px[row + Math.max(0, x - r)], b = px[row + Math.min(w - 1, x + r + 1)];
                rs += ((b >> 16) & 255) - ((a >> 16) & 255);
                gs += ((b >> 8) & 255) - ((a >> 8) & 255);
                bs += (b & 255) - (a & 255);
            }
        }
        for (int x = 0; x < w; x++) {
            int rs = 0, gs = 0, bs = 0;
            for (int i = -r; i <= r; i++) {
                int c = tmp[Math.max(0, Math.min(h - 1, i)) * w + x];
                rs += (c >> 16) & 255;
                gs += (c >> 8) & 255;
                bs += c & 255;
            }
            for (int y = 0; y < h; y++) {
                px[y * w + x] = 0xFF000000 | ((rs / div) << 16) | ((gs / div) << 8) | (bs / div);
                int a = tmp[Math.max(0, y - r) * w + x], b = tmp[Math.min(h - 1, y + r + 1) * w + x];
                rs += ((b >> 16) & 255) - ((a >> 16) & 255);
                gs += ((b >> 8) & 255) - ((a >> 8) & 255);
                bs += (b & 255) - (a & 255);
            }
        }
    }

    private static Bitmap sharp;
    static boolean clearMode = true;
    /** Fondo muy claro: textos e íconos pasan a tinta oscura para que se lean (como iOS). */
    static boolean darkInk;
    private static String inkKey;

    static int ink() {
        return darkInk ? 0xFF1C1C1E : 0xFFFFFFFF;
    }

    private static void decideInk(Bitmap bl, String key) {
        if (key.equals(inkKey) || bl == null) return;
        long sum = 0;
        int n = 0;
        for (int j = 0; j < 16; j++)
            for (int i = 0; i < 16; i++) {
                int c = bl.getPixel(Math.min(bl.getWidth() - 1, i * bl.getWidth() / 16), Math.min(bl.getHeight() - 1, j * bl.getHeight() / 16));
                sum += ((c >> 16) & 255) * 30 + ((c >> 8) & 255) * 59 + (c & 255) * 11;
                n++;
            }
        darkInk = sum / (n * 100f) > 185;
        inkKey = key;
    }
    private static final int MESH = 22;
    private static final float[] verts = new float[(MESH + 1) * (MESH + 1) * 2];

    /**
     * Refracción de lente: toma un recorte del fondo un poco más grande que el panel y lo comprime hacia los
     * bordes (tanh), así el centro se ve casi igual y en el canto el fondo se dobla como en el vidrio líquido.
     */
    private static void refract(Canvas c, Bitmap src, RectF r, float W, float H, float strength) {
        if (src == null) return;
        float s = Math.max(W / src.getWidth(), H / src.getHeight());
        float ox = (W - src.getWidth() * s) / 2f, oy = (H - src.getHeight() * s) / 2f;
        float cx = r.centerX(), cy = r.centerY(), hw = r.width() / 2f, hh = r.height() / 2f;
        float edge = Math.min(hw, hh);
        float mx0 = edge * 0.8f * strength; // cuánto del fondo de afuera entra doblado al canto
        float sl = r.left - mx0, st0 = r.top - mx0, sr = r.right + mx0, sb = r.bottom + mx0;
        int bx0 = Math.max(0, (int) Math.floor((sl - ox) / s)), by0 = Math.max(0, (int) Math.floor((st0 - oy) / s));
        int bx1 = Math.min(src.getWidth(), (int) Math.ceil((sr - ox) / s)), by1 = Math.min(src.getHeight(), (int) Math.ceil((sb - oy) / s));
        if (bx1 - bx0 < 2 || by1 - by0 < 2) return;
        Bitmap crop = Bitmap.createBitmap(src, bx0, by0, bx1 - bx0, by1 - by0);
        float kx = 1.95f, ky = 1.95f, tx = (float) Math.tanh(kx), ty = (float) Math.tanh(ky);
        float ex = hw + mx0, ey = hh + mx0;
        int k = 0;
        for (int j = 0; j <= MESH; j++) {
            float sy = oy + (by0 + (by1 - by0) * j / (float) MESH) * s;
            float ny = (sy - cy) / ey;
            float dyv = cy + (float) Math.tanh(ky * ny) / ty * hh;
            for (int i = 0; i <= MESH; i++) {
                float sx = ox + (bx0 + (bx1 - bx0) * i / (float) MESH) * s;
                float nx = (sx - cx) / ex;
                verts[k++] = cx + (float) Math.tanh(kx * nx) / tx * hw;
                verts[k++] = dyv;
            }
        }
        c.drawBitmapMesh(crop, MESH, MESH, verts, 0, null, 0, bp);
        if (crop != src) crop.recycle();
    }

    /**
     * Vidrio líquido calculado píxel a píxel (como el material de Apple): forma con distancia al borde,
     * lente con grosor (el fondo se aumenta y en el canto se dobla con fuerza), separación de colores en el borde,
     * brillo especular según la normal (luz arriba-izquierda y contraluz abajo-derecha) y borde suavizado.
     */
    private static void liquid(Canvas c, Bitmap src, RectF r, float rad, float W, float H, boolean frost) {
        if (src == null) return;
        int pw = (int) Math.ceil(r.width()), ph = (int) Math.ceil(r.height());
        if (pw < 4 || ph < 4) return;
        float s = Math.max(W / src.getWidth(), H / src.getHeight());
        float ox = (W - src.getWidth() * s) / 2f, oy = (H - src.getHeight() * s) / 2f;
        float hx = r.width() / 2f, hy = r.height() / 2f, cx = r.centerX(), cy = r.centerY();
        float rr = Math.min(rad, Math.min(hx, hy));
        float T = Math.min(hx, hy) * (frost ? 0.5f : 0.62f);           // grosor del canto
        T = Math.min(T, Math.max(10, W * 0.07f));
        float zoom = frost ? 0.96f : 0.9f;                               // aumento del centro
        float push = T * (frost ? 0.9f : 1.35f);                         // cuánto se dobla en el borde
        // región del fondo que hace falta (en píxeles del mapa de bits)
        float margin = push * 1.2f + 4;
        int bx0 = Math.max(0, (int) ((r.left - margin - ox) / s)), by0 = Math.max(0, (int) ((r.top - margin - oy) / s));
        int bx1 = Math.min(src.getWidth(), (int) Math.ceil((r.right + margin - ox) / s) + 1);
        int by1 = Math.min(src.getHeight(), (int) Math.ceil((r.bottom + margin - oy) / s) + 1);
        int bw = bx1 - bx0, bh = by1 - by0;
        if (bw < 2 || bh < 2) return;
        int[] sp = new int[bw * bh];
        src.getPixels(sp, 0, bw, bx0, by0, bw, bh);
        int[] out = new int[pw * ph];
        float lx = -0.62f, ly = -0.78f; // luz desde arriba a la izquierda
        for (int y = 0; y < ph; y++) {
            float py = r.top + y + 0.5f - cy;
            for (int x = 0; x < pw; x++) {
                float px = r.left + x + 0.5f - cx;
                float ax = Math.abs(px), ay = Math.abs(py);
                float qx = ax - (hx - rr), qy = ay - (hy - rr);
                float ex = Math.max(qx, 0), ey = Math.max(qy, 0);
                float outside = (float) Math.sqrt(ex * ex + ey * ey);
                float dist = outside + Math.min(Math.max(qx, qy), 0) - rr; // < 0 dentro
                if (dist > 1f) continue;
                float alpha = Math.min(1f, Math.max(0f, 0.5f - dist));
                // normal hacia afuera
                float nx, ny;
                if (qx > 0 && qy > 0) {
                    float l = Math.max(1e-3f, outside);
                    nx = ex / l;
                    ny = ey / l;
                } else if (qx > qy) {
                    nx = 1;
                    ny = 0;
                } else {
                    nx = 0;
                    ny = 1;
                }
                if (px < 0) nx = -nx;
                if (py < 0) ny = -ny;
                float depth = -dist, t = depth >= T ? 0f : 1f - depth / T; // 0 adentro, 1 en el borde
                // perfil de lente redondeado: casi plano adentro y muy inclinado en el canto
                float bend = t * t * (1.6f - 0.6f * t);
                float dsp = push * bend;
                float sxp = cx + px * zoom + nx * dsp, syp = cy + py * zoom + ny * dsp;
                int col;
                if (t > 0.05f && !frost) {
                    // separación de colores en el canto
                    float ca = dsp * 0.09f;
                    int rC = sample(sp, bw, bh, (sxp + nx * ca - ox) / s - bx0, (syp + ny * ca - oy) / s - by0);
                    int gC = sample(sp, bw, bh, (sxp - ox) / s - bx0, (syp - oy) / s - by0);
                    int bC = sample(sp, bw, bh, (sxp - nx * ca - ox) / s - bx0, (syp - ny * ca - oy) / s - by0);
                    col = (rC & 0xFF0000) | (gC & 0x00FF00) | (bC & 0x0000FF);
                } else col = sample(sp, bw, bh, (sxp - ox) / s - bx0, (syp - oy) / s - by0);
                int cr = (col >> 16) & 255, cg = (col >> 8) & 255, cb = col & 255;
                // brillo especular en el canto (luz y contraluz)
                float ndl = nx * lx + ny * ly;
                float spec = (float) Math.pow(Math.max(0f, ndl), 6) * t * t * 1.15f + (float) Math.pow(Math.max(0f, -ndl), 8) * t * t * 0.55f;
                // banda interior apenas oscura (grosor del vidrio) y un poco de luz general
                float shade = 1f - (darkInk ? 0.035f : 0.09f) * (float) Math.sin(Math.PI * Math.min(1f, t * 1.15f)) * (t < 0.95f ? 1 : 0);
                float lift = frost ? 0.1f : 0.035f;
                cr = (int) Math.min(255, cr * shade + (255 - cr * shade) * Math.min(1f, spec + lift));
                cg = (int) Math.min(255, cg * shade + (255 - cg * shade) * Math.min(1f, spec + lift));
                cb = (int) Math.min(255, cb * shade + (255 - cb * shade) * Math.min(1f, spec + lift));
                int a = (int) (alpha * 255);
                out[y * pw + x] = (a << 24) | (cr << 16) | (cg << 8) | cb;
            }
        }
        Bitmap ob = Bitmap.createBitmap(out, pw, ph, Bitmap.Config.ARGB_8888);
        c.drawBitmap(ob, r.left, r.top, bp);
        ob.recycle();
    }

    private static int sample(int[] sp, int bw, int bh, float fx, float fy) {
        fx = Math.max(0, Math.min(bw - 1.001f, fx));
        fy = Math.max(0, Math.min(bh - 1.001f, fy));
        int x0 = (int) fx, y0 = (int) fy;
        float ax = fx - x0, ay = fy - y0;
        int i = y0 * bw + x0;
        int c00 = sp[i], c10 = sp[Math.min(i + 1, sp.length - 1)], c01 = sp[Math.min(i + bw, sp.length - 1)], c11 = sp[Math.min(i + bw + 1, sp.length - 1)];
        int r = (int) lerp2((c00 >> 16) & 255, (c10 >> 16) & 255, (c01 >> 16) & 255, (c11 >> 16) & 255, ax, ay);
        int g = (int) lerp2((c00 >> 8) & 255, (c10 >> 8) & 255, (c01 >> 8) & 255, (c11 >> 8) & 255, ax, ay);
        int b = (int) lerp2(c00 & 255, c10 & 255, c01 & 255, c11 & 255, ax, ay);
        return (r << 16) | (g << 8) | b;
    }

    private static float lerp2(int a, int b, int c, int d, float x, float y) {
        float t = a + (b - a) * x, u = c + (d - c) * x;
        return t + (u - t) * y;
    }

    /** Panel de vidrio líquido: transparente (iOS), esmerilado o desenfocado (One UI). */
    static void panel(Canvas c, RectF r, float rad, int tint, int mode, Bitmap bl, float W, float H, float d) {
        // sombra muy suave
        p.setShader(null);
        p.setColor(darkInk ? 0x0F000000 : mode == 0 ? 0x1F000000 : 0x2B000000);
        p.setMaskFilter(new BlurMaskFilter(Math.max(2, d * 16), BlurMaskFilter.Blur.NORMAL));
        rf.set(r.left + d * 3, r.top + d * 10, r.right - d * 3, r.bottom + d * 10);
        c.drawRoundRect(rf, rad, rad, p);
        p.setMaskFilter(null);
        liquid(c, mode == 0 && sharp != null ? sharp : bl, r, rad, W, H, mode != 0);
        c.save();
        path.reset();
        path.addRoundRect(r, rad, rad, Path.Direction.CW);
        c.clipPath(path);
        if (mode == 1) {
            p.setColor(0x26FFFFFF);
            c.drawRect(r, p);
        } else if (mode == 2) {
            p.setColor(0x1FFFF1E6);
            c.drawRect(r, p);
        }
        if (tint > 0) {
            int tc = TINTS[tint];
            p.setColor(tint == 6 ? 0x6614161C : ((mode == 0 ? 0x29 : 0x3D) << 24) | (tc & 0xFFFFFF));
            c.drawRect(r, p);
        }
        c.restore();
        // filo especular fino: brillante arriba-izquierda, tenue a los lados, contraluz abajo-derecha
        st.setStyle(Paint.Style.STROKE);
        st.setMaskFilter(null);
        st.setStrokeWidth(Math.max(1f, d * 1.1f));
        st.setShader(new LinearGradient(r.left, r.top, r.right, r.bottom, new int[]{0xFFFFFFFF, 0x66FFFFFF, 0x0DFFFFFF, 0x33FFFFFF, 0xCCFFFFFF},
                new float[]{0, 0.2f, 0.5f, 0.8f, 1}, Shader.TileMode.CLAMP));
        rf.set(r);
        rf.inset(st.getStrokeWidth() / 2f, st.getStrokeWidth() / 2f);
        c.drawRoundRect(rf, rad, rad, st);
        st.setShader(null);
    }

    /** Ícono de la app en metal plateado con sombra (como los íconos de cristal de la referencia). */
    static void silver(HomeStylesView v, Canvas c, int slot, float cx, float cy, float size) {
        HomeStylesView.Slot sl = v.slot(slot);
        if (sl == null || !sl.ok) {
            p.setShader(null);
            p.setColor(0x66FFFFFF);
            c.drawCircle(cx, cy, size * 0.08f, p);
            return;
        }
        int S = Math.max(8, (int) (size * 1.5f));
        Bitmap g = Bitmap.createBitmap(S, S, Bitmap.Config.ARGB_8888);
        Canvas gc = new Canvas(g);
        v.glyphIcon(gc, slot, S / 2f, S / 2f, size, 0xFFFFFFFF);
        Paint sp = new Paint(Paint.FILTER_BITMAP_FLAG);
        sp.setColorFilter(new PorterDuffColorFilter(0x5A1C1830, PorterDuff.Mode.SRC_IN));
        sp.setMaskFilter(new BlurMaskFilter(Math.max(1, size * 0.05f), BlurMaskFilter.Blur.NORMAL));
        c.drawBitmap(g, cx - S / 2f, cy - S / 2f + size * 0.05f, sp);
        Paint gp = new Paint();
        gp.setShader(new LinearGradient(0, S * 0.15f, 0, S * 0.85f, new int[]{0xFFFFFFFF, 0xFFEDEEF3, 0xFFB8BBC8, 0xFFE9EAF0, 0xFFFFFFFF},
                new float[]{0, 0.42f, 0.55f, 0.8f, 1}, Shader.TileMode.CLAMP));
        gp.setXfermode(new PorterDuffXfermode(PorterDuff.Mode.SRC_IN));
        gc.drawRect(0, 0, S, S, gp);
        c.drawBitmap(g, cx - S / 2f, cy - S / 2f, bp);
        g.recycle();
    }

    private static void badge(HomeStylesView v, Canvas c, int slot, float right, float top, float size) {
        HomeStylesView.Slot sl = v.slot(slot);
        if (sl == null || !sl.ok || sl.badge <= 0) return;
        float br = size * 0.16f, bx = right - br * 0.35f, by = top + br * 0.35f;
        p.setShader(null);
        p.setColor(0x33000000);
        c.drawCircle(bx, by + br * 0.1f, br * 1.05f, p);
        p.setColor(0xF5FFFFFF);
        c.drawCircle(bx, by, br, p);
        String bs = sl.badge > 99 ? "99+" : String.valueOf(sl.badge);
        text(c, bs, bx, by + br * 0.36f, br * (bs.length() > 2 ? 0.75f : 1.05f), Fx.f("inter_700"), 0xFF2A2A30, Paint.Align.CENTER, 0, br * 1.8f);
    }

    // ───────── tipografía ─────────
    static void text(Canvas c, String s, float x, float y, float px, Typeface tf, int col, Paint.Align al, float sp, float maxW) {
        if (s == null) return;
        tp.setShader(null);
        tp.setMaskFilter(null);
        tp.setStyle(Paint.Style.FILL);
        tp.setTypeface(tf);
        tp.setTextSize(px);
        tp.setLetterSpacing(sp);
        tp.setTextAlign(al);
        boolean whitish = (col & 0xFFFFFF) > 0xD0D0D0;
        if (darkInk && whitish) col = (col & 0xFF000000) | 0x1C1C1E;
        tp.setColor(col);
        if (!darkInk && clearMode && (col >>> 24) > 0x80 && (col & 0xFFFFFF) > 0x888888) tp.setShadowLayer(Math.max(2f, px * 0.08f), 0, px * 0.03f, 0x73000000);
        else tp.clearShadowLayer();
        float w = tp.measureText(s);
        if (maxW > 0 && w > maxW) {
            tp.setTextSize(px * Math.max(0.6f, maxW / w));
            if (tp.measureText(s) > maxW) s = android.text.TextUtils.ellipsize(s, new android.text.TextPaint(tp), maxW, android.text.TextUtils.TruncateAt.END).toString();
        }
        c.drawText(s, x, y, tp);
        tp.clearShadowLayer();
    }

    private static void glowNum(Canvas c, String s, float x, float y, float px, Typeface tf) {
        glowNum(c, s, x, y, px, tf, Paint.Align.CENTER);
    }

    private static void glowNum(Canvas c, String s, float x, float y, float px, Typeface tf, Paint.Align al) {
        tp.setTypeface(tf);
        tp.setTextSize(px);
        tp.setTextAlign(al);
        tp.setLetterSpacing(-0.02f);
        tp.setStyle(Paint.Style.FILL);
        if (darkInk) {
            tp.clearShadowLayer();
            tp.setShader(new LinearGradient(0, y - px * 0.75f, 0, y, 0xFF2C2C30, 0xFF111114, Shader.TileMode.CLAMP));
        } else {
            tp.setShadowLayer(px * 0.08f, 0, 0, 0x99FFFFFF);
            tp.setShader(new LinearGradient(0, y - px * 0.75f, 0, y, 0xFFFFFFFF, 0xFFD5D7E2, Shader.TileMode.CLAMP));
        }
        c.drawText(s, x, y, tp);
        tp.clearShadowLayer();
        tp.setShader(null);
    }

    /** Frase gótica en cromo, en arco suave. */
    static void chrome(Canvas c, String s, RectF box, Typeface tf, float d) {
        tp.setTypeface(tf);
        tp.setLetterSpacing(0);
        tp.setTextAlign(Paint.Align.LEFT);
        float sz = box.height() * 0.6f;
        tp.setTextSize(sz);
        float w = tp.measureText(s);
        if (w > box.width() * 0.88f) {
            sz *= box.width() * 0.88f / w;
            tp.setTextSize(sz);
            w = tp.measureText(s);
        }
        float base = box.top + box.height() * 0.6f + sz * 0.12f;
        float half = w / 2f + sz * 0.15f, sag = sz * 0.2f;
        float R = (half * half + sag * sag) / (2 * sag), cx = box.centerX(), cy = base - sag + R;
        double a0 = Math.toDegrees(Math.atan2(base - cy, -half)), a1 = Math.toDegrees(Math.atan2(base - cy, half));
        Path arc = new Path();
        arc.addArc(new RectF(cx - R, cy - R, cx + R, cy + R), (float) a0, (float) (a1 - a0));
        float arcLen = (float) (R * Math.toRadians(a1 - a0));
        float h0 = (arcLen - w) / 2f;
        // brillo detrás
        tp.setStyle(Paint.Style.FILL);
        tp.setShader(null);
        tp.setColor(0x73FFFFFF);
        tp.setMaskFilter(new BlurMaskFilter(sz * 0.1f, BlurMaskFilter.Blur.NORMAL));
        c.drawTextOnPath(s, arc, h0, 0, tp);
        tp.setMaskFilter(null);
        // bisel oscuro
        Path dn = new Path(arc);
        dn.offset(0, sz * 0.035f);
        tp.setColor(0xA0302C40);
        c.drawTextOnPath(s, dn, h0, 0, tp);
        // cromo
        float t0 = base - sag - sz * 0.8f, t1 = base + sz * 0.12f;
        tp.setShader(new LinearGradient(0, t0, 0, t1, new int[]{0xFFFFFFFF, 0xFFA3A6B6, 0xFFFFFFFF, 0xFF6F7286, 0xFFDDE0EA, 0xFFFFFFFF},
                new float[]{0, 0.34f, 0.5f, 0.66f, 0.86f, 1}, Shader.TileMode.CLAMP));
        c.drawTextOnPath(s, arc, h0, 0, tp);
        tp.setShader(null);
        tp.setStyle(Paint.Style.STROKE);
        tp.setStrokeWidth(Math.max(1, sz * 0.012f));
        tp.setColor(0xCCFFFFFF);
        c.drawTextOnPath(s, arc, h0, 0, tp);
        tp.setStyle(Paint.Style.FILL);
    }

    /** Palabra gótica translúcida con brillo de color (flota sin panel). */
    static void glowWord(Canvas c, String s, RectF box, Typeface tf, int tint, float d) {
        tp.setTypeface(tf);
        tp.setLetterSpacing(0);
        tp.setTextAlign(Paint.Align.CENTER);
        float sz = box.height() * 0.7f;
        tp.setTextSize(sz);
        float w = tp.measureText(s);
        if (w > box.width() * 0.92f) {
            sz *= box.width() * 0.92f / w;
            tp.setTextSize(sz);
        }
        float y = box.top + box.height() * 0.62f;
        int light = blend(tint, 0xFFFFFFFF, 0.6f), deep = blend(tint, 0xFF2A2440, 0.35f);
        tp.setStyle(Paint.Style.FILL);
        tp.setShader(null);
        tp.setColor((0xB3 << 24) | (tint & 0xFFFFFF));
        tp.setMaskFilter(new BlurMaskFilter(sz * 0.16f, BlurMaskFilter.Blur.NORMAL));
        c.drawText(s, box.centerX(), y, tp);
        tp.setMaskFilter(null);
        tp.setShader(new LinearGradient(0, y - sz * 0.8f, 0, y + sz * 0.1f, new int[]{(0xE6 << 24) | (light & 0xFFFFFF), (0xCC << 24) | (deep & 0xFFFFFF), (0xE6 << 24) | (light & 0xFFFFFF)},
                new float[]{0, 0.6f, 1}, Shader.TileMode.CLAMP));
        c.drawText(s, box.centerX(), y, tp);
        tp.setShader(null);
        tp.setStyle(Paint.Style.STROKE);
        tp.setStrokeWidth(Math.max(1, sz * 0.012f));
        tp.setColor(0xB3FFFFFF);
        c.drawText(s, box.centerX(), y, tp);
        tp.setStyle(Paint.Style.FILL);
    }

    private static int blend(int a, int b, float t) {
        int ar = (a >> 16) & 255, ag = (a >> 8) & 255, ab = a & 255, br = (b >> 16) & 255, bg = (b >> 8) & 255, bb = b & 255;
        return 0xFF000000 | (Math.round(ar + (br - ar) * t) << 16) | (Math.round(ag + (bg - ag) * t) << 8) | Math.round(ab + (bb - ab) * t);
    }

    /** Esfera del reloj: marcas hasta el borde del cuadrado redondeado y 12 · 3 · 6 · 9. */
    private static void clockFace(Canvas c, RectF r, Typeface tf, float d) {
        float cx = r.centerX(), cy = r.centerY(), R = Math.min(r.width(), r.height()) * 0.44f;
        st.setShader(null);
        st.setStyle(Paint.Style.STROKE);
        st.setStrokeCap(Paint.Cap.ROUND);
        for (int k = 0; k < 60; k++) {
            double a = Math.toRadians(k * 6);
            float sx = (float) Math.sin(a), sy = (float) -Math.cos(a);
            float mm = Math.max(Math.abs(sx), Math.abs(sy));
            float o = Math.min(R / mm * 0.97f, R * 1.1f);
            boolean hr = k % 5 == 0;
            float in = o - (hr ? R * 0.17f : R * 0.08f);
            st.setColor(darkInk ? (hr ? 0xFF1C1C1E : 0x991C1C1E) : (hr ? 0xFFFFFFFF : 0x99FFFFFF));
            st.setStrokeWidth(hr ? R * 0.028f : R * 0.012f);
            c.drawLine(cx + sx * in, cy + sy * in, cx + sx * o, cy + sy * o, st);
        }
        String[] nn = {"12", "3", "6", "9"};
        for (int k = 0; k < 4; k++) {
            double a = Math.toRadians(k * 90);
            float rr0 = R * 0.62f;
            text(c, nn[k], cx + (float) Math.sin(a) * rr0, cy - (float) Math.cos(a) * rr0 + R * 0.12f, R * 0.32f, tf, 0xFFFFFFFF, Paint.Align.CENTER, 0, 0);
        }
    }

    // ───────── dado de cristal 3D ─────────
    private static final int[][] PIPS = {{}, {4}, {0, 8}, {0, 4, 8}, {0, 2, 6, 8}, {0, 2, 4, 6, 8}, {0, 2, 3, 5, 6, 8}};

    static void dice(Canvas c, RectF box, int seed, float d) {
        Random rn = new Random(seed);
        double yaw = Math.toRadians(28 + rn.nextInt(34)), pitch = Math.toRadians(22 + rn.nextInt(18)), roll = Math.toRadians(-18 + rn.nextInt(36));
        float s = Math.min(box.width(), box.height()) * 0.26f, cx = box.centerX(), cy = box.centerY() - s * 0.05f;
        // caras: normal y valores (opuestas suman 7), con giro aleatorio de los valores
        int[] vals = {1, 6, 2, 5, 3, 4};
        int sh = rn.nextInt(3);
        for (int i = 0; i < sh; i++) {
            int a0 = vals[0], a1 = vals[1];
            vals[0] = vals[2];
            vals[1] = vals[3];
            vals[2] = vals[4];
            vals[3] = vals[5];
            vals[4] = a0;
            vals[5] = a1;
        }
        float[][] N = {{0, 0, 1}, {0, 0, -1}, {0, 1, 0}, {0, -1, 0}, {1, 0, 0}, {-1, 0, 0}};
        // sombra
        p.setShader(null);
        p.setColor(0x40000000);
        p.setMaskFilter(new BlurMaskFilter(s * 0.25f, BlurMaskFilter.Blur.NORMAL));
        rf.set(cx - s * 1.2f, cy + s * 1.3f, cx + s * 1.2f, cy + s * 1.62f);
        c.drawOval(rf, p);
        p.setMaskFilter(null);
        List<float[]> faces = new ArrayList<>();
        for (int f = 0; f < 6; f++) {
            float[] n = rot(N[f], yaw, pitch, roll);
            if (n[2] <= 0.02f) continue;
            // ejes de la cara
            float[] a = pick(N[f]);
            float[] u = rot(a, yaw, pitch, roll), wv = rot(cross(N[f], a), yaw, pitch, roll);
            faces.add(new float[]{f, n[0], n[1], n[2], u[0], u[1], wv[0], wv[1], vals[f]});
        }
        for (float[] fc : faces) {
            float nx = fc[1], ny = fc[2], nz = fc[3];
            float ox = cx + nx * s, oy = cy - ny * s;
            float ux = fc[4] * s, uy = -fc[5] * s, vx = fc[6] * s, vy = -fc[7] * s;
            float[] q = {ox - ux - vx, oy - uy - vy, ox + ux - vx, oy + uy - vy, ox + ux + vx, oy + uy + vy, ox - ux + vx, oy - uy + vy};
            path.reset();
            path.moveTo(q[0], q[1]);
            path.lineTo(q[2], q[3]);
            path.lineTo(q[4], q[5]);
            path.lineTo(q[6], q[7]);
            path.close();
            float light = 0.35f + 0.65f * Math.max(0, nx * -0.4f + ny * 0.7f + nz * 0.6f);
            p.setPathEffect(new CornerPathEffect(s * 0.22f));
            p.setShader(new LinearGradient(q[0], q[1], q[4], q[5], Color.argb((int) (70 + 130 * light), 255, 255, 255),
                    Color.argb((int) (30 + 60 * light), 232, 234, 244), Shader.TileMode.CLAMP));
            c.drawPath(path, p);
            p.setShader(null);
            // brillo interno en el canto
            st.setShader(null);
            st.setStyle(Paint.Style.STROKE);
            st.setPathEffect(new CornerPathEffect(s * 0.22f));
            st.setStrokeWidth(s * 0.09f);
            st.setColor(Color.argb((int) (60 * light), 255, 255, 255));
            st.setMaskFilter(new BlurMaskFilter(s * 0.05f, BlurMaskFilter.Blur.NORMAL));
            c.drawPath(path, st);
            st.setMaskFilter(null);
            st.setStrokeWidth(s * 0.045f);
            st.setColor(Color.argb((int) (150 + 100 * light), 255, 255, 255));
            c.drawPath(path, st);
            st.setPathEffect(null);
            p.setPathEffect(null);
            // puntos en la cara: cada punto es una elipse sobre el plano de la cara
            float uxv = q[2] - q[0], uyv = q[3] - q[1], vxv = q[6] - q[0], vyv = q[7] - q[1];
            float faceLen = (float) Math.hypot(uxv, uyv);
            int val = (int) fc[8];
            for (int pp : PIPS[val]) {
                float fu = 0.25f + (pp % 3) * 0.25f, fv = 0.25f + (pp / 3) * 0.25f;
                float pcx = q[0] + uxv * fu + vxv * fv, pcy = q[1] + uyv * fu + vyv * fv;
                path.reset();
                for (int t = 0; t <= 28; t++) {
                    double an = Math.PI * 2 * t / 28.0;
                    float ca = (float) Math.cos(an) * 0.085f, sa = (float) Math.sin(an) * 0.085f;
                    float ex = pcx + uxv * ca + vxv * sa, ey = pcy + uyv * ca + vyv * sa;
                    if (t == 0) path.moveTo(ex, ey);
                    else path.lineTo(ex, ey);
                }
                path.close();
                float pr0 = faceLen * 0.11f;
                p.setShader(new RadialGradient(pcx - pr0 * 0.3f, pcy - pr0 * 0.35f, pr0, new int[]{0xFFFFFFFF, 0xFFD4D7E2, 0xFF8E93A6},
                        new float[]{0, 0.55f, 1}, Shader.TileMode.CLAMP));
                c.drawPath(path, p);
                p.setShader(null);
                st.setStyle(Paint.Style.STROKE);
                st.setStrokeWidth(Math.max(1f, faceLen * 0.012f));
                st.setColor(0x80404458);
                c.drawPath(path, st);
                p.setColor(0xE6FFFFFF);
                c.drawCircle(pcx - pr0 * 0.28f, pcy - pr0 * 0.32f, pr0 * 0.22f, p);
            }
        }
    }

    private static float[] pick(float[] n) {
        return Math.abs(n[0]) > 0.5f ? new float[]{0, 0, 1} : new float[]{1, 0, 0};
    }

    private static float[] cross(float[] a, float[] b) {
        return new float[]{a[1] * b[2] - a[2] * b[1], a[2] * b[0] - a[0] * b[2], a[0] * b[1] - a[1] * b[0]};
    }

    private static float[] rot(float[] v, double yaw, double pitch, double roll) {
        double x = v[0], y = v[1], z = v[2];
        double x1 = x * Math.cos(yaw) + z * Math.sin(yaw), z1 = -x * Math.sin(yaw) + z * Math.cos(yaw);
        double y2 = y * Math.cos(pitch) - z1 * Math.sin(pitch), z2 = y * Math.sin(pitch) + z1 * Math.cos(pitch);
        double x3 = x1 * Math.cos(roll) - y2 * Math.sin(roll), y3 = x1 * Math.sin(roll) + y2 * Math.cos(roll);
        return new float[]{(float) x3, (float) y3, (float) z2};
    }
}
