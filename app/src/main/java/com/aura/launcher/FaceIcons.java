package com.aura.launcher;

import android.content.Context;
import android.content.SharedPreferences;
import android.content.res.Resources;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffXfermode;
import android.graphics.RectF;
import android.graphics.drawable.Drawable;
import android.util.LruCache;

import java.io.File;
import java.io.FileOutputStream;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;

/**
 * Íconos propios de cada carátula de inicio: tamaño, aspecto (Aura, originales a color o un paquete
 * instalado de otra app) y un ícono distinto por acceso (imagen de tu galería, un dibujo del paquete
 * o el original). Todo se guarda por carátula, así cada inicio tiene su propio juego.
 *
 * Preferencias: fiSz{st} tamaño en %, fiLook{st} 0 Aura · 1 originales · 2 paquete, fiPack{st} paquete,
 * fi_{st}_{i} "" | "file" | "orig" | "pack:{paquete}|{dibujo}".
 */
final class FaceIcons {
    private FaceIcons() {
    }

    static final String[] LOOKS = {"Aura", "Originales", "Paquete"};

    static int size(SharedPreferences p, int st) {
        return p.getInt("fiSz" + st, 100);
    }

    static int look(SharedPreferences p, int st) {
        return p.getInt("fiLook" + st, 0);
    }

    static String pack(SharedPreferences p, int st) {
        return p.getString("fiPack" + st, "");
    }

    static String slot(SharedPreferences p, int st, int i) {
        return p.getString("fi_" + st + "_" + i, "");
    }

    static File file(Context c, int st, int i) {
        return new File(new File(c.getFilesDir(), "faceicons"), st + "_" + i + ".png");
    }

