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

    private static final int ST_HIDDEN = 0, ST_COMPACT = 1, ST_EXPANDED = 2, ST_CHARGE = 3, ST_CALL = 4, ST_RING = 5, ST_GREET = 6, ST_CALL_EXP = 7, ST_NOTIF = 8;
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
        if (aod || Hub.call != null || state == ST_EXPANDED || state == ST_NOTIF) return;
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
        if (Hub.notifAt != this.seenNotifAt) {
            this.seenNotifAt = Hub.notifAt;
            popAt = Hub.notifAt + 260;
        }
        notifsChanged();
        update();
        invalidate();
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
        closeReply();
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
        if (on && state == ST_NOTIF) closeNotif();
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
        if (state == ST_EXPANDED || state == ST_GREET || state == ST_NOTIF) {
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
        if (st != ST_NOTIF) {
            closeReply();
            cardDx = 0;
        }
        if (sizeWish != null) sizeWish.wantTall(st == ST_RING || st == ST_CALL_EXP || st == ST_EXPANDED || st == ST_NOTIF);
        if (st == ST_CALL_EXP) callExpAt = SystemClock.uptimeMillis();
        rectFor(st, to);
        if (anim != null) anim.cancel();
        anim = ValueAnimator.ofFloat(0, 1);
        anim.setDuration(animMode == 2 ? 700 : st == ST_EXPANDED || st == ST_NOTIF ? 520 : 420);
        if (animMode == 0) anim.setInterpolator(new android.view.animation.PathInterpolator(0.2f, 0f, 0f, 1f));
        else anim.setInterpolator(new OvershootInterpolator(st == ST_HIDDEN ? 0.6f : animMode == 2 ? 2.2f : 1.15f));
        anim.addUpdateListener(a -> {
            morph = (float) a.getAnimatedValue();
            invalidate();
        });
        anim.start();
        if (st == ST_EXPANDED) expandedAt = SystemClock.uptimeMillis();
        if (st == ST_NOTIF) notifOpenAt = SystemClock.uptimeMillis();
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
            case ST_NOTIF:
                r.set(12 * d, camY - h / 2, W - 12 * d, camY - h / 2 + notifTop() + 150 * d);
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
        if (r.width() < r.height() && st != ST_EXPANDED && st != ST_NOTIF && st != ST_RING) r.set(r.centerX() - r.height() / 2, r.top, r.centerX() + r.height() / 2, r.bottom);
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
        long now0 = SystemClock.uptimeMillis();
        boolean swipe = state == ST_NOTIF && cardDx != 0;
        int sc = -1;
        if (swipe) {
            drawRestUnder(c); // la isla en reposo queda debajo, tapando la cámara
            float f = Math.min(1f, Math.abs(cardDx) / (getWidth() * 0.7f));
            sc = c.saveLayerAlpha(0, 0, getWidth(), getHeight(), (int) (255 * (1 - f * 0.9f)));
            c.translate(cardDx, 0);
            c.rotate(cardDx / getWidth() * 5f, pill.centerX(), pill.top);
        }
        drawIsland(c);
        if (sc >= 0) c.restoreToCount(sc);
        drawGrains(c, now0);
        if (!aod && isShown() && (waveT(now0) >= 0 || now0 - popAt < 700 || grainDx != 0)) postInvalidateOnAnimation();
    }

    private void drawIsland(Canvas c) {
        float wave = waveT(SystemClock.uptimeMillis());
        if (state == ST_HIDDEN && morph >= 1 && !always && wave < 0) return;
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
        if (wave >= 0) {
            // el aviso llega: la isla se infla un poco y late
            float bump = (float) Math.sin(Math.min(1f, wave / 0.22f) * Math.PI);
            pill.inset(-bump * 5 * d, -bump * 2.5f * d);
        }
        boolean big = state == ST_EXPANDED || state == ST_NOTIF;
        float rad = Math.min(pill.height() / 2f, big ? (state == ST_NOTIF ? 40 * d : 44 * d) : state == ST_RING || state == ST_CALL_EXP ? 46 * d : pill.height() / 2f);
        if (big && morph < 1) rad = pill.height() / 2f + ((state == ST_NOTIF ? 40 : 44) * d - pill.height() / 2f) * Math.min(1, morph);
        drawGlows(c, rad, now, tt);
        if (wave >= 0) drawWave(c, rad, wave);
        p.setShader(null);
        p.setStyle(Paint.Style.FILL);
        p.setColor(wave >= 0 ? mix(0xFF000000, WAVE_FILL, waveEnv(wave) * 0.92f) : 0xFF000000);
        if (shape == 0 && roundK >= 0.999f) c.drawRoundRect(pill, rad, rad, p);
        else c.drawPath(shapePath(pill, rad, shp), p);
        drawBorder(c, rad, tt);
        if (big) {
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
            case ST_NOTIF:
                drawNotif(c, alpha);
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
        if (state == ST_NOTIF && replyBar == null && sentAt == 0 && cardDx == 0 && SystemClock.uptimeMillis() - notifOpenAt > 9000) {
            closeNotif();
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
        else if (state == ST_NOTIF) invalidateSoon(sentAt != 0 ? 16 : 400);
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
        boolean glow = glowNotif && now - Hub.glowAt < 2800 || waveT(now) >= 0;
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
        if (notifTouch(e)) return true;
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

    // ───────── avisos junto a la isla (Aura 5.5) ─────────
    // Llegan como un punto al lado de la isla, con una onda verde. Tocarlo abre el aviso en la isla
    // (ver, responder o descartar); deslizar el punto o la tarjeta lo descarta.

    /** Abre un aviso; en la pantalla de bloqueo primero desbloquea. */
    interface Opener {
        void open(android.app.PendingIntent pi, String pkg);
    }

    private static final int WAVE_FILL = 0xFF17B95C, WAVE_RING = 0xFF2BE38A;
    private static final long WAVE_MS = 1900;
    private Opener opener;
    private Hub.Notif cur;
    private long seenNotifAt, popAt, notifOpenAt, sentAt;
    private boolean sentOk;
    private float cardDx, grainDx, downX, downY;
    private int dragMode; // 0 nada · 1 punto · 2 tarjeta
    private boolean dragH, dragV;
    private ValueAnimator swipeAnim;
    private final RectF gHit = new RectF(), bReply = new RectF(), bOpen = new RectF(), bDismiss = new RectF(), bMore = new RectF(), rest = new RectF(), av = new RectF();
    private android.widget.LinearLayout replyBar;
    private android.widget.EditText replyEt;
    private String replyKey;

    void setOpener(Opener o) {
        opener = o;
    }

    private boolean notifOn() {
        return glowNotif && !overlay && !preview;
    }

    /** Altura libre arriba de la tarjeta (la cámara). */
    private float notifTop() {
        return Math.max(20 * d, camH + 12 * d);
    }

    /** 0..1 mientras dura la onda verde de un aviso nuevo; -1 si no hay onda. */
    private float waveT(long now) {
        if (!notifOn() || aod || Hub.notifAt == 0) return -1;
        long k = now - Hub.notifAt;
        if (k < 0 || k >= WAVE_MS) return -1;
        if (state == ST_NOTIF || state == ST_RING || state == ST_CALL_EXP || state == ST_EXPANDED) return -1;
        return k / (float) WAVE_MS;
    }

    private static float waveEnv(float t) {
        return t < 0.07f ? t / 0.07f : t < 0.5f ? 1f : Math.max(0f, (1 - t) / 0.5f);
    }

    private static int mix(int a, int b, float f) {
        f = Math.max(0, Math.min(1, f));
        int ar = (a >> 16) & 255, ag = (a >> 8) & 255, ab = a & 255;
        int br = (b >> 16) & 255, bg = (b >> 8) & 255, bb = b & 255;
        return 0xFF000000 | (Math.round(ar + (br - ar) * f) << 16) | (Math.round(ag + (bg - ag) * f) << 8) | Math.round(ab + (bb - ab) * f);
    }

    /** Ondas verdes que salen de la isla, una tras otra, y un resplandor suave. */
    private void drawWave(Canvas c, float rad, float t) {
        float env = waveEnv(t);
        gp.setShader(null);
        gp.setStyle(Paint.Style.STROKE);
        gp.setColor(WAVE_RING);
        gp.setMaskFilter(blurBig);
        gp.setStrokeWidth(9 * d);
        gp.setAlpha((int) (170 * env));
        c.drawRoundRect(pill, rad, rad, gp);
        gp.setMaskFilter(null);
        float ms = t * WAVE_MS;
        for (int i = 0; i < 3; i++) {
            float k = (ms - i * 260) / 1150f;
            if (k <= 0 || k >= 1) continue;
            float e = 1 - (1 - k) * (1 - k) * (1 - k);
            gr.set(pill);
            gr.inset(-e * 34 * d, -e * 21 * d);
            gp.setStrokeWidth((3.2f - 2.2f * e) * d);
            gp.setAlpha((int) (215 * (1 - k) * (i == 0 ? 1f : 0.75f)));
            float rr = Math.min(gr.height() / 2f, rad + e * 21 * d);
            c.drawRoundRect(gr, rr, rr, gp);
        }
    }

    /** Mientras deslizas la tarjeta, la isla en reposo se queda tapando la cámara. */
    private void drawRestUnder(Canvas c) {
        rectFor(restState(), rest);
        if (rest.isEmpty()) return;
        p.setShader(null);
        p.setStyle(Paint.Style.FILL);
        p.setColor(0xFF000000);
        float rr = rest.height() / 2f;
        c.drawRoundRect(rest, rr, rr, p);
    }

    /** Los "granitos": hasta tres puntos al lado de la isla con el ícono de cada app. */
    private void drawGrains(Canvas c, long now) {
        gHit.setEmpty();
        if (!notifOn() || Hub.notifs.isEmpty() || pill.isEmpty()) return;
        if (!(state == ST_HIDDEN || state == ST_COMPACT || state == ST_CHARGE)) return;
        if (state == ST_HIDDEN && morph < 1) return;
        int n = Math.min(3, Hub.notifs.size());
        float g = Math.max(15 * d, Math.min(22 * d, pill.height() * 0.66f));
        float step = g * 0.6f;
        float auriPad = auriOn && !aod ? Math.max(pill.height() * 0.5f, 9 * d) * 0.45f : 0;
        float W = getWidth();
        int dir = 1;
        float x0 = pill.right + auriPad + 7 * d + g / 2;
        if (x0 + step * (n - 1) + g / 2 > W - 4 * d) {
            dir = -1;
            x0 = pill.left - (auriOn && !aod ? pill.height() * 0.65f : 0) - 7 * d - g / 2;
        }
        float cy = pill.centerY();
        float pk = Math.max(0, Math.min(1, (now - popAt) / 520f));
        float pop = popAt == 0 ? 1 : overshoot(pk);
        float fade = 1 - Math.min(1f, Math.abs(grainDx) / (90 * d));
        int baseA = (int) (255 * fade * (aod ? 0.55f : 1f));
        for (int i = n - 1; i >= 0; i--) {
            Hub.Notif it = Hub.notifs.get(i);
            // el más nuevo sale de la isla y empuja a los demás un lugar hacia afuera
            float slot = pk < 1 && i > 0 ? i - (1 - Math.min(1f, pop)) : i;
            float cx = x0 + dir * step * slot + grainDx;
            float s = 1f;
            if (i == 0 && pk < 1) {
                float from = x0 - dir * g * 0.9f;
                cx = from + (cx - from) * pop;
                s = 0.3f + 0.7f * Math.min(1.1f, pop);
            }
            float r = g / 2 * s;
            // borde negro que lo separa del fondo, como la isla
            gp.setShader(null);
            gp.setMaskFilter(null);
            gp.setStyle(Paint.Style.FILL);
            gp.setColor(0xFF000000);
            gp.setAlpha(baseA);
            c.drawCircle(cx, cy, r + 1.6f * d, gp);
            if (i == 2 && Hub.notifs.size() > 3) {
                gp.setColor(0xFF1E1F24);
                gp.setAlpha(baseA);
                c.drawCircle(cx, cy, r, gp);
                tp.setTextAlign(Paint.Align.CENTER);
                tp.setTextSize(r * 0.92f);
                tp.setColor(0xFFFFFFFF);
                tp.setAlpha(baseA);
                c.drawText("+" + (Hub.notifs.size() - 2), cx, cy + r * 0.33f, tp);
                continue;
            }
            drawRoundBitmap(c, it.icon, cx, cy, r, it.color, baseA);
            if (i == 0 && !aod) {
                // anillo fino del color de la app; con la onda, brilla en verde
                float wt = waveT(now);
                gp.setStyle(Paint.Style.STROKE);
                gp.setStrokeWidth(1.4f * d);
                gp.setColor(wt >= 0 ? WAVE_RING : lighten(it.color));
                gp.setAlpha((int) (baseA * (wt >= 0 ? 0.6f + 0.4f * waveEnv(wt) : 0.55f)));
                c.drawCircle(cx, cy, r + 0.8f * d, gp);
                gp.setStyle(Paint.Style.FILL);
            }
        }
        float a = x0, b = x0 + dir * step * (n - 1);
        gHit.set(Math.min(a, b) - g / 2, cy - g / 2, Math.max(a, b) + g / 2, cy + g / 2);
        gHit.offset(grainDx, 0);
        gHit.inset(-12 * d, -12 * d);
    }

    private static float overshoot(float k) {
        float t = k - 1;
        return t * t * ((2.2f + 1) * t + 2.2f) + 1;
    }

    private static int lighten(int col) {
        int r = (col >> 16) & 255, g = (col >> 8) & 255, b = col & 255;
        float lum = (0.299f * r + 0.587f * g + 0.114f * b) / 255f;
        return lum < 0.45f ? mix(col | 0xFF000000, 0xFFFFFFFF, 0.45f) : col | 0xFF000000;
    }

    private final Matrix bm = new Matrix();

    /** Dibuja un ícono o una foto recortados en círculo; sin imagen, un punto del color de la app. */
    private void drawRoundBitmap(Canvas c, Bitmap b, float cx, float cy, float r, int col, int alpha) {
        if (b == null || b.isRecycled()) {
            gp.setStyle(Paint.Style.FILL);
            gp.setColor(col | 0xFF000000);
            gp.setAlpha(alpha);
            c.drawCircle(cx, cy, r, gp);
            return;
        }
        BitmapShader sh = new BitmapShader(b, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP);
        float sc = (2 * r) / Math.min(b.getWidth(), b.getHeight());
        bm.setScale(sc, sc);
        bm.postTranslate(cx - b.getWidth() * sc / 2, cy - b.getHeight() * sc / 2);
        sh.setLocalMatrix(bm);
        gp.setStyle(Paint.Style.FILL);
        gp.setShader(sh);
        gp.setAlpha(alpha);
        c.drawCircle(cx, cy, r, gp);
        gp.setShader(null);
    }

    private static String ago(long t) {
        long s = Math.max(0, (System.currentTimeMillis() - t) / 1000);
        if (s < 60) return "ahora";
        if (s < 3600) return "hace " + (s / 60) + " min";
        java.util.Calendar k = java.util.Calendar.getInstance();
        k.setTimeInMillis(t);
        int h = k.get(java.util.Calendar.HOUR), m = k.get(java.util.Calendar.MINUTE);
        return (h == 0 ? 12 : h) + ":" + (m < 10 ? "0" : "") + m + (k.get(java.util.Calendar.AM_PM) == 0 ? " a. m." : " p. m.");
    }

    /** Parte un texto en hasta dos líneas del ancho dado, con puntos suspensivos al final. */
    private String[] twoLines(String s, float w) {
        if (s == null) s = "";
        s = s.replace('\n', ' ').trim();
        if (tp.measureText(s) <= w) return new String[]{s, ""};
        int n = tp.breakText(s, true, w, null);
        int sp = s.lastIndexOf(' ', n);
        if (sp > n * 0.6f) n = sp;
        String a = s.substring(0, n).trim(), rest = s.substring(n).trim();
        return new String[]{a, ellip(rest, w)};
    }

    /** La tarjeta del aviso dentro de la isla: app, hora, foto, título, texto y botones. */
    private void drawNotif(Canvas c, int alpha) {
        Hub.Notif n = cur;
        if (n == null) return;
        float L = pill.left + 20 * d, R = pill.right - 20 * d, T = pill.top + notifTop();
        int col = lighten(n.color);
        // fila de arriba: ícono pequeño, nombre de la app y hora
        drawRoundBitmap(c, n.icon, L + 8 * d, T + 2 * d, 8 * d, n.color, alpha);
        tp.setTextAlign(Paint.Align.LEFT);
        tp.setTextSize(12.5f * d);
        tp.setColor(col);
        tp.setAlpha(alpha);
        String app = ellip(n.app == null ? "" : n.app, (R - L) * 0.5f);
        c.drawText(app, L + 22 * d, T + 6.5f * d, tp);
        float ax = L + 22 * d + tp.measureText(app);
        tp.setColor(0x80FFFFFF);
        tp.setAlpha((int) (alpha * 0.5f));
        c.drawText("  ·  " + ago(n.time), ax, T + 6.5f * d, tp);
        int total = Hub.notifs.size(), idx = Math.max(0, Hub.notifs.indexOf(n));
        bMore.setEmpty();
        if (total > 1) {
            String more = (idx + 1) + " de " + total + "  ›";
            tp.setTextAlign(Paint.Align.RIGHT);
            tp.setTextSize(12 * d);
            tp.setColor(0xFFFFFFFF);
            tp.setAlpha((int) (alpha * 0.55f));
            c.drawText(more, R, T + 6.5f * d, tp);
            float mw = tp.measureText(more);
            bMore.set(R - mw - 12 * d, T - 12 * d, R + 12 * d, T + 18 * d);
        }
        // foto o ícono grande, título y texto
        float aT = T + 24 * d, as = 46 * d;
        av.set(L, aT, L + as, aT + as);
        if (n.photo != null) drawRoundBitmap(c, n.photo, av.centerX(), av.centerY(), as / 2, n.color, alpha);
        else {
            c.save();
            path.rewind();
            path.addRoundRect(av, 14 * d, 14 * d, Path.Direction.CW);
            c.clipPath(path);
            if (n.icon != null) {
                p.setAlpha(alpha);
                tmp.set(av);
                c.drawBitmap(n.icon, null, tmp, p);
                p.setAlpha(255);
            } else {
                p.setColor(n.color | 0xFF000000);
                p.setAlpha(alpha);
                c.drawRect(av, p);
            }
            c.restore();
        }
        float tx = av.right + 13 * d, tw = R - tx;
        tp.setTextAlign(Paint.Align.LEFT);
        tp.setTextSize(16.5f * d);
        tp.setColor(0xFFFFFFFF);
        tp.setAlpha(alpha);
        c.drawText(ellip(n.title.isEmpty() ? n.app : n.title, tw), tx, aT + 16 * d, tp);
        tp.setTextSize(14 * d);
        String[] ln = twoLines(n.text, tw);
        tp.setColor(0xFFFFFFFF);
        tp.setAlpha((int) (alpha * 0.72f));
        c.drawText(ln[0], tx, aT + 36 * d, tp);
        if (!ln[1].isEmpty()) c.drawText(ln[1], tx, aT + 54 * d, tp);
        // botones
        float bb = pill.bottom - 16 * d, bt = bb - 38 * d, gap = 8 * d;
        boolean demo = n.open == null && n.reply == null;
        int k = n.reply != null ? 3 : 2;
        float bw = (R - L - gap * (k - 1)) / k;
        float x = L;
        bReply.setEmpty();
        if (n.reply != null) {
            bReply.set(x, bt, x + bw, bb);
            x += bw + gap;
        }
        bOpen.set(x, bt, x + bw, bb);
        x += bw + gap;
        bDismiss.set(x, bt, x + bw, bb);
        if (sentAt != 0) {
            // respuesta enviada: un check verde en lugar de los botones
            float k2 = Math.min(1f, (SystemClock.uptimeMillis() - sentAt) / 260f);
            tmp.set(L, bt, R, bb);
            p.setColor(sentOk ? WAVE_FILL : 0xFF8A2C2C);
            p.setAlpha((int) (alpha * k2));
            c.drawRoundRect(tmp, 19 * d, 19 * d, p);
            p.setAlpha(255);
            tp.setTextAlign(Paint.Align.CENTER);
            tp.setTextSize(14.5f * d);
            tp.setColor(0xFFFFFFFF);
            tp.setAlpha((int) (alpha * k2));
            c.drawText(sentOk ? "✓  Respuesta enviada" : "No se pudo enviar", tmp.centerX(), tmp.centerY() + 5 * d, tp);
            return;
        }
        if (!bReply.isEmpty()) pillButton(c, bReply, "Responder", WAVE_FILL, alpha);
        pillButton(c, bOpen, demo ? "Entendido" : "Abrir", 0x2EFFFFFF, alpha);
        pillButton(c, bDismiss, "Descartar", 0x2EFFFFFF, alpha);
    }

    private void pillButton(Canvas c, RectF r, String label, int fill, int alpha) {
        p.setShader(null);
        p.setStyle(Paint.Style.FILL);
        p.setColor(fill);
        p.setAlpha((int) (((fill >>> 24) & 255) * alpha / 255f));
        c.drawRoundRect(r, r.height() / 2, r.height() / 2, p);
        p.setAlpha(255);
        tp.setTextAlign(Paint.Align.CENTER);
        tp.setTextSize(14 * d);
        tp.setColor(0xFFFFFFFF);
        tp.setAlpha(alpha);
        c.drawText(ellip(label, r.width() - 12 * d), r.centerX(), r.centerY() + 5 * d, tp);
    }

    /** La lista de avisos cambió: actualiza la tarjeta abierta o la cierra si ya no hay nada. */
    private void notifsChanged() {
        if (state != ST_NOTIF || cur == null) return;
        Hub.Notif fresh = Hub.notif(cur.key);
        if (fresh != null) {
            cur = fresh;
            return;
        }
        if (replyBar != null || sentAt != 0 || cardDx != 0) return;
        if (!Hub.notifs.isEmpty()) cur = Hub.notifs.get(0);
        else closeNotif();
    }

    private void openNotif(int i) {
        if (Hub.notifs.isEmpty()) return;
        cur = Hub.notifs.get(Math.max(0, Math.min(i, Hub.notifs.size() - 1)));
        sentAt = 0;
        cardDx = 0;
        performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK);
        go(ST_NOTIF);
    }

    private void closeNotif() {
        closeReply();
        sentAt = 0;
        cardDx = 0;
        if (state == ST_NOTIF) go(restState());
    }

    /** Pasa directo al reposo, sin animar la tarjeta (ya salió volando). */
    private void snapRest() {
        closeReply();
        if (anim != null) anim.cancel();
        anim = null;
        sentAt = 0;
        cardDx = 0;
        state = restState();
        shownState = state;
        rectFor(state, to);
        from.set(to);
        pill.set(to);
        morph = 1f;
        if (sizeWish != null) sizeWish.wantTall(false);
        invalidate();
    }

    static void sendPi(Context cx, android.app.PendingIntent pi, String pkg) {
        if (pi != null) {
            try {
                if (android.os.Build.VERSION.SDK_INT >= 34) {
                    android.app.ActivityOptions ao = android.app.ActivityOptions.makeBasic();
                    ao.setPendingIntentBackgroundActivityStartMode(android.app.ActivityOptions.MODE_BACKGROUND_ACTIVITY_START_ALLOWED);
                    pi.send(cx, 0, null, null, null, null, ao.toBundle());
                } else pi.send();
                return;
            } catch (Exception ignored) {
            }
        }
        if (pkg == null) return;
        try {
            android.content.Intent li = cx.getPackageManager().getLaunchIntentForPackage(pkg);
            if (li != null) {
                li.addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK);
                cx.startActivity(li);
            }
        } catch (Exception ignored) {
        }
    }

    private void openCur() {
        Hub.Notif n = cur;
        if (n == null) return;
        boolean demo = n.open == null && n.reply == null;
        if (!demo) {
            if (opener != null) opener.open(n.open, n.pkg);
            else sendPi(getContext(), n.open, n.pkg);
        }
        if (n.autoCancel || demo) Hub.dismissNotif(n);
        closeNotif();
    }

    private void animSwipe(float from, float to, long ms, boolean card, Runnable end) {
        if (swipeAnim != null) swipeAnim.cancel();
        swipeAnim = ValueAnimator.ofFloat(from, to);
        swipeAnim.setDuration(ms);
        swipeAnim.setInterpolator(end != null ? new android.view.animation.DecelerateInterpolator(1.6f) : new OvershootInterpolator(1.4f));
        swipeAnim.addUpdateListener(a -> {
            float v = (float) a.getAnimatedValue();
            if (card) cardDx = v;
            else grainDx = v;
            invalidate();
        });
        if (end != null) swipeAnim.addListener(new android.animation.AnimatorListenerAdapter() {
            boolean cancelled;

            @Override
            public void onAnimationCancel(android.animation.Animator a) {
                cancelled = true;
            }

            @Override
            public void onAnimationEnd(android.animation.Animator a) {
                if (!cancelled) end.run();
            }
        });
        swipeAnim.start();
    }

    /** La tarjeta sale volando hacia un lado y el aviso se descarta; si hay otro, entra el siguiente. */
    private void flyCard(int sign) {
        performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK);
        closeReply();
        animSwipe(cardDx, sign * getWidth() * 1.1f, 230, true, () -> {
            Hub.Notif gone = cur;
            cardDx = 0;
            Hub.notifs.remove(gone);
            if (!Hub.notifs.isEmpty()) {
                cur = Hub.notifs.get(0);
                notifOpenAt = SystemClock.uptimeMillis();
                animSwipe(-sign * getWidth() * 0.35f, 0, 340, true, null);
            } else snapRest();
            Hub.dismissNotif(gone);
        });
    }

    private void flyGrain(int sign) {
        performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK);
        animSwipe(grainDx, sign * 110 * d, 200, false, () -> {
            grainDx = 0;
            if (!Hub.notifs.isEmpty()) {
                Hub.Notif gone = Hub.notifs.get(0);
                popAt = SystemClock.uptimeMillis();
                Hub.dismissNotif(gone);
            }
            invalidate();
        });
    }

    /** Gestos de los avisos: tocar el punto lo abre, deslizarlo lo descarta; la tarjeta igual. */
    private boolean notifTouch(MotionEvent e) {
        if (!notifOn()) return false;
        float x = e.getX(), y = e.getY();
        float slop = 8 * d;
        switch (e.getActionMasked()) {
            case MotionEvent.ACTION_DOWN: {
                dragMode = 0;
                dragH = dragV = false;
                downX = x;
                downY = y;
                if (state == ST_NOTIF) {
                    tmp.set(pill);
                    tmp.inset(-8 * d, -8 * d);
                    if (tmp.contains(x, y)) {
                        dragMode = 2;
                        notifOpenAt = SystemClock.uptimeMillis();
                        if (getParent() != null) getParent().requestDisallowInterceptTouchEvent(true);
                    } else closeNotif();
                    return true;
                }
                if (!gHit.isEmpty() && gHit.contains(x, y)) {
                    dragMode = 1;
                    if (swipeAnim != null) swipeAnim.cancel();
                    if (getParent() != null) getParent().requestDisallowInterceptTouchEvent(true);
                    return true;
                }
                return false;
            }
            case MotionEvent.ACTION_MOVE: {
                if (dragMode == 0) return false;
                float dx = x - downX, dy = y - downY;
                if (!dragH && !dragV) {
                    if (Math.abs(dx) > slop && Math.abs(dx) > Math.abs(dy)) dragH = true;
                    else if (Math.abs(dy) > slop * 2) dragV = true;
                }
                if (dragH) {
                    if (dragMode == 1) grainDx = dx;
                    else if (sentAt == 0) cardDx = dx;
                    invalidate();
                }
                return true;
            }
            case MotionEvent.ACTION_UP:
            case MotionEvent.ACTION_CANCEL: {
                int mode = dragMode;
                dragMode = 0;
                if (mode == 0) return false;
                boolean up = e.getActionMasked() == MotionEvent.ACTION_UP;
                if (mode == 1) {
                    if (dragH) {
                        if (Math.abs(grainDx) > 34 * d && up) flyGrain(grainDx > 0 ? 1 : -1);
                        else animSwipe(grainDx, 0, 320, false, null);
                    } else if (up && !dragV) openNotif(0);
                    return true;
                }
                if (dragH) {
                    if (Math.abs(cardDx) > pill.width() * 0.28f && up) flyCard(cardDx > 0 ? 1 : -1);
                    else animSwipe(cardDx, 0, 340, true, null);
                    return true;
                }
                if (dragV) {
                    if (up && y - downY < -30 * d) closeNotif();
                    return true;
                }
                if (up) tapCard(x, y);
                return true;
            }
        }
        return dragMode != 0;
    }

    private void tapCard(float x, float y) {
        if (cur == null || sentAt != 0) return;
        RectF hit = new RectF();
        performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK);
        if (!bReply.isEmpty() && inflate(bReply, hit, 4).contains(x, y)) openReply();
        else if (inflate(bDismiss, hit, 4).contains(x, y)) flyCard(1);
        else if (inflate(bOpen, hit, 4).contains(x, y)) openCur();
        else if (!bMore.isEmpty() && bMore.contains(x, y)) {
            int i = Hub.notifs.indexOf(cur);
            cur = Hub.notifs.get((i + 1) % Hub.notifs.size());
            closeReply();
            animSwipe(getWidth() * 0.3f, 0, 340, true, null);
        } else openCur();
    }

    // ───────── responder desde la isla ─────────

    private void openReply() {
        Hub.Notif n = cur;
        if (n == null || n.reply == null || !(getParent() instanceof android.widget.FrameLayout)) return;
        android.widget.FrameLayout fl = (android.widget.FrameLayout) getParent();
        closeReply();
        Context cx = getContext();
        android.widget.LinearLayout bar = new android.widget.LinearLayout(cx);
        bar.setOrientation(android.widget.LinearLayout.HORIZONTAL);
        bar.setGravity(android.view.Gravity.CENTER_VERTICAL);
        android.graphics.drawable.GradientDrawable bg = new android.graphics.drawable.GradientDrawable();
        bg.setColor(0xF5101113);
        bg.setCornerRadius(26 * d);
        bg.setStroke(Math.max(1, Math.round(d)), 0x2EFFFFFF);
        bar.setBackground(bg);
        bar.setPadding(Math.round(18 * d), Math.round(5 * d), Math.round(5 * d), Math.round(5 * d));
        final android.widget.EditText et = new android.widget.EditText(cx);
        et.setBackground(null);
        et.setTextColor(0xFFFFFFFF);
        et.setHintTextColor(0x80FFFFFF);
        String who = n.title == null || n.title.isEmpty() ? n.app : n.title;
        et.setHint("Responder a " + who);
        et.setTextSize(android.util.TypedValue.COMPLEX_UNIT_SP, 15);
        et.setTypeface(tp.getTypeface());
        et.setInputType(android.text.InputType.TYPE_CLASS_TEXT | android.text.InputType.TYPE_TEXT_FLAG_CAP_SENTENCES
                | android.text.InputType.TYPE_TEXT_FLAG_AUTO_CORRECT);
        et.setHorizontallyScrolling(false);
        et.setMaxLines(4);
        et.setImeOptions(android.view.inputmethod.EditorInfo.IME_ACTION_SEND);
        et.setPadding(0, Math.round(8 * d), Math.round(8 * d), Math.round(8 * d));
        et.setOnEditorActionListener((v, a, ev) -> {
            if (a == android.view.inputmethod.EditorInfo.IME_ACTION_SEND) {
                sendReply();
                return true;
            }
            return false;
        });
        bar.addView(et, new android.widget.LinearLayout.LayoutParams(0, -2, 1f));
        View send = new View(cx) {
            final Paint sp = new Paint(Paint.ANTI_ALIAS_FLAG);
            final Path ar = new Path();

            @Override
            protected void onDraw(Canvas c) {
                float w = getWidth(), h = getHeight(), r = Math.min(w, h) / 2f;
                sp.setStyle(Paint.Style.FILL);
                sp.setColor(WAVE_FILL);
                c.drawCircle(w / 2, h / 2, r, sp);
                // flecha de enviar
                sp.setColor(0xFFFFFFFF);
                sp.setStyle(Paint.Style.STROKE);
                sp.setStrokeWidth(2.2f * d);
                sp.setStrokeCap(Paint.Cap.ROUND);
                sp.setStrokeJoin(Paint.Join.ROUND);
                float cxx = w / 2, cyy = h / 2, s = r * 0.42f;
                ar.rewind();
                ar.moveTo(cxx, cyy + s);
                ar.lineTo(cxx, cyy - s);
                ar.moveTo(cxx - s * 0.75f, cyy - s * 0.25f);
                ar.lineTo(cxx, cyy - s);
                ar.lineTo(cxx + s * 0.75f, cyy - s * 0.25f);
                c.drawPath(ar, sp);
            }
        };
        send.setContentDescription("Enviar respuesta");
        send.setOnClickListener(v -> sendReply());
        int sz = Math.round(40 * d);
        bar.addView(send, new android.widget.LinearLayout.LayoutParams(sz, sz));
        android.widget.FrameLayout.LayoutParams lp = new android.widget.FrameLayout.LayoutParams(-1, -2, android.view.Gravity.TOP);
        lp.leftMargin = lp.rightMargin = Math.round(12 * d);
        lp.topMargin = Math.round(getTop() + to.bottom + 10 * d);
        bar.setElevation(getElevation() + 2 * d);
        fl.addView(bar, lp);
        bar.setAlpha(0f);
        bar.setTranslationY(-14 * d);
        bar.animate().alpha(1f).translationY(0).setDuration(260).setInterpolator(new android.view.animation.DecelerateInterpolator(2f)).start();
        replyBar = bar;
        replyEt = et;
        replyKey = n.key;
        notifOpenAt = SystemClock.uptimeMillis();
        et.requestFocus();
        et.postDelayed(() -> {
            try {
                android.view.inputmethod.InputMethodManager im = (android.view.inputmethod.InputMethodManager) cx.getSystemService(Context.INPUT_METHOD_SERVICE);
                if (im != null) im.showSoftInput(et, android.view.inputmethod.InputMethodManager.SHOW_IMPLICIT);
            } catch (Exception ignored) {
            }
        }, 90);
    }

    private void closeReply() {
        if (replyBar == null) return;
        final View bar = replyBar;
        android.widget.EditText et = replyEt;
        replyBar = null;
        replyEt = null;
        try {
            android.view.inputmethod.InputMethodManager im = (android.view.inputmethod.InputMethodManager) getContext().getSystemService(Context.INPUT_METHOD_SERVICE);
            if (im != null && et != null) im.hideSoftInputFromWindow(et.getWindowToken(), 0);
        } catch (Exception ignored) {
        }
        if (bar.getParent() instanceof android.view.ViewGroup) {
            final android.view.ViewGroup pg = (android.view.ViewGroup) bar.getParent();
            bar.animate().alpha(0f).translationY(-10 * d).setDuration(180).withEndAction(() -> pg.removeView(bar)).start();
        }
    }

    /** Envía la respuesta por la acción "Responder" de la propia notificación (como desde la barra de Android). */
    private void sendReply() {
        if (replyEt == null) return;
        String text = replyEt.getText().toString().trim();
        if (text.isEmpty()) return;
        Hub.Notif n = Hub.notif(replyKey);
        if (n == null) n = cur;
        boolean ok = false;
        if (n != null && n.reply != null) {
            try {
                android.app.RemoteInput[] ins = n.reply.getRemoteInputs();
                android.content.Intent in = new android.content.Intent();
                android.os.Bundle res = new android.os.Bundle();
                for (android.app.RemoteInput ri : ins) res.putCharSequence(ri.getResultKey(), text);
                android.app.RemoteInput.addResultsToIntent(ins, in, res);
                n.reply.actionIntent.send(getContext(), 0, in);
                ok = true;
            } catch (Exception ignored) {
            }
        }
        closeReply();
        sentOk = ok;
        sentAt = SystemClock.uptimeMillis();
        invalidate();
        postDelayed(() -> {
            if (state != ST_NOTIF) return;
            sentAt = 0;
            if (sentOk) closeNotif();
            else invalidate();
        }, ok ? 1300 : 2200);
    }

    /** Aviso de prueba desde Ajustes, para ver la onda, el punto y la tarjeta. */
    static void demoNotif(Context cx) {
        Hub.Notif n = new Hub.Notif();
        n.key = "aura:demo:" + System.currentTimeMillis();
        n.pkg = cx.getPackageName();
        n.app = "Aura";
        n.title = "Así llegan tus avisos";
        n.text = "Toca el punto junto a la isla para verlo o responder. Deslízalo para descartarlo.";
        n.time = System.currentTimeMillis();
        n.color = 0xFF2BE38A;
        try {
            n.icon = MediaListener.toBitmap(cx.getPackageManager().getApplicationIcon(n.pkg), 72);
        } catch (Exception ignored) {
        }
        Hub.notifs.add(0, n);
        while (Hub.notifs.size() > 12) Hub.notifs.remove(Hub.notifs.size() - 1);
        Hub.notifAt = SystemClock.uptimeMillis();
        Hub.callChanged();
    }

    private RectF inflate(RectF r, RectF out, float pad) {
        out.set(r);
        out.inset(-pad * d, -pad * d);
        return out;
    }
}
