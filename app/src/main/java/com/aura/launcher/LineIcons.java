package com.aura.launcher;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;

/**
 * Íconos de línea fina dibujados a mano para las apps más comunes, para que todas se vean del mismo
 * estilo en los diseños (como en las plantillas de referencia). Si la app no está aquí, devuelve false.
 */
final class LineIcons {
    private static final Paint st = new Paint(Paint.ANTI_ALIAS_FLAG);
    private static final Paint fl = new Paint(Paint.ANTI_ALIAS_FLAG);
    private static final Path p = new Path();
    private static final RectF r = new RectF();

    static {
        st.setStyle(Paint.Style.STROKE);
        st.setStrokeCap(Paint.Cap.ROUND);
        st.setStrokeJoin(Paint.Join.ROUND);
    }

    /** Qué dibujo corresponde a una app (por paquete o nombre); -1 si no hay. */
    static int kind(String pkg, String label) {
        String k = (pkg == null ? "" : pkg.toLowerCase()) + " " + (label == null ? "" : label.toLowerCase());
        if (k.contains("whatsapp.w4b") || k.contains("business")) return 1;
        if (k.contains("whatsapp")) return 0;
        if (k.contains("facebook.orca") || k.contains("messenger")) return 15;
        if (k.contains("facebook")) return 2;
        if (k.contains("instagram")) return 3;
        if (k.contains("tiktok") || k.contains("musically") || k.contains("trill")) return 4;
        if (k.contains("telegram")) return 5;
        if (k.contains("youtube")) return 6;
        if (k.equals("dial ") || k.contains("dialer") || k.contains("teléfono") || k.contains("telefono") || k.contains("phone")) return 7;
        if (k.contains("camera") || k.contains("cámara") || k.contains("camara")) return 8;
        if (k.contains("messaging") || k.contains("mensajes")) return 9;
        if (k.contains("chrome") || k.contains("browser") || k.contains("brave") || k.contains("internet")) return 10;
        if (k.contains("gm ") || k.contains("gmail") || k.contains(".gm")) return 11;
        if (k.contains("maps")) return 12;
        if (k.contains("dmg") || k.contains("spotify") || k.contains("music") || k.contains("música")) return 13;
        if (k.contains("anthropic") || k.contains("claude")) return 14;
        if (k.contains("openai") || k.contains("chatgpt")) return 16;
        if (k.contains("nequi")) return 17;
        if (k.contains("photos") || k.contains("gallery") || k.contains("galería") || k.contains("fotos")) return 18;
        if (k.contains("settings") || k.contains("ajustes")) return 19;
        if (k.contains("calculator") || k.contains("calculadora")) return 20;
        if (k.contains("x.android") || k.contains("twitter")) return 21;
        if (k.contains("pinterest")) return 22;
        if (k.contains("netflix")) return 23;
        if (k.contains("play.store") || k.contains("vending") || k.contains("play store")) return 24;
        return -1;
    }

    /** Dibuja el ícono de línea centrado en (cx, cy) con lado s. */
    /** Grosor relativo del trazo (1 = normal). */
    private static float weight = 1f;

