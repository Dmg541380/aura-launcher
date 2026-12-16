package com.aura.launcher;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapShader;
import android.graphics.Canvas;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.text.TextPaint;
import android.text.TextUtils;
import android.view.GestureDetector;
import android.view.HapticFeedbackConstants;
import android.view.MotionEvent;
import android.view.View;

/**
 * Widgets estilo Pixel (Material You) para la parte de abajo del inicio:
 * izquierda "Batería" (teléfono + audífonos conectados), derecha "De un vistazo"
 * (música sonando con controles, o clima + próxima alarma). Colores tonales del sistema.
 */
public class PixelWidgetsView extends View {
    public interface Listener {
        void onBattery();

        void onGlance();

        void onWeather();

        void onPlayPause();

        void onNext();
    }

    // datos reales (los pone MainActivity)
    private int batt = -1;
    private boolean charging;
    private String audioDev;
    private String mTitle, mArtist;
    private boolean mPlaying;
    private Bitmap mArt;
    private String alarm;
    private String dateLine = "";
    private String hint;           // "Toca para abrir Spotify" en modo música
    private int wTemp = Integer.MIN_VALUE, wCode = -1;
    private String wDesc;
    private boolean weatherOff = true;

    // paleta tonal
    private int surface = 0xF21F2430, container = 0xFF3A4A6B, onSurface = 0xFFE8ECF6, onVariant = 0xB3C9D0E0,
            accent = 0xFFB4C8F5, onAccent = 0xFF14233F;

    private final Paint card = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint line = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final TextPaint big = new TextPaint(Paint.ANTI_ALIAS_FLAG);
    private final TextPaint mid = new TextPaint(Paint.ANTI_ALIAS_FLAG);
    private final TextPaint sm = new TextPaint(Paint.ANTI_ALIAS_FLAG);
    private final Paint art = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    private final RectF r = new RectF(), left = new RectF(), right = new RectF();
    private final RectF playR = new RectF(), nextR = new RectF();
    private final Path p = new Path();
    private final Matrix m = new Matrix();
    private Listener listener;
    private final GestureDetector gd;
    private int pressed = -1; // 0 izq, 1 der, 2 play, 3 next
    private float pressA, battShown = -1;

