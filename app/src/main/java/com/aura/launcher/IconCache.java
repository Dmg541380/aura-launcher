package com.aura.launcher;

import android.content.ComponentName;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffColorFilter;
import android.graphics.PorterDuffXfermode;
import android.graphics.RectF;
import android.graphics.drawable.AdaptiveIconDrawable;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.util.LruCache;
import android.widget.ImageView;

import java.io.File;
import java.io.FileOutputStream;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Íconos con forma (redondo por defecto) guardados en una caché con límite de memoria.
 * No se guardan los Drawable originales: se cargan, se recortan y se sueltan.
 */
final class IconCache {
    private IconCache() {
    }

    static final int CIRCLE = 0, SQUIRCLE = 1, ROUNDED = 2, DROP = 3, ORIGINAL = 4, HEX = 5, FLOWER = 6, LEAF = 7, PEBBLE = 8;
    /** Formas que ofrece el estudio, en orden. */
    static final int[] SHAPES = {CIRCLE, SQUIRCLE, ROUNDED, DROP, LEAF, HEX, FLOWER, PEBBLE};
    static final String[] SHAPE_NAMES = {"Círculo", "Squircle", "Cuadro suave", "Gota", "Hoja", "Hexágono", "Flor", "Guijarro"};

    private static final Handler main = new Handler(Looper.getMainLooper());
    private static final ExecutorService ex = Executors.newFixedThreadPool(2);
    private static final LruCache<String, Bitmap> lru = new LruCache<String, Bitmap>(
            (int) Math.max(6 * 1024, Math.min(16 * 1024, Runtime.getRuntime().maxMemory() / 1024 / 16))) {
        @Override
        protected int sizeOf(String k, Bitmap b) {
            return b.getByteCount() / 1024;
        }
    };
    static int shape = CIRCLE;

    // Estudio de íconos
    static final int ST_CLEAN = 0, ST_GLASS = 1, ST_PASTEL = 2, ST_MONO = 3, ST_NEON = 4, ST_BUTTON = 5, ST_CIRCO = 6, ST_APPSTRACT = 7, ST_PACK = 8, ST_BUBBLE = 9, ST_NEU = 10, ST_LIQUID = 11;
    static final String[] STYLE_NAMES = {"Limpio", "Aero Glass", "Pastel", "Mono", "Neón", "Botón", "Circo", "Appstract", "Paquete instalado", "Burbuja de luz", "Mínimo blanco", "Cristal iOS"};
    /** Paquete de íconos instalado elegido (paquete Android), "" = ninguno. */
    static String packPkg = "";
    static int style = ST_CIRCO;
    static float scale = 1f;
    static boolean labels = true;
    static Context app;
    private static Drawable placeholder;

    static void init(Context c) {
        app = c.getApplicationContext();
        IconPack.init(app);
        shape = Hub.prefs(c).getInt("iconShape", CIRCLE);
        packPkg = Hub.prefs(c).getString("iconPack", "");
        android.content.SharedPreferences sp = Hub.prefs(app);
        if (!sp.getBoolean("bubbleV1", false)) {
            // acabado minimalista "burbuja de luz" para todas las apps
            sp.edit().putInt("iconStyle", ST_BUBBLE).putBoolean("bubbleV1", true).putBoolean("aeroV1", true).putBoolean("circoV1", true).apply();
        }
        if (!sp.getBoolean("aeroV1", false)) {
            // acabado Aero Glass para todo: burbuja de vidrio con la ilustración Circo dentro
            sp.edit().putInt("iconStyle", ST_GLASS).putBoolean("aeroV1", true).putBoolean("circoV1", true).apply();
        }
        if (!sp.getBoolean("circoV1", false)) {
            // paquete Circo como acabado por defecto
            sp.edit().putInt("iconStyle", ST_CIRCO).putBoolean("circoV1", true).putBoolean("btnStyleV1", true).apply();
        }
        style = sp.getInt("iconStyle", ST_CIRCO);
        if (style < 0 || style >= STYLE_NAMES.length) style = ST_CIRCO;
        scale = sp.getInt("iconScale", 100) / 100f;
        labels = sp.getBoolean("iconLabels", true);
        GradientDrawable g = new GradientDrawable();
        g.setShape(GradientDrawable.OVAL);
        g.setColor(0x1FFFFFFF);
        placeholder = g;
    }

    static void setShape(int s) {
        shape = s;
        Hub.prefs(app).edit().putInt("iconShape", s).apply();
        lru.evictAll();
    }

    static void trim() {
        lru.trimToSize(lru.maxSize() / 3);
    }

    static void clear() {
        lru.evictAll();
    }

    static int size() {
        return Math.round(56 * app.getResources().getDisplayMetrics().density);
    }

    static void setStyle(int st) {
        style = st;
        Hub.prefs(app).edit().putInt("iconStyle", st).apply();
        lru.evictAll();
    }

    static void setScale(int pct) {
        scale = pct / 100f;
        Hub.prefs(app).edit().putInt("iconScale", pct).apply();
    }

    static void setLabels(boolean on) {
        labels = on;
        Hub.prefs(app).edit().putBoolean("iconLabels", on).apply();
    }

    private static String key(AppInfo a) {
        return a.key() + "#" + shape + "#" + style + (style == ST_PACK ? "#" + packPkg : "");
    }

    static Bitmap peek(AppInfo a) {
        return lru.get(key(a));
    }

    interface Done {
        void on(Bitmap b);
    }

    /** Pone el ícono en un ImageView (sin bloquear la pantalla). */
    static void into(final ImageView iv, final AppInfo a) {
        if (a == null) {
            iv.setImageDrawable(null);
            iv.setTag(null);
            return;
        }
        final String k = key(a);
        iv.setTag(k);
        Bitmap b = lru.get(k);
        if (b != null) {
            iv.setImageBitmap(b);
            return;
        }
        iv.setImageDrawable(placeholder);
        get(a, bm -> {
            if (k.equals(iv.getTag()) && bm != null) iv.setImageBitmap(bm);
        });
    }

    static void get(final AppInfo a, final Done cb) {
        final String k = key(a);
        Bitmap b = lru.get(k);
        if (b != null) {
            cb.on(b);
            return;
        }
        ex.execute(() -> {
            Bitmap bm = render(a, size(), shape);
            if (bm != null) lru.put(k, bm);
            main.post(() -> cb.on(bm));
        });
    }

    /** Ícono original de la app, a color, sin acabado (para las carátulas que muestran íconos reales). */
    static void original(final AppInfo a, final int px, final Done cb) {
        final String k = "orig:" + a.pkg + ":" + px;
        Bitmap b = lru.get(k);
        if (b != null) {
            cb.on(b);
            return;
        }
        ex.execute(() -> {
            Bitmap bm = null;
            try {
                bm = renderBase(a, px, ORIGINAL);
            } catch (Throwable ignored) {
            }
            if (bm != null) lru.put(k, bm);
            final Bitmap out = bm;
            main.post(() -> cb.on(out));
        });
    }

    /** Ícono a color recortado en círculo, sin acabado (burbujas del cajón tipo reloj). */
    static void circle(final AppInfo a, final int px, final Done cb) {
        final String k = "circ:" + a.key() + ":" + px;
        Bitmap b = lru.get(k);
        if (b != null) {
            cb.on(b);
            return;
        }
        ex.execute(() -> {
            Bitmap bm = null;
            try {
                bm = renderBase(a, px, CIRCLE);
            } catch (Throwable ignored) {
            }
            if (bm != null) lru.put(k, bm);
            final Bitmap out = bm;
            main.post(() -> cb.on(out));
        });
    }

    /**
     * Burbuja para el cajón circular: el ícono con tu forma y tu acabado. Si la forma es "original", se recorta en
     * squircle para que siga siendo burbuja.
     */
    static void bubble(final AppInfo a, final int px, final Done cb) {
        final String k = "bub:" + key(a) + ":" + px;
        Bitmap b = lru.get(k);
        if (b != null) {
            cb.on(b);
            return;
        }
        ex.execute(() -> {
            Bitmap bm = null;
            try {
                bm = shape == ORIGINAL ? renderBase(a, px, SQUIRCLE) : render(a, px, shape);
            } catch (Throwable ignored) {
            }
            if (bm != null) lru.put(k, bm);
            final Bitmap out = bm;
            main.post(() -> cb.on(out));
        });
    }

