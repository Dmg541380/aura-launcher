package com.aura.launcher;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.text.Layout;
import android.text.StaticLayout;
import android.text.TextPaint;
import android.view.HapticFeedbackConstants;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewConfiguration;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Auri, la mascota tipo Tamagotchi. Vive encima de toda la pantalla de inicio:
 * camina sobre la hora y sobre las tarjetas, se puede agarrar y soltar (cae con gravedad),
 * come, toma helado, se baña, duerme, hace popó… y sigue atento al teléfono
 * (batería, internet, Wi‑Fi, música, mensajes).
 * Solo atrapa los toques que caen sobre él, su menú, sus globos o sus popós.
 */
public class PetView extends View {
    static final int NORMAL = 0, HAPPY = 1, STRESSED = 2, SLEEP = 3;

    public interface Host {
        void onPoke();

        void onMusic();

        void onCare(String what);

        /** Tocó "Curiosidad": el launcher le da un dato curioso. */
        void onTalk();
    }

    private static final int A_NONE = 0, A_YAWN = 1, A_NOTICE = 2, A_CELEBRATE = 3, A_GREET = 4,
            A_EAT = 5, A_ICE = 6, A_BATH = 7, A_LAND = 8, A_DIZZY = 9, A_GIGGLE = 10, A_PLAY = 11;
    // actividades espontáneas (cada vez hace algo distinto)
    static final int PL_WIZARD = 0, PL_DJ = 1, PL_WORK = 2, PL_FIGHT = 3, PL_SOCCER = 4, PL_SKATE = 5, PL_COWBOY = 6,
            PL_DETECTIVE = 7, PL_READ = 8, PL_GAME = 9, PL_COOL = 10, PL_KING = 11, PL_NAP = 12, PL_SNACK = 13,
            PL_COFFEE = 14, PL_LOVE = 15, PL_RAIN = 16, PL_SPACE = 17, PL_LAB = 18;
    private static final int PL_COUNT = 19, PL_COUNT_PIXEL = 14;
    private static final String[][] PLAY_LINES = {
            {"✨ ¡Abracadabra!", "🪄 Magia nivel experto"},
            {"🎧 Esta canción es mía", "🎶 Mood activado"},
            {"💻 Trabajando duro…", "☕ Cafecito y código"},
            {"🥊 ¡Ven acá, bicho!", "💥 ¡Fuera virus!"},
            {"⚽ ¡Golazo!", "⚽ Mira esta jugada"},
            {"🛹 ¡Wiiii!", "🛹 Modo patineta"},
            {"🤠 ¡Yiijaa!", "🤠 Atrapando notificaciones"},
            {"🔍 Investigando…", "🕵️ Algo raro pasa aquí"},
            {"📖 Shh, estoy leyendo", "📚 Un capítulo más"},
            {"🎮 Un nivel más…", "🎮 ¡Récord!"},
            {"😎 Modo cool", "😎 Demasiado estilo"},
            {"👑 Soy el rey del inicio", "👑 Reverencia, por favor"},
            {"😴 Siestita rápida", "💤 Cinco minuticos"},
            {"🍪 Un snack…", "🍩 Solo uno, lo prometo"},
            {"☕ Pausa para el cafecito", "☕ Descansito merecido"},
            {"💖 Te quiero mucho", "💗 Mis apps favoritas"},
            {"☔ Parece que va a llover", "🌧️ Clima de cobija"},
            {"🚀 Explorando el espacio", "🌟 Hola, estrellas"},
            {"🧪 Experimento en curso…", "🎓 Modo estudio"}};
    private static final int N = 40;
    private static final String[] MENU = {"🍔", "🍦", "🫧", "💤", "🎵", "🎲", "💡"};
    private static final String[] MENU_NAMES = {"Comer", "Helado", "Bañar", "Dormir", "Música", "Jugar", "Curiosidad"};

    private final AuriPainter ap = new AuriPainter();
    private final Paint part = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint glass = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint stroke = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint emoji = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint small = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint bub = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint shadow = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final TextPaint bubTxt = new TextPaint(Paint.ANTI_ALIAS_FLAG);
    private final RectF r = new RectF();
    private final RectF bubbleRect = new RectF();
    private final RectF thoughtRect = new RectF();
    private final Path path = new Path();
    private final Random rnd = new Random();
    private final float slop;

    private int mood = NORMAL;
    private boolean dancing, panic, running;
    private Host host;

    // dónde puede pararse (líneas en coordenadas de esta vista)
    private final List<RectF> floors = new ArrayList<>();
    private int floor = -1;
    private float x = -1, y = -1, vx, vy, dir = 1;
    private boolean walking, falling, grabbed;
    private long phaseUntil;
    private float jumpY, jumpV, squash;
    private float t, blink = 1f;
    private long nextBlink;
    private float lookX, lookY;
    private int act = A_NONE;
    private long actStart, actUntil;
    private float lastNote, lastZ, lastBubble;

    // actividad en curso
    private int playKind = -1, lastPlayKind = -1;
    private long nextPlay = System.currentTimeMillis() + 15_000;
    private float bx, bvx, brot, bLift, bvy;          // balón
    private float enemyX, enemyY, enemyVY, enemyHit;   // bichito
    private int enemyHp;
    private boolean enemyFly;
    private float lastPunch, lastFx;

    // agarrar
    private float downX, downY, grabDX, grabDY, lastMX, lastMY, shake;
    private boolean touchPet, touchBubble, touchThought, touchMenu;
    private int touchPoop = -1, touchMenuIdx = -1;

    // menú de cuidados
    private boolean menuOpen;
    private float menuA;
    private long menuUntil;
    private final float[] mx = new float[MENU.length], my = new float[MENU.length];

    // partículas: 0 confeti, 1 nota, 2 z, 3 corazón, 4 burbuja, 5 miga, 6 polvo, 7 brillo, 8 emoji (comida)
    private final float[] px = new float[N], py = new float[N], pvx = new float[N], pvy = new float[N], life = new float[N];
    private final int[] kind = new int[N], pcol = new int[N];
    private String foodEmoji = "🍔";

    // globo de diálogo
    private StaticLayout lay;
    private long bubbleUntil;
    private Runnable bubbleAction;
    private float bubbleA;

    // pensamiento (necesidad)
    private String thought;
    private float thoughtA;
    private long lastNeedSay;

    private static final int[] CONFETTI = {0xFF5CF2B0, 0xFF7AA2FF, 0xFFFFC857, 0xFFFF6FA8, 0xFFC08BFF};

    public PetView(Context c) {
        super(c);
        slop = ViewConfiguration.get(c).getScaledTouchSlop();
        AuriCare.load(c);
        glass.setColor(0xE6161A24);
        stroke.setStyle(Paint.Style.STROKE);
        stroke.setStrokeWidth(dp(1));
        stroke.setColor(0x33FFFFFF);
        emoji.setTextAlign(Paint.Align.CENTER);
        small.setTextAlign(Paint.Align.CENTER);
        small.setColor(0xCCFFFFFF);
        small.setTextSize(dp(9.5f));
        small.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        bub.setColor(0xF7F7F9FC);
        shadow.setColor(0x38000000);
        bubTxt.setColor(0xFF10131A);
        bubTxt.setTextSize(dp(13));
        bubTxt.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        part.setTextAlign(Paint.Align.CENTER);
        part.setTypeface(Typeface.DEFAULT_BOLD);
    }

    private float dp(float v) {
        return v * getResources().getDisplayMetrics().density;
    }

    private float R() {
        return dp(25);
    }

    // ───────── API para la pantalla de inicio ─────────

    public void setHost(Host h) {
        host = h;
    }

    public void setMood(int m) {
        mood = m;
        kick();
    }

    public int getMood() {
        return mood;
    }

    public boolean isPanic() {
        return panic;
    }

    public void setDancing(boolean d) {
        if (dancing == d) return;
        dancing = d;
        if (d && !sleepingNow()) burst(1, 4);
        kick();
    }

    public boolean isDancing() {
        return dancing;
    }

    // ───────── estados ligados al launcher ─────────
    private boolean listening, thinking, gameMode;
    private long thinkSince;

    /** Escucha: la IA está oyendo tu voz. Auri pone atención (ojos abiertos, ondas al lado). */
    public void setListening(boolean on) {
        if (listening == on) return;
        listening = on;
        if (on) {
            thinking = false;
            if (AuriCare.sleeping) AuriCare.sleep(getContext(), false);
            if (act == A_PLAY) endPlay();
            act = A_NONE;
            walking = false;
            hop(dp(4));
        }
        kick();
    }

    /** Pensando: la IA procesa. Auri mira arriba con puntos sobre la cabeza. */
    public void setThinking(boolean on) {
        if (thinking == on) return;
        thinking = on;
        if (on) {
            listening = false;
            thinkSince = System.currentTimeMillis();
            walking = false;
        }
        kick();
    }

    /** Modo juego: cuando juega espontáneamente elige el control. */
    public void setGameMode(boolean on) {
        gameMode = on;
        if (on && act == A_NONE && !sleepingNow()) nextPlay = System.currentTimeMillis() + 1500;
        kick();
    }