    static boolean draw(Canvas c, int kind, float cx, float cy, float s, int col) {
        if (kind < 0) return false;
        float h = s / 2f, w = Math.max(1.2f, s * 0.075f * weight);
        st.setColor(col);
        st.setStrokeWidth(w);
        fl.setColor(col);
        switch (kind) {
            case 0:
            case 1: { // WhatsApp / Business: burbuja redonda con cola y auricular
                p.reset();
                r.set(cx - h * 0.85f, cy - h * 0.85f, cx + h * 0.85f, cy + h * 0.85f);
                p.addArc(r, 120, 300);
                c.drawPath(p, st);
                p.reset();
                p.moveTo(cx - h * 0.42f, cy + h * 0.74f);
                p.lineTo(cx - h * 0.85f, cy + h * 0.85f);
                p.lineTo(cx - h * 0.74f, cy + h * 0.42f);
                c.drawPath(p, st);
                phone(c, cx + h * 0.02f, cy + h * 0.02f, h * 0.48f, st);
                if (kind == 1) {
                    fl.setColor(col);
                    c.drawCircle(cx + h * 0.72f, cy - h * 0.72f, h * 0.24f, fl);
                }
                return true;
            }
            case 2: { // Facebook "f"
                p.reset();
                p.moveTo(cx + h * 0.05f, cy + h * 0.9f);
                p.lineTo(cx + h * 0.05f, cy - h * 0.3f);
                p.quadTo(cx + h * 0.05f, cy - h * 0.85f, cx + h * 0.55f, cy - h * 0.85f);
                c.drawPath(p, st);
                c.drawLine(cx - h * 0.35f, cy - h * 0.1f, cx + h * 0.45f, cy - h * 0.1f, st);
                return true;
            }
            case 3: { // Instagram
                r.set(cx - h * 0.8f, cy - h * 0.8f, cx + h * 0.8f, cy + h * 0.8f);
                c.drawRoundRect(r, h * 0.28f, h * 0.28f, st);
                c.drawCircle(cx, cy, h * 0.36f, st);
                c.drawCircle(cx + h * 0.48f, cy - h * 0.48f, w * 0.7f, fl);
                return true;
            }
            case 4: { // TikTok: nota
                c.drawLine(cx + h * 0.05f, cy - h * 0.85f, cx + h * 0.05f, cy + h * 0.35f, st);
                c.drawCircle(cx - h * 0.3f, cy + h * 0.38f, h * 0.36f, st);
                p.reset();
                p.moveTo(cx + h * 0.05f, cy - h * 0.85f);
                p.quadTo(cx + h * 0.15f, cy - h * 0.35f, cx + h * 0.7f, cy - h * 0.35f);
                c.drawPath(p, st);
                return true;
            }
            case 5: { // Telegram: avión de papel
                p.reset();
                p.moveTo(cx - h * 0.85f, cy - h * 0.05f);
                p.lineTo(cx + h * 0.85f, cy - h * 0.75f);
                p.lineTo(cx + h * 0.4f, cy + h * 0.75f);
                p.lineTo(cx - h * 0.1f, cy + h * 0.2f);
                p.close();
                c.drawPath(p, st);
                c.drawLine(cx - h * 0.1f, cy + h * 0.2f, cx + h * 0.85f, cy - h * 0.75f, st);
                return true;
            }
            case 6: { // YouTube
                r.set(cx - h * 0.9f, cy - h * 0.6f, cx + h * 0.9f, cy + h * 0.6f);
                c.drawRoundRect(r, h * 0.3f, h * 0.3f, st);
                p.reset();
                p.moveTo(cx - h * 0.22f, cy - h * 0.3f);
                p.lineTo(cx + h * 0.35f, cy);
                p.lineTo(cx - h * 0.22f, cy + h * 0.3f);
                p.close();
                c.drawPath(p, st);
                return true;
            }
            case 7: phone(c, cx, cy, h * 0.95f, st);
                return true;
            case 8: { // cámara
                r.set(cx - h * 0.9f, cy - h * 0.5f, cx + h * 0.9f, cy + h * 0.72f);
                c.drawRoundRect(r, h * 0.2f, h * 0.2f, st);
                p.reset();
                p.moveTo(cx - h * 0.4f, cy - h * 0.5f);
                p.lineTo(cx - h * 0.25f, cy - h * 0.78f);
                p.lineTo(cx + h * 0.25f, cy - h * 0.78f);
                p.lineTo(cx + h * 0.4f, cy - h * 0.5f);
                c.drawPath(p, st);
                c.drawCircle(cx, cy + h * 0.1f, h * 0.34f, st);
                return true;
            }
            case 9:
            case 15: { // mensajes / messenger
                r.set(cx - h * 0.85f, cy - h * 0.75f, cx + h * 0.85f, cy + h * 0.45f);
                c.drawRoundRect(r, h * 0.3f, h * 0.3f, st);
                p.reset();
                p.moveTo(cx - h * 0.45f, cy + h * 0.45f);
                p.lineTo(cx - h * 0.55f, cy + h * 0.9f);
                p.lineTo(cx, cy + h * 0.45f);
                c.drawPath(p, st);
                if (kind == 9) {
                    c.drawLine(cx - h * 0.45f, cy - h * 0.32f, cx + h * 0.45f, cy - h * 0.32f, st);
                    c.drawLine(cx - h * 0.45f, cy + h * 0.02f, cx + h * 0.2f, cy + h * 0.02f, st);
                } else {
                    p.reset();
                    p.moveTo(cx - h * 0.45f, cy + h * 0.05f);
                    p.lineTo(cx - h * 0.12f, cy - h * 0.3f);
                    p.lineTo(cx + h * 0.12f, cy - h * 0.05f);
                    p.lineTo(cx + h * 0.45f, cy - h * 0.4f);
                    c.drawPath(p, st);
                }
                return true;
            }
            case 10: { // navegador
                c.drawCircle(cx, cy, h * 0.85f, st);
                c.drawCircle(cx, cy, h * 0.32f, st);
                for (int i = 0; i < 3; i++) {
                    double a = Math.toRadians(-90 + i * 120);
                    float x0 = cx + (float) Math.cos(a) * h * 0.32f, y0 = cy + (float) Math.sin(a) * h * 0.32f;
                    double b = a + Math.toRadians(70);
                    c.drawLine(x0, y0, cx + (float) Math.cos(b) * h * 0.85f, cy + (float) Math.sin(b) * h * 0.85f, st);
                }
                return true;
            }
            case 11: { // correo
                r.set(cx - h * 0.9f, cy - h * 0.62f, cx + h * 0.9f, cy + h * 0.62f);
                c.drawRoundRect(r, h * 0.15f, h * 0.15f, st);
                p.reset();
                p.moveTo(cx - h * 0.9f, cy - h * 0.55f);
                p.lineTo(cx, cy + h * 0.1f);
                p.lineTo(cx + h * 0.9f, cy - h * 0.55f);
                c.drawPath(p, st);
                return true;
            }
            case 12: { // mapas: pin
                p.reset();
                p.moveTo(cx, cy + h * 0.9f);
                p.cubicTo(cx - h * 0.95f, cy - h * 0.05f, cx - h * 0.6f, cy - h * 0.9f, cx, cy - h * 0.9f);
                p.cubicTo(cx + h * 0.6f, cy - h * 0.9f, cx + h * 0.95f, cy - h * 0.05f, cx, cy + h * 0.9f);
                c.drawPath(p, st);
                c.drawCircle(cx, cy - h * 0.3f, h * 0.25f, st);
                return true;
            }
            case 13: { // música
                c.drawCircle(cx - h * 0.4f, cy + h * 0.5f, h * 0.28f, st);
                c.drawCircle(cx + h * 0.5f, cy + h * 0.35f, h * 0.28f, st);
                c.drawLine(cx - h * 0.12f, cy + h * 0.5f, cx - h * 0.12f, cy - h * 0.7f, st);
                c.drawLine(cx + h * 0.78f, cy + h * 0.35f, cx + h * 0.78f, cy - h * 0.85f, st);
                c.drawLine(cx - h * 0.12f, cy - h * 0.7f, cx + h * 0.78f, cy - h * 0.85f, st);
                return true;
            }
            case 14: { // Claude: destello
                for (int i = 0; i < 12; i++) {
                    double a = Math.toRadians(i * 30 + 8);
                    float l0 = h * 0.18f, l1 = h * (i % 2 == 0 ? 0.92f : 0.7f);
                    c.drawLine(cx + (float) Math.cos(a) * l0, cy + (float) Math.sin(a) * l0, cx + (float) Math.cos(a) * l1, cy + (float) Math.sin(a) * l1, st);
                }
                return true;
            }
            case 16: { // ChatGPT: nudo de hexágonos
                hex(c, cx, cy, h * 0.85f, 0);
                hex(c, cx, cy, h * 0.42f, 30);
                return true;
            }
            case 17: { // Nequi: N redondeada
                p.reset();
                p.moveTo(cx - h * 0.55f, cy + h * 0.75f);
                p.lineTo(cx - h * 0.55f, cy - h * 0.75f);
                p.lineTo(cx + h * 0.55f, cy + h * 0.75f);
                p.lineTo(cx + h * 0.55f, cy - h * 0.75f);
                c.drawPath(p, st);
                c.drawCircle(cx + h * 0.82f, cy - h * 0.75f, w * 0.9f, fl);
                return true;
            }
            case 18: { // fotos: molinete
                for (int k = 0; k < 4; k++) {
                    c.save();
                    c.rotate(90f * k, cx, cy);
                    p.reset();
                    p.moveTo(cx, cy);
                    p.lineTo(cx, cy - h * 0.88f);
                    p.cubicTo(cx + h * 0.85f, cy - h * 0.88f, cx + h * 0.88f, cy - h * 0.1f, cx, cy);
                    c.drawPath(p, st);
                    c.restore();
                }
                return true;
            }
            case 19: { // ajustes: engranaje
                c.drawCircle(cx, cy, h * 0.3f, st);
                p.reset();
                for (int i = 0; i < 16; i++) {
                    double a = Math.toRadians(i * 22.5);
                    float rr = i % 2 == 0 ? h * 0.85f : h * 0.62f;
                    float x = cx + (float) Math.cos(a) * rr, y = cy + (float) Math.sin(a) * rr;
                    if (i == 0) p.moveTo(x, y);
                    else p.lineTo(x, y);
                }
                p.close();
                c.drawPath(p, st);
                return true;
            }
            case 20: { // calculadora
                r.set(cx - h * 0.7f, cy - h * 0.9f, cx + h * 0.7f, cy + h * 0.9f);
                c.drawRoundRect(r, h * 0.18f, h * 0.18f, st);
                c.drawLine(cx - h * 0.4f, cy - h * 0.45f, cx + h * 0.4f, cy - h * 0.45f, st);
                for (int i = 0; i < 4; i++) c.drawCircle(cx + (i % 2 == 0 ? -h * 0.3f : h * 0.3f), cy + (i < 2 ? h * 0.05f : h * 0.5f), w * 0.8f, fl);
                return true;
            }
            case 21: { // X
                c.drawLine(cx - h * 0.7f, cy - h * 0.75f, cx + h * 0.7f, cy + h * 0.75f, st);
                c.drawLine(cx + h * 0.7f, cy - h * 0.75f, cx - h * 0.7f, cy + h * 0.75f, st);
                return true;
            }
            case 22: { // Pinterest
                c.drawCircle(cx, cy, h * 0.85f, st);
                r.set(cx - h * 0.25f, cy - h * 0.45f, cx + h * 0.4f, cy + h * 0.15f);
                c.drawArc(r, -90, 200, false, st);
                c.drawLine(cx - h * 0.1f, cy - h * 0.45f, cx - h * 0.35f, cy + h * 0.75f, st);
                return true;
            }
            case 23: { // Netflix "N"
                c.drawLine(cx - h * 0.45f, cy - h * 0.85f, cx - h * 0.45f, cy + h * 0.85f, st);
                c.drawLine(cx + h * 0.45f, cy - h * 0.85f, cx + h * 0.45f, cy + h * 0.85f, st);
                c.drawLine(cx - h * 0.45f, cy - h * 0.85f, cx + h * 0.45f, cy + h * 0.85f, st);
                return true;
            }
            case 24: { // Play Store
                p.reset();
                p.moveTo(cx - h * 0.6f, cy - h * 0.85f);
                p.lineTo(cx + h * 0.8f, cy);
                p.lineTo(cx - h * 0.6f, cy + h * 0.85f);
                p.close();
                c.drawPath(p, st);
                c.drawLine(cx - h * 0.6f, cy - h * 0.85f, cx + h * 0.2f, cy + h * 0.35f, st);
                c.drawLine(cx - h * 0.6f, cy + h * 0.85f, cx + h * 0.2f, cy - h * 0.35f, st);
                return true;
            }
        }
        return false;
    }

