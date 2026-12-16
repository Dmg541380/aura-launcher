package com.aura.launcher;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Rect;
import android.graphics.RectF;

import java.io.File;
import java.io.FileInputStream;
import java.io.InputStream;
import java.util.LinkedHashMap;
import java.util.Map;

/** Fondos fotográficos de las carátulas (assets/bg/*.jpg), con caché pequeña y tamaños reducidos para las vistas previas. */
final class Bg {
    private static Context app;
    private static final Paint bp = new Paint(Paint.FILTER_BITMAP_FLAG | Paint.ANTI_ALIAS_FLAG);
    private static final Rect src = new Rect();
    private static final RectF dst = new RectF();
    private static final Paint mp = new Paint(Paint.FILTER_BITMAP_FLAG | Paint.ANTI_ALIAS_FLAG);
    private static long used;
    private static final long BUDGET = Math.min(Runtime.getRuntime().maxMemory() / 10, 32L << 20);
    private static final LinkedHashMap<String, Bitmap> cache = new LinkedHashMap<String, Bitmap>(8, 0.75f, true);

    static {
        mp.setXfermode(new android.graphics.PorterDuffXfermode(android.graphics.PorterDuff.Mode.MULTIPLY));
    }

    private Bg() {
    }

    static void init(Context c) {
        if (app == null && c != null) app = c.getApplicationContext();
    }

    /** Foto propia elegida por la persona para un estilo (clave "s24", "s38"...). */
    static File userFile(String key) {
        return app == null ? null : new File(app.getFilesDir(), "foto_" + key + ".jpg");
    }

    static boolean hasUser(String key) {
        File f = userFile(key);
        return f != null && f.exists() && f.length() > 0;
    }

    /** Ruta de la foto propia si existe; si no, el recurso del estilo. */
    static String userOr(String key, String asset) {
        return hasUser(key) ? userFile(key).getAbsolutePath() : asset;
    }

