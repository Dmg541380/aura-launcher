package com.aura.launcher;

import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;

/**
 * Dibuja a Auri: cachetón, ojos grandes con brillos, brotecito en la cabeza.
 * Lo usan la pantalla de inicio (PetView) y el Auri que se asoma en WhatsApp (PeekView).
 * Sin asignar memoria por cuadro.
 */
final class AuriPainter {
    static final int EYE_OPEN = 0, EYE_CLOSED = 1, EYE_HAPPY = 2, EYE_WIDE = 3, EYE_DIZZY = 4, EYE_HEART = 5, EYE_SAD = 6;
    static final int M_SMILE = 0, M_OPEN = 1, M_FROWN = 2, M_CHOMP = 3, M_TONGUE = 4, M_FLAT = 5, M_CAT = 6;

    static final int SKIN_AURI = 0, SKIN_CACAO = 1, SKIN_PUPPY = 2, SKIN_MANDA = 3;
    static final String[] SKIN_NAMES = {"Auri (menta)", "Cacao (café)", "Perrito", "Mandarina"};
    static final int[] SKIN_COLORS = {0xFF9CF2D4, 0xFFB98563, 0xFFE8BC86, 0xFFFF7F22};

    // estado que se llena antes de draw()
    int skin = SKIN_AURI;
    float wag;              // velocidad de la colita (perrito)
    int color = 0xFF8FF5CF;
    int eyes = EYE_OPEN, mouth = M_SMILE;
    float mouthOpen;        // 0..1
    float lookX, lookY;     // -1..1
    float blink = 1;        // 1 abierto, 0 cerrado
    float squash;           // + aplastado, - estirado
    float dirt;             // 0..1
    float blush = 0.5f;     // 0..1
    float armL, armR;       // ángulo de brazos (-1..1)
    float legs;             // fase de caminar (-1..1)
    boolean dangling;       // lo tienen agarrado
    boolean brows;          // cejas preocupadas
    boolean nightcap;       // gorrito de dormir
    float t;                // tiempo (para el brote y moscas)

    private final Paint body = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint belly = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint ink = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint white = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint line = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint cheek = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint leaf = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint misc = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint outline = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF r = new RectF();
    private final Path p = new Path();

    AuriPainter() {
        ink.setColor(0xFF1B1F2A);
        white.setColor(Color.WHITE);
        line.setStyle(Paint.Style.STROKE);
        line.setStrokeCap(Paint.Cap.ROUND);
        line.setStrokeJoin(Paint.Join.ROUND);
        line.setColor(0xFF1B1F2A);
        cheek.setColor(0xFFFF8FB1);
        leaf.setColor(0xFF4FD98A);
        outline.setStyle(Paint.Style.STROKE);
        outline.setColor(0x33000000);
    }

    static int mix(int a, int b, float f) {
        return Color.rgb((int) (Color.red(a) + (Color.red(b) - Color.red(a)) * f),
                (int) (Color.green(a) + (Color.green(b) - Color.green(a)) * f),
                (int) (Color.blue(a) + (Color.blue(b) - Color.blue(a)) * f));
    }