    /**
     * Variante maciza para botones claros (estilo neumórfico): las marcas que en la referencia son
     * sólidas (f, YouTube, TikTok, teléfono, cámara, nota, engranaje...) se rellenan; el resto va con
     * trazo más grueso.
     */
    static boolean drawSolid(Canvas c, int kind, float cx, float cy, float s, int col) {
        if (kind < 0) return false;
        float h = s / 2f, w = Math.max(1.4f, s * 0.1f);
        st.setColor(col);
        st.setStrokeWidth(w);
        fl.setColor(col);
        fl.setStyle(Paint.Style.FILL);
        switch (kind) {
            case 0:
            case 1: { // burbuja de contorno con auricular macizo
                p.reset();
                r.set(cx - h * 0.85f, cy - h * 0.85f, cx + h * 0.85f, cy + h * 0.85f);
                p.addArc(r, 120, 300);
                c.drawPath(p, st);
                p.reset();
                p.moveTo(cx - h * 0.42f, cy + h * 0.74f);
                p.lineTo(cx - h * 0.88f, cy + h * 0.88f);
                p.lineTo(cx - h * 0.74f, cy + h * 0.42f);
                c.drawPath(p, st);
                phone(c, cx + h * 0.02f, cy + h * 0.02f, h * 0.46f, fl);
                if (kind == 1) c.drawCircle(cx + h * 0.74f, cy - h * 0.74f, h * 0.24f, fl);
                return true;
            }
            case 2: { // f maciza
                p.reset();
                p.moveTo(cx - h * 0.08f, cy + h * 0.95f);
                p.lineTo(cx - h * 0.08f, cy - h * 0.38f);
                p.cubicTo(cx - h * 0.08f, cy - h * 0.84f, cx + h * 0.2f, cy - h * 0.98f, cx + h * 0.58f, cy - h * 0.95f);
                p.lineTo(cx + h * 0.58f, cy - h * 0.62f);
                p.cubicTo(cx + h * 0.38f, cy - h * 0.64f, cx + h * 0.28f, cy - h * 0.56f, cx + h * 0.28f, cy - h * 0.36f);
                p.lineTo(cx + h * 0.28f, cy + h * 0.95f);
                p.close();
                c.drawPath(p, fl);
                c.drawRect(cx - h * 0.4f, cy - h * 0.24f, cx + h * 0.55f, cy + h * 0.08f, fl);
                return true;
            }
            case 4: { // TikTok: nota gruesa
                st.setStrokeWidth(s * 0.16f);
                c.drawLine(cx + h * 0.14f, cy - h * 0.78f, cx + h * 0.14f, cy + h * 0.34f, st);
                c.drawCircle(cx - h * 0.24f, cy + h * 0.38f, h * 0.3f, st);
                p.reset();
                p.moveTo(cx + h * 0.14f, cy - h * 0.78f);
                p.quadTo(cx + h * 0.24f, cy - h * 0.38f, cx + h * 0.7f, cy - h * 0.36f);
                c.drawPath(p, st);
                return true;
            }
            case 5: { // Telegram: avión macizo
                p.reset();
                p.moveTo(cx - h * 0.88f, cy - h * 0.04f);
                p.lineTo(cx + h * 0.86f, cy - h * 0.74f);
                p.lineTo(cx + h * 0.42f, cy + h * 0.76f);
                p.lineTo(cx + h * 0.02f, cy + h * 0.3f);
                p.lineTo(cx - h * 0.2f, cy + h * 0.62f);
                p.lineTo(cx - h * 0.24f, cy + h * 0.2f);
                p.close();
                c.drawPath(p, fl);
                return true;
            }
            case 6: { // YouTube macizo con triángulo calado
                p.reset();
                p.setFillType(Path.FillType.EVEN_ODD);
                r.set(cx - h * 0.95f, cy - h * 0.64f, cx + h * 0.95f, cy + h * 0.64f);
                p.addRoundRect(r, h * 0.3f, h * 0.3f, Path.Direction.CW);
                p.moveTo(cx - h * 0.24f, cy - h * 0.32f);
                p.lineTo(cx + h * 0.38f, cy);
                p.lineTo(cx - h * 0.24f, cy + h * 0.32f);
                p.close();
                c.drawPath(p, fl);
                p.setFillType(Path.FillType.WINDING);
                return true;
            }
            case 7:
                phone(c, cx, cy, h * 0.95f, fl);
                return true;
            case 8: { // cámara maciza con lente calada
                p.reset();
                p.setFillType(Path.FillType.EVEN_ODD);
                r.set(cx - h * 0.92f, cy - h * 0.5f, cx + h * 0.92f, cy + h * 0.74f);
                p.addRoundRect(r, h * 0.2f, h * 0.2f, Path.Direction.CW);
                p.addCircle(cx, cy + h * 0.12f, h * 0.36f, Path.Direction.CW);
                p.addCircle(cx, cy + h * 0.12f, h * 0.2f, Path.Direction.CW);
                c.drawPath(p, fl);
                p.setFillType(Path.FillType.WINDING);
                p.reset();
                p.moveTo(cx - h * 0.42f, cy - h * 0.48f);
                p.lineTo(cx - h * 0.26f, cy - h * 0.78f);
                p.lineTo(cx + h * 0.26f, cy - h * 0.78f);
                p.lineTo(cx + h * 0.42f, cy - h * 0.48f);
                p.close();
                c.drawPath(p, fl);
                return true;
            }
            case 13: { // nota musical maciza
                c.drawCircle(cx - h * 0.42f, cy + h * 0.52f, h * 0.3f, fl);
                c.drawCircle(cx + h * 0.48f, cy + h * 0.36f, h * 0.3f, fl);
                st.setStrokeWidth(s * 0.09f);
                c.drawLine(cx - h * 0.16f, cy + h * 0.5f, cx - h * 0.16f, cy - h * 0.66f, st);
                c.drawLine(cx + h * 0.74f, cy + h * 0.34f, cx + h * 0.74f, cy - h * 0.84f, st);
                st.setStrokeWidth(s * 0.2f);
                st.setStrokeCap(Paint.Cap.BUTT);
                c.drawLine(cx - h * 0.2f, cy - h * 0.62f, cx + h * 0.78f, cy - h * 0.8f, st);
                st.setStrokeCap(Paint.Cap.ROUND);
                return true;
            }
            case 19: { // engranaje macizo
                p.reset();
                p.setFillType(Path.FillType.EVEN_ODD);
                for (int i = 0; i < 16; i++) {
                    double a = Math.toRadians(i * 22.5);
                    float rr = i % 2 == 0 ? h * 0.9f : h * 0.66f;
                    float x = cx + (float) Math.cos(a) * rr, y = cy + (float) Math.sin(a) * rr;
                    if (i == 0) p.moveTo(x, y);
                    else p.lineTo(x, y);
                }
                p.close();
                p.addCircle(cx, cy, h * 0.28f, Path.Direction.CW);
                c.drawPath(p, fl);
                p.setFillType(Path.FillType.WINDING);
                return true;
            }
            case 23: { // N de Netflix maciza
                st.setStrokeCap(Paint.Cap.BUTT);
                st.setStrokeWidth(s * 0.2f);
                c.drawLine(cx - h * 0.45f, cy - h * 0.88f, cx - h * 0.45f, cy + h * 0.88f, st);
                c.drawLine(cx + h * 0.45f, cy - h * 0.88f, cx + h * 0.45f, cy + h * 0.88f, st);
                c.drawLine(cx - h * 0.45f, cy - h * 0.88f, cx + h * 0.45f, cy + h * 0.88f, st);
                st.setStrokeCap(Paint.Cap.ROUND);
                return true;
            }
            case 24: { // Play Store macizo
                p.reset();
                p.moveTo(cx - h * 0.62f, cy - h * 0.88f);
                p.lineTo(cx + h * 0.82f, cy);
                p.lineTo(cx - h * 0.62f, cy + h * 0.88f);
                p.close();
                c.drawPath(p, fl);
                return true;
            }
        }
        // resto: el mismo dibujo con trazo más grueso
        weight = 1.32f;
        boolean ok = draw(c, kind, cx, cy, s, col);
        weight = 1f;
        return ok;
    }

