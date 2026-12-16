package com.aura.launcher;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffColorFilter;
import android.graphics.RectF;
import android.graphics.Shader;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.util.ArrayList;
import java.util.HashMap;

/**
 * Paquete de íconos mínimos de Aura. Los glifos son vectores (Phosphor Icons, licencia MIT, y
 * Simple Icons, CC0) guardados en assets/icons/pack.txt junto con las reglas que relacionan cada
 * app con su glifo. Se dibujan como botón blanco redondo con glifo azul pizarra y sombra larga
 * suave, o solo el glifo (relleno o de línea) cuando el diseño ya trae su propio fondo.
 */
final class IconPack {
    private IconPack() {
    }

    /** Azul pizarra de los glifos sobre el botón blanco. */
    static final int INK = 0xFF233343;

    private static Context app;
    private static boolean loaded;
    private static final HashMap<String, String[]> raw = new HashMap<>();
    private static final HashMap<String, Path> paths = new HashMap<>();
    private static final ArrayList<String[]> rules = new ArrayList<>();
    private static final HashMap<Integer, String> cats = new HashMap<>();
    private static final HashMap<String, String> keys = new HashMap<>();

    private static final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
    private static final Paint sh = new Paint(Paint.ANTI_ALIAS_FLAG);
    private static final Paint bmp = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    private static final Path tmp = new Path();
    private static final Matrix mx = new Matrix();
    private static final RectF rf = new RectF();
    private static PorterDuffColorFilter inkF;
    private static int inkFCol;
    /** Degradado del disco en espacio unitario; se lleva a cada botón con una matriz (sin crear objetos al dibujar). */
    private static final LinearGradient face = new LinearGradient(0.7f, -0.7f, -0.7f, 0.7f, 0xFFFFFFFF, 0xFFE8EBEF, Shader.TileMode.CLAMP);
    private static final Matrix fm = new Matrix();

    static void init(Context c) {
        if (app == null && c != null) app = c.getApplicationContext();
        Fx.init(c);
    }

    private static synchronized void load() {
        if (loaded || app == null) return;
        loaded = true;
        InputStream in = null;
        try {
            in = app.getAssets().open("icons/pack.txt");
            BufferedReader br = new BufferedReader(new InputStreamReader(in, "UTF-8"));
            String ln;
            while ((ln = br.readLine()) != null) {
                if (ln.isEmpty() || ln.charAt(0) == '#') continue;
                String[] f = ln.split("\t");
                if (f[0].equals("G") && f.length >= 4) raw.put(f[1], new String[]{f[2], f[3]});
                else if (f[0].equals("R") && f.length >= 3) {
                    for (String pt : f[1].split("\\|")) if (!pt.isEmpty()) rules.add(new String[]{pt, f[2]});
                } else if (f[0].equals("C") && f.length >= 3) cats.put(Integer.parseInt(f[1]), f[2]);
            }
        } catch (Throwable ignored) {
        } finally {
            try {
                if (in != null) in.close();
            } catch (Exception ignored) {
            }
        }
    }

    /** Glifo propio para una app según su paquete y nombre; null si el paquete no lo tiene. */
    static synchronized String key(String pkg, String label) {
        load();
        String hay = " " + (pkg == null ? "" : pkg.toLowerCase()) + " " + (label == null ? "" : label.toLowerCase()) + " ";
        String k = keys.get(hay);
        if (k == null) {
            k = "";
            for (String[] r : rules)
                if (hay.contains(r[0])) {
                    k = r[1];
                    break;
                }
            keys.put(hay, k);
        }
        return k.isEmpty() || !raw.containsKey(k) ? null : k;
    }

    /** Glifo genérico para la categoría de Android de la app (juego, música, video…). */
    static synchronized String catKey(int cat) {
        load();
        String k = cats.get(cat);
        return k != null && raw.containsKey(k) ? k : null;
    }

    private static Path path(String key, boolean line) {
        String ck = line ? key + "#l" : key;
        Path p = paths.get(ck);
        if (p != null) return p;
        String[] r = raw.get(key);
        if (r == null) return null;
        p = parse(line ? r[1] : r[0]);
        paths.put(ck, p);
        return p;
    }

