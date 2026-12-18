package com.aura.launcher;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffXfermode;
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.PathInterpolator;

/**
 * Presentación al abrir Aura: el orbe de cristal aparece con un rebote suave, una línea de luz
 * lo recorre, se escribe "Aura" y Auri se asoma a saludar; después todo se disuelve hacia el inicio.
 * Dura ~1,6 s, se quita sola y libera la imagen (no queda nada en memoria).
 */
final class SplashView extends View {
    interface Done {
        void run();
    }

    private Bitmap logo;
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    private final Paint tx = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF r = new RectF();
    private final Path clip = new Path();
    private final AuriPainter auri = new AuriPainter();
    private float t; // 0..1 en toda la duración
    private ValueAnimator va;
    private Done done;
    private static final PathInterpolator EM = new PathInterpolator(0.2f, 0f, 0f, 1f);
    private static final long DUR = 1650;

    SplashView(Context c, int skin) {
        super(c);
        setClickable(true); // tapa los toques mientras se presenta
        try (java.io.InputStream in = c.getAssets().open("bg/aura_logo.webp")) {
            BitmapFactory.Options o = new BitmapFactory.Options();
            o.inScaled = false;
            int sw = c.getResources().getDisplayMetrics().widthPixels;
            o.inSampleSize = sw < 900 ? 2 : 1;
            logo = BitmapFactory.decodeStream(in, null, o);
        } catch (Exception ignored) {
        }
        auri.skin = Math.max(0, Math.min(AuriPainter.SKIN_COLORS.length - 1, skin));
        auri.color = AuriPainter.SKIN_COLORS[auri.skin];
        tx.setColor(0xFFFFFFFF);
        tx.setTextAlign(Paint.Align.CENTER);
        try {
            tx.setTypeface(Typeface.createFromAsset(c.getAssets(), "fonts/lexend_300.ttf"));
        } catch (Exception e) {
            tx.setTypeface(Typeface.create("sans-serif-light", Typeface.NORMAL));
        }
    }

    void start(Done d) {
        done = d;
        va = ValueAnimator.ofFloat(0, 1);
        va.setDuration(DUR);
        va.setInterpolator(null);
        va.addUpdateListener(a -> {
            t = (float) a.getAnimatedValue();
            invalidate();
        });
        va.addListener(new android.animation.AnimatorListenerAdapter() {
            @Override
            public void onAnimationEnd(android.animation.Animator a) {
                finish();
            }
        });
        va.start();
    }

    private void finish() {
        ViewGroup g = (ViewGroup) getParent();
        if (g != null) g.removeView(this);
        if (logo != null) logo.recycle();
        logo = null;
        if (done != null) done.run();
        done = null;
    }

    @Override
    protected void onDetachedFromWindow() {
        super.onDetachedFromWindow();
        if (va != null) va.cancel();
    }

    /** Tramo normalizado de t entre a y b, con la curva "emphasized" de Material. */
    private static float seg(float t, float a, float b) {
        float x = (t - a) / (b - a);
        x = x < 0 ? 0 : x > 1 ? 1 : x;
        return EM.getInterpolation(x);
    }

    private static float overshoot(float x) {
        float s = 1.6f;
        x -= 1;
        return x * x * ((s + 1) * x + s) + 1;
    }

    @Override
    protected void onDraw(Canvas c) {
        float W = getWidth(), H = getHeight();
        float d = getResources().getDisplayMetrics().density;
        // salida: el fondo se vuelve transparente y el orbe se acerca
        float out = seg(t, 0.74f, 1f);
        c.drawColor(((int) (255 * (1 - out))) << 24);
        float cx = W / 2f, cy = H * 0.43f;
        float in = Math.min(1f, t / 0.42f);
        float sc = 0.62f + 0.38f * overshoot(in) + out * 0.9f;
        float side = Math.min(W * 0.86f, 330 * d) * sc;
        int alpha = (int) (255 * Math.min(1f, in * 1.8f) * (1 - out));
        // halo que respira detrás
        float hr = side * (0.42f + 0.1f * seg(t, 0.1f, 0.6f));
        p.setShader(new RadialGradient(cx, cy, hr * 1.6f, new int[]{0x553D5CFF, 0x22A34DFF, 0}, new float[]{0, 0.55f, 1}, Shader.TileMode.CLAMP));
        p.setAlpha(alpha);
        c.drawCircle(cx, cy, hr * 1.6f, p);
        p.setShader(null);
        if (logo != null && !logo.isRecycled()) {
            r.set(cx - side / 2, cy - side / 2, cx + side / 2, cy + side / 2);
            p.setAlpha(alpha);
            c.drawBitmap(logo, null, r, p);
            // línea de luz que cruza el orbe
            float sw = seg(t, 0.22f, 0.66f);
            if (sw > 0 && sw < 1) {
                float orb = side * 0.33f;
                clip.rewind();
                clip.addCircle(cx, cy - side * 0.035f, orb, Path.Direction.CW);
                c.save();
                c.clipPath(clip);
                float x = cx - orb * 1.6f + sw * orb * 3.2f;
                p.setShader(new LinearGradient(x - orb * 0.35f, cy - orb, x + orb * 0.35f, cy + orb,
                        new int[]{0, 0x66FFFFFF, 0}, null, Shader.TileMode.CLAMP));
                p.setXfermode(new PorterDuffXfermode(PorterDuff.Mode.ADD));
                p.setAlpha(alpha);
                c.drawRect(cx - orb, cy - orb * 1.2f, cx + orb, cy + orb * 1.2f, p);
                p.setXfermode(null);
                p.setShader(null);
                c.restore();
            }
        }
        // marca
        float w1 = seg(t, 0.34f, 0.7f);
        int ta = (int) (255 * w1 * (1 - out * 1.6f > 0 ? 1 - out * 1.6f : 0));
        float ty = cy + Math.min(W * 0.86f, 330 * d) * 0.47f + (1 - w1) * 18 * d;
        tx.setTextSize(46 * d);
        tx.setLetterSpacing(0.32f - 0.1f * w1);
        tx.setColor(0xFFFFFFFF);
        tx.setAlpha(ta);
        c.drawText("Aura", cx, ty, tx);
        tx.setTextSize(12.5f * d);
        tx.setLetterSpacing(0.42f);
        tx.setColor(0xFFB9C4FF);
        tx.setAlpha((int) (ta * 0.85f));
        c.drawText("by: Diego García", cx, ty + 26 * d, tx);
        // Auri se asoma y saluda
        float pa = seg(t, 0.46f, 0.72f) * (1 - seg(t, 0.8f, 0.95f));
        if (pa > 0.01f) {
            float R = 22 * d;
            float gy = H - 70 * d + (1 - pa) * R * 3.2f;
            auri.t = t * 4f;
            auri.armR = (float) Math.sin(t * 40) * 0.9f;
            auri.armL = 0;
            auri.eyes = AuriPainter.EYE_HAPPY;
            auri.mouth = AuriPainter.M_OPEN;
            auri.mouthOpen = 0.5f;
            auri.blink = 1;
            c.save();
            c.clipRect(0, 0, W, H - 44 * d);
            auri.draw(c, cx, gy, R);
            c.restore();
        }
    }
}