    private static void phone(Canvas c, float cx, float cy, float h, Paint pt) {
        p.reset();
        p.moveTo(cx - h * 0.55f, cy - h * 0.85f);
        p.lineTo(cx - h * 0.2f, cy - h * 0.85f);
        p.lineTo(cx - h * 0.05f, cy - h * 0.45f);
        p.lineTo(cx - h * 0.3f, cy - h * 0.25f);
        p.quadTo(cx - h * 0.05f, cy + h * 0.25f, cx + h * 0.3f, cy + h * 0.35f);
        p.lineTo(cx + h * 0.48f, cy + h * 0.08f);
        p.lineTo(cx + h * 0.88f, cy + h * 0.25f);
        p.lineTo(cx + h * 0.88f, cy + h * 0.6f);
        p.quadTo(cx + h * 0.4f, cy + h * 1.0f, cx - h * 0.35f, cy + h * 0.35f);
        p.quadTo(cx - h * 1.0f, cy - h * 0.3f, cx - h * 0.55f, cy - h * 0.85f);
        p.close();
        c.drawPath(p, pt);
    }

    private static void hex(Canvas c, float cx, float cy, float rr, float rot) {
        p.reset();
        for (int i = 0; i < 6; i++) {
            double a = Math.toRadians(60 * i - 90 + rot);
            float x = cx + (float) Math.cos(a) * rr, y = cy + (float) Math.sin(a) * rr;
            if (i == 0) p.moveTo(x, y);
            else p.lineTo(x, y);
        }
        p.close();
        c.drawPath(p, st);
    }
}
