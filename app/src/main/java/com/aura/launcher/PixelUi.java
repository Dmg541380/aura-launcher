package com.aura.launcher;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PixelFormat;
import android.graphics.RectF;
import android.graphics.drawable.Drawable;
import android.view.View;
import android.view.animation.PathInterpolator;

/**
 * Piezas de la interfaz de Ajustes al estilo Pixel (Material 3): interruptor con palomita,
 * íconos de categoría dibujados a mano (sin emojis torcidos) y el avatar de Auri.
 * Nada de esto guarda bitmaps: todo se dibuja con trazos, así no gasta RAM.
 */
final class PixelUi {
    private PixelUi() {
    }

    static final PathInterpolator EMPH = new PathInterpolator(0.2f, 0f, 0f, 1f);
    static final PathInterpolator EMPH_ACC = new PathInterpolator(0.3f, 0f, 0.8f, 0.15f);

    static int mix(int a, int b, float f) {
        int ar = (a >> 16) & 255, ag = (a >> 8) & 255, ab = a & 255, aa = (a >>> 24);
        int br = (b >> 16) & 255, bg = (b >> 8) & 255, bb = b & 255, ba = (b >>> 24);
        return ((int) (aa + (ba - aa) * f) << 24) | ((int) (ar + (br - ar) * f) << 16) | ((int) (ag + (bg - ag) * f) << 8) | (int) (ab + (bb - ab) * f);
    }

    /** Tono claro (contenedor) y oscuro (símbolo) a partir de un color, como Material You. */
    static int tone(int c, float light) {
        float[] hsv = new float[3];
        android.graphics.Color.colorToHSV(c | 0xFF000000, hsv);
        if (light > 0.5f) {
            hsv[1] = Math.min(hsv[1], 0.42f);
            hsv[2] = 0.96f;
        } else {
            hsv[1] = Math.min(1f, hsv[1] * 1.1f + 0.1f);
            hsv[2] = 0.28f;
        }
        return android.graphics.Color.HSVToColor(hsv);
    }

    // ───────────────────────── interruptor Material 3 ─────────────────────────

    static final class Switch extends View {
        private boolean on;
        private float pos; // 0 apagado .. 1 encendido
        private int accent;
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final RectF r = new RectF();
        private final Path check = new Path();
        private ValueAnimator va;

        Switch(Context c, boolean on, int accent) {
            super(c);
            this.on = on;
            this.pos = on ? 1 : 0;
            this.accent = accent;
        }

        void setOn(boolean v, boolean animate) {
            if (v == on && !animate) return;
            on = v;
            if (va != null) va.cancel();
            if (!animate) {
                pos = on ? 1 : 0;
                invalidate();
                return;
            }
            va = ValueAnimator.ofFloat(pos, on ? 1 : 0);
            va.setDuration(260);
            va.setInterpolator(EMPH);
            va.addUpdateListener(a -> {
                pos = (float) a.getAnimatedValue();
                invalidate();
            });
            va.start();
        }

        boolean isOn() {
            return on;
        }