    public void setPanic(boolean p) {
        if (panic == p) return;
        panic = p;
        if (p && AuriCare.sleeping) AuriCare.sleep(getContext(), false);
        kick();
    }

    /** Pisos sobre los que camina. El primero es su "casa" (encima de la hora). */
    public void setFloors(List<RectF> f) {
        floors.clear();
        floors.addAll(f);
        if (floors.isEmpty()) return;
        if (floor < 0 || floor >= floors.size()) {
            floor = 0;
            RectF h = floors.get(0);
            x = h.centerX();
            y = h.top;
        } else if (!grabbed && !falling) {
            RectF fl = floors.get(floor);
            y = fl.top;
            x = Math.max(fl.left + R(), Math.min(fl.right - R(), x));
        }
        kick();
    }

    /** Vuelve a su casa (encima de la hora). */
    public void goHome() {
        if (floors.isEmpty() || grabbed) return;
        RectF h = floors.get(0);
        x = Math.max(h.left + R(), Math.min(h.right - R(), x));
        y = h.top - dp(120);
        vy = 0;
        falling = true;
        floor = -1;
        kick();
    }

    public boolean sleepingNow() {
        return (AuriCare.sleeping || mood == SLEEP) && !panic;
    }

    public void greet() {
        if (sleepingNow()) return;
        hop(dp(7));
        startAct(A_GREET, 1200);
    }

    public void jump() {
        if (AuriCare.sleeping) AuriCare.sleep(getContext(), false);
        hop(dp(13));
        burst(0, 24);
        kick();
    }

    public void celebrate() {
        hop(dp(9));
        startAct(A_CELEBRATE, 1800);
        for (int i = 0; i < 6; i++)
            spawn(3, x + (rnd.nextFloat() - 0.5f) * R() * 2, headY(), (rnd.nextFloat() - 0.5f) * dp(1), -dp(1.2f) - rnd.nextFloat() * dp(1), 0xFFFF6FA8, null);
    }

    public void yawn() {
        if (panic || dancing || grabbed) return;
        startAct(A_YAWN, 2400);
        walking = false;
        phaseUntil = actUntil + 800;
    }

    public void notice() {
        if (sleepingNow()) return;
        hop(dp(5));
        startAct(A_NOTICE, 1400);
    }

    public void say(String s, long ms, Runnable action) {
        if (s == null || s.isEmpty()) return;
        int maxW = (int) (getWidth() > 0 ? Math.min(dp(240), getWidth() - dp(40)) : dp(240));
        int w = (int) Math.min(maxW, Math.ceil(Layout.getDesiredWidth(s, bubTxt)) + 1);
        lay = StaticLayout.Builder.obtain(s, 0, s.length(), bubTxt, Math.max(1, w))
                .setAlignment(Layout.Alignment.ALIGN_CENTER).setMaxLines(3).build();
        bubbleUntil = System.currentTimeMillis() + ms;
        bubbleAction = action;
        kick();
    }

    public void lookAt(float vx2, float vy2) {
        float dx = vx2 - x, dy = vy2 - (y - R());
        float d = (float) Math.max(1, Math.hypot(dx, dy));
        lookX = dx / d;
        lookY = dy / d;
        kick();
    }

    public void setRunning(boolean run) {
        running = run;
        kick();
    }

    /** Avanza las necesidades (llamar ~1 vez por minuto). */
    public void careTick() {
        boolean changed = AuriCare.tick(getContext(), dancing);
        if (changed) {
            if (AuriCare.poops > 0) burst(6, 6);
            kick();
        }
        announceNeed(false);
    }

    /** Toque fuera de Auri: cierra el menú. */
    public void outsideTouch() {
        if (menuOpen) closeMenu();
    }

    /** ¿Este punto (coordenadas de la vista) es de Auri? */
    public boolean hits(float ex, float ey) {
        if (getVisibility() != VISIBLE || x < 0) return false;
        if (bubbleA > 0.5f && bubbleRect.contains(ex, ey)) return true;
        if (thoughtA > 0.5f && thoughtRect.contains(ex, ey)) return true;
        if (menuOpen && menuIndex(ex, ey) >= 0) return true;
        if (poopAt(ex, ey) >= 0) return true;
        return Math.hypot(ex - x, ey - (y - R() + jumpY)) < R() * 1.5f;
    }

    // ───────── cuidados ─────────