    /** cx = centro, gy = suelo (donde apoyan los pies), R = radio base. */
    void draw(Canvas c, float cx, float gy, float R) {
        if (skin == SKIN_MANDA) {
            drawBlob(c, cx, gy, R);
            return;
        }
        if (pixel) {
            drawPixel(c, cx, gy, R);
            return;
        }
        float bw = R * 1.18f * (1 + squash * 0.35f);
        float bh = R * (1 - squash * 0.3f);
        float bottom = gy - R * 0.12f;
        float top = bottom - bh * 2;
        float cy = (top + bottom) / 2f;

        // patitas
        float lift = dangling ? R * 0.18f : 0;
        float l1 = dangling ? (float) Math.sin(t * 9) * R * 0.08f : Math.max(0, legs) * -R * 0.16f;
        float l2 = dangling ? (float) Math.cos(t * 9) * R * 0.08f : Math.max(0, -legs) * -R * 0.16f;
        int feet = mix(color, 0xFF000000, 0.25f);
        misc.setColor(feet);
        r.set(cx - bw * 0.55f - R * 0.2f, bottom - R * 0.1f + l1 + lift, cx - bw * 0.55f + R * 0.22f, gy + l1 + lift);
        c.drawOval(r, misc);
        r.set(cx + bw * 0.55f - R * 0.22f, bottom - R * 0.1f + l2 + lift, cx + bw * 0.55f + R * 0.2f, gy + l2 + lift);
        c.drawOval(r, misc);

        // bracitos
        drawArm(c, cx - bw * 0.96f, cy + bh * 0.25f, R, -1, armL, feet);
        drawArm(c, cx + bw * 0.96f, cy + bh * 0.25f, R, 1, armR, feet);

        int dark = mix(color, 0xFF000000, 0.32f);
        if (skin == SKIN_AURI) {
            // brote en la cabeza
            float sway = (float) Math.sin(t * 2.2f) * 0.25f;
            line.setColor(0xFF3BB873);
            line.setStrokeWidth(R * 0.08f);
            float sx = cx, sy = top + R * 0.04f;
            float tx = sx + sway * R * 0.4f, ty = sy - R * 0.38f;
            c.drawLine(sx, sy, tx, ty, line);
            drawLeaf(c, tx, ty, R * 0.3f, -35 + sway * 40);
            drawLeaf(c, tx, ty, R * 0.24f, 215 + sway * 40);
            line.setColor(0xFF1B1F2A);
        } else if (skin == SKIN_CACAO) {
            // orejitas redondas
            misc.setColor(color);
            c.drawCircle(cx - bw * 0.62f, top + bh * 0.22f, R * 0.3f, misc);
            c.drawCircle(cx + bw * 0.62f, top + bh * 0.22f, R * 0.3f, misc);
            misc.setColor(mix(color, 0xFFFFD9C2, 0.5f));
            c.drawCircle(cx - bw * 0.62f, top + bh * 0.22f, R * 0.16f, misc);
            c.drawCircle(cx + bw * 0.62f, top + bh * 0.22f, R * 0.16f, misc);
        } else {
            // colita que se mueve
            float w = (float) Math.sin(t * (6 + wag * 14)) * (0.3f + wag * 0.6f);
            line.setColor(color);
            line.setStrokeWidth(R * 0.2f);
            p.reset();
            float bx = cx + bw * 0.85f, by = bottom - bh * 0.6f;
            p.moveTo(bx, by);
            p.quadTo(bx + R * 0.45f, by - R * 0.1f, bx + R * 0.35f + w * R * 0.3f, by - R * 0.55f);
            c.drawPath(p, line);
            line.setColor(0xFF1B1F2A);
        }

        // cuerpo
        body.setColor(color);
        r.set(cx - bw, top, cx + bw, bottom);
        c.drawOval(r, body);
        outline.setStrokeWidth(R * 0.04f);
        c.drawOval(r, outline);
        belly.setColor(mix(color, Color.WHITE, 0.45f));
        r.set(cx - bw * 0.55f, cy + bh * 0.05f, cx + bw * 0.55f, bottom - bh * 0.06f);
        c.drawOval(r, belly);
        // brillo
        misc.setColor(0x73FFFFFF);
        r.set(cx - bw * 0.62f, top + bh * 0.22f, cx - bw * 0.22f, top + bh * 0.52f);
        c.drawOval(r, misc);

        if (skin == SKIN_PUPPY) {
            // mancha en un ojo y orejas caídas
            misc.setColor(mix(color, 0xFF7A4A2A, 0.55f));
            r.set(cx + bw * 0.12f, cy - bh * 0.5f, cx + bw * 0.68f, cy + bh * 0.12f);
            c.drawOval(r, misc);
            float flap = (float) Math.sin(t * 3) * 6 + (dangling ? 25 : 0);
            for (int s = -1; s <= 1; s += 2) {
                c.save();
                c.rotate(s * (18 + flap), cx + s * bw * 0.78f, top + bh * 0.2f);
                misc.setColor(dark);
                r.set(cx + s * bw * 0.78f - R * 0.24f, top + bh * 0.05f, cx + s * bw * 0.78f + R * 0.24f, top + bh * 0.95f);
                c.drawOval(r, misc);
                c.restore();
            }
        } else if (skin == SKIN_CACAO) {
            // corazoncito en la pancita
            heart(c, cx, cy + bh * 0.55f, R * 0.12f, mix(color, 0xFFFF8FB1, 0.6f));
        }

        // suciedad
        if (dirt > 0.05f) {
            misc.setColor(Color.argb((int) (150 * dirt), 120, 84, 50));
            c.drawCircle(cx + bw * 0.45f, cy + bh * 0.35f, R * 0.13f, misc);
            c.drawCircle(cx - bw * 0.3f, cy + bh * 0.6f, R * 0.09f, misc);
            c.drawCircle(cx + bw * 0.1f, top + bh * 0.35f, R * 0.07f, misc);
        }

        // gorrito de dormir
        if (nightcap) {
            misc.setColor(0xFF7A8CFF);
            p.reset();
            p.moveTo(cx - bw * 0.6f, top + bh * 0.35f);
            p.quadTo(cx, top - R * 0.5f, cx + bw * 0.95f, top - R * 0.15f);
            p.quadTo(cx + bw * 0.4f, top + bh * 0.05f, cx + bw * 0.5f, top + bh * 0.3f);
            p.close();
            c.drawPath(p, misc);
            white.setAlpha(255);
            c.drawCircle(cx + bw * 0.95f, top - R * 0.15f, R * 0.13f, white);
        }

        float ey = cy - bh * 0.08f;
        float ex = bw * 0.4f;
        float lx = lookX * R * 0.1f, ly = lookY * R * 0.07f;

        // cachetes
        cheek.setAlpha((int) (90 + 120 * blush));
        r.set(cx - bw * 0.86f, ey + R * 0.2f, cx - bw * 0.48f, ey + R * 0.46f);
        c.drawOval(r, cheek);
        r.set(cx + bw * 0.48f, ey + R * 0.2f, cx + bw * 0.86f, ey + R * 0.46f);
        c.drawOval(r, cheek);

        // ojos
        line.setStrokeWidth(R * 0.09f);
        for (int s = -1; s <= 1; s += 2) {
            float x = cx + s * ex;
            switch (eyes) {
                case EYE_CLOSED:
                    r.set(x - R * 0.2f, ey - R * 0.12f, x + R * 0.2f, ey + R * 0.14f);
                    c.drawArc(r, 15, 150, false, line);
                    break;
                case EYE_HAPPY:
                    r.set(x - R * 0.2f, ey - R * 0.12f, x + R * 0.2f, ey + R * 0.2f);
                    c.drawArc(r, 195, 150, false, line);
                    break;
                case EYE_WIDE:
                    c.drawCircle(x, ey, R * 0.27f, white);
                    c.drawCircle(x + lx * 0.4f, ey, R * 0.09f, ink);
                    break;
                case EYE_DIZZY:
                    p.reset();
                    for (int i = 0; i < 26; i++) {
                        double a = i * 0.55 + t * 8 * s;
                        float rr = R * 0.012f * i;
                        float px = x + (float) Math.cos(a) * rr, py = ey + (float) Math.sin(a) * rr;
                        if (i == 0) p.moveTo(px, py);
                        else p.lineTo(px, py);
                    }
                    line.setStrokeWidth(R * 0.055f);
                    c.drawPath(p, line);
                    line.setStrokeWidth(R * 0.09f);
                    break;
                case EYE_HEART:
                    heart(c, x, ey, R * 0.22f, 0xFFFF4F8B);
                    break;
                default: {
                    float eh = R * 0.3f * Math.max(0.08f, blink);
                    float ew = R * 0.23f;
                    if (eyes == EYE_SAD) eh *= 0.85f;
                    r.set(x - ew + lx, ey - eh + ly, x + ew + lx, ey + eh + ly);
                    c.drawOval(r, ink);
                    if (blink > 0.5f) {
                        white.setAlpha(255);
                        c.drawCircle(x + lx - ew * 0.3f, ey + ly - eh * 0.38f, R * 0.1f, white);
                        c.drawCircle(x + lx + ew * 0.35f, ey + ly + eh * 0.35f, R * 0.05f, white);
                        white.setAlpha(110);
                        c.drawCircle(x + lx + ew * 0.1f, ey + ly - eh * 0.05f, R * 0.035f, white);
                        white.setAlpha(255);
                    }
                    if (eyes == EYE_SAD) {
                        misc.setColor(0xCC8FD4FF);
                        r.set(x + lx - ew * 0.9f, ey + eh * 0.6f, x + lx - ew * 0.3f, ey + eh * 1.3f);
                        c.drawOval(r, misc);
                    }
                }
            }
        }
        if (brows) {
            line.setStrokeWidth(R * 0.07f);
            c.drawLine(cx - ex - R * 0.2f, ey - R * 0.42f, cx - ex + R * 0.16f, ey - R * 0.33f, line);
            c.drawLine(cx + ex + R * 0.2f, ey - R * 0.42f, cx + ex - R * 0.16f, ey - R * 0.33f, line);
        }

        // boca
        float my = ey + R * 0.36f;
        if (skin == SKIN_PUPPY) {
            misc.setColor(mix(color, Color.WHITE, 0.6f));
            r.set(cx - R * 0.36f, my - R * 0.2f, cx + R * 0.36f, my + R * 0.3f);
            c.drawOval(r, misc);
            r.set(cx - R * 0.12f, my - R * 0.17f, cx + R * 0.12f, my - R * 0.02f);
            c.drawOval(r, ink);
            my += R * 0.06f;
        }
        line.setStrokeWidth(R * 0.07f);
        switch (mouth) {
            case M_OPEN: {
                float o = Math.max(0.15f, mouthOpen);
                r.set(cx - R * 0.15f - o * R * 0.05f, my - R * 0.04f, cx + R * 0.15f + o * R * 0.05f, my + R * 0.1f + o * R * 0.32f);
                c.drawOval(r, ink);
                misc.setColor(0xFFFF6F8E);
                r.set(cx - R * 0.1f, my + o * R * 0.22f, cx + R * 0.1f, my + R * 0.08f + o * R * 0.32f);
                c.drawOval(r, misc);
                break;
            }
            case M_CHOMP: {
                float o = Math.abs((float) Math.sin(t * 14));
                r.set(cx - R * 0.14f, my - R * 0.02f, cx + R * 0.14f, my + R * 0.05f + o * R * 0.2f);
                c.drawOval(r, ink);
                break;
            }
            case M_FROWN:
                r.set(cx - R * 0.14f, my + R * 0.02f, cx + R * 0.14f, my + R * 0.22f);
                c.drawArc(r, 200, 140, false, line);
                break;
            case M_TONGUE:
                r.set(cx - R * 0.18f, my - R * 0.1f, cx + R * 0.18f, my + R * 0.16f);
                c.drawArc(r, 0, 180, true, ink);
                misc.setColor(0xFFFF6F8E);
                r.set(cx - R * 0.08f, my + R * 0.05f, cx + R * 0.1f, my + R * 0.24f);
                c.drawOval(r, misc);
                break;
            case M_FLAT:
                c.drawLine(cx - R * 0.1f, my + R * 0.06f, cx + R * 0.1f, my + R * 0.06f, line);
                break;
            case M_CAT:
                r.set(cx - R * 0.16f, my - R * 0.06f, cx, my + R * 0.1f);
                c.drawArc(r, 0, 180, false, line);
                r.set(cx, my - R * 0.06f, cx + R * 0.16f, my + R * 0.1f);
                c.drawArc(r, 0, 180, false, line);
                break;
            default:
                r.set(cx - R * 0.15f, my - R * 0.08f, cx + R * 0.15f, my + R * 0.14f);
                c.drawArc(r, 20, 140, false, line);
        }

        // olor y mosca cuando está sucio
        if (dirt > 0.4f) {
            line.setColor(Color.argb((int) (120 * dirt), 140, 170, 90));
            line.setStrokeWidth(R * 0.05f);
            for (int i = -1; i <= 1; i++) {
                p.reset();
                float bx = cx + i * R * 0.45f, by = top - R * 0.1f - (t * 20 % 10) * R * 0.02f;
                p.moveTo(bx, by);
                p.cubicTo(bx - R * 0.12f, by - R * 0.12f, bx + R * 0.12f, by - R * 0.22f, bx, by - R * 0.36f);
                c.drawPath(p, line);
            }
            line.setColor(0xFF1B1F2A);
            float fx = cx + (float) Math.cos(t * 3) * bw * 1.25f, fy = cy - bh * 0.4f + (float) Math.sin(t * 5.3) * R * 0.5f;
            c.drawCircle(fx, fy, R * 0.045f, ink);
            white.setAlpha(150);
            c.drawCircle(fx - R * 0.05f, fy - R * 0.04f, R * 0.035f, white);
            c.drawCircle(fx + R * 0.05f, fy - R * 0.04f, R * 0.035f, white);
            white.setAlpha(255);
        }
    }

    private void drawArm(Canvas c, float x, float y, float R, int side, float ang, int col) {
        misc.setColor(col);
        c.save();
        c.rotate(side * (20 + ang * 70), x, y);
        r.set(x - R * 0.13f, y - R * 0.32f, x + R * 0.13f, y + R * 0.02f);
        c.drawOval(r, misc);
        c.restore();
    }

    private void drawLeaf(Canvas c, float x, float y, float len, float deg) {
        c.save();
        c.rotate(deg, x, y);
        p.reset();
        p.moveTo(x, y);
        p.quadTo(x + len * 0.5f, y - len * 0.45f, x + len, y);
        p.quadTo(x + len * 0.5f, y + len * 0.45f, x, y);
        c.drawPath(p, leaf);
        c.restore();
    }

    void heart(Canvas c, float hx, float hy, float s, int col) {
        p.reset();
        p.moveTo(hx, hy + s * 0.9f);
        p.cubicTo(hx - s * 1.6f, hy - s * 0.2f, hx - s * 0.6f, hy - s * 1.3f, hx, hy - s * 0.4f);
        p.cubicTo(hx + s * 0.6f, hy - s * 1.3f, hx + s * 1.6f, hy - s * 0.2f, hx, hy + s * 0.9f);
        misc.setColor(col);
        c.drawPath(p, misc);
    }

    // ═════════════════════ estilo pixel-art ═════════════════════

    static final int P_NONE = 0, P_WIZARD = 1, P_HEADPHONES = 2, P_LAPTOP = 3, P_GLOVES = 4, P_SKATE = 5,
            P_COWBOY = 6, P_DETECTIVE = 7, P_BOOK = 8, P_GAMEPAD = 9, P_SHADES = 10, P_CROWN = 11, P_CHEF = 12,
            P_COFFEE = 13, P_HEART = 14, P_UMBRELLA = 15, P_ASTRO = 16, P_FLASK = 17;

