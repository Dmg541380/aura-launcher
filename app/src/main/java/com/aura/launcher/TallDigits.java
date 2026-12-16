package com.aura.launcher;

import android.graphics.Path;
import android.graphics.RectF;

/**
 * Dígitos altos y estrechos (estilo reloj de pantalla de bloqueo "estirado") construidos como línea
 * central: se dibujan con un Paint en STROKE (extremos planos, uniones en ángulo) del grosor pedido,
 * así sirven para cualquier alto, ancho y peso sin deformar el trazo.
 */
final class TallDigits {
    private static final RectF o = new RectF();

    private TallDigits() {
    }

    /** Ancho de cada carácter relativo al de un dígito normal. */
    static float adv(char ch) {
        if (ch == '1') return 0.64f;
        if (ch == ':') return 0.5f;
        return 1f;
    }

    /** Ancho total de un texto con dígitos de ancho w y separación gap. */
    static float width(String s, float w, float gap) {
        float t = 0;
        for (int i = 0; i < s.length(); i++) t += adv(s.charAt(i)) * w + (i > 0 ? gap : 0);
        return t;
    }

    /**
     * Agrega el texto completo; los dos puntos se devuelven aparte en dots (cx, cy, r por punto) para
     * dibujarlos rellenos. Devuelve la cantidad de puntos escritos en dots.
     */
    static int addText(Path p, float[] dots, String s, float x, float top, float w, float h, float sw, float gap) {
        int n = 0;
        for (int i = 0; i < s.length(); i++) {
            char ch = s.charAt(i);
            float cw = adv(ch) * w;
            if (ch == ':') {
                if (dots != null && n + 6 <= dots.length) {
                    float r = sw * 0.58f, cx = x + cw / 2f;
                    dots[n] = cx;
                    dots[n + 1] = top + h * 0.3f;
                    dots[n + 2] = r;
                    dots[n + 3] = cx;
                    dots[n + 4] = top + h * 0.72f;
                    dots[n + 5] = r;
                    n += 6;
                }
            } else add(p, ch, x, top, cw, h, sw);
            x += cw + gap;
        }
        return n;
    }

    /** Línea central de un dígito dentro de la caja x..x+w, top..top+h para un trazo de grosor sw. */
    static void add(Path p, char ch, float x, float top, float w, float h, float sw) {
        float hs = sw / 2f;
        float L = x + hs, R = x + w - hs, T = top + hs, B = top + h - hs;
        float rr = (R - L) / 2f;
        float bottom = top + h;
        switch (ch) {
            case '0':
                o.set(L, T, R, B);
                p.addRoundRect(o, rr, rr, Path.Direction.CW);
                break;
            case '1': {
                float fl = (R - L) * 0.98f;
                p.moveTo(R - fl, T + fl * 0.62f + sw * 0.2f);
                p.lineTo(R, T + sw * 0.18f);
                p.lineTo(R, bottom);
                break;
            }
            case '2': {
                p.moveTo(L, T + rr * 1.05f);
                o.set(L, T, R, T + 2 * rr);
                p.arcTo(o, 180, 180, false);
                float yk = T + rr + (B - T) * 0.1f;
                p.lineTo(R, yk);
                p.cubicTo(R, yk + (B - T) * 0.16f, L, B - (B - T) * 0.36f, L, B - rr * 0.2f);
                p.lineTo(L, B);
                p.lineTo(x + w, B);
                break;
            }
            case '3': {
                float ym = T + (B - T) * 0.47f, r2 = rr * 0.92f;
                p.moveTo(L, T + rr * 1.05f);
                o.set(L, T, R, T + 2 * rr);
                p.arcTo(o, 180, 180, false);
                p.lineTo(R, ym - r2);
                o.set(R - 2 * r2, ym - 2 * r2, R, ym);
                p.arcTo(o, 0, 90, false);
                p.lineTo(L + (R - L) * 0.3f, ym);
                p.moveTo(L + (R - L) * 0.3f, ym);
                p.lineTo(R - rr, ym);
                o.set(R - 2 * rr, ym, R, ym + 2 * rr);
                p.arcTo(o, 270, 90, false);
                p.lineTo(R, B - rr);
                o.set(L, B - 2 * rr, R, B);
                p.arcTo(o, 0, 180, false);
                p.lineTo(L, B - rr * 1.05f);
                break;
            }
            case '4': {
                float sx = R - (R - L) * 0.2f, yc = T + (B - T) * 0.74f;
                p.moveTo(x + w, yc);
                p.lineTo(L, yc);
                p.lineTo(sx, T);
                p.lineTo(sx, bottom);
                break;
            }
            case '5': {
                float yb = T + (B - T) * 0.3f;
                p.moveTo(x + w, T);
                p.lineTo(L, T);
                p.lineTo(L, yb + rr * 0.95f);
                o.set(L, yb, R, yb + 2 * rr);
                p.arcTo(o, 180, 180, false);
                p.lineTo(R, B - rr);
                o.set(L, B - 2 * rr, R, B);
                p.arcTo(o, 0, 180, false);
                p.lineTo(L, B - rr * 1.25f);
                break;
            }
            case '6': {
                float yb = T + (B - T) * 0.36f;
                p.moveTo(R, T + (B - T) * 0.29f);
                p.lineTo(R, T + rr);
                o.set(L, T, R, T + 2 * rr);
                p.arcTo(o, 0, -180, false);
                p.lineTo(L, B - rr);
                o.set(L, yb, R, B);
                p.addRoundRect(o, rr, rr, Path.Direction.CW);
                break;
            }
            case '7': {
                p.moveTo(x, T);
                p.lineTo(R, T);
                p.lineTo(R, T + rr * 0.4f);
                p.cubicTo(R, T + (B - T) * 0.3f, L + (R - L) * 0.28f, T + (B - T) * 0.55f, L + (R - L) * 0.28f, bottom);
                break;
            }
            case '8': {
                float ym = T + (B - T) * 0.46f, in = (R - L) * 0.06f;
                float ru = (R - L - 2 * in) / 2f;
                o.set(L + in, T, R - in, ym);
                p.addRoundRect(o, ru, ru, Path.Direction.CW);
                o.set(L, ym, R, B);
                p.addRoundRect(o, rr, rr, Path.Direction.CW);
                break;
            }
            case '9': {
                float yb = B - (B - T) * 0.36f;
                o.set(L, T, R, yb);
                p.addRoundRect(o, rr, rr, Path.Direction.CW);
                p.moveTo(R, T + rr);
                p.lineTo(R, B - rr);
                o.set(L, B - 2 * rr, R, B);
                p.arcTo(o, 0, 180, false);
                p.lineTo(L, B - (B - T) * 0.29f);
                break;
            }
            default:
        }
    }
}
