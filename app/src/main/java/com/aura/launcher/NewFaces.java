package com.aura.launcher;

import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.BitmapShader;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.SweepGradient;
import android.graphics.Typeface;
import android.os.SystemClock;
import android.text.Layout;
import android.text.StaticLayout;
import android.text.TextPaint;

/**
 * Carátulas de Aura 5, dibujadas a mano (sin fotos): 47 Hogar de cristal, 48 Asistente, 49 Bloques,
 * 50 Ola amarilla. Cada una tiene entrada animada, toques con respuesta y deja caminar a Auri sobre
 * sus tarjetas. Las capas fijas (fondo y vidrio esmerilado) se guardan en un bitmap y solo se rehacen
 * si cambia el tamaño o la foto.
 */
final class NewFaces {
    private NewFaces() {
    }

    static final int A_BASE = 300, A_TASK = 300, A_IDEA = 320, A_TORCH = 330, A_CAMERA = 331, A_ALARM_ADD = 332;

    private static final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private static final Paint bp = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    private static final TextPaint tp = new TextPaint(Paint.ANTI_ALIAS_FLAG);
    private static final Path path = new Path();
    private static final RectF r = new RectF();
    private static final RectF r2 = new RectF();
    private static final Matrix mx = new Matrix();

    // unidad de diseño: el lienzo se piensa en 390 de ancho
    private static float U, OX, W, H, B;

    private static void unit(HomeStylesView v) {
        W = v.W;
        H = v.H;
        B = v.insetB;
        U = Math.min(W / 390f, (H - B) / 860f);
        OX = (W - 390f * U) / 2f;
    }

    private static float x(float v) {
        return OX + v * U;
    }

    private static float y(float v) {
        return v * U;
    }

    private static float s(float v) {
        return v * U;
    }

    /** y medida desde abajo (por encima de la barra de navegación). */
    private static float yb(float v) {
        return H - B - v * U;
    }

    static final String[] QUOTES = {
            "Lo simple, bien hecho, siempre se nota.",
            "Un paso hoy vale más que diez mañana.",
            "Termina lo que empiezas, aunque sea despacio.",
            "Ordena tu día y tu día te ordenará a ti.",
            "Hazlo con calma, pero hazlo.",
            "La constancia le gana al talento que no trabaja.",
            "Cuida los detalles: ahí vive la calidad.",
            "Hoy es buen día para empezar de nuevo."};

    private static int quote(SharedPreferences pr) {
        return Math.abs(pr.getInt("nfQuote", (int) (System.currentTimeMillis() / 86400000L))) % QUOTES.length;
    }

    // ───────── toques propios ─────────