    boolean pixel = true;   // false = Auri suavecito (estilo anterior)
    int prop = P_NONE;      // accesorio de la actividad
    boolean wink;           // guiño (ojo derecho)
    float punch;            // 0..1 puñetazo con guantes

    private float ox, oy, cs;
    private final Paint pix = new Paint(); // sin antialias: píxeles nítidos

    // filas del cuerpo: {fila, columna inicial, columna final}
    private static final int[][] BODY = {{2, 2, 13}, {3, 1, 14}, {4, 0, 15}, {5, 0, 15}, {6, 0, 15}, {7, 0, 15},
            {8, 0, 15}, {9, 0, 15}, {10, 0, 15}, {11, 1, 14}, {12, 2, 13}};
    private static final int INK = 0xFF16131C, WHITE = 0xFFFFFFFF, PINK = 0xFFFF8FA6, NAVY = 0xFF22356E,
            NAVY2 = 0xFF3B5BB0, GOLD = 0xFFFFC94A, RED = 0xFFE84855, BROWN = 0xFF8A5A33, WOOD = 0xFF5B3A22;

    /** Tamaño de un píxel del muñeco para un radio R. */
    static float cell(float R) {
        return Math.max(1f, Math.round(R * 0.3f) / 2f);
    }

    private void px(Canvas c, float col, float row, int color) {
        pix.setColor(color);
        float l = ox + Math.round(col) * cs, tp = oy + Math.round(row) * cs;
        c.drawRect(l, tp, l + cs + 0.6f, tp + cs + 0.6f, pix);
    }

    private void hl(Canvas c, float row, float c0, float c1, int color) {
        pix.setColor(color);
        float tp = oy + Math.round(row) * cs;
        c.drawRect(ox + Math.round(c0) * cs, tp, ox + (Math.round(c1) + 1) * cs + 0.6f, tp + cs + 0.6f, pix);
    }

    private void box(Canvas c, float c0, float r0, float c1, float r1, int color) {
        pix.setColor(color);
        c.drawRect(ox + Math.round(c0) * cs, oy + Math.round(r0) * cs,
                ox + (Math.round(c1) + 1) * cs + 0.6f, oy + (Math.round(r1) + 1) * cs + 0.6f, pix);
    }

    private static int clampi(int v, int lo, int hi) {
        return Math.max(lo, Math.min(hi, v));
    }

