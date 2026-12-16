package com.aura.launcher;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.Shader;
import android.view.View;

import java.util.Random;

/**
 * Luz celestial que baja desde arriba cuando llega una notificación:
 * un halo enorme que nace en la muesca, rayos de luz que se abren como un abanico,
 * una onda que se expande y estrellitas que caen. Dura ~2.8 s y no recibe toques.
 */
public class CelestialView extends View {
    private static final long DUR = 2800;
    private static final int RAYS = 11, STARS = 30;

    private final Paint halo = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint ray = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint ring = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint star = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint line = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Matrix m = new Matrix();
    private final Path rayPath = new Path();
    private final RectF r = new RectF();
    private final Random rnd = new Random();
    private RadialGradient haloShader;
    private LinearGradient rayShader;
    private int shaderColor;
    private long start;
    private float ox, oy;
    private int color = 0xFFB9A4FF;
    private Runnable onDone;
    private final float[] sx = new float[STARS], sy = new float[STARS], sv = new float[STARS], sp = new float[STARS], ss = new float[STARS];
    private final float[] rayA = new float[RAYS], rayW = new float[RAYS], rayL = new float[RAYS];

    public CelestialView(Context c) {
        super(c);
        ring.setStyle(Paint.Style.STROKE);
        line.setStyle(Paint.Style.STROKE);
        line.setStrokeCap(Paint.Cap.ROUND);
        setClickable(false);
        setFocusable(false);
    }

    private float dp(float v) {
        return v * getResources().getDisplayMetrics().density;
    }

    public void setOnDone(Runnable r) {
        onDone = r;
    }

    public boolean isPlaying() {
        return start > 0 && System.currentTimeMillis() - start < DUR;
    }

    /** Lanza la luz. originX/Y = de dónde nace (la muesca); -1 = arriba al centro. */
    public void play(int appColor, float originX, float originY) {
        color = AuriPainter.mix(appColor | 0xFF000000, 0xFFFFF1C9, 0.35f);
        ox = originX;
        oy = originY;
        start = System.currentTimeMillis();
        for (int i = 0; i < RAYS; i++) {
            rayA[i] = -62 + 124f * i / (RAYS - 1) + (rnd.nextFloat() - 0.5f) * 8;
            rayW[i] = 3 + rnd.nextFloat() * 6;
            rayL[i] = 0.55f + rnd.nextFloat() * 0.45f;
        }
        for (int i = 0; i < STARS; i++) {
            sx[i] = rnd.nextFloat();
            sy[i] = -rnd.nextFloat() * 0.25f;
            sv[i] = 0.08f + rnd.nextFloat() * 0.22f;
            sp[i] = rnd.nextFloat() * 6.28f;
            ss[i] = 0.6f + rnd.nextFloat() * 1.1f;
        }
        setVisibility(VISIBLE);
        postInvalidateOnAnimation();
    }

    private static float ease(float x) {
        return 1 - (1 - x) * (1 - x) * (1 - x);
    }

