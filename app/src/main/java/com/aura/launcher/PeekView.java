package com.aura.launcher;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.PixelFormat;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.media.AudioManager;
import android.text.Layout;
import android.text.StaticLayout;
import android.text.TextPaint;
import android.view.Gravity;
import android.view.HapticFeedbackConstants;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowManager;

import java.util.Random;

/**
 * Auri asomándose por el borde izquierdo mientras usas WhatsApp.
 * Ventanita pequeña (solo ocupa lo que él ocupa). Tócalo para que te hable; arrástralo arriba o abajo.
 */
class PeekView extends View {
    private final WindowManager wm;
    private final WindowManager.LayoutParams lp;
    private final AuriPainter ap = new AuriPainter();
    private final TextPaint txt = new TextPaint(Paint.ANTI_ALIAS_FLAG);
    private final Paint bub = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint note = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF r = new RectF();
    private final AudioManager am;
    private final Random rnd = new Random();
    private boolean attached, music;
    private float t, in, hop, hopV, blink = 1;
    private long nextBlink, talkUntil, lastMusicCheck;
    private StaticLayout lay;
    private float downY, startY;
    private boolean dragging;
    private final int smallW, bigW, hgt;

    PeekView(Context c) {
        super(c);
        wm = (WindowManager) c.getSystemService(Context.WINDOW_SERVICE);
        am = (AudioManager) c.getSystemService(Context.AUDIO_SERVICE);
        smallW = (int) dp(64);
        bigW = (int) dp(260);
        hgt = (int) dp(110);
        txt.setColor(0xFF10131A);
        txt.setTextSize(dp(13));
        txt.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        bub.setColor(0xF7F7F9FC);
        note.setTextSize(dp(15));
        note.setColor(0xFF5CF2B0);
        note.setTypeface(Typeface.DEFAULT_BOLD);
        lp = new WindowManager.LayoutParams(smallW, hgt,
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
                PixelFormat.TRANSLUCENT);
        lp.gravity = Gravity.TOP | Gravity.START;
        lp.x = 0;
        lp.y = Hub.prefs(c).getInt("peekY", (int) (c.getResources().getDisplayMetrics().heightPixels * 0.55f));
    }

    private float dp(float v) {
        return v * getResources().getDisplayMetrics().density;
    }

    void show() {
        if (attached) return;
        try {
            AuriCare.load(getContext());
            ap.skin = Hub.prefs(getContext()).getInt("auriSkin", AuriPainter.SKIN_MANDA);
            in = 0;
            lp.width = smallW;
            int sh = MediaListener.realSize(getContext()).y;
            lp.y = Math.max(0, Math.min(lp.y, sh - hgt - (int) dp(24)));
            wm.addView(this, lp);
            attached = true;
            postInvalidateOnAnimation();
            postDelayed(() -> talk(hello()), 900);
        } catch (Exception ignored) {
        }
    }

    /** Mantiene a Auri dentro de la pantalla cuando el teléfono gira. */
    void fitScreen(int screenH) {
        int maxY = Math.max(0, screenH - hgt - (int) dp(24));
        if (lp.y <= maxY) return;
        lp.y = maxY;
        if (attached) {
            try {
                wm.updateViewLayout(this, lp);
            } catch (Exception ignored) {
            }
        }
    }

    void hide() {
        if (!attached) return;
        try {
            wm.removeView(this);
        } catch (Exception ignored) {
        }
        attached = false;
        lay = null;
    }

    boolean isShown2() {
        return attached;
    }

    private String hello() {
        if (Hub.happyUntil > System.currentTimeMillis() && Hub.happyName != null) return "¡Te escribió " + Hub.happyName + "! 💚";
        if (AuriCare.hungry()) return "Chatea… pero luego me das comida 🍔";
        String[] s = {"Aquí te acompaño 👀", "¡Chismecito! 🤭", "¿A quién le escribes? 😏", "Escríbele bonito 💬",
                "¿Le mandas un sticker? 😄", "Yo no miro, lo prometo 🙈"};
        return s[rnd.nextInt(s.length)];
    }

    private void talk(String s) {
        if (!attached) return;
        int w = (int) Math.min(dp(170), Math.ceil(Layout.getDesiredWidth(s, txt)) + 1);
        lay = StaticLayout.Builder.obtain(s, 0, s.length(), txt, Math.max(1, w))
                .setAlignment(Layout.Alignment.ALIGN_NORMAL).setMaxLines(3).build();
        talkUntil = System.currentTimeMillis() + 3000;
        setWidth(bigW);
        hopV = -dp(5);
        postInvalidateOnAnimation();
    }

    private void setWidth(int w) {
        if (!attached || lp.width == w) return;
        lp.width = w;
        try {
            wm.updateViewLayout(this, lp);
        } catch (Exception ignored) {
        }
    }