    static synchronized void forget(String key) {
        String pre = userFile(key) == null ? null : userFile(key).getAbsolutePath();
        if (pre == null) return;
        java.util.Iterator<Map.Entry<String, Bitmap>> it = cache.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<String, Bitmap> e = it.next();
            if (e.getKey().startsWith(pre)) {
                used -= e.getValue().getAllocationByteCount();
                it.remove();
            }
        }
    }

    private static InputStream open(String name) throws Exception {
        if (name.startsWith("/")) return new FileInputStream(name);
        return app.getAssets().open("bg/" + (name.endsWith("f") || name.endsWith("m") ? name + ".webp" : name + ".jpg"));
    }

    static Bitmap get(String name, int w) {
        return get(name, w, 0);
    }

    /**
     * Decodifica sin el reescalado de densidad y con la reducción mínima para cubrir needW×needH
     * (así nunca se amplía una imagen ya reducida). Caché por memoria, no por cantidad.
     */
    static synchronized Bitmap get(String name, int needW, int needH) {
        if (app == null || name == null) return null;
        try {
            BitmapFactory.Options o = new BitmapFactory.Options();
            o.inJustDecodeBounds = true;
            InputStream in = open(name);
            BitmapFactory.decodeStream(in, null, o);
            in.close();
            int sw = o.outWidth, sh = o.outHeight;
            if (sw <= 0 || sh <= 0) return null;
            int ss = 1;
            while (sw / (ss * 2) >= Math.max(1, needW) && sh / (ss * 2) >= Math.max(1, needH)) ss *= 2;
            String k = name + "@" + ss + (name.startsWith("/") ? "#" + new File(name).lastModified() : "");
            Bitmap b = cache.get(k);
            if (b != null && !b.isRecycled()) return b;
            o = new BitmapFactory.Options();
            o.inSampleSize = ss;
            o.inScaled = false;
            o.inDither = false;
            o.inPreferredConfig = Bitmap.Config.ARGB_8888;
            in = open(name);
            try {
                b = BitmapFactory.decodeStream(in, null, o);
            } catch (OutOfMemoryError oom) {
                trim(0);
                b = null;
            }
            in.close();
            if (b == null) return null;
            long sz = b.getAllocationByteCount();
            trim(BUDGET - sz);
            cache.put(k, b);
            used += sz;
            return b;
        } catch (Throwable e) {
            return null;
        }
    }

    /** Libera las imágenes guardadas (al salir del inicio o si el sistema pide memoria). */
    static synchronized void trimTo(long max) {
        trim(max);
    }

    private static void trim(long max) {
        java.util.Iterator<Map.Entry<String, Bitmap>> it = cache.entrySet().iterator();
        while (used > max && it.hasNext()) {
            Map.Entry<String, Bitmap> e = it.next();
            used -= e.getValue().getAllocationByteCount();
            it.remove();
        }
    }

    /** Imagen completa, sin recortar, centrada dentro del rectángulo (FIT_CENTER) y anclada abajo si ancla=1. */
    static boolean drawFit(Canvas c, String name, RectF box, float anchorY, Paint paint) {
        Bitmap b = get(name, (int) box.width(), (int) box.height());
        if (b == null) return false;
        float s = Math.min(box.width() / b.getWidth(), box.height() / b.getHeight());
        float dw = b.getWidth() * s, dh = b.getHeight() * s;
        float l = box.centerX() - dw / 2f, t = box.top + (box.height() - dh) * anchorY;
        dst.set(l, t, l + dw, t + dh);
        c.drawBitmap(b, null, dst, paint != null ? paint : bp);
        return true;
    }

    /** Igual que drawFit pero multiplicando (el blanco desaparece sobre fondos claros). */
    static boolean drawMultiply(Canvas c, String name, RectF box) {
        return drawFit(c, name, box, 0.5f, mp);
    }

    /** Recorte tipo centerCrop con punto de interés (fx, fy en 0..1 de la imagen). */
    static boolean drawFocus(Canvas c, String name, RectF box, float fx, float fy) {
        Bitmap b = get(name, (int) box.width(), (int) box.height());
        if (b == null) return false;
        float bw = b.getWidth(), bh = b.getHeight();
        float s = Math.max(box.width() / bw, box.height() / bh);
        float cw = box.width() / s, ch = box.height() / s;
        float l = Math.max(0, Math.min(bw - cw, fx * bw - cw / 2f)), t = Math.max(0, Math.min(bh - ch, fy * bh - ch / 2f));
        src.set(Math.round(l), Math.round(t), Math.round(l + cw), Math.round(t + ch));
        c.drawBitmap(b, src, box, bp);
        return true;
    }

    /** Dibuja una imagen recortada al centro dentro de un rectángulo. */
    static boolean drawIn(Canvas c, String name, RectF box) {
        Bitmap b = get(name, (int) box.width(), (int) box.height());
        if (b == null) return false;
        float bw = b.getWidth(), bh = b.getHeight();
        float s = Math.max(box.width() / bw, box.height() / bh);
        float cw = box.width() / s, ch = box.height() / s;
        float l = (bw - cw) / 2f, t = (bh - ch) / 2f;
        src.set(Math.round(l), Math.round(t), Math.round(l + cw), Math.round(t + ch));
        c.drawBitmap(b, src, box, bp);
        return true;
    }

    /** Dibuja el fondo recortado al centro (como centerCrop). Devuelve false si no existe. */
    static boolean draw(Canvas c, String name, float W, float H) {
        Bitmap b = get(name, (int) W, (int) H);
        if (b == null) return false;
        float bw = b.getWidth(), bh = b.getHeight();
        float s = Math.max(W / bw, H / bh);
        float cw = W / s, ch = H / s;
        float l = (bw - cw) / 2f, t = (bh - ch) / 2f;
        src.set(Math.round(l), Math.round(t), Math.round(l + cw), Math.round(t + ch));
        dst.set(0, 0, W, H);
        c.drawBitmap(b, src, dst, bp);
        return true;
    }

    /** Mapa del espacio 1080x2340 de los fondos al lienzo (centerCrop): escala y desplazamientos. */
    static float sc(float W, float H) {
        return Math.max(W / 1080f, H / 2340f);
    }

    static float ox(float W, float H) {
        return (W - 1080f * sc(W, H)) / 2f;
    }

    static float oy(float W, float H) {
        return (H - 2340f * sc(W, H)) / 2f;
    }

    /**
     * Dibuja una capa con transparencia (assets/bg/NOMBREf.webp o NOMBREm.webp) que empieza en la fila
     * yFrac*2340 del espacio del fondo. Sirve para que el reloj quede detrás de un conejo, una montaña, etc.
     */
    static boolean layer(Canvas c, String name, float W, float H, float yFrac, Paint paint) {
        Bitmap b = get(name, (int) W);
        if (b == null) return false;
        float s = sc(W, H);
        float dw = 1080f * s, dh = dw * b.getHeight() / b.getWidth();
        float x = ox(W, H), y = oy(W, H) + yFrac * 2340f * s;
        dst.set(x, y, x + dw, y + dh);
        c.drawBitmap(b, null, dst, paint != null ? paint : bp);
        return true;
    }
}
