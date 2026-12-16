package com.aura.launcher;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.SweepGradient;
import android.graphics.Typeface;
import android.text.TextUtils;
import android.view.MotionEvent;
import android.view.View;

/**
 * Barra de la IA abajo: cápsula de cristal translúcido.
 * Estados: reposo (consumo de datos o frase), escuchando (onda que sigue tu voz),
 * procesando (anillo girando y puntos) y respondiendo (tu pregunta aparece y se envía a la IA).
 */
public class AiBarView extends View {
    static final int IDLE = 0, LISTENING = 1, PROCESSING = 2, RESPONDING = 3;

    private AeroGloss aero;

    public interface Listener {
        void onAsk();

        void onMic();

        /** Mantener el micrófono: asistente de voz del sistema (comportamiento anterior). */
        void onMicLong();
    }

    private final Paint bg = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint stroke = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint orb = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint txt = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint wave = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint mic = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint ringP = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF r = new RectF();
    private final Path p = new Path();
    private final Matrix m = new Matrix();
    private SweepGradient sg;
    private float t;
    private long lastMs;
    private boolean running;
    private String label = "Pregúntale a Claude…";
    private Listener listener;
    private float press;
    private boolean pressMic, longFired;
    // consumo de datos de las IA (si está, reemplaza la frase en reposo)
    private String usageTitle;
    private String[] uNames = new String[0], uVals = new String[0];
    private int[] uCols = new int[0];
    private final Paint small = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint val = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint dotP = new Paint(Paint.ANTI_ALIAS_FLAG);

    // estados de voz
    private int state = IDLE;
    private float level, levelShown, stateA;
    private long stateAt;
    private String transcript = "";
    private int accent = 0xFF7AA2FF;
    private final Runnable longMic = () -> {
        if (pressMic && listener != null) {
            longFired = true;
            performHapticFeedback(android.view.HapticFeedbackConstants.LONG_PRESS);
            listener.onMicLong();
        }
    };

    /** Muestra el consumo: título pequeño y luego "● Claude 24 MB   ● ChatGPT 3 MB". title null = volver a la frase. */
    public void setUsage(String title, String[] names, String[] vals, int[] cols) {
        usageTitle = title;
        uNames = names == null ? new String[0] : names;
        uVals = vals == null ? new String[0] : vals;
        uCols = cols == null ? new int[0] : cols;
        invalidate();
    }

    public AiBarView(Context c) {
        super(c);
        bg.setColor(0x4D0C121C); // cristal ahumado, sin exceso de brillo
        stroke.setStyle(Paint.Style.STROKE);
        stroke.setStrokeWidth(dp(0.8f));
        stroke.setColor(0x1AFFFFFF);
        txt.setColor(0xA6F4F6FA);
        txt.setTextSize(dp(14));
        txt.setTypeface(Typeface.create(Typeface.SANS_SERIF, 350, false));
        small.setColor(0x73F4F6FA);
        small.setTextSize(dp(9.5f));
        small.setLetterSpacing(0.14f);
        small.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        val.setColor(0xF2F4F6FA);
        val.setTextSize(dp(13));
        val.setTypeface(Typeface.create(Typeface.SANS_SERIF, 400, false));
        wave.setStyle(Paint.Style.STROKE);
        wave.setStrokeCap(Paint.Cap.ROUND);
        wave.setStrokeWidth(dp(2));
        mic.setColor(0xD9F4F6FA);
        mic.setStyle(Paint.Style.STROKE);
        mic.setStrokeWidth(dp(1.6f));
        mic.setStrokeCap(Paint.Cap.ROUND);
        ringP.setStyle(Paint.Style.STROKE);
        ringP.setStrokeCap(Paint.Cap.ROUND);
        ringP.setStrokeWidth(dp(1.8f));
    }

    private float dp(float v) {
        return v * getResources().getDisplayMetrics().density;
    }

    public void setLabel(String l) {
        label = l;
        invalidate();
    }

    public void setListener(Listener l) {
        listener = l;
    }

    public void setRunning(boolean run) {
        running = run;
        if (run) postInvalidateOnAnimation();
    }

    public void setAccent(int a) {
        accent = a;
        invalidate();
    }

    public int getState() {
        return state;
    }

    public void setState(int s) {
        if (state == s) return;
        state = s;
        stateAt = System.currentTimeMillis();
        stateA = 0;
        if (s == IDLE) {
            level = 0;
            transcript = "";
        }
        postInvalidateOnAnimation();
    }