    /** Guarda la imagen de la galería para un acceso (cuadrada, al centro, 192 px). */
    static boolean saveFile(Context c, int st, int i, Bitmap src) {
        try {
            int s = Math.min(src.getWidth(), src.getHeight());
            Bitmap sq = Bitmap.createBitmap(src, (src.getWidth() - s) / 2, (src.getHeight() - s) / 2, s, s);
            Bitmap sc = Bitmap.createScaledBitmap(sq, 192, 192, true);
            File f = file(c, st, i);
            //noinspection ResultOfMethodCallIgnored
            f.getParentFile().mkdirs();
            FileOutputStream os = new FileOutputStream(f);
            sc.compress(Bitmap.CompressFormat.PNG, 100, os);
            os.close();
            if (sc != sq) sc.recycle();
            if (sq != src) sq.recycle();
            Hub.prefs(c).edit().putString("fi_" + st + "_" + i, "file").apply();
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    static void reset(Context c, int st, int i) {
        //noinspection ResultOfMethodCallIgnored
        file(c, st, i).delete();
        Hub.prefs(c).edit().remove("fi_" + st + "_" + i).apply();
    }

    /** Borra todo lo propio de una carátula. */
    static void resetAll(Context c, int st, int n) {
        SharedPreferences.Editor e = Hub.prefs(c).edit().remove("fiSz" + st).remove("fiLook" + st).remove("fiPack" + st);
        for (int i = 0; i < n; i++) {
            e.remove("fi_" + st + "_" + i);
            //noinspection ResultOfMethodCallIgnored
            file(c, st, i).delete();
        }
        e.apply();
    }

    /**
     * Ícono propio del acceso, o null si va el del paquete mínimo de Aura. Llamar fuera del hilo
     * principal: lee archivos y paquetes.
     */
    static Bitmap resolve(Context c, int st, int i, AppInfo a, int px) {
        SharedPreferences p = Hub.prefs(c);
        String o = slot(p, st, i);
        try {
            if ("file".equals(o)) {
                File f = file(c, st, i);
                Bitmap b = f.exists() ? BitmapFactory.decodeFile(f.getPath()) : null;
                if (b != null) {
                    Bitmap out = shaped(b, px);
                    b.recycle();
                    return out;
                }
            } else if (o.startsWith("pack:")) {
                String[] pr = o.substring(5).split("\\|", 2);
                if (pr.length == 2) {
                    Bitmap b = packIcon(c, pr[0], pr[1], px);
                    if (b != null) return b;
                }
            } else if ("orig".equals(o) && a != null) {
                return IconCache.plain(a, px, IconCache.SQUIRCLE);
            }
            if (a == null) return null;
            int lk = look(p, st);
            if (lk == 1) return IconCache.plain(a, px, IconCache.SQUIRCLE);
            if (lk == 2) {
                String pk = pack(p, st);
                String n = pk.isEmpty() ? null : nameFor(c, pk, a);
                if (n != null) {
                    Bitmap b = packIcon(c, pk, n, px);
                    if (b != null) return b;
                }
                // si el paquete no trae esta app, el original a color para que no quede mezclado
                return IconCache.plain(a, px, IconCache.SQUIRCLE);
            }
        } catch (Throwable ignored) {
        }
        return null;
    }

    private static Bitmap shaped(Bitmap src, int s) {
        Bitmap out = Bitmap.createBitmap(s, s, Bitmap.Config.ARGB_8888);
        Canvas cv = new Canvas(out);
        cv.drawBitmap(src, null, new RectF(0, 0, s, s), new Paint(Paint.FILTER_BITMAP_FLAG | Paint.ANTI_ALIAS_FLAG));
        IconCache.cut(cv, IconCache.path(IconCache.SQUIRCLE, s));
        return out;
    }

    // ───────── paquetes de íconos de otras apps (formato appfilter.xml) ─────────

    private static String idxPkg = "";
    private static Resources idxRes;
    private static HashMap<String, String> idxComp, idxByPkg;
    private static ArrayList<String> idxNames;
    private static final LruCache<String, Bitmap> thumbs = new LruCache<String, Bitmap>(3 * 1024) {
        @Override
        protected int sizeOf(String k, Bitmap b) {
            return b.getByteCount() / 1024;
        }
    };

    private static synchronized boolean index(Context c, String pkg) {
        if (pkg.equals(idxPkg) && idxComp != null) return idxRes != null;
        idxPkg = pkg;
        idxRes = null;
        idxComp = new HashMap<>();
        idxByPkg = new HashMap<>();
        idxNames = new ArrayList<>();
        thumbs.evictAll();
        LinkedHashSet<String> all = new LinkedHashSet<>();
        try {
            Resources res = c.getPackageManager().getResourcesForApplication(pkg);
            org.xmlpull.v1.XmlPullParser xp;
            int id = res.getIdentifier("appfilter", "xml", pkg);
            if (id != 0) xp = res.getXml(id);
            else {
                xp = android.util.Xml.newPullParser();
                xp.setInput(res.getAssets().open("appfilter.xml"), "UTF-8");
            }
            java.util.regex.Pattern cp = java.util.regex.Pattern.compile("ComponentInfo\\{([^/}]+)/([^}]*)\\}");
            int ev;
            while ((ev = xp.next()) != org.xmlpull.v1.XmlPullParser.END_DOCUMENT) {
                if (ev != org.xmlpull.v1.XmlPullParser.START_TAG || !"item".equals(xp.getName())) continue;
                String cmp = xp.getAttributeValue(null, "component"), dr = xp.getAttributeValue(null, "drawable");
                if (cmp == null || dr == null) continue;
                all.add(dr);
                java.util.regex.Matcher m = cp.matcher(cmp);
                if (!m.find()) continue;
                String pk = m.group(1).trim(), cls = m.group(2).trim();
                if (cls.startsWith(".")) cls = pk + cls;
                idxComp.put(pk + "/" + cls, dr);
                if (!idxByPkg.containsKey(pk)) idxByPkg.put(pk, dr);
            }
            idxRes = res;
        } catch (Throwable ignored) {
        }
        idxNames.addAll(all);
        Collections.sort(idxNames);
        return idxRes != null;
    }

    /** Nombre del dibujo que el paquete asigna a la app, o null. */
    static synchronized String nameFor(Context c, String pkg, AppInfo a) {
        if (!index(c, pkg)) return null;
        String n = idxComp.get(a.pkg + "/" + a.cls);
        return n != null ? n : idxByPkg.get(a.pkg);
    }

    /** Todos los dibujos del paquete, sin repetir, en orden. */
    static synchronized List<String> names(Context c, String pkg) {
        index(c, pkg);
        return new ArrayList<>(idxNames);
    }

    static Bitmap packIcon(Context c, String pkg, String name, int px) {
        String k = pkg + "|" + name + "|" + px;
        Bitmap hit = thumbs.get(k);
        if (hit != null && !hit.isRecycled()) return hit;
        Drawable d;
        synchronized (FaceIcons.class) {
            if (!index(c, pkg)) return null;
            int id = idxRes.getIdentifier(name, "drawable", pkg);
            if (id == 0) id = idxRes.getIdentifier(name, "mipmap", pkg);
            if (id == 0) return null;
            try {
                d = idxRes.getDrawableForDensity(id, android.util.DisplayMetrics.DENSITY_XXHIGH, null);
            } catch (Throwable t) {
                return null;
            }
        }
        if (d == null) return null;
        Bitmap out = Bitmap.createBitmap(px, px, Bitmap.Config.ARGB_8888);
        d.setBounds(0, 0, px, px);
        d.draw(new Canvas(out));
        if (px <= 160) thumbs.put(k, out);
        return out;
    }

    /** Nombre legible de un dibujo del paquete: "whatsapp_business" → "Whatsapp business". */
    static String pretty(String n) {
        String s = n.replace('_', ' ').trim();
        return s.isEmpty() ? n : Character.toUpperCase(s.charAt(0)) + s.substring(1);
    }
}
