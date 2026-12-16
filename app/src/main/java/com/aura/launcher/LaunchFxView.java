package com.aura.launcher;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffXfermode;
import android.graphics.RadialGradient;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Shader;
import android.view.MotionEvent;
import android.view.View;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Efectos al abrir apps:
 *  - luces detrás del ícono al presionar (modo "glow", va detrás de la pantalla de inicio)
 *  - la pantalla se quema como en Linux (Compiz) o se desintegra en pedacitos (modo "top", encima de todo)
 */
public class LaunchFxView extends View {
    static final int FIRE = 0, DISSOLVE = 1;

    static class Burst {
        float x, y;
        int color;
        long start;
        boolean big;
    }

    static class Spark {
        float x, y, vx, vy, life, size;
        int color;
    }

    private final List<Burst> bursts = new ArrayList<>();
    private final List<Spark> sparks = new ArrayList<>();
    private final Paint gp = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint ray = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint cellP = new Paint(Paint.FILTER_BITMAP_FLAG);
    private final Paint ember = new Paint();
    private final Paint clear = new Paint();
    private final Paint sparkP = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Rect src = new Rect();
    private final RectF dst = new RectF();
    private final Random rnd = new Random();

    private Bitmap snap;
    private int mode;
    private long fxStart;
    private long fxDur;
    private int cols, rows;
    private float cs;
    private float[] start, vx, vy, rot;
    private Runnable done;
    private boolean fxRunning;

    public LaunchFxView(Context c) {
        super(c);
        clear.setXfermode(new PorterDuffXfermode(PorterDuff.Mode.CLEAR));
        ray.setStyle(Paint.Style.STROKE);
        ray.setStrokeCap(Paint.Cap.ROUND);
    }

    private float dp(float v) {
        return v * getResources().getDisplayMetrics().density;
    }

    public boolean isRunning() {
        return fxRunning;
    }

    /** Destello de luz detrás de un punto (coordenadas de esta vista). */
    public void burst(float x, float y, int color, boolean big) {
        Burst b = new Burst();
        b.x = x;
        b.y = y;
        b.color = color;
        b.big = big;
        b.start = System.currentTimeMillis();
        bursts.add(b);
        postInvalidateOnAnimation();
    }

    public void run(Bitmap bm, int m, float ox, float oy, Runnable onDone) {
        snap = bm;
        mode = m;
        done = onDone;
        fxRunning = true;
        fxStart = System.currentTimeMillis();
        int w = bm.getWidth(), h = bm.getHeight();
        cs = mode == FIRE ? dp(9) : dp(16);
        cols = (int) Math.ceil(w / cs);
        rows = (int) Math.ceil(h / cs);
        int n = cols * rows;
        start = new float[n];
        vx = new float[n];
        vy = new float[n];
        rot = new float[n];
        float maxD = (float) Math.hypot(Math.max(ox, w - ox), Math.max(oy, h - oy));
        for (int r = 0; r < rows; r++) {
            for (int c = 0; c < cols; c++) {
                int i = r * cols + c;
                float cx = (c + 0.5f) * cs, cy = (r + 0.5f) * cs;
                if (mode == FIRE) {
                    // arde de abajo hacia arriba con bordes irregulares
                    float noise = (float) (Math.sin(c * 0.55) * 0.05 + Math.sin(c * 1.7 + r * 0.3) * 0.03);
                    start[i] = (1f - cy / h) * 0.62f + noise + rnd.nextFloat() * 0.12f;
                } else {
                    float dx = cx - ox, dy = cy - oy;
                    float d = (float) Math.hypot(dx, dy);
                    start[i] = d / maxD * 0.45f + rnd.nextFloat() * 0.18f;
                    float len = Math.max(1, d);
                    float sp = dp(60) + rnd.nextFloat() * dp(140);
                    vx[i] = dx / len * sp + (rnd.nextFloat() - 0.5f) * dp(60);
                    vy[i] = dy / len * sp + (rnd.nextFloat() - 0.5f) * dp(60) - dp(40);
                    rot[i] = (rnd.nextFloat() - 0.5f) * 220;
                }
            }
        }
        fxDur = mode == FIRE ? 820 : 640;
        sparks.clear();
        postInvalidateOnAnimation();
    }

    public void stop() {
        fxRunning = false;
        snap = null;
        sparks.clear();
        invalidate();
    }

    @Override
    public boolean onTouchEvent(MotionEvent e) {
        return fxRunning; // bloquea toques mientras se quema
    }