    private void drawPixel(Canvas c, float cx, float gy, float R) {
        cs = cell(R);
        float lift = prop == P_SKATE ? 2 * cs : 0;
        ox = Math.round(cx - 8 * cs);
        oy = Math.round(gy - 14 * cs - lift);
        c.save();
        c.scale(1 + squash * 0.3f, 1 - squash * 0.3f, cx, gy);

        int base = color;
        int dark = mix(color, 0xFF000000, 0.22f), deep = mix(color, 0xFF000000, 0.5f);
        int light = mix(color, 0xFFFFFFFF, 0.3f), bellyC = mix(color, 0xFFFFFFFF, 0.45f);
        boolean hat = nightcap || prop == P_WIZARD || prop == P_COWBOY || prop == P_DETECTIVE || prop == P_CHEF;

        // patineta
        if (prop == P_SKATE) {
            hl(c, 14, -1, 16, 0xFFC27A44);
            px(c, -1, 13, 0xFFC27A44);
            px(c, 16, 13, 0xFFC27A44);
            hl(c, 14, 0, 15, 0xFFD9935A);
            box(c, 1, 15, 2, 15, 0xFF2B2B33);
            box(c, 13, 15, 14, 15, 0xFF2B2B33);
            px(c, 1, 15, 0xFF8A8A99);
            px(c, 13, 15, 0xFF8A8A99);
        }

        // contorno y cuerpo
        for (int[] b : BODY) hl(c, b[0], b[1] - 1, b[2] + 1, deep);
        hl(c, 1, 3, 12, deep);
        hl(c, 13, 3, 12, deep);
        for (int[] b : BODY) {
            int r = b[0];
            hl(c, r, b[1], b[2], base);
            px(c, b[2], r, dark);
            if (r >= 3 && r <= 9) px(c, b[1], r, light);
        }
        hl(c, 12, 2, 13, dark);
        hl(c, 11, 13, 14, dark);
        hl(c, 2, 3, 6, light);
        px(c, 2, 3, light);

        // orejitas (Cacao)
        if (skin == SKIN_CACAO && !hat) {
            hl(c, -1, 3, 4, deep);
            hl(c, -1, 11, 12, deep);
            hl(c, 0, 2, 5, deep);
            hl(c, 0, 10, 13, deep);
            hl(c, 1, 2, 5, deep);
            hl(c, 1, 10, 13, deep);
            hl(c, 0, 3, 4, base);
            hl(c, 0, 11, 12, base);
            hl(c, 1, 3, 4, PINK);
            hl(c, 1, 11, 12, PINK);
        }

        // pancita
        hl(c, 9, 6, 9, bellyC);
        hl(c, 10, 5, 10, bellyC);
        hl(c, 11, 6, 9, bellyC);

        // perrito: hocico, mancha y orejas caídas
        if (skin == SKIN_PUPPY) {
            box(c, 9, 4, 12, 8, dark);
            hl(c, 8, 6, 9, bellyC);
            hl(c, 9, 5, 10, bellyC);
            hl(c, 8, 7, 8, INK);
            int earC = mix(color, 0xFF4A2E1A, 0.55f);
            int sw = Math.round((float) Math.sin(t * 8) * wag);
            box(c, -2, 3 + sw, -1, 8 + sw, earC);
            px(c, 0, 3, earC);
            box(c, 16, 3 - sw, 17, 8 - sw, earC);
            px(c, 15, 3, earC);
            int tail = Math.round((float) Math.sin(t * 16) * wag * 1.4f);
            px(c, 16, 9 + tail, base);
            px(c, 17, 8 + tail, base);
        }
        // Auri: brote en la cabeza
        if (skin == SKIN_AURI && !hat) {
            int s = Math.round((float) Math.sin(t * 2.2f));
            px(c, 7, 1, 0xFF2E9A5E);
            px(c, 7, 0, 0xFF2E9A5E);
            hl(c, -1, 5 + s, 6 + s, 0xFF57D98E);
            hl(c, -1, 8 + s, 9 + s, 0xFF57D98E);
            px(c, 6 + s, -2, 0xFF7FF0B0);
        }

        // cachetes
        int bl = mix(base, 0xFFFF7FA3, 0.3f + 0.45f * blush);
        hl(c, 8, 1, 2, bl);
        hl(c, 8, 13, 14, bl);

        // ojos
        int lx = clampi(Math.round(lookX), -1, 1), ly = clampi(Math.round(lookY * 0.8f), -1, 1);
        int e = eyes;
        if (e == EYE_OPEN && blink < 0.35f) e = EYE_CLOSED;
        drawEyePx(c, 4, lx, ly, e);
        drawEyePx(c, 10, lx, ly, wink && e == EYE_OPEN ? EYE_CLOSED : e);
        if (brows) {
            px(c, 3, 4, INK);
            hl(c, 3, 4, 5, INK);
            hl(c, 3, 10, 11, INK);
            px(c, 12, 4, INK);
        }

        // boca
        switch (mouth) {
            case M_OPEN: {
                int h = 1 + Math.round(mouthOpen * 2);
                box(c, 7, 9, 8, 9 + h - 1, INK);
                if (h >= 2) hl(c, 9 + h - 1, 7, 8, PINK);
                break;
            }
            case M_CHOMP:
                if (((int) (t * 8)) % 2 == 0) {
                    box(c, 7, 9, 8, 10, INK);
                    hl(c, 10, 7, 8, PINK);
                } else hl(c, 10, 6, 9, INK);
                break;
            case M_FROWN:
                px(c, 6, 10, INK);
                hl(c, 9, 7, 8, INK);
                px(c, 9, 10, INK);
                break;
            case M_FLAT:
                hl(c, 10, 7, 8, INK);
                break;
            case M_CAT:
                px(c, 5, 9, INK);
                px(c, 6, 10, INK);
                hl(c, 9, 7, 8, INK);
                px(c, 9, 10, INK);
                px(c, 10, 9, INK);
                break;
            case M_TONGUE:
                px(c, 6, 9, INK);
                hl(c, 10, 7, 8, INK);
                px(c, 9, 9, INK);
                px(c, 8, 11, PINK);
                break;
            default:
                px(c, 6, 9, INK);
                hl(c, 10, 7, 8, INK);
                px(c, 9, 9, INK);
        }

        // mugre
        if (dirt > 0.25f) {
            int dc = 0xCC6E5236;
            px(c, 12, 4, dc);
            px(c, 3, 10, dc);
            if (dirt > 0.5f) {
                px(c, 13, 9, dc);
                px(c, 5, 3, dc);
                px(c, 10, 11, dc);
            }
        }

        // patitas
        float l1 = 0, l2 = 0;
        if (dangling) {
            l1 = (float) Math.sin(t * 9) * 0.6f + 0.5f;
            l2 = (float) Math.cos(t * 9) * 0.6f + 0.5f;
        } else if (prop != P_SKATE) {
            if (legs > 0.3f) l1 = -0.5f;
            if (legs < -0.3f) l2 = -0.5f;
        }
        pix.setColor(deep);
        c.drawRect(ox + 3 * cs, oy + (13 + l1) * cs, ox + 6 * cs + 0.6f, oy + (14 + l1) * cs + 0.6f, pix);
        c.drawRect(ox + 10 * cs, oy + (13 + l2) * cs, ox + 13 * cs + 0.6f, oy + (14 + l2) * cs + 0.6f, pix);

        // sombreros y cosas en la cabeza
        if (nightcap) {
            int cap = 0xFF7C8BEA;
            hl(c, 1, 3, 12, cap);
            hl(c, 0, 4, 11, cap);
            hl(c, -1, 6, 11, cap);
            hl(c, -2, 9, 12, cap);
            px(c, 13, -2, cap);
            hl(c, 2, 2, 13, 0xFFF2F2F7);
            box(c, 13, -4, 14, -3, 0xFFF2F2F7);
        }
        boolean busyL = false, busyR = false;
        switch (prop) {
            case P_WIZARD: {
                hl(c, 2, -1, 16, NAVY);
                hl(c, 1, 3, 12, 0xFFF4E3C1);
                hl(c, 0, 4, 11, NAVY);
                hl(c, -1, 5, 10, NAVY);
                hl(c, -2, 6, 10, NAVY);
                hl(c, -3, 7, 9, NAVY);
                hl(c, -4, 8, 9, NAVY);
                hl(c, -5, 9, 10, NAVY);
                px(c, 11, -5, NAVY);
                px(c, 11, -4, NAVY);
                px(c, 4, 0, 0xFF16234F);
                px(c, 5, -1, 0xFF16234F);
                px(c, 6, -2, 0xFF16234F);
                px(c, 6, -1, GOLD);
                px(c, 9, 0, GOLD);
                // varita
                box(c, 16, 7, 17, 8, dark);
                px(c, 18, 6, WOOD);
                px(c, 19, 5, WOOD);
                px(c, 20, 4, WOOD);
                int sc = ((int) (t * 6)) % 2 == 0 ? GOLD : 0xFFFFF4C2;
                px(c, 21, 2, sc);
                px(c, 21, 3, sc);
                px(c, 20, 3, sc);
                px(c, 22, 3, sc);
                px(c, 21, 4, sc);
                busyR = true;
                break;
            }
            case P_HEADPHONES:
                hl(c, 1, 2, 13, NAVY);
                hl(c, 0, 4, 11, NAVY);
                hl(c, 0, 5, 10, NAVY2);
                box(c, -1, 4, 1, 8, NAVY);
                box(c, 14, 4, 16, 8, NAVY);
                box(c, -1, 5, -1, 7, NAVY2);
                box(c, 16, 5, 16, 7, NAVY2);
                break;
            case P_LAPTOP: {
                box(c, 9, 7, 17, 12, 0xFF22252E);
                hl(c, 7, 9, 17, 0xFF3A3F4C);
                px(c, 13, 9, 0xFF5CF2B0);
                hl(c, 13, 7, 18, 0xFF3A3F4C);
                // taza de café
                box(c, -2, 9, -1, 10, dark);
                box(c, -5, 8, -3, 11, 0xFFF3E6D0);
                hl(c, 8, -5, -3, 0xFF5A3420);
                px(c, -6, 9, 0xFFF3E6D0);
                px(c, -6, 10, 0xFFF3E6D0);
                for (int k = 0; k < 3; k++) {
                    float f = (t * 1.6f + k * 0.33f) % 1f;
                    px(c, -4 + Math.round((float) Math.sin(t * 3 + k) * 0.8f), 7 - f * 4, (((int) (180 * (1 - f))) << 24) | 0xFFFFFF);
                }
                busyL = busyR = true;
                break;
            }
            case P_GLOVES: {
                hl(c, 3, 0, 15, RED);
                px(c, 15, 4, RED);
                px(c, 16, 5, RED);
                float pr = punch * 4;
                box(c, -3, 7, -1, 9, RED);
                px(c, -3, 7, 0xFFFF9AA4);
                box(c, 16 + pr, 7, 18 + pr, 9, RED);
                px(c, 16 + pr, 7, 0xFFFF9AA4);
                busyL = busyR = true;
                break;
            }
            case P_COWBOY: {
                hl(c, 2, -2, 17, BROWN);
                hl(c, 1, -1, 0, BROWN);
                hl(c, 1, 15, 16, BROWN);
                box(c, 3, -1, 12, 1, BROWN);
                hl(c, 1, 3, 12, 0xFF4A2E1A);
                hl(c, -1, 6, 9, 0xFF6E4526);
                // lazo girando
                box(c, 16, 7, 17, 8, dark);
                px(c, 18, 6, 0xFFE9C46A);
                px(c, 19, 4, 0xFFE9C46A);
                px(c, 19, 2, 0xFFE9C46A);
                for (int k = 0; k < 16; k++) {
                    double a = k * Math.PI / 8 + t * 6;
                    px(c, 20 + (float) Math.cos(a) * 4.4f, -1.5f + (float) Math.sin(a) * 1.6f, 0xFFE9C46A);
                }
                busyR = true;
                break;
            }
            case P_DETECTIVE: {
                box(c, 3, -1, 12, 1, 0xFF9C7B53);
                hl(c, 2, 1, 14, 0xFF7E613F);
                hl(c, 1, 3, 12, 0xFF5A4630);
                px(c, 7, -2, 0xFF7E613F);
                // lupa
                hl(c, 3, 19, 21, 0xFF7B5BE6);
                hl(c, 7, 19, 21, 0xFF7B5BE6);
                box(c, 18, 4, 18, 6, 0xFF7B5BE6);
                box(c, 22, 4, 22, 6, 0xFF7B5BE6);
                box(c, 19, 4, 21, 6, 0x6699DDFF);
                px(c, 19, 4, 0xCCFFFFFF);
                px(c, 18, 8, WOOD);
                px(c, 17, 9, WOOD);
                box(c, 15, 9, 16, 10, dark);
                busyR = true;
                break;
            }
            case P_BOOK:
                box(c, 3, 10, 12, 12, 0xFFD0485A);
                box(c, 4, 9, 7, 11, 0xFFF7F3EA);
                box(c, 8, 9, 11, 11, 0xFFF7F3EA);
                hl(c, 10, 5, 6, 0xFFB9B2A3);
                hl(c, 10, 9, 10, 0xFFB9B2A3);
                px(c, 2, 10, dark);
                px(c, 13, 10, dark);
                busyL = busyR = true;
                break;
            case P_GAMEPAD:
                box(c, 4, 10, 11, 12, 0xFF4A4F5E);
                box(c, 3, 11, 3, 12, 0xFF4A4F5E);
                box(c, 12, 11, 12, 12, 0xFF4A4F5E);
                px(c, 5, 11, INK);
                px(c, 10, 11, 0xFFFF5D73);
                px(c, 9, 10, 0xFF5CF2B0);
                px(c, 2, 11, dark);
                px(c, 13, 11, dark);
                busyL = busyR = true;
                break;
            case P_SHADES:
                box(c, 3, 5, 6, 6, INK);
                box(c, 9, 5, 12, 6, INK);
                hl(c, 5, 7, 8, INK);
                px(c, 4, 5, 0xCCFFFFFF);
                px(c, 10, 5, 0xCCFFFFFF);
                break;
            case P_CROWN:
                hl(c, 1, 4, 11, GOLD);
                px(c, 4, 0, GOLD);
                px(c, 7, 0, GOLD);
                px(c, 8, 0, GOLD);
                px(c, 11, 0, GOLD);
                px(c, 4, -1, GOLD);
                px(c, 11, -1, GOLD);
                px(c, 6, 1, 0xFFFF4F7B);
                px(c, 9, 1, 0xFF4FC3FF);
                break;
            case P_CHEF:
                box(c, 4, -2, 11, 1, 0xFFF7F7FA);
                hl(c, -3, 5, 10, 0xFFF7F7FA);
                hl(c, 1, 4, 11, 0xFFDADDE6);
                break;
        }

        // bracitos (solo cuando hacen algo)
        if (!busyL && Math.abs(armL) > 0.25f) {
            int r = clampi(Math.round(9 - armL * 3), 3, 11);
            box(c, -2, r, -1, r + 1, dark);
        }
        if (!busyR && Math.abs(armR) > 0.25f) {
            int r = clampi(Math.round(9 - armR * 3), 3, 11);
            box(c, 16, r, 17, r + 1, dark);
        }

        // mosca si está sucio
        if (dirt > 0.55f) {
            float fx = 8 + (float) Math.cos(t * 5) * 9, fy = -3 + (float) Math.sin(t * 7) * 2;
            px(c, fx, fy, INK);
            px(c, fx, fy - 1, 0xAAFFFFFF);
        }
        c.restore();
    }

    private void drawEyePx(Canvas c, int col, int lx, int ly, int e) {
        int x = col + lx, y = 5 + ly;
        switch (e) {
            case EYE_CLOSED:
                hl(c, 7, col, col + 1, INK);
                break;
            case EYE_HAPPY:
                px(c, col - 1, 7, INK);
                hl(c, 6, col, col + 1, INK);
                px(c, col + 2, 7, INK);
                break;
            case EYE_WIDE:
                box(c, x, y - 1, x + 1, y + 2, INK);
                px(c, x, y - 1, WHITE);
                px(c, x + 1, y + 1, 0xFF5A5A70);
                break;
            case EYE_DIZZY:
                px(c, col - 1, 5, INK);
                px(c, col + 1, 5, INK);
                px(c, col, 6, INK);
                px(c, col - 1, 7, INK);
                px(c, col + 1, 7, INK);
                break;
            case EYE_HEART: {
                int h = 0xFFFF4F7B;
                px(c, col - 1, 5, h);
                px(c, col + 1, 5, h);
                hl(c, 6, col - 1, col + 1, h);
                px(c, col, 7, h);
                break;
            }
            case EYE_SAD:
                box(c, x, y, x + 1, y + 2, INK);
                px(c, x, y, WHITE);
                px(c, col, 8 + ((int) (t * 3)) % 3, 0xFF7FD0FF);
                break;
            default:
                box(c, x, y, x + 1, y + 2, INK);
                px(c, x, y, WHITE);
        }
    }