    private void doCare(int i) {
        Context c = getContext();
        closeMenu();
        performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK);
        switch (i) {
            case 0:
                if (AuriCare.food > 95) {
                    say("Estoy llenito 😮‍💨", 2200, null);
                    return;
                }
                if (AuriCare.sleeping) AuriCare.sleep(c, false);
                foodEmoji = new String[]{"🍔", "🍕", "🌮", "🍓", "🍙", "🥑"}[rnd.nextInt(6)];
                spawn(8, mx[0], my[0], (x - mx[0]) / 40f, (headY() + R() * 0.9f - my[0]) / 40f, 0, foodEmoji);
                AuriCare.feed(c);
                startAct(A_EAT, 2200);
                postDelayed(() -> say(rnd.nextBoolean() ? "¡Ñam ñam! 😋" : "¡Qué rico! 🤤", 2200, null), 700);
                break;
            case 1:
                if (AuriCare.sleeping) AuriCare.sleep(c, false);
                spawn(8, mx[1], my[1], (x - mx[1]) / 40f, (headY() + R() * 0.9f - my[1]) / 40f, 0, "🍦");
                AuriCare.iceCream(c);
                foodEmoji = "🍦";
                startAct(A_ICE, 2600);
                postDelayed(() -> say("¡HELADO! 🍦💕", 2400, null), 700);
                break;
            case 2:
                AuriCare.bath(c);
                startAct(A_BATH, 2600);
                for (int k = 0; k < 14; k++)
                    spawn(4, x + (rnd.nextFloat() - 0.5f) * R() * 2.6f, y - rnd.nextFloat() * R() * 2,
                            (rnd.nextFloat() - 0.5f) * dp(0.6f), -dp(0.5f) - rnd.nextFloat() * dp(0.8f), 0xCCBFE9FF, null);
                postDelayed(() -> say("¡Limpiecito! ✨", 2000, null), 1600);
                break;
            case 3:
                boolean s = !AuriCare.sleeping;
                AuriCare.sleep(c, s);
                say(s ? "Buenas noches… 🌙" : "¡Buenos días! ☀️", 2000, null);
                if (!s) hop(dp(6));
                break;
            case 4:
                if (host != null) host.onMusic();
                break;
            case 5:
                if (AuriCare.sleeping) AuriCare.sleep(c, false);
                startPlay(-1, true);
                break;
            case 6:
                if (AuriCare.sleeping) AuriCare.sleep(c, false);
                if (host != null) host.onTalk();
                break;
        }
        if (host != null) host.onCare(MENU_NAMES[i]);
        kick();
    }

    private void announceNeed(boolean force) {
        long now = System.currentTimeMillis();
        String n = needEmoji();
        thought = n;
        if (n == null || sleepingNow() || panic) return;
        if (!force && now - lastNeedSay < 12 * 60_000L) return;
        lastNeedSay = now;
        final int idx;
        String msg;
        switch (n) {
            case "🍔":
                msg = "Tengo hambre… 🥺 ¿me das algo?";
                idx = 0;
                break;
            case "🍦":
                msg = "Quiero heladooo 🍦🥺";
                idx = 1;
                break;
            case "🧻":
                msg = "Ups… hice popó 💩 ¿me ayudas?";
                idx = -1;
                break;
            case "🫧":
                msg = "Estoy sucio… ¿me bañas? 🫧";
                idx = 2;
                break;
            case "😴":
                msg = "Tengo sueñito… 😪";
                idx = 3;
                break;
            default:
                msg = "Estoy aburrido… ¿ponemos música? 🎵";
                idx = 4;
        }
        say(msg, 5000, idx < 0 ? null : () -> doCare(idx));
    }

    private String needEmoji() {
        if (AuriCare.poops > 0) return "🧻";
        if (AuriCare.hungry()) return "🍔";
        if (AuriCare.wantsIce) return "🍦";
        if (AuriCare.clean < 35) return "🫧";
        if (AuriCare.tired() && !AuriCare.sleeping) return "😴";
        if (AuriCare.bored()) return "🎵";
        return null;
    }

    private void openMenu() {
        menuOpen = true;
        menuUntil = System.currentTimeMillis() + 7000;
        performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK);
        kick();
    }

    private void closeMenu() {
        menuOpen = false;
        kick();
    }

    private int menuIndex(float ex, float ey) {
        if (menuA < 0.5f) return -1;
        for (int i = 0; i < MENU.length; i++) if (Math.hypot(ex - mx[i], ey - my[i]) < dp(24)) return i;
        return -1;
    }

    // popós: sobre el piso de casa
    private float poopX(int i) {
        if (floors.isEmpty()) return -1;
        RectF h = floors.get(0);
        return h.left + h.width() * (0.18f + 0.3f * i);
    }

    private int poopAt(float ex, float ey) {
        if (floors.isEmpty()) return -1;
        float py0 = floors.get(0).top - dp(10);
        for (int i = 0; i < AuriCare.poops; i++)
            if (Math.hypot(ex - poopX(i), ey - py0) < dp(20)) return i;
        return -1;
    }

    // ───────── utilidades ─────────

    private void kick() {
        if (running) postInvalidateOnAnimation();
    }

    private void startAct(int a, long ms) {
        act = a;
        actStart = System.currentTimeMillis();
        actUntil = actStart + ms;
        kick();
    }

    private void hop(float v) {
        if (jumpY == 0 && !grabbed && !falling) jumpV = -v;
        kick();
    }

    private float headY() {
        return y - R() * 2.1f + jumpY;
    }

    private void burst(int k, int n) {
        for (int i = 0; i < n; i++) {
            double a = -Math.PI / 2 + (rnd.nextFloat() - 0.5f) * (k == 6 ? 3.0 : 2.4);
            float sp = (k == 6 ? dp(1.2f) : dp(2.5f)) + rnd.nextFloat() * dp(k == 6 ? 1 : 3);
            int col = k == 6 ? 0x99D8DCE4 : CONFETTI[rnd.nextInt(CONFETTI.length)];
            spawn(k, x, k == 6 ? y : y - R(), (float) Math.cos(a) * sp, (float) Math.sin(a) * sp, col, null);
        }
    }

    private void spawn(int k, float sx, float sy, float svx, float svy, int col, String em) {
        for (int i = 0; i < N; i++) {
            if (life[i] <= 0) {
                kind[i] = k;
                px[i] = sx;
                py[i] = sy;
                pvx[i] = svx;
                pvy[i] = svy;
                life[i] = 1f;
                pcol[i] = col;
                if (k == 8) foodEmoji = em;
                kick();
                return;
            }
        }
    }

    // ───────── toques ─────────

    @Override
    public boolean onTouchEvent(MotionEvent e) {
        float ex = e.getX(), ey = e.getY();
        switch (e.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                touchBubble = bubbleA > 0.5f && bubbleRect.contains(ex, ey);
                touchThought = !touchBubble && thoughtA > 0.5f && thoughtRect.contains(ex, ey);
                touchMenuIdx = menuOpen ? menuIndex(ex, ey) : -1;
                touchMenu = touchMenuIdx >= 0;
                touchPoop = (!touchBubble && !touchMenu) ? poopAt(ex, ey) : -1;
                touchPet = !touchBubble && !touchThought && !touchMenu && touchPoop < 0
                        && Math.hypot(ex - x, ey - (y - R() + jumpY)) < R() * 1.5f;
                if (!(touchBubble || touchThought || touchMenu || touchPoop >= 0 || touchPet)) {
                    outsideTouch();
                    return false;
                }
                downX = lastMX = ex;
                downY = lastMY = ey;
                grabDX = x - ex;
                grabDY = y - ey;
                shake = 0;
                getParent().requestDisallowInterceptTouchEvent(true);
                if (touchPet) {
                    postDelayed(grabCheck, 260);
                }
                return true;
            case MotionEvent.ACTION_MOVE:
                if (touchPet && !grabbed && Math.hypot(ex - downX, ey - downY) > slop * 1.5f) grab();
                if (grabbed) {
                    float nx = ex + grabDX, ny = ey + grabDY;
                    vx = nx - x;
                    vy = ny - y;
                    shake += Math.abs(ex - lastMX) + Math.abs(ey - lastMY);
                    x = Math.max(R(), Math.min(getWidth() - R(), nx));
                    y = Math.max(R() * 2.4f, Math.min(getHeight() - dp(4), ny));
                    lastMX = ex;
                    lastMY = ey;
                    kick();
                }
                return true;
            case MotionEvent.ACTION_UP:
                removeCallbacks(grabCheck);
                if (grabbed) {
                    release();
                } else if (touchBubble && bubbleRect.contains(ex, ey)) {
                    Runnable a = bubbleAction;
                    bubbleUntil = 0;
                    if (a != null) a.run();
                } else if (touchThought) {
                    announceNeed(true);
                    String n = thought;
                    int idx = "🍔".equals(n) ? 0 : "🍦".equals(n) ? 1 : "🫧".equals(n) ? 2 : "😴".equals(n) ? 3 : "🎵".equals(n) ? 4 : -1;
                    if (idx >= 0) doCare(idx);
                } else if (touchMenu && menuIndex(ex, ey) == touchMenuIdx) {
                    doCare(touchMenuIdx);
                } else if (touchPoop >= 0 && poopAt(ex, ey) == touchPoop) {
                    float px0 = poopX(touchPoop), py0 = floors.get(0).top - dp(10);
                    AuriCare.cleanPoop(getContext());
                    for (int k = 0; k < 8; k++)
                        spawn(7, px0, py0, (rnd.nextFloat() - 0.5f) * dp(3), -rnd.nextFloat() * dp(3), 0xFFFFF3A0, null);
                    performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK);
                    say(AuriCare.poops == 0 ? "¡Gracias! 🥰" : "Uno menos 😅", 1800, null);
                    thought = needEmoji();
                } else if (touchPet) {
                    performClick();
                }
                touchPet = touchBubble = touchThought = touchMenu = false;
                touchPoop = -1;
                return true;
            case MotionEvent.ACTION_CANCEL:
                removeCallbacks(grabCheck);
                if (grabbed) release();
                touchPet = touchBubble = touchThought = touchMenu = false;
                touchPoop = -1;
                return true;
        }
        return true;
    }

    /** Si lo mantienes presionado, lo agarras aunque no muevas el dedo. */
    private final Runnable grabCheck = () -> {
        if (touchPet && !grabbed) grab();
    };

    private void grab() {
        if (act == A_PLAY) {
            playKind = -1;
            act = A_NONE;
        }
        grabbed = true;
        falling = false;
        walking = false;
        jumpY = 0;
        jumpV = 0;
        closeMenu();
        performHapticFeedback(HapticFeedbackConstants.LONG_PRESS);
        if (AuriCare.sleeping) AuriCare.sleep(getContext(), false);
        say(new String[]{"¡Wiii! 🙌", "¡Me elevo! 🎈", "¡Ay, ay, ay! 😆", "¡Bájame! 😳"}[rnd.nextInt(4)], 1500, null);
        kick();
    }

    private void release() {
        grabbed = false;
        falling = true;
        floor = -1;
        vx = Math.max(-dp(14), Math.min(dp(14), vx));
        vy = Math.max(-dp(16), Math.min(dp(10), vy));
        if (shake > dp(1600)) {
            startAct(A_DIZZY, 2600);
            postDelayed(() -> say("Todo da vueltas… 😵‍💫", 2200, null), 400);
        }
        AuriCare.play(getContext(), 3);
        kick();
    }

    @Override
    public boolean performClick() {
        super.performClick();
        performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK);
        if (sleepingNow() && !menuOpen) {
            startAct(A_GIGGLE, 700);
            say("Zzz… 5 minuticos más 😴", 1800, null);
            openMenu();
            return true;
        }
        hop(dp(8));
        squash = 0.3f;
        startAct(A_GIGGLE, 800);
        if (menuOpen) closeMenu();
        else openMenu();
        AuriCare.play(getContext(), 2);
        if (host != null) host.onPoke();
        return true;
    }

    // ───────── física y comportamiento ─────────

    // ───────── casita ─────────
    private float houseX, houseTop;
    private int houseFloor = -1;
    private boolean inHouse;

    private void layoutHouse() {
        houseFloor = -1;
        float best = -1;
        for (int i = 0; i < floors.size(); i++) {
            RectF f = floors.get(i);
            if (f.width() > dp(140) && f.top > best) {
                best = f.top;
                houseFloor = i;
            }
        }
        if (houseFloor >= 0) {
            RectF f = floors.get(houseFloor);
            houseX = f.right - dp(46);
            houseTop = f.top;
        }
    }

    /** Casita minimalista de trazo luminoso; ventana encendida cuando Auri duerme adentro. */
    private void drawHouse(Canvas c, float hx, float top, float R, boolean lit) {
        float w = R * 1.55f, h = R * 1.1f;
        float l = hx - w / 2f, rr = hx + w / 2f, base = top, wallTop = base - h;
        stroke.setStrokeCap(Paint.Cap.ROUND);
        stroke.setStrokeJoin(Paint.Join.ROUND);
        stroke.setStrokeWidth(dp(1.4f));
        // cuerpo de vidrio
        glass.setColor(lit ? 0x2EFFD27A : 0x14FFFFFF);
        r.set(l, wallTop, rr, base);
        c.drawRoundRect(r, dp(3), dp(3), glass);
        stroke.setColor(lit ? 0xCCFFE2A8 : 0x80FFFFFF);
        c.drawRoundRect(r, dp(3), dp(3), stroke);
        // techo
        path.reset();
        path.moveTo(l - dp(4), wallTop + dp(1));
        path.lineTo(hx, wallTop - h * 0.62f);
        path.lineTo(rr + dp(4), wallTop + dp(1));
        stroke.setColor(lit ? 0xE6FFE2A8 : 0xB3FFFFFF);
        stroke.setStrokeWidth(dp(1.8f));
        stroke.setStyle(Paint.Style.STROKE);
        c.drawPath(path, stroke);
        // chimenea
        stroke.setStrokeWidth(dp(1.4f));
        c.drawLine(rr - w * 0.22f, wallTop - h * 0.3f, rr - w * 0.22f, wallTop - h * 0.5f, stroke);
        // puerta y ventana
        r.set(hx - w * 0.28f, base - h * 0.55f, hx - w * 0.04f, base);
        c.drawRoundRect(r, dp(6), dp(3), stroke);
        r.set(hx + w * 0.08f, wallTop + h * 0.22f, hx + w * 0.34f, wallTop + h * 0.5f);
        glass.setColor(lit ? 0xFFFFD27A : 0x2EFFFFFF);
        c.drawRoundRect(r, dp(2), dp(2), glass);
        if (lit) {
            // humito de la chimenea
            part.setColor(0x80FFFFFF);
            for (int k = 0; k < 3; k++) {
                float ph = (t * 0.6f + k / 3f) % 1f;
                part.setAlpha((int) (110 * (1 - ph)));
                c.drawCircle(rr - w * 0.22f + (float) Math.sin(ph * 5 + k) * dp(3), wallTop - h * 0.55f - ph * dp(22), dp(2) + ph * dp(3), part);
            }
            part.setAlpha(255);
        }
        stroke.setStrokeWidth(dp(1));
        stroke.setColor(0x33FFFFFF);
    }

    private void step(long now) {
        t += 0.016f;
        float R = R();
        if (floors.isEmpty()) return;
        layoutHouse();
        inHouse = sleepingNow() && houseFloor >= 0 && !grabbed && !falling;
        if (inHouse) {
            // al dormir, Auri se mete en su casita
            floor = houseFloor;
            x = houseX;
            y = houseTop;
            vx = 0;
        }
        if (x < 0) {
            RectF h = floors.get(0);
            x = h.centerX();
            y = h.top;
            floor = 0;
        }
        if (act == A_PLAY && now > actUntil) endPlay();
        if (act != A_NONE && now > actUntil) act = A_NONE;
        if (menuOpen && now > menuUntil) menuOpen = false;

        if (now > nextBlink) {
            blink = 0f;
            nextBlink = now + 2000 + rnd.nextInt(3000);
        }
        blink += (1f - blink) * 0.2f;

        if (grabbed) {
            squash += (-0.15f - squash) * 0.2f;
        } else if (falling) {
            vy += dp(0.7f);
            vx *= 0.98f;
            float ny = y + vy;
            x += vx;
            if (x < R) {
                x = R;
                vx = -vx * 0.5f;
            } else if (x > getWidth() - R) {
                x = getWidth() - R;
                vx = -vx * 0.5f;
            }
            // ¿hay un piso entre y y ny?
            int land = -1;
            float best = Float.MAX_VALUE;
            if (vy > 0) {
                for (int i = 0; i < floors.size(); i++) {
                    RectF f = floors.get(i);
                    if (x < f.left + R * 0.4f || x > f.right - R * 0.4f) continue;
                    if (f.top >= y - 1 && f.top <= ny && f.top < best) {
                        best = f.top;
                        land = i;
                    }
                }
            }
            if (land >= 0) {
                floor = land;
                y = best;
                falling = false;
                float impact = vy;
                vy = 0;
                vx = 0;
                squash = Math.min(0.45f, impact / dp(30));
                burst(6, 6);
                if (impact > dp(14) && act != A_DIZZY) {
                    startAct(A_LAND, 900);
                    performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK);
                }
            } else {
                y = ny;
                if (y > getHeight() + R * 3) goHome();
            }
        } else if (floor >= 0 && floor < floors.size()) {
            RectF fl = floors.get(floor);
            y = fl.top;
            // salto
            if (jumpV != 0 || jumpY < 0) {
                jumpY += jumpV;
                jumpV += dp(0.55f);
                if (jumpY >= 0) {
                    jumpY = 0;
                    jumpV = 0;
                    squash = 0.22f;
                }
            }
            float speed = 0;
            boolean still = sleepingNow() || act == A_YAWN || act == A_EAT || act == A_ICE || act == A_BATH
                    || act == A_DIZZY || act == A_LAND || menuOpen || bubbleA > 0.5f && bubbleAction != null
                    || act == A_PLAY && !playMoves() || listening || thinking;
            if (panic) {
                speed = dp(3.2f);
                walking = true;
            } else if (still) {
                walking = false;
            } else if (dancing) {
                walking = false;
                if (t - lastNote > 0.5f) {
                    lastNote = t;
                    spawn(1, x + (rnd.nextBoolean() ? R : -R) * 1.1f, headY(), (rnd.nextFloat() - 0.5f) * dp(0.8f), -dp(0.9f),
                            CONFETTI[rnd.nextInt(CONFETTI.length)], null);
                }
            } else {
                if (now > phaseUntil) {
                    walking = !walking;
                    phaseUntil = now + (walking ? 2500 + rnd.nextInt(3500) : 2000 + rnd.nextInt(4500));
                    if (walking && rnd.nextInt(3) == 0) dir = -dir;
                }
                speed = mood == STRESSED ? dp(2.2f) : AuriCare.hungry() || AuriCare.tired() ? dp(0.45f) : dp(0.8f);
                if (act == A_PLAY) {
                    if (playKind == PL_SKATE) {
                        walking = true;
                        speed = dp(2.6f);
                    } else if (playKind == PL_DETECTIVE) {
                        speed = dp(0.5f);
                    } else if (playKind == PL_SOCCER) {
                        float gap = bx - x;
                        walking = Math.abs(gap) > R * 1.25f;
                        dir = gap > 0 ? 1 : -1;
                        speed = dp(1.7f);
                    }
                }
            }
            if (walking && speed > 0) {
                x += dir * speed;
                float lo = fl.left + R * 1.2f, hi = fl.right - R * 1.2f;
                if (hi <= lo) {
                    x = fl.centerX();
                } else if (x > hi) {
                    x = hi;
                    dir = -1;
                } else if (x < lo) {
                    x = lo;
                    dir = 1;
                }
            }
        } else {
            falling = true;
        }
        squash *= 0.86f;
        playTick(now, R);

        if (sleepingNow() && t - lastZ > 1.1f) {
            lastZ = t;
            spawn(2, x + R * 0.8f, headY() + R * 0.4f, dp(0.5f), -dp(0.6f), 0xDDFFFFFF, null);
        }
        if (act == A_BATH && t - lastBubble > 0.15f) {
            lastBubble = t;
            spawn(4, x + (rnd.nextFloat() - 0.5f) * R * 2.4f, y - rnd.nextFloat() * R * 1.8f,
                    (rnd.nextFloat() - 0.5f) * dp(0.5f), -dp(0.6f), 0xCCBFE9FF, null);
        }
        if ((act == A_EAT) && t - lastBubble > 0.25f) {
            lastBubble = t;
            spawn(5, x + (rnd.nextFloat() - 0.5f) * R * 0.5f, y - R * 0.7f, (rnd.nextFloat() - 0.5f) * dp(2), -dp(1), 0xFFE8B36A, null);
        }

        for (int i = 0; i < N; i++) {
            if (life[i] <= 0) continue;
            px[i] += pvx[i];
            py[i] += pvy[i];
            switch (kind[i]) {
                case 0:
                case 5:
                    pvy[i] += dp(0.13f);
                    life[i] -= 0.014f;
                    break;
                case 6:
                    pvy[i] *= 0.9f;
                    pvx[i] *= 0.92f;
                    life[i] -= 0.04f;
                    break;
                case 7:
                    pvy[i] += dp(0.05f);
                    life[i] -= 0.03f;
                    break;
                case 8:
                    life[i] -= 0.025f;
                    break;
                default:
                    px[i] += (float) Math.sin(t * 4 + i) * dp(0.3f);
                    life[i] -= 0.011f;
            }
        }

        float target = (lay != null && now < bubbleUntil) ? 1f : 0f;
        bubbleA += (target - bubbleA) * 0.2f;
        boolean showThought = thought != null && bubbleA < 0.1f && !menuOpen && !grabbed && !panic && !sleepingNow()
                && act == A_NONE && ((int) (t / 4)) % 2 == 0;
        thoughtA += ((showThought ? 1f : 0f) - thoughtA) * 0.15f;
        menuA += ((menuOpen ? 1f : 0f) - menuA) * 0.22f;
        if (thought == null && now % 5000 < 20) thought = needEmoji();
    }

    private boolean pixelStyle = true;

    /** true = pixel-art (por defecto), false = Auri suavecito. */
    public void setPixel(boolean on) {
        pixelStyle = on;
        kick();
    }

    /** Empieza una actividad (k < 0 = al azar). */
    public void startPlay(int k, boolean talk) {
        if (grabbed || panic || floors.isEmpty()) return;
        if (k < 0 && gameMode) k = PL_GAME;
        if (k < 0) {
            int count = ap.skin == AuriPainter.SKIN_MANDA ? PL_COUNT : PL_COUNT_PIXEL;
            do k = rnd.nextInt(count); while (k == lastPlayKind);
        }
        if (k == PL_SNACK && AuriCare.food > 92) k = PL_KING;
        playKind = lastPlayKind = k;
        long dur = k == PL_FIGHT ? 7000 : k == PL_SOCCER ? 9000 : k == PL_NAP ? 9000 : 6500 + rnd.nextInt(3000);
        startAct(A_PLAY, dur);
        walking = false;
        float R = R();
        RectF fl = floor >= 0 && floor < floors.size() ? floors.get(floor) : null;
        if (k == PL_SOCCER) {
            bx = x + dir * R * 2f;
            if (fl != null) bx = Math.max(fl.left + R, Math.min(fl.right - R, bx));
            bvx = 0;
            bLift = 0;
            bvy = 0;
        } else if (k == PL_FIGHT) {
            float side = x + R * 2.4f < getWidth() - R ? 1 : -1;
            if (fl != null && x + side * R * 2.4f > fl.right) side = -1;
            dir = side;
            enemyX = x + side * R * 2.5f;
            enemyY = fl != null ? fl.top : y;
            enemyHp = 4;
            enemyFly = false;
            enemyVY = 0;
            enemyHit = 0;
        } else if (k == PL_SNACK) {
            foodEmoji = new String[]{"🍪", "🍩", "🧁", "🍫"}[rnd.nextInt(4)];
        }
        if (talk || rnd.nextInt(10) < 6) say(PLAY_LINES[k][rnd.nextInt(2)], 1900, null);
        nextPlay = System.currentTimeMillis() + dur + 16_000 + rnd.nextInt(26_000);
        kick();
    }

    private boolean playMoves() {
        return playKind == PL_SKATE || playKind == PL_DETECTIVE || playKind == PL_SOCCER;
    }

    private void endPlay() {
        int k = playKind;
        playKind = -1;
        AuriCare.play(getContext(), k == PL_NAP ? 2 : 7);
        if (k == PL_NAP) AuriCare.energy = Math.min(100, AuriCare.energy + 6);
        if (k == PL_SNACK) AuriCare.food = Math.min(100, AuriCare.food + 8);
        if (k == PL_FIGHT || k == PL_SOCCER) celebrate();
        else if (k != PL_NAP && rnd.nextBoolean()) hop(dp(6));
        AuriCare.save(getContext());
    }

    /** Lo que pasa en cada cuadro mientras juega. */
    private void playTick(long now, float R) {
        boolean free = act == A_NONE && !grabbed && !falling && !panic && !menuOpen && !sleepingNow()
                && bubbleA < 0.1f && !dancing && floor >= 0 && !listening && !thinking;
        if (free && now > nextPlay && running) {
            startPlay(-1, false);
            return;
        }
        if (act != A_PLAY) return;
        float head = headY();
        switch (playKind) {
            case PL_WIZARD:
                if (t - lastFx > 0.12f) {
                    lastFx = t;
                    float wx = x + R * 1.55f * dirSign(), wy = head + R * 0.15f;
                    spawn(7, wx, wy, (rnd.nextFloat() - 0.5f) * dp(2), -rnd.nextFloat() * dp(1.5f),
                            rnd.nextBoolean() ? 0xFFFFE27A : 0xFFB9A4FF, null);
                }
                break;
            case PL_DJ:
                if (t - lastNote > 0.45f) {
                    lastNote = t;
                    spawn(1, x + (rnd.nextBoolean() ? R : -R), head, (rnd.nextFloat() - 0.5f) * dp(0.8f), -dp(0.9f),
                            CONFETTI[rnd.nextInt(CONFETTI.length)], null);
                }
                break;
            case PL_WORK:
                if (t - lastFx > 0.5f) {
                    lastFx = t;
                    spawn(7, x + R * 0.9f, y - R * 0.9f, (rnd.nextFloat() - 0.5f) * dp(0.6f), -dp(0.8f), 0xFF5CF2B0, null);
                }
                break;
            case PL_FIGHT:
                enemyHit *= 0.85f;
                if (enemyFly) {
                    enemyVY += dp(0.6f);
                    enemyY += enemyVY;
                    enemyX += dir * dp(3);
                } else if (t - lastPunch > 0.6f && enemyHp > 0) {
                    lastPunch = t;
                    enemyHp--;
                    enemyHit = 1f;
                    squash = 0.15f;
                    performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK);
                    for (int i = 0; i < 4; i++)
                        spawn(7, enemyX, enemyY - R * 0.6f, (rnd.nextFloat() - 0.5f) * dp(4), -rnd.nextFloat() * dp(3), 0xFFFFE27A, null);
                    if (enemyHp == 0) {
                        enemyFly = true;
                        enemyVY = -dp(9);
                        actUntil = Math.min(actUntil, now + 1600);
                    }
                }
                break;
            case PL_SOCCER: {
                RectF fl = floor >= 0 && floor < floors.size() ? floors.get(floor) : null;
                if (fl == null) break;
                if (Math.abs(bx - x) < R * 1.3f && Math.abs(bvx) < dp(1)) {
                    // patada
                    float aim = fl.centerX() > x ? 1 : -1;
                    if (rnd.nextInt(3) == 0) aim = -aim;
                    bvx = aim * (dp(5) + rnd.nextFloat() * dp(3));
                    bvy = -dp(4) - rnd.nextFloat() * dp(3);
                    squash = 0.2f;
                    performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK);
                }
                bx += bvx;
                brot += bvx / dp(6);
                bvx *= 0.975f;
                if (bvy != 0 || bLift > 0) {
                    bLift -= bvy;
                    bvy += dp(0.45f);
                    if (bLift <= 0) {
                        bLift = 0;
                        bvy = Math.abs(bvy) > dp(2) ? -Math.abs(bvy) * 0.45f : 0;
                    }
                }
                float lo = fl.left + R * 0.4f, hi = fl.right - R * 0.4f;
                if (bx < lo) {
                    bx = lo;
                    bvx = Math.abs(bvx) * 0.7f;
                } else if (bx > hi) {
                    bx = hi;
                    bvx = -Math.abs(bvx) * 0.7f;
                }
                break;
            }
            case PL_SKATE:
                if (rnd.nextInt(160) == 0) hop(dp(10));
                break;
            case PL_COWBOY:
            case PL_KING:
                if (t - lastFx > 0.3f) {
                    lastFx = t;
                    spawn(7, x + (rnd.nextFloat() - 0.5f) * R * 2.2f, head, 0, -dp(0.6f),
                            playKind == PL_KING ? 0xFFFFE27A : 0xFFE9C46A, null);
                }
                break;
            case PL_DETECTIVE:
                if (rnd.nextInt(140) == 0) dir = -dir;
                break;
            case PL_GAME:
                if (t - lastFx > 0.35f) {
                    lastFx = t;
                    spawn(0, x + (rnd.nextFloat() - 0.5f) * R, y - R * 0.6f, (rnd.nextFloat() - 0.5f) * dp(2), -dp(2),
                            CONFETTI[rnd.nextInt(CONFETTI.length)], null);
                }
                break;
            case PL_NAP:
                if (t - lastZ > 1.1f) {
                    lastZ = t;
                    spawn(2, x + R * 0.8f, head + R * 0.4f, dp(0.5f), -dp(0.6f), 0xDDFFFFFF, null);
                }
                break;
            case PL_LOVE:
                if (t - lastFx > 0.5f) {
                    lastFx = t;
                    spawn(7, x + (rnd.nextFloat() - 0.5f) * R * 1.6f, head, 0, -dp(0.8f), 0xFFFF6FA0, null);
                }
                break;
            case PL_RAIN:
                if (t - lastFx > 0.08f) {
                    lastFx = t;
                    spawn(7, x + (rnd.nextFloat() - 0.5f) * R * 4f, head - R * 1.4f, 0, dp(2.2f), 0xFF7FC4FF, null);
                }
                break;
            case PL_SPACE:
                if (t - lastFx > 0.25f) {
                    lastFx = t;
                    spawn(7, x + (rnd.nextFloat() - 0.5f) * R * 3f, head - rnd.nextFloat() * R, 0, -dp(0.3f), 0xFFFFE27A, null);
                }
                break;
            case PL_SNACK:
                if (t - lastBubble > 0.25f) {
                    lastBubble = t;
                    spawn(5, x + (rnd.nextFloat() - 0.5f) * R * 0.5f, y - R * 0.7f, (rnd.nextFloat() - 0.5f) * dp(2), -dp(1), 0xFFC9925A, null);
                }
                break;
        }
    }

    private float dirSign() {
        return dir >= 0 ? 1 : -1;
    }

    /** Cara y accesorio de cada actividad. */
    private void playFace(AuriPainter p, long now) {
        switch (playKind) {
            case PL_WIZARD:
                p.prop = AuriPainter.P_WIZARD;
                p.wink = ((int) (t * 0.8f)) % 3 == 0;
                p.mouth = AuriPainter.M_CAT;
                break;
            case PL_DJ:
                p.prop = AuriPainter.P_HEADPHONES;
                p.eyes = AuriPainter.EYE_CLOSED;
                p.mouth = AuriPainter.M_SMILE;
                p.squash = (float) Math.sin(t * 7) * 0.06f;
                break;
            case PL_WORK:
                p.prop = AuriPainter.P_LAPTOP;
                p.eyes = AuriPainter.EYE_HAPPY;
                p.mouth = AuriPainter.M_SMILE;
                break;
            case PL_FIGHT: {
                p.prop = AuriPainter.P_GLOVES;
                p.lookX = 1;
                float since = t - lastPunch;
                p.punch = since < 0.25f ? 1f - since / 0.25f : 0f;
                p.eyes = AuriPainter.EYE_WIDE;
                p.brows = true;
                p.mouth = p.punch > 0.3f ? AuriPainter.M_OPEN : AuriPainter.M_FLAT;
                p.mouthOpen = 0.5f;
                break;
            }
            case PL_SOCCER:
                p.eyes = AuriPainter.EYE_OPEN;
                p.lookX = bx > x ? 1 : -1;
                p.lookY = 0.6f;
                p.mouth = AuriPainter.M_OPEN;
                p.mouthOpen = 0.3f;
                break;
            case PL_SKATE:
                p.prop = AuriPainter.P_SKATE;
                p.eyes = AuriPainter.EYE_HAPPY;
                p.mouth = AuriPainter.M_OPEN;
                p.mouthOpen = 0.5f;
                p.legs = 0;
                break;
            case PL_COWBOY:
                p.prop = AuriPainter.P_COWBOY;
                p.wink = ((int) (t * 0.7f)) % 3 == 1;
                p.mouth = AuriPainter.M_SMILE;
                break;
            case PL_DETECTIVE:
                p.prop = AuriPainter.P_DETECTIVE;
                p.lookX = dir;
                p.brows = true;
                p.mouth = AuriPainter.M_FLAT;
                break;
            case PL_READ:
                p.prop = AuriPainter.P_BOOK;
                p.lookX = 0;
                p.lookY = 1;
                p.mouth = AuriPainter.M_FLAT;
                break;
            case PL_GAME:
                p.prop = AuriPainter.P_GAMEPAD;
                p.eyes = AuriPainter.EYE_WIDE;
                p.lookY = 1;
                p.mouth = AuriPainter.M_TONGUE;
                break;
            case PL_COOL:
                p.prop = AuriPainter.P_SHADES;
                p.mouth = AuriPainter.M_SMILE;
                p.squash = Math.abs((float) Math.sin(t * 4)) * 0.05f;
                break;
            case PL_KING:
                p.prop = AuriPainter.P_CROWN;
                p.eyes = AuriPainter.EYE_HAPPY;
                p.mouth = AuriPainter.M_OPEN;
                p.mouthOpen = 0.4f;
                break;
            case PL_NAP:
                p.nightcap = true;
                p.eyes = AuriPainter.EYE_CLOSED;
                p.mouth = AuriPainter.M_OPEN;
                p.mouthOpen = 0.1f;
                p.squash = 0.06f + 0.04f * (float) Math.sin(t * 2);
                break;
            case PL_COFFEE:
                p.prop = AuriPainter.P_COFFEE;
                p.eyes = AuriPainter.EYE_HAPPY;
                p.mouth = AuriPainter.M_SMILE;
                break;
            case PL_LOVE:
                p.prop = AuriPainter.P_HEART;
                p.eyes = AuriPainter.EYE_HAPPY;
                p.mouth = AuriPainter.M_SMILE;
                p.blush = 1f;
                break;
            case PL_RAIN:
                p.prop = AuriPainter.P_UMBRELLA;
                p.wink = true;
                p.mouth = AuriPainter.M_SMILE;
                break;
            case PL_SPACE:
                p.prop = AuriPainter.P_ASTRO;
                p.eyes = AuriPainter.EYE_HAPPY;
                p.mouth = AuriPainter.M_OPEN;
                p.mouthOpen = 0.3f;
                p.armL = 0.9f + (float) Math.sin(t * 6) * 0.2f;
                break;
            case PL_LAB:
                p.prop = AuriPainter.P_FLASK;
                p.mouth = AuriPainter.M_SMILE;
                break;
            case PL_SNACK:
                p.prop = AuriPainter.P_CHEF;
                p.eyes = AuriPainter.EYE_HAPPY;
                p.mouth = AuriPainter.M_CHOMP;
                p.armR = 1.1f + (float) Math.sin(t * 9) * 0.2f;
                break;
        }
    }

    public void setSkin(int s) {
        ap.skin = Math.max(0, Math.min(AuriPainter.SKIN_NAMES.length - 1, s));
        kick();
    }

    private int bodyColor() {
        int base = AuriPainter.SKIN_COLORS[ap.skin];
        if (panic) base = AuriPainter.mix(base, 0xFFFF6B6B, 0.55f);
        else if (sleepingNow()) base = AuriPainter.mix(base, 0xFF8FA0E8, 0.3f);
        else if (mood == HAPPY || act == A_ICE) base = AuriPainter.mix(base, 0xFFFF9EC7, 0.3f);
        else if (mood == STRESSED) base = AuriPainter.mix(base, 0xFFFFB86B, 0.3f);
        float d = dirt();
        return d > 0 ? AuriPainter.mix(base, 0xFFB59470, d * 0.35f) : base;
    }

    private float dirt() {
        float d = Math.max(0, (60 - AuriCare.clean) / 60f);
        if (act == A_BATH) d *= Math.max(0, 1 - (System.currentTimeMillis() - actStart) / 1500f);
        return Math.min(1, d);
    }

    private void face(long now) {
        AuriPainter p = ap;
        p.t = t;
        p.color = bodyColor();
        p.lookX = walking ? dir * 0.6f : lookX;
        p.lookY = lookY;
        p.blink = blink;
        p.squash = squash;
        p.dirt = dirt();
        p.dangling = grabbed;
        p.brows = false;
        p.nightcap = false;
        p.blush = 0.45f;
        p.armL = p.armR = 0;
        p.wag = dancing || mood == HAPPY || act == A_GIGGLE || act == A_EAT || act == A_ICE ? 1f : walking ? 0.4f : 0.1f;
        p.legs = walking ? (float) Math.sin(t * (panic ? 26 : 12)) : 0;
        p.mouthOpen = 0;
        p.eyes = AuriPainter.EYE_OPEN;
        p.mouth = ((int) (t / 6)) % 3 == 2 ? AuriPainter.M_CAT : AuriPainter.M_SMILE;
        p.pixel = pixelStyle;
        p.prop = dancing && !panic && !sleepingNow() ? AuriPainter.P_HEADPHONES : AuriPainter.P_NONE;
        p.wink = false;
        p.punch = 0;
        float ap2 = actUntil > actStart ? (now - actStart) / (float) (actUntil - actStart) : 0;

        if (grabbed) {
            p.eyes = AuriPainter.EYE_WIDE;
            p.mouth = AuriPainter.M_OPEN;
            p.mouthOpen = 0.5f;
            p.armL = p.armR = 1.6f;
            p.blush = 1f;
        } else if (act == A_DIZZY) {
            p.eyes = AuriPainter.EYE_DIZZY;
            p.mouth = AuriPainter.M_FLAT;
        } else if (panic) {
            p.eyes = AuriPainter.EYE_WIDE;
            p.mouth = AuriPainter.M_OPEN;
            p.mouthOpen = 0.6f + Math.abs((float) Math.sin(t * 20)) * 0.4f;
            p.brows = true;
            p.armL = p.armR = 1.5f + (float) Math.sin(t * 30) * 0.3f;
        } else if (act == A_EAT) {
            p.eyes = AuriPainter.EYE_HAPPY;
            p.mouth = ap2 < 0.25f ? AuriPainter.M_OPEN : AuriPainter.M_CHOMP;
            p.mouthOpen = 0.8f;
            p.blush = 0.9f;
        } else if (act == A_ICE) {
            p.eyes = ap2 < 0.5f ? AuriPainter.EYE_HEART : AuriPainter.EYE_HAPPY;
            p.mouth = AuriPainter.M_TONGUE;
            p.blush = 1f;
            p.armR = 0.9f;
        } else if (act == A_BATH) {
            p.eyes = AuriPainter.EYE_CLOSED;
            p.mouth = AuriPainter.M_SMILE;
            p.armL = p.armR = (float) Math.sin(t * 10) * 0.5f;
        } else if (sleepingNow()) {
            p.eyes = AuriPainter.EYE_CLOSED;
            p.mouth = AuriPainter.M_OPEN;
            p.mouthOpen = 0.1f + 0.1f * (float) Math.sin(t * 2);
            p.nightcap = true;
            p.squash = 0.08f + 0.04f * (float) Math.sin(t * 2);
        } else if (act == A_YAWN) {
            p.eyes = AuriPainter.EYE_CLOSED;
            p.mouth = AuriPainter.M_OPEN;
            p.mouthOpen = (float) Math.sin(Math.min(1f, ap2) * Math.PI);
            p.armL = p.armR = 1.2f * (float) Math.sin(Math.min(1f, ap2) * Math.PI);
        } else if (act == A_LAND) {
            p.eyes = AuriPainter.EYE_CLOSED;
            p.mouth = AuriPainter.M_FROWN;
        } else if (dancing) {
            p.eyes = AuriPainter.EYE_HAPPY;
            p.mouth = AuriPainter.M_OPEN;
            p.mouthOpen = 0.35f;
            p.armL = (float) Math.sin(t * 7) * 1.2f;
            p.armR = (float) -Math.sin(t * 7) * 1.2f;
            p.blush = 0.9f;
        } else if (act == A_GIGGLE || act == A_CELEBRATE || mood == HAPPY) {
            p.eyes = mood == HAPPY ? AuriPainter.EYE_HEART : AuriPainter.EYE_HAPPY;
            p.mouth = AuriPainter.M_OPEN;
            p.mouthOpen = 0.4f;
            p.blush = 1f;
            if (act == A_CELEBRATE) p.armL = p.armR = 1.4f;
        } else if (act == A_GREET) {
            p.eyes = AuriPainter.EYE_HAPPY;
            p.armR = 1.2f + (float) Math.sin(t * 18) * 0.5f;
        } else if (act == A_NOTICE) {
            p.eyes = AuriPainter.EYE_WIDE;
            p.mouth = AuriPainter.M_OPEN;
            p.mouthOpen = 0.2f;
        } else if (mood == STRESSED) {
            p.brows = true;
            p.mouth = AuriPainter.M_FROWN;
        } else if (AuriCare.hungry() || AuriCare.dirty() && AuriCare.poops > 0) {
            p.eyes = AuriPainter.EYE_SAD;
            p.mouth = AuriPainter.M_FROWN;
        } else if (AuriCare.tired()) {
            p.blink = Math.min(blink, 0.45f);
            p.mouth = AuriPainter.M_FLAT;
        }
        if (act == A_PLAY && !grabbed && !panic) playFace(p, now);
        if (!grabbed && !panic) {
            if (listening) {
                p.eyes = AuriPainter.EYE_WIDE;
                p.mouth = AuriPainter.M_SMILE;
                p.lookX = 0;
                p.lookY = 0.5f;
                p.armL = 0;
                p.armR = 0.35f + 0.15f * (float) Math.sin(t * 4);
                p.blush = 0.7f;
                p.nightcap = false;
            } else if (thinking) {
                p.eyes = AuriPainter.EYE_OPEN;
                p.mouth = AuriPainter.M_FLAT;
                p.lookX = 0.6f * (float) Math.sin(t * 1.5);
                p.lookY = -0.9f;
                p.armR = 0.9f;
                p.nightcap = false;
            }
        }
    }

    @Override
    protected void onDraw(Canvas c) {
        long now = System.currentTimeMillis();
        step(now);
        if (x < 0 || floors.isEmpty()) return;
        float R = R();

        // popós en casa
        if (AuriCare.poops > 0) {
            emoji.setTextSize(dp(20));
            emoji.setAlpha(255);
            float py0 = floors.get(0).top;
            for (int i = 0; i < AuriCare.poops; i++) {
                float pxx = poopX(i);
                c.drawText("💩", pxx, py0 - dp(2), emoji);
                part.setColor(0x6699AA66);
                for (int k = 0; k < 2; k++) {
                    float wy = py0 - dp(24) - ((t * 14 + k * 6 + i * 3) % 12) * dp(0.8f);
                    c.drawText("~", pxx + (k == 0 ? -dp(5) : dp(5)), wy, part);
                }
            }
        }

        float bounce = 0, sway = 0, shakeX = 0;
        if (dancing && !panic && !grabbed && !sleepingNow()) {
            bounce = Math.abs((float) Math.sin(t * 7)) * dp(7);
            sway = (float) Math.sin(t * 3.5f) * 14f;
        }
        if (panic) shakeX = (float) Math.sin(t * 60) * dp(1.8f);
        if (mood == STRESSED && !panic) shakeX = (float) Math.sin(t * 40) * dp(0.7f);
        if (grabbed) sway = Math.max(-30, Math.min(30, vx * 2f));
        if (act == A_DIZZY) sway = (float) Math.sin(t * 9) * 12f;

        float cx = x + shakeX;
        float gy = y + jumpY - bounce;

        if (houseFloor >= 0) drawHouse(c, houseX, houseTop, R, inHouse);

        if (!grabbed && !inHouse) {
            float sh = 1f - Math.min(1f, (-jumpY + bounce) / dp(40));
            if (falling) sh = 0.6f;
            r.set(cx - R * 0.95f * sh, y - dp(3), cx + R * 0.95f * sh, y + dp(3));
            c.drawOval(r, shadow);
        }

        face(now);
        if (!inHouse) {
            c.save();
            c.rotate(sway, cx, gy);
            if (act == A_PLAY && dir < 0 && playKind != PL_SOCCER && playKind != PL_SKATE) c.scale(-1, 1, cx, gy);
            ap.draw(c, cx, gy, R);
            c.restore();
        }
        if (act == A_PLAY && floor >= 0 && floor < floors.size()) {
            float cell = AuriPainter.cell(R);
            if (playKind == PL_SOCCER) {
                if (ap.skin == AuriPainter.SKIN_MANDA) ap.ball(c, bx, floors.get(floor).top - bLift, R, brot);
                else ap.pixelBall(c, bx, floors.get(floor).top - bLift, cell, brot);
            }
            else if (playKind == PL_FIGHT && enemyHp >= 0) ap.pixelBug(c, enemyX, enemyY, cell, enemyHit, t);
            else if (playKind == PL_SNACK) {
                emoji.setTextSize(dp(15));
                emoji.setAlpha(255);
                c.drawText(foodEmoji, cx + R * 1.2f, gy - R * 0.75f, emoji);
            }
        }

        // extras sobre la cabeza
        float hy = gy - R * 2.35f;
        if (mood == HAPPY && !panic && !sleepingNow())
            ap.heart(c, cx, hy - dp(6) + (float) Math.sin(t * 3) * dp(2), R * 0.32f, 0xFFFF4F8B);
        if (panic) {
            part.setColor(0xFFFF4D5E);
            part.setTextSize(dp(16));
            c.drawText("!!", cx + R * 1.5f, gy - R * 1.6f, part);
        }
        if (mood == STRESSED && !panic) {
            emoji.setTextSize(dp(13));
            emoji.setAlpha(255);
            c.drawText("💧", cx + R * 1.3f, gy - R * 1.5f + (t * 30 % 12) * dp(0.6f), emoji);
        }
        if (act == A_NOTICE) {
            part.setColor(0xFFFFFFFF);
            part.setTextSize(dp(16));
            c.drawText("!", cx + R * 1.35f, gy - R * 1.7f, part);
        }
        if (listening && !panic) {
            // ondas de sonido entrando a la oreja
            stroke.setStrokeWidth(dp(1.6f));
            for (int k = 0; k < 3; k++) {
                float ph = (t * 1.6f + k / 3f) % 1f;
                stroke.setColor(((int) (200 * (1 - ph)) << 24) | 0xFFFFFF);
                float rr = R * (0.55f + ph * 0.7f);
                r.set(cx + R * 1.05f - rr, gy - R * 1.2f - rr, cx + R * 1.05f + rr, gy - R * 1.2f + rr);
                c.drawArc(r, -40, 80, false, stroke);
            }
            stroke.setStrokeWidth(dp(1));
            stroke.setColor(0x33FFFFFF);
        }
        if (thinking && !panic) {
            // nube de pensamiento con tres puntos
            float bxc = cx + R * 1.25f, byc = gy - R * 2.5f;
            bub.setAlpha(235);
            c.drawCircle(cx + R * 0.7f, gy - R * 1.75f, dp(3), bub);
            c.drawCircle(cx + R * 0.95f, gy - R * 2.05f, dp(4.5f), bub);
            r.set(bxc - dp(20), byc - dp(11), bxc + dp(20), byc + dp(11));
            c.drawRoundRect(r, dp(11), dp(11), bub);
            for (int k = 0; k < 3; k++) {
                float a = (float) Math.max(0, Math.sin(t * 6 - k * 0.8));
                part.setColor(0xFF10131A);
                part.setAlpha((int) (90 + 165 * a));
                c.drawCircle(bxc - dp(9) + k * dp(9), byc - a * dp(2), dp(2.6f), part);
            }
            part.setAlpha(255);
        }
        if (act == A_ICE) {
            emoji.setTextSize(dp(20));
            emoji.setAlpha(255);
            c.drawText("🍦", cx + R * 1.25f, gy - R * 0.8f, emoji);
        }

        // partículas
        boolean any = false;
        for (int i = 0; i < N; i++) {
            if (life[i] <= 0) continue;
            any = true;
            int a = (int) (255 * Math.min(1f, life[i] * 1.6f));
            switch (kind[i]) {
                case 0:
                    part.setColor(pcol[i]);
                    part.setAlpha(a);
                    c.save();
                    c.rotate(i * 37 + t * 300, px[i], py[i]);
                    c.drawRect(px[i] - dp(2.5f), py[i] - dp(1.2f), px[i] + dp(2.5f), py[i] + dp(1.2f), part);
                    c.restore();
                    break;
                case 1:
                    part.setColor(pcol[i]);
                    part.setAlpha(a);
                    part.setTextSize(dp(16));
                    c.drawText(i % 2 == 0 ? "♪" : "♫", px[i], py[i], part);
                    break;
                case 2:
                    part.setColor(pcol[i]);
                    part.setAlpha(a);
                    part.setTextSize(dp(10 + (1 - life[i]) * 9));
                    c.drawText("z", px[i], py[i], part);
                    break;
                case 3:
                    ap.heart(c, px[i], py[i], dp(5), (a << 24) | (pcol[i] & 0xFFFFFF));
                    break;
                case 4:
                    stroke.setColor(pcol[i]);
                    stroke.setAlpha(a);
                    float rr = dp(3 + (i % 4) * 1.5f);
                    c.drawCircle(px[i], py[i], rr, stroke);
                    part.setColor(0x66FFFFFF);
                    part.setAlpha(a / 2);
                    c.drawCircle(px[i] - rr * 0.3f, py[i] - rr * 0.3f, rr * 0.25f, part);
                    break;
                case 5:
                case 6:
                    part.setColor(pcol[i]);
                    part.setAlpha((int) (a * (kind[i] == 6 ? 0.6f : 1f)));
                    c.drawCircle(px[i], py[i], kind[i] == 6 ? dp(2.5f + (1 - life[i]) * 3) : dp(1.6f), part);
                    break;
                case 7:
                    part.setColor(pcol[i]);
                    part.setAlpha(a);
                    part.setTextSize(dp(12));
                    c.drawText("✦", px[i], py[i], part);
                    break;
                case 8:
                    emoji.setTextSize(dp(22) * (0.6f + 0.4f * life[i]));
                    emoji.setAlpha(a);
                    c.drawText(foodEmoji, px[i], py[i], emoji);
                    break;
            }
        }
        stroke.setColor(0x33FFFFFF);

        // pensamiento (necesidad)
        if (thoughtA > 0.02f && thought != null) {
            float tx = Math.min(getWidth() - dp(26), cx + R * 1.5f), ty = gy - R * 2.6f;
            thoughtRect.set(tx - dp(19), ty - dp(19), tx + dp(19), ty + dp(19));
            int al = (int) (thoughtA * 240);
            bub.setAlpha(al);
            c.drawCircle(tx, ty, dp(17) * (0.8f + 0.2f * thoughtA), bub);
            c.drawCircle(tx - dp(14), ty + dp(16), dp(4), bub);
            c.drawCircle(tx - dp(20), ty + dp(23), dp(2.2f), bub);
            emoji.setTextSize(dp(17));
            emoji.setAlpha(al);
            c.drawText(thought, tx, ty + dp(6), emoji);
        } else thoughtRect.setEmpty();

        // menú de cuidados
        if (menuA > 0.02f) drawMenu(c, cx, gy, R);

        // globo
        if (bubbleA > 0.02f && lay != null) {
            float bw2 = lay.getWidth() + dp(24), bh2 = lay.getHeight() + dp(16);
            float bx = Math.max(dp(6), Math.min(getWidth() - bw2 - dp(6), x - bw2 / 2));
            float by = gy - R * 2.9f - bh2 - (menuA > 0.3f ? dp(70) : 0);
            if (by < dp(30)) by = gy + dp(14);
            bubbleRect.set(bx, by, bx + bw2, by + bh2);
            int al = (int) (bubbleA * 255);
            float s = 0.8f + 0.2f * bubbleA;
            c.save();
            c.scale(s, s, x, by + bh2);
            shadow.setAlpha((int) (bubbleA * 50));
            r.set(bubbleRect);
            r.offset(0, dp(2));
            c.drawRoundRect(r, dp(17), dp(17), shadow);
            shadow.setAlpha(56);
            bub.setAlpha((int) (al * 0.97f));
            c.drawRoundRect(bubbleRect, dp(17), dp(17), bub);
            if (by < gy) {
                path.reset();
                float tx = Math.max(bx + dp(18), Math.min(bx + bw2 - dp(18), x));
                path.moveTo(tx - dp(7), by + bh2 - 1);
                path.lineTo(tx + dp(7), by + bh2 - 1);
                path.lineTo(tx, by + bh2 + dp(8));
                path.close();
                c.drawPath(path, bub);
            }
            bubTxt.setAlpha(al);
            c.translate(bx + dp(12), by + dp(8));
            lay.draw(c);
            c.restore();
            if (bubbleAction != null) {
                part.setColor(0xFF2BD99A);
                part.setAlpha(al);
                c.drawCircle(bubbleRect.right - dp(6), bubbleRect.top + dp(6), dp(3.5f), part);
            }
        } else if (bubbleA <= 0.02f) bubbleRect.setEmpty();

        if (running && getVisibility() == VISIBLE) {
            boolean active = walking || dancing || panic || jumpY != 0 || any || bubbleA > 0.02f || act != A_NONE
                    || grabbed || falling || menuA > 0.02f || thoughtA > 0.02f
                    || blink < 0.98f || squash > 0.01f || listening || thinking;
            // ánimo, popó o suciedad: Auri se ve igual, solo se mueve un poco; no hace falta ir a 30 cuadros
            boolean calm = mood != NORMAL || AuriCare.poops > 0 || dirt() > 0.4f;
            if (grabbed || falling || jumpY != 0) postInvalidateOnAnimation(); // arrastre: fluido
            else if (active) Frames.later(this, 33);
            else if (calm) Frames.later(this, 90);
            else Frames.later(this, sleepingNow() ? 400 : 200);
        }
    }

    private void drawMenu(Canvas c, float cx, float gy, float R) {
        float hx = cx, hy = gy - R * 1.1f;
        float arc = dp(98);
        int n = MENU.length;
        for (int i = 0; i < n; i++) {
            double a = Math.toRadians(-165 + i * (150.0 / (n - 1)));
            float k = Math.max(0, Math.min(1, menuA * 1.4f - i * 0.08f));
            mx[i] = hx + (float) Math.cos(a) * arc * k;
            my[i] = hy + (float) Math.sin(a) * arc * k;
        }
        // si se sale por los lados, corre todo el abanico
        float minX = mx[0], maxX = mx[n - 1];
        float shift = 0;
        if (minX < dp(26)) shift = dp(26) - minX;
        if (maxX + shift > getWidth() - dp(26)) shift = getWidth() - dp(26) - maxX;
        for (int i = 0; i < n; i++) mx[i] += shift;

        for (int i = 0; i < n; i++) {
            float k = Math.max(0, Math.min(1, menuA * 1.4f - i * 0.08f));
            float rad = dp(22) * k;
            int al = (int) (255 * k);
            glass.setAlpha((int) (230 * k));
            c.drawCircle(mx[i], my[i], rad, glass);
            stroke.setAlpha((int) (90 * k));
            c.drawCircle(mx[i], my[i], rad, stroke);
            // medidor alrededor del botón
            float v = i == 0 ? AuriCare.food : i == 1 ? (AuriCare.wantsIce ? 15 : 85) : i == 2 ? AuriCare.clean : i == 3 ? AuriCare.energy : AuriCare.fun;
            int col = v < 30 ? 0xFFFF6B6B : v < 60 ? 0xFFFFC857 : 0xFF5CF2B0;
            part.setColor(col);
            part.setAlpha(al);
            part.setStyle(Paint.Style.STROKE);
            part.setStrokeWidth(dp(2.5f));
            part.setStrokeCap(Paint.Cap.ROUND);
            r.set(mx[i] - rad - dp(3), my[i] - rad - dp(3), mx[i] + rad + dp(3), my[i] + rad + dp(3));
            c.drawArc(r, -90, 360 * v / 100f, false, part);
            part.setStyle(Paint.Style.FILL);
            emoji.setTextSize(dp(19) * k);
            emoji.setAlpha(al);
            String label = MENU[i];
            if (i == 3 && AuriCare.sleeping) label = "☀️";
            c.drawText(label, mx[i], my[i] + dp(7) * k, emoji);
            small.setAlpha(al);
            c.drawText(i == 3 && AuriCare.sleeping ? "Despertar" : MENU_NAMES[i], mx[i], my[i] + rad + dp(15), small);
        }
        // corazón de felicidad al centro, debajo de Auri
        int hap = Math.max(0, Math.min(100, AuriCare.happiness()));
        small.setAlpha((int) (255 * menuA));
        c.drawText("❤ " + hap + "%", cx, gy + dp(16), small);
    }
}
