package com.aura.launcher;

import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.LinearGradient;
import android.graphics.Outline;
import android.graphics.Paint;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.drawable.Drawable;

/**
 * Vidrio: relleno degradado translúcido, borde luminoso (más brillante arriba)
 * y un reflejo fino en el borde superior. Ventanas y tarjetas redondeadas.
 */
final class GlassDrawable extends Drawable {
    private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint rim = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint spec = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF r = new RectF();
    private float radius;
    private final float density;
    private int top, bottom;
    private int alpha = 255;
    private AeroGloss aero;
    boolean aeroOn = true;

    GlassDrawable(float radiusDp, int topColor, int bottomColor, float density) {
        this.density = density;
        radius = radiusDp * density;
        top = topColor;
        bottom = bottomColor;
        rim.setStyle(Paint.Style.STROKE);
        rim.setStrokeWidth(Math.max(1f, density));
        spec.setStyle(Paint.Style.STROKE);
        spec.setStrokeWidth(Math.max(1f, density * 1.2f));
        spec.setStrokeCap(Paint.Cap.ROUND);
    }

    /** Vidrio oscuro estándar de Aura. */
    static GlassDrawable dark(float radiusDp, float density) {
        // Aero: vidrio ahumado con un toque azul
        return new GlassDrawable(radiusDp, 0x6B2C3E5C, 0x590B1422, density);
    }

    void setColors(int topColor, int bottomColor) {
        top = topColor;
        bottom = bottomColor;
        rebuild();
        invalidateSelf();
    }

    void setRadius(float px) {
        radius = px;
        invalidateSelf();
    }

    float getRadius() {
        return radius;
    }

    @Override
    protected void onBoundsChange(Rect b) {
        rebuild();
    }

    private void rebuild() {
        Rect b = getBounds();
        if (b.isEmpty()) return;
        fill.setShader(new LinearGradient(b.left, b.top, b.right * 0.3f + b.left * 0.7f, b.bottom, top, bottom, Shader.TileMode.CLAMP));
        rim.setShader(new LinearGradient(0, b.top, 0, b.bottom, new int[]{0x66FFFFFF, 0x14FFFFFF, 0x0AFFFFFF, 0x26FFFFFF},
                new float[]{0, 0.35f, 0.75f, 1}, Shader.TileMode.CLAMP));
        spec.setShader(new LinearGradient(b.left, 0, b.right, 0, new int[]{0x00FFFFFF, 0x8CFFFFFF, 0x00FFFFFF}, null,
                Shader.TileMode.CLAMP));
    }

    @Override
    public void draw(Canvas c) {
        Rect b = getBounds();
        float half = rim.getStrokeWidth() / 2f;
        r.set(b.left + half, b.top + half, b.right - half, b.bottom - half);
        float rad = Math.min(radius, Math.min(r.width(), r.height()) / 2f);
        fill.setAlpha(alpha);
        c.drawRoundRect(r, rad, rad, fill);
        rim.setAlpha(alpha);
        c.drawRoundRect(r, rad, rad, rim);
        spec.setAlpha((int) (alpha * 0.9f));
        float inset = rad + 2 * density;
        if (r.width() > inset * 2) c.drawLine(r.left + inset, r.top + density * 0.8f, r.right - inset, r.top + density * 0.8f, spec);
        if (aeroOn) {
            if (aero == null) aero = new AeroGloss(density);
            aero.strength = alpha / 255f;
            aero.draw(c, r, rad);
        }
    }

    @Override
    public void getOutline(Outline o) {
        Rect b = getBounds();
        o.setRoundRect(b, Math.min(radius, Math.min(b.width(), b.height()) / 2f));
        o.setAlpha(0.6f);
    }

    @Override
    public void setAlpha(int a) {
        alpha = a;
        invalidateSelf();
    }

    @Override
    public void setColorFilter(ColorFilter cf) {
    }

    @Override
    public int getOpacity() {
        return PixelFormat.TRANSLUCENT;
    }
}
