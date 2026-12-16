package com.aura.launcher;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.SweepGradient;
import android.graphics.Matrix;
import android.graphics.Typeface;
import android.view.GestureDetector;
import android.view.MotionEvent;
import android.view.View;

/** Fila de anillos: RAM, almacenamiento, batería y temperatura. Un solo View (liviano). */
public class GaugeRowView extends View {
    public interface Listener {
        void onGauge(int i);
    }

    static final int N = 4;
    final String[] label = new String[N], value = new String[N], sub = new String[N];
    final float[] target = new float[N], shown = new float[N];
    final int[] color = new int[N], color2 = new int[N];
    private final Paint track = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint arc = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint big = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint lab = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint subP = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF r = new RectF();
    private final Matrix m = new Matrix();
    private final SweepGradient[] sweeps = new SweepGradient[N];
    private Listener listener;
    private final GestureDetector gd;
    private float glowT;

    public GaugeRowView(Context c) {
        super(c);
        track.setStyle(Paint.Style.STROKE);
        track.setColor(0x1FFFFFFF);
        arc.setStyle(Paint.Style.STROKE);
        arc.setStrokeCap(Paint.Cap.ROUND);
        big.setColor(0xFFF4F6FA);
        big.setTextAlign(Paint.Align.CENTER);
        big.setTypeface(Typeface.create(Typeface.SANS_SERIF, 400, false));
        lab.setColor(0x80F4F6FA);
        lab.setTextAlign(Paint.Align.CENTER);
        lab.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        lab.setLetterSpacing(0.14f);
        subP.setColor(0x59F4F6FA);
        subP.setTextAlign(Paint.Align.CENTER);
        for (int i = 0; i < N; i++) {
            label[i] = "";
            value[i] = "--";
            sub[i] = "";
            color[i] = 0xFF5CF2B0;
            color2[i] = 0xFF7AA2FF;
        }
        gd = new GestureDetector(c, new GestureDetector.SimpleOnGestureListener() {
            @Override
            public boolean onDown(MotionEvent e) {
                return true;
            }

            @Override
            public boolean onSingleTapUp(MotionEvent e) {
                int i = (int) (e.getX() / Math.max(1, getWidth()) * N);
                if (listener != null && i >= 0 && i < N) {
                    performHapticFeedback(android.view.HapticFeedbackConstants.CONTEXT_CLICK);
                    listener.onGauge(i);
                }
                return true;
            }
        });
    }

    private float dp(float v) {
        return v * getResources().getDisplayMetrics().density;
    }

    public void setListener(Listener l) {
        listener = l;
    }

    /** Modo sobrio: anillos en tono acero; solo las alertas (rojo/naranja) conservan color. */
    static boolean calm = true;
    /** Avisa cada vez que cambia un valor (para la línea de datos minimalista del inicio). */
    Runnable onSet;

    private static boolean alert(int c) {
        float[] h = new float[3];
        android.graphics.Color.colorToHSV(c, h);
        return h[1] > 0.45f && (h[0] < 28 || h[0] > 340);
    }

    /** Acento unificado de los 4 anillos (cambia con el modo: normal, juego, música…). */
    private int accent = 0xFFDCE2EC;
    private final float[] pulse = new float[N];

    public void setAccent(int a) {
        if (accent == a) return;
        accent = a;
        for (int i = 0; i < N; i++) {
            sweeps[i] = null;
            if (calm && !alert(color[i])) {
                color[i] = a;
                color2[i] = AuriPainter.mix(a, 0xFF000000, 0.45f);
            }
        }
        invalidate();
    }

    public void set(int i, String lbl, float frac, String val, String s, int c1, int c2) {
        boolean al = alert(c1);
        if (calm && !al) {
            c1 = accent;
            c2 = AuriPainter.mix(accent, 0xFF000000, 0.45f);
        }
        if (value[i] != null && !value[i].equals(val) && !"--".equals(value[i])) pulse[i] = 1f;
        label[i] = lbl;
        target[i] = Math.max(0, Math.min(1, frac));
        value[i] = val;
        if (onSet != null) onSet.run();
        sub[i] = s;
        if (color[i] != c1 || color2[i] != c2) sweeps[i] = null;
        color[i] = c1;
        color2[i] = c2;
        postInvalidateOnAnimation();
    }

    /** Vuelve a llenar los anillos desde cero (animación al volver al inicio). */
    public void replay() {
        for (int i = 0; i < N; i++) shown[i] = 0;
        postInvalidateOnAnimation();
    }

    @Override
    public boolean onTouchEvent(MotionEvent e) {
        return gd.onTouchEvent(e);
    }

    @Override
    protected void onMeasure(int wm, int hm) {
        setMeasuredDimension(MeasureSpec.getSize(wm), (int) dp(90));
    }

    /** Achica el texto si no cabe en su columna (nada de textos montados). */
    private static void fit(Paint p, String s, float max, float base) {
        p.setTextSize(base);
        if (s == null || s.isEmpty()) return;
        float w = p.measureText(s);
        if (w > max && max > 0) p.setTextSize(Math.max(base * 0.62f, base * max / w));
    }

    @Override
    protected void onDraw(Canvas c) {
        float w = getWidth() / (float) N;
        float R = Math.min(w * 0.3f, dp(21));
        float sw = dp(3.2f);
        track.setStrokeWidth(sw);
        arc.setStrokeWidth(sw);
        lab.setTextSize(dp(9));
        subP.setTextSize(dp(8.5f));
        boolean again = false;
        for (int i = 0; i < N; i++) {
            float cx = w * i + w / 2f, cy = dp(6) + R + sw;
            shown[i] += (target[i] - shown[i]) * 0.08f;
            if (Math.abs(target[i] - shown[i]) > 0.002f) again = true;
            // pulso suave cuando cambia el valor (sin animación continua)
            if (pulse[i] > 0) {
                pulse[i] = Math.max(0, pulse[i] - 0.035f);
                again = true;
            }
            track.setColor(0x1AFFFFFF);
            c.drawCircle(cx, cy, R, track);
            if (pulse[i] > 0) {
                track.setColor(((int) (pulse[i] * 70) << 24) | (color[i] & 0x00FFFFFF));
                float pr = R + sw * 0.5f + dp(4) * (1 - pulse[i]);
                track.setStrokeWidth(dp(1));
                c.drawCircle(cx, cy, pr, track);
                track.setStrokeWidth(sw);
            }
            if (sweeps[i] == null) sweeps[i] = new SweepGradient(0, 0, new int[]{color2[i], color[i], color[i]}, new float[]{0, 0.6f, 1});
            m.setRotate(-90);
            m.postTranslate(cx, cy);
            sweeps[i].setLocalMatrix(m);
            arc.setShader(sweeps[i]);
            r.set(cx - R, cy - R, cx + R, cy + R);
            c.drawArc(r, -90, Math.max(2, 360 * shown[i]), false, arc);
            fit(big, value[i], R * 1.62f, dp(12));
            big.setAlpha(240);
            c.drawText(value[i], cx, cy - (big.ascent() + big.descent()) / 2, big);
            fit(lab, label[i], w - dp(4), dp(9));
            c.drawText(label[i], cx, cy + R + sw + dp(13), lab);
            if (sub[i] != null && !sub[i].isEmpty()) {
                fit(subP, sub[i], w - dp(4), dp(8.5f));
                c.drawText(sub[i], cx, cy + R + sw + dp(24), subP);
            }
        }
        if (again) postInvalidateOnAnimation();
    }
}