    static void tap(HomeStylesView v, int a) {
        SharedPreferences pr = Hub.prefs(v.getContext());
        if (a >= A_TASK && a < A_TASK + 10) {
            String[] t = tasks(pr);
            int i = a - A_TASK;
            if (i < t.length) {
                t[i] = (t[i].startsWith("1|") ? "0|" : "1|") + t[i].substring(2);
                saveTasks(pr, t);
                taskAnim[i] = SystemClock.uptimeMillis();
            }
        } else if (a == A_TORCH) {
            watchTorch(v);
            if (torchId == null) {
                android.widget.Toast.makeText(v.getContext(), "Este teléfono no tiene linterna", android.widget.Toast.LENGTH_SHORT).show();
            } else {
                boolean want = !torchOn;
                try {
                    android.hardware.camera2.CameraManager cm = (android.hardware.camera2.CameraManager) v.getContext().getSystemService(android.content.Context.CAMERA_SERVICE);
                    cm.setTorchMode(torchId, want);
                    torchOn = want;
                    torchAt = SystemClock.uptimeMillis();
                } catch (Throwable t) {
                    android.widget.Toast.makeText(v.getContext(), "La linterna no está disponible ahora: la cámara está en uso", android.widget.Toast.LENGTH_SHORT).show();
                }
            }
        } else if (a == A_CAMERA) {
            try {
                android.content.Intent in = new android.content.Intent(android.provider.MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA);
                in.addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK);
                v.getContext().startActivity(in);
            } catch (Throwable ignored) {
            }
        } else if (a == A_ALARM_ADD) {
            android.content.Context cx = v.getContext();
            if (cx instanceof MainActivity) ((MainActivity) cx).newAlarm();
            else try {
                cx.startActivity(new android.content.Intent(android.provider.AlarmClock.ACTION_SET_ALARM).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK));
            } catch (Throwable ignored) {
            }
        } else if (a == A_IDEA) {
            pr.edit().putInt("nfQuote", (quote(pr) + 1) % QUOTES.length).apply();
            ideaAt = SystemClock.uptimeMillis();
        }
        v.invalidate();
    }

    static final String DEF_TASKS = "1|Revisar mensajes\n0|Entregar equipos\n0|Comprar repuestos\n0|Salir a caminar";

    static String[] tasks(SharedPreferences pr) {
        String[] t = pr.getString("nfTasks", DEF_TASKS).split("\n");
        java.util.ArrayList<String> out = new java.util.ArrayList<>();
        for (String s : t) if (s.length() >= 2 && (s.startsWith("0|") || s.startsWith("1|"))) out.add(s);
        while (out.size() < 4) out.add("0|");
        return out.subList(0, 4).toArray(new String[0]);
    }

    static void saveTasks(SharedPreferences pr, String[] t) {
        StringBuilder b = new StringBuilder();
        for (int i = 0; i < t.length; i++) {
            if (i > 0) b.append('\n');
            b.append(t[i].replace('\n', ' '));
        }
        pr.edit().putString("nfTasks", b.toString()).apply();
    }

    private static final long[] taskAnim = new long[10];
    private static long ideaAt = -10_000_000L;

    // ───────── utilidades de dibujo ─────────

    private static float text(Canvas c, String s, float x, float y, float size, Typeface tf, int col, Paint.Align al, float maxW) {
        if (s == null) return 0;
        tp.setTypeface(tf);
        tp.setTextSize(size);
        tp.setColor(col);
        tp.setTextAlign(al);
        tp.setLetterSpacing(0);
        float w = tp.measureText(s);
        if (maxW > 0 && w > maxW) {
            tp.setTextSize(size * maxW / w);
            w = maxW;
            if (tp.getTextSize() < size * 0.72f) {
                tp.setTextSize(size * 0.72f);
                CharSequence el = android.text.TextUtils.ellipsize(s, tp, maxW, android.text.TextUtils.TruncateAt.END);
                s = el.toString();
            }
        }
        HomeStylesView.dt(c, s, x, y, tp);
        return w;
    }

    private static float wrap(Canvas c, String s, float x, float y, float w, float size, Typeface tf, int col, int maxLines, float spacing) {
        tp.setTypeface(tf);
        tp.setTextSize(size);
        tp.setColor(col);
        tp.setTextAlign(Paint.Align.LEFT);
        StaticLayout sl = StaticLayout.Builder.obtain(s, 0, s.length(), tp, Math.max(1, (int) w))
                .setAlignment(Layout.Alignment.ALIGN_NORMAL).setLineSpacing(0, spacing)
                .setMaxLines(maxLines).setEllipsize(android.text.TextUtils.TruncateAt.END).build();
        c.save();
        c.translate(x, y);
        sl.draw(c);
        c.restore();
        return sl.getHeight();
    }

    private static int al(int c, float a) {
        return (Math.round((c >>> 24) * Math.max(0, Math.min(1, a))) << 24) | (c & 0xFFFFFF);
    }

    private static float back(float t) {
        // salida con un rebote muy leve
        float s = 1.4f, q = t - 1f;
        return 1f + q * q * ((s + 1f) * q + s);
    }

    /** Pone una pieza en su sitio con la entrada: sube, crece un poco y aparece. */
    private static float ease(float t) {
        t = Math.max(0f, Math.min(1f, t));
        float q = 1f - t;
        return 1f - q * q * q;
    }

    private static int pieceIn(Canvas c, float e, float cx, float cy, float dy) {
        int save = c.save();
        float k = 0.94f + 0.06f * back(Math.min(1f, e));
        c.translate(0, (1f - e) * dy);
        c.scale(k, k, cx, cy);
        return save;
    }

    private static String greeting(int h) {
        return h < 5 ? "Buenas noches," : h < 12 ? "Buenos días," : h < 19 ? "Buenas tardes," : "Buenas noches,";
    }

    private static String firstName(String n) {
        if (n == null || n.trim().isEmpty()) return "";
        String t = n.trim();
        // "DIEGO G" → "Diego G"
        StringBuilder b = new StringBuilder();
        boolean up = true;
        for (int i = 0; i < t.length(); i++) {
            char ch = t.charAt(i);
            b.append(up ? Character.toUpperCase(ch) : Character.toLowerCase(ch));
            up = ch == ' ';
        }
        return b.toString();
    }

    private static void weatherGlyph(Canvas c, int code, float cx, float cy, float sz, int col, boolean night) {
        boolean cloud = code >= 2, rain = code >= 51 && code < 99 && code != 71 && code != 73 && code != 75, storm = code >= 95;
        p.setShader(null);
        p.setStyle(Paint.Style.FILL);
        if (!cloud || code == 2) {
            float sx = cloud ? cx - sz * 0.18f : cx, sy = cloud ? cy - sz * 0.16f : cy;
            if (night) {
                p.setColor(0xFFFFE7A8);
                c.drawCircle(sx, sy, sz * 0.32f, p);
                p.setColor(0xFF000000);
                p.setXfermode(new android.graphics.PorterDuffXfermode(android.graphics.PorterDuff.Mode.DST_OUT));
                c.drawCircle(sx + sz * 0.16f, sy - sz * 0.12f, sz * 0.28f, p);
                p.setXfermode(null);
            } else {
                p.setColor(0xFFFFC23D);
                c.drawCircle(sx, sy, sz * 0.24f, p);
                p.setStyle(Paint.Style.STROKE);
                p.setStrokeWidth(sz * 0.06f);
                p.setStrokeCap(Paint.Cap.ROUND);
                for (int i = 0; i < 8; i++) {
                    double a = Math.PI * i / 4;
                    float c1 = sz * 0.34f, c2 = sz * 0.44f;
                    c.drawLine(sx + (float) Math.cos(a) * c1, sy + (float) Math.sin(a) * c1, sx + (float) Math.cos(a) * c2, sy + (float) Math.sin(a) * c2, p);
                }
                p.setStyle(Paint.Style.FILL);
            }
        }
        if (cloud) {
            p.setColor(col);
            float by = cy + sz * 0.1f;
            c.drawCircle(cx - sz * 0.18f, by, sz * 0.2f, p);
            c.drawCircle(cx + sz * 0.04f, by - sz * 0.1f, sz * 0.26f, p);
            c.drawCircle(cx + sz * 0.26f, by + sz * 0.02f, sz * 0.18f, p);
            r.set(cx - sz * 0.38f, by, cx + sz * 0.44f, by + sz * 0.2f);
            c.drawRoundRect(r, sz * 0.1f, sz * 0.1f, p);
            if (rain || storm) {
                p.setStyle(Paint.Style.STROKE);
                p.setStrokeWidth(sz * 0.06f);
                p.setStrokeCap(Paint.Cap.ROUND);
                p.setColor(storm ? 0xFFFFD43B : 0xFF7FC4FF);
                for (int i = 0; i < 3; i++) {
                    float lx = cx - sz * 0.2f + i * sz * 0.2f;
                    c.drawLine(lx, by + sz * 0.3f, lx - sz * 0.06f, by + sz * 0.44f, p);
                }
                p.setStyle(Paint.Style.FILL);
            }
        }
    }

    private static void bolt(Canvas c, float cx, float cy, float sz, int col) {
        path.reset();
        path.moveTo(cx + sz * 0.08f, cy - sz * 0.5f);
        path.lineTo(cx - sz * 0.3f, cy + sz * 0.08f);
        path.lineTo(cx - sz * 0.02f, cy + sz * 0.08f);
        path.lineTo(cx - sz * 0.1f, cy + sz * 0.5f);
        path.lineTo(cx + sz * 0.3f, cy - sz * 0.1f);
        path.lineTo(cx + sz * 0.02f, cy - sz * 0.1f);
        path.close();
        p.setShader(null);
        p.setStyle(Paint.Style.FILL);
        p.setColor(col);
        c.drawPath(path, p);
    }

    private static void wifiGlyph(Canvas c, float cx, float cy, float sz, int col) {
        p.setShader(null);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeCap(Paint.Cap.ROUND);
        p.setStrokeWidth(sz * 0.11f);
        p.setColor(col);
        for (int i = 1; i <= 2; i++) {
            float rr = sz * 0.22f * i + sz * 0.06f;
            r.set(cx - rr, cy + sz * 0.3f - rr, cx + rr, cy + sz * 0.3f + rr);
            c.drawArc(r, 225, 90, false, p);
        }
        p.setStyle(Paint.Style.FILL);
        c.drawCircle(cx, cy + sz * 0.3f, sz * 0.08f, p);
    }

    private static void btGlyph(Canvas c, float cx, float cy, float sz, int col) {
        p.setShader(null);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeCap(Paint.Cap.ROUND);
        p.setStrokeJoin(Paint.Join.ROUND);
        p.setStrokeWidth(sz * 0.1f);
        p.setColor(col);
        float h = sz * 0.42f, w = sz * 0.22f;
        path.reset();
        path.moveTo(cx - w, cy - h * 0.5f);
        path.lineTo(cx + w, cy + h * 0.5f);
        path.lineTo(cx, cy + h);
        path.lineTo(cx, cy - h);
        path.lineTo(cx + w, cy - h * 0.5f);
        path.lineTo(cx - w, cy + h * 0.5f);
        c.drawPath(path, p);
        p.setStyle(Paint.Style.FILL);
    }

    /** Interruptor pequeño (pista + perilla), animado por la propia carátula. */
    private static void toggle(Canvas c, float cx, float cy, float w, boolean on, int onCol) {
        float h = w * 0.58f;
        r.set(cx - w / 2, cy - h / 2, cx + w / 2, cy + h / 2);
        p.setShader(null);
        p.setStyle(Paint.Style.FILL);
        p.setColor(on ? onCol : 0x33FFFFFF);
        c.drawRoundRect(r, h / 2, h / 2, p);
        p.setColor(0xFFFFFFFF);
        c.drawCircle(on ? r.right - h / 2 : r.left + h / 2, cy, h * 0.4f, p);
    }

    // ───────── vidrio esmerilado: fondo + versión difuminada guardados ─────────

    private static Bitmap glassBg, glassBlur;
    private static String glassKey = "";

    private static void buildGlass(HomeStylesView v, String key, String photo, int warmA, int warmB) {
        if (key.equals(glassKey) && glassBg != null && !glassBg.isRecycled()) return;
        if (glassBg != null) glassBg.recycle();
        if (glassBlur != null) glassBlur.recycle();
        glassBg = glassBlur = null;
        int w = Math.max(1, (int) W), h = Math.max(1, (int) H);
        // a media resolución: es un fondo suave, nadie nota la diferencia y ahorra 3/4 de RAM
        int bw = Math.max(1, w / 2), bh = Math.max(1, h / 2);
        try {
            Bitmap b = Bitmap.createBitmap(bw, bh, Bitmap.Config.ARGB_8888);
            Canvas c = new Canvas(b);
            c.scale(bw / (float) w, bh / (float) h);
            boolean drawn = photo != null && Bg.draw(c, photo, w, h);
            if (!drawn) {
                p.setColor(0xFFFFFFFF);
                p.setShader(new LinearGradient(0, 0, 0, h, warmA, warmB, Shader.TileMode.CLAMP));
                c.drawRect(0, 0, w, h, p);
                // luces desenfocadas tipo bokeh, cálidas
                int[] cols = {0xFFFFB347, 0xFFFF8A3D, 0xFFFFD27A, 0xFFFF9F5A, 0xFFFFC46B, 0xFFE8743B, 0xFFFFE2A8};
                float[][] pos = {{0.12f, 0.18f, 0.32f}, {0.86f, 0.1f, 0.22f}, {0.7f, 0.42f, 0.36f}, {0.2f, 0.62f, 0.26f},
                        {0.92f, 0.74f, 0.3f}, {0.42f, 0.9f, 0.34f}, {0.5f, 0.3f, 0.16f}};
                for (int i = 0; i < pos.length; i++) {
                    float cx = pos[i][0] * w, cy = pos[i][1] * h, rr = pos[i][2] * w;
                    p.setColor(0xFFFFFFFF);
                    p.setShader(new RadialGradient(cx, cy, rr, new int[]{al(cols[i], 0.75f), al(cols[i], 0.28f), 0},
                            new float[]{0f, 0.55f, 1f}, Shader.TileMode.CLAMP));
                    c.drawCircle(cx, cy, rr, p);
                }
                p.setColor(0xFFFFFFFF);
                p.setShader(new LinearGradient(0, 0, 0, h, 0x14000000, 0x66000000, Shader.TileMode.CLAMP));
                c.drawRect(0, 0, w, h, p);
            } else {
                p.setColor(0xFFFFFFFF);
                p.setShader(new LinearGradient(0, 0, 0, h, 0x26000000, 0x73000000, Shader.TileMode.CLAMP));
                c.drawRect(0, 0, w, h, p);
            }
            p.setShader(null);
            glassBg = b;
            // difuminado: se reduce a 1/12, se pasa un desenfoque de caja dos veces y se amplía al dibujar
            int sw = Math.max(4, bw / 6), sh = Math.max(4, bh / 6);
            Bitmap small = Bitmap.createScaledBitmap(b, sw, sh, true);
            boxBlur(small, 3);
            boxBlur(small, 3);
            glassBlur = small;
            glassKey = key;
        } catch (Throwable oom) {
            glassBg = glassBlur = null;
        }
    }

    private static void boxBlur(Bitmap b, int rad) {
        int w = b.getWidth(), h = b.getHeight();
        int[] px = new int[w * h], out = new int[w * h];
        b.getPixels(px, 0, w, 0, 0, w, h);
        for (int pass = 0; pass < 2; pass++) {
            int[] src = pass == 0 ? px : out, dst = pass == 0 ? out : px;
            for (int yy = 0; yy < h; yy++)
                for (int xx = 0; xx < w; xx++) {
                    int a = 0, rr = 0, g = 0, bb = 0, n = 0;
                    for (int k = -rad; k <= rad; k++) {
                        int sx = pass == 0 ? Math.max(0, Math.min(w - 1, xx + k)) : xx;
                        int sy = pass == 0 ? yy : Math.max(0, Math.min(h - 1, yy + k));
                        int c = src[sy * w + sx];
                        a += c >>> 24;
                        rr += (c >> 16) & 255;
                        g += (c >> 8) & 255;
                        bb += c & 255;
                        n++;
                    }
                    dst[yy * w + xx] = ((a / n) << 24) | ((rr / n) << 16) | ((g / n) << 8) | (bb / n);
                }
        }
        b.setPixels(px, 0, w, 0, 0, w, h);
    }

    /** Tarjeta de vidrio: fondo difuminado recortado + tinte + borde de luz arriba. */
    private static void glassCard(Canvas c, RectF box, float rad, int tint, float alpha) {
        int sv = c.save();
        path.reset();
        path.addRoundRect(box, rad, rad, Path.Direction.CW);
        c.clipPath(path);
        if (glassBlur != null) {
            bp.setAlpha(Math.round(255 * alpha));
            r2.set(0, 0, W, H);
            c.drawBitmap(glassBlur, null, r2, bp);
            bp.setAlpha(255);
        }
        p.setColor(0xFFFFFFFF);
        p.setShader(new LinearGradient(box.left, box.top, box.right, box.bottom, al(tint, alpha), al(tint, alpha * 0.55f), Shader.TileMode.CLAMP));
        c.drawRect(box, p);
        p.setShader(null);
        c.restoreToCount(sv);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(Math.max(1f, s(1.1f)));
        p.setColor(0xFFFFFFFF);
        p.setShader(new LinearGradient(box.left, box.top, box.left, box.bottom, al(0x8CFFFFFF, alpha), al(0x14FFFFFF, alpha), Shader.TileMode.CLAMP));
        c.drawRoundRect(box, rad, rad, p);
        p.setShader(null);
        p.setStyle(Paint.Style.FILL);
    }

    /** Sombra suave (capas que se abren y se aclaran), sin filtros caros. */
    private static void shadow(Canvas c, RectF box, float rad, int col, float dy) {
        p.setShader(null);
        int a = col >>> 24, rgb = col & 0xFFFFFF;
        int n = 7;
        for (int i = n; i >= 1; i--) {
            float spread = dy * 0.9f * i / n;
            float k = (n - i + 1) / (float) (n * (n + 1) / 2);
            p.setColor(((int) (a * k) << 24) | rgb);
            r2.set(box.left - spread * 0.4f, box.top + dy * 0.5f - spread * 0.2f, box.right + spread * 0.4f, box.bottom + dy * 0.5f + spread);
            c.drawRoundRect(r2, rad + spread, rad + spread, p);
        }
    }

    private static void art(Canvas c, Bitmap art, RectF box, float rad, int a, int b) {
        int sv = c.save();
        path.reset();
        path.addRoundRect(box, rad, rad, Path.Direction.CW);
        c.clipPath(path);
        if (art != null && !art.isRecycled()) {
            float sc = Math.max(box.width() / art.getWidth(), box.height() / art.getHeight());
            mx.setScale(sc, sc);
            mx.postTranslate(box.centerX() - art.getWidth() * sc / 2f, box.centerY() - art.getHeight() * sc / 2f);
            c.drawBitmap(art, mx, bp);
        } else {
            p.setColor(0xFFFFFFFF);
            p.setShader(new LinearGradient(box.left, box.top, box.right, box.bottom, a, b, Shader.TileMode.CLAMP));
            c.drawRect(box, p);
            p.setShader(null);
        }
        c.restoreToCount(sv);
    }

    // ═════════ 47 · Hogar de cristal ═════════

    static void home(HomeStylesView v, Canvas c) {
        unit(v);
        watchTorch(v);
        HomeStylesView.Data dt = v.data;
        String photo = Bg.hasUser("s47") ? Bg.userFile("s47").getAbsolutePath() : null;
        String key = "47b|" + (int) W + "x" + (int) H + "|" + (photo != null ? new java.io.File(photo).lastModified() : 0);
        buildGlass(v, key, photo, 0xFF6B4026, 0xFF24150D);
        if (glassBg != null) {
            r.set(0, 0, W, H);
            c.drawBitmap(glassBg, null, r, bp);
        } else c.drawColor(0xFF2A190F);
        Typeface q5 = Fx.f("quicksand_500"), q6 = Fx.f("quicksand_600"), q7 = Fx.f("quicksand_700");
        Typeface pp4 = Fx.f("poppins_400"), pp5 = Fx.f("poppins_500"), pp6 = Fx.f("poppins_600");
        final int orange = 0xFFF26B2A, wht = 0xFFFFFFFF, soft = 0xB3FFFFFF, dark = 0xFF2B1D16;
        long now = SystemClock.uptimeMillis();

        // ── cabecera: menú, campana y avatar ──
        float e0 = v.enter(0, 620);
        int sv = pieceIn(c, e0, x(195), y(78), s(16));
        r.set(x(22), y(58), x(62), y(98));
        glassCard(c, r, s(20), wht, 0.22f * e0);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(s(1.8f));
        p.setStrokeCap(Paint.Cap.ROUND);
        p.setColor(al(wht, e0));
        c.drawLine(x(34), y(74), x(50), y(74), p);
        c.drawLine(x(34), y(82), x(45), y(82), p);
        p.setStyle(Paint.Style.FILL);
        v.reg(r.left, r.top, r.right, r.bottom, HomeStylesView.A_SETTINGS);
        // campana
        bell(c, x(306), y(78), s(15), al(soft, e0), dt.notifs > 0 ? al(orange, e0) : 0);
        v.reg(x(288), y(58), x(322), y(98), HomeStylesView.A_FEED);
        // avatar con inicial
        String nm = firstName(dt.name);
        p.setColor(0xFFFFFFFF);
        p.setShader(new LinearGradient(x(328), y(58), x(368), y(98), al(0xFFFFB36B, e0), al(0xFFB5532A, e0), Shader.TileMode.CLAMP));
        c.drawCircle(x(348), y(78), s(20), p);
        p.setShader(null);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(s(1.5f));
        p.setColor(al(0x99FFFFFF, e0));
        c.drawCircle(x(348), y(78), s(20), p);
        p.setStyle(Paint.Style.FILL);
        text(c, nm.isEmpty() ? "A" : nm.substring(0, 1), x(348), y(85), s(17), q7, al(wht, e0), Paint.Align.CENTER, 0);
        v.reg(x(326), y(56), x(370), y(100), HomeStylesView.A_NAME);
        c.restoreToCount(sv);

        // ── saludo fino ──
        float e1 = v.enter(70, 680);
        sv = pieceIn(c, e1, x(120), y(150), s(22));
        String first = nm.isEmpty() ? "" : nm.split(" ")[0];
        text(c, first.isEmpty() ? "Hola" : "Hola, " + first, x(24), y(160), s(34), q5, al(wht, e1), Paint.Align.LEFT, s(290));
        text(c, "Bienvenido a casa", x(25), y(184), s(12.5f), pp4, al(soft, e1), Paint.Align.LEFT, s(240));
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(s(1.7f));
        p.setStrokeCap(Paint.Cap.ROUND);
        p.setColor(al(soft, e1));
        c.drawCircle(x(345), y(150), s(7), p);
        c.drawLine(x(350), y(155), x(355), y(160), p);
        p.setStyle(Paint.Style.FILL);
        v.reg(x(325), y(130), x(370), y(172), HomeStylesView.A_SEARCH);
        v.reg(x(20), y(126), x(300), y(192), HomeStylesView.A_NAME);
        c.restoreToCount(sv);

        // ── chips ──
        float e2 = v.enter(130, 680);
        float cy = y(232);
        r.set(x(22), cy - s(20), x(62), cy + s(20));
        glassCard(c, r, s(20), wht, 0.2f * e2);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(s(1.8f));
        p.setColor(al(wht, e2));
        c.drawLine(x(35), cy, x(49), cy, p);
        c.drawLine(x(42), cy - s(7), x(42), cy + s(7), p);
        p.setStyle(Paint.Style.FILL);
        v.reg(r.left, r.top, r.right, r.bottom, HomeStylesView.A_APPS);
        String[] chip = {"Hoy " + dt.day + " " + dt.monthShort, "Música", "Clima"};
        int[] cAct = {HomeStylesView.A_CAL, HomeStylesView.A_MUSIC, HomeStylesView.A_WEATHER};
        float cx0 = x(72);
        for (int i = 0; i < chip.length; i++) {
            float ei = Math.max(0f, Math.min(1f, e2 * 1.4f - i * 0.1f));
            tp.setTypeface(pp5);
            tp.setTextSize(s(12));
            float cw = tp.measureText(chip[i]) + s(36);
            if (cx0 + cw > x(368)) break;
            r.set(cx0, cy - s(20), cx0 + cw, cy + s(20));
            if (i == 0) {
                p.setColor(al(0xFFFDF7F2, ei));
                c.drawRoundRect(r, s(20), s(20), p);
            } else glassCard(c, r, s(20), wht, 0.12f * ei);
            text(c, chip[i], r.centerX(), cy + s(4.5f), s(12), pp5, al(i == 0 ? dark : wht, ei), Paint.Align.CENTER, 0);
            v.reg(r.left, r.top, r.right, r.bottom, cAct[i]);
            cx0 = r.right + s(8);
        }

        // ── música ──
        float e3 = v.enter(200, 720);
        RectF mc = new RectF(x(22), y(270), x(368), y(372));
        sv = pieceIn(c, e3, mc.centerX(), mc.centerY(), s(30));
        glassCard(c, mc, s(26), wht, 0.18f * e3);
        RectF ar = new RectF(mc.left + s(10), mc.top + s(10), mc.left + s(10) + s(98), mc.bottom - s(10));
        art(c, dt.art, ar, s(18), 0xFF3B6E86, 0xFFC27B47);
        float tx0 = ar.right + s(16), tr = mc.right - s(16);
        boolean has = dt.title != null && !dt.title.isEmpty();
        text(c, has ? dt.title : "Sin música", tx0, mc.top + s(30), s(13.5f), pp6, al(wht, e3), Paint.Align.LEFT, tr - tx0 - s(24));
        text(c, has && dt.artist != null ? dt.artist : "Toca para abrir", tx0, mc.top + s(46), s(10), pp4, al(0x8CFFFFFF, e3), Paint.Align.LEFT, tr - tx0);
        // botón redondo de la app de música
        p.setColor(al(0x33FFFFFF, e3));
        c.drawCircle(tr - s(4), mc.top + s(24), s(9), p);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(s(1.5f));
        p.setStrokeCap(Paint.Cap.ROUND);
        p.setColor(al(wht, e3));
        float ox = tr - s(4), oy = mc.top + s(24);
        c.drawLine(ox - s(3), oy + s(3), ox + s(3), oy - s(3), p);
        c.drawLine(ox - s(1), oy - s(3), ox + s(3), oy - s(3), p);
        c.drawLine(ox + s(3), oy - s(3), ox + s(3), oy + s(1), p);
        p.setStyle(Paint.Style.FILL);
        float pr0 = Math.max(0f, v.musicProgress());
        float py = mc.top + s(60);
        p.setColor(al(0x33FFFFFF, e3));
        r.set(tx0, py, tr - s(26), py + s(2.4f));
        c.drawRoundRect(r, s(1.2f), s(1.2f), p);
        p.setColor(al(wht, e3));
        r.right = r.left + (tr - s(26) - tx0) * pr0;
        c.drawRoundRect(r, s(1.2f), s(1.2f), p);
        c.drawCircle(r.right, py + s(1.2f), s(3.4f), p);
        text(c, fmtTime(dt.dur), tr, py + s(4), s(8.5f), pp4, al(soft, e3), Paint.Align.RIGHT, 0);
        float by = mc.bottom - s(20);
        float span = tr - tx0, bx = tx0 + span * 0.5f;
        v.mediaGlyph(c, 0, bx - span * 0.27f, by, s(8), al(soft, e3));
        v.mediaGlyph(c, dt.playing ? 2 : 1, bx, by, s(11), al(wht, e3));
        v.mediaGlyph(c, 3, bx + span * 0.27f, by, s(8), al(soft, e3));
        v.reg(bx - span * 0.4f, by - s(18), bx - span * 0.14f, by + s(18), HomeStylesView.A_PREV);
        v.reg(bx - span * 0.13f, by - s(20), bx + span * 0.13f, by + s(20), HomeStylesView.A_PLAY);
        v.reg(bx + span * 0.14f, by - s(18), bx + span * 0.4f, by + s(18), HomeStylesView.A_NEXT);
        v.reg(mc.left, mc.top, mc.right, py - s(4), HomeStylesView.A_MUSIC);
        if (has && dt.dur > 0) v.reg(tx0, py - s(10), tr - s(26), py + s(12), HomeStylesView.A_SEEK);
        c.restoreToCount(sv);

        // ── cuadrícula 2×2 ──
        float gTop = y(386), gBot = Math.max(gTop + s(300), yb(110));
        float gMid = (gTop + gBot) / 2f, gap = s(5);
        RectF c1 = new RectF(x(22), gTop, x(190), gMid - gap);
        RectF c2 = new RectF(x(200), gTop, x(368), gMid - gap);
        RectF c3 = new RectF(x(22), gMid + gap, x(190), gBot);
        RectF c4 = new RectF(x(200), gMid + gap, x(368), gBot);
        float rad = s(26);

        // linterna: lámpara colgante que se enciende
        float e4 = v.enter(270, 720);
        sv = pieceIn(c, e4, c1.centerX(), c1.centerY(), s(30));
        glassCard(c, c1, rad, 0xFF120A06, 0.55f * e4);
        int cs = c.save();
        path.reset();
        path.addRoundRect(c1, rad, rad, Path.Direction.CW);
        c.clipPath(path);
        float lx = c1.centerX(), ly = c1.top + c1.height() * 0.42f, lw = c1.width() * 0.3f;
        float tt = Math.min(1f, (now - torchAt) / 360f);
        if (tt < 1f) v.postInvalidateOnAnimation();
        float glow = torchOn ? ease(tt) : 1f - ease(tt);
        if (glow > 0.01f) {
            p.setColor(0xFFFFFFFF);
            p.setShader(new RadialGradient(lx, ly + s(10), c1.width() * (0.45f + 0.15f * glow), new int[]{al(0xB3FFE0A8, e4 * glow), al(0x33FFB86B, e4 * glow), 0}, new float[]{0f, 0.45f, 1f}, Shader.TileMode.CLAMP));
            c.drawRect(c1, p);
            p.setShader(null);
        }
        p.setColor(al(0x66FFFFFF, e4));
        c.drawRect(lx - s(0.6f), c1.top, lx + s(0.6f), ly - s(14), p);
        p.setColor(al(0xFF0E0B0A, e4));
        r.set(lx - s(5), ly - s(16), lx + s(5), ly - s(8));
        c.drawRoundRect(r, s(2), s(2), p);
        path.reset();
        path.moveTo(lx - s(6), ly - s(9));
        path.lineTo(lx + s(6), ly - s(9));
        path.lineTo(lx + lw, ly + s(4));
        path.lineTo(lx - lw, ly + s(4));
        path.close();
        c.drawPath(path, p);
        r.set(lx - lw, ly + s(2), lx + lw, ly + s(8));
        c.drawRoundRect(r, s(2), s(2), p);
        p.setColor(al(torchOn ? 0xFFFFF1D6 : 0x40FFFFFF, e4));
        r.set(lx - lw * 0.8f, ly + s(7), lx + lw * 0.8f, ly + s(10));
        c.drawOval(r, p);
        c.restoreToCount(cs);
        text(c, "Linterna", c1.left + s(16), c1.bottom - s(34), s(13), pp5, al(wht, e4), Paint.Align.LEFT, c1.width() - s(56));
        text(c, torchId == null && torchWatched ? "No disponible" : torchOn ? "Encendida" : "Apagada", c1.left + s(16), c1.bottom - s(19), s(9), pp4, al(soft, e4), Paint.Align.LEFT, c1.width() - s(56));
        vToggle(c, c1.right - s(22), c1.bottom - s(36), torchOn, orange, e4);
        v.reg(c1.left, c1.top, c1.right, c1.bottom, A_TORCH);
        c.restoreToCount(sv);

        // alarma: tarjeta clara
        float e5 = v.enter(330, 720);
        sv = pieceIn(c, e5, c2.centerX(), c2.centerY(), s(30));
        shadow(c, c2, rad, al(0x33000000, e5), s(6));
        p.setColor(al(0xFFFBF3EE, e5));
        c.drawRoundRect(c2, rad, rad, p);
        boolean hasAl = dt.alarmTime != null && !dt.alarmTime.isEmpty();
        text(c, "Alarma", c2.left + s(18), c2.top + s(34), s(13), pp6, al(dark, e5), Paint.Align.LEFT, 0);
        if (hasAl) {
            float tw = text(c, dt.alarmTime, c2.left + s(18), c2.top + s(78), s(28), pp6, al(dark, e5), Paint.Align.LEFT, c2.width() - s(60));
            if (dt.alarmAmPm != null && !dt.alarmAmPm.isEmpty())
                text(c, dt.alarmAmPm, c2.left + s(22) + tw, c2.top + s(78), s(11), pp5, al(0x991C1410, e5), Paint.Align.LEFT, 0);
            text(c, dt.alarmDay, c2.left + s(18), c2.top + s(97), s(10), pp4, al(0x991C1410, e5), Paint.Align.LEFT, c2.width() - s(30));
        } else {
            text(c, "--:--", c2.left + s(18), c2.top + s(78), s(28), pp6, al(0x401C1410, e5), Paint.Align.LEFT, 0);
            text(c, "Sin alarmas próximas", c2.left + s(18), c2.top + s(97), s(10), pp4, al(0x991C1410, e5), Paint.Align.LEFT, c2.width() - s(30));
        }
        // estado con punto y botón redondo para crear una alarma nueva
        float sy = c2.bottom - s(22);
        if (hasAl) {
            p.setColor(al(orange, e5));
            c.drawCircle(c2.left + s(21), sy - s(3.2f), s(3.2f), p);
        }
        text(c, hasAl ? "Activa" : "Ninguna", c2.left + s(hasAl ? 29 : 18), sy, s(9.5f), pp4, al(0x991C1410, e5), Paint.Align.LEFT, c2.width() - s(80));
        float pbx = c2.right - s(30), pby = c2.bottom - s(28), pbr = s(15);
        p.setColor(al(hasAl ? 0x1A1C1410 : orange, e5));
        c.drawCircle(pbx, pby, pbr, p);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(s(1.8f));
        p.setStrokeCap(Paint.Cap.ROUND);
        p.setColor(al(hasAl ? dark : wht, e5));
        c.drawLine(pbx - s(5.5f), pby, pbx + s(5.5f), pby, p);
        c.drawLine(pbx, pby - s(5.5f), pbx, pby + s(5.5f), p);
        p.setStyle(Paint.Style.FILL);
        v.reg(c2.left, c2.top, c2.right, c2.bottom, HomeStylesView.A_CLOCK);
        v.reg(pbx - pbr - s(8), pby - pbr - s(8), pbx + pbr + s(8), pby + pbr + s(8), A_ALARM_ADD);
        v.floorAt(c2.left, c2.top, c2.right);
        c.restoreToCount(sv);

        // wi-fi: tarjeta durazno
        float e6 = v.enter(390, 720);
        sv = pieceIn(c, e6, c3.centerX(), c3.centerY(), s(30));
        shadow(c, c3, rad, al(0x33000000, e6), s(6));
        p.setColor(0xFFFFFFFF);
        boolean wOn = dt.wifiOn || dt.wifiLinked;
        p.setShader(new LinearGradient(c3.left, c3.top, c3.right, c3.bottom, al(wOn ? 0xFFF7D2BC : 0xFFD9CCC4, e6), al(wOn ? 0xFFE39A77 : 0xFFA9978D, e6), Shader.TileMode.CLAMP));
        c.drawRoundRect(c3, rad, rad, p);
        p.setShader(null);
        p.setColor(al(0x66FFFFFF, e6));
        c.drawCircle(c3.left + s(32), c3.top + s(34), s(16), p);
        wifiGlyph(c, c3.left + s(32), c3.top + s(35), s(18), al(wOn ? 0xFFFFFFFF : 0xCC3A2A22, e6));
        text(c, "Wi-Fi", c3.left + s(18), c3.bottom - s(38), s(14), pp6, al(dark, e6), Paint.Align.LEFT, 0);
        String wl = dt.wifiLinked ? (dt.wifiName != null && !dt.wifiName.isEmpty() ? dt.wifiName : "Conectado") : wOn ? "Encendido · sin red" : "Apagado";
        text(c, wl, c3.left + s(18), c3.bottom - s(22), s(9.5f), pp4, al(0x991C1410, e6), Paint.Align.LEFT, c3.width() - s(80));
        hToggle(c, c3.right - s(34), c3.bottom - s(26), wOn, orange, e6);
        v.reg(c3.left, c3.top, c3.right, c3.bottom, HomeStylesView.A_WIFI);
        v.floorAt(c3.left, c3.top, c3.right);
        c.restoreToCount(sv);

        // batería: perilla blanca como un termostato
        float e7 = v.enter(450, 720);
        sv = pieceIn(c, e7, c4.centerX(), c4.centerY(), s(30));
        glassCard(c, c4, rad, 0xFF1F3A39, 0.55f * e7);
        float kx = c4.left + c4.width() * 0.4f, ky = c4.top + c4.height() * 0.4f, kr = Math.min(c4.width(), c4.height()) * 0.24f;
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeCap(Paint.Cap.ROUND);
        p.setStrokeWidth(s(2));
        p.setColor(al(0x40FFFFFF, e7));
        r.set(kx - kr - s(7), ky - kr - s(7), kx + kr + s(7), ky + kr + s(7));
        c.drawArc(r, 135, 270, false, p);
        p.setColor(al(dt.batt <= 15 && !dt.charging ? 0xFFFF6B5E : 0xFFFFD2B3, e7));
        c.drawArc(r, 135, 270 * dt.batt / 100f * e7, false, p);
        p.setStyle(Paint.Style.FILL);
        shadow(c, new RectF(kx - kr, ky - kr, kx + kr, ky + kr), kr, al(0x59000000, e7), s(5));
        p.setColor(0xFFFFFFFF);
        p.setShader(new RadialGradient(kx - kr * 0.3f, ky - kr * 0.4f, kr * 1.6f, al(0xFFFFFFFF, e7), al(0xFFE9E3DF, e7), Shader.TileMode.CLAMP));
        c.drawCircle(kx, ky, kr, p);
        p.setShader(null);
        text(c, dt.batt + "%", kx, ky + kr * 0.22f, kr * 0.58f, pp6, al(dark, e7), Paint.Align.CENTER, kr * 1.6f);
        text(c, "Batería", c4.left + s(18), c4.bottom - s(26), s(13), pp5, al(wht, e7), Paint.Align.LEFT, c4.width() - s(56));
        if (dt.charging) {
            float bx0 = c4.right - s(26), by0 = c4.top + s(28);
            p.setColor(al(orange, e7));
            c.drawCircle(bx0, by0, s(11), p);
            path.reset();
            path.moveTo(bx0 + s(1.5f), by0 - s(7));
            path.lineTo(bx0 - s(4), by0 + s(1));
            path.lineTo(bx0 - s(0.2f), by0 + s(1));
            path.lineTo(bx0 - s(1.5f), by0 + s(7));
            path.lineTo(bx0 + s(4), by0 - s(1));
            path.lineTo(bx0 + s(0.2f), by0 - s(1));
            path.close();
            p.setColor(al(wht, e7));
            c.drawPath(path, p);
        }
        text(c, dt.charging ? "Cargando" : "Toca para ver el consumo", c4.left + s(18), c4.bottom - s(8), s(8.5f), pp4, al(soft, e7), Paint.Align.LEFT, c4.width() - s(30));
        v.reg(c4.left, c4.top, c4.right, c4.bottom, HomeStylesView.A_BATT);
        c.restoreToCount(sv);

        // ── barra de abajo de vidrio, la primera app resaltada ──
        float e8 = v.enter(520, 720);
        RectF dk = new RectF(x(22), yb(92), x(368), yb(26));
        sv = pieceIn(c, e8, dk.centerX(), dk.centerY(), s(30));
        glassCard(c, dk, dk.height() / 2f, wht, 0.16f * e8);
        int n = 4;
        float step = (dk.width() - s(24)) / n;
        for (int i = 0; i < n; i++) {
            float ax = dk.left + s(12) + step * (i + 0.5f);
            float ei = Math.max(0f, Math.min(1f, e8 * 1.4f - i * 0.08f));
            if (i == 0) {
                p.setColor(al(0x40FFFFFF, ei));
                c.drawCircle(ax, dk.centerY(), dk.height() * 0.36f, p);
            }
            v.appGlyph(c, i, ax, dk.centerY(), s(24), al(i == 0 ? 0xFFFFFFFF : 0xCCFFFFFF, ei));
        }
        c.restoreToCount(sv);
    }

    private static String fmtTime(long ms) {
        if (ms <= 0) return "";
        long sec = ms / 1000;
        return (sec / 60) + ":" + (sec % 60 < 10 ? "0" : "") + (sec % 60);
    }

    /** Interruptor vertical tipo píldora. */
    private static void vToggle(Canvas c, float cx, float cy, boolean on, int onCol, float e) {
        float w = s(18), h = s(32);
        r.set(cx - w / 2f, cy - h / 2f, cx + w / 2f, cy + h / 2f);
        p.setColor(al(on ? onCol : 0x40FFFFFF, e));
        c.drawRoundRect(r, w / 2f, w / 2f, p);
        p.setColor(al(0xFFFFFFFF, e));
        c.drawCircle(cx, on ? r.top + w / 2f : r.bottom - w / 2f, w / 2f - s(2.5f), p);
    }

    /** Interruptor horizontal. */
    private static void hToggle(Canvas c, float cx, float cy, boolean on, int onCol, float e) {
        float w = s(36), h = s(20);
        r.set(cx - w / 2f, cy - h / 2f, cx + w / 2f, cy + h / 2f);
        p.setColor(al(on ? onCol : 0x33000000, e));
        c.drawRoundRect(r, h / 2f, h / 2f, p);
        p.setColor(al(0xFFFFFFFF, e));
        c.drawCircle(on ? r.right - h / 2f : r.left + h / 2f, cy, h / 2f - s(3), p);
    }

    private static void bell(Canvas c, float cx, float cy, float sz, int col, int dot) {
        p.setColor(col);
        path.reset();
        path.moveTo(cx - sz * 0.5f, cy + sz * 0.3f);
        path.cubicTo(cx - sz * 0.4f, cy + sz * 0.1f, cx - sz * 0.45f, cy - sz * 0.5f, cx, cy - sz * 0.52f);
        path.cubicTo(cx + sz * 0.45f, cy - sz * 0.5f, cx + sz * 0.4f, cy + sz * 0.1f, cx + sz * 0.5f, cy + sz * 0.3f);
        path.close();
        c.drawPath(path, p);
        c.drawCircle(cx, cy + sz * 0.42f, sz * 0.1f, p);
        if (dot != 0) {
            p.setColor(dot);
            c.drawCircle(cx + sz * 0.34f, cy - sz * 0.38f, sz * 0.16f, p);
        }
    }

    private static void heart(Canvas c, float cx, float cy, float sz, int col) {
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(s(1.4f));
        p.setStrokeJoin(Paint.Join.ROUND);
        p.setColor(col);
        path.reset();
        path.moveTo(cx, cy + sz * 0.8f);
        path.cubicTo(cx - sz * 1.4f, cy - sz * 0.1f, cx - sz * 0.7f, cy - sz * 1.1f, cx, cy - sz * 0.35f);
        path.cubicTo(cx + sz * 0.7f, cy - sz * 1.1f, cx + sz * 1.4f, cy - sz * 0.1f, cx, cy + sz * 0.8f);
        c.drawPath(path, p);
        p.setStyle(Paint.Style.FILL);
    }

    private static void dockSlots(HomeStylesView v, Canvas c, RectF dk, int n, float size, float e, boolean glyph, int hi) {
        float step = (dk.width() - s(16)) / n;
        for (int i = 0; i < n; i++) {
            float cx = dk.left + s(8) + step * (i + 0.5f), cy = dk.centerY();
            float ei = Math.max(0f, Math.min(1f, e * 1.4f - i * 0.08f));
            if (ei <= 0) continue;
            int sv = c.save();
            float k = 0.6f + 0.4f * back(ei);
            c.scale(k, k, cx, cy);
            if (glyph) {
                if (i == hi) {
                    p.setColor(0xFFF2B33D);
                    c.drawCircle(cx, cy, size * 0.62f, p);
                }
                v.appGlyph(c, i, cx, cy, size * 0.62f, i == hi ? 0xFF1E1712 : 0xFFFFFFFF);
            } else v.appButton(c, i, cx, cy, size);
            c.restoreToCount(sv);
        }
    }

    // ═════════ 48 · Asistente ═════════

    static void assistant(HomeStylesView v, Canvas c) {
        unit(v);
        HomeStylesView.Data dt = v.data;
        SharedPreferences pr = Hub.prefs(v.getContext());
        // fondo malva oscuro con una luz suave arriba
        p.setColor(0xFFFFFFFF);
        p.setShader(new LinearGradient(0, 0, 0, H, 0xFF4D3832, 0xFF2D221F, Shader.TileMode.CLAMP));
        c.drawRect(0, 0, W, H, p);
        p.setColor(0xFFFFFFFF);
        p.setShader(new RadialGradient(W * 0.2f, H * 0.12f, W * 0.9f, 0x1FFFE9D6, 0, Shader.TileMode.CLAMP));
        c.drawRect(0, 0, W, H, p);
        p.setShader(null);
        Typeface i4 = Fx.f("inter_400"), i5 = Fx.f("inter_500"), i6 = Fx.f("inter_600"), i7 = Fx.f("inter_700");
        Typeface thinC = Fx.f("oswald_300"), boldC = Fx.f("robotocondensed_700"), mark = Fx.f("bowlby_400");
        final int amber = 0xFFF5B21A, cream = 0xFFF4E7E0, ink = 0xFF1C1414, creamTxt = 0xFFF3E4DA, tan = 0xFFC99A8A;
        long now = SystemClock.uptimeMillis();

        // marca y botones de arriba
        float e0 = v.enter(0, 620);
        int sv = pieceIn(c, e0, x(30), y(70), s(18));
        text(c, "AURA", x(26), y(78), s(24), mark, al(amber, e0), Paint.Align.LEFT, 0);
        text(c, "Tu asistente personal", x(27), y(94), s(9.5f), i4, al(0x99F3E4DA, e0), Paint.Align.LEFT, 0);
        String nm = firstName(dt.name);
        p.setColor(al(0x14FFFFFF, e0));
        c.drawCircle(x(352), y(76), s(20), p);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(s(1));
        p.setColor(al(0x33FFFFFF, e0));
        c.drawCircle(x(352), y(76), s(20), p);
        p.setStrokeWidth(s(1.8f));
        p.setColor(al(creamTxt, e0));
        c.drawCircle(x(350), y(74), s(6.5f), p);
        p.setStrokeCap(Paint.Cap.ROUND);
        c.drawLine(x(355), y(79), x(359), y(83), p);
        p.setStyle(Paint.Style.FILL);
        v.reg(x(330), y(54), x(374), y(98), HomeStylesView.A_SEARCH);
        c.restoreToCount(sv);

        // saludo grande: fino y condensado, luego el nombre en negrita
        float e1 = v.enter(80, 700);
        sv = pieceIn(c, e1, x(120), y(170), s(26));
        text(c, "¡Bienvenido de nuevo!", x(24), y(164), s(40), thinC, al(creamTxt, e1), Paint.Align.LEFT, s(300));
        text(c, nm.isEmpty() ? "Hola" : nm, x(24), y(214), s(44), boldC, al(creamTxt, e1), Paint.Align.LEFT, s(300));
        // fecha con calendario y flecha
        float cy0 = y(246);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(s(1.4f));
        p.setColor(al(0xCCF3E4DA, e1));
        r.set(x(25), cy0 - s(11), x(37), cy0 + s(1));
        c.drawRoundRect(r, s(2.5f), s(2.5f), p);
        c.drawLine(x(25), cy0 - s(7), x(37), cy0 - s(7), p);
        p.setStyle(Paint.Style.FILL);
        String dl = "Hoy, " + dt.day + " de " + dt.monthName + " " + dt.year;
        float dw = text(c, dl, x(44), cy0, s(13), i4, al(0xCCF3E4DA, e1), Paint.Align.LEFT, s(240));
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(s(1.6f));
        p.setStrokeCap(Paint.Cap.ROUND);
        p.setColor(al(amber, e1));
        float ax = x(44) + dw + s(10);
        c.drawLine(ax, cy0 - s(5), ax + s(16), cy0 - s(5), p);
        c.drawLine(ax + s(11), cy0 - s(10), ax + s(16), cy0 - s(5), p);
        c.drawLine(ax + s(11), cy0, ax + s(16), cy0 - s(5), p);
        p.setStyle(Paint.Style.FILL);
        v.reg(x(20), cy0 - s(22), ax + s(26), cy0 + s(10), HomeStylesView.A_CAL);
        v.reg(x(20), y(120), x(330), y(226), HomeStylesView.A_NAME);
        c.restoreToCount(sv);

        // ── flor de cuatro tarjetas que se tocan en el centro ──
        float top = y(272), bot = Math.max(top + s(330), yb(112));
        float midX = x(195), midY = (top + bot) / 2f, g = s(5);
        float big = s(36), small = s(12);
        RectF ag = new RectF(x(22), top, midX - g, midY - g);       // agenda (crema)
        RectF no = new RectF(midX + g, top + s(18), x(368), midY - g); // notas (oscura)
        RectF id = new RectF(x(22), midY + g, midX - g, bot - s(14)); // idea (amarilla)
        RectF tk = new RectF(midX + g, midY + g, x(368), bot);      // tareas (crema)

        // un pequeño puente crema que une agenda y tareas por el centro
        float eB = v.enter(160, 700);
        if (eB > 0f) {
            float hh = (g + small) * eB;
            Path br = new Path(), cut = new Path();
            br.addRect(midX - hh, midY - hh, midX + hh, midY + hh, Path.Direction.CW);
            cut.addCircle(midX + hh, midY - hh, hh * 1.15f, Path.Direction.CW);
            cut.addCircle(midX - hh, midY + hh, hh * 1.15f, Path.Direction.CW);
            br.op(cut, Path.Op.DIFFERENCE);
            p.setColor(al(cream, eB));
            c.drawPath(br, p);
        }

        // agenda
        float e2 = v.enter(160, 720);
        sv = pieceIn(c, e2, ag.centerX(), ag.centerY(), s(30));
        petal(c, ag, big, small, 3, al(cream, e2));
        text(c, "Agenda", ag.left + s(18), ag.top + s(36), s(17), i7, al(ink, e2), Paint.Align.LEFT, ag.width() - s(30));
        RectF p1 = new RectF(ag.left + s(12), ag.top + s(52), ag.right - s(10), ag.top + s(52) + s(52));
        p.setColor(al(0xFF151010, e2));
        c.drawRoundRect(p1, p1.height() / 2f, p1.height() / 2f, p);
        text(c, v.clockText() + (dt.h24 ? "" : " " + dt.ampm), p1.left + s(18), p1.top + s(21), s(10), i5, al(0x99FFFFFF, e2), Paint.Align.LEFT, p1.width() - s(30));
        text(c, cap(dt.weekday), p1.left + s(18), p1.top + s(39), s(14.5f), i6, al(0xFFFFFFFF, e2), Paint.Align.LEFT, p1.width() - s(30));
        v.reg(p1.left, p1.top, p1.right, p1.bottom, HomeStylesView.A_CLOCK);
        RectF p2 = new RectF(ag.left + s(18), p1.bottom + s(8), ag.right - s(4), p1.bottom + s(8) + s(50));
        if (p2.bottom > ag.bottom - s(8)) p2.offset(0, ag.bottom - s(8) - p2.bottom);
        p.setColor(al(tan, e2));
        c.drawRoundRect(p2, p2.height() / 2f, p2.height() / 2f, p);
        boolean hasAl = dt.alarm != null && !dt.alarm.isEmpty();
        text(c, hasAl ? "Alarma" : "Batería", p2.left + s(18), p2.top + s(20), s(10), i5, al(0xB3FFFFFF, e2), Paint.Align.LEFT, p2.width() - s(28));
        text(c, hasAl ? dt.alarm : (dt.charging ? "Cargando " : "") + dt.batt + "%", p2.left + s(18), p2.top + s(37), s(14.5f), i6, al(0xFFFFFFFF, e2), Paint.Align.LEFT, p2.width() - s(28));
        v.reg(p2.left, p2.top, p2.right, p2.bottom, hasAl ? HomeStylesView.A_CLOCK : HomeStylesView.A_BATT);
        v.floorAt(ag.left, ag.top, ag.right);
        c.restoreToCount(sv);

        // notas: lo que suena y el clima
        float e3 = v.enter(230, 720);
        sv = pieceIn(c, e3, no.centerX(), no.centerY(), s(30));
        petal(c, no, big, small, 2, al(0x59120B0B, e3));
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(s(1));
        p.setColor(al(0x1FFFFFFF, e3));
        petalPath(no, big, small, 2);
        c.drawPath(path, p);
        p.setStyle(Paint.Style.FILL);
        text(c, "Notas", no.left + s(18), no.top + s(34), s(16), i7, al(creamTxt, e3), Paint.Align.LEFT, 0);
        String mt = dt.title != null && !dt.title.isEmpty() ? dt.title : "Música";
        String ma = dt.title != null && !dt.title.isEmpty() ? (dt.playing ? "Sonando · " : "En pausa · ") + (dt.artist == null ? "" : dt.artist) : "Toca para abrir tu música";
        text(c, mt, no.left + s(18), no.top + s(66), s(13), i6, al(creamTxt, e3), Paint.Align.LEFT, no.width() - s(30));
        wrap(c, ma, no.left + s(18), no.top + s(72), no.width() - s(30), s(10.5f), i4, al(0x8CF3E4DA, e3), 2, 1.1f);
        v.reg(no.left, no.top, no.right, no.top + s(104), HomeStylesView.A_MUSIC);
        float ny = no.top + s(132);
        if (ny + s(30) < no.bottom) {
            text(c, dt.hasWeather ? "Clima · " + dt.temp + "°" : "Clima", no.left + s(18), ny, s(13), i6, al(creamTxt, e3), Paint.Align.LEFT, no.width() - s(30));
            wrap(c, dt.hasWeather ? cap(dt.weatherDesc) + (dt.hum >= 0 ? ", humedad " + dt.hum + "%" : "") : "Toca para ver el pronóstico", no.left + s(18), ny + s(6), no.width() - s(30), s(10.5f), i4, al(0x8CF3E4DA, e3), 2, 1.1f);
            v.reg(no.left, ny - s(24), no.right, no.bottom, HomeStylesView.A_WEATHER);
        }
        c.restoreToCount(sv);

        // idea del día (amarilla, se tambalea al tocarla)
        float e4 = v.enter(300, 720);
        float ip = Math.min(1f, (now - ideaAt) / 420f);
        if (ip < 1f) v.postInvalidateOnAnimation();
        sv = pieceIn(c, e4, id.centerX(), id.centerY(), s(30));
        float wob = ip < 1f ? (float) Math.sin(ip * Math.PI * 2) * (1f - ip) * 3f : 0f;
        c.rotate(wob, id.centerX(), id.centerY());
        shadow(c, id, big, al(0x33000000, e4), s(6));
        p.setColor(0xFFFFFFFF);
        p.setShader(new LinearGradient(0, id.top, 0, id.bottom, al(0xFFFFC21F, e4), al(0xFFEFA30D, e4), Shader.TileMode.CLAMP));
        petal(c, id, big, small, 1, 0xFFFFFFFF);
        p.setShader(null);
        text(c, "Idea del día", id.left + s(18), id.top + s(36), s(15), i7, al(0xFFFFF4D6, e4), Paint.Align.LEFT, id.width() - s(30));
        int qa = Math.round(255 * e4 * (ip < 1f ? Math.min(1f, ip * 1.6f) : 1f));
        wrap(c, QUOTES[quote(pr)], id.left + s(18), id.top + s(48), id.width() - s(32), s(13), i6, (qa << 24) | 0xFFF8E7, 5, 1.08f);
        v.reg(id.left, id.top, id.right, id.bottom, A_IDEA);
        c.restoreToCount(sv);

        // tareas
        float e5 = v.enter(370, 720);
        sv = pieceIn(c, e5, tk.centerX(), tk.centerY(), s(30));
        petal(c, tk, big, small, 0, al(cream, e5));
        v.floorAt(tk.left, tk.top, tk.right);
        String[] tl = tasks(pr);
        text(c, "Tareas", tk.left + s(20), tk.top + s(38), s(17), i7, al(ink, e5), Paint.Align.LEFT, 0);
        float rowH = Math.min(s(32), (tk.height() - s(60)) / tl.length);
        for (int i = 0; i < tl.length; i++) {
            float ty = tk.top + s(70) + i * rowH;
            boolean on = tl[i].startsWith("1|");
            String lab = tl[i].substring(2);
            if (lab.isEmpty()) lab = "Mantén para escribir";
            float t = Math.min(1f, (now - taskAnim[i]) / 360f);
            if (t < 1f) v.postInvalidateOnAnimation();
            float bx = tk.left + s(26);
            r.set(bx - s(7), ty - s(12), bx + s(7), ty + s(2));
            if (on) {
                float k = back(t);
                c.save();
                c.scale(0.7f + 0.3f * k, 0.7f + 0.3f * k, r.centerX(), r.centerY());
                p.setColor(al(ink, e5));
                c.drawRoundRect(r, s(3.5f), s(3.5f), p);
                p.setStyle(Paint.Style.STROKE);
                p.setStrokeWidth(s(1.8f));
                p.setStrokeCap(Paint.Cap.ROUND);
                p.setStrokeJoin(Paint.Join.ROUND);
                p.setColor(al(cream, e5));
                path.reset();
                path.moveTo(bx - s(3.5f), ty - s(5));
                path.lineTo(bx - s(1), ty - s(2.5f));
                path.lineTo(bx + s(3.5f), ty - s(8.5f));
                c.drawPath(path, p);
                p.setStyle(Paint.Style.FILL);
                c.restore();
            } else {
                p.setColor(al(0x2E1C1414, e5));
                c.drawRoundRect(r, s(3.5f), s(3.5f), p);
            }
            float tw = text(c, lab, bx + s(16), ty, s(13), i6, al(on ? 0x801C1414 : ink, e5), Paint.Align.LEFT, tk.right - bx - s(28));
            if (on) {
                p.setColor(al(0x801C1414, e5));
                c.drawRect(bx + s(16), ty - s(4.5f), bx + s(16) + Math.min(tw, tk.right - bx - s(28)) * Math.min(1f, t * 1.4f), ty - s(3.4f), p);
            }
            v.reg(tk.left, ty - rowH * 0.7f, tk.right, ty + rowH * 0.3f, A_TASK + i);
        }
        c.restoreToCount(sv);

        // ── abajo: botones redondos y el orbe dorado al centro ──
        float e6 = v.enter(440, 720);
        float by = yb(50);
        sv = pieceIn(c, e6, x(195), by, s(30));
        float[] bxs = {x(64), x(128), x(262), x(326)};
        for (int i = 0; i < 4; i++) {
            float ei = Math.max(0f, Math.min(1f, e6 * 1.4f - i * 0.07f));
            p.setColor(al(0x14FFFFFF, ei));
            c.drawCircle(bxs[i], by, s(24), p);
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(s(1));
            p.setColor(al(0x2EFFFFFF, ei));
            c.drawCircle(bxs[i], by, s(24), p);
            p.setStyle(Paint.Style.FILL);
            v.appGlyph(c, i, bxs[i], by, s(27), al(creamTxt, ei));
        }
        // orbe: anillos dorados que giran despacio solo mientras entra o al tocar
        float oe = back(e6);
        float orx = x(195), ory = by, orr = s(30) * oe;
        p.setColor(al(0xFF1A1212, e6));
        c.drawCircle(orx, ory, orr, p);
        p.setColor(0xFFFFFFFF);
        p.setShader(new RadialGradient(orx - orr * 0.3f, ory - orr * 0.35f, Math.max(1f, orr * 1.2f), new int[]{0xFFFFE7A3, 0xFFE0A21E, 0xFF6B4410}, new float[]{0f, 0.55f, 1f}, Shader.TileMode.CLAMP));
        c.drawCircle(orx, ory, orr * 0.8f, p);
        p.setShader(null);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(s(1.3f));
        float spin = (now % 12000L) / 12000f * 360f;
        for (int k = 0; k < 3; k++) {
            c.save();
            c.rotate(spin * (k % 2 == 0 ? 1 : -1) + k * 60f, orx, ory);
            p.setColor(al(0x99FFF3CF, e6));
            r.set(orx - orr * 0.62f, ory - orr * 0.32f, orx + orr * 0.62f, ory + orr * 0.32f);
            c.drawOval(r, p);
            c.restore();
        }
        p.setStyle(Paint.Style.FILL);
        if (e6 < 1f) v.postInvalidateOnAnimation();
        v.reg(orx - s(32), ory - s(32), orx + s(32), ory + s(32), HomeStylesView.A_APPS);
        c.restoreToCount(sv);
    }

    /** Tarjeta de pétalo: esquinas grandes y la esquina que mira al centro más chica. corner: 0 arriba-izq, 1 arriba-der, 2 abajo-izq, 3 abajo-der. */
    private static void petal(Canvas c, RectF box, float big, float small, int inner, int col) {
        petalPath(box, big, small, inner);
        p.setColor(col);
        c.drawPath(path, p);
    }

    private static void petalPath(RectF box, float big, float small, int inner) {
        float[] rr = {big, big, big, big, big, big, big, big};
        int[] idx = {0, 2, 6, 4};
        rr[idx[inner]] = small;
        rr[idx[inner] + 1] = small;
        path.reset();
        path.addRoundRect(box, rr, Path.Direction.CW);
    }

    private static String cap(String s) {
        return s == null || s.isEmpty() ? "" : Character.toUpperCase(s.charAt(0)) + s.substring(1);
    }

    // ═════════ 49 · Bloques ═════════

    private static String lastTime = "";
    private static String prevTime = "";
    private static long timeAt;

    static void blocks(HomeStylesView v, Canvas c) {
        unit(v);
        HomeStylesView.Data dt = v.data;
        SharedPreferences pr = Hub.prefs(v.getContext());
        Typeface digits = Fx.fv("bigshoulders_var", 260), heavy = Fx.f("archivoblack_400"),
                i5 = Fx.f("inter_500"), i7 = Fx.f("inter_700"), i8 = Fx.f("inter_800");
        // vino, crema durazno y verde petróleo; los números van en un vino más oscuro
        final int wine = 0xFF9E1F32, wineInk = 0xFF5C0D19, cream = 0xFFFDD4A9, teal = 0xFF195A56, ink = 0xFF111111;
        long t = SystemClock.uptimeMillis();
        float bottom = H - B;
        float redB = H * 0.45f, creamB = Math.max(H * 0.69f, H * 0.45f + s(214)), rad = s(44);

        // fondo: el bloque verde ocupa todo, los otros se apilan encima
        c.drawColor(teal);

        // ── tarjeta crema (cae después del rojo) ──
        float e1 = v.enter(220, 820);
        float ip = Math.min(1f, (t - ideaAt) / 620f);
        if (ip < 1f) v.postInvalidateOnAnimation();
        float drop = (1f - back(e1)) * s(70);
        RectF cr = new RectF(0, -rad, W, creamB - drop);
        shadow(c, cr, rad, al(0x66000000, e1), s(8));
        p.setColor(cream);
        c.drawRoundRect(cr, rad, rad, p);
        v.floorAt(0, redB, W);
        // texto tipo póster, grande y negro; entra con un pequeño salto y se tambalea al tocarlo
        float e1t = v.enter(320, 760);
        float cx0 = s(26), cy0 = redB + s(30) - drop;
        float txH = creamB - redB - s(30);
        int sv = c.save();
        float pop = 0.86f + 0.14f * back(e1t);
        float wob = ip < 1f ? (float) Math.sin(ip * Math.PI * 2) * (1f - ip) : 0f;
        float bump = ip < 1f ? (float) Math.sin(ip * Math.PI) * 0.04f : 0f;
        c.rotate(-1.2f * (1f - e1t) + wob * 2.6f, W * 0.4f, cy0 + txH * 0.45f);
        c.scale(pop + bump, pop + bump, cx0, cy0 + txH * 0.45f);
        float ta = Math.min(1f, e1t * 1.4f);
        String day = dt.weekday.toUpperCase();
        text(c, day, cx0, cy0 + s(40), s(44), heavy, al(ink, ta), Paint.Align.LEFT, W * 0.86f);
        text(c, (dt.day + " DE " + dt.monthName).toUpperCase(), cx0 + s(2), cy0 + s(64), s(15.5f), i8, al(ink, ta), Paint.Align.LEFT, W * 0.8f);
        p.setColor(al(ink, ta));
        float lw = s(86) * Math.min(1f, e1t * 1.2f);
        c.drawRect(cx0 + s(2), cy0 + s(80), cx0 + s(2) + lw, cy0 + s(82), p);
        String q = QUOTES[quote(pr)];
        int dot = q.indexOf('.');
        String q1 = dot > 0 && dot < q.length() - 1 ? q.substring(0, dot + 1) : q;
        // la frase aparece de nuevo al cambiarla
        float qa = ta * (ip < 1f ? Math.min(1f, 0.25f + ip * 1.5f) : 1f);
        float qh = wrap(c, q1, cx0 + s(2), cy0 + s(94), W * 0.84f, s(18), i8, al(ink, qa), 2, 1.02f);
        String sub = (dt.name == null || dt.name.trim().isEmpty() ? "" : firstName(dt.name).split(" ")[0] + ", ") + "toca para otra frase de Aura.";
        text(c, sub, cx0 + s(2), cy0 + s(94) + qh + s(14), s(11), i5, al(ink, qa * 0.75f), Paint.Align.LEFT, W * 0.86f);
        if (e1t < 1f) v.postInvalidateOnAnimation();
        c.restoreToCount(sv);
        v.reg(0, redB, W, creamB, A_IDEA);

        // ── bloque vino con la hora ──
        float e0 = v.enter(0, 720);
        float slide = (1f - e0) * redB * 0.35f;
        RectF rb = new RectF(0, -rad, W, redB - slide);
        shadow(c, rb, rad, al(0x73000000, e0), s(10));
        p.setColor(wine);
        c.drawRoundRect(rb, rad, rad, p);
        v.reg(0, 0, W, redB, HomeStylesView.A_CLOCK);

        // hora: números finos, altos y angostos en vino oscuro; cambian girando dígito a dígito
        String now = v.clockText();
        if (!now.equals(lastTime)) {
            prevTime = lastTime;
            lastTime = now;
            timeAt = t;
        }
        float roll = prevTime.length() == now.length() ? Math.min(1f, (t - timeAt) / 700f) : 1f;
        if (roll < 1f) v.postInvalidateOnAnimation();
        float ease = 1f - (1f - roll) * (1f - roll) * (1f - roll);
        tp.setTypeface(digits);
        tp.setTextAlign(Paint.Align.LEFT);
        tp.setLetterSpacing(0f);
        float boxTop = redB * 0.2f, boxBot = redB * 0.8f;
        float size = (boxBot - boxTop) / 0.72f; // alto de cifra ≈ 0,72 del tamaño
        tp.setTextSize(size);
        float tw = tp.measureText(now);
        float maxW = W * 0.84f;
        if (tw > maxW) {
            size *= maxW / tw;
            tp.setTextSize(size);
            tw = maxW;
        }
        float baseY = boxBot - slide;
        float x0 = W / 2f - tw / 2f;
        int csv = c.save();
        c.clipRect(0, s(40), W, redB - slide - s(6));
        for (int i = 0; i < now.length(); i++) {
            String ch = now.substring(i, i + 1);
            float cw = tp.measureText(ch);
            float ei = Math.max(0f, Math.min(1f, e0 * 1.5f - i * 0.1f));
            float dy = (1f - (1f - (1f - ei) * (1f - ei))) * size * 0.55f;
            if (ch.equals(":")) {
                // dos puntos redondos, como en el póster
                p.setColor(al(wineInk, ei));
                float dr = size * 0.028f, mx0 = x0 + cw / 2f, hgt = size * 0.72f;
                c.drawCircle(mx0, baseY + dy - hgt * 0.68f, dr, p);
                c.drawCircle(mx0, baseY + dy - hgt * 0.3f, dr, p);
                x0 += cw;
                continue;
            }
            boolean changed = roll < 1f && i < prevTime.length() && prevTime.charAt(i) != now.charAt(i);
            if (changed) {
                tp.setColor(al(wineInk, 1f - ease));
                HomeStylesView.dt(c, prevTime.substring(i, i + 1), x0, baseY - ease * size * 0.8f, tp);
                tp.setColor(al(wineInk, ease));
                HomeStylesView.dt(c, ch, x0, baseY + (1f - ease) * size * 0.8f, tp);
            } else {
                tp.setColor(al(wineInk, ei));
                HomeStylesView.dt(c, ch, x0, baseY + dy, tp);
            }
            x0 += cw;
        }
        c.restoreToCount(csv);
        if (!dt.h24 && dt.ampm != null && !dt.ampm.isEmpty())
            text(c, dt.ampm.toUpperCase(), W - s(24), s(76) - slide, s(12), i7, al(wineInk, e0), Paint.Align.RIGHT, 0);

        // ── verde petróleo: batería en texto chico con barra delgada y la fila de apps ──
        float e2 = v.enter(380, 700);
        float ty = creamB + s(46) + (1f - e2) * s(24);
        int lit = dt.batt <= 15 && !dt.charging ? 0xFFFF8A80 : wine;
        // pila chiquita
        float bx = s(26);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(s(1.2f));
        p.setColor(al(0xFFFDE7D0, e2 * 0.85f));
        r.set(bx, ty - s(9), bx + s(15), ty - s(1));
        c.drawRoundRect(r, s(2), s(2), p);
        p.setStyle(Paint.Style.FILL);
        c.drawRect(bx + s(15.6f), ty - s(6.5f), bx + s(16.8f), ty - s(3.5f), p);
        r.set(bx + s(1.8f), ty - s(7.2f), bx + s(1.8f) + s(11.4f) * dt.batt / 100f, ty - s(2.8f));
        c.drawRect(r, p);
        text(c, dt.batt + "%" + (dt.charging ? "  cargando" : ""), bx + s(22), ty, s(11.5f), i7, al(0xFFFDE7D0, e2 * 0.9f), Paint.Align.LEFT, 0);
        text(c, "Batería del teléfono", bx, ty + s(16), s(10), i5, al(0xFFFDE7D0, e2 * 0.6f), Paint.Align.LEFT, 0);
        float barW = W - bx * 2, by = ty + s(27);
        p.setColor(al(0x33000000, e2));
        r.set(bx, by, bx + barW, by + s(3.2f));
        c.drawRoundRect(r, s(1.6f), s(1.6f), p);
        p.setColor(al(lit, e2));
        r.set(bx, by, bx + barW * Math.max(0.03f, dt.batt / 100f) * e2, by + s(3.2f));
        c.drawRoundRect(r, s(1.6f), s(1.6f), p);
        v.reg(0, ty - s(26), W, by + s(14), HomeStylesView.A_BATT);

        // fila de apps: WhatsApp, Cámara, Teléfono, Claude y Nequi (se cambian con el editor de íconos)
        int n = 5;
        float rowY = Math.max(by + s(70), bottom - s(64)), rr = s(25);
        float step = (W - s(32)) / n;
        for (int i = 0; i < n; i++) {
            float ax = s(16) + step * (i + 0.5f);
            float ei = Math.max(0f, Math.min(1f, e2 * 1.6f - i * 0.09f));
            float k = back(ei);
            float ay = rowY + (1f - ei) * s(30);
            int isv = c.save();
            c.scale(0.7f + 0.3f * k, 0.7f + 0.3f * k, ax, ay);
            p.setColor(al(0x2EFFFFFF, ei));
            c.drawCircle(ax, ay, rr, p);
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(s(0.8f));
            p.setColor(al(0x40FFFFFF, ei));
            c.drawCircle(ax, ay, rr, p);
            p.setStyle(Paint.Style.FILL);
            v.appGlyph(c, i, ax, ay, s(24), al(0xFFFDE7D0, ei));
            c.restoreToCount(isv);
            HomeStylesView.Slot sl = v.slot(i);
            if (sl != null && sl.ok && sl.label != null && !sl.label.isEmpty())
                text(c, sl.label, ax, ay + rr + s(16), s(10), i5, al(0xCCFDE7D0, ei), Paint.Align.CENTER, step - s(6));
        }
        if (e2 < 1f) v.postInvalidateOnAnimation();
    }

    static boolean torchOn;
    static String torchId;
    private static boolean torchWatched;
    private static long torchAt = -10_000_000L;
    private static java.lang.ref.WeakReference<HomeStylesView> torchView;

    /** Sigue el estado real de la linterna (también si la prenden desde el panel rápido). */
    static void watchTorch(HomeStylesView v) {
        torchView = new java.lang.ref.WeakReference<>(v);
        if (torchWatched) return;
        torchWatched = true;
        try {
            android.hardware.camera2.CameraManager cm = (android.hardware.camera2.CameraManager) v.getContext().getApplicationContext().getSystemService(android.content.Context.CAMERA_SERVICE);
            for (String id : cm.getCameraIdList()) {
                android.hardware.camera2.CameraCharacteristics ch = cm.getCameraCharacteristics(id);
                Boolean fl = ch.get(android.hardware.camera2.CameraCharacteristics.FLASH_INFO_AVAILABLE);
                Integer face = ch.get(android.hardware.camera2.CameraCharacteristics.LENS_FACING);
                if (fl != null && fl && (torchId == null || (face != null && face == android.hardware.camera2.CameraCharacteristics.LENS_FACING_BACK))) torchId = id;
            }
            cm.registerTorchCallback(new android.hardware.camera2.CameraManager.TorchCallback() {
                @Override
                public void onTorchModeChanged(String id, boolean enabled) {
                    if (!id.equals(torchId)) return;
                    if (torchOn != enabled) torchAt = SystemClock.uptimeMillis();
                    torchOn = enabled;
                    HomeStylesView hv = torchView == null ? null : torchView.get();
                    if (hv != null) hv.invalidate();
                }

                @Override
                public void onTorchModeUnavailable(String id) {
                    if (!id.equals(torchId)) return;
                    torchOn = false;
                    HomeStylesView hv = torchView == null ? null : torchView.get();
                    if (hv != null) hv.invalidate();
                }
            }, new android.os.Handler(android.os.Looper.getMainLooper()));
        } catch (Throwable ignored) {
        }
    }

    private static void flashGlyph(Canvas c, float cx, float cy, float sz, int col) {
        Paint q = new Paint(Paint.ANTI_ALIAS_FLAG);
        q.setStyle(Paint.Style.STROKE);
        q.setStrokeWidth(sz * 0.085f);
        q.setStrokeJoin(Paint.Join.ROUND);
        q.setStrokeCap(Paint.Cap.ROUND);
        q.setColor(col);
        Path f = new Path();
        float w = sz * 0.36f, h = sz;
        f.moveTo(cx - w / 2f, cy - h / 2f);
        f.lineTo(cx + w / 2f, cy - h / 2f);
        f.lineTo(cx + w / 2f, cy - h * 0.2f);
        f.lineTo(cx + w * 0.3f, cy);
        f.lineTo(cx + w * 0.3f, cy + h / 2f);
        f.lineTo(cx - w * 0.3f, cy + h / 2f);
        f.lineTo(cx - w * 0.3f, cy);
        f.lineTo(cx - w / 2f, cy - h * 0.2f);
        f.close();
        c.drawPath(f, q);
        c.drawLine(cx - w / 2f, cy - h * 0.28f, cx + w / 2f, cy - h * 0.28f, q);
        c.drawLine(cx, cy + h * 0.06f, cx, cy + h * 0.2f, q);
    }

    private static void camGlyph(Canvas c, float cx, float cy, float sz, int col) {
        Paint q = new Paint(Paint.ANTI_ALIAS_FLAG);
        q.setStyle(Paint.Style.STROKE);
        q.setStrokeWidth(sz * 0.085f);
        q.setStrokeJoin(Paint.Join.ROUND);
        q.setColor(col);
        Path f = new Path();
        float w = sz, h = sz * 0.72f;
        RectF b = new RectF(cx - w / 2f, cy - h / 2f + sz * 0.06f, cx + w / 2f, cy + h / 2f + sz * 0.06f);
        f.addRoundRect(b, sz * 0.14f, sz * 0.14f, Path.Direction.CW);
        c.drawPath(f, q);
        q.setStyle(Paint.Style.FILL);
        RectF top = new RectF(cx - w * 0.2f, b.top - sz * 0.13f, cx + w * 0.2f, b.top + sz * 0.02f);
        c.drawRoundRect(top, sz * 0.05f, sz * 0.05f, q);
        q.setStyle(Paint.Style.STROKE);
        c.drawCircle(cx, b.centerY(), sz * 0.2f, q);
    }

    private static String spaced(String s) {
        StringBuilder b = new StringBuilder();
        for (int i = 0; i < s.length(); i++) {
            if (i > 0) b.append(' ');
            b.append(s.charAt(i));
        }
        return b.toString();
    }

    // ═════════ 50 · Ola amarilla ═════════

    private static long kickAt, waveStart;
    private static float wavePhase, waveBase;

    /** Un toque mueve la ola otra vez unos segundos (después se queda quieta para no gastar batería). */
    static void kick(HomeStylesView v) {
        kickAt = SystemClock.uptimeMillis();
        v.invalidate();
    }

    static void wave(HomeStylesView v, Canvas c) {
        unit(v);
        HomeStylesView.Data dt = v.data;
        long t = SystemClock.uptimeMillis();
        Typeface m8 = Fx.f("montserrat_800"), m7 = Fx.f("montserrat_700"), m6 = Fx.f("montserrat_600"), m5 = Fx.f("montserrat_500");
        final int yellow = 0xFFF1B00C, bg = 0xFF211D18, ink = 0xFF131110;
        float Wd = W, Hd = H;
        c.drawColor(bg);

        // ── bloque amarillo: arriba a lo ancho y una lengüeta a la izquierda, unidas con curvas suaves ──
        float e0 = v.enter(0, 760);
        // un toque hace que la lengüeta rebote como gelatina
        float kt = (t - kickAt) / 1000f, jelly = 0f;
        if (kt >= 0f && kt < 1.6f) {
            jelly = (float) (Math.sin(kt * 15f) * Math.exp(-kt * 4.2f));
            v.postInvalidateOnAnimation();
        }
        float drop = (1f - back(e0)) * Hd * 0.12f;
        float yA = Hd * 0.27f - drop, yB = Hd * 0.392f - drop + jelly * s(16), xB = Wd * 0.565f + jelly * s(6);
        float rr = Wd * 0.085f, f = Wd * 0.075f;
        Path yp = gooTop(Wd, yA, xB, yB, rr, f);
        p.setColor(yellow);
        c.drawPath(yp, p);
        v.reg(0, 0, Wd, yA, HomeStylesView.A_CLOCK);

        // hora y fecha centradas, en negro
        String time = v.clockText();
        text(c, time, Wd / 2f, Hd * 0.162f - drop, Wd * 0.185f, m8, al(ink, e0), Paint.Align.CENTER, Wd * 0.8f);
        String date = dt.weekdayShort + " " + dt.day + " " + dt.monthName;
        tp.setTypeface(m6);
        tp.setTextSize(Wd * 0.04f);
        float dw = tp.measureText(date);
        String tmp = dt.hasWeather ? dt.temp + "°C" : "";
        float tw2 = dt.hasWeather ? tp.measureText(tmp) + Wd * 0.065f : 0;
        float dx = Wd / 2f - (dw + tw2) / 2f, dy = Hd * 0.197f - drop;
        text(c, date, dx, dy, Wd * 0.04f, m6, al(ink, e0), Paint.Align.LEFT, 0);
        if (dt.hasWeather) {
            boolean night = dt.hour < 6 || dt.hour >= 19;
            weatherGlyph(c, dt.wCode < 0 ? 0 : dt.wCode, dx + dw + Wd * 0.03f, dy - Wd * 0.013f, Wd * 0.036f, al(night ? 0xFFE9E9EE : 0xFFFFFFFF, e0), night);
            text(c, tmp, dx + dw + Wd * 0.06f, dy, Wd * 0.04f, m6, al(ink, e0), Paint.Align.LEFT, 0);
            v.reg(dx + dw, dy - s(20), dx + dw + tw2 + s(10), dy + s(8), HomeStylesView.A_WEATHER);
        }
        // en la lengüeta: lo que suena, en negrita chica
        String now = dt.title != null && !dt.title.isEmpty() ? dt.title + (dt.artist != null && !dt.artist.isEmpty() ? "  de " + dt.artist : "") : greeting(dt.hour).replace(",", "") + (firstName(dt.name).isEmpty() ? "" : ", " + firstName(dt.name).split(" ")[0]);
        text(c, now, Wd * 0.074f, Hd * 0.338f - drop + jelly * s(8), Wd * 0.036f, m7, al(ink, e0), Paint.Align.LEFT, xB - Wd * 0.11f);
        v.reg(0, yA, xB, yB, HomeStylesView.A_MUSIC);

        // ── tarjetas: clima y música, con un velo dorado que se apaga hacia abajo ──
        float e1 = v.enter(200, 720), e2 = v.enter(300, 720);
        RectF wc = new RectF(Wd * 0.06f, Hd * 0.423f, Wd * 0.553f, Hd * 0.673f);
        RectF mc = new RectF(Wd * 0.64f, Hd * 0.325f, Wd * 0.94f, Hd * 0.658f);
        int sv = pieceIn(c, e1, wc.centerX(), wc.centerY(), s(40));
        goldCard(c, wc, Wd * 0.055f, e1);
        boolean night = dt.hour < 6 || dt.hour >= 19;
        weatherGlyph(c, dt.wCode < 0 ? 0 : dt.wCode, wc.centerX(), wc.top + wc.height() * 0.27f, Wd * 0.15f, al(0xFFF4F4F6, e1), night);
        text(c, dt.hasWeather ? dt.temp + "°" : "--°", wc.centerX() + Wd * 0.012f, wc.top + wc.height() * 0.6f, Wd * 0.085f, m7, al(ink, e1), Paint.Align.CENTER, 0);
        String desc = dt.hasWeather && dt.weatherDesc != null ? dt.weatherDesc : "Sin datos";
        text(c, desc, wc.centerX(), wc.top + wc.height() * 0.73f, Wd * 0.04f, m7, al(ink, e1), Paint.Align.CENTER, wc.width() * 0.86f);
        String sub = dt.hum >= 0 ? "Humedad " + dt.hum + "%" : "Toca para ver el clima";
        text(c, sub, wc.centerX(), wc.top + wc.height() * 0.8f, Wd * 0.024f, m6, al(0x99131110, e1), Paint.Align.CENTER, wc.width() * 0.86f);
        v.reg(wc.left, wc.top, wc.right, wc.bottom, HomeStylesView.A_WEATHER);
        c.restoreToCount(sv);

        sv = pieceIn(c, e2, mc.centerX(), mc.centerY(), s(40));
        goldCard(c, mc, Wd * 0.055f, e2);
        float pad = Wd * 0.04f;
        RectF ar = new RectF(mc.left + pad, mc.top + pad, mc.right - pad, mc.top + pad + (mc.width() - pad * 2) * 1.55f);
        art(c, dt.art, ar, Wd * 0.03f, 0xFF3A2C10, 0xFF8A6512);
        if (dt.art == null) mediaNote(c, ar.centerX(), ar.centerY(), ar.width() * 0.3f, al(0x99F1B00C, e2));
        float ty = ar.bottom + Wd * 0.075f;
        String title = dt.title == null || dt.title.isEmpty() ? "Sin música" : dt.title;
        text(c, title, mc.centerX(), ty, Wd * 0.04f, m7, al(ink, e2), Paint.Align.CENTER, mc.width() - pad * 1.6f);
        text(c, dt.artist == null ? "" : dt.artist, mc.centerX(), ty + Wd * 0.04f, Wd * 0.026f, m5, al(0x66131110, e2), Paint.Align.CENTER, mc.width() - pad * 1.6f);
        float cy = ty + Wd * 0.105f;
        p.setColor(al(0x2E000000, e2));
        c.drawCircle(mc.centerX(), cy, Wd * 0.05f, p);
        v.mediaGlyph(c, dt.playing ? 2 : 1, mc.centerX(), cy, Wd * 0.03f, al(ink, e2));
        v.mediaGlyph(c, 0, mc.left + mc.width() * 0.14f, cy, Wd * 0.022f, al(0x33131110, e2));
        v.mediaGlyph(c, 3, mc.right - mc.width() * 0.14f, cy, Wd * 0.022f, al(0x33131110, e2));
        v.reg(mc.centerX() - Wd * 0.06f, cy - Wd * 0.06f, mc.centerX() + Wd * 0.06f, cy + Wd * 0.06f, HomeStylesView.A_PLAY);
        v.reg(mc.left, cy - Wd * 0.06f, mc.centerX() - Wd * 0.06f, cy + Wd * 0.06f, HomeStylesView.A_PREV);
        v.reg(mc.centerX() + Wd * 0.06f, cy - Wd * 0.06f, mc.right, cy + Wd * 0.06f, HomeStylesView.A_NEXT);
        float pr0 = v.musicProgress();
        float py = mc.bottom - Wd * 0.03f;
        p.setColor(al(0x1F000000, e2));
        c.drawRect(mc.left + pad * 0.5f, py, mc.right - pad * 0.5f, py + s(1.6f), p);
        p.setColor(al(0xFF2A2620, e2));
        c.drawRect(mc.left + pad * 0.5f, py, mc.left + pad * 0.5f + (mc.width() - pad) * Math.max(0, pr0), py + s(1.6f), p);
        v.reg(mc.left, mc.top, mc.right, ar.bottom + Wd * 0.09f, HomeStylesView.A_MUSIC);
        c.restoreToCount(sv);

        // ── panel gris de abajo con una pestaña a la derecha; pastilla de batería y dock ──
        float e3 = v.enter(380, 760);
        float lift = (1f - back(e3)) * Hd * 0.08f;
        float yC = Hd * 0.79f + lift, yD = Hd * 0.705f + lift, xD = Wd * 0.43f;
        Path lp = gooBottom(Wd, Hd, yC, xD, yD, rr, f);
        p.setColor(0xFFFFFFFF);
        p.setShader(new LinearGradient(0, yD, 0, Hd, 0xFF3C3835, 0xFF54565C, Shader.TileMode.CLAMP));
        c.drawPath(lp, p);
        p.setShader(null);
        String tag = "Aura Launcher";
        text(c, tag, (xD + Wd) / 2f + Wd * 0.02f, yD + Wd * 0.12f, Wd * 0.03f, m7, al(0xFFF3F3F3, e3), Paint.Align.CENTER, Wd - xD - Wd * 0.1f);
        RectF bp0 = new RectF(Wd * 0.06f, Hd * 0.705f + lift * 0.6f, Wd * 0.363f, Hd * 0.754f + lift * 0.6f);
        p.setColor(al(dt.batt <= 15 && !dt.charging ? 0xFFB5443C : 0xFF6F6C67, e3));
        c.drawRoundRect(bp0, bp0.height() / 2f, bp0.height() / 2f, p);
        text(c, dt.batt + "%" + (dt.charging ? " ⚡" : ""), bp0.left + Wd * 0.044f, bp0.centerY() + Wd * 0.014f, Wd * 0.04f, m7, al(0xFFFFFFFF, e3), Paint.Align.LEFT, bp0.width() * 0.84f);
        v.reg(bp0.left, bp0.top, bp0.right, bp0.bottom, HomeStylesView.A_BATT);

        float dockB = Math.min(Hd * 0.94f, Hd - B - s(10));
        RectF dk = new RectF(Wd * 0.065f, dockB - Hd * 0.094f, Wd * 0.935f, dockB);
        dk.offset(0, lift * 0.5f);
        p.setColor(al(0xFF515151, e3));
        c.drawRoundRect(dk, dk.height() / 2f, dk.height() / 2f, p);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(s(1));
        p.setColor(0xFFFFFFFF);
        p.setShader(new LinearGradient(0, dk.top, 0, dk.bottom, al(0x40FFFFFF, e3), al(0x08FFFFFF, e3), Shader.TileMode.CLAMP));
        c.drawRoundRect(dk, dk.height() / 2f, dk.height() / 2f, p);
        p.setShader(null);
        p.setStyle(Paint.Style.FILL);
        int n = 5;
        float step = (dk.width() - Wd * 0.08f) / n;
        for (int i = 0; i < n; i++) {
            float ax = dk.left + Wd * 0.04f + step * (i + 0.5f);
            float ei = Math.max(0f, Math.min(1f, e3 * 1.5f - i * 0.08f));
            v.appGlyph(c, i, ax, dk.centerY() + (1f - ei) * s(10), Wd * 0.082f, al(i == n / 2 ? 0xFFF2A81C : 0xFFEDEDED, ei));
        }
    }

    /** Amarillo de arriba: franja a lo ancho + lengüeta izquierda, con un filete cóncavo donde se juntan. */
    private static Path gooTop(float w, float yA, float xB, float yB, float rr, float f) {
        Path a = new Path(), b = new Path(), k = new Path(), cir = new Path();
        float big = rr * 3;
        a.addRoundRect(new RectF(0, -big, w, yA), new float[]{0, 0, 0, 0, rr, rr, 0, 0}, Path.Direction.CW);
        b.addRoundRect(new RectF(0, -big, xB, yB), new float[]{0, 0, 0, 0, rr, rr, rr, rr}, Path.Direction.CW);
        a.op(b, Path.Op.UNION);
        k.addRect(xB, yA, xB + f, yA + f, Path.Direction.CW);
        cir.addCircle(xB + f, yA + f, f, Path.Direction.CW);
        k.op(cir, Path.Op.DIFFERENCE);
        a.op(k, Path.Op.UNION);
        return a;
    }

    /** Panel de abajo: franja a lo ancho + pestaña derecha más alta, con el mismo filete. */
    private static Path gooBottom(float w, float h, float yC, float xD, float yD, float rr, float f) {
        Path a = new Path(), b = new Path(), k = new Path(), cir = new Path();
        float big = rr * 3;
        a.addRoundRect(new RectF(0, yC, w, h + big), new float[]{rr, rr, 0, 0, 0, 0, 0, 0}, Path.Direction.CW);
        b.addRoundRect(new RectF(xD, yD, w, h + big), new float[]{rr, rr, 0, 0, 0, 0, 0, 0}, Path.Direction.CW);
        a.op(b, Path.Op.UNION);
        k.addRect(xD - f, yC - f, xD, yC, Path.Direction.CW);
        cir.addCircle(xD - f, yC - f, f, Path.Direction.CW);
        k.op(cir, Path.Op.DIFFERENCE);
        a.op(k, Path.Op.UNION);
        return a;
    }

    /** Tarjeta con velo dorado arriba que baja a gris. */
    private static void goldCard(Canvas c, RectF box, float rad, float e) {
        p.setColor(0xFFFFFFFF);
        p.setShader(new LinearGradient(0, box.top, 0, box.bottom, al(0x5CF1B00C, e), al(0x2BFFFFFF, e), Shader.TileMode.CLAMP));
        c.drawRoundRect(box, rad, rad, p);
        p.setShader(null);
    }

    private static void mediaNote(Canvas c, float cx, float cy, float sz, int col) {
        p.setColor(col);
        c.drawCircle(cx - sz * 0.2f, cy + sz * 0.32f, sz * 0.2f, p);
        c.drawRect(cx - sz * 0.02f, cy - sz * 0.5f, cx + sz * 0.06f, cy + sz * 0.32f, p);
        c.drawRect(cx - sz * 0.02f, cy - sz * 0.5f, cx + sz * 0.38f, cy - sz * 0.38f, p);
    }

    private static void darkGlass(Canvas c, RectF box, float rad, float e) {
        p.setColor(0xFFFFFFFF);
        p.setShader(new LinearGradient(box.left, box.top, box.right, box.bottom, al(0x2BFFFFFF, e), al(0x12FFFFFF, e), Shader.TileMode.CLAMP));
        c.drawRoundRect(box, rad, rad, p);
        p.setShader(null);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(Math.max(1f, s(1f)));
        p.setColor(0xFFFFFFFF);
        p.setShader(new LinearGradient(box.left, box.top, box.left, box.bottom, al(0x40FFFFFF, e), al(0x0DFFFFFF, e), Shader.TileMode.CLAMP));
        c.drawRoundRect(box, rad, rad, p);
        p.setShader(null);
        p.setStyle(Paint.Style.FILL);
    }

    /** Suelta los bitmaps guardados (al salir del inicio o con poca memoria). */
    static void trim() {
        if (glassBg != null) glassBg.recycle();
        if (glassBlur != null) glassBlur.recycle();
        glassBg = glassBlur = null;
        glassKey = "";
    }
}