    /** Balón pixelado (fútbol). */
    void pixelBall(Canvas c, float x, float gy, float cell, float rot) {
        cs = cell;
        ox = Math.round(x - 2.5f * cs);
        oy = Math.round(gy - 5 * cs);
        hl(c, 0, 1, 3, INK);
        box(c, 0, 1, 4, 3, INK);
        hl(c, 4, 1, 3, INK);
        hl(c, 1, 1, 3, WHITE);
        hl(c, 2, 1, 3, WHITE);
        hl(c, 3, 1, 3, WHITE);
        int k = ((int) (rot * 2)) % 2;
        px(c, 2, 2, INK);
        px(c, k == 0 ? 1 : 3, 1, INK);
        px(c, k == 0 ? 3 : 1, 3, INK);
    }

    /** Bichito glitch con el que pelea. hit 0..1 = destello del golpe. */
    void pixelBug(Canvas c, float x, float gy, float cell, float hit, float time) {
        cs = cell;
        ox = Math.round(x - 4 * cs);
        oy = Math.round(gy - 6 * cs);
        int b = hit > 0.3f ? WHITE : 0xFF9B6BFF, d = hit > 0.3f ? 0xFFE0E0E0 : 0xFF6A43D6;
        int wob = ((int) (time * 6)) % 2;
        hl(c, 0, 2, 5, d);
        hl(c, 1, 1, 6, b);
        box(c, 0, 2, 7, 4, b);
        hl(c, 5, 0, 7, d);
        px(c, 0, 5 - wob, d);
        px(c, 7, 4 + wob, d);
        px(c, 2, 2, INK);
        px(c, 5, 2, INK);
        px(c, 1, 1, INK);
        px(c, 6, 1, INK);
        hl(c, 4, 3, 4, INK);
        px(c, 1, -1, 0xFF5CF2B0);
        px(c, 6, -1 + wob, 0xFF5CF2B0);
    }

    // ═════════════════════ Mandarina: estilo suave 3D ═════════════════════

    private final Paint bp = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint gp = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final android.graphics.Matrix gm = new android.graphics.Matrix();
    private android.graphics.RadialGradient bodyGrad, glowGrad;
    private int gradFor;
    private final Path bpath = new Path();
    private final Path tmpP = new Path();

    private void ensureGrad() {
        if (bodyGrad != null && gradFor == color) return;
        gradFor = color;
        int hi = mix(color, 0xFFFFE0B0, 0.55f), lo = mix(color, 0xFF8A2A00, 0.42f);
        bodyGrad = new android.graphics.RadialGradient(0, 0, 1f, new int[]{hi, color, color, lo},
                new float[]{0f, 0.38f, 0.62f, 1f}, android.graphics.Shader.TileMode.CLAMP);
        glowGrad = new android.graphics.RadialGradient(0, 0, 1f, new int[]{0x55FFFFFF, 0x00FFFFFF}, null,
                android.graphics.Shader.TileMode.CLAMP);
    }

    /** Contorno de flor/nube: 8 lóbulos redondos que respiran. */
    private void lobes(Path out, float cx, float cy, float rx, float ry, float ph) {
        out.reset();
        int n = 120;
        for (int i = 0; i <= n; i++) {
            double a = i * Math.PI * 2 / n - Math.PI / 2;
            // lóbulos redondos tipo nube (|cos|^0.75) + una leve irregularidad que respira
            double k = 0.915 + 0.17 * Math.pow(Math.abs(Math.cos(4 * a)), 0.75) + 0.018 * Math.cos(3 * a + ph);
            float x = cx + (float) (Math.cos(a) * rx * k), y = cy + (float) (Math.sin(a) * ry * k);
            if (i == 0) out.moveTo(x, y);
            else out.lineTo(x, y);
        }
        out.close();
    }

    private void drawBlob(Canvas c, float cx, float gy, float R) {
        ensureGrad();
        float lift = prop == P_SKATE ? R * 0.42f : 0;
        float Rb = R * 1.02f;
        float rx = Rb * (1 + squash * 0.3f), ry = Rb * (1 - squash * 0.3f);
        float bottom = gy - R * 0.16f - lift;
        float cy = bottom - ry * 0.98f;
        int deep = mix(color, 0xFF6E2200, 0.38f);

        // patineta
        if (prop == P_SKATE) {
            bp.setShader(null);
            bp.setColor(0xFF7B5BE6);
            r.set(cx - R * 1.35f, gy - lift * 0.62f, cx + R * 1.35f, gy - lift * 0.3f);
            c.drawRoundRect(r, R * 0.2f, R * 0.2f, bp);
            bp.setColor(0xFFB9A4FF);
            r.set(cx - R * 1.25f, gy - lift * 0.62f, cx + R * 1.25f, gy - lift * 0.55f);
            c.drawRoundRect(r, R * 0.1f, R * 0.1f, bp);
            glowDot(c, cx - R * 0.8f, gy - R * 0.1f, R * 0.17f, 0xFF5CF2F2);
            glowDot(c, cx + R * 0.8f, gy - R * 0.1f, R * 0.17f, 0xFF5CF2F2);
        }
        // almohada (siesta)
        if (nightcap) {
            bp.setShader(null);
            bp.setColor(0xFFE9ECF6);
            r.set(cx - R * 1.45f, bottom - R * 0.5f, cx + R * 0.2f, bottom + R * 0.12f);
            c.drawRoundRect(r, R * 0.3f, R * 0.3f, bp);
            bp.setColor(0xFFC9CEDF);
            r.set(cx - R * 1.4f, bottom - R * 0.05f, cx + R * 0.15f, bottom + R * 0.12f);
            c.drawRoundRect(r, R * 0.1f, R * 0.1f, bp);
        }

        // patitas
        float l1 = dangling ? (float) Math.sin(t * 9) * R * 0.1f : Math.max(0, legs) * -R * 0.16f;
        float l2 = dangling ? (float) Math.cos(t * 9) * R * 0.1f : Math.max(0, -legs) * -R * 0.16f;
        bp.setShader(null);
        bp.setColor(deep);
        r.set(cx - R * 0.62f, bottom - R * 0.2f + l1, cx - R * 0.14f, bottom + R * 0.17f + l1);
        c.drawOval(r, bp);
        r.set(cx + R * 0.14f, bottom - R * 0.2f + l2, cx + R * 0.62f, bottom + R * 0.17f + l2);
        c.drawOval(r, bp);

        // halo suave detrás
        gm.setScale(Rb * 1.6f, Rb * 1.6f);
        gm.postTranslate(cx, cy);
        glowGrad.setLocalMatrix(gm);
        gp.setShader(glowGrad);
        gp.setAlpha(150);
        c.drawCircle(cx, cy, Rb * 1.6f, gp);

        // bracitos (detrás del cuerpo, asoman)
        boolean busyL = prop == P_LAPTOP || prop == P_GAMEPAD || prop == P_BOOK || prop == P_HEART || prop == P_GLOVES;
        boolean busyR = busyL || prop == P_WIZARD || prop == P_DETECTIVE || prop == P_COFFEE || prop == P_UMBRELLA
                || prop == P_FLASK || prop == P_COWBOY;
        nub(c, cx - rx * 0.98f, cy + ry * 0.22f, R, -1, busyL ? 0.5f : armL, deep);
        nub(c, cx + rx * 0.98f, cy + ry * 0.22f, R, 1, busyR ? 0.7f : armR, deep);

        // cuerpo
        float ph = t * 0.9f;
        lobes(bpath, cx, cy, rx, ry, ph);
        gm.setScale(Rb * 1.5f, Rb * 1.5f);
        gm.postTranslate(cx - Rb * 0.35f, cy - Rb * 0.45f);
        bodyGrad.setLocalMatrix(gm);
        bp.setShader(bodyGrad);
        c.drawPath(bpath, bp);
        bp.setShader(null);
        // brillo de arcilla arriba a la izquierda
        bp.setColor(0x4DFFFFFF);
        r.set(cx - rx * 0.62f, cy - ry * 0.78f, cx - rx * 0.12f, cy - ry * 0.42f);
        c.save();
        c.rotate(-18, r.centerX(), r.centerY());
        c.drawOval(r, bp);
        c.restore();
        // luz de borde abajo
        line.setStrokeWidth(R * 0.05f);
        line.setColor(0x33FFD9B0);
        r.set(cx - rx * 0.86f, cy - ry * 0.86f, cx + rx * 0.86f, cy + ry * 0.86f);
        c.drawArc(r, 30, 120, false, line);

        // manchas de mugre
        if (dirt > 0.25f) {
            bp.setColor(0x996E5236);
            c.drawCircle(cx - rx * 0.4f, cy + ry * 0.4f, R * 0.07f, bp);
            c.drawCircle(cx + rx * 0.45f, cy - ry * 0.3f, R * 0.06f, bp);
            if (dirt > 0.5f) c.drawCircle(cx + rx * 0.1f, cy + ry * 0.55f, R * 0.08f, bp);
        }

        // cara
        float fy = cy + ry * 0.02f;
        float ex = rx * 0.33f, lx = lookX * R * 0.07f, ly = lookY * R * 0.06f;
        // cachetes
        bp.setColor((Math.round(90 + 110 * blush) << 24) | 0xFF5C7A);
        r.set(cx - ex - R * 0.42f, fy + R * 0.12f, cx - ex - R * 0.08f, fy + R * 0.3f);
        c.drawOval(r, bp);
        r.set(cx + ex + R * 0.08f, fy + R * 0.12f, cx + ex + R * 0.42f, fy + R * 0.3f);
        c.drawOval(r, bp);

        int e = eyes;
        if (e == EYE_OPEN && blink < 0.35f) e = EYE_CLOSED;
        if (prop != P_SHADES && prop != P_FLASK) {
            blobEye(c, cx - ex + lx, fy + ly, R, e);
            blobEye(c, cx + ex + lx, fy + ly, R, wink && (e == EYE_OPEN || e == EYE_HAPPY) ? EYE_CLOSED : e);
        }
        if (brows) {
            line.setColor(0xFF3A1606);
            line.setStrokeWidth(R * 0.07f);
            c.drawLine(cx - ex - R * 0.16f + lx, fy - R * 0.3f, cx - ex + R * 0.12f + lx, fy - R * 0.22f, line);
            c.drawLine(cx + ex + R * 0.16f + lx, fy - R * 0.3f, cx + ex - R * 0.12f + lx, fy - R * 0.22f, line);
        }
        blobMouth(c, cx + lx * 0.5f, fy + R * 0.3f, R);

        // accesorios
        blobProp(c, cx, cy, rx, ry, R, gy - lift);
        // mosca si está sucio
        if (dirt > 0.55f) {
            float fx = cx + (float) Math.cos(t * 5) * R * 1.3f, fyy = cy - ry * 1.2f + (float) Math.sin(t * 7) * R * 0.2f;
            bp.setColor(0xFF1B1F2A);
            c.drawCircle(fx, fyy, R * 0.06f, bp);
            bp.setColor(0xAAFFFFFF);
            c.drawCircle(fx - R * 0.04f, fyy - R * 0.06f, R * 0.045f, bp);
        }
    }