    private static Path parse(String s) {
        Path p = new Path();
        float[] v = new float[6];
        int n = s.length(), i = 0;
        while (i < n) {
            char ch = s.charAt(i++);
            if (ch == 'Z') {
                p.close();
                continue;
            }
            int need = ch == 'C' ? 6 : ch == 'Q' ? 4 : ch == 'M' || ch == 'L' ? 2 : 0;
            if (need == 0) continue;
            for (int k = 0; k < need; k++) {
                while (i < n && s.charAt(i) == ' ') i++;
                boolean neg = i < n && s.charAt(i) == '-';
                if (neg) i++;
                int val = 0;
                while (i < n && s.charAt(i) >= '0' && s.charAt(i) <= '9') val = val * 10 + (s.charAt(i++) - '0');
                v[k] = neg ? -val : val;
            }
            if (ch == 'M') p.moveTo(v[0], v[1]);
            else if (ch == 'L') p.lineTo(v[0], v[1]);
            else if (ch == 'C') p.cubicTo(v[0], v[1], v[2], v[3], v[4], v[5]);
            else p.quadTo(v[0], v[1], v[2], v[3]);
        }
        return p;
    }

    /** Solo el glifo, centrado en (cx, cy) dentro de un cuadro de lado s. */
    static synchronized boolean glyph(Canvas c, String key, boolean line, float cx, float cy, float s, int col) {
        if (key == null) return false;
        load();
        Path p = path(key, line);
        if (p == null) return false;
        float k = s / 1000f;
        mx.setScale(k, k);
        mx.postTranslate(cx - s / 2f, cy - s / 2f);
        p.transform(mx, tmp);
        fill.setShader(null);
        fill.setStyle(Paint.Style.FILL);
        fill.setColor(col);
        c.drawPath(tmp, fill);
        return true;
    }

    /** Disco blanco con sombra larga y suave hacia abajo a la izquierda. r = radio. */
    static synchronized void disk(Canvas c, float cx, float cy, float r) {
        sh.setShader(null);
        sh.setStyle(Paint.Style.FILL);
        for (int k = 16; k >= 1; k--) {
            float t = k / 16f, off = r * 1.1f * t;
            sh.setColor(Math.round(255 * 0.032f * (1f - t * 0.7f)) << 24);
            c.drawCircle(cx - off * 0.7f, cy + off * 0.7f, r * (0.98f + 0.05f * t), sh);
        }
        sh.setColor(0x24000000);
        c.drawCircle(cx - r * 0.03f, cy + r * 0.05f, r * 1.015f, sh);
        sh.setColor(0xFFFFFFFF);
        fm.setScale(r, r);
        fm.postTranslate(cx, cy);
        face.setLocalMatrix(fm);
        sh.setShader(face);
        c.drawCircle(cx, cy, r, sh);
        sh.setShader(null);
        sh.setStyle(Paint.Style.STROKE);
        sh.setStrokeWidth(Math.max(1f, r * 0.03f));
        sh.setColor(0x14000000);
        c.drawCircle(cx, cy, r - sh.getStrokeWidth() / 2f, sh);
        sh.setStyle(Paint.Style.FILL);
    }

    /**
     * Botón completo de una app: disco blanco y glifo. Orden: glifo del paquete, símbolo monocromo
     * de la propia app, glifo de su categoría y, al final, su inicial.
     */
    static synchronized void button(Canvas c, String pkg, String label, int cat, Bitmap mono, boolean isMono,
                                    float cx, float cy, float d) {
        disk(c, cx, cy, d / 2f);
        mark(c, pkg, label, cat, mono, isMono, false, cx, cy, d * 0.56f, INK);
    }

    /** Solo el símbolo de la app (para baldosas o fondos de color propios del diseño). */
    static synchronized void mark(Canvas c, String pkg, String label, int cat, Bitmap mono, boolean isMono,
                                  boolean line, float cx, float cy, float s, int col) {
        if (glyph(c, key(pkg, label), line, cx, cy, s, col)) return;
        if (mono != null && isMono) {
            float h = s * 0.5f;
            rf.set(cx - h, cy - h, cx + h, cy + h);
            if (inkF == null || inkFCol != col) {
                inkF = new PorterDuffColorFilter(col | 0xFF000000, PorterDuff.Mode.SRC_IN);
                inkFCol = col;
            }
            bmp.setColorFilter(inkF);
            bmp.setAlpha(col >>> 24);
            c.drawBitmap(mono, null, rf, bmp);
            bmp.setColorFilter(null);
            bmp.setAlpha(255);
            return;
        }
        if (glyph(c, catKey(cat), line, cx, cy, s, col)) return;
        String l = label == null || label.trim().isEmpty() ? "·" : label.trim().substring(0, 1).toUpperCase();
        fill.setShader(null);
        fill.setStyle(Paint.Style.FILL);
        fill.setColor(col);
        fill.setTypeface(Fx.f("montserrat_700"));
        fill.setTextSize(s * 0.78f);
        fill.setTextAlign(Paint.Align.CENTER);
        c.drawText(l, cx, cy + s * 0.28f, fill);
    }
}
