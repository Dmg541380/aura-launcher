package com.aura.launcher;

import android.animation.ValueAnimator;
import android.content.ComponentName;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapShader;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.media.MediaMetadata;
import android.media.session.MediaController;
import android.media.session.MediaSessionManager;
import android.media.session.PlaybackState;
import android.os.SystemClock;
import android.view.HapticFeedbackConstants;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowInsets;
import android.view.animation.OvershootInterpolator;

import java.util.List;

/**
 * Dynamic Island para la pantalla de bloqueo: una píldora negra alrededor de la cámara.
 * · Con música (DMG Sound u otra): carátula a la izquierda y barras que bailan a la derecha.
 * · Un toque la abre en grande: carátula, título, artista, barra de tiempo, controles y Auri bailando.
 * · Al conectar el cargador muestra un destello verde con el porcentaje.
 * Solo se anima cuando está a la vista y hay música; en "siempre visible" se queda quieta y tenue.
 */
final class IslandView extends View {
    interface Listener {
        void onOpenMusic(String pkg);
    }

    private static final int ST_HIDDEN = 0, ST_COMPACT = 1, ST_EXPANDED = 2, ST_CHARGE = 3, ST_CALL = 4, ST_RING = 5, ST_GREET = 6, ST_CALL_EXP = 7;
    private long greetAt, callExpAt;
    private boolean greetThenPlayer;
    private final RectF bHang = new RectF(), bOpenCall = new RectF();

    interface SizeWish {
        void wantTall(boolean tall);
    }

    private SizeWish sizeWish;

    void setSizeWish(SizeWish w) {
        sizeWish = w;
    }

    /** Saludo: la isla se estira, Auri saluda con la mano y se escribe "¡Hola, Diego!". */
    void greet() {
        if (aod || Hub.call != null || state == ST_EXPANDED) return;
        greetThenPlayer = false;
        greetAt = SystemClock.uptimeMillis();
        go(ST_GREET);
        postDelayed(this::endGreet, 2300);
    }

    private void endGreet() {
        if (state != ST_GREET) return;
        if (greetThenPlayer) {
            String mp = MediaListener.musicPackage(getContext());
            if (title.isEmpty() && ctl == null && mp != null) pkg = mp;
            appName = appLabel();
            go(ST_EXPANDED);
        } else go(restState());
    }

    private String greetName() {
        String n = Hub.prefs(getContext()).getString("panelName", "").trim();
        if (n.isEmpty()) return "";
        String w = n.split("\\s+")[0];
        return w.substring(0, 1).toUpperCase() + w.substring(1).toLowerCase();
    }
    private final RectF bAnswer = new RectF(), bDecline = new RectF();
    private final Runnable callW = () -> {
        loadPrefs();
        if (Hub.glowAt != this.seenGlowAt) {
            this.seenGlowAt = Hub.glowAt;
            invalidate();
        }
        update();
    };

    private final float d;
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    private final Paint tp = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF pill = new RectF(), from = new RectF(), to = new RectF(), tmp = new RectF();
    private final Path path = new Path();
    private final Matrix mx = new Matrix();
    private final AuriPainter auri = new AuriPainter();
    private Listener listener;

    private MediaSessionManager msm;
    private MediaController ctl;
    private String title = "", artist = "", pkg, appName = "Música";
    private BitmapShader artShader;
    private Bitmap art;
    private int artColor = 0xFFFF5A7A;
    private boolean playing;
    private long pos, dur, posAt;
    private float speed = 1f;

    private int state = ST_HIDDEN, shownState = ST_HIDDEN;
    private float morph = 1f; // 0..1 hacia "to"
    private ValueAnimator anim;
    private boolean aod, running, auriOn = true, always = true;
    private int chargePct;
    private long chargeUntil, expandedAt;
    private float camX = -1, camY = -1, camH;
    private final Rect cut = new Rect();
    private final RectF bPrev = new RectF(), bPlay = new RectF(), bNext = new RectF(), bArt = new RectF(), bBar = new RectF();
    private final long t0 = SystemClock.uptimeMillis();

    IslandView(Context c) {
        super(c);
        d = c.getResources().getDisplayMetrics().density;
        tp.setColor(0xFFFFFFFF);
        try {
            tp.setTypeface(Typeface.createFromAsset(c.getAssets(), "fonts/inter_600.ttf"));
        } catch (Exception e) {
            tp.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        }
        int skin = Hub.prefs(c).getInt("auriSkin", AuriPainter.SKIN_MANDA);
        auri.skin = Math.max(0, Math.min(AuriPainter.SKIN_COLORS.length - 1, skin));
        auri.color = AuriPainter.SKIN_COLORS[auri.skin];
        loadPrefs();
    }

    // personalización (Ajustes › Dynamic Island)
    private float wk = 1f, hDp = 34, strokeDp = 0, yDp = 0;
    private boolean preview, overlay;

    /** Isla flotante sobre otras apps (llamadas): la ventana ocupa todo el ancho, así que se centra en la pantalla. */
    void setOverlay() {
        overlay = true;
        camX = -1;
    }

    /** Vista previa: 0 reposo · 1 música · 2 llamada · 3 entrante. */
    void showDemo(int k) {
        if (preview) setDemo(k);
    }
    private int demo; // vista previa en Ajustes: 0 reposo · 1 música · 2 llamada · 3 entrante
    private Hub.Call demoCall;
    private int borderMode, borderCol = 0xFFFFFFFF, animMode = 1;
    // forma (Aura 5): 0 píldora · 1 círculo · 2 muesca · 3 gota
    static final String[] SHAPES = {"Píldora", "Círculo", "Muesca", "Gota"};
    private int shape;
    private float roundK = 1f, circleDp = 30, earDp = 9;
    private final Path shp = new Path(), shp2 = new Path();
    private boolean glowMusic = true, glowNotif = true;
    private long haloAt, seenGlowAt, stretchAt;
    private final Paint gp = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint bp = new Paint(Paint.ANTI_ALIAS_FLAG);
    private android.graphics.BlurMaskFilter blurBig, blurSmall;
    private final RectF gr = new RectF();
    private final Path tail = new Path();

    void loadPrefs() {
        android.content.SharedPreferences sp = Hub.prefs(getContext());
        auriOn = sp.getBoolean("auriIsland", true) && sp.getBoolean("petOn", true);
        always = sp.getBoolean("islandAlways", true);
        wk = sp.getInt("islW", 100) / 100f;
        hDp = sp.getInt("islH", 34);
        yDp = sp.getInt("islY", 0);
        strokeDp = sp.getInt("islStroke", 2);
        borderMode = sp.getInt("islBorder", 0);
        borderCol = sp.getInt("islBorderCol", 0xFFFFFFFF);
        animMode = sp.getInt("islAnim", 1);
        shape = Math.max(0, Math.min(3, sp.getInt("islShape", 0)));
        roundK = Math.max(0.15f, Math.min(1f, sp.getInt("islRound", 100) / 100f));
        circleDp = sp.getInt("islCircle", 30);
        earDp = sp.getInt("islEar", 9);
        glowMusic = sp.getBoolean("islGlowMusic", true);
        glowNotif = sp.getBoolean("islGlowNotif", true);
        int skin = sp.getInt("auriSkin", AuriPainter.SKIN_MANDA);
        auri.skin = Math.max(0, Math.min(AuriPainter.SKIN_COLORS.length - 1, skin));
        auri.color = AuriPainter.SKIN_COLORS[auri.skin];
        if (blurBig == null) {
            blurBig = new android.graphics.BlurMaskFilter(14 * d, android.graphics.BlurMaskFilter.Blur.NORMAL);
            blurSmall = new android.graphics.BlurMaskFilter(5 * d, android.graphics.BlurMaskFilter.Blur.NORMAL);
        }
        camX = -1;
    }

