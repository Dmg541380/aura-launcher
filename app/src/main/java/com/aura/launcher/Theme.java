package com.aura.launcher;

import android.content.Context;
import android.content.res.Configuration;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Shader;
import android.view.View;

/**
 * Aura 5 · modo claro y modo oscuro. Un solo lugar decide los colores base de la interfaz (ajustes, cajones,
 * hojas, diálogos y los inicios nuevos). En modo oscuro todo devuelve exactamente los colores de siempre.
 * Ajuste "uiTheme": 0 oscuro · 1 claro · 2 igual que el sistema.
 */
final class Theme {
    private Theme() {
    }

    static final String[] NAMES = {"Oscuro", "Claro", "Automático"};
    static boolean light;
    static int mode;

    static void load(Context c) {
        mode = Hub.prefs(c).getInt("uiTheme", 0);
        if (mode == 2) {
            int n = c.getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK;
            light = n != Configuration.UI_MODE_NIGHT_YES;
        } else light = mode == 1;
    }

    /** Texto principal, secundario y tenue. */
    static int txt() {
        return light ? 0xFF16181D : 0xFFF4F6FA;
    }

    static int muted() {
        return light ? 0x9916181D : 0x99F4F6FA;
    }

    static int faint() {
        return light ? 0x6616181D : 0x5CF4F6FA;
    }

    /**
     * Velo translúcido de superficies: en oscuro es blanco con esa transparencia (como siempre); en claro, tinta
     * oscura con un poco menos de alfa para que se vea igual de sutil sobre fondo claro.
     */
    static int ov(int c) {
        if (!light) return c;
        int a = c >>> 24;
        if (a == 0xFF) return 0xFF16181D;
        a = Math.max(0x0C, Math.round(a * 0.7f));
        return (a << 24) | 0x16181D;
    }

    /** Tono de acento claro/oscuro, invertido en modo claro (como Material You). */
    static int tone(int c, float lightness) {
        return PixelUi.tone(c, light ? 1f - lightness : lightness);
    }

    static int dlg() {
        return light ? android.R.style.Theme_DeviceDefault_Light_Dialog_Alert : android.R.style.Theme_DeviceDefault_Dialog_Alert;
    }

    /** Fondo de pantallas completas (ajustes). */
    static int page(int accent) {
        return light ? PixelUi.mix(0xFFF3F4F8, accent | 0xFF000000, 0.05f) : PixelUi.mix(0xFF0E0F12, accent | 0xFF000000, 0.035f);
    }

    /** Tarjetas de ajustes. */
    static int card(int accent) {
        return light ? PixelUi.mix(0xFFFFFFFF, accent | 0xFF000000, 0.05f) : PixelUi.mix(0xFF1B1D22, accent | 0xFF000000, 0.06f);
    }

    /** Velo sobre el fondo de pantalla difuminado (cajones). nivel 0 muy claro … 2 denso. */
    static int scrim(int lvl) {
        if (light) return lvl == 0 ? 0x66F4F6FA : lvl == 1 ? 0x99F1F3F7 : 0xC7EEF1F6;
        return lvl == 0 ? 0x66070A12 : lvl == 1 ? 0x8C0B0F18 : 0xA60A0C11;
    }

    static int solidScrim() {
        return light ? 0xEBF2F4F8 : 0xE00A0C11;
    }

    /**
     * Cambio de modo con revelado circular: la pantalla vieja queda encima como foto y se abre un círculo
     * desde donde tocaste, con un filo de luz suave, hasta descubrir la nueva.
     */
    static final class Reveal extends View {
        private final Bitmap shot;
        private final float cx, cy, max;
        private float r;
        private final Path hole = new Path();
        private final Paint edge = new Paint(Paint.ANTI_ALIAS_FLAG);

        Reveal(Context c, Bitmap shot, float cx, float cy) {
            super(c);
            this.shot = shot;
            this.cx = cx;
            this.cy = cy;
            float w = shot.getWidth(), h = shot.getHeight();
            max = (float) Math.max(Math.max(Math.hypot(cx, cy), Math.hypot(w - cx, cy)), Math.max(Math.hypot(cx, h - cy), Math.hypot(w - cx, h - cy)));
            edge.setStyle(Paint.Style.STROKE);
        }

        void run(Runnable done) {
            android.animation.ValueAnimator va = android.animation.ValueAnimator.ofFloat(0f, 1f);
            va.setDuration(720);
            va.setInterpolator(new android.view.animation.PathInterpolator(0.45f, 0f, 0.15f, 1f));
            va.addUpdateListener(a -> {
                r = max * (float) a.getAnimatedValue();
                invalidate();
            });
            va.addListener(new android.animation.AnimatorListenerAdapter() {
                @Override
                public void onAnimationEnd(android.animation.Animator a) {
                    if (done != null) done.run();
                }
            });
            va.start();
        }