        @Override
        protected void onDraw(Canvas c) {
            float d = getResources().getDisplayMetrics().density;
            float w = 52 * d, h = 32 * d;
            float x0 = (getWidth() - w) / 2f, y0 = (getHeight() - h) / 2f;
            r.set(x0, y0, x0 + w, y0 + h);
            boolean lt = Theme.light;
            int trackOff = lt ? 0xFFE2E4EA : 0xFF24262C, outline = lt ? 0xFF767983 : 0xFF8E9099;
            int trackOn = lt ? tone(accent, 0f) : accent;
            p.setStyle(Paint.Style.FILL);
            p.setColor(mix(trackOff, trackOn, pos));
            c.drawRoundRect(r, h / 2, h / 2, p);
            if (pos < 1) {
                p.setStyle(Paint.Style.STROKE);
                p.setStrokeWidth(2 * d);
                p.setColor(mix(outline, trackOn, pos) & 0x00FFFFFF | ((int) (255 * (1 - pos)) << 24));
                r.inset(d, d);
                c.drawRoundRect(r, h / 2 - d, h / 2 - d, p);
                r.inset(-d, -d);
            }
            float rad = (8 + 4 * pos) * d;
            float cx = x0 + 16 * d + (w - 32 * d) * pos, cy = y0 + h / 2;
            p.setStyle(Paint.Style.FILL);
            p.setColor(mix(outline, tone(accent, 0f) | 0xFF000000, pos));
            if (pos > 0.5f) p.setColor(lt ? mix(0xFF767983, 0xFFFFFFFF, pos) : mix(0xFF8E9099, 0xFF10131A, pos));
            c.drawCircle(cx, cy, rad, p);
            if (pos > 0.6f) {
                float a = (pos - 0.6f) / 0.4f;
                p.setStyle(Paint.Style.STROKE);
                p.setStrokeWidth(2 * d);
                p.setStrokeCap(Paint.Cap.ROUND);
                p.setStrokeJoin(Paint.Join.ROUND);
                p.setColor(trackOn);
                p.setAlpha((int) (255 * a));
                check.rewind();
                check.moveTo(cx - 4.5f * d, cy + 0.2f * d);
                check.lineTo(cx - 1.2f * d, cy + 3.4f * d);
                check.lineTo(cx + 4.8f * d, cy - 3.2f * d);
                c.drawPath(check, p);
                p.setAlpha(255);
            }
        }
    }

    // ───────────────────────── íconos de categoría ─────────────────────────

    static final int IC_STYLE = 0, IC_HOME = 1, IC_GLASS = 2, IC_APPS = 3, IC_LOCK = 4, IC_ISLAND = 5, IC_MUSIC = 6,
            IC_AI = 7, IC_PET = 8, IC_ANIM = 9, IC_EASY = 10, IC_BATT = 11, IC_SYS = 12, IC_INFO = 13, IC_SEARCH = 14,
            IC_BACK = 15, IC_KID = 16, IC_SPARK = 17;

    /** Círculo de color con un símbolo de línea encima. */
    static final class Icon extends Drawable {
        private final int kind, bg, fg;
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Path path = new Path();
        private final RectF r = new RectF();

        Icon(int kind, int bg, int fg) {
            this.kind = kind;
            this.bg = bg;
            this.fg = fg;
        }

        @Override
        public void draw(Canvas c) {
            android.graphics.Rect b = getBounds();
            float s = Math.min(b.width(), b.height()), cx = b.exactCenterX(), cy = b.exactCenterY();
            if (bg != 0) {
                p.setStyle(Paint.Style.FILL);
                p.setColor(bg);
                c.drawCircle(cx, cy, s / 2f, p);
            }
            glyph(c, kind, cx, cy, s * (bg != 0 ? 0.5f : 0.8f), fg, p, path, r);
        }

        @Override
        public void setAlpha(int a) {
        }

        @Override
        public void setColorFilter(ColorFilter f) {
        }

        @Override
        public int getOpacity() {
            return PixelFormat.TRANSLUCENT;
        }
    }