    /** Isla de muestra para Ajustes: cámara dibujada al centro; tocarla cambia de reposo a música y llamadas. */
    void setPreview() {
        preview = true;
        always = true;
        demoCall = new Hub.Call();
        demoCall.name = "Mamá";
        demoCall.since = System.currentTimeMillis() - 83_000;
        title = "Despechá";
        artist = "Rosalía";
        appName = "DMG Sound";
        artColor = 0xFFFF5A7A;
        if (!Hub.callWatchers.contains(callW)) Hub.callWatchers.add(callW);
        setDemo(0);
    }

    private void setDemo(int k) {
        demo = k;
        playing = k == 1;
        if (k == 1) haloAt = SystemClock.uptimeMillis();
        demoCall.ringing = k == 3;
        if (k == 4) {
            greetAt = SystemClock.uptimeMillis();
            greetThenPlayer = false;
            go(ST_GREET);
            return;
        }
        go(k == 0 ? ST_HIDDEN : k == 1 ? ST_COMPACT : k == 2 ? ST_CALL : ST_RING);
    }

    @Override
    protected void onDetachedFromWindow() {
        super.onDetachedFromWindow();
        if (preview) Hub.callWatchers.remove(callW);
    }

    void setListener(Listener l) {
        listener = l;
    }

    // ───────── sesión de música ─────────

    private final MediaSessionManager.OnActiveSessionsChangedListener sessions = this::pick;

    private final MediaController.Callback cb = new MediaController.Callback() {
        @Override
        public void onMetadataChanged(MediaMetadata m) {
            readMeta();
            update();
        }

        @Override
        public void onPlaybackStateChanged(PlaybackState s) {
            readState();
            update();
        }

        @Override
        public void onSessionDestroyed() {
            pick(null);
        }
    };

    void start() {
        if (running) return;
        running = true;
        try {
            msm = (MediaSessionManager) getContext().getSystemService(Context.MEDIA_SESSION_SERVICE);
            ComponentName cn = new ComponentName(getContext(), MediaListener.class);
            msm.addOnActiveSessionsChangedListener(sessions, cn);
            pick(msm.getActiveSessions(cn));
        } catch (Exception e) {
            msm = null; // sin acceso a notificaciones: se usa el respaldo con AudioManager
        }
        removeCallbacks(poll);
        post(poll);
        if (!Hub.callWatchers.contains(callW)) Hub.callWatchers.add(callW);
        update();
        invalidate();
    }

    private boolean fbPlaying; // música sonando sin sesión visible (respaldo)
    private android.media.AudioManager am;

    /** Revisa cada 1,5 s si suena música aunque no tengamos la sesión; y reintenta tomar la sesión. */
    private final Runnable poll = new Runnable() {
        @Override
        public void run() {
            if (!running) return;
            try {
                if (ctl == null && msm != null) pick(null);
                if (ctl == null) {
                    if (am == null) am = (android.media.AudioManager) getContext().getSystemService(Context.AUDIO_SERVICE);
                    boolean act = am != null && am.isMusicActive();
                    if (act != fbPlaying) {
                        if (act) haloAt = SystemClock.uptimeMillis();
                        fbPlaying = act;
                        playing = act;
                        String mp = MediaListener.musicPackage(getContext());
                        if (mp != null) pkg = mp;
                        appName = appLabel();
                        if (title.isEmpty()) title = "Reproduciendo";
                        update();
                    }
                } else fbPlaying = false;
            } catch (Exception ignored) {
            }
            postDelayed(this, 1500);
        }
    };

    private void mediaKey(int code) {
        try {
            if (am == null) am = (android.media.AudioManager) getContext().getSystemService(Context.AUDIO_SERVICE);
            am.dispatchMediaKeyEvent(new android.view.KeyEvent(android.view.KeyEvent.ACTION_DOWN, code));
            am.dispatchMediaKeyEvent(new android.view.KeyEvent(android.view.KeyEvent.ACTION_UP, code));
            if (code == android.view.KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE) {
                fbPlaying = !fbPlaying;
                playing = fbPlaying;
            }
        } catch (Exception ignored) {
        }
    }

    void stop() {
        running = false;
        removeCallbacks(poll);
        Hub.callWatchers.remove(callW);
        try {
            if (msm != null) msm.removeOnActiveSessionsChangedListener(sessions);
        } catch (Exception ignored) {
        }
        if (ctl != null) ctl.unregisterCallback(cb);
        ctl = null;
        if (art != null) art.recycle();
        art = null;
        artShader = null;
        if (anim != null) anim.cancel();
    }

    private void pick(List<MediaController> l) {
        if (l == null) {
            try {
                l = msm == null ? null : msm.getActiveSessions(new ComponentName(getContext(), MediaListener.class));
            } catch (Exception e) {
                l = null;
            }
        }
        MediaController best = null;
        String fav = MediaListener.musicPackage(getContext());
        if (l != null) for (MediaController m : l) {
            PlaybackState s = m.getPlaybackState();
            boolean pl = s != null && s.getState() == PlaybackState.STATE_PLAYING;
            if (pl && (best == null || m.getPackageName().equals(fav))) best = m;
        }
        if (best == null && l != null) for (MediaController m : l) if (m.getPackageName().equals(fav)) best = m;
        if (best == null && l != null && !l.isEmpty()) best = l.get(0);
        if (ctl != null && best != null && ctl.getSessionToken().equals(best.getSessionToken())) return;
        if (ctl != null) ctl.unregisterCallback(cb);
        ctl = best;
        if (ctl != null) {
            ctl.registerCallback(cb, getHandler() != null ? getHandler() : new android.os.Handler(android.os.Looper.getMainLooper()));
            pkg = ctl.getPackageName();
            appName = appLabel();
            readMeta();
            readState();
        } else playing = false;
        update();
    }