    @Override
    protected void onDraw(Canvas c) {
        long now = System.currentTimeMillis();
        boolean again = false;

        // destellos
        for (int i = bursts.size() - 1; i >= 0; i--) {
            Burst b = bursts.get(i);
            float d = b.big ? 650f : 480f;
            float k = (now - b.start) / d;
            if (k >= 1) {
                bursts.remove(i);
                continue;
            }
            again = true;
            float ease = 1 - (1 - k) * (1 - k) * (1 - k);
            float R = dp(b.big ? 150 : 70) * (0.35f + 0.65f * ease);
            int a = (int) (255 * (1 - k));
            int c0 = (b.color & 0x00FFFFFF) | (Math.min(255, (int) (a * 0.9f)) << 24);
            int c1 = (b.color & 0x00FFFFFF) | ((int) (a * 0.35f) << 24);
            gp.setShader(new RadialGradient(b.x, b.y, R, new int[]{c0, c1, 0x00000000}, new float[]{0f, 0.45f, 1f}, Shader.TileMode.CLAMP));
            c.drawCircle(b.x, b.y, R, gp);
            // rayos de luz
            ray.setColor(Color.WHITE);
            ray.setAlpha((int) (a * 0.55f));
            ray.setStrokeWidth(dp(2));
            int nr = b.big ? 12 : 8;
            for (int j = 0; j < nr; j++) {
                double ang = j * Math.PI * 2 / nr + k * 1.2;
                float r0 = R * 0.35f, r1 = R * (0.55f + 0.35f * ease);
                c.drawLine(b.x + (float) Math.cos(ang) * r0, b.y + (float) Math.sin(ang) * r0,
                        b.x + (float) Math.cos(ang) * r1, b.y + (float) Math.sin(ang) * r1, ray);
            }
        }

        // pantalla que se quema / desintegra
        if (fxRunning && snap != null) {
            float p = (now - fxStart) / (float) fxDur;
            if (mode == FIRE) drawFire(c, p);
            else drawDissolve(c, p);
            again = true;
            if (p >= (mode == FIRE ? 1.02f : 1.12f)) {
                fxRunning = false;
                snap = null;
                Runnable d = done;
                done = null;
                if (d != null) d.run();
            }
        }

        // chispas
        for (int i = sparks.size() - 1; i >= 0; i--) {
            Spark s = sparks.get(i);
            s.life -= 0.03f;
            if (s.life <= 0) {
                sparks.remove(i);
                continue;
            }
            s.x += s.vx;
            s.y += s.vy;
            s.vy -= dp(0.04f);
            s.vx += (rnd.nextFloat() - 0.5f) * dp(0.3f);
            sparkP.setColor(s.color);
            sparkP.setAlpha((int) (255 * s.life));
            c.drawCircle(s.x, s.y, s.size * (0.5f + s.life * 0.5f), sparkP);
            again = true;
        }

        if (again) postInvalidateOnAnimation();
    }

    private void drawFire(Canvas c, float p) {
        int w = snap.getWidth(), h = snap.getHeight();
        int sc = c.saveLayer(0, 0, w, h, null);
        c.drawBitmap(snap, 0, 0, null);
        float burnLen = 0.16f;
        for (int r = 0; r < rows; r++) {
            for (int col = 0; col < cols; col++) {
                int i = r * cols + col;
                float local = (p - start[i]) / burnLen;
                if (local <= 0) continue;
                float x = col * cs, y = r * cs;
                if (local >= 1) {
                    c.drawRect(x, y, x + cs, y + cs, clear);
                    continue;
                }
                int col1;
                if (local < 0.3f) col1 = lerp(0xFFFFF2B0, 0xFFFFA62B, local / 0.3f);
                else if (local < 0.65f) col1 = lerp(0xFFFFA62B, 0xFFE0300B, (local - 0.3f) / 0.35f);
                else col1 = lerp(0xFFE0300B, 0xFF1A0500, (local - 0.65f) / 0.35f);
                ember.setColor(col1);
                ember.setAlpha((int) (235 * Math.min(1f, local * 4)));
                c.drawRect(x, y, x + cs, y + cs, ember);
                if (local < 0.35f && rnd.nextFloat() < 0.05f && sparks.size() < 260) {
                    Spark s = new Spark();
                    s.x = x + rnd.nextFloat() * cs;
                    s.y = y;
                    s.vx = (rnd.nextFloat() - 0.5f) * dp(1.2f);
                    s.vy = -dp(1.5f) - rnd.nextFloat() * dp(3f);
                    s.life = 0.6f + rnd.nextFloat() * 0.4f;
                    s.size = dp(1.2f) + rnd.nextFloat() * dp(1.8f);
                    s.color = rnd.nextBoolean() ? 0xFFFFC34D : 0xFFFF6A1A;
                    sparks.add(s);
                }
            }
        }
        c.restoreToCount(sc);
    }

    private void drawDissolve(Canvas c, float p) {
        float pieceLen = 0.45f;
        for (int r = 0; r < rows; r++) {
            for (int col = 0; col < cols; col++) {
                int i = r * cols + col;
                float local = (p - start[i]) / pieceLen;
                if (local >= 1) continue;
                int x = (int) (col * cs), y = (int) (r * cs);
                src.set(x, y, (int) Math.min(snap.getWidth(), x + cs), (int) Math.min(snap.getHeight(), y + cs));
                if (local <= 0) {
                    dst.set(src);
                    cellP.setAlpha(255);
                    c.drawBitmap(snap, src, dst, cellP);
                    continue;
                }
                float e = local * local;
                float s = 1 - local * 0.6f;
                float px = x + cs / 2 + vx[i] * e, py = y + cs / 2 + vy[i] * e;
                c.save();
                c.translate(px, py);
                c.rotate(rot[i] * local);
                c.scale(s, s);
                dst.set(-cs / 2, -cs / 2, cs / 2, cs / 2);
                cellP.setAlpha((int) (255 * (1 - local)));
                c.drawBitmap(snap, src, dst, cellP);
                c.restore();
            }
        }
    }

    static int lerp(int a, int b, float f) {
        f = Math.max(0, Math.min(1, f));
        return Color.argb(
                (int) (Color.alpha(a) + (Color.alpha(b) - Color.alpha(a)) * f),
                (int) (Color.red(a) + (Color.red(b) - Color.red(a)) * f),
                (int) (Color.green(a) + (Color.green(b) - Color.green(a)) * f),
                (int) (Color.blue(a) + (Color.blue(b) - Color.blue(a)) * f));
    }
}