    private void glowDot(Canvas c, float x, float y, float r0, int col) {
        bp.setShader(null);
        bp.setColor((col & 0xFFFFFF) | 0x44000000);
        c.drawCircle(x, y, r0 * 1.6f, bp);
        bp.setColor(col);
        c.drawCircle(x, y, r0, bp);
        bp.setColor(0xCCFFFFFF);
        c.drawCircle(x - r0 * 0.3f, y - r0 * 0.3f, r0 * 0.35f, bp);
    }

    /** Bracito redondo; ang -1..1 (1 = arriba). */
    private void nub(Canvas c, float x, float y, float R, int side, float ang, int col) {
        c.save();
        c.rotate(side * (-70 * ang - 10), x, y);
        bp.setShader(null);
        bp.setColor(col);
        r.set(x - R * 0.2f + side * R * 0.08f, y - R * 0.17f, x + R * 0.2f + side * R * 0.2f, y + R * 0.17f);
        c.drawOval(r, bp);
        bp.setColor(mix(color, 0xFFFFFFFF, 0.1f));
        r.set(x - R * 0.17f + side * R * 0.08f, y - R * 0.15f, x + R * 0.17f + side * R * 0.18f, y + R * 0.12f);
        c.drawOval(r, bp);
        c.restore();
    }

    private void blobEye(Canvas c, float x, float y, float R, int e) {
        line.setColor(0xFF2A1205);
        line.setStrokeWidth(R * 0.085f);
        bp.setShader(null);
        switch (e) {
            case EYE_CLOSED:
                r.set(x - R * 0.15f, y - R * 0.12f, x + R * 0.15f, y + R * 0.08f);
                c.drawArc(r, 20, 140, false, line);
                break;
            case EYE_HAPPY:
                r.set(x - R * 0.15f, y - R * 0.06f, x + R * 0.15f, y + R * 0.2f);
                c.drawArc(r, 200, 140, false, line);
                break;
            case EYE_DIZZY:
                c.drawLine(x - R * 0.1f, y - R * 0.1f, x + R * 0.1f, y + R * 0.1f, line);
                c.drawLine(x + R * 0.1f, y - R * 0.1f, x - R * 0.1f, y + R * 0.1f, line);
                break;
            case EYE_HEART:
                heart(c, x, y, R * 0.2f, 0xFFFF3F78);
                break;
            default: {
                float w = R * (e == EYE_WIDE ? 0.12f : 0.095f), h = R * (e == EYE_WIDE ? 0.17f : 0.14f);
                if (e == EYE_SAD) h *= 0.85f;
                bp.setColor(0xFF2A1205);
                r.set(x - w, y - h, x + w, y + h);
                c.drawOval(r, bp);
                bp.setColor(Color.WHITE);
                c.drawCircle(x + w * 0.3f, y - h * 0.45f, w * 0.42f, bp);
                if (e == EYE_SAD) {
                    line.setStrokeWidth(R * 0.06f);
                    c.drawLine(x - R * 0.14f, y - R * 0.24f, x + R * 0.08f, y - R * 0.3f, line);
                }
            }
        }
    }

    private void blobMouth(Canvas c, float x, float y, float R) {
        line.setColor(0xFF2A1205);
        line.setStrokeWidth(R * 0.075f);
        bp.setShader(null);
        switch (mouth) {
            case M_OPEN: {
                float h = R * (0.08f + 0.16f * mouthOpen);
                bp.setColor(0xFF3A1206);
                r.set(x - R * 0.14f, y - R * 0.04f, x + R * 0.14f, y + h);
                c.drawRoundRect(r, R * 0.12f, R * 0.12f, bp);
                bp.setColor(0xFFFF6F8A);
                r.set(x - R * 0.09f, y + h * 0.45f, x + R * 0.09f, y + h);
                c.drawOval(r, bp);
                break;
            }
            case M_CHOMP:
                if (((int) (t * 8)) % 2 == 0) {
                    bp.setColor(0xFF3A1206);
                    r.set(x - R * 0.12f, y - R * 0.03f, x + R * 0.12f, y + R * 0.16f);
                    c.drawOval(r, bp);
                } else c.drawLine(x - R * 0.12f, y + R * 0.05f, x + R * 0.12f, y + R * 0.05f, line);
                break;
            case M_FROWN:
                r.set(x - R * 0.14f, y + R * 0.02f, x + R * 0.14f, y + R * 0.22f);
                c.drawArc(r, 200, 140, false, line);
                break;
            case M_FLAT:
                c.drawLine(x - R * 0.1f, y + R * 0.06f, x + R * 0.1f, y + R * 0.06f, line);
                break;
            case M_CAT:
                r.set(x - R * 0.16f, y - R * 0.06f, x, y + R * 0.1f);
                c.drawArc(r, 10, 160, false, line);
                r.set(x, y - R * 0.06f, x + R * 0.16f, y + R * 0.1f);
                c.drawArc(r, 10, 160, false, line);
                break;
            case M_TONGUE:
                r.set(x - R * 0.15f, y - R * 0.1f, x + R * 0.15f, y + R * 0.1f);
                c.drawArc(r, 15, 150, false, line);
                bp.setColor(0xFFFF6F8A);
                r.set(x - R * 0.02f, y + R * 0.06f, x + R * 0.12f, y + R * 0.2f);
                c.drawOval(r, bp);
                break;
            default:
                r.set(x - R * 0.15f, y - R * 0.12f, x + R * 0.15f, y + R * 0.1f);
                c.drawArc(r, 15, 150, false, line);
        }
    }

    private void headset(Canvas c, float cx, float cy, float rx, float ry, float R, int band, int cup, int glow, boolean mic) {
        line.setColor(band);
        line.setStrokeWidth(R * 0.16f);
        r.set(cx - rx * 1.02f, cy - ry * 1.12f, cx + rx * 1.02f, cy + ry * 0.9f);
        c.drawArc(r, 192, 156, false, line);
        for (int s = -1; s <= 1; s += 2) {
            float x = cx + s * rx * 0.98f, y = cy - ry * 0.05f;
            bp.setShader(null);
            bp.setColor(band);
            r.set(x - R * 0.26f, y - R * 0.34f, x + R * 0.26f, y + R * 0.34f);
            c.drawRoundRect(r, R * 0.22f, R * 0.22f, bp);
            bp.setColor((glow & 0xFFFFFF) | 0x55000000);
            r.set(x - R * 0.2f, y - R * 0.28f, x + R * 0.2f, y + R * 0.28f);
            c.drawRoundRect(r, R * 0.18f, R * 0.18f, bp);
            bp.setColor(cup);
            r.set(x - R * 0.14f, y - R * 0.22f, x + R * 0.14f, y + R * 0.22f);
            c.drawRoundRect(r, R * 0.13f, R * 0.13f, bp);
        }
        if (mic) {
            line.setStrokeWidth(R * 0.05f);
            c.drawLine(cx + rx * 0.98f, cy + ry * 0.2f, cx + rx * 0.45f, cy + ry * 0.55f, line);
            bp.setColor(band);
            c.drawCircle(cx + rx * 0.42f, cy + ry * 0.56f, R * 0.07f, bp);
        }
    }

