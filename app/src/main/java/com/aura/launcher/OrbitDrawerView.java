package com.aura.launcher;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.os.SystemClock;
import android.view.HapticFeedbackConstants;
import android.view.MotionEvent;
import android.view.VelocityTracker;
import android.view.View;
import android.view.ViewConfiguration;
import android.view.animation.PathInterpolator;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Calendar;
import java.util.HashMap;
import java.util.List;

/**
 * Aura 5 · tercer menú de apps, circular. Dos formas que se transforman una en otra:
 * <ul>
 * <li><b>Esfera</b>: las apps sobre un globo 3D que gira con el dedo y sigue girando por inercia; las de adelante
 * se ven grandes y nítidas, las de atrás chicas y transparentes.</li>
 * <li><b>Panal</b>: como en el reloj, burbujas en panal hexagonal; las del centro grandes y las de los bordes se
 * achican y se juntan. Se arrastra en cualquier dirección.</li>
 * </ul>
 * El botón de abajo a la derecha cambia de una a otra con una animación en la que cada burbuja vuela a su sitio.
 */
public class OrbitDrawerView extends View {
    public interface Listener {
        void onLaunch(AppInfo a, float x, float y);

        void onLong(AppInfo a, float x, float y);

        void onSettings();

        void onClose();

        void onModeChanged(int mode);

        void onSearch();
    }

    public static final int SPHERE = 0, COMB = 1;
    private static final String[] DAYS = {"domingo", "lunes", "martes", "miércoles", "jueves", "viernes", "sábado"};
    private static final String[] MONTHS = {"ene", "feb", "mar", "abr", "may", "jun", "jul", "ago", "sep", "oct", "nov", "dic"};
    private static final PathInterpolator EASE = new PathInterpolator(0.2f, 0.8f, 0.2f, 1f);
    private static final PathInterpolator MORPH = new PathInterpolator(0.65f, 0f, 0.25f, 1f);