    /** Forma con la que se recorta la burbuja del cajón circular. */
    static int bubbleShape() {
        return shape == ORIGINAL ? SQUIRCLE : shape;
    }

    /** Ícono con un acabado fijo, sin importar el acabado general (el dock siempre va en vidrio). */
    static void getStyled(final AppInfo a, final int st, final Done cb) {
        final String k = a.key() + "#" + shape + "#fixed" + st;
        Bitmap b = lru.get(k);
        if (b != null) {
            cb.on(b);
            return;
        }
        ex.execute(() -> {
            Bitmap bm = null;
            Bitmap base = renderBase(a, size(), CIRCLE);
            if (base != null) {
                try {
                    bm = stylize(base, a, size(), st);
                    if (bm != base) base.recycle();
                    bm = reshape(bm, size(), shape);
                } catch (Throwable t) {
                    bm = base;
                }
            }
            if (bm != null) lru.put(k, bm);
            final Bitmap out = bm;
            main.post(() -> cb.on(out));
        });
    }

    static final java.util.Set<String> monoKeys = java.util.Collections.synchronizedSet(new java.util.HashSet<>());

    /** ¿La versión plana de este ícono es un glifo monocromo real (y no el ícono a color)? */
    static boolean isMono(AppInfo a, int px) {
        return monoKeys.contains(a.pkg + "#mono" + px);
    }

    /** Versión blanca y plana del ícono (para el panel de IA). */
    static void mono(final AppInfo a, final int px, final Done cb) {
        final String k = a.pkg + "#mono" + px;
        Bitmap b = lru.get(k);
        if (b != null) {
            cb.on(b);
            return;
        }
        ex.execute(() -> {
            Bitmap bm = null;
            try {
                Drawable d = app.getPackageManager().getActivityIcon(new ComponentName(a.pkg, a.cls));
                if (Build.VERSION.SDK_INT >= 33 && d instanceof AdaptiveIconDrawable
                        && ((AdaptiveIconDrawable) d).getMonochrome() != null) {
                    Drawable m = ((AdaptiveIconDrawable) d).getMonochrome();
                    bm = Bitmap.createBitmap(px, px, Bitmap.Config.ARGB_8888);
                    Canvas c = new Canvas(bm);
                    int o = px / 4;
                    m.setBounds(-o, -o, px + o, px + o);
                    m.setColorFilter(new PorterDuffColorFilter(Color.WHITE, PorterDuff.Mode.SRC_IN));
                    m.draw(c);
                    monoKeys.add(k);
                } else {
                    bm = render(a, px, CIRCLE);
                }
            } catch (Exception ignored) {
            }
            if (bm != null) lru.put(k, bm);
            final Bitmap out = bm;
            main.post(() -> cb.on(out));
        });
    }

    static File customFile(AppInfo a) {
        File dir = new File(app.getFilesDir(), "icons");
        return new File(dir, Integer.toHexString(a.key().hashCode()) + ".png");
    }

    static boolean hasCustom(AppInfo a) {
        return customFile(a).exists();
    }