    @Override
    public boolean onTouchEvent(MotionEvent e) {
        float R = dp(22);
        switch (e.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                if (e.getX() > R * 2.6f && lay == null) return false;
                downY = e.getRawY();
                startY = lp.y;
                dragging = false;
                return true;
            case MotionEvent.ACTION_MOVE:
                float dy = e.getRawY() - downY;
                if (Math.abs(dy) > dp(8)) dragging = true;
                if (dragging) {
                    lp.y = (int) Math.max(dp(40), Math.min(getResources().getDisplayMetrics().heightPixels - hgt - dp(40), startY + dy));
                    try {
                        wm.updateViewLayout(this, lp);
                    } catch (Exception ignored) {
                    }
                }
                return true;
            case MotionEvent.ACTION_UP:
                if (dragging) Hub.prefs(getContext()).edit().putInt("peekY", lp.y).apply();
                else {
                    performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK);
                    AuriCare.play(getContext(), 2);
                    talk(hello());
                }
                return true;
        }
        return true;
    }

    @Override
    protected void onDraw(Canvas c) {
        if (!attached) return;
        long now = System.currentTimeMillis();
        t += 0.016f;
        in += (1 - in) * 0.08f;
        if (now - lastMusicCheck > 1000) {
            lastMusicCheck = now;
            try {
                music = am.isMusicActive();
            } catch (Exception ignored) {
            }
        }
        if (hopV != 0 || hop < 0) {
            hop += hopV;
            hopV += dp(0.5f);
            if (hop >= 0) {
                hop = 0;
                hopV = 0;
            }
        }
        if (now > nextBlink) {
            blink = 0;
            nextBlink = now + 2200 + rnd.nextInt(2500);
        }
        blink += (1 - blink) * 0.2f;
        boolean talking = lay != null && now < talkUntil;
        if (lay != null && !talking) {
            lay = null;
            setWidth(smallW);
        }

        float R = dp(22);
        boolean vip = Hub.happyUntil > now;
        ap.t = t;
        ap.color = AuriPainter.SKIN_COLORS[ap.skin];
        ap.lookX = 0.9f;
        ap.lookY = 0.1f;
        ap.blink = blink;
        ap.blush = 0.7f;
        ap.squash = 0;
        ap.dirt = Math.max(0, (60 - AuriCare.clean) / 60f);
        ap.eyes = vip ? AuriPainter.EYE_HEART : music ? AuriPainter.EYE_HAPPY : AuriPainter.EYE_OPEN;
        ap.mouth = talking ? AuriPainter.M_OPEN : music ? AuriPainter.M_OPEN : AuriPainter.M_CAT;
        ap.mouthOpen = talking ? Math.abs((float) Math.sin(t * 12)) * 0.5f : 0.3f;
        ap.armR = music ? (float) Math.sin(t * 7) * 1.2f : 0.9f + (float) Math.sin(t * 6) * 0.3f; // saluda
        ap.armL = 0;
        ap.wag = music || vip ? 1 : 0.3f;
        ap.legs = 0;
        ap.pixel = Hub.prefs(getContext()).getBoolean("pixelPet", true);
        ap.prop = music ? AuriPainter.P_HEADPHONES : vip ? AuriPainter.P_CROWN : AuriPainter.P_NONE;

        float bob = music ? Math.abs((float) Math.sin(t * 7)) * dp(4) : (float) Math.sin(t * 2) * dp(1.5f);
        float cx = -R * 0.35f + in * R * 1.15f;
        float gy = getHeight() - dp(16) + hop - bob;
        c.save();
        c.rotate(music ? (float) Math.sin(t * 3.5f) * 10 + 12 : 14, cx, gy);
        ap.draw(c, cx, gy, R);
        c.restore();
        if (music) {
            note.setAlpha((int) (200 + 55 * Math.sin(t * 3)));
            c.drawText(((int) t) % 2 == 0 ? "♪" : "♫", cx + R * 1.3f, gy - R * 2.2f - (t * 20 % 20), note);
        }

        if (talking) {
            float bx = R * 2.3f, bw = lay.getWidth() + dp(22), bh = lay.getHeight() + dp(14);
            float by = Math.max(dp(4), gy - R * 1.4f - bh / 2);
            r.set(bx, by, bx + bw, by + bh);
            c.drawRoundRect(r, dp(16), dp(16), bub);
            c.save();
            c.translate(bx + dp(11), by + dp(7));
            lay.draw(c);
            c.restore();
        }
        // Aura 5.6: encima de WhatsApp solo va fluido cuando entra, salta, habla o baila con música;
        // quieto respira y parpadea a 10 cuadros, para no calentar el teléfono mientras chateas
        boolean lively = in < 0.98f || hop != 0 || hopV != 0 || talking || music || blink < 0.9f;
        if (isShown()) Frames.later(this, lively ? 33 : 100);
    }
}
