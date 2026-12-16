package com.aura.launcher;

import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.Shader;

/**
 * Acabado "Aero Glass" (estilo Windows 7): reflejo brillante curvo en la mitad de arriba,
 * dos vetas de luz en diagonal, resplandor azulado abajo y borde interior claro.
 * Se dibuja encima de cualquier forma redondeada; los degradados se rehacen solo si cambia el tamaño.
 */
final class AeroGloss {
    private final Paint gloss = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint streak = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint glow = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint inner = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path clip = new Path();
    private final Path tmp = new Path();
    private final RectF o = new RectF();
    private float kl = -1, kt = -1, kr = -1, kb = -1;
    private final float density;
    float strength = 1f;

    AeroGloss(float density) {
        this.density = density;
        inner.setStyle(Paint.Style.STROKE);
        inner.setStrokeWidth(Math.max(1f, density));
    }

    private void build(RectF r) {
        if (r.left == kl && r.top == kt && r.right == kr && r.bottom == kb) return;
        kl = r.left;
        kt = r.top;
        kr = r.right;
        kb = r.bottom;
        float h = r.height();
        gloss.setShader(new LinearGradient(0, r.top, 0, r.top + h * 0.55f,
                new int[]{0x59FFFFFF, 0x26FFFFFF, 0x0DFFFFFF}, new float[]{0f, 0.6f, 1f}, Shader.TileMode.CLAMP));
        streak.setShader(new LinearGradient(r.left, r.top, r.right, r.bottom,
                new int[]{0x00FFFFFF, 0x00FFFFFF, 0x1AFFFFFF, 0x00FFFFFF, 0x00FFFFFF, 0x12FFFFFF, 0x00FFFFFF, 0x00FFFFFF},
                new float[]{0f, 0.28f, 0.34f, 0.40f, 0.52f, 0.56f, 0.60f, 1f}, Shader.TileMode.CLAMP));
        float gr = Math.max(r.width(), h) * 0.7f;
        glow.setShader(new RadialGradient(r.centerX(), r.bottom + h * 0.15f, gr,
                new int[]{0x406FD3FF, 0x146FD3FF, 0x006FD3FF}, new float[]{0f, 0.55f, 1f}, Shader.TileMode.CLAMP));
        inner.setShader(new LinearGradient(0, r.top, 0, r.bottom, new int[]{0x8CFFFFFF, 0x1AFFFFFF, 0x0DFFFFFF, 0x40BFE9FF},
                new float[]{0f, 0.3f, 0.7f, 1f}, Shader.TileMode.CLAMP));
    }

    /** Sobre un rectángulo redondeado. */
    void draw(Canvas c, RectF r, float rad) {
        clip.reset();
        clip.addRoundRect(r, rad, rad, Path.Direction.CW);
        draw(c, clip, r, rad);
    }

    /** Sobre cualquier forma (bounds = su rectángulo). */
    void draw(Canvas c, Path shape, RectF bounds, float rad) {
        if (bounds.width() < 2 || bounds.height() < 2) return;
        build(bounds);
        int a = Math.round(255 * Math.max(0f, Math.min(1f, strength)));
        c.save();
        c.clipPath(shape);
        glow.setAlpha(a);
        c.drawRect(bounds, glow);
        streak.setAlpha(a);
        c.drawRect(bounds, streak);
        // reflejo curvo: un óvalo enorme cuyo borde inferior cruza la mitad
        float h = bounds.height(), w = bounds.width();
        o.set(bounds.left - w * 0.35f, bounds.top - h * 1.6f, bounds.right + w * 0.35f, bounds.top + h * 0.48f);
        tmp.reset();
        tmp.addOval(o, Path.Direction.CW);
        gloss.setAlpha(a);
        c.drawPath(tmp, gloss);
        c.restore();
        // borde interior luminoso
        inner.setAlpha(a);
        float i = density * 1.2f;
        o.set(bounds.left + i, bounds.top + i, bounds.right - i, bounds.bottom - i);
        if (shape == clip) c.drawRoundRect(o, Math.max(0, rad - i), Math.max(0, rad - i), inner);
        else c.drawPath(shape, inner);
    }
}