    /** Guarda una imagen elegida por el usuario como ícono (recortada al centro). */
    static boolean saveCustom(AppInfo a, Bitmap src) {
        try {
            int s = Math.min(src.getWidth(), src.getHeight());
            Bitmap sq = Bitmap.createBitmap(src, (src.getWidth() - s) / 2, (src.getHeight() - s) / 2, s, s);
            Bitmap sc = Bitmap.createScaledBitmap(sq, 192, 192, true);
            File f = customFile(a);
            //noinspection ResultOfMethodCallIgnored
            f.getParentFile().mkdirs();
            FileOutputStream os = new FileOutputStream(f);
            sc.compress(Bitmap.CompressFormat.PNG, 100, os);
            os.close();
            lru.evictAll();
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    static void removeCustom(AppInfo a) {
        //noinspection ResultOfMethodCallIgnored
        customFile(a).delete();
        lru.evictAll();
    }

    /** Ícono a todo color con la forma pedida, sin acabado (editor de íconos por carátula). */
    static Bitmap plain(AppInfo a, int s, int shp) {
        return renderBase(a, s, shp);
    }

    static Bitmap render(AppInfo a, int s, int shp) {
        if (shp == ORIGINAL) return renderBase(a, s, ORIGINAL);
        Bitmap base = renderBase(a, s, CIRCLE);
        if (base == null) return null;
        try {
            Bitmap out = stylize(base, a, s, style);
            if (out != base) base.recycle();
            return reshape(out, s, shp);
        } catch (Throwable t) {
            return base;
        }
    }

    /** Vista previa de un estilo (para el estudio). */
    static Bitmap preview(AppInfo a, int s, int st) {
        return preview(a, s, st, CIRCLE);
    }

    static Bitmap preview(AppInfo a, int s, int st, int shp) {
        Bitmap base = renderBase(a, s, CIRCLE);
        if (base == null) return null;
        try {
            Bitmap out = stylize(base, a, s, st);
            if (out != base) base.recycle();
            return reshape(out, s, shp);
        } catch (Throwable t) {
            return base;
        }
    }

    /**
     * Pasa un ícono redondo a otra forma: rellena la forma con el color del borde del círculo,
     * pone el ícono encima y recorta. Así sirve para todos los acabados.
     */
    static Bitmap reshape(Bitmap round, int s, int shp) {
        if (round == null || shp == CIRCLE || shp == ORIGINAL) return round;
        int w = round.getWidth();
        int edge = round.getPixel(w / 2, Math.max(1, Math.round(w * 0.04f)));
        if (Color.alpha(edge) < 40) edge = round.getPixel(w / 2, Math.round(w * 0.1f));
        if (Color.alpha(edge) < 40) edge = 0x592C4A6E;
        Bitmap out = Bitmap.createBitmap(w, w, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(out);
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
        Path path = path(shp, w);
        p.setColor(edge);
        c.drawPath(path, p);
        // el contenido redondo crece un poco para llenar la forma
        float g = shp == HEX || shp == FLOWER ? 1.0f : 1.06f, o = (w * g - w) / 2f;
        c.drawBitmap(round, null, new RectF(-o, -o, w + o, w + o), p);
        cut(c, path);
        // borde de luz de vidrio
        Paint rim = new Paint(Paint.ANTI_ALIAS_FLAG);
        rim.setStyle(Paint.Style.STROKE);
        float d = app.getResources().getDisplayMetrics().density;
        rim.setStrokeWidth(Math.max(1f, d));
        rim.setShader(new android.graphics.LinearGradient(0, 0, 0, w, 0x99FFFFFF, 0x14FFFFFF, android.graphics.Shader.TileMode.CLAMP));
        c.save();
        c.clipPath(path);
        c.drawPath(path, rim);
        c.restore();
        round.recycle();
        return out;
    }

    static void setPack(String pkg) {
        packPkg = pkg == null ? "" : pkg;
        Hub.prefs(app).edit().putString("iconPack", packPkg).apply();
        packComp = null;
        lru.evictAll();
    }

    // ---------- Paquetes de íconos instalados (formato ADW/Nova: appfilter.xml) ----------

    static final String[] PACK_ACTIONS = {"org.adw.launcher.THEMES", "com.novalauncher.THEME",
            "com.teslacoilsw.launcher.THEME", "com.gau.go.launcherex.theme", "com.anddoes.launcher.THEME",
            "com.fede.launcher.THEME_ICONPACK", "net.oneplus.launcher.icons.ACTION_PICK_ICON"};

    /** Paquetes de íconos instalados: [paquete, nombre]. */
    static java.util.List<String[]> installedPacks() {
        java.util.LinkedHashMap<String, String> m = new java.util.LinkedHashMap<>();
        android.content.pm.PackageManager pm = app.getPackageManager();
        for (String act : PACK_ACTIONS) {
            try {
                for (android.content.pm.ResolveInfo ri : pm.queryIntentActivities(new android.content.Intent(act), 0)) {
                    String pk = ri.activityInfo.packageName;
                    if (!m.containsKey(pk)) m.put(pk, String.valueOf(ri.loadLabel(pm)));
                }
            } catch (Exception ignored) {
            }
        }
        java.util.List<String[]> out = new java.util.ArrayList<>();
        for (java.util.Map.Entry<String, String> e : m.entrySet()) out.add(new String[]{e.getKey(), e.getValue()});
        return out;
    }

    private static java.util.HashMap<String, String> packComp, packByPkg;
    private static String packLoaded = "";
    private static android.content.res.Resources packRes;
    private static String packBack;
    private static float packScale = 0.72f;

    private static synchronized boolean loadPack() {
        if (packPkg.isEmpty()) return false;
        if (packComp != null && packLoaded.equals(packPkg)) return packRes != null;
        java.util.HashMap<String, String> comp = new java.util.HashMap<>(), pk = new java.util.HashMap<>();
        packRes = null;
        packBack = null;
        packScale = 0.72f;
        try {
            android.content.res.Resources res = app.getPackageManager().getResourcesForApplication(packPkg);
            org.xmlpull.v1.XmlPullParser xp = null;
            int id = res.getIdentifier("appfilter", "xml", packPkg);
            if (id != 0) xp = res.getXml(id);
            else {
                java.io.InputStream in = res.getAssets().open("appfilter.xml");
                xp = android.util.Xml.newPullParser();
                xp.setInput(in, "UTF-8");
            }
            java.util.regex.Pattern cp = java.util.regex.Pattern.compile("ComponentInfo\\{([^/}]+)/([^}]*)\\}");
            int ev;
            while ((ev = xp.next()) != org.xmlpull.v1.XmlPullParser.END_DOCUMENT) {
                if (ev != org.xmlpull.v1.XmlPullParser.START_TAG) continue;
                String tag = xp.getName();
                if ("item".equals(tag)) {
                    String c = xp.getAttributeValue(null, "component"), dr = xp.getAttributeValue(null, "drawable");
                    if (c == null || dr == null) continue;
                    java.util.regex.Matcher m = cp.matcher(c);
                    if (!m.find()) continue;
                    String pkg = m.group(1).trim(), cls = m.group(2).trim();
                    if (cls.startsWith(".")) cls = pkg + cls;
                    comp.put(pkg + "/" + cls, dr);
                    if (!pk.containsKey(pkg)) pk.put(pkg, dr);
                } else if ("iconback".equals(tag) && packBack == null) {
                    String v = xp.getAttributeValue(null, "img1");
                    if (v == null) v = xp.getAttributeValue(null, "img");
                    packBack = v;
                } else if ("scale".equals(tag)) {
                    try {
                        packScale = Float.parseFloat(xp.getAttributeValue(null, "factor"));
                    } catch (Exception ignored) {
                    }
                }
            }
            packRes = res;
        } catch (Throwable t) {
            packRes = null;
        }
        packComp = comp;
        packByPkg = pk;
        packLoaded = packPkg;
        return packRes != null;
    }

    private static Drawable packDrawable(String name) {
        try {
            int id = packRes.getIdentifier(name, "drawable", packPkg);
            if (id == 0) id = packRes.getIdentifier(name, "mipmap", packPkg);
            if (id == 0) return null;
            return packRes.getDrawableForDensity(id, android.util.DisplayMetrics.DENSITY_XXXHIGH, null);
        } catch (Throwable t) {
            return null;
        }
    }

    /** Ícono del paquete instalado; si la app no está en el paquete, el ícono original sobre su fondo (iconback). */
    private static void drawPack(Canvas c, Bitmap base, AppInfo a, int s) {
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
        Drawable dr = null;
        if (loadPack() && !customFile(a).exists()) {
            String n = packComp.get(a.pkg + "/" + a.cls);
            if (n == null) n = packByPkg.get(a.pkg);
            if (n != null) dr = packDrawable(n);
        }
        if (dr != null) {
            dr.setBounds(0, 0, s, s);
            dr.draw(c);
            return;
        }
        Drawable back = packRes != null && packBack != null ? packDrawable(packBack) : null;
        if (back != null) {
            back.setBounds(0, 0, s, s);
            back.draw(c);
            float g = s * Math.max(0.4f, Math.min(1f, packScale)), o = (s - g) / 2f;
            if (base != null) c.drawBitmap(base, null, new RectF(o, o, o + g, o + g), p);
        } else if (base != null) c.drawBitmap(base, null, new RectF(0, 0, s, s), p);
    }

    // ---------- Appstract (Apache 2.0, github.com/s-anupam/Appstract) ----------

    private static java.util.HashMap<String, String> absComp, absPkg;

    private static synchronized void loadAppstract() {
        if (absComp != null) return;
        java.util.HashMap<String, String> comp = new java.util.HashMap<>(), pk = new java.util.HashMap<>();
        try (java.io.InputStream in = app.getAssets().open("appstract/appfilter.xml")) {
            java.io.ByteArrayOutputStream bo = new java.io.ByteArrayOutputStream();
            byte[] buf = new byte[16384];
            int n;
            while ((n = in.read(buf)) > 0) bo.write(buf, 0, n);
            String xml = bo.toString("UTF-8").replaceAll("(?s)<!--.*?-->", "");
            java.util.regex.Matcher m = java.util.regex.Pattern
                    .compile("component=\"ComponentInfo\\{([^/}]+)/([^}]*)\\}\"\\s+drawable=\"([^\"]+)\"")
                    .matcher(xml);
            java.util.Set<String> have = new java.util.HashSet<>();
            for (String f : app.getAssets().list("appstract")) if (f.endsWith(".png")) have.add(f.substring(0, f.length() - 4));
            while (m.find()) {
                String pkg = m.group(1).trim(), cls = m.group(2).trim(), dr = m.group(3).trim();
                if (!have.contains(dr)) continue;
                if (cls.startsWith(".")) cls = pkg + cls;
                comp.put(pkg + "/" + cls, dr);
                if (!pk.containsKey(pkg)) pk.put(pkg, dr);
            }
        } catch (Exception ignored) {
        }
        absPkg = pk;
        absComp = comp;
    }

    /** Appstract: dibujo abstracto sobre un disco de vidrio oscuro; si no está, el ícono normal más pequeño. */
    private static void drawAppstract(Canvas c, Bitmap base, AppInfo a, int s, float d) {
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
        float h = s / 2f;
        android.graphics.Shader.TileMode CL = android.graphics.Shader.TileMode.CLAMP;
        p.setShader(new android.graphics.LinearGradient(0, 0, 0, s, 0xFF2A3550, 0xFF121826, CL));
        c.drawCircle(h, h, h, p);
        p.setShader(null);
        Bitmap art = null;
        if (!customFile(a).exists()) {
            loadAppstract();
            String n = absComp.get(a.pkg + "/" + a.cls);
            if (n == null) n = absPkg.get(a.pkg);
            if (n != null) {
                try (java.io.InputStream in = app.getAssets().open("appstract/" + n + ".png")) {
                    art = BitmapFactory.decodeStream(in);
                } catch (Exception ignored) {
                }
            }
        }
        float in = s * (art != null ? 0.17f : 0.2f);
        if (art != null) {
            c.drawBitmap(art, null, new RectF(in, in, s - in, s - in), p);
            art.recycle();
        } else if (base != null) c.drawBitmap(base, null, new RectF(in, in, s - in, s - in), p);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(Math.max(1f, d));
        p.setShader(new android.graphics.LinearGradient(0, 0, 0, s, 0x66FFFFFF, 0x0DFFFFFF, CL));
        c.drawCircle(h, h, h - p.getStrokeWidth() / 2f, p);
    }

    private static Bitmap stylize(Bitmap base, AppInfo a, int s, int st) {
        float d = app.getResources().getDisplayMetrics().density;
        Bitmap out = Bitmap.createBitmap(s, s, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(out);
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
        float h = s / 2f;
        int col = a.color != 0 ? a.color : colorOf(base);
        if (st == ST_BUBBLE) {
            drawBubble(c, base, a, s, d);
            return out;
        }
        if (st == ST_CIRCO) {
            drawCirco(c, base, a, s);
            return out;
        }
        if (st == ST_APPSTRACT) {
            drawAppstract(c, base, a, s, d);
            return out;
        }
        if (st == ST_PACK) {
            drawPack(c, base, a, s);
            return out;
        }
        if (st == ST_BUTTON) {
            drawButton(c, base, a, s, d);
            return out;
        }
        if (st == ST_NEU) {
            drawNeu(c, a, s);
            return out;
        }
        if (st == ST_LIQUID) {
            drawLiquid(c, base, a, s, d);
            return out;
        }
        switch (st) {
            case ST_GLASS: {
                drawAero(c, base, a, s, d);
                return out;
            }
            case ST_PASTEL: {
                android.graphics.ColorMatrix cm = new android.graphics.ColorMatrix();
                cm.setSaturation(0.45f);
                p.setColorFilter(new android.graphics.ColorMatrixColorFilter(cm));
                c.drawBitmap(base, 0, 0, p);
                p.setColorFilter(null);
                p.setColor(0x38FFFFFF);
                p.setXfermode(new PorterDuffXfermode(PorterDuff.Mode.SRC_ATOP));
                c.drawRect(0, 0, s, s, p);
                p.setXfermode(null);
                break;
            }
            case ST_MONO: {
                p.setShader(new android.graphics.LinearGradient(0, 0, 0, s, 0xFF2E3546, 0xFF12151D, android.graphics.Shader.TileMode.CLAMP));
                c.drawCircle(h, h, h, p);
                p.setShader(null);
                Bitmap glyph = null;
                try {
                    Drawable dr = app.getPackageManager().getActivityIcon(new ComponentName(a.pkg, a.cls));
                    if (Build.VERSION.SDK_INT >= 33 && dr instanceof AdaptiveIconDrawable
                            && ((AdaptiveIconDrawable) dr).getMonochrome() != null) {
                        Drawable m = ((AdaptiveIconDrawable) dr).getMonochrome();
                        glyph = Bitmap.createBitmap(s, s, Bitmap.Config.ARGB_8888);
                        Canvas gc = new Canvas(glyph);
                        int o = s / 4;
                        m.setBounds(-o, -o, s + o, s + o);
                        m.setColorFilter(new PorterDuffColorFilter(0xFFF4F6FA, PorterDuff.Mode.SRC_IN));
                        m.draw(gc);
                    }
                } catch (Exception ignored) {
                }
                if (glyph != null) {
                    c.drawBitmap(glyph, 0, 0, p);
                    glyph.recycle();
                } else {
                    android.graphics.ColorMatrix cm = new android.graphics.ColorMatrix();
                    cm.setSaturation(0f);
                    p.setColorFilter(new android.graphics.ColorMatrixColorFilter(cm));
                    float in = s * 0.2f;
                    c.drawBitmap(base, null, new RectF(in, in, s - in, s - in), p);
                    p.setColorFilter(null);
                }
                break;
            }
            case ST_NEON: {
                p.setColor(0xFF0C0F16);
                c.drawCircle(h, h, h, p);
                float in = s * 0.17f;
                c.drawBitmap(base, null, new RectF(in, in, s - in, s - in), p);
                p.setStyle(Paint.Style.STROKE);
                p.setStrokeWidth(2.4f * d);
                p.setColor(col);
                p.setMaskFilter(new android.graphics.BlurMaskFilter(4 * d, android.graphics.BlurMaskFilter.Blur.NORMAL));
                c.drawCircle(h, h, h - 4.5f * d, p);
                p.setMaskFilter(null);
                p.setStrokeWidth(1.6f * d);
                c.drawCircle(h, h, h - 4.5f * d, p);
                p.setStyle(Paint.Style.FILL);
                break;
            }
            default:
                c.drawBitmap(base, 0, 0, p);
        }
        // borde de luz y reflejo (todos los estilos)
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(Math.max(1f, 1.1f * d));
        p.setShader(new android.graphics.LinearGradient(0, 0, 0, s, new int[]{0x8CFFFFFF, 0x14FFFFFF, 0x33FFFFFF}, null,
                android.graphics.Shader.TileMode.CLAMP));
        c.drawCircle(h, h, h - p.getStrokeWidth() / 2f, p);
        p.setStyle(Paint.Style.FILL);
        p.setShader(new android.graphics.LinearGradient(0, 0, 0, h, 0x40FFFFFF, 0x00FFFFFF, android.graphics.Shader.TileMode.CLAMP));
        c.save();
        android.graphics.Path clip = new android.graphics.Path();
        clip.addCircle(h, h, h - 1, android.graphics.Path.Direction.CW);
        c.clipPath(clip);
        c.drawOval(new RectF(s * 0.14f, s * 0.03f, s * 0.86f, s * 0.42f), p);
        c.restore();
        return out;
    }

    /**
     * Burbuja de luz: esfera de vidrio casi invisible con borde iridiscente y el ícono de la app
     * como un trazo luminoso (versión monocromática del sistema si existe) o el ícono suave y pequeño.
     */
    private static void drawBubble(Canvas c, Bitmap base, AppInfo a, int s, float d) {
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
        android.graphics.Shader.TileMode CL = android.graphics.Shader.TileMode.CLAMP;
        float h = s / 2f;
        int col = a.color != 0 ? a.color : colorOf(base);
        // cuerpo: vidrio oscuro translúcido con borde un poco más claro
        p.setShader(new android.graphics.RadialGradient(h, h * 1.05f, h,
                new int[]{0x730A0E16, 0x6B0C1220, 0x8C1A2438}, new float[]{0f, 0.7f, 1f}, CL));
        c.drawCircle(h, h, h, p);
        p.setShader(null);
        // glifo luminoso
        float in = s * 0.25f;
        RectF gr = new RectF(in, in, s - in, s - in);
        Bitmap glyph = null;
        try {
            Drawable dr = app.getPackageManager().getActivityIcon(new ComponentName(a.pkg, a.cls));
            if (Build.VERSION.SDK_INT >= 33 && dr instanceof AdaptiveIconDrawable
                    && ((AdaptiveIconDrawable) dr).getMonochrome() != null) {
                Drawable m = ((AdaptiveIconDrawable) dr).getMonochrome();
                glyph = Bitmap.createBitmap(s, s, Bitmap.Config.ARGB_8888);
                Canvas gc = new Canvas(glyph);
                int o = (int) (s * 0.16f);
                m.setBounds((int) gr.left - o, (int) gr.top - o, (int) gr.right + o, (int) gr.bottom + o);
                int tint = mixColor(0xFFF4F7FF, col | 0xFF000000, 0.22f);
                m.setColorFilter(new PorterDuffColorFilter(tint, PorterDuff.Mode.SRC_IN));
                m.draw(gc);
            }
        } catch (Exception ignored) {
        }
        if (glyph != null) {
            p.setMaskFilter(new android.graphics.BlurMaskFilter(Math.max(2f, 3.2f * d), android.graphics.BlurMaskFilter.Blur.NORMAL));
            p.setAlpha(150);
            c.drawBitmap(glyph, 0, 0, p);
            p.setMaskFilter(null);
            p.setAlpha(255);
            c.drawBitmap(glyph, 0, 0, p);
            glyph.recycle();
        } else if (base != null) {
            // sin versión monocromática: el ícono original, pequeño, con luz suave detrás
            p.setShader(new android.graphics.RadialGradient(h, h, h * 0.7f,
                    new int[]{(col & 0x00FFFFFF) | 0x40000000, 0x00000000}, null, CL));
            c.drawCircle(h, h, h * 0.7f, p);
            p.setShader(null);
            float ii = s * 0.2f;
            android.graphics.ColorMatrix cm = new android.graphics.ColorMatrix();
            cm.setSaturation(0.8f);
            p.setColorFilter(new android.graphics.ColorMatrixColorFilter(cm));
            c.drawBitmap(base, null, new RectF(ii, ii, s - ii, s - ii), p);
            p.setColorFilter(null);
        }
        // borde iridiscente (como una pompa de jabón)
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(Math.max(1f, 1.3f * d));
        android.graphics.SweepGradient sg = new android.graphics.SweepGradient(h, h,
                new int[]{0xD9FFFFFF, 0x80AFC8FF, 0x4DFFD0B0, 0x80FFFFFF, 0x66B8E0FF, 0xD9FFFFFF}, null);
        p.setShader(sg);
        c.drawCircle(h, h, h - p.getStrokeWidth() / 2f, p);
        p.setShader(null);
        // destellos curvos: arriba-izquierda (blanco) y abajo-derecha (cálido)
        p.setStrokeCap(Paint.Cap.ROUND);
        p.setStrokeWidth(Math.max(1.2f, 1.8f * d));
        RectF arc = new RectF(s * 0.1f, s * 0.1f, s * 0.9f, s * 0.9f);
        p.setColor(0xCCFFFFFF);
        c.drawArc(arc, 200, 52, false, p);
        p.setColor(0x80FFD9BE);
        c.drawArc(arc, 22, 34, false, p);
        p.setStyle(Paint.Style.FILL);
        p.setStrokeCap(Paint.Cap.BUTT);
    }

    /** Colores tipo iOS por marca (arriba, abajo); null = se toma del ícono. */
    private static int[] liquidColors(int kind) {
        switch (kind) {
            case 0: return new int[]{0xFF5BF675, 0xFF1EBE4B};      // WhatsApp
            case 1: return new int[]{0xFF3FE0B0, 0xFF0E9C76};      // WA Business
            case 2: return new int[]{0xFF4A9BFF, 0xFF0A5BE0};      // Facebook
            case 3: return new int[]{0xFFFFB347, 0xFFD6249F};      // Instagram
            case 4: return new int[]{0xFF2B2E36, 0xFF07080B};      // TikTok
            case 5: return new int[]{0xFF4FC3FF, 0xFF1C8ADB};      // Telegram
            case 6: return new int[]{0xFFFF5A52, 0xFFE0110A};      // YouTube
            case 7: return new int[]{0xFF6BF27A, 0xFF27C340};      // Teléfono
            case 8: return new int[]{0xFF9AA1AD, 0xFF4D535E};      // Cámara
            case 9: return new int[]{0xFF6BF27A, 0xFF27C340};      // Mensajes
            case 10: return new int[]{0xFF5FB4FF, 0xFF1867E8};     // Navegador
            case 11: return new int[]{0xFFFF6B5E, 0xFFD93025};     // Gmail
            case 12: return new int[]{0xFF6FE38C, 0xFF2E9E5B};     // Mapas
            case 13: return new int[]{0xFFFF6A86, 0xFFF3244B};     // Música / DMG
            case 14: return new int[]{0xFFF0A07E, 0xFFD06A45};     // Claude
            case 15: return new int[]{0xFF52A8FF, 0xFFA34DFF};     // Messenger
            case 16: return new int[]{0xFF3A3F47, 0xFF121418};     // ChatGPT
            case 17: return new int[]{0xFFDA3FD0, 0xFF5B1B8F};     // Nequi
            case 18: return new int[]{0xFFFFC857, 0xFFFF7A45};     // Fotos
            case 19: return new int[]{0xFFA9AFB9, 0xFF5E6470};     // Ajustes
            case 20: return new int[]{0xFFFFB13D, 0xFFFF8A00};     // Calculadora
            case 21: return new int[]{0xFF2B2E36, 0xFF07080B};     // X
            case 22: return new int[]{0xFFFF4D5E, 0xFFD3001C};     // Pinterest
            case 23: return new int[]{0xFF2B2E36, 0xFF07080B};     // Netflix
            case 24: return new int[]{0xFF3FD6FF, 0xFF2F7BFF};     // Play Store
        }
        return null;
    }

    /**
     * Cristal iOS: squircle de color vivo con el símbolo en blanco y acabado de vidrio líquido
     * (borde que refracta la luz arriba y abajo, brillo superior y sombra interna).
     */
    private static void drawLiquid(Canvas c, Bitmap base, AppInfo a, int s, float d) {
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
        android.graphics.Shader.TileMode CL = android.graphics.Shader.TileMode.CLAMP;
        float in = s * 0.035f, R = s * 0.235f;
        RectF box = new RectF(in, in, s - in, s - in);
        Path sq = new Path();
        sq.addRoundRect(box, R, R, Path.Direction.CW);
        int kind = LineIcons.kind(a.pkg, a.label);
        int[] col = liquidColors(kind);
        Bitmap glyph = null;
        if (col == null) {
            int k0 = colorOf(base);
            float[] hsv = new float[3];
            android.graphics.Color.colorToHSV(k0, hsv);
            float[] top = hsv.clone(), bot = hsv.clone();
            top[1] *= 0.75f;
            top[2] = Math.min(1f, top[2] * 1.05f);
            bot[1] = Math.min(1f, bot[1] * 1.1f);
            bot[2] *= 0.78f;
            col = new int[]{android.graphics.Color.HSVToColor(top), android.graphics.Color.HSVToColor(bot)};
            try {
                Drawable dr = app.getPackageManager().getActivityIcon(new ComponentName(a.pkg, a.cls));
                if (Build.VERSION.SDK_INT >= 33 && dr instanceof AdaptiveIconDrawable
                        && ((AdaptiveIconDrawable) dr).getMonochrome() != null) {
                    Drawable m = ((AdaptiveIconDrawable) dr).getMonochrome();
                    glyph = Bitmap.createBitmap(s, s, Bitmap.Config.ARGB_8888);
                    Canvas gc = new Canvas(glyph);
                    int o = (int) (s * 0.08f);
                    m.setBounds(-o, -o, s + o, s + o);
                    m.setColorFilter(new PorterDuffColorFilter(0xFFFFFFFF, PorterDuff.Mode.SRC_IN));
                    m.draw(gc);
                }
            } catch (Exception ignored) {
            }
        }
        // sombra suave bajo la pieza
        p.setColor(0x40000000);
        p.setMaskFilter(new android.graphics.BlurMaskFilter(Math.max(1f, s * 0.03f), android.graphics.BlurMaskFilter.Blur.NORMAL));
        c.save();
        c.translate(0, s * 0.015f);
        c.drawPath(sq, p);
        c.restore();
        p.setMaskFilter(null);
        p.setColor(0xFFFFFFFF);
        // cuerpo de color
        p.setShader(new android.graphics.LinearGradient(0, in, 0, s - in, col[0], col[1], CL));
        c.drawPath(sq, p);
        c.save();
        c.clipPath(sq);
        // luz interna arriba a la izquierda
        p.setShader(new android.graphics.RadialGradient(s * 0.28f, s * 0.18f, s * 0.75f, new int[]{0x40FFFFFF, 0x00FFFFFF}, null, CL));
        c.drawRect(box, p);
        p.setShader(null);
        // símbolo
        boolean drew = false;
        if (kind >= 0) {
            // sombra del símbolo
            Bitmap gb = Bitmap.createBitmap(s, s, Bitmap.Config.ARGB_8888);
            Canvas gc = new Canvas(gb);
            drew = LineIcons.drawSolid(gc, kind, s / 2f, s / 2f, s * 0.54f, 0xFFFFFFFF);
            if (drew) glyph = gb;
            else gb.recycle();
        }
        if (glyph != null) {
            Paint sh = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
            sh.setColorFilter(new PorterDuffColorFilter(0x40000000, PorterDuff.Mode.SRC_IN));
            sh.setMaskFilter(new android.graphics.BlurMaskFilter(Math.max(1f, s * 0.025f), android.graphics.BlurMaskFilter.Blur.NORMAL));
            c.drawBitmap(glyph, 0, s * 0.018f, sh);
            c.drawBitmap(glyph, 0, 0, p);
            glyph.recycle();
        } else if (base != null) {
            float g = s * 0.17f;
            c.drawBitmap(base, null, new RectF(g, g, s - g, s - g), p);
        }
        // brillo superior (casquete de vidrio)
        p.setShader(new android.graphics.LinearGradient(0, in, 0, s * 0.5f, 0x1FFFFFFF, 0x00FFFFFF, CL));
        c.drawOval(new RectF(-s * 0.1f, -s * 0.32f, s * 1.1f, s * 0.42f), p);
        // sombra interna abajo
        p.setShader(new android.graphics.LinearGradient(0, s * 0.62f, 0, s - in, 0x00000000, 0x2E000000, CL));
        c.drawRect(box, p);
        p.setShader(null);
        c.restore();
        // borde de vidrio que refracta: claro arriba-izquierda y abajo-derecha
        p.setStyle(Paint.Style.STROKE);
        float sw = Math.max(1f, s * 0.022f);
        p.setStrokeWidth(sw);
        p.setShader(new android.graphics.LinearGradient(in, in, s - in, s - in,
                new int[]{0xE6FFFFFF, 0x26FFFFFF, 0x0DFFFFFF, 0x26FFFFFF, 0x99FFFFFF}, new float[]{0f, 0.3f, 0.5f, 0.7f, 1f}, CL));
        RectF rb = new RectF(box);
        rb.inset(sw / 2f, sw / 2f);
        c.drawRoundRect(rb, R - sw / 2f, R - sw / 2f, p);
        p.setShader(null);
        p.setStyle(Paint.Style.FILL);
    }

    private static int mixColor(int x, int y, float f) {
        return android.graphics.Color.argb(255,
                (int) (android.graphics.Color.red(x) * (1 - f) + android.graphics.Color.red(y) * f),
                (int) (android.graphics.Color.green(x) * (1 - f) + android.graphics.Color.green(y) * f),
                (int) (android.graphics.Color.blue(x) * (1 - f) + android.graphics.Color.blue(y) * f));
    }

    /**
     * Burbuja Aero Glass: la ilustración Circo (o el ícono) dentro de una esfera de vidrio
     * con anillo translúcido, reflejo curvo arriba, resplandor celeste abajo y borde de luz.
     */
    private static void drawAero(Canvas c, Bitmap base, AppInfo a, int s, float d) {
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
        android.graphics.Shader.TileMode CL = android.graphics.Shader.TileMode.CLAMP;
        float h = s / 2f;
        // anillo de vidrio ahumado
        p.setShader(new android.graphics.LinearGradient(0, 0, 0, s, 0x80BFDFFF, 0x4D1A3050, CL));
        c.drawCircle(h, h, h, p);
        p.setShader(null);
        // ilustración
        Bitmap art = customFile(a).exists() ? null : circoBitmap(a);
        float in = s * 0.075f;
        Path clip = new Path();
        clip.addCircle(h, h, h - in, Path.Direction.CW);
        c.save();
        c.clipPath(clip);
        if (art != null) {
            c.drawBitmap(art, null, new RectF(in, in, s - in, s - in), p);
            art.recycle();
        } else if (base != null) c.drawBitmap(base, null, new RectF(in, in, s - in, s - in), p);
        // resplandor celeste abajo
        p.setShader(new android.graphics.RadialGradient(h, s * 1.02f, h * 0.95f,
                new int[]{0x386FD3FF, 0x0E6FD3FF, 0x006FD3FF}, new float[]{0f, 0.5f, 1f}, CL));
        c.drawRect(0, 0, s, s, p);
        // veta diagonal
        p.setShader(new android.graphics.LinearGradient(0, 0, s, s,
                new int[]{0x00FFFFFF, 0x00FFFFFF, 0x22FFFFFF, 0x00FFFFFF, 0x00FFFFFF}, new float[]{0f, 0.5f, 0.56f, 0.62f, 1f}, CL));
        c.drawRect(0, 0, s, s, p);
        c.restore();
        // reflejo curvo (mitad de arriba)
        p.setShader(new android.graphics.LinearGradient(0, in, 0, h * 0.95f, 0xB3FFFFFF, 0x0AFFFFFF, CL));
        c.drawOval(new RectF(s * 0.17f, in + s * 0.015f, s * 0.83f, h * 0.98f), p);
        // borde de luz
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(Math.max(1f, 1.2f * d));
        p.setShader(new android.graphics.LinearGradient(0, 0, 0, s, new int[]{0xE6FFFFFF, 0x33FFFFFF, 0x99BFE9FF}, null, CL));
        c.drawCircle(h, h, h - p.getStrokeWidth() / 2f, p);
        p.setStrokeWidth(Math.max(1f, 0.8f * d));
        p.setShader(null);
        p.setColor(0x40000000);
        c.drawCircle(h, h, h - in, p);
    }

    // ---------- Paquete Circo (Apache 2.0, github.com/Mookiies/CircoIconPack) ----------

    /** Colores de la paleta oficial de Circo. */
    private static final int[] CIRCO_PAL = {
            0xFFE24D55, 0xFFB22B2B, 0xFFF68C1F, 0xFFEDAE20, 0xFF109A59,
            0xFF206DAF, 0xFF374FA1, 0xFF6D3390, 0xFFA51E57, 0xFF5D5E5E, 0xFF323232};
    private static java.util.HashMap<String, String> circoComp, circoPkg;

    /** Lee assets/circo/appfilter.xml una sola vez: componente → ícono y paquete → ícono. */
    private static synchronized void loadCirco() {
        if (circoComp != null) return;
        java.util.HashMap<String, String> comp = new java.util.HashMap<>(), pk = new java.util.HashMap<>();
        try (java.io.InputStream in = app.getAssets().open("circo/appfilter.xml")) {
            java.io.ByteArrayOutputStream bo = new java.io.ByteArrayOutputStream();
            byte[] buf = new byte[16384];
            int n;
            while ((n = in.read(buf)) > 0) bo.write(buf, 0, n);
            String xml = bo.toString("UTF-8").replaceAll("(?s)<!--.*?-->", "");
            java.util.regex.Matcher m = java.util.regex.Pattern
                    .compile("component=\"ComponentInfo\\{([^/}]+)/([^}]*)\\}\"\\s+drawable=\"([^\"]+)\"")
                    .matcher(xml);
            while (m.find()) {
                String pkg = m.group(1).trim(), cls = m.group(2).trim(), dr = m.group(3).trim();
                if (cls.startsWith(".")) cls = pkg + cls;
                comp.put(pkg + "/" + cls, dr);
                if (!pk.containsKey(pkg)) pk.put(pkg, dr);
            }
        } catch (Exception ignored) {
        }
        circoPkg = pk;
        circoComp = comp;
    }

    /** ¿Tiene esta app un ícono propio en Circo? */
    static boolean hasCirco(AppInfo a) {
        loadCirco();
        return circoComp.containsKey(a.pkg + "/" + a.cls) || circoPkg.containsKey(a.pkg);
    }

    private static Bitmap circoBitmap(AppInfo a) {
        loadCirco();
        String dr = circoComp.get(a.pkg + "/" + a.cls);
        if (dr == null) dr = circoPkg.get(a.pkg);
        if (dr == null) return null;
        try (java.io.InputStream in = app.getAssets().open("circo/" + dr + ".png")) {
            return BitmapFactory.decodeStream(in);
        } catch (Exception e) {
            return null;
        }
    }

    /**
     * Ícono Circo: si la app está en el paquete se usa su dibujo; si no, se genera uno
     * igual de plano: círculo con un color de la paleta y el símbolo en blanco.
     */
    private static void drawCirco(Canvas c, Bitmap base, AppInfo a, int s) {
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
        if (!customFile(a).exists()) {
            Bitmap ic = circoBitmap(a);
            if (ic != null) {
                c.drawBitmap(ic, null, new RectF(0, 0, s, s), p);
                ic.recycle();
                return;
            }
        }
        float h = s / 2f, R = h * 0.98f;
        int col = nearestCirco(a.color != 0 ? a.color : colorOf(base));
        p.setColor(col);
        c.drawCircle(h, h, R, p);
        int g = Math.round(s * 0.56f);
        Bitmap w = whiteGlyph(a, g);
        if (w != null) {
            c.drawBitmap(w, h - g / 2f, h - g / 2f, p);
            w.recycle();
        } else if (base != null) {
            // sin símbolo separable: el ícono completo, más pequeño, sobre el círculo
            float gr = s * 0.3f;
            c.save();
            Path clip = new Path();
            clip.addCircle(h, h, gr, Path.Direction.CW);
            c.clipPath(clip);
            c.drawBitmap(base, null, new RectF(h - gr, h - gr, h + gr, h + gr), p);
            c.restore();
        }
    }

    private static int nearestCirco(int col) {
        float[] a = new float[3], b = new float[3];
        Color.colorToHSV(col, a);
        if (a[1] < 0.18f) return a[2] < 0.35f ? 0xFF323232 : 0xFF5D5E5E;
        int best = CIRCO_PAL[0];
        float bd = Float.MAX_VALUE;
        for (int pc : CIRCO_PAL) {
            Color.colorToHSV(pc, b);
            if (b[1] < 0.18f) continue;
            float dh = Math.abs(a[0] - b[0]);
            dh = Math.min(dh, 360 - dh) / 180f;
            float dist = dh * 3f + Math.abs(a[2] - b[2]) * 0.8f;
            if (dist < bd) {
                bd = dist;
                best = pc;
            }
        }
        return best;
    }

    /** Símbolo en blanco: capa monocroma (Android 13+) o silueta del primer plano adaptable. */
    private static Bitmap whiteGlyph(AppInfo a, int g) {
        try {
            if (customFile(a).exists()) return null;
            Drawable dr = app.getPackageManager().getActivityIcon(new ComponentName(a.pkg, a.cls));
            if (!(dr instanceof AdaptiveIconDrawable)) return null;
            AdaptiveIconDrawable ad = (AdaptiveIconDrawable) dr;
            Drawable layer = null;
            if (Build.VERSION.SDK_INT >= 33) layer = ad.getMonochrome();
            boolean mono = layer != null;
            if (layer == null) layer = ad.getForeground();
            if (layer == null) return null;
            int full = Math.round(g * 108f / 66f), o = (full - g) / 2;
            Bitmap out = Bitmap.createBitmap(g, g, Bitmap.Config.ARGB_8888);
            layer.setBounds(-o, -o, g + o, g + o);
            layer.draw(new Canvas(out));
            if (!mono) {
                int n = g * g;
                int[] px = new int[n];
                out.getPixels(px, 0, g, 0, 0, g, g);
                int solid = 0;
                for (int i = 0; i < n; i++) if ((px[i] >>> 24) > 200) solid++;
                if (solid > n * 0.72f) {
                    out.recycle();
                    return null;
                }
            }
            Bitmap w = Bitmap.createBitmap(g, g, Bitmap.Config.ARGB_8888);
            Paint p = new Paint(Paint.FILTER_BITMAP_FLAG);
            p.setColorFilter(new PorterDuffColorFilter(0xFFFFFFFF, PorterDuff.Mode.SRC_IN));
            new Canvas(w).drawBitmap(out, 0, 0, p);
            out.recycle();
            return w;
        } catch (Throwable t) {
            return null;
        }
    }

    /**
     * Acabado "Botón": disco blanco en relieve con sombra suave, aro interior hundido
     * y el símbolo de la app a color en el centro.
     */
    /** Paquete mínimo de Aura: botón blanco redondo con glifo azul pizarra y sombra larga suave. */
    static void drawNeu(Canvas c, AppInfo a, int s) {
        IconPack.init(app);
        float cx = s / 2f, cy = s * 0.47f, dd = s * 0.8f;
        Bitmap mono = IconPack.key(a.pkg, a.label) != null ? null : monoGlyph(a, Math.round(dd * 0.56f), IconPack.INK);
        IconPack.button(c, a.pkg, a.label, a.category, mono, mono != null, cx, cy, dd);
        if (mono != null) mono.recycle();
    }

    /** Capa monocroma del ícono (Android 13+) teñida de un color; null si la app no la trae. */
    private static Bitmap monoGlyph(AppInfo a, int g, int col) {
        if (Build.VERSION.SDK_INT < 33 || g <= 0) return null;
        try {
            if (customFile(a).exists()) return null;
            Drawable dr = app.getPackageManager().getActivityIcon(new ComponentName(a.pkg, a.cls));
            if (!(dr instanceof AdaptiveIconDrawable)) return null;
            Drawable m = ((AdaptiveIconDrawable) dr).getMonochrome();
            if (m == null) return null;
            Bitmap out = Bitmap.createBitmap(g, g, Bitmap.Config.ARGB_8888);
            int full = Math.round(g * 108f / 66f), o = (full - g) / 2;
            m.setBounds(-o, -o, g + o, g + o);
            m.setColorFilter(new PorterDuffColorFilter(col, PorterDuff.Mode.SRC_IN));
            m.draw(new Canvas(out));
            return out;
        } catch (Throwable t) {
            return null;
        }
    }

    private static void drawButton(Canvas c, Bitmap base, AppInfo a, int s, float d) {
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
        float cx = s / 2f, cy = s * 0.48f, R = s * 0.44f;
        android.graphics.Shader.TileMode CL = android.graphics.Shader.TileMode.CLAMP;

        // sombra suave debajo
        p.setColor(0x38161C2C);
        p.setMaskFilter(new android.graphics.BlurMaskFilter(s * 0.045f, android.graphics.BlurMaskFilter.Blur.NORMAL));
        c.drawCircle(cx, cy + s * 0.035f, R * 0.97f, p);
        p.setMaskFilter(null);

        // disco exterior
        p.setShader(new android.graphics.LinearGradient(0, cy - R, 0, cy + R, 0xFFFFFFFF, 0xFFE3E8F0, CL));
        c.drawCircle(cx, cy, R, p);

        // canto de luz arriba
        p.setShader(null);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(Math.max(1f, s * 0.012f));
        p.setShader(new android.graphics.LinearGradient(0, cy - R, 0, cy + R, 0xFFFFFFFF, 0x00FFFFFF, CL));
        c.drawCircle(cx, cy, R - p.getStrokeWidth() / 2f, p);
        p.setStyle(Paint.Style.FILL);

        // cara interior hundida (degradado invertido)
        float r = R * 0.80f;
        p.setShader(new android.graphics.LinearGradient(0, cy - r, 0, cy + r, 0xFFE9EDF4, 0xFFFFFFFF, CL));
        c.drawCircle(cx, cy, r, p);
        // sombra interna en el borde superior
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(Math.max(1f, s * 0.018f));
        p.setShader(new android.graphics.LinearGradient(0, cy - r, 0, cy + r * 0.2f, 0x2A1A2340, 0x00FFFFFF, CL));
        c.drawCircle(cx, cy, r - p.getStrokeWidth() / 2f, p);
        p.setStrokeWidth(Math.max(1f, s * 0.008f));
        p.setShader(new android.graphics.LinearGradient(0, cy - r, 0, cy + r, 0x00FFFFFF, 0xFFFFFFFF, CL));
        c.drawCircle(cx, cy + s * 0.004f, r, p);
        p.setStyle(Paint.Style.FILL);
        p.setShader(null);

        // símbolo
        int g = Math.round(s * 0.46f);
        Bitmap glyph = glyph(a, g);
        if (glyph != null) {
            c.drawBitmap(glyph, cx - g / 2f, cy - g / 2f, p);
            glyph.recycle();
        } else if (base != null) {
            float gr = s * 0.25f;
            c.save();
            Path clip = new Path();
            clip.addCircle(cx, cy, gr, Path.Direction.CW);
            c.clipPath(clip);
            c.drawBitmap(base, null, new RectF(cx - gr, cy - gr, cx + gr, cy + gr), p);
            c.restore();
        }
    }

    /**
     * Saca el símbolo de un ícono adaptable: las partes blancas del primer plano se pintan
     * con el fondo (degradado incluido), las partes de color se dejan igual.
     * Devuelve null si el ícono no es adaptable o tiene ícono propio.
     */
    private static Bitmap glyph(AppInfo a, int g) {
        try {
            if (customFile(a).exists()) return null;
            Drawable dr = app.getPackageManager().getActivityIcon(new ComponentName(a.pkg, a.cls));
            if (!(dr instanceof AdaptiveIconDrawable)) {
                // ícono antiguo: se dibuja completo un poco más pequeño
                Bitmap out = Bitmap.createBitmap(g, g, Bitmap.Config.ARGB_8888);
                int in = Math.round(g * 0.04f);
                dr.setBounds(in, in, g - in, g - in);
                dr.draw(new Canvas(out));
                return out;
            }
            AdaptiveIconDrawable ad = (AdaptiveIconDrawable) dr;
            Drawable fg = ad.getForeground(), bgd = ad.getBackground();
            if (fg == null) return null;
            // el área segura (66 de 108) ocupa ~el 100 % del cuadro del símbolo
            int full = Math.round(g * 108f / 66f), o = (full - g) / 2;
            Bitmap fb = Bitmap.createBitmap(g, g, Bitmap.Config.ARGB_8888);
            fg.setBounds(-o, -o, g + o, g + o);
            fg.draw(new Canvas(fb));
            Bitmap bb = Bitmap.createBitmap(g, g, Bitmap.Config.ARGB_8888);
            Canvas bc = new Canvas(bb);
            if (bgd != null) {
                bgd.setBounds(-o, -o, g + o, g + o);
                bgd.draw(bc);
            } else bc.drawColor(0xFF5A6478);

            int n = g * g;
            int[] f = new int[n], b = new int[n];
            fb.getPixels(f, 0, g, 0, 0, g, g);
            bb.getPixels(b, 0, g, 0, 0, g, g);
            bb.recycle();

            // si el primer plano cubre casi todo, es un dibujo completo y no un símbolo
            int solid = 0;
            for (int i = 0; i < n; i++) if ((f[i] >>> 24) > 200) solid++;
            if (solid > n * 0.72f) {
                fb.recycle();
                return null;
            }

            // tono de reserva si el fondo también es claro
            int fallback = 0xFF4A5468;
            float[] hsv = new float[3];
            for (int i = 0; i < n; i++) {
                int fp = f[i], al = fp >>> 24;
                if (al == 0) continue;
                int fr = (fp >> 16) & 255, fgc = (fp >> 8) & 255, fbc = fp & 255;
                int mn = Math.min(fr, Math.min(fgc, fbc)), mx = Math.max(fr, Math.max(fgc, fbc));
                boolean whitish = mn > 200 && mx - mn < 40;
                if (!whitish) continue;
                int bp = b[i];
                int br = (bp >> 16) & 255, bgc = (bp >> 8) & 255, bbc = bp & 255;
                float lum = (0.299f * br + 0.587f * bgc + 0.114f * bbc) / 255f;
                int src = lum > 0.85f ? fallback : (0xFF000000 | (bp & 0xFFFFFF));
                if (lum <= 0.85f) {
                    // un poco más vivo para que resalte sobre el blanco
                    Color.colorToHSV(src, hsv);
                    hsv[1] = Math.min(1f, hsv[1] * 1.08f);
                    hsv[2] = Math.min(hsv[2], 0.92f);
                    src = Color.HSVToColor(hsv);
                }
                f[i] = (al << 24) | (src & 0xFFFFFF);
            }
            fb.setPixels(f, 0, g, 0, 0, g, g);
            return fb;
        } catch (Throwable t) {
            return null;
        }
    }

    private static Bitmap renderBase(AppInfo a, int s, int shp) {
        try {
            Bitmap out = Bitmap.createBitmap(s, s, Bitmap.Config.ARGB_8888);
            Canvas c = new Canvas(out);
            File cf = customFile(a);
            if (cf.exists()) {
                Bitmap b = BitmapFactory.decodeFile(cf.getPath());
                if (b != null) {
                    c.drawBitmap(b, null, new RectF(0, 0, s, s), new Paint(Paint.FILTER_BITMAP_FLAG));
                    b.recycle();
                    if (shp == ORIGINAL) shp = ROUNDED;
                    mask(c, s, shp);
                    return out;
                }
            }
            Drawable d = app.getPackageManager().getActivityIcon(new ComponentName(a.pkg, a.cls));
            if (shp == ORIGINAL) {
                d.setBounds(0, 0, s, s);
                d.draw(c);
                return out;
            }
            if (d instanceof AdaptiveIconDrawable) {
                AdaptiveIconDrawable ad = (AdaptiveIconDrawable) d;
                int o = s / 4;
                Drawable bg = ad.getBackground(), fg = ad.getForeground();
                if (bg != null) {
                    bg.setBounds(-o, -o, s + o, s + o);
                    bg.draw(c);
                } else c.drawColor(0xFFF4F6FA);
                if (fg != null) {
                    fg.setBounds(-o, -o, s + o, s + o);
                    fg.draw(c);
                }
            } else {
                c.drawColor(0xFFF4F6FA);
                int in = Math.round(s * 0.17f);
                d.setBounds(in, in, s - in, s - in);
                d.draw(c);
            }
            mask(c, s, shp);
            return out;
        } catch (Throwable t) {
            return null;
        }
    }

    private static void mask(Canvas c, int s, int shp) {
        cut(c, path(shp, s));
    }

    /**
     * Borra todo lo que queda fuera de la forma. (Con DST_IN y un trazo, Android solo toca los píxeles que cubre
     * el trazo y deja intactas las esquinas: por eso los íconos salían cuadrados. Se borra el exterior.)
     */
    static void cut(Canvas c, Path shape) {
        Path out = new Path(shape);
        out.setFillType(shape.getFillType() == Path.FillType.EVEN_ODD ? Path.FillType.INVERSE_EVEN_ODD : Path.FillType.INVERSE_WINDING);
        Paint m = new Paint(Paint.ANTI_ALIAS_FLAG);
        m.setXfermode(new PorterDuffXfermode(PorterDuff.Mode.CLEAR));
        c.drawPath(out, m);
    }

    static Path path(int shp, float s) {
        Path p = new Path();
        RectF r = new RectF(0, 0, s, s);
        switch (shp) {
            case SQUIRCLE: {
                // superelipse n=4
                float h = s / 2f;
                for (int i = 0; i <= 72; i++) {
                    double t = i * Math.PI * 2 / 72;
                    double ct = Math.cos(t), st = Math.sin(t);
                    float x = (float) (h + h * Math.signum(ct) * Math.pow(Math.abs(ct), 0.5));
                    float y = (float) (h + h * Math.signum(st) * Math.pow(Math.abs(st), 0.5));
                    if (i == 0) p.moveTo(x, y);
                    else p.lineTo(x, y);
                }
                p.close();
                break;
            }
            case ROUNDED:
                p.addRoundRect(r, s * 0.24f, s * 0.24f, Path.Direction.CW);
                break;
            case DROP: {
                float R = s / 2f, q = s * 0.16f;
                p.addRoundRect(r, new float[]{R, R, R, R, q, q, R, R}, Path.Direction.CW);
                break;
            }
            case LEAF: {
                float R = s / 2f, q = s * 0.1f;
                p.addRoundRect(r, new float[]{R, R, q, q, R, R, q, q}, Path.Direction.CW);
                break;
            }
            case PEBBLE: {
                float R = s * 0.42f, q = s * 0.3f;
                p.addRoundRect(r, new float[]{R, R * 0.8f, q, q * 1.2f, R, R * 0.9f, q * 1.1f, q}, Path.Direction.CW);
                break;
            }
            case HEX: {
                // hexágono con puntas suavizadas
                float h = s / 2f, rr = s * 0.5f;
                p.setFillType(Path.FillType.WINDING);
                float[] xs = new float[6], ys = new float[6];
                for (int i = 0; i < 6; i++) {
                    double a = Math.PI / 6 + i * Math.PI / 3;
                    xs[i] = (float) (h + Math.cos(a) * rr);
                    ys[i] = (float) (h + Math.sin(a) * rr);
                }
                float k = 0.18f;
                for (int i = 0; i < 6; i++) {
                    int pr = (i + 5) % 6, nx = (i + 1) % 6;
                    float ax = xs[i] + (xs[pr] - xs[i]) * k, ay = ys[i] + (ys[pr] - ys[i]) * k;
                    float bx = xs[i] + (xs[nx] - xs[i]) * k, by = ys[i] + (ys[nx] - ys[i]) * k;
                    if (i == 0) p.moveTo(ax, ay);
                    else p.lineTo(ax, ay);
                    p.quadTo(xs[i], ys[i], bx, by);
                }
                p.close();
                break;
            }
            case FLOWER: {
                float h = s / 2f;
                int n = 120;
                for (int i = 0; i <= n; i++) {
                    double a = i * Math.PI * 2 / n;
                    double k = 0.86 + 0.14 * Math.pow(Math.abs(Math.cos(4 * a)), 0.75);
                    float x = (float) (h + Math.cos(a) * h * k), y = (float) (h + Math.sin(a) * h * k);
                    if (i == 0) p.moveTo(x, y);
                    else p.lineTo(x, y);
                }
                p.close();
                break;
            }
            default:
                p.addCircle(s / 2f, s / 2f, s / 2f, Path.Direction.CW);
        }
        return p;
    }

    /** Color principal del ícono (para las luces). Se calcula una vez en segundo plano. */
    static int colorOf(Bitmap b) {
        if (b == null) return 0xFF5CF2B0;
        try {
            Bitmap sm = Bitmap.createScaledBitmap(b, 12, 12, true);
            float[] hsv = new float[3], best = null;
            float bestS = -1;
            for (int y = 0; y < 12; y++)
                for (int x = 0; x < 12; x++) {
                    int px = sm.getPixel(x, y);
                    if (Color.alpha(px) < 160) continue;
                    Color.colorToHSV(px, hsv);
                    if (hsv[1] > 0.3f && hsv[2] > 0.3f && hsv[1] * hsv[2] > bestS) {
                        bestS = hsv[1] * hsv[2];
                        best = hsv.clone();
                    }
                }
            if (sm != b) sm.recycle();
            if (best == null) return 0xFF9FB4FF;
            best[1] = Math.max(0.55f, best[1]);
            best[2] = Math.max(0.9f, best[2]);
            return Color.HSVToColor(best);
        } catch (Exception e) {
            return 0xFF5CF2B0;
        }
    }
}