    public PixelWidgetsView(Context c) {
        super(c);
        Typeface reg = Typeface.create(Typeface.SANS_SERIF, 400, false);
        Typeface medium = Typeface.create("sans-serif-medium", Typeface.NORMAL);
        big.setTypeface(Typeface.create(Typeface.SANS_SERIF, 400, false));
        mid.setTypeface(medium);
        sm.setTypeface(reg);
        line.setStyle(Paint.Style.STROKE);
        line.setStrokeCap(Paint.Cap.ROUND);
        gd = new GestureDetector(c, new GestureDetector.SimpleOnGestureListener() {
            @Override
            public boolean onDown(MotionEvent e) {
                return true;
            }

            @Override
            public boolean onSingleTapUp(MotionEvent e) {
                if (listener == null) return true;
                int h = hit(e.getX(), e.getY());
                if (h >= 0) performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK);
                if (h == 0) listener.onBattery();
                else if (h == 2) listener.onPlayPause();
                else if (h == 3) listener.onNext();
                else if (h == 1) {
                    if (mTitle == null && (weatherOff || wTemp == Integer.MIN_VALUE) && inWeatherArea(e.getY()))
                        listener.onWeather();
                    else listener.onGlance();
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

    public void setPalette(int surface, int container, int onSurface, int onVariant, int accent, int onAccent) {
        this.surface = surface;
        this.container = container;
        this.onSurface = onSurface;
        this.onVariant = onVariant;
        this.accent = accent;
        this.onAccent = onAccent;
        invalidate();
    }

    public void setBattery(int pct, boolean ch) {
        batt = pct;
        charging = ch;
        postInvalidateOnAnimation();
    }

    public void setAudioDevice(String name) {
        audioDev = name;
        invalidate();
    }

    public void setMedia(String title, String artist, boolean playing, Bitmap a) {
        mTitle = title == null || title.isEmpty() ? null : title;
        mArtist = artist;
        mPlaying = playing;
        mArt = a;
        invalidate();
    }

    public void setAlarm(String a) {
        alarm = a;
        invalidate();
    }

    public void setDate(String d) {
        dateLine = d == null ? "" : d;
        invalidate();
    }

    public void setHint(String h) {
        hint = h;
        invalidate();
    }

    /** off = el usuario aún no activó el clima (se muestra "Activar clima"). */
    public void setWeather(boolean off, int temp, int code, String desc) {
        weatherOff = off;
        wTemp = temp;
        wCode = code;
        wDesc = desc;
        invalidate();
    }

    private boolean inWeatherArea(float y) {
        return y < right.top + right.height() * 0.65f;
    }

    private int hit(float x, float y) {
        if (mTitle != null) {
            if (playR.contains(x, y)) return 2;
            if (nextR.contains(x, y)) return 3;
        }
        if (left.contains(x, y)) return 0;
        if (right.contains(x, y)) return 1;
        return -1;
    }

    @Override
    public boolean onTouchEvent(MotionEvent e) {
        gd.onTouchEvent(e);
        int a = e.getActionMasked();
        if (a == MotionEvent.ACTION_DOWN) {
            pressed = hit(e.getX(), e.getY());
            if (pressed == 2 || pressed == 3) pressed = 1;
            getParent().requestDisallowInterceptTouchEvent(true);
            postInvalidateOnAnimation();
        } else if (a == MotionEvent.ACTION_UP || a == MotionEvent.ACTION_CANCEL) {
            pressed = -1;
            postInvalidateOnAnimation();
        }
        return true;
    }

    @Override
    protected void onMeasure(int wm, int hm) {
        setMeasuredDimension(MeasureSpec.getSize(wm), (int) dp(150));
    }

    @Override
    protected void onDraw(Canvas c) {
        float w = getWidth(), h = getHeight();
        float pad = dp(16), gap = dp(10), rad = dp(26);
        float top = dp(6), bot = h - dp(8);
        float lw = (w - pad * 2 - gap) * 0.42f;
        left.set(pad, top, pad + lw, bot);
        right.set(left.right + gap, top, w - pad, bot);
        boolean again = false;
        float target = pressed >= 0 ? 1 : 0;
        pressA += (target - pressA) * 0.35f;
        if (Math.abs(target - pressA) > 0.01f) again = true;

        // ── batería ──
        c.save();
        if (pressed == 0 || pressed == -1 && pressA > 0.01f && lastPressed == 0) scaleAbout(c, left, pressA);
        card.setColor(surface);
        c.drawRoundRect(left, rad, rad, card);
        float cx = left.centerX();
        // pastilla vertical tipo Pixel con el nivel lleno
        float pw = dp(46), ph = left.height() - dp(58);
        r.set(cx - pw / 2, left.top + dp(16), cx + pw / 2, left.top + dp(16) + ph);
        fill.setColor(container);
        c.drawRoundRect(r, pw / 2, pw / 2, fill);
        if (batt >= 0) {
            if (battShown < 0) battShown = batt;
            battShown += (batt - battShown) * 0.12f;
            if (Math.abs(batt - battShown) > 0.2f) again = true;
            float lvl = Math.max(0.06f, battShown / 100f);
            c.save();
            p.reset();
            p.addRoundRect(r, pw / 2, pw / 2, Path.Direction.CW);
            c.clipPath(p);
            fill.setColor(batt <= 15 && !charging ? 0xFFFFB4AB : accent);
            c.drawRect(r.left, r.bottom - r.height() * lvl, r.right, r.bottom, fill);
            c.restore();
            if (charging) drawBolt(c, cx, r.top + r.height() * 0.3f, dp(10), batt > 70 ? onAccent : onSurface);
        }
        big.setColor(onSurface);
        big.setTextSize(dp(20));
        big.setTextAlign(Paint.Align.CENTER);
        c.drawText(batt >= 0 ? batt + "%" : "--", cx, left.bottom - dp(24), big);
        sm.setColor(onVariant);
        sm.setTextSize(dp(11));
        sm.setTextAlign(Paint.Align.CENTER);
        String sub = audioDev != null ? "🎧 " + audioDev : charging ? "Cargando" : "Teléfono";
        c.drawText(TextUtils.ellipsize(sub, sm, left.width() - dp(16), TextUtils.TruncateAt.END).toString(), cx, left.bottom - dp(9), sm);
        c.restore();

        // ── de un vistazo ──
        c.save();
        if (pressed == 1 || pressed == -1 && pressA > 0.01f && lastPressed == 1) scaleAbout(c, right, pressA);
        card.setColor(surface);
        c.drawRoundRect(right, rad, rad, card);
        float x0 = right.left + dp(18), maxW = right.width() - dp(36);
        big.setTextAlign(Paint.Align.LEFT);
        mid.setTextAlign(Paint.Align.LEFT);
        sm.setTextAlign(Paint.Align.LEFT);
        if (mTitle != null) {
            // música sonando: carátula, título, artista y controles
            float as = dp(44);
            r.set(x0, right.top + dp(16), x0 + as, right.top + dp(16) + as);
            if (mArt != null) {
                BitmapShader bs = new BitmapShader(mArt, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP);
                float sc = Math.max(as / mArt.getWidth(), as / mArt.getHeight());
                m.setScale(sc, sc);
                m.postTranslate(r.left, r.top);
                bs.setLocalMatrix(m);
                art.setShader(bs);
                c.drawRoundRect(r, dp(12), dp(12), art);
            } else {
                fill.setColor(container);
                c.drawRoundRect(r, dp(12), dp(12), fill);
                mid.setColor(onSurface);
                mid.setTextSize(dp(18));
                mid.setTextAlign(Paint.Align.CENTER);
                c.drawText("♪", r.centerX(), r.centerY() + dp(6), mid);
                mid.setTextAlign(Paint.Align.LEFT);
            }
            float tx = r.right + dp(12), tw = right.right - dp(16) - tx;
            mid.setColor(onSurface);
            mid.setTextSize(dp(14.5f));
            c.drawText(TextUtils.ellipsize(mTitle, mid, tw, TextUtils.TruncateAt.END).toString(), tx, r.top + dp(18), mid);
            sm.setColor(onVariant);
            sm.setTextSize(dp(12));
            if (mArtist != null)
                c.drawText(TextUtils.ellipsize(mArtist, sm, tw, TextUtils.TruncateAt.END).toString(), tx, r.top + dp(36), sm);
            // controles: play/pausa grande tonal + siguiente
            float by = right.bottom - dp(34);
            playR.set(x0, by - dp(20), x0 + dp(64), by + dp(20));
            fill.setColor(accent);
            c.drawRoundRect(playR, dp(20), dp(20), fill);
            drawPlayPause(c, playR.centerX(), playR.centerY(), mPlaying, onAccent);
            nextR.set(playR.right + dp(8), by - dp(20), playR.right + dp(56), by + dp(20));
            fill.setColor(container);
            c.drawRoundRect(nextR, dp(20), dp(20), fill);
            drawNext(c, nextR.centerX(), nextR.centerY(), onSurface);
        } else {
            playR.setEmpty();
            nextR.setEmpty();
            sm.setColor(onVariant);
            sm.setTextSize(dp(12.5f));
            c.drawText(dateLine, x0, right.top + dp(28), sm);
            // clima (Open-Meteo) o invitación a activarlo
            float wy = right.top + dp(70);
            if (!weatherOff && wTemp != Integer.MIN_VALUE) {
                drawWeatherIcon(c, x0 + dp(16), wy - dp(12), dp(15), wCode);
                big.setColor(onSurface);
                big.setTextSize(dp(32));
                c.drawText(wTemp + "°", x0 + dp(40), wy, big);
                float dx = x0 + dp(40) + big.measureText(wTemp + "°") + dp(8);
                sm.setColor(onVariant);
                sm.setTextSize(dp(12));
                if (wDesc != null)
                    c.drawText(TextUtils.ellipsize(wDesc, sm, right.right - dp(14) - dx, TextUtils.TruncateAt.END).toString(), dx, wy - dp(4), sm);
            } else {
                mid.setColor(onSurface);
                mid.setTextSize(dp(15));
                String s = weatherOff ? "☁  Activar clima" : "☁  Buscando el clima…";
                c.drawText(s, x0, wy - dp(6), mid);
            }
            // próxima alarma o pista del modo
            String foot = hint != null ? hint : alarm != null ? "⏰  " + alarm : "Sin alarmas";
            fill.setColor(container);
            mid.setTextSize(dp(12.5f));
            float fw = Math.min(maxW, mid.measureText(foot) + dp(24));
            r.set(x0, right.bottom - dp(46), x0 + fw, right.bottom - dp(16));
            c.drawRoundRect(r, dp(15), dp(15), fill);
            mid.setColor(onSurface);
            c.drawText(TextUtils.ellipsize(foot, mid, fw - dp(24), TextUtils.TruncateAt.END).toString(), x0 + dp(12), r.centerY() + dp(4.5f), mid);
        }
        c.restore();
        if (pressed >= 0) lastPressed = pressed;
        if (again) postInvalidateOnAnimation();
    }

    private int lastPressed = -1;

    private void scaleAbout(Canvas c, RectF b, float a) {
        float s = 1 - 0.035f * a;
        c.scale(s, s, b.centerX(), b.centerY());
    }

    private void drawBolt(Canvas c, float x, float y, float s, int col) {
        fill.setColor(col);
        p.reset();
        p.moveTo(x + s * 0.15f, y - s);
        p.lineTo(x - s * 0.55f, y + s * 0.12f);
        p.lineTo(x - s * 0.02f, y + s * 0.12f);
        p.lineTo(x - s * 0.15f, y + s);
        p.lineTo(x + s * 0.55f, y - s * 0.12f);
        p.lineTo(x + s * 0.02f, y - s * 0.12f);
        p.close();
        c.drawPath(p, fill);
    }

    private void drawPlayPause(Canvas c, float x, float y, boolean playing, int col) {
        fill.setColor(col);
        float s = dp(7);
        if (playing) {
            r.set(x - s, y - s, x - s * 0.3f, y + s);
            c.drawRoundRect(r, dp(1.5f), dp(1.5f), fill);
            r.set(x + s * 0.3f, y - s, x + s, y + s);
            c.drawRoundRect(r, dp(1.5f), dp(1.5f), fill);
        } else {
            p.reset();
            p.moveTo(x - s * 0.6f, y - s);
            p.lineTo(x + s, y);
            p.lineTo(x - s * 0.6f, y + s);
            p.close();
            c.drawPath(p, fill);
        }
    }

    private void drawNext(Canvas c, float x, float y, int col) {
        fill.setColor(col);
        float s = dp(6);
        p.reset();
        p.moveTo(x - s, y - s);
        p.lineTo(x + s * 0.5f, y);
        p.lineTo(x - s, y + s);
        p.close();
        c.drawPath(p, fill);
        r.set(x + s * 0.55f, y - s, x + s * 0.95f, y + s);
        c.drawRect(r, fill);
    }

    /** Ícono simple según el código WMO del clima. */
    private void drawWeatherIcon(Canvas c, float x, float y, float s, int code) {
        boolean sun = code <= 2, cloud = code >= 1, rain = code >= 51 && code < 70 || code >= 80 && code < 83,
                storm = code >= 95, snow = code >= 71 && code < 78 || code == 85 || code == 86;
        if (sun) {
            float sx = cloud ? x - s * 0.35f : x, sy = cloud ? y - s * 0.35f : y;
            fill.setColor(0xFFFFD36B);
            c.drawCircle(sx, sy, s * 0.55f, fill);
        }
        if (cloud) {
            fill.setColor(onSurface);
            c.drawCircle(x - s * 0.35f, y + s * 0.15f, s * 0.42f, fill);
            c.drawCircle(x + s * 0.15f, y - s * 0.05f, s * 0.55f, fill);
            r.set(x - s * 0.75f, y + s * 0.1f, x + s * 0.8f, y + s * 0.55f);
            c.drawRoundRect(r, s * 0.25f, s * 0.25f, fill);
        }
        if (rain || storm || snow) {
            line.setColor(storm ? 0xFFFFD36B : 0xFF8EC5FF);
            line.setStrokeWidth(dp(2));
            for (int i = -1; i <= 1; i++) {
                float lx = x + i * s * 0.4f;
                if (snow) c.drawPoint(lx, y + s * 0.9f, line);
                else c.drawLine(lx, y + s * 0.7f, lx - s * 0.15f, y + s * 1.05f, line);
            }
        }
    }
}