    private final float d;
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint bp = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    private final Paint tp = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.SUBPIXEL_TEXT_FLAG);
    private final RectF r = new RectF();
    private final Path path = new Path();
    private final List<AppInfo> apps = new ArrayList<>();
    private final HashMap<String, Bitmap> icons = new HashMap<>();
    private final HashMap<String, Boolean> asked = new HashMap<>();
    private final int touchSlop, maxFling;
    private Listener listener;
    private Typeface thin, reg, clockF;

    // esfera: puntos unitarios y matriz de giro (3x3)
    private float[] ux = new float[0], uy = new float[0], uz = new float[0];
    private final float[] rot = {1, 0, 0, 0, 1, 0, 0, 0, 1};
    private float vYaw = 0.25f, vPitch = 0f; // rad/s
    // panal: coordenadas en celdas
    private float[] hx = new float[0], hy = new float[0];
    private float panX, panY, vPanX, vPanY;

    // proyección del último cuadro (para tocar)
    private float[] sx = new float[0], sy = new float[0], ss = new float[0], sz = new float[0];
    private Integer[] order = new Integer[0];

    private int mode = SPHERE;
    private float morph = 0f; // 0 esfera … 1 panal
    private long morphAt = -1, enterAt = -1, lastFrame;
    private int morphFrom = SPHERE;

    private float downX, downY, lastX, lastY;
    private boolean dragging, longFired, touching;
    private int pressed = -1;
    private long pressAt;
    private VelocityTracker vt;
    private float insetTop, insetBottom;
    private int ink = 0xFFFFFFFF;

    private final Runnable longRun = () -> {
        if (pressed < 0 || pressed >= apps.size()) return;
        longFired = true;
        performHapticFeedback(HapticFeedbackConstants.LONG_PRESS);
        if (listener != null) listener.onLong(apps.get(pressed), downX, downY);
    };

    public OrbitDrawerView(Context c) {
        super(c);
        d = c.getResources().getDisplayMetrics().density;
        Fx.init(c);
        thin = Typeface.create("sans-serif-thin", Typeface.NORMAL);
        reg = Fx.f("montserrat_500");
        if (reg == null) reg = Typeface.create("sans-serif-medium", Typeface.NORMAL);
        clockF = Typeface.create("sans-serif-medium", Typeface.NORMAL);
        ViewConfiguration vc = ViewConfiguration.get(c);
        touchSlop = vc.getScaledTouchSlop();
        maxFling = vc.getScaledMaximumFlingVelocity();
        mode = Hub.prefs(c).getInt("orbitMode", SPHERE);
        readSizes();
        morph = mode == COMB ? 1 : 0;
        setClickable(true);
        applyTheme();
    }

    /** Tamaño de los íconos y de la esfera, en porcentaje (Ajustes › Apps). */
    private float iconScale = 1f, sizeScale = 1f;

    public void readSizes() {
        android.content.SharedPreferences p = Hub.prefs(getContext());
        iconScale = Math.max(0.6f, Math.min(1.5f, p.getInt("orbIcon", 100) / 100f));
        sizeScale = Math.max(0.7f, Math.min(1.4f, p.getInt("orbSize", 100) / 100f));
        invalidate();
    }

    public void setListener(Listener l) {
        listener = l;
    }

    public void applyTheme() {
        ink = Theme.light ? 0xFF14161B : 0xFFFFFFFF;
        invalidate();
    }

    public void setInsets(float top, float bottom) {
        insetTop = top;
        insetBottom = bottom;
    }

    public int getMode() {
        return mode;
    }

    public void setApps(List<AppInfo> l) {
        apps.clear();
        apps.addAll(l);
        int n = apps.size();
        ux = new float[n];
        uy = new float[n];
        uz = new float[n];
        // reparto de Fibonacci: puntos parejos sobre la esfera
        double ga = Math.PI * (3 - Math.sqrt(5));
        for (int i = 0; i < n; i++) {
            double y = n == 1 ? 0 : 1 - (i / (double) (n - 1)) * 2;
            double rr = Math.sqrt(Math.max(0, 1 - y * y));
            double th = ga * i;
            ux[i] = (float) (Math.cos(th) * rr);
            uy[i] = (float) y;
            uz[i] = (float) (Math.sin(th) * rr);
        }
        // panal: espiral de anillos hexagonales desde el centro
        hx = new float[n];
        hy = new float[n];
        int[][] dirs = {{1, 0}, {1, -1}, {0, -1}, {-1, 0}, {-1, 1}, {0, 1}};
        int idx = 0;
        if (n > 0) {
            hx[0] = 0;
            hy[0] = 0;
            idx = 1;
        }
        for (int ring = 1; idx < n; ring++) {
            int q = -ring, rr = ring; // empieza abajo a la izquierda del anillo
            for (int side = 0; side < 6 && idx < n; side++) {
                for (int st = 0; st < ring && idx < n; st++) {
                    // axial → cartesiano (celda de ancho 1)
                    hx[idx] = (float) (q + rr / 2.0);
                    hy[idx] = (float) (rr * Math.sqrt(3) / 2.0);
                    idx++;
                    q += dirs[side][0];
                    rr += dirs[side][1];
                }
            }
        }
        sx = new float[n];
        sy = new float[n];
        ss = new float[n];
        sz = new float[n];
        order = new Integer[n];
        for (int i = 0; i < n; i++) order[i] = i;
        invalidate();
    }

    /** Entrada: las burbujas salen del centro hacia su lugar y la esfera da medio giro. */
    public void play() {
        enterAt = SystemClock.uptimeMillis();
        lastFrame = 0;
        vYaw = 1.6f;
        vPitch = 0.12f;
        panX = panY = vPanX = vPanY = 0;
        pressed = -1;
        invalidate();
    }

    public void setMode(int m, boolean animate) {
        if (m == mode) return;
        morphFrom = mode;
        mode = m;
        Hub.prefs(getContext()).edit().putInt("orbitMode", m).apply();
        if (animate) morphAt = SystemClock.uptimeMillis();
        else {
            morphAt = -1;
            morph = m == COMB ? 1 : 0;
        }
        if (listener != null) listener.onModeChanged(m);
        invalidate();
    }

    public void trim() {
        icons.clear();
        asked.clear();
    }

    private String iconKey = "";

    private Bitmap iconFor(final AppInfo a) {
        // si cambias la forma o el acabado de los íconos, las burbujas se rehacen
        final int px = (int) (72 * d * Math.max(1f, iconScale));
        String look = IconCache.shape + "#" + IconCache.style + "#" + px;
        if (!look.equals(iconKey)) {
            iconKey = look;
            icons.clear();
            asked.clear();
            shapeUnit = null;
        }
        final String k = a.key();
        Bitmap b = icons.get(k);
        if (b != null || asked.containsKey(k)) return b;
        asked.put(k, true);
        final String at = look;
        IconCache.bubble(a, px, bm -> {
            if (bm != null && at.equals(iconKey)) icons.put(k, bm);
            invalidate();
        });
        return null;
    }

    /** Contorno de la burbuja (forma elegida) en un cuadro de 1×1, para la sombra y el relleno de espera. */
    private Path shapeUnit;
    private final Path shapeTmp = new Path();
    private final android.graphics.Matrix sm = new android.graphics.Matrix();

    private Path bubblePath(float cx, float cy, float size) {
        if (shapeUnit == null) shapeUnit = IconCache.path(IconCache.bubbleShape(), 100f);
        sm.setScale(size / 100f, size / 100f);
        sm.postTranslate(cx - size / 2f, cy - size / 2f);
        shapeUnit.transform(sm, shapeTmp);
        return shapeTmp;
    }

    // ───────── geometría ─────────

    private float cx() {
        return getWidth() / 2f;
    }

    private float cy() {
        return insetTop + (getHeight() - insetTop - insetBottom) * 0.56f;
    }

    private float sphereR() {
        float base = Math.min(getWidth() * 0.4f, (getHeight() - insetTop - insetBottom) * 0.29f);
        float R = base * sizeScale;
        // grande se sale un poco por los lados, como un globo que giras con el dedo
        float max = Math.min(getWidth() * 0.6f, (getHeight() - insetTop - insetBottom) * 0.37f);
        return Math.max(base * 0.6f, Math.min(max, R));
    }

    /** Tamaño de la burbuja de adelante: deja aire entre vecinas, como en el reloj. */
    private float sphereIcon() {
        return iconAt(sphereR());
    }

    private float iconAt(float R) {
        int n = Math.max(1, apps.size());
        float gap = (float) Math.sqrt(4 * Math.PI / n) * R, s = gap * 0.6f;
        float big = Math.max(26 * d, Math.min(getWidth() * 0.15f, s)) * iconScale;
        // aunque los agrandes, las burbujas de adelante no se tapan entre sí
        return Math.max(20 * d, Math.min(big, Math.max(gap * 0.72f, 26 * d)));
    }

    private float combCell() {
        // el panal se abre un poco con íconos grandes para que no se encimen
        return Math.min(getWidth() / 4.4f, 86 * d) * iconScale;
    }

    private void rotate(float yaw, float pitch) {
        // giro sobre Y (yaw) y luego sobre X (pitch), aplicado a la matriz actual
        float cy = (float) Math.cos(yaw), sy0 = (float) Math.sin(yaw);
        float cp = (float) Math.cos(pitch), sp = (float) Math.sin(pitch);
        float[] ry = {cy, 0, sy0, 0, 1, 0, -sy0, 0, cy};
        float[] rx = {1, 0, 0, 0, cp, -sp, 0, sp, cp};
        float[] t = mul(rx, mul(ry, rot));
        System.arraycopy(t, 0, rot, 0, 9);
        // re-ortogonaliza de vez en cuando para que no se deforme con el uso
        normalize();
    }

    private static float[] mul(float[] a, float[] b) {
        float[] o = new float[9];
        for (int i = 0; i < 3; i++)
            for (int j = 0; j < 3; j++)
                o[i * 3 + j] = a[i * 3] * b[j] + a[i * 3 + 1] * b[3 + j] + a[i * 3 + 2] * b[6 + j];
        return o;
    }

    private void normalize() {
        float x0 = rot[0], x1 = rot[1], x2 = rot[2];
        float l = (float) Math.sqrt(x0 * x0 + x1 * x1 + x2 * x2);
        x0 /= l;
        x1 /= l;
        x2 /= l;
        float y0 = rot[3], y1 = rot[4], y2 = rot[5];
        float dt = x0 * y0 + x1 * y1 + x2 * y2;
        y0 -= dt * x0;
        y1 -= dt * x1;
        y2 -= dt * x2;
        l = (float) Math.sqrt(y0 * y0 + y1 * y1 + y2 * y2);
        y0 /= l;
        y1 /= l;
        y2 /= l;
        rot[0] = x0;
        rot[1] = x1;
        rot[2] = x2;
        rot[3] = y0;
        rot[4] = y1;
        rot[5] = y2;
        rot[6] = x1 * y2 - x2 * y1;
        rot[7] = x2 * y0 - x0 * y2;
        rot[8] = x0 * y1 - x1 * y0;
    }

    private static float smooth(float t) {
        t = t < 0 ? 0 : t > 1 ? 1 : t;
        return t * t * (3 - 2 * t);
    }

    private static float clamp(float v) {
        return v < 0 ? 0 : v > 1 ? 1 : v;
    }

    // ───────── dibujo ─────────

    @Override
    protected void onDraw(Canvas c) {
        int n = apps.size();
        if (getWidth() == 0) return;
        long now = SystemClock.uptimeMillis();
        float dt = lastFrame == 0 ? 0.016f : Math.min(0.05f, (now - lastFrame) / 1000f);
        lastFrame = now;
        float et = enterAt < 0 ? 10 : (now - enterAt) / 1000f;
        float enter = EASE.getInterpolation(clamp(et / 0.9f));
        if (morphAt >= 0) {
            float k = clamp((now - morphAt) / 720f);
            float m = MORPH.getInterpolation(k);
            morph = mode == COMB ? m : 1 - m;
            if (k >= 1) morphAt = -1;
        }
        boolean moving = morphAt >= 0 || et < 1.2f || touching;

        // física: inercia de la esfera y del panal
        if (!touching) {
            if (Math.abs(vYaw) > 0.0005f || Math.abs(vPitch) > 0.0005f) {
                rotate(vYaw * dt, vPitch * dt);
                float f = (float) Math.pow(0.32, dt);
                vYaw = vYaw * f + (1 - f) * 0.12f; // termina en un giro lento y constante
                vPitch *= f;
                moving |= morph < 1;
            }
            if (Math.abs(vPanX) > 1 || Math.abs(vPanY) > 1) {
                panX += vPanX * dt;
                panY += vPanY * dt;
                float f = (float) Math.pow(0.08, dt);
                vPanX *= f;
                vPanY *= f;
                moving = true;
            }
            // vuelve con resorte si se pasó del borde del panal
            float lim = combLimit();
            float len = (float) Math.hypot(panX, panY);
            if (len > lim) {
                float k = (len - lim) * (1 - (float) Math.pow(0.002, dt));
                panX -= panX / len * k;
                panY -= panY / len * k;
                moving = true;
            }
        }

        float CX = cx(), CY = cy(), R = sphereR(), base = sphereIcon(), cell = combCell();
        float W = getWidth(), H = getHeight();
        float fish = Math.min(W, H - insetTop - insetBottom) * 0.5f * sizeScale;
        for (int i = 0; i < n; i++) {
            // esfera
            float x = rot[0] * ux[i] + rot[1] * uy[i] + rot[2] * uz[i];
            float y = rot[3] * ux[i] + rot[4] * uy[i] + rot[5] * uz[i];
            float z = rot[6] * ux[i] + rot[7] * uy[i] + rot[8] * uz[i];
            float persp = 3.4f / (3.4f - z);
            float ax = CX + x * R * persp, ay = CY + y * R * persp;
            float as = base * persp * (0.5f + 0.5f * (z + 1) / 2f);
            float az = z;
            // panal con lente de ojo de pez (como el reloj)
            float px = hx[i] * cell + panX, py = hy[i] * cell + panY;
            float dist = (float) Math.hypot(px, py);
            float r0 = fish * 0.42f, edge = fish * 1.05f;
            float scale = 1f, pull = 1f;
            if (dist > r0) {
                float k = smooth((dist - r0) / (edge - r0));
                scale = 1f - 0.72f * k;
                pull = (r0 + (dist - r0) * (1 - 0.42f * k)) / dist;
            }
            float bx = CX + px * pull, by = CY + py * pull;
            float bs = cell * 0.82f * scale;
            float bz = scale * 2 - 1;
            // transición
            float m = morph;
            // las burbujas salen escalonadas en la transformación según su distancia al centro
            if (morphAt >= 0) {
                float delay = Math.min(0.35f, i / (float) Math.max(1, n) * 0.35f);
                m = mode == COMB ? clamp((morph - delay) / (1 - delay)) : 1 - clamp(((1 - morph) - delay) / (1 - delay));
            }
            float X = ax + (bx - ax) * m, Y = ay + (by - ay) * m;
            float S = as + (bs - as) * m, Z = az + (bz - az) * m;
            // entrada desde el centro
            X = CX + (X - CX) * enter;
            Y = CY + (Y - CY) * enter;
            S *= 0.4f + 0.6f * enter;
            sx[i] = X;
            sy[i] = Y;
            ss[i] = S;
            sz[i] = Z;
        }
        Arrays.sort(order, (a, b) -> Float.compare(sz[a], sz[b]));

        // halo suave detrás de la esfera
        if (morph < 1 && n > 0) {
            float a = (1 - morph) * enter;
            p.setShader(new RadialGradient(CX, CY, R * 1.5f, new int[]{Theme.light ? 0x33FFFFFF : 0x26FFFFFF, 0x00FFFFFF}, null, Shader.TileMode.CLAMP));
            p.setAlpha((int) (255 * a));
            c.drawCircle(CX, CY, R * 1.5f, p);
            p.setShader(null);
            p.setAlpha(255);
        }

        float pk = pressed >= 0 ? EASE.getInterpolation(clamp((now - pressAt) / 160f)) : 0;
        for (int oi = 0; oi < n; oi++) {
            int i = order[oi];
            float S = ss[i];
            if (S < 4 * d) continue;
            if (sx[i] < -S || sx[i] > W + S || sy[i] < -S || sy[i] > H + S) continue;
            float depth = (sz[i] + 1) / 2f; // 0 atrás … 1 adelante
            float alpha = 0.18f + 0.82f * smooth(depth);
            if (i == pressed) S *= 1f - 0.1f * pk;
            Bitmap b = iconFor(apps.get(i));
            float h = S / 2f;
            // sombra suave con la misma forma de la burbuja
            if (depth > 0.35f) {
                p.setStyle(Paint.Style.FILL);
                p.setColor(0xFF000000);
                p.setAlpha((int) (46 * alpha * depth));
                c.drawPath(bubblePath(sx[i], sy[i] + S * 0.07f, S * 0.98f), p);
            }
            if (b != null) {
                bp.setAlpha((int) (255 * alpha));
                r.set(sx[i] - h, sy[i] - h, sx[i] + h, sy[i] + h);
                c.drawBitmap(b, null, r, bp);
            } else {
                p.setColor(Theme.light ? 0xFFE6E8EE : 0xFF2A2D35);
                p.setAlpha((int) (200 * alpha));
                c.drawPath(bubblePath(sx[i], sy[i], S), p);
            }
            // las de atrás se apagan un poco hacia el color del fondo (profundidad)
            if (depth < 0.45f) {
                p.setColor(Theme.light ? 0xFFF2F3F6 : 0xFF0C1016);
                p.setAlpha((int) (110 * (0.45f - depth) / 0.45f * alpha));
                c.drawPath(bubblePath(sx[i], sy[i], S), p);
            }
            p.setAlpha(255);
        }

        // nombre de la app que tocas (o la del centro del panal)
        int focus = pressed >= 0 ? pressed : -1;
        if (focus >= 0) {
            tp.setTypeface(reg);
            tp.setTextSize(15 * d);
            tp.setTextAlign(Paint.Align.CENTER);
            tp.setColor(ink);
            tp.setAlpha((int) (255 * pk));
            tp.setShadowLayer(8 * d, 0, 2 * d, Theme.light ? 0x55FFFFFF : 0x66000000);
            c.drawText(apps.get(focus).label, sx[focus], sy[focus] + ss[focus] / 2f + 22 * d, tp);
            tp.clearShadowLayer();
        }

        // reloj y fecha arriba
        Calendar k = Calendar.getInstance();
        int hh = k.get(Calendar.HOUR_OF_DAY), mm = k.get(Calendar.MINUTE);
        if (!android.text.format.DateFormat.is24HourFormat(getContext())) hh = hh % 12 == 0 ? 12 : hh % 12;
        String time = (hh < 10 ? "0" : "") + hh + ":" + (mm < 10 ? "0" : "") + mm;
        float ty = insetTop + 70 * d - (1 - enter) * 14 * d;
        tp.setTypeface(clockF);
        tp.setTextSize(50 * d);
        tp.setTextAlign(Paint.Align.CENTER);
        tp.setColor(ink);
        tp.setAlpha((int) (255 * enter));
        tp.setShadowLayer(12 * d, 0, 2 * d, Theme.light ? 0x44FFFFFF : 0x55000000);
        c.drawText(time, W / 2f, ty, tp);
        tp.setTypeface(reg);
        tp.setTextSize(14 * d);
        tp.setLetterSpacing(0.06f);
        tp.setAlpha((int) (200 * enter));
        c.drawText(DAYS[k.get(Calendar.DAY_OF_WEEK) - 1] + ", " + k.get(Calendar.DAY_OF_MONTH) + " " + MONTHS[k.get(Calendar.MONTH)], W / 2f, ty + 26 * d, tp);
        tp.setLetterSpacing(0);
        tp.clearShadowLayer();

        // botones: ajustes (izquierda) y forma (derecha)
        float by = H - insetBottom - 44 * d;
        drawButton(c, 44 * d, by, 0, enter);
        drawButton(c, W / 2f, by, 3, enter);
        drawButton(c, W - 44 * d, by, mode == SPHERE ? 1 : 2, enter);

        if (moving || pressed >= 0 && now - pressAt < 200 || (morph < 1 && isShown())) postInvalidateOnAnimation();
    }

    private void drawButton(Canvas c, float x, float y, int kind, float a) {
        float R = 22 * d;
        p.setStyle(Paint.Style.FILL);
        p.setColor(Theme.light ? 0x99FFFFFF : 0x33FFFFFF);
        p.setAlpha((int) (p.getAlpha() * a));
        c.drawCircle(x, y, R, p);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(1.7f * d);
        p.setStrokeCap(Paint.Cap.ROUND);
        p.setColor(ink);
        p.setAlpha((int) (230 * a));
        if (kind == 0) {
            // engrane
            c.drawCircle(x, y, 4 * d, p);
            path.reset();
            for (int i = 0; i < 8; i++) {
                double an = i * Math.PI / 4;
                float c1 = (float) Math.cos(an), s1 = (float) Math.sin(an);
                c.drawLine(x + c1 * 7.5f * d, y + s1 * 7.5f * d, x + c1 * 10.5f * d, y + s1 * 10.5f * d, p);
            }
            c.drawCircle(x, y, 7.5f * d, p);
        } else if (kind == 1) {
            // cuadrícula de puntos: pasar a panal
            p.setStyle(Paint.Style.FILL);
            for (int i = -1; i <= 1; i++)
                for (int j = -1; j <= 1; j++) c.drawCircle(x + i * 6.5f * d + (j == 0 ? 3.2f * d : 0), y + j * 5.8f * d, 2.1f * d, p);
        } else if (kind == 3) {
            // lupa: buscar una app o en la web
            c.drawCircle(x - 1.8f * d, y - 1.8f * d, 6.6f * d, p);
            c.drawLine(x + 3f * d, y + 3f * d, x + 8f * d, y + 8f * d, p);
        } else {
            // globo: pasar a esfera
            c.drawCircle(x, y, 9 * d, p);
            r.set(x - 4.5f * d, y - 9 * d, x + 4.5f * d, y + 9 * d);
            c.drawOval(r, p);
            c.drawLine(x - 9 * d, y, x + 9 * d, y, p);
        }
        p.setStyle(Paint.Style.FILL);
    }

    private float combLimit() {
        int n = apps.size();
        int rings = 0, cnt = 1;
        while (cnt < n) {
            rings++;
            cnt += 6 * rings;
        }
        return Math.max(0, rings * combCell() - combCell() * 1.2f);
    }

    // ───────── toque ─────────

    private int hit(float x, float y) {
        for (int oi = order.length - 1; oi >= 0; oi--) {
            int i = order[oi];
            if (i >= ss.length) continue;
            float h = ss[i] / 2f;
            if (sz[i] < -0.15f && morph < 0.5f) continue; // las de atrás de la esfera no se tocan
            if (Math.hypot(x - sx[i], y - sy[i]) <= Math.max(h, 18 * d)) return i;
        }
        return -1;
    }

    @Override
    public boolean onTouchEvent(MotionEvent e) {
        if (vt == null) vt = VelocityTracker.obtain();
        vt.addMovement(e);
        float x = e.getX(), y = e.getY();
        switch (e.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                touching = true;
                downX = lastX = x;
                downY = lastY = y;
                dragging = false;
                longFired = false;
                vYaw = vPitch = 0;
                vPanX = vPanY = 0;
                pressed = hit(x, y);
                pressAt = SystemClock.uptimeMillis();
                if (pressed >= 0) postDelayed(longRun, 450);
                invalidate();
                return true;
            case MotionEvent.ACTION_MOVE: {
                float dx = x - lastX, dy = y - lastY;
                if (!dragging && Math.hypot(x - downX, y - downY) > touchSlop) {
                    dragging = true;
                    removeCallbacks(longRun);
                    pressed = -1;
                    getParent().requestDisallowInterceptTouchEvent(true);
                }
                if (dragging) {
                    if (morph < 0.5f) {
                        float R = Math.max(1, sphereR());
                        rotate(dx / R, -dy / R);
                    } else {
                        float lim = combLimit(), len = (float) Math.hypot(panX + dx, panY + dy);
                        float k = len > lim ? 0.4f : 1f;
                        panX += dx * k;
                        panY += dy * k;
                    }
                    lastFrame = 0;
                    invalidate();
                }
                lastX = x;
                lastY = y;
                return true;
            }
            case MotionEvent.ACTION_UP: {
                touching = false;
                removeCallbacks(longRun);
                float W = getWidth(), H = getHeight(), by = H - insetBottom - 44 * d;
                if (dragging) {
                    vt.computeCurrentVelocity(1000, maxFling);
                    if (morph < 0.5f) {
                        float R = Math.max(1, sphereR());
                        vYaw = vt.getXVelocity() / R;
                        vPitch = -vt.getYVelocity() / R;
                    } else {
                        vPanX = vt.getXVelocity();
                        vPanY = vt.getYVelocity();
                    }
                    // deslizar rápido hacia abajo desde arriba cierra
                    if (downY < insetTop + 140 * d && y - downY > 160 * d && listener != null) listener.onClose();
                } else if (!longFired) {
                    if (Math.hypot(x - 44 * d, y - by) < 30 * d) {
                        performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY);
                        if (listener != null) listener.onSettings();
                    } else if (Math.hypot(x - W / 2f, y - by) < 30 * d) {
                        performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY);
                        if (listener != null) listener.onSearch();
                    } else if (Math.hypot(x - (W - 44 * d), y - by) < 30 * d) {
                        performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK);
                        setMode(mode == SPHERE ? COMB : SPHERE, true);
                    } else if (pressed >= 0 && pressed == hit(x, y)) {
                        performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY);
                        final AppInfo a = apps.get(pressed);
                        final float lx = sx[pressed], ly = sy[pressed];
                        postDelayed(() -> {
                            if (listener != null) listener.onLaunch(a, lx, ly);
                        }, 90);
                    }
                }
                postDelayed(() -> {
                    pressed = -1;
                    invalidate();
                }, 260);
                vt.recycle();
                vt = null;
                lastFrame = 0;
                invalidate();
                return true;
            }
            case MotionEvent.ACTION_CANCEL:
                touching = false;
                removeCallbacks(longRun);
                pressed = -1;
                if (vt != null) {
                    vt.recycle();
                    vt = null;
                }
                invalidate();
                return true;
        }
        return super.onTouchEvent(e);
    }
}