    @Override
    protected void onDraw(Canvas c) {
        if (start == 0) return;
        float el = (System.currentTimeMillis() - start) / (float) DUR;
        if (el >= 1f) {
            start = 0;
            setVisibility(GONE);
            if (onDone != null) onDone.run();
            return;
        }
        float w = getWidth(), h = getHeight();
        float cx = ox < 0 ? w / 2f : ox, cy = oy < 0 ? 0 : oy;
        float in = Math.min(1f, el / 0.14f), out = el < 0.55f ? 1f : Math.max(0f, 1f - (el - 0.55f) / 0.45f);
        float k = ease(in) * out;

        if (haloShader == null || shaderColor != color) {
            shaderColor = color;
            haloShader = new RadialGradient(0, 0, 1f,
                    new int[]{0xFFFFFFFF, (color & 0x00FFFFFF) | 0xCC000000, (color & 0x00FFFFFF) | 0x40000000,
                            0x14B9A4FF, 0x00000000},
                    new float[]{0f, 0.12f, 0.38f, 0.7f, 1f}, Shader.TileMode.CLAMP);
            rayShader = new LinearGradient(0, 0, 0, 1f,
                    new int[]{0xE6FFFFFF, (color & 0x00FFFFFF) | 0x80000000, 0x00000000}, new float[]{0, 0.35f, 1},
                    Shader.TileMode.CLAMP);
        }

        // halo enorme
        float hr = h * (0.25f + 0.75f * ease(Math.min(1f, el / 0.6f)));
        m.setScale(hr, hr * 0.85f);
        m.postTranslate(cx, cy);
        haloShader.setLocalMatrix(m);
        halo.setShader(haloShader);
        halo.setAlpha((int) (235 * k));
        c.drawRect(0, 0, w, Math.min(h, cy + hr), halo);

        // rayos que se abren
        float open = ease(Math.min(1f, el / 0.35f));
        float sway = (float) Math.sin(el * 6.28f) * 4;
        for (int i = 0; i < RAYS; i++) {
            float L = h * rayL[i] * (0.4f + 0.6f * open);
            float half = dp(rayW[i]) * (1 + 3 * open);
            rayPath.reset();
            rayPath.moveTo(-dp(1.5f), 0);
            rayPath.lineTo(dp(1.5f), 0);
            rayPath.lineTo(half, L);
            rayPath.lineTo(-half, L);
            rayPath.close();
            m.setScale(1, L);
            rayShader.setLocalMatrix(m);
            ray.setShader(rayShader);
            ray.setAlpha((int) (120 * k * (0.6f + 0.4f * (float) Math.sin(el * 9 + i))));
            c.save();
            c.translate(cx, cy);
            c.rotate(rayA[i] * open + sway);
            c.drawPath(rayPath, ray);
            c.restore();
        }

        // ondas que se expanden desde la muesca
        for (int j = 0; j < 2; j++) {
            float e2 = el * 1.3f - j * 0.18f;
            if (e2 <= 0 || e2 >= 1) continue;
            float rr = dp(30) + e2 * w * 0.9f;
            ring.setStrokeWidth(dp(2.5f) * (1 - e2) + dp(0.5f));
            ring.setColor(j == 0 ? 0xFFFFFFFF : color);
            ring.setAlpha((int) (200 * (1 - e2) * out));
            r.set(cx - rr, cy - rr * 0.6f, cx + rr, cy + rr * 0.6f);
            c.drawOval(r, ring);
        }

        // línea de luz en el borde superior
        line.setStrokeWidth(dp(3));
        line.setColor(0xFFFFFFFF);
        line.setAlpha((int) (220 * k));
        float lw = w * 0.5f * open;
        c.drawLine(cx - lw, dp(1.5f), cx + lw, dp(1.5f), line);

        // estrellitas que caen
        for (int i = 0; i < STARS; i++) {
            float yy = (sy[i] + sv[i] * el * 3f) * h;
            float xx = sx[i] * w + (float) Math.sin(el * 5 + sp[i]) * dp(8);
            float tw = 0.5f + 0.5f * (float) Math.sin(el * 22 + sp[i]);
            int a = (int) (255 * k * tw * Math.max(0, 1 - yy / (h * 0.8f)));
            if (a <= 2 || yy < 0) continue;
            float s = dp(3) * ss[i] * (0.6f + 0.6f * tw);
            line.setColor(i % 3 == 0 ? color : 0xFFFFFFFF);
            line.setAlpha(a);
            line.setStrokeWidth(dp(1.3f));
            c.drawLine(xx - s, yy, xx + s, yy, line);
            c.drawLine(xx, yy - s, xx, yy + s, line);
            star.setColor(0xFFFFFFFF);
            star.setAlpha(a);
            c.drawCircle(xx, yy, dp(1.1f), star);
        }
        postInvalidateDelayed(33);
    }
}