    private void star(Canvas c, float x, float y, float r0, int col) {
        tmpP.reset();
        for (int i = 0; i < 10; i++) {
            double a = -Math.PI / 2 + i * Math.PI / 5;
            float rr = i % 2 == 0 ? r0 : r0 * 0.45f;
            float px = x + (float) Math.cos(a) * rr, py = y + (float) Math.sin(a) * rr;
            if (i == 0) tmpP.moveTo(px, py);
            else tmpP.lineTo(px, py);
        }
        tmpP.close();
        bp.setShader(null);
        bp.setColor(col);
        c.drawPath(tmpP, bp);
    }

    private void blobProp(Canvas c, float cx, float cy, float rx, float ry, float R, float floorY) {
        bp.setShader(null);
        float top = cy - ry;
        float hx = cx + rx * 1.15f, hy = cy + ry * 0.15f; // mano derecha
        switch (prop) {
            case P_WIZARD: {
                int hat = 0xFF5B3FD6, hatD = 0xFF3E27A8;
                bp.setColor(hatD);
                r.set(cx - rx * 1.05f, top + ry * 0.02f, cx + rx * 1.05f, top + ry * 0.34f);
                c.drawOval(r, bp);
                tmpP.reset();
                tmpP.moveTo(cx - rx * 0.62f, top + ry * 0.2f);
                tmpP.quadTo(cx - rx * 0.1f, top - ry * 0.6f, cx + rx * 0.05f, top - ry * 1.15f);
                tmpP.quadTo(cx + rx * 0.45f, top - ry * 0.9f, cx + rx * 0.55f, top - ry * 0.75f);
                tmpP.quadTo(cx + rx * 0.3f, top - ry * 0.55f, cx + rx * 0.62f, top + ry * 0.2f);
                tmpP.close();
                bp.setColor(hat);
                c.drawPath(tmpP, bp);
                star(c, cx - rx * 0.05f, top - ry * 0.28f, R * 0.2f, 0xFFFFD34A);
                // varita
                line.setColor(0xFF8A5A33);
                line.setStrokeWidth(R * 0.07f);
                c.drawLine(hx - R * 0.05f, hy, hx + R * 0.45f, hy - R * 0.75f, line);
                float tw = 0.75f + 0.25f * (float) Math.sin(t * 8);
                star(c, hx + R * 0.5f, hy - R * 0.85f, R * 0.22f * tw, 0xFFFFE27A);
                break;
            }
            case P_HEADPHONES:
                headset(c, cx, cy, rx, ry, R, 0xFF2B3A8F, 0xFF9B7BFF, 0xFFB98CFF, false);
                break;
            case P_GAMEPAD: {
                headset(c, cx, cy, rx, ry, R, 0xFF1F3A9E, 0xFF4FA3FF, 0xFF5CC8FF, true);
                float y = cy + ry * 0.62f;
                bp.setColor(0xFF1E2E86);
                r.set(cx - R * 0.62f, y - R * 0.24f, cx + R * 0.62f, y + R * 0.26f);
                c.drawRoundRect(r, R * 0.24f, R * 0.24f, bp);
                bp.setColor(0xFF6FA8FF);
                c.drawRect(cx - R * 0.42f, y - R * 0.03f, cx - R * 0.18f, y + R * 0.04f, bp);
                c.drawRect(cx - R * 0.335f, y - R * 0.12f, cx - R * 0.265f, y + R * 0.13f, bp);
                glowDot(c, cx + R * 0.28f, y - R * 0.05f, R * 0.06f, 0xFF5CF2F2);
                glowDot(c, cx + R * 0.42f, y + R * 0.07f, R * 0.06f, 0xFFB98CFF);
                break;
            }
            case P_LAPTOP: {
                float bx = cx + R * 0.15f, by = cy + ry * 0.92f;
                bp.setColor(0xFF9AA0C8);
                tmpP.reset();
                tmpP.moveTo(bx - R * 0.2f, by - R * 0.85f);
                tmpP.lineTo(bx + R * 0.95f, by - R * 0.85f);
                tmpP.lineTo(bx + R * 0.8f, by);
                tmpP.lineTo(bx - R * 0.35f, by);
                tmpP.close();
                c.drawPath(tmpP, bp);
                bp.setColor(0xFF5A5F8E);
                r.set(bx - R * 0.12f, by - R * 0.77f, bx + R * 0.85f, by - R * 0.08f);
                c.drawRoundRect(r, R * 0.05f, R * 0.05f, bp);
                line.setColor(0xFF8FE9FF);
                line.setStrokeWidth(R * 0.06f);
                float mx = bx + R * 0.36f, my = by - R * 0.42f;
                c.drawLine(mx - R * 0.12f, my + R * 0.08f, mx, my - R * 0.08f, line);
                c.drawLine(mx, my - R * 0.08f, mx + R * 0.12f, my + R * 0.08f, line);
                bp.setColor(0xFFC4C8E6);
                r.set(bx - R * 0.55f, by - R * 0.02f, bx + R * 0.95f, by + R * 0.1f);
                c.drawRoundRect(r, R * 0.05f, R * 0.05f, bp);
                break;
            }
            case P_COFFEE: {
                float mx = hx + R * 0.15f, my = hy - R * 0.1f;
                bp.setColor(0xFFF1EEF6);
                r.set(mx - R * 0.24f, my - R * 0.26f, mx + R * 0.24f, my + R * 0.24f);
                c.drawRoundRect(r, R * 0.08f, R * 0.08f, bp);
                line.setColor(0xFFF1EEF6);
                line.setStrokeWidth(R * 0.07f);
                r.set(mx + R * 0.14f, my - R * 0.12f, mx + R * 0.42f, my + R * 0.12f);
                c.drawArc(r, -80, 160, false, line);
                bp.setColor(0xFF6B3A1E);
                r.set(mx - R * 0.2f, my - R * 0.24f, mx + R * 0.2f, my - R * 0.16f);
                c.drawOval(r, bp);
                line.setColor(0x99FFFFFF);
                line.setStrokeWidth(R * 0.045f);
                for (int k = 0; k < 2; k++) {
                    float sx = mx - R * 0.07f + k * R * 0.14f, w = (float) Math.sin(t * 3 + k) * R * 0.05f;
                    c.drawLine(sx + w, my - R * 0.35f, sx - w, my - R * 0.6f, line);
                }
                break;
            }
            case P_HEART: {
                float pulse = 1 + 0.06f * (float) Math.sin(t * 5);
                heart(c, cx, cy + ry * 0.62f, R * 0.5f * pulse, 0xFFFF4F8B);
                heart(c, cx + rx * 1.2f, top + ry * 0.1f - (t * 20 % 30) * R * 0.01f, R * 0.18f, 0xFFFF7AA8);
                break;
            }
            case P_UMBRELLA: {
                line.setColor(0xFF2D3A6E);
                line.setStrokeWidth(R * 0.06f);
                float ux = hx, uy = hy;
                c.drawLine(ux, uy + R * 0.2f, ux - R * 0.25f, top - ry * 0.55f, line);
                float ax = ux - R * 0.25f, ay = top - ry * 0.55f;
                r.set(ax - R * 1.3f, ay - R * 0.55f, ax + R * 1.3f, ay + R * 0.55f);
                bp.setColor(0xFF3E8BFF);
                c.drawArc(r, 180, 180, true, bp);
                bp.setColor(0x55FFFFFF);
                r.set(ax - R * 0.9f, ay - R * 0.48f, ax + R * 0.2f, ay + R * 0.1f);
                c.drawArc(r, 190, 80, true, bp);
                break;
            }
            case P_ASTRO: {
                bp.setColor(0x33BFE6FF);
                c.drawCircle(cx, cy, Math.max(rx, ry) * 1.32f, bp);
                line.setColor(0xFFF4F6FF);
                line.setStrokeWidth(R * 0.12f);
                c.drawCircle(cx, cy, Math.max(rx, ry) * 1.32f, line);
                line.setColor(0x995CC8FF);
                line.setStrokeWidth(R * 0.04f);
                c.drawCircle(cx, cy, Math.max(rx, ry) * 1.22f, line);
                bp.setColor(0x66FFFFFF);
                r.set(cx - rx * 0.9f, cy - ry * 1.15f, cx - rx * 0.3f, cy - ry * 0.75f);
                c.drawOval(r, bp);
                star(c, cx + rx * 1.5f, top - ry * 0.3f, R * 0.18f * (0.8f + 0.2f * (float) Math.sin(t * 6)), 0xFFFFE27A);
                break;
            }
            case P_FLASK: {
                // gafas de laboratorio
                bp.setColor(0xFF2E7FD9);
                float gy2 = cy + ry * 0.02f;
                r.set(cx - rx * 0.78f, gy2 - R * 0.26f, cx + rx * 0.78f, gy2 + R * 0.24f);
                c.drawRoundRect(r, R * 0.22f, R * 0.22f, bp);
                bp.setColor(0xCCBFE9FF);
                r.set(cx - rx * 0.68f, gy2 - R * 0.18f, cx - R * 0.04f, gy2 + R * 0.16f);
                c.drawRoundRect(r, R * 0.16f, R * 0.16f, bp);
                r.set(cx + R * 0.04f, gy2 - R * 0.18f, cx + rx * 0.68f, gy2 + R * 0.16f);
                c.drawRoundRect(r, R * 0.16f, R * 0.16f, bp);
                line.setColor(0xFF2A1205);
                line.setStrokeWidth(R * 0.06f);
                r.set(cx - rx * 0.46f, gy2 - R * 0.06f, cx - rx * 0.2f, gy2 + R * 0.1f);
                c.drawArc(r, 200, 140, false, line);
                r.set(cx + rx * 0.2f, gy2 - R * 0.06f, cx + rx * 0.46f, gy2 + R * 0.1f);
                c.drawArc(r, 200, 140, false, line);
                // matraz
                float fx = hx + R * 0.1f, fy = hy;
                tmpP.reset();
                tmpP.moveTo(fx - R * 0.07f, fy - R * 0.45f);
                tmpP.lineTo(fx + R * 0.07f, fy - R * 0.45f);
                tmpP.lineTo(fx + R * 0.07f, fy - R * 0.2f);
                tmpP.lineTo(fx + R * 0.3f, fy + R * 0.22f);
                tmpP.lineTo(fx - R * 0.3f, fy + R * 0.22f);
                tmpP.lineTo(fx - R * 0.07f, fy - R * 0.2f);
                tmpP.close();
                bp.setColor(0x66E6F3FF);
                c.drawPath(tmpP, bp);
                bp.setColor(0xFFB14CFF);
                r.set(fx - R * 0.27f, fy, fx + R * 0.27f, fy + R * 0.22f);
                c.drawRect(r, bp);
                for (int k = 0; k < 3; k++) {
                    float f = (t * 0.9f + k * 0.33f) % 1f;
                    bp.setColor((((int) (200 * (1 - f))) << 24) | 0xC98CFF);
                    c.drawCircle(fx + (float) Math.sin(t * 2 + k * 2) * R * 0.1f, fy - R * 0.5f - f * R * 0.6f, R * (0.05f + 0.03f * k), bp);
                }
                break;
            }
            case P_GLOVES: {
                float pr = punch * R * 0.6f;
                for (int s = -1; s <= 1; s += 2) {
                    float x = cx + s * (rx * 1.1f + (s > 0 ? pr : 0)), y = cy + ry * 0.2f;
                    bp.setColor(0xFFE23B4E);
                    c.drawCircle(x, y, R * 0.3f, bp);
                    bp.setColor(0x66FFFFFF);
                    c.drawCircle(x - R * 0.09f, y - R * 0.1f, R * 0.09f, bp);
                }
                bp.setColor(0xFFE23B4E);
                r.set(cx - rx * 0.9f, top + ry * 0.18f, cx + rx * 0.9f, top + ry * 0.36f);
                c.drawRoundRect(r, R * 0.1f, R * 0.1f, bp);
                break;
            }
            case P_COWBOY:
            case P_DETECTIVE: {
                boolean det = prop == P_DETECTIVE;
                int hc = det ? 0xFF7A4E2D : 0xFF9A6236, hd = mix(hc, 0xFF000000, 0.3f);
                bp.setColor(hd);
                r.set(cx - rx * (det ? 1.05f : 1.25f), top + ry * 0.02f, cx + rx * (det ? 1.05f : 1.25f), top + ry * 0.36f);
                c.drawOval(r, bp);
                bp.setColor(hc);
                r.set(cx - rx * 0.6f, top - ry * 0.55f, cx + rx * 0.6f, top + ry * 0.24f);
                c.drawRoundRect(r, R * 0.3f, R * 0.3f, bp);
                bp.setColor(det ? 0xFF3A2414 : 0xFF5A3420);
                r.set(cx - rx * 0.6f, top + ry * 0.02f, cx + rx * 0.6f, top + ry * 0.14f);
                c.drawRect(r, bp);
                if (det) {
                    line.setColor(0xFF5A3A22);
                    line.setStrokeWidth(R * 0.09f);
                    c.drawLine(hx - R * 0.05f, hy + R * 0.1f, hx + R * 0.25f, hy - R * 0.25f, line);
                    float gx = hx + R * 0.45f, gy3 = hy - R * 0.5f;
                    bp.setColor(0x445CC8FF);
                    c.drawCircle(gx, gy3, R * 0.42f, bp);
                    bp.setColor(0x66BFE6FF);
                    c.drawCircle(gx, gy3, R * 0.3f, bp);
                    line.setColor(0xFF4FA3FF);
                    line.setStrokeWidth(R * 0.08f);
                    c.drawCircle(gx, gy3, R * 0.32f, line);
                    bp.setColor(0xAAFFFFFF);
                    c.drawCircle(gx - R * 0.1f, gy3 - R * 0.1f, R * 0.07f, bp);
                } else {
                    line.setColor(0xFFE9C46A);
                    line.setStrokeWidth(R * 0.04f);
                    float lx0 = hx + R * 0.5f, ly0 = top - ry * 0.2f;
                    r.set(lx0 - R * 0.5f, ly0 - R * 0.18f, lx0 + R * 0.5f, ly0 + R * 0.18f);
                    c.save();
                    c.rotate((t * 360) % 360, lx0, ly0);
                    c.drawOval(r, line);
                    c.restore();
                    c.drawLine(hx, hy, lx0, ly0, line);
                }
                break;
            }
            case P_BOOK: {
                float y = cy + ry * 0.62f;
                bp.setColor(0xFFD0485A);
                r.set(cx - R * 0.7f, y - R * 0.3f, cx + R * 0.7f, y + R * 0.32f);
                c.drawRoundRect(r, R * 0.06f, R * 0.06f, bp);
                bp.setColor(0xFFF7F3EA);
                r.set(cx - R * 0.64f, y - R * 0.36f, cx - R * 0.02f, y + R * 0.24f);
                c.drawRoundRect(r, R * 0.05f, R * 0.05f, bp);
                r.set(cx + R * 0.02f, y - R * 0.36f, cx + R * 0.64f, y + R * 0.24f);
                c.drawRoundRect(r, R * 0.05f, R * 0.05f, bp);
                line.setColor(0xFFB9B2A3);
                line.setStrokeWidth(R * 0.03f);
                for (int k = 0; k < 3; k++) {
                    float ly2 = y - R * 0.2f + k * R * 0.14f;
                    c.drawLine(cx - R * 0.54f, ly2, cx - R * 0.12f, ly2, line);
                    c.drawLine(cx + R * 0.12f, ly2, cx + R * 0.54f, ly2, line);
                }
                break;
            }
            case P_SHADES: {
                // visera de DJ + audífonos
                headset(c, cx, cy, rx, ry, R, 0xFF3A2A8F, 0xFFB98CFF, 0xFFD46BFF, false);
                float gy2 = cy + ry * 0.0f;
                bp.setColor(0xFF2A1E5C);
                r.set(cx - rx * 0.8f, gy2 - R * 0.2f, cx + rx * 0.8f, gy2 + R * 0.16f);
                c.drawRoundRect(r, R * 0.16f, R * 0.16f, bp);
                bp.setColor(0xFF8A6BFF);
                r.set(cx - rx * 0.72f, gy2 - R * 0.14f, cx + rx * 0.72f, gy2 + R * 0.1f);
                c.drawRoundRect(r, R * 0.12f, R * 0.12f, bp);
                bp.setColor(0x88FFFFFF);
                r.set(cx - rx * 0.6f, gy2 - R * 0.11f, cx - rx * 0.1f, gy2 - R * 0.04f);
                c.drawRoundRect(r, R * 0.04f, R * 0.04f, bp);
                break;
            }
            case P_CROWN: {
                tmpP.reset();
                float y0 = top + ry * 0.12f, w = rx * 0.6f, h = ry * 0.5f;
                tmpP.moveTo(cx - w, y0);
                tmpP.lineTo(cx - w, y0 - h * 0.7f);
                tmpP.lineTo(cx - w * 0.5f, y0 - h * 0.35f);
                tmpP.lineTo(cx, y0 - h);
                tmpP.lineTo(cx + w * 0.5f, y0 - h * 0.35f);
                tmpP.lineTo(cx + w, y0 - h * 0.7f);
                tmpP.lineTo(cx + w, y0);
                tmpP.close();
                bp.setColor(0xFFFFC94A);
                c.drawPath(tmpP, bp);
                glowDot(c, cx, y0 - h * 0.25f, R * 0.08f, 0xFFFF4F7B);
                break;
            }
            case P_CHEF: {
                bp.setColor(0xFFF7F7FA);
                c.drawCircle(cx - rx * 0.35f, top - ry * 0.28f, R * 0.38f, bp);
                c.drawCircle(cx + rx * 0.35f, top - ry * 0.28f, R * 0.38f, bp);
                c.drawCircle(cx, top - ry * 0.45f, R * 0.45f, bp);
                bp.setColor(0xFFDADDE6);
                r.set(cx - rx * 0.6f, top - ry * 0.15f, cx + rx * 0.6f, top + ry * 0.22f);
                c.drawRoundRect(r, R * 0.1f, R * 0.1f, bp);
                break;
            }
        }
    }

    /** Balón suave para Mandarina. */
    void ball(Canvas c, float x, float gy, float R, float rot) {
        float br = R * 0.34f, y = gy - br;
        bp.setShader(null);
        bp.setColor(0xFFF7F8FC);
        c.drawCircle(x, y, br, bp);
        bp.setColor(0xFF1D2130);
        c.save();
        c.rotate(rot * 57.3f, x, y);
        c.drawCircle(x, y, br * 0.3f, bp);
        for (int i = 0; i < 5; i++) {
            double a = i * Math.PI * 2 / 5;
            c.drawCircle(x + (float) Math.cos(a) * br * 0.82f, y + (float) Math.sin(a) * br * 0.82f, br * 0.2f, bp);
        }
        c.restore();
        bp.setColor(0x55FFFFFF);
        c.drawCircle(x - br * 0.35f, y - br * 0.4f, br * 0.22f, bp);
    }
}