        @Override
        protected void onDraw(Canvas c) {
            if (shot.isRecycled()) return;
            c.save();
            hole.reset();
            hole.addCircle(cx, cy, r, Path.Direction.CW);
            c.clipOutPath(hole);
            c.drawBitmap(shot, 0, 0, null);
            c.restore();
            if (r > 1 && r < max) {
                float d = getResources().getDisplayMetrics().density;
                float k = 1f - r / max;
                edge.setStrokeWidth(10 * d);
                edge.setColor(light ? 0x1A000000 : 0x2EFFFFFF);
                edge.setAlpha((int) (edge.getAlpha() * k));
                c.drawCircle(cx, cy, r + 5 * d, edge);
            }
        }
    }

    /** Muestra de un modo para el selector: una pantalla de ajustes en miniatura con sus colores. */
    static final class Card extends View {
        final int which;
        boolean sel;
        int accent;
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final RectF r = new RectF();
        private final Path clip = new Path();
        private float selK;

        Card(Context c, int which, int accent, boolean sel) {
            super(c);
            this.which = which;
            this.accent = accent;
            this.sel = sel;
            selK = sel ? 1 : 0;
        }

        void select(boolean s) {
            sel = s;
            animate().cancel();
            android.animation.ValueAnimator va = android.animation.ValueAnimator.ofFloat(selK, s ? 1 : 0);
            va.setDuration(320);
            va.setInterpolator(new android.view.animation.OvershootInterpolator(1.6f));
            va.addUpdateListener(a -> {
                selK = (float) a.getAnimatedValue();
                invalidate();
            });
            va.start();
        }

        private void mock(Canvas c, boolean lt, float W, float H, float d) {
            int bg = lt ? 0xFFF3F4F8 : 0xFF0E0F12, card = lt ? 0xFFFFFFFF : 0xFF1F2127, ink = lt ? 0xFF16181D : 0xFFF4F6FA;
            p.setShader(null);
            p.setColor(bg);
            c.drawRect(0, 0, W, H, p);
            p.setColor(ink);
            r.set(W * 0.12f, H * 0.12f, W * 0.62f, H * 0.12f + 5 * d);
            c.drawRoundRect(r, 3 * d, 3 * d, p);
            for (int i = 0; i < 3; i++) {
                float top = H * (0.27f + i * 0.22f);
                r.set(W * 0.1f, top, W * 0.9f, top + H * 0.17f);
                p.setColor(card);
                c.drawRoundRect(r, 7 * d, 7 * d, p);
                p.setColor(PixelUi.tone(accent, lt ? 0f : 1f));
                c.drawCircle(W * 0.21f, r.centerY(), H * 0.04f, p);
                p.setColor(ink & 0x55FFFFFF);
                r.set(W * 0.3f, r.centerY() - 1.6f * d, W * 0.62f, r.centerY() + 1.6f * d);
                c.drawRoundRect(r, 2 * d, 2 * d, p);
                float tx = W * 0.79f, ty = H * (0.27f + i * 0.22f) + H * 0.085f;
                r.set(tx - 8 * d, ty - 4.5f * d, tx + 8 * d, ty + 4.5f * d);
                p.setColor(i == 1 ? (lt ? PixelUi.tone(accent, 0f) : accent) : (lt ? 0xFFDADCE2 : 0xFF33363D));
                c.drawRoundRect(r, 5 * d, 5 * d, p);
            }
        }

        @Override
        protected void onDraw(Canvas c) {
            float d = getResources().getDisplayMetrics().density, W = getWidth(), H = getHeight();
            float in = 4 * d;
            c.save();
            clip.reset();
            r.set(in, in, W - in, H - in);
            clip.addRoundRect(r, 16 * d, 16 * d, Path.Direction.CW);
            c.clipPath(clip);
            c.translate(in, in);
            float w = W - 2 * in, h = H - 2 * in;
            if (which == 2) {
                c.save();
                Path half = new Path();
                half.moveTo(0, 0);
                half.lineTo(w, 0);
                half.lineTo(0, h);
                half.close();
                c.clipPath(half);
                mock(c, true, w, h, d);
                c.restore();
                c.save();
                Path other = new Path();
                other.moveTo(w, 0);
                other.lineTo(w, h);
                other.lineTo(0, h);
                other.close();
                c.clipPath(other);
                mock(c, false, w, h, d);
                c.restore();
            } else mock(c, which == 1, w, h, d);
            c.restore();
            // anillo de selección
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(2.5f * d);
            p.setColor(light ? 0x22000000 : 0x26FFFFFF);
            r.set(in, in, W - in, H - in);
            c.drawRoundRect(r, 16 * d, 16 * d, p);
            if (selK > 0.01f) {
                p.setStrokeWidth(3 * d * Math.min(1.2f, selK));
                p.setColor(light ? PixelUi.tone(accent, 0f) : accent);
                p.setAlpha((int) (255 * Math.min(1f, selK)));
                r.set(in / 2, in / 2, W - in / 2, H - in / 2);
                c.drawRoundRect(r, 18 * d, 18 * d, p);
            }
            p.setStyle(Paint.Style.FILL);
            p.setAlpha(255);
        }
    }
}