    private void readMeta() {
        if (ctl == null) return;
        MediaMetadata md = ctl.getMetadata();
        if (md == null) return;
        String t = md.getString(MediaMetadata.METADATA_KEY_TITLE);
        if (t == null) t = md.getString(MediaMetadata.METADATA_KEY_DISPLAY_TITLE);
        String a = md.getString(MediaMetadata.METADATA_KEY_ARTIST);
        if (a == null) a = md.getString(MediaMetadata.METADATA_KEY_DISPLAY_SUBTITLE);
        title = t == null ? "" : t;
        artist = a == null ? "" : a;
        dur = md.getLong(MediaMetadata.METADATA_KEY_DURATION);
        Bitmap b = md.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART);
        if (b == null) b = md.getBitmap(MediaMetadata.METADATA_KEY_ART);
        if (art != null) art.recycle();
        art = null;
        artShader = null;
        if (b != null) {
            try {
                int s = Math.round(72 * d);
                art = Bitmap.createScaledBitmap(b, s, s, true); // copia chiquita: no retenemos la grande
                artShader = new BitmapShader(art, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP);
                artColor = IconCache.colorOf(art);
            } catch (Exception ignored) {
            }
        } else artColor = MediaListener.brandColor(pkg) == 0xFFB9A4FF ? 0xFFFF5A7A : MediaListener.brandColor(pkg);
    }

    private void readState() {
        if (ctl == null) return;
        PlaybackState s = ctl.getPlaybackState();
        boolean was = playing;
        playing = s != null && (s.getState() == PlaybackState.STATE_PLAYING || s.getState() == PlaybackState.STATE_BUFFERING);
        if (playing && !was) haloAt = SystemClock.uptimeMillis();
        if (s != null) {
            pos = s.getPosition();
            posAt = s.getLastPositionUpdateTime();
            speed = s.getPlaybackSpeed() == 0 ? 1f : s.getPlaybackSpeed();
        }
    }

    private long position() {
        if (!playing || posAt <= 0) return pos;
        return pos + (long) ((SystemClock.elapsedRealtime() - posAt) * speed);
    }

    // ───────── estados ─────────

    void setAod(boolean on) {
        aod = on;
        if (on && state == ST_EXPANDED) go(ST_COMPACT);
        invalidate();
    }

    /** Destello verde con el porcentaje al conectar el cargador. */
    void flashCharge(int pct) {
        if (!Hub.prefs(getContext()).getBoolean("islandCharge", true)) return;
        chargePct = pct;
        chargeUntil = SystemClock.uptimeMillis() + 2800;
        go(ST_CHARGE);
        postDelayed(this::update, 2900);
    }

    private void update() {
        if (preview) {
            camX = -1;
            rectFor(state, to);
            invalidate();
            return;
        }
        Hub.Call cl = Hub.call;
        if (cl != null) {
            if (state == ST_CALL_EXP && !cl.ringing) {
                invalidate();
                return;
            }
            go(cl.ringing ? ST_RING : ST_CALL);
            return;
        }
        if (state == ST_CALL || state == ST_RING || state == ST_CALL_EXP) {
            go(restState());
            return;
        }
        if (state == ST_EXPANDED || state == ST_GREET) {
            invalidate();
            return;
        }
        if (SystemClock.uptimeMillis() < chargeUntil) {
            go(ST_CHARGE);
            return;
        }
        boolean music = (ctl != null && (playing || !title.isEmpty())) || fbPlaying;
        go(music && (playing || state != ST_HIDDEN) ? ST_COMPACT : ST_HIDDEN);
    }

    private void go(int st) {
        if (st == state && anim != null) {
            invalidate();
            return;
        }
        rectFor(state, from);
        if (morph < 1 && anim != null) from.set(pill);
        shownState = state;
        state = st;
        if (sizeWish != null) sizeWish.wantTall(st == ST_RING || st == ST_CALL_EXP || st == ST_EXPANDED);
        if (st == ST_CALL_EXP) callExpAt = SystemClock.uptimeMillis();
        rectFor(st, to);
        if (anim != null) anim.cancel();
        anim = ValueAnimator.ofFloat(0, 1);
        anim.setDuration(animMode == 2 ? 700 : st == ST_EXPANDED ? 520 : 420);
        if (animMode == 0) anim.setInterpolator(new android.view.animation.PathInterpolator(0.2f, 0f, 0f, 1f));
        else anim.setInterpolator(new OvershootInterpolator(st == ST_HIDDEN ? 0.6f : animMode == 2 ? 2.2f : 1.15f));
        anim.addUpdateListener(a -> {
            morph = (float) a.getAnimatedValue();
            invalidate();
        });
        anim.start();
        if (st == ST_EXPANDED) expandedAt = SystemClock.uptimeMillis();
    }

    @Override
    protected void onSizeChanged(int w, int h, int ow, int oh) {
        super.onSizeChanged(w, h, ow, oh);
        camX = -1;
        rectFor(state, to);
        from.set(to);
        pill.set(to);
    }

    private int restState() {
        boolean music = (ctl != null && (playing || !title.isEmpty())) || fbPlaying;
        return music ? ST_COMPACT : ST_HIDDEN;
    }

    @Override
    protected void onLayout(boolean changed, int l, int t, int r, int b) {
        super.onLayout(changed, l, t, r, b);
        if (overlay) {
            camX = -1;
            rectFor(state, to);
            from.set(to);
        }
    }

    private void locateCamera() {
        if (camX >= 0) return;
        if (getWidth() == 0) {
            camY = 20 * d;
            return;
        }
        camX = getWidth() / 2f;
        camY = 20 * d + yDp * d;
        camH = 0;
        if (overlay) {
            // el recorte de Samsung puede no llegar a esta ventana: la cámara del S24 está centrada
            int sw = getResources().getDisplayMetrics().widthPixels;
            int[] loc = new int[2];
            getLocationOnScreen(loc);
            camX = sw / 2f - loc[0];
        }
        if (preview) {
            camY = 26 * d + yDp * d;
            camH = 11 * d; // cámara del S24
            return;
        }
        try {
            WindowInsets in = getRootWindowInsets();
            if (in != null && in.getDisplayCutout() != null) {
                for (Rect r : in.getDisplayCutout().getBoundingRects()) {
                    if (r.top > 90 * d) continue;
                    cut.set(r);
                    int[] loc = new int[2];
                    getLocationOnScreen(loc);
                    // Samsung reporta el recorte desde el borde de arriba hasta debajo de la cámara:
                    // el agujero real es un círculo del ancho del recorte, pegado a su parte de abajo
                    float hole = Math.min(r.width(), r.height());
                    if (!overlay) camX = r.exactCenterX() - loc[0];
                    camY = r.bottom - hole / 2f - loc[1] + yDp * d;
                    camH = hole;
                    break;
                }
            }
        } catch (Exception ignored) {
        }
    }

    private void rectFor(int st, RectF r) {
        locateCamera();
        float W = getWidth();
        if (W == 0) {
            r.setEmpty();
            return;
        }
        float h = Math.max(hDp * d, camH + 2 * d);
        switch (st) {
            case ST_COMPACT:
                r.set(camX - 104 * d * wk, camY - h / 2, camX + 104 * d * wk, camY + h / 2);
                break;
            case ST_CHARGE:
                r.set(camX - 118 * d * wk, camY - h / 2, camX + 118 * d * wk, camY + h / 2);
                break;
            case ST_EXPANDED:
                r.set(12 * d, camY - h / 2, W - 12 * d, camY - h / 2 + 196 * d);
                break;
            case ST_CALL: {
                // en llamada va más grande y siempre centrada (tapa el aviso verde de Samsung)
                float hc = Math.max(h, 36 * d), half = 124 * d;
                r.set(camX - half, camY - hc / 2, camX + half, camY + hc / 2);
                break;
            }
            case ST_RING:
                r.set(10 * d, camY - h / 2, W - 10 * d, camY - h / 2 + 92 * d);
                break;
            case ST_CALL_EXP:
                r.set(10 * d, camY - h / 2, W - 10 * d, camY - h / 2 + 132 * d);
                break;
            case ST_GREET: {
                float hg = Math.max(h, 40 * d), half = 138 * d;
                r.set(camX - half, camY - hg / 2, camX + half, camY + hg / 2);
                break;
            }
            default:
                if (always && (shape == 1 || shape == 3)) {
                    // círculo (o gota) del tamaño elegido, centrado en la cámara
                    float w0 = Math.max(circleDp * d, camH + 4 * d);
                    r.set(camX - w0 / 2, camY - w0 / 2, camX + w0 / 2, camY + w0 / 2);
                } else if (always) {
                    // píldora en reposo alrededor de la cámara, como el iPhone
                    r.set(camX - 46 * d * wk, camY - h / 2, camX + 46 * d * wk, camY + h / 2);
                } else {
                    float w0 = Math.max(camH, 12 * d);
                    r.set(camX - w0 / 2, camY - w0 / 2, camX + w0 / 2, camY + w0 / 2);
                }
        }
        if (r.width() < r.height() && st != ST_EXPANDED && st != ST_RING) r.set(r.centerX() - r.height() / 2, r.top, r.centerX() + r.height() / 2, r.bottom);
        if (r.left < 8 * d) r.offset(8 * d - r.left, 0);
        if (r.right > W - 8 * d) r.offset(W - 8 * d - r.right, 0);
    }

    /** Radio de esquina según la forma y la redondez elegida. */
    private float shapeRad(float rad) {
        if (shape == 1) return rad;
        return Math.max(5 * d, rad * roundK);
    }

    /**
     * Contorno de la isla. Píldora y círculo: rectángulo redondeado. Muesca: pegada arriba con orejas cóncavas
     * a los lados. Gota: círculo que se estira hacia el borde con un cuello suave.
     */
    private Path shapePath(RectF r, float rad, Path out) {
        out.reset();
        float rr = shapeRad(rad);
        boolean rest = state == ST_HIDDEN && morph >= 1;
        boolean notch = shape == 2 || (shape == 3 && !rest);
        if (shape == 3 && rest) {
            // gota en reposo: círculo + cuello que sube hasta el borde
            float cx = r.centerX(), cy = r.centerY(), R = r.width() / 2f, nk = R * 0.55f, e = Math.max(3 * d, earDp * d * 0.8f);
            out.addCircle(cx, cy, R, Path.Direction.CW);
            shp2.reset();
            shp2.moveTo(cx - nk - e, -1);
            shp2.quadTo(cx - nk, 0, cx - nk, Math.min(e, cy - R * 0.6f));
            shp2.lineTo(cx - nk * 0.95f, cy);
            shp2.lineTo(cx + nk * 0.95f, cy);
            shp2.lineTo(cx + nk, Math.min(e, cy - R * 0.6f));
            shp2.quadTo(cx + nk, 0, cx + nk + e, -1);
            shp2.close();
            out.op(shp2, Path.Op.UNION);
            return out;
        }
        if (!notch) {
            out.addRoundRect(r, rr, rr, Path.Direction.CW);
            return out;
        }
        float e = earDp * d, top = -2 * d, b = r.bottom, l = r.left, rt = r.right;
        rr = Math.min(rr, (b - 0) / 2f);
        out.moveTo(l - e, top);
        out.lineTo(rt + e, top);
        out.lineTo(rt + e, 0);
        out.quadTo(rt, 0, rt, Math.min(e, b - rr));
        out.lineTo(rt, b - rr);
        out.quadTo(rt, b, rt - rr, b);
        out.lineTo(l + rr, b);
        out.quadTo(l, b, l, b - rr);
        out.lineTo(l, Math.min(e, b - rr));
        out.quadTo(l, 0, l - e, 0);
        out.close();
        return out;
    }

    // ───────── dibujo ─────────

    @Override
    protected void onDraw(Canvas c) {
        if (getWidth() == 0) return;
        if (state == ST_HIDDEN && morph >= 1 && !always) return;
        if (anim == null) {
            rectFor(state, pill);
        } else {
            rectFor(state, to);
            float m = morph;
            pill.set(from.left + (to.left - from.left) * m, from.top + (to.top - from.top) * m,
                    from.right + (to.right - from.right) * m, from.bottom + (to.bottom - from.bottom) * m);
        }
        long now = SystemClock.uptimeMillis();
        float tt = (now - t0) / 1000f;
        boolean small = state == ST_HIDDEN || state == ST_COMPACT || state == ST_CALL || state == ST_CHARGE;
        // gelatina al cambiar, respiración en reposo y estiramiento de vez en cuando
        if (!aod) {
            float sx = 0, sy = 0;
            if (animMode == 2 && morph < 1) {
                float w = (float) Math.sin(morph * Math.PI * 3) * (1 - morph);
                sx = w * 10 * d;
                sy = -w * 3 * d;
            }
            if (animMode == 3 && small && morph >= 1) sx += (float) Math.sin(tt * 1.6f) * 3 * d;
            if (auriOn && small && morph >= 1) {
                if (stretchAt == 0 || now - stretchAt > 9000) stretchAt = now;
                float k = (now - stretchAt) / 900f;
                if (k < 1) sx += (float) Math.sin(k * Math.PI) * 9 * d;
            }
            pill.inset(-sx, -sy);
        }
        float rad = Math.min(pill.height() / 2f, state == ST_EXPANDED ? 44 * d : state == ST_RING || state == ST_CALL_EXP ? 46 * d : pill.height() / 2f);
        if (state == ST_EXPANDED && morph < 1) rad = pill.height() / 2f + (44 * d - pill.height() / 2f) * Math.min(1, morph);
        drawGlows(c, rad, now, tt);
        p.setShader(null);
        p.setStyle(Paint.Style.FILL);
        p.setColor(0xFF000000);
        if (shape == 0 && roundK >= 0.999f) c.drawRoundRect(pill, rad, rad, p);
        else c.drawPath(shapePath(pill, rad, shp), p);
        drawBorder(c, rad, tt);
        if (state == ST_EXPANDED) {
            // borde de luz muy sutil, como el vidrio de iOS
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(d);
            p.setShader(new LinearGradient(0, pill.top, 0, pill.bottom, 0x33FFFFFF, 0x0AFFFFFF, Shader.TileMode.CLAMP));
            c.drawRoundRect(pill, rad, rad, p);
            p.setShader(null);
            p.setStyle(Paint.Style.FILL);
        }
        float ca = state == ST_HIDDEN ? 1 - morph : Math.max(0, Math.min(1, (morph - 0.35f) / 0.5f));
        int alpha = (int) (255 * ca * (aod ? 0.55f : 1f));
        if (alpha <= 2) {
            if (auriOn && !aod && small) drawAuriOnIsland(c, tt);
            if (preview) drawFakeCamera(c);
            if (morph < 1) invalidateSoon(16);
            else scheduleIdle(now);
            return;
        }
        c.save();
        c.clipRect(pill);
        switch (state == ST_HIDDEN ? shownState : state) {
            case ST_COMPACT:
                drawCompact(c, alpha);
                break;
            case ST_CHARGE:
                drawCharge(c, alpha);
                break;
            case ST_EXPANDED:
                drawExpanded(c, alpha);
                break;
            case ST_CALL:
                drawCall(c, alpha);
                break;
            case ST_RING:
                drawRing(c, alpha);
                break;
            case ST_CALL_EXP:
                drawCallExp(c, alpha);
                break;
            case ST_GREET:
                drawGreet(c, alpha);
                break;
        }
        c.restore();
        if (auriOn && !aod && small && alpha > 2) drawAuriOnIsland(c, tt);
        if (preview) drawFakeCamera(c);
        if (state == ST_EXPANDED && SystemClock.uptimeMillis() - expandedAt > 7000) {
            boolean music = (ctl != null && (playing || !title.isEmpty())) || fbPlaying;
            go(music ? ST_COMPACT : ST_HIDDEN);
            return;
        }
        if (state == ST_CALL_EXP && SystemClock.uptimeMillis() - callExpAt > 6500) {
            go(Hub.call != null || preview ? ST_CALL : restState());
            return;
        }
        if (morph < 1) invalidateSoon(16);
        else if (state == ST_GREET) invalidateSoon(16);
        else if (state == ST_CALL_EXP) invalidateSoon(250);
        else if (state == ST_RING) invalidateSoon(40);
        else if (state == ST_CALL) invalidateSoon(aod ? 1000 : 100);
        else if (!aod && playing && isShown()) invalidateSoon(state == ST_EXPANDED ? 33 : 40);
        else if (state == ST_EXPANDED) invalidateSoon(500);
        else scheduleIdle(now);
    }

    private void drawFakeCamera(Canvas c) {
        gp.setShader(null);
        gp.setMaskFilter(null);
        gp.setStyle(Paint.Style.FILL);
        gp.setColor(0xFF1C1D22);
        c.drawCircle(camX, camY - yDp * d, camH / 2, gp);
        gp.setColor(0xFF2E3442);
        c.drawCircle(camX - camH * 0.12f, camY - yDp * d - camH * 0.12f, camH * 0.16f, gp);
    }

    /** Ritmo de redibujo en reposo: solo si algo se mueve (Auri, brillo de aviso, borde degradado). */
    private void scheduleIdle(long now) {
        if (aod || !isShown()) return;
        boolean glow = glowNotif && now - Hub.glowAt < 2800;
        boolean halo = glowMusic && now - haloAt < 1800;
        if (glow || halo) invalidateSoon(16);
        else if (auriOn || borderMode == 2 || animMode == 3) invalidateSoon(66);
    }

    /** Halo de reproducción y luz de los avisos alrededor de la isla (sin íconos ni números). */
    private void drawGlows(Canvas c, float rad, long now, float tt) {
        if (aod) return;
        // música sonando: halo del color de la carátula que late; al empezar, una onda que se abre
        if (glowMusic && playing && (state == ST_COMPACT || state == ST_HIDDEN || state == ST_EXPANDED)) {
            float beat = 0.5f + 0.5f * (float) Math.abs(Math.sin(tt * 3.1f));
            gp.setShader(null);
            gp.setStyle(Paint.Style.STROKE);
            gp.setStrokeWidth(7 * d);
            gp.setMaskFilter(blurBig);
            gp.setColor(artColor);
            gp.setAlpha((int) (90 + 70 * beat));
            if (shape == 0 && roundK >= 0.999f) c.drawRoundRect(pill, rad, rad, gp);
            else c.drawPath(shapePath(pill, rad, shp), gp);
            float k = (now - haloAt) / 1500f;
            if (k < 1) {
                gr.set(pill);
                gr.inset(-k * 26 * d, -k * 14 * d);
                gp.setMaskFilter(blurSmall);
                gp.setStrokeWidth(4 * d);
                gp.setAlpha((int) (230 * (1 - k)));
                c.drawRoundRect(gr, rad + k * 14 * d, rad + k * 14 * d, gp);
            }
            gp.setMaskFilter(null);
        }
        // aviso de WhatsApp u otra app: la luz recorre el borde con el color de la app
        long ga = now - Hub.glowAt;
        if (glowNotif && Hub.glowAt > 0 && ga < 2800) {
            float k = ga / 2800f;
            float env = k < 0.15f ? k / 0.15f : k > 0.7f ? (1 - k) / 0.3f : 1f;
            int col = Hub.glowColor | 0xFF000000;
            android.graphics.SweepGradient sw = new android.graphics.SweepGradient(pill.centerX(), pill.centerY(),
                    new int[]{col, col & 0x00FFFFFF, col, col & 0x00FFFFFF, col}, null);
            mx.setRotate(tt * 220, pill.centerX(), pill.centerY());
            sw.setLocalMatrix(mx);
            gp.setShader(sw);
            gp.setStyle(Paint.Style.STROKE);
            gp.setAlpha((int) (255 * env));
            gp.setStrokeWidth(10 * d);
            gp.setMaskFilter(blurBig);
            if (shape == 0 && roundK >= 0.999f) c.drawRoundRect(pill, rad, rad, gp);
            else c.drawPath(shapePath(pill, rad, shp), gp);
            gp.setMaskFilter(null);
            gp.setStrokeWidth(2.5f * d);
            gr.set(pill);
            gr.inset(-1.5f * d, -1.5f * d);
            c.drawRoundRect(gr, rad + 1.5f * d, rad + 1.5f * d, gp);
            gp.setShader(null);
        }
    }

    /** Borde fijo elegido: color o degradado (azul, fucsia y naranja) con resplandor. */
    private void drawBorder(Canvas c, float rad, float tt) {
        if (borderMode == 0 || strokeDp <= 0) return;
        float sw = strokeDp * d;
        bp.setStyle(Paint.Style.STROKE);
        if (borderMode == 2) {
            android.graphics.SweepGradient g = new android.graphics.SweepGradient(pill.centerX(), pill.centerY(),
                    new int[]{0xFF2E8BFF, 0xFFB43CFF, 0xFFFF2E9A, 0xFFFF8A1F, 0xFF2E8BFF}, null);
            mx.setRotate(aod ? 0 : tt * 40, pill.centerX(), pill.centerY());
            g.setLocalMatrix(mx);
            bp.setShader(g);
        } else {
            bp.setShader(null);
            bp.setColor(borderCol);
        }
        bp.setAlpha(aod ? 120 : 255);
        bp.setStrokeWidth(sw * 3);
        bp.setMaskFilter(blurSmall);
        if (shape == 0 && roundK >= 0.999f) c.drawRoundRect(pill, rad, rad, bp);
        else c.drawPath(shapePath(pill, rad, shp), bp);
        bp.setMaskFilter(null);
        bp.setStrokeWidth(sw);
        if (shape == 0 && roundK >= 0.999f) {
            gr.set(pill);
            gr.inset(-sw / 2, -sw / 2);
            c.drawRoundRect(gr, rad + sw / 2, rad + sw / 2, bp);
        } else c.drawPath(shp, bp);
        bp.setShader(null);
    }

    /**
     * Auri se mezcla con la isla: se acomoda en la punta derecha como si la isla fuera su cuerpo,
     * con una colita negra que sale por la izquierda; parpadea, mira, mueve la cola y se estira.
     */
    private void drawAuriOnIsland(Canvas c, float tt) {
        float h = pill.height();
        float R = Math.max(h * 0.5f, 9 * d);
        // colita: baja y se enrosca hacia afuera, como un gato acostado
        float wag = (float) Math.sin(tt * 2.4f) * h * 0.08f;
        tail.rewind();
        float x0 = pill.left + h * 0.5f, y0 = pill.bottom - h * 0.18f;
        tail.moveTo(x0, y0);
        tail.cubicTo(x0, y0 + h * 0.5f, x0 - h * 0.55f, y0 + h * 0.55f, x0 - h * 0.62f + wag, y0 + h * 0.2f + wag);
        gp.setShader(null);
        gp.setMaskFilter(null);
        gp.setStyle(Paint.Style.STROKE);
        gp.setStrokeCap(Paint.Cap.ROUND);
        gp.setStrokeWidth(h * 0.16f);
        gp.setColor(0xFF000000);
        c.drawPath(tail, gp);
        gp.setStyle(Paint.Style.FILL);
        // Auri
        float cx = pill.right - R * 0.55f;
        float ph = tt % 5f;
        auri.t = tt;
        auri.blink = ph > 4.8f ? 0.1f : 1f;
        auri.eyes = playing ? AuriPainter.EYE_HAPPY : AuriPainter.EYE_OPEN;
        auri.mouth = AuriPainter.M_SMILE;
        auri.mouthOpen = 0;
        auri.lookX = (float) Math.sin(tt * 0.9f) * 0.7f;
        auri.lookY = 0.2f;
        float k = stretchAt == 0 ? 1 : (SystemClock.uptimeMillis() - stretchAt) / 900f;
        auri.squash = playing ? (float) Math.abs(Math.sin(tt * 6.2f)) * 0.12f : k < 1 ? -(float) Math.sin(k * Math.PI) * 0.18f : 0;
        auri.armL = playing ? (float) Math.sin(tt * 6.2f) * 0.8f : k < 1 ? 1f : 0.2f;
        auri.armR = playing ? -auri.armL : k < 1 ? -1f : -0.2f;
        auri.draw(c, cx, pill.bottom + R * 0.2f, R);
    }

    private void invalidateSoon(long ms) {
        postInvalidateDelayed(ms);
    }

    private void drawArt(Canvas c, RectF r, float rr, int alpha) {
        if (art != null && !art.isRecycled() && artShader != null) {
            BitmapShader sh = artShader;
            mx.setScale(r.width() / art.getWidth(), r.height() / art.getHeight());
            mx.postTranslate(r.left, r.top);
            sh.setLocalMatrix(mx);
            p.setShader(sh);
            p.setAlpha(alpha);
            c.drawRoundRect(r, rr, rr, p);
            p.setShader(null);
        } else {
            p.setShader(new LinearGradient(r.left, r.top, r.right, r.bottom, artColor, PixelUi.mix(artColor, 0xFF000000, 0.5f), Shader.TileMode.CLAMP));
            p.setAlpha(alpha);
            c.drawRoundRect(r, rr, rr, p);
            p.setShader(null);
            PixelUi.glyph(c, PixelUi.IC_MUSIC, r.centerX(), r.centerY(), r.width() * 0.55f, (alpha << 24) | 0xFFFFFF, p, path, tmp);
        }
        p.setAlpha(255);
    }

    private void bars(Canvas c, float x, float cy, float h, int n, int col, int alpha) {
        float t = (SystemClock.uptimeMillis() - t0) / 1000f;
        float bw = 3 * d, gap = 2.6f * d;
        p.setColor(col);
        p.setAlpha(alpha);
        for (int i = 0; i < n; i++) {
            float k = playing && !aod ? 0.35f + 0.65f * Math.abs((float) Math.sin(t * (5.3f + i * 1.7f) + i * 1.3f)) : 0.3f;
            float bh = h * k;
            tmp.set(x + i * (bw + gap), cy - bh / 2, x + i * (bw + gap) + bw, cy + bh / 2);
            c.drawRoundRect(tmp, bw / 2, bw / 2, p);
        }
        p.setAlpha(255);
    }

    private void drawCompact(Canvas c, int alpha) {
        float h = pill.height();
        float s = h - 12 * d;
        if (s >= 12 * d) {
            tmp.set(pill.left + 7 * d, pill.centerY() - s / 2, pill.left + 7 * d + s, pill.centerY() + s / 2);
            bArt.set(tmp);
            drawArt(c, bArt, 7 * d, alpha);
        } else bArt.set(pill.left, pill.top, pill.left + h, pill.bottom); // isla muy delgada: solo barras y luz
        float bx = auriOn && !aod ? pill.right - h * 0.5f * 1.5f - 24 * d : pill.right - 30 * d;
        bars(c, bx, pill.centerY(), h * 0.5f, 4, artColor, alpha);
    }

    private void drawCharge(Canvas c, int alpha) {
        float h = pill.height();
        tp.setTextSize(13.5f * d);
        tp.setTextAlign(Paint.Align.LEFT);
        tp.setColor(0xFFFFFFFF);
        tp.setAlpha(alpha);
        c.drawText("Cargando", pill.left + 16 * d, pill.centerY() + 4.6f * d, tp);
        // batería verde
        float bw = 26 * d, bh = 13 * d, bx = pill.right - 16 * d - bw, by = pill.centerY() - bh / 2;
        tp.setTextAlign(Paint.Align.RIGHT);
        tp.setColor(0xFF34C759);
        tp.setAlpha(alpha);
        c.drawText(chargePct + "%", bx - 7 * d, pill.centerY() + 4.6f * d, tp);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(1.4f * d);
        p.setColor(0x8034C759);
        tmp.set(bx, by, bx + bw, by + bh);
        c.drawRoundRect(tmp, 3.5f * d, 3.5f * d, p);
        p.setStyle(Paint.Style.FILL);
        p.setColor(0xFF34C759);
        p.setAlpha(alpha);
        float f = Math.max(0.08f, chargePct / 100f);
        tmp.set(bx + 2 * d, by + 2 * d, bx + 2 * d + (bw - 4 * d) * f, by + bh - 2 * d);
        c.drawRoundRect(tmp, 2 * d, 2 * d, p);
        tmp.set(bx + bw + 1.2f * d, by + bh * 0.32f, bx + bw + 3.2f * d, by + bh * 0.68f);
        c.drawRoundRect(tmp, d, d, p);
        p.setAlpha(255);
        if (h > 0 && alpha > 0) invalidateSoon(200);
    }

    private void drawExpanded(Canvas c, int alpha) {
        float L = pill.left + 22 * d, R = pill.right - 22 * d, T = pill.top + Math.max(22 * d, camH + 14 * d);
        float as = 64 * d;
        bArt.set(L, T, L + as, T + as);
        drawArt(c, bArt, 14 * d, alpha);
        // nombre de la app con su punto de color
        String app = appName;
        float tx = bArt.right + 14 * d;
        float maxW = R - tx - (auriOn ? 46 * d : 30 * d);
        tp.setTextAlign(Paint.Align.LEFT);
        tp.setTextSize(12 * d);
        tp.setColor(artColor);
        tp.setAlpha(alpha);
        c.drawText(ellip(app, maxW), tx, T + 13 * d, tp);
        tp.setTextSize(17 * d);
        tp.setColor(0xFFFFFFFF);
        tp.setAlpha(alpha);
        c.drawText(ellip(title.isEmpty() ? (playing ? "Reproduciendo" : "Nada sonando") : title, maxW), tx, T + 36 * d, tp);
        tp.setTextSize(14.5f * d);
        tp.setColor(0x99FFFFFF);
        tp.setAlpha((int) (alpha * 0.6f));
        c.drawText(ellip(artist.isEmpty() && !playing && title.isEmpty() ? "Toca ▶ para reanudar" : artist, maxW), tx, T + 57 * d, tp);
        // Auri bailando o las barras
        if (auriOn && !aod) {
            float t = (SystemClock.uptimeMillis() - t0) / 1000f;
            float r0 = 14 * d;
            auri.t = t;
            auri.eyes = playing ? AuriPainter.EYE_HAPPY : AuriPainter.EYE_OPEN;
            auri.mouth = playing ? AuriPainter.M_OPEN : AuriPainter.M_SMILE;
            auri.mouthOpen = playing ? 0.3f + 0.3f * (float) Math.abs(Math.sin(t * 6.2f)) : 0;
            auri.squash = playing ? (float) Math.abs(Math.sin(t * 6.2f)) * 0.14f : 0;
            auri.armL = playing ? (float) Math.sin(t * 6.2f) * 0.9f : 0;
            auri.armR = playing ? (float) -Math.sin(t * 6.2f) * 0.9f : 0;
            auri.lookX = playing ? (float) Math.sin(t * 3.1f) * 0.5f : 0;
            auri.blink = 1;
            auri.draw(c, R - r0, T + 48 * d, r0);
        } else bars(c, R - 24 * d, T + 22 * d, 20 * d, 4, artColor, alpha);
        // barra de tiempo
        float by = bArt.bottom + 26 * d;
        long ps = Math.max(0, position());
        float f = dur > 0 ? Math.min(1f, ps / (float) dur) : 0;
        bBar.set(L, by - 10 * d, R, by + 10 * d);
        p.setColor(0x33FFFFFF);
        tmp.set(L + 44 * d, by - 3 * d, R - 44 * d, by + 3 * d);
        c.drawRoundRect(tmp, 3 * d, 3 * d, p);
        p.setColor(0xFFFFFFFF);
        p.setAlpha(alpha);
        float xr = tmp.left + tmp.width() * f;
        tmp.right = Math.max(tmp.left + 6 * d, xr);
        c.drawRoundRect(tmp, 3 * d, 3 * d, p);
        p.setAlpha(255);
        tp.setTextSize(11.5f * d);
        tp.setColor(0x99FFFFFF);
        tp.setAlpha((int) (alpha * 0.6f));
        tp.setTextAlign(Paint.Align.LEFT);
        c.drawText(fmt(ps), L, by + 4 * d, tp);
        tp.setTextAlign(Paint.Align.RIGHT);
        c.drawText(dur > 0 ? "-" + fmt(Math.max(0, dur - ps)) : "", R, by + 4 * d, tp);
        // controles
        float cy = by + 40 * d, cx = pill.centerX();
        float gap = 76 * d, sz = 22 * d;
        bPrev.set(cx - gap - sz, cy - sz, cx - gap + sz, cy + sz);
        bPlay.set(cx - sz * 1.2f, cy - sz * 1.2f, cx + sz * 1.2f, cy + sz * 1.2f);
        bNext.set(cx + gap - sz, cy - sz, cx + gap + sz, cy + sz);
        p.setColor(0xFFFFFFFF);
        p.setAlpha(alpha);
        skip(c, bPrev.centerX(), cy, 11 * d, false);
        skip(c, bNext.centerX(), cy, 11 * d, true);
        if (playing) {
            tmp.set(cx - 9 * d, cy - 12 * d, cx - 3 * d, cy + 12 * d);
            c.drawRoundRect(tmp, 2 * d, 2 * d, p);
            tmp.offset(12 * d, 0);
            c.drawRoundRect(tmp, 2 * d, 2 * d, p);
        } else {
            path.rewind();
            path.moveTo(cx - 8 * d, cy - 13 * d);
            path.lineTo(cx + 13 * d, cy);
            path.lineTo(cx - 8 * d, cy + 13 * d);
            path.close();
            c.drawPath(path, p);
        }
        p.setAlpha(255);
    }

    // ───────── llamadas ─────────

    private void phoneGlyph(Canvas c, float cx, float cy, float s, int col, float rot) {
        c.save();
        c.rotate(rot, cx, cy);
        if (!LineIcons.drawSolid(c, 7, cx, cy, s, col)) {
            p.setColor(col);
            c.drawCircle(cx, cy, s / 3, p);
        }
        c.restore();
    }

    private void drawCall(Canvas c, int alpha) {
        Hub.Call cl = preview ? demoCall : Hub.call;
        float cy = pill.centerY();
        phoneGlyph(c, pill.left + 22 * d, cy, 16 * d, 0xFF34C759, 0);
        long sec = cl == null ? 0 : Math.max(0, (System.currentTimeMillis() - cl.since) / 1000);
        tp.setTextAlign(Paint.Align.LEFT);
        tp.setTextSize(14 * d);
        tp.setColor(0xFF34C759);
        tp.setAlpha(alpha);
        c.drawText((sec / 60) + ":" + (sec % 60 < 10 ? "0" : "") + (sec % 60), pill.left + 36 * d, cy + 5 * d, tp);
        boolean prev = playing;
        playing = true;
        float bx = auriOn && !aod ? pill.right - pill.height() * 0.5f * 1.5f - 24 * d : pill.right - 30 * d;
        bars(c, bx, cy, pill.height() * 0.45f, 4, 0xFF34C759, alpha);
        playing = prev;
    }

    private void drawRing(Canvas c, int alpha) {
        Hub.Call cl = preview ? demoCall : Hub.call;
        String name = cl == null ? "Llamada" : cl.name;
        float t = (SystemClock.uptimeMillis() - t0) / 1000f;
        float L = pill.left + 18 * d, cy = pill.top + Math.max(pill.height() / 2f, camH / 2f + 40 * d);
        cy = pill.bottom - 46 * d;
        // avatar con iniciales y anillo que late
        float ar = 25 * d, ax = L + ar;
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(2 * d);
        float pulse = (t * 1.2f) % 1f;
        p.setColor(0xFF34C759);
        p.setAlpha((int) (alpha * (1 - pulse) * 0.7f));
        c.drawCircle(ax, cy, ar + pulse * 8 * d, p);
        p.setStyle(Paint.Style.FILL);
        p.setShader(new LinearGradient(ax, cy - ar, ax, cy + ar, 0xFF9AA0AE, 0xFF5D6372, Shader.TileMode.CLAMP));
        p.setAlpha(alpha);
        c.drawCircle(ax, cy, ar, p);
        p.setShader(null);
        tp.setTextAlign(Paint.Align.CENTER);
        tp.setTextSize(19 * d);
        tp.setColor(0xFFFFFFFF);
        tp.setAlpha(alpha);
        c.drawText(initials(name), ax, cy + 7 * d, tp);
        // botones: rechazar (rojo) y contestar (verde)
        float br = 24 * d;
        bAnswer.set(pill.right - 18 * d - 2 * br, cy - br, pill.right - 18 * d, cy + br);
        bDecline.set(bAnswer.left - 14 * d - 2 * br, cy - br, bAnswer.left - 14 * d, cy + br);
        p.setColor(0xFFFF3B30);
        p.setAlpha(alpha);
        c.drawCircle(bDecline.centerX(), cy, br, p);
        p.setColor(0xFF34C759);
        p.setAlpha(alpha);
        float wig = (float) Math.sin(t * 18) * (((int) (t * 1.2f)) % 2 == 0 ? 8 : 0);
        c.drawCircle(bAnswer.centerX(), cy, br, p);
        phoneGlyph(c, bDecline.centerX(), cy, 24 * d, 0xFFFFFFFF, 135);
        phoneGlyph(c, bAnswer.centerX(), cy, 24 * d, 0xFFFFFFFF, wig);
        p.setAlpha(255);
        // nombre
        float tx = ax + ar + 14 * d, maxW = bDecline.left - 10 * d - tx;
        tp.setTextAlign(Paint.Align.LEFT);
        tp.setTextSize(12.5f * d);
        tp.setColor(0x99FFFFFF);
        tp.setAlpha((int) (alpha * 0.6f));
        c.drawText(ellip("Llamada entrante", maxW), tx, cy - 6 * d, tp);
        tp.setTextSize(17.5f * d);
        tp.setColor(0xFFFFFFFF);
        tp.setAlpha(alpha);
        c.drawText(ellip(name, maxW), tx, cy + 15 * d, tp);
    }

    /** Llamada abierta: iniciales, nombre, tiempo grande y botones colgar / ir a la llamada. */
    private void drawCallExp(Canvas c, int alpha) {
        Hub.Call cl = preview ? demoCall : Hub.call;
        String name = cl == null ? "Llamada" : cl.name;
        float L = pill.left + 20 * d, R = pill.right - 20 * d, cy = pill.bottom - 48 * d;
        float ar = 24 * d, ax = L + ar;
        p.setShader(new LinearGradient(ax, cy - ar, ax, cy + ar, 0xFF9AA0AE, 0xFF5D6372, Shader.TileMode.CLAMP));
        p.setAlpha(alpha);
        c.drawCircle(ax, cy, ar, p);
        p.setShader(null);
        tp.setTextAlign(Paint.Align.CENTER);
        tp.setTextSize(18 * d);
        tp.setColor(0xFFFFFFFF);
        tp.setAlpha(alpha);
        c.drawText(initials(name), ax, cy + 6.5f * d, tp);
        float br = 24 * d;
        bHang.set(R - 2 * br, cy - br, R, cy + br);
        p.setColor(0xFFFF3B30);
        p.setAlpha(alpha);
        c.drawCircle(bHang.centerX(), cy, br, p);
        phoneGlyph(c, bHang.centerX(), cy, 24 * d, 0xFFFFFFFF, 135);
        float tx = ax + ar + 14 * d, maxW = bHang.left - 12 * d - tx;
        bOpenCall.set(pill.left, pill.top, bHang.left - 6 * d, pill.bottom);
        long sec = cl == null ? 0 : Math.max(0, (System.currentTimeMillis() - cl.since) / 1000);
        tp.setTextAlign(Paint.Align.LEFT);
        tp.setTextSize(12.5f * d);
        tp.setColor(0x99FFFFFF);
        tp.setAlpha((int) (alpha * 0.6f));
        c.drawText(ellip(name + " · en llamada", maxW), tx, cy - 14 * d, tp);
        tp.setTextSize(30 * d);
        tp.setColor(0xFF34C759);
        tp.setAlpha(alpha);
        String tm = (sec >= 3600 ? (sec / 3600) + ":" + two(sec / 60 % 60) : String.valueOf(sec / 60)) + ":" + two(sec % 60);
        c.drawText(tm, tx, cy + 18 * d, tp);
        boolean prev = playing;
        playing = true;
        bars(c, tx + tp.measureText(tm) + 12 * d, cy + 6 * d, 22 * d, 4, 0xFF34C759, alpha);
        playing = prev;
    }

    private static String two(long v) {
        return (v < 10 ? "0" : "") + v;
    }

    /** "¡Hola, Diego!" que se escribe letra por letra mientras Auri (o una manito) saluda. */
    private void drawGreet(Canvas c, int alpha) {
        float t = (SystemClock.uptimeMillis() - greetAt) / 1000f;
        float cy = pill.centerY(), h = pill.height();
        String nm = greetName();
        String full = nm.isEmpty() ? "¡Hola!" : "¡Hola, " + nm + "!";
        int n = Math.min(full.length(), Math.max(0, (int) ((t - 0.25f) / 0.055f)));
        // texto a la izquierda de la cámara y Auri a la derecha: el agujero nunca tapa las letras
        float hole = Math.max(camH, 10 * d);
        float ix = camX + hole / 2f + (pill.right - camX - hole / 2f) * 0.5f;
        if (auriOn) {
            float R = h * 0.36f;
            auri.t = t;
            auri.eyes = AuriPainter.EYE_HAPPY;
            auri.mouth = AuriPainter.M_OPEN;
            auri.mouthOpen = 0.35f + 0.25f * (float) Math.abs(Math.sin(t * 8));
            auri.armR = (float) Math.sin(t * 12) * 1.1f;
            auri.armL = 0;
            auri.squash = (float) Math.abs(Math.sin(t * 6)) * 0.08f;
            auri.lookX = 0;
            auri.blink = 1;
            auri.draw(c, ix, cy + R * 0.95f, R);
        } else {
            c.save();
            c.rotate((float) Math.sin(t * 12) * 22, ix, cy + h * 0.15f);
            tp.setTextAlign(Paint.Align.CENTER);
            tp.setTextSize(h * 0.48f);
            tp.setAlpha(alpha);
            c.drawText("👋", ix, cy + h * 0.17f, tp);
            c.restore();
        }
        tp.setTextAlign(Paint.Align.LEFT);
        tp.setTextSize(Math.min(16 * d, h * 0.44f));
        tp.setColor(0xFFFFFFFF);
        tp.setAlpha(alpha);
        float right = camX - hole / 2f - 9 * d, avail = right - pill.left - 14 * d;
        float tx = right - Math.min(avail, tp.measureText(full));
        c.drawText(ellip(full.substring(0, n), avail), tx, cy + tp.getTextSize() * 0.36f, tp);
        // chispitas al terminar de escribir
        if (n == full.length()) {
            float k = Math.min(1f, (t - 0.25f - full.length() * 0.055f) / 0.6f);
            if (k > 0 && k < 1) {
                p.setColor(0xFFFFE08A);
                p.setAlpha((int) (alpha * (1 - k)));
                float ex = tx + tp.measureText(full) + 6 * d;
                for (int i = 0; i < 3; i++) {
                    double a = -0.9 + i * 0.9;
                    c.drawCircle(ex + (float) Math.cos(a) * k * 10 * d, cy + (float) Math.sin(a) * k * 10 * d, 1.8f * d * (1 - k), p);
                }
                p.setAlpha(255);
            }
        }
    }

    private static String initials(String n) {
        if (n == null) return "";
        String t = n.trim();
        if (t.isEmpty()) return "";
        if (!Character.isLetter(t.charAt(0))) return "☎";
        String[] w = t.split("\\s+");
        String r = w[0].substring(0, 1);
        if (w.length > 1 && !w[1].isEmpty() && Character.isLetter(w[1].charAt(0))) r += w[1].substring(0, 1);
        return r.toUpperCase();
    }

    private static void send(android.app.PendingIntent pi) {
        if (pi == null) return;
        try {
            pi.send();
        } catch (Exception ignored) {
        }
    }

    private void skip(Canvas c, float cx, float cy, float s, boolean fwd) {
        int dir = fwd ? 1 : -1;
        for (int k = 0; k < 2; k++) {
            float ox = cx + dir * (k == 0 ? -s * 0.55f : s * 0.45f);
            path.rewind();
            path.moveTo(ox - dir * s * 0.55f, cy - s * 0.8f);
            path.lineTo(ox + dir * s * 0.55f, cy);
            path.lineTo(ox - dir * s * 0.55f, cy + s * 0.8f);
            path.close();
            c.drawPath(path, p);
        }
    }

    private String appLabel() {
        if (pkg == null) return "Música";
        if (pkg.toLowerCase().contains("dmg")) return "DMG Sound";
        try {
            android.content.pm.PackageManager pm = getContext().getPackageManager();
            return pm.getApplicationLabel(pm.getApplicationInfo(pkg, 0)).toString();
        } catch (Exception e) {
            return "Música";
        }
    }


    private String ellip(String s, float w) {
        if (s == null) return "";
        if (tp.measureText(s) <= w) return s;
        int n = tp.breakText(s, true, Math.max(0, w - tp.measureText("…")), null);
        return s.substring(0, Math.max(0, n)) + "…";
    }

    private static String fmt(long ms) {
        long s = ms / 1000;
        return (s / 60) + ":" + (s % 60 < 10 ? "0" : "") + (s % 60);
    }

    // ───────── toques ─────────

    @Override
    public boolean onTouchEvent(MotionEvent e) {
        if (preview) {
            if (e.getActionMasked() == MotionEvent.ACTION_UP) {
                performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK);
                if (state == ST_CALL) go(ST_CALL_EXP);
                else if (state == ST_CALL_EXP) go(ST_CALL);
                else if (state == ST_GREET) go(ST_HIDDEN);
                else setDemo((demo + 1) % 5);
            }
            return true;
        }
        if (state == ST_HIDDEN && !always) return false;
        float x = e.getX(), y = e.getY();
        tmp.set(pill);
        tmp.inset(-8 * d, -8 * d);
        if (e.getActionMasked() == MotionEvent.ACTION_DOWN) {
            if (!tmp.contains(x, y)) {
                if (state == ST_EXPANDED) {
                    boolean music = (ctl != null && (playing || !title.isEmpty())) || fbPlaying;
                    go(music ? ST_COMPACT : ST_HIDDEN);
                    return true;
                }
                if (state == ST_CALL_EXP) {
                    go(ST_CALL);
                    return true;
                }
                return false;
            }
            return true;
        }
        if (e.getActionMasked() != MotionEvent.ACTION_UP) return true;
        if (!tmp.contains(x, y)) return true;
        performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK);
        if (state == ST_CALL) { // se abre y muestra el tiempo de la llamada
            go(ST_CALL_EXP);
            return true;
        }
        if (state == ST_CALL_EXP) {
            Hub.Call cl = Hub.call;
            RectF hit = new RectF();
            if (cl != null && inflate(bHang, hit, 10).contains(x, y)) send(cl.decline != null ? cl.decline : cl.open);
            else if (cl != null && bOpenCall.contains(x, y)) send(cl.open);
            go(ST_CALL);
            return true;
        }
        if (state == ST_RING) {
            Hub.Call cl = Hub.call;
            if (cl == null) return true;
            RectF hit = new RectF();
            if (inflate(bAnswer, hit, 10).contains(x, y)) send(cl.answer != null ? cl.answer : cl.open);
            else if (inflate(bDecline, hit, 10).contains(x, y)) send(cl.decline);
            else send(cl.open);
            return true;
        }
        if (state == ST_GREET) {
            greetThenPlayer = true;
            endGreet();
            return true;
        }
        if (state == ST_HIDDEN && ctl == null && !fbPlaying) {
            // en reposo: primero saluda y luego abre tu música
            greet();
            greetThenPlayer = true;
            return true;
        }
        if (state == ST_COMPACT || state == ST_HIDDEN || state == ST_CHARGE) {
            if (title.isEmpty() && ctl == null) {
                String mp = MediaListener.musicPackage(getContext());
                if (mp != null) pkg = mp;
                appName = appLabel();
            }
            go(ST_EXPANDED);
            return true;
        }
        if (state != ST_EXPANDED) return true;
        expandedAt = SystemClock.uptimeMillis();
        if (ctl == null) {
            RectF hit = new RectF();
            if (inflate(bPlay, hit, 14).contains(x, y)) mediaKey(android.view.KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE);
            else if (inflate(bPrev, hit, 14).contains(x, y)) mediaKey(android.view.KeyEvent.KEYCODE_MEDIA_PREVIOUS);
            else if (inflate(bNext, hit, 14).contains(x, y)) mediaKey(android.view.KeyEvent.KEYCODE_MEDIA_NEXT);
            else if (x < pill.centerX() && y < bArt.bottom + 6 * d) {
                if (listener != null) listener.onOpenMusic(pkg);
            } else go(restState());
            invalidate();
            return true;
        }
        MediaController.TransportControls tc = ctl.getTransportControls();
        RectF hit = new RectF();
        if (inflate(bPlay, hit, 14).contains(x, y)) {
            if (playing) tc.pause();
            else tc.play();
        } else if (inflate(bPrev, hit, 14).contains(x, y)) tc.skipToPrevious();
        else if (inflate(bNext, hit, 14).contains(x, y)) tc.skipToNext();
        else if (bBar.contains(x, y) && dur > 0) {
            float f = (x - (bBar.left + 44 * d)) / (bBar.width() - 88 * d);
            tc.seekTo((long) (Math.max(0, Math.min(1, f)) * dur));
        } else if (x < pill.centerX() && y < bArt.bottom + 6 * d) {
            if (listener != null) listener.onOpenMusic(pkg);
        } else go(restState());
        invalidate();
        return true;
    }

    private RectF inflate(RectF r, RectF out, float pad) {
        out.set(r);
        out.inset(-pad * d, -pad * d);
        return out;
    }
}