    static void glyph(Canvas c, int kind, float cx, float cy, float s, int col, Paint p, Path path, RectF r) {
        float u = s / 24f; // dibujos en una rejilla de 24
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(2f * u);
        p.setStrokeCap(Paint.Cap.ROUND);
        p.setStrokeJoin(Paint.Join.ROUND);
        p.setColor(col);
        float x = cx - 12 * u, y = cy - 12 * u;
        path.rewind();
        switch (kind) {
            case IC_STYLE: // paleta
                path.moveTo(x + 12 * u, y + 3 * u);
                path.cubicTo(x + 4 * u, y + 3 * u, x + 3 * u, y + 10 * u, x + 3 * u, y + 12 * u);
                path.cubicTo(x + 3 * u, y + 18 * u, x + 8 * u, y + 21 * u, x + 12 * u, y + 21 * u);
                path.cubicTo(x + 14 * u, y + 21 * u, x + 14 * u, y + 18.5f * u, x + 13 * u, y + 17.5f * u);
                path.cubicTo(x + 12 * u, y + 16 * u, x + 13 * u, y + 14.5f * u, x + 15 * u, y + 14.5f * u);
                path.lineTo(x + 17 * u, y + 14.5f * u);
                path.cubicTo(x + 19.5f * u, y + 14.5f * u, x + 21 * u, y + 13 * u, x + 21 * u, y + 11 * u);
                path.cubicTo(x + 21 * u, y + 6 * u, x + 17 * u, y + 3 * u, x + 12 * u, y + 3 * u);
                c.drawPath(path, p);
                p.setStyle(Paint.Style.FILL);
                c.drawCircle(x + 7.5f * u, y + 11 * u, 1.4f * u, p);
                c.drawCircle(x + 10 * u, y + 7 * u, 1.4f * u, p);
                c.drawCircle(x + 14.5f * u, y + 7 * u, 1.4f * u, p);
                c.drawCircle(x + 17 * u, y + 10.5f * u, 1.4f * u, p);
                break;
            case IC_HOME:
                path.moveTo(x + 4 * u, y + 10.5f * u);
                path.lineTo(x + 12 * u, y + 4 * u);
                path.lineTo(x + 20 * u, y + 10.5f * u);
                path.lineTo(x + 20 * u, y + 20 * u);
                path.lineTo(x + 4 * u, y + 20 * u);
                path.close();
                c.drawPath(path, p);
                r.set(x + 10 * u, y + 14 * u, x + 14 * u, y + 20 * u);
                c.drawRect(r, p);
                break;
            case IC_GLASS: // gota de cristal con brillo
                path.moveTo(x + 12 * u, y + 3 * u);
                path.cubicTo(x + 9 * u, y + 8 * u, x + 5 * u, y + 11 * u, x + 5 * u, y + 14.5f * u);
                path.cubicTo(x + 5 * u, y + 18.5f * u, x + 8 * u, y + 21 * u, x + 12 * u, y + 21 * u);
                path.cubicTo(x + 16 * u, y + 21 * u, x + 19 * u, y + 18.5f * u, x + 19 * u, y + 14.5f * u);
                path.cubicTo(x + 19 * u, y + 11 * u, x + 15 * u, y + 8 * u, x + 12 * u, y + 3 * u);
                c.drawPath(path, p);
                path.rewind();
                path.moveTo(x + 8.5f * u, y + 15 * u);
                path.cubicTo(x + 8.5f * u, y + 17 * u, x + 10 * u, y + 18 * u, x + 11 * u, y + 18 * u);
                c.drawPath(path, p);
                break;
            case IC_APPS:
                for (int i = 0; i < 4; i++) {
                    float ox = x + (i % 2 == 0 ? 4 : 13.5f) * u, oy = y + (i < 2 ? 4 : 13.5f) * u;
                    r.set(ox, oy, ox + 6.5f * u, oy + 6.5f * u);
                    c.drawRoundRect(r, 2 * u, 2 * u, p);
                }
                break;
            case IC_LOCK:
                r.set(x + 5 * u, y + 10.5f * u, x + 19 * u, y + 20.5f * u);
                c.drawRoundRect(r, 2.5f * u, 2.5f * u, p);
                path.moveTo(x + 8 * u, y + 10.5f * u);
                path.lineTo(x + 8 * u, y + 8 * u);
                path.cubicTo(x + 8 * u, y + 2.5f * u, x + 16 * u, y + 2.5f * u, x + 16 * u, y + 8 * u);
                path.lineTo(x + 16 * u, y + 10.5f * u);
                c.drawPath(path, p);
                p.setStyle(Paint.Style.FILL);
                c.drawCircle(x + 12 * u, y + 15.5f * u, 1.5f * u, p);
                break;
            case IC_ISLAND: // píldora con onda
                r.set(x + 3 * u, y + 8 * u, x + 21 * u, y + 16 * u);
                c.drawRoundRect(r, 4 * u, 4 * u, p);
                p.setStyle(Paint.Style.FILL);
                c.drawCircle(x + 7.5f * u, y + 12 * u, 1.6f * u, p);
                p.setStyle(Paint.Style.STROKE);
                p.setStrokeWidth(1.6f * u);
                c.drawLine(x + 13 * u, y + 11 * u, x + 13 * u, y + 13 * u, p);
                c.drawLine(x + 15.5f * u, y + 10 * u, x + 15.5f * u, y + 14 * u, p);
                c.drawLine(x + 18 * u, y + 11 * u, x + 18 * u, y + 13 * u, p);
                break;
            case IC_MUSIC:
                path.moveTo(x + 9 * u, y + 18 * u);
                path.lineTo(x + 9 * u, y + 5 * u);
                path.lineTo(x + 19 * u, y + 3.5f * u);
                path.lineTo(x + 19 * u, y + 16 * u);
                c.drawPath(path, p);
                p.setStyle(Paint.Style.FILL);
                c.drawCircle(x + 6.5f * u, y + 18 * u, 2.8f * u, p);
                c.drawCircle(x + 16.5f * u, y + 16 * u, 2.8f * u, p);
                break;
            case IC_AI:
            case IC_SPARK: // destello de cuatro puntas
                star4(path, x + 11 * u, y + 13 * u, 8 * u);
                c.drawPath(path, p);
                path.rewind();
                star4(path, x + 18.5f * u, y + 5.5f * u, 3 * u);
                p.setStyle(Paint.Style.FILL);
                c.drawPath(path, p);
                break;
            case IC_PET: { // huella
                p.setStyle(Paint.Style.FILL);
                r.set(x + 7 * u, y + 12 * u, x + 17 * u, y + 20.5f * u);
                c.drawOval(r, p);
                c.drawCircle(x + 6 * u, y + 9.5f * u, 2.1f * u, p);
                c.drawCircle(x + 10 * u, y + 5.8f * u, 2.1f * u, p);
                c.drawCircle(x + 14 * u, y + 5.8f * u, 2.1f * u, p);
                c.drawCircle(x + 18 * u, y + 9.5f * u, 2.1f * u, p);
                break;
            }
            case IC_ANIM: // varita
                c.drawLine(x + 4 * u, y + 20 * u, x + 15 * u, y + 9 * u, p);
                path.rewind();
                star4(path, x + 18 * u, y + 6 * u, 3.6f * u);
                c.drawPath(path, p);
                p.setStyle(Paint.Style.FILL);
                c.drawCircle(x + 7 * u, y + 6 * u, 1.2f * u, p);
                c.drawCircle(x + 19 * u, y + 15 * u, 1.2f * u, p);
                break;
            case IC_EASY: // persona (accesibilidad)
                p.setStyle(Paint.Style.FILL);
                c.drawCircle(x + 12 * u, y + 4.8f * u, 2.2f * u, p);
                p.setStyle(Paint.Style.STROKE);
                c.drawLine(x + 4.5f * u, y + 9 * u, x + 19.5f * u, y + 9 * u, p);
                c.drawLine(x + 12 * u, y + 9 * u, x + 12 * u, y + 14 * u, p);
                c.drawLine(x + 12 * u, y + 14 * u, x + 8.5f * u, y + 20.5f * u, p);
                c.drawLine(x + 12 * u, y + 14 * u, x + 15.5f * u, y + 20.5f * u, p);
                break;
            case IC_KID: { // carita sonriente
                c.drawCircle(x + 12 * u, y + 12 * u, 8.5f * u, p);
                p.setStyle(Paint.Style.FILL);
                c.drawCircle(x + 9 * u, y + 10 * u, 1.3f * u, p);
                c.drawCircle(x + 15 * u, y + 10 * u, 1.3f * u, p);
                p.setStyle(Paint.Style.STROKE);
                r.set(x + 8 * u, y + 10 * u, x + 16 * u, y + 17 * u);
                c.drawArc(r, 20, 140, false, p);
                break;
            }
            case IC_BATT:
                r.set(x + 7 * u, y + 4.5f * u, x + 17 * u, y + 21 * u);
                c.drawRoundRect(r, 2.2f * u, 2.2f * u, p);
                c.drawLine(x + 10 * u, y + 2.5f * u, x + 14 * u, y + 2.5f * u, p);
                path.moveTo(x + 12.8f * u, y + 8 * u);
                path.lineTo(x + 10 * u, y + 13.2f * u);
                path.lineTo(x + 14 * u, y + 13.2f * u);
                path.lineTo(x + 11.2f * u, y + 18 * u);
                c.drawPath(path, p);
                break;
            case IC_SYS: { // engranaje
                c.drawCircle(x + 12 * u, y + 12 * u, 3 * u, p);
                for (int i = 0; i < 8; i++) {
                    double a = Math.PI * 2 * i / 8;
                    float x1 = cx + (float) Math.cos(a) * 6.6f * u, y1 = cy + (float) Math.sin(a) * 6.6f * u;
                    float x2 = cx + (float) Math.cos(a) * 9.2f * u, y2 = cy + (float) Math.sin(a) * 9.2f * u;
                    c.drawLine(x1, y1, x2, y2, p);
                }
                c.drawCircle(x + 12 * u, y + 12 * u, 6.6f * u, p);
                break;
            }
            case IC_INFO:
                c.drawCircle(x + 12 * u, y + 12 * u, 9 * u, p);
                c.drawLine(x + 12 * u, y + 11 * u, x + 12 * u, y + 16.5f * u, p);
                p.setStyle(Paint.Style.FILL);
                c.drawCircle(x + 12 * u, y + 7.8f * u, 1.3f * u, p);
                break;
            case IC_SEARCH:
                c.drawCircle(x + 10.5f * u, y + 10.5f * u, 6 * u, p);
                c.drawLine(x + 15 * u, y + 15 * u, x + 20 * u, y + 20 * u, p);
                break;
            case IC_BACK:
                c.drawLine(x + 5 * u, y + 12 * u, x + 19 * u, y + 12 * u, p);
                path.moveTo(x + 11 * u, y + 6 * u);
                path.lineTo(x + 5 * u, y + 12 * u);
                path.lineTo(x + 11 * u, y + 18 * u);
                c.drawPath(path, p);
                break;
        }
        p.setStyle(Paint.Style.FILL);
    }