    /** Volumen de la voz (0..1) mientras escucha. */
    public void setLevel(float l) {
        level = Math.max(0, Math.min(1, l));
    }

    /** Lo que va entendiendo / lo que se envía. */
    public void setTranscript(String s) {
        transcript = s == null ? "" : s;
        invalidate();
    }

    @Override
    public boolean onTouchEvent(MotionEvent e) {
        switch (e.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                press = 1;
                pressMic = e.getX() > getWidth() - dp(60);
                longFired = false;
                if (pressMic) postDelayed(longMic, 500);
                invalidate();
                return true;
            case MotionEvent.ACTION_UP:
                press = 0;
                removeCallbacks(longMic);
                if (!longFired) {
                    performHapticFeedback(android.view.HapticFeedbackConstants.CONTEXT_CLICK);
                    if (listener != null) {
                        if (pressMic) listener.onMic();
                        else listener.onAsk();
                    }
                    performClick();
                }
                pressMic = false;
                invalidate();
                return true;
            case MotionEvent.ACTION_CANCEL:
                press = 0;
                pressMic = false;
                removeCallbacks(longMic);
                invalidate();
                return true;
        }
        return super.onTouchEvent(e);
    }

    @Override
    public boolean performClick() {
        return super.performClick();
    }

    @Override
    protected void onDraw(Canvas c) {
        float w = getWidth(), h = getHeight();
        float rad = h / 2f;
        float s = 1 - press * 0.025f;
        stateA = Math.min(1f, stateA + 0.07f);
        levelShown += (level - levelShown) * 0.25f;
        boolean active = state != IDLE;
        c.save();
        c.scale(s, s, w / 2, h / 2);
        r.set(dp(1), dp(1), w - dp(1), h - dp(1));
        c.drawRoundRect(r, rad, rad, bg);
        c.drawRoundRect(r, rad, rad, stroke);
        if (aero == null) {
            aero = new AeroGloss(getResources().getDisplayMetrics().density);
            aero.strength = 0.25f;
        }
        aero.draw(c, r, rad);

        // orbe
        float ox = rad, oy = h / 2f;
        float breathe = state == LISTENING ? 0.1f + levelShown * 0.45f : 0.08f * (float) Math.sin(t * 1.6);
        float orr = dp(7.5f) * (1 + breathe);
        if (sg == null) sg = new SweepGradient(0, 0, new int[]{0xFF5CF2B0, 0xFF7AA2FF, 0xFFC08BFF, 0xFFFF8FB1, 0xFF5CF2B0}, null);
        m.setRotate(t * (state == PROCESSING ? 360 : 60));
        m.postTranslate(ox, oy);
        sg.setLocalMatrix(m);
        orb.setShader(sg);
        orb.setAlpha(230);
        c.drawCircle(ox, oy, orr, orb);
        orb.setAlpha(state == LISTENING ? 40 + (int) (levelShown * 80) : 34);
        c.drawCircle(ox, oy, orr * 1.6f, orb);
        if (state == PROCESSING) {
            // anillo que gira alrededor del orbe
            ringP.setColor(0xE6FFFFFF);
            float rr = orr + dp(5);
            r.set(ox - rr, oy - rr, ox + rr, oy + rr);
            c.drawArc(r, t * 300, 90, false, ringP);
        }

        float tx = rad + dp(16);
        float maxX = w - rad * 2 - dp(6);
        if (state == LISTENING) {
            String head = transcript.isEmpty() ? "Te escucho…" : transcript;
            drawFaded(c, head, tx, maxX, h);
            // onda que sigue la voz, abajo
            float x0 = tx, x1 = maxX, span = x1 - x0;
            if (span > 0) {
                wave.setShader(new LinearGradient(x0, 0, x1, 0, new int[]{0x00FFFFFF, (accent & 0x00FFFFFF) | 0xCC000000, 0x00FFFFFF}, null, Shader.TileMode.CLAMP));
                p.reset();
                float yb = h - dp(8), amp = dp(1.2f) + levelShown * dp(5);
                for (float x = x0; x <= x1; x += dp(3)) {
                    float k = (x - x0) / span;
                    float y = yb + (float) Math.sin(k * 22 + t * 9) * amp * (float) Math.sin(k * Math.PI);
                    if (x == x0) p.moveTo(x, y);
                    else p.lineTo(x, y);
                }
                c.drawPath(p, wave);
            }
        } else if (state == PROCESSING) {
            txt.setAlpha(170);
            float ty = h / 2f - (txt.descent() + txt.ascent()) / 2f;
            String th = "Procesando";
            c.drawText(th, tx, ty, txt);
            float dx = tx + txt.measureText(th) + dp(6);
            for (int i = 0; i < 3; i++) {
                float a = (float) Math.max(0, Math.sin(t * 6 - i * 0.7));
                dotP.setColor(0xFFF4F6FA);
                dotP.setAlpha((int) (70 + 185 * a));
                c.drawCircle(dx + i * dp(8), h / 2f + dp(1) - a * dp(3), dp(2.2f), dotP);
            }
        } else if (state == RESPONDING) {
            // la pregunta se revela con un barrido de luz
            String q = transcript.isEmpty() ? "Abriendo…" : "“" + transcript + "”";
            float ty = h / 2f - (txt.descent() + txt.ascent()) / 2f;
            CharSequence fit = TextUtils.ellipsize(q, new android.text.TextPaint(txt), maxX - tx, TextUtils.TruncateAt.END);
            String fs = fit.toString();
            float tw = txt.measureText(fs);
            float prog = Math.min(1f, (System.currentTimeMillis() - stateAt) / 700f);
            txt.setAlpha(235);
            c.save();
            c.clipRect(tx, 0, tx + tw * prog + dp(2), h);
            c.drawText(fs, tx, ty, txt);
            c.restore();
            float sx = tx + tw * ((t * 0.6f) % 1.4f);
            wave.setShader(new LinearGradient(sx - dp(30), 0, sx + dp(30), 0, new int[]{0x00FFFFFF, 0x66FFFFFF, 0x00FFFFFF}, null, Shader.TileMode.CLAMP));
            c.drawLine(tx, h - dp(8), tx + tw, h - dp(8), wave);
        } else if (usageTitle != null && uNames.length > 0) {
            c.drawText(usageTitle, tx, h * 0.38f, small);
            float x = tx, yb = h * 0.76f;
            for (int i = 0; i < uNames.length; i++) {
                dotP.setColor(i < uCols.length ? uCols[i] : 0xFF5CF2B0);
                dotP.setAlpha(220);
                c.drawCircle(x + dp(3), yb - dp(4.5f), dp(3), dotP);
                x += dp(10);
                String nm = uNames[i] + " ";
                val.setColor(0x99F4F6FA);
                if (x + val.measureText(nm) > maxX) break;
                c.drawText(nm, x, yb, val);
                x += val.measureText(nm);
                String v = i < uVals.length ? uVals[i] : "";
                val.setColor(0xF2FFFFFF);
                c.drawText(v, x, yb, val);
                x += val.measureText(v) + dp(14);
            }
        } else {
            txt.setAlpha(166);
            float ty = h / 2f - (txt.descent() + txt.ascent()) / 2f;
            c.drawText(label, tx, ty, txt);
        }

        // micrófono (con halo cuando escucha)
        float mx = w - rad - dp(4), my = h / 2f;
        if (state == LISTENING) {
            dotP.setColor(accent);
            dotP.setAlpha(60 + (int) (levelShown * 90));
            c.drawCircle(mx, my, dp(15) + levelShown * dp(4), dotP);
        } else if (pressMic) {
            dotP.setColor(0x26FFFFFF);
            c.drawCircle(mx, my, dp(16), dotP);
        }
        r.set(mx - dp(4), my - dp(9), mx + dp(4), my + dp(3));
        c.drawRoundRect(r, dp(4), dp(4), mic);
        p.reset();
        p.moveTo(mx - dp(7), my - dp(1));
        p.quadTo(mx - dp(7), my + dp(7), mx, my + dp(7));
        p.quadTo(mx + dp(7), my + dp(7), mx + dp(7), my - dp(1));
        c.drawPath(p, mic);
        c.drawLine(mx, my + dp(7), mx, my + dp(10), mic);
        c.restore();

        long nowMs = System.currentTimeMillis();
        if (lastMs != 0) t += Math.min(0.2f, (nowMs - lastMs) / 1000f);
        lastMs = nowMs;
        // en reposo ~8 fps (solo respira el orbe); con voz, fluido
        if (active || press > 0) postInvalidateOnAnimation();
        else if (running && isShown()) postInvalidateDelayed(200);
    }

    private void drawFaded(Canvas c, String s, float x, float maxX, float h) {
        txt.setAlpha(230);
        CharSequence fit = TextUtils.ellipsize(s, new android.text.TextPaint(txt), maxX - x, TextUtils.TruncateAt.START);
        float ty = h / 2f - (txt.descent() + txt.ascent()) / 2f - dp(3);
        c.drawText(fit.toString(), x, ty, txt);
    }
}