    private static void star4(Path path, float cx, float cy, float R) {
        float k = R * 0.22f;
        path.moveTo(cx, cy - R);
        path.quadTo(cx + k, cy - k, cx + R, cy);
        path.quadTo(cx + k, cy + k, cx, cy + R);
        path.quadTo(cx - k, cy + k, cx - R, cy);
        path.quadTo(cx - k, cy - k, cx, cy - R);
        path.close();
    }

    // ───────────────────────── Auri en miniatura (perfil, isla) ─────────────────────────

    /** Auri chiquito que parpadea y saluda; se anima solo mientras está en pantalla. */
    static final class AuriBadge extends View {
        private final AuriPainter ap = new AuriPainter();
        private final Paint bg = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Path cl = new Path();
        private final long t0 = android.os.SystemClock.uptimeMillis();
        private int ring;

        AuriBadge(Context c, int skin, int ring) {
            super(c);
            ap.skin = Math.max(0, Math.min(AuriPainter.SKIN_COLORS.length - 1, skin));
            ap.color = AuriPainter.SKIN_COLORS[ap.skin];
            this.ring = ring;
        }

        @Override
        protected void onDraw(Canvas c) {
            float w = getWidth(), h = getHeight(), s = Math.min(w, h);
            float t = (android.os.SystemClock.uptimeMillis() - t0) / 1000f;
            bg.setColor(ring);
            c.drawCircle(w / 2, h / 2, s / 2, bg);
            float ph = t % 4f;
            ap.blink = ph > 3.82f ? 0.1f : 1f;
            ap.t = t;
            ap.eyes = AuriPainter.EYE_OPEN;
            ap.mouth = AuriPainter.M_SMILE;
            ap.armR = t < 2.4f ? (float) Math.sin(t * 9) * 0.9f : 0;
            ap.lookX = (float) Math.sin(t * 0.7f) * 0.4f;
            c.save();
            cl.rewind();
            cl.addCircle(w / 2, h / 2, s / 2, android.graphics.Path.Direction.CW);
            c.clipPath(cl);
            ap.draw(c, w / 2, h / 2 + s * 0.38f, s * 0.3f);
            c.restore();
            if (isShown()) postInvalidateDelayed(t < 2.6f ? 33 : 120);
        }
    }
}
