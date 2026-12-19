package com.aura.launcher;

import android.Manifest;
import android.animation.ValueAnimator;
import android.app.Activity;
import android.app.ActivityOptions;
import android.app.AlertDialog;
import android.app.AppOpsManager;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.BitmapFactory;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Color;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.RenderEffect;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.media.AudioManager;
import android.media.MediaMetadata;
import android.media.session.MediaController;
import android.media.session.MediaSessionManager;
import android.media.session.PlaybackState;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkCapabilities;
import android.net.TrafficStats;
import android.content.pm.ApplicationInfo;
import android.net.Uri;
import android.os.BatteryManager;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.os.Handler;
import android.os.Looper;
import android.os.StatFs;
import android.os.SystemClock;
import android.provider.AlarmClock;
import android.provider.MediaStore;
import android.provider.Settings;
import android.text.Editable;
import android.text.InputType;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.text.format.DateFormat;
import android.transition.AutoTransition;
import android.transition.TransitionManager;
import android.util.TypedValue;
import android.view.GestureDetector;
import android.view.Gravity;
import android.view.HapticFeedbackConstants;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.PixelCopy;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowInsets;
import android.view.WindowInsetsController;
import android.view.WindowManager;
import android.view.animation.AlphaAnimation;
import android.view.animation.AnimationSet;
import android.view.animation.LayoutAnimationController;
import android.view.animation.ScaleAnimation;
import android.view.animation.TranslateAnimation;
import android.graphics.drawable.ClipDrawable;
import android.graphics.drawable.LayerDrawable;
import android.view.animation.DecelerateInterpolator;
import android.view.animation.OvershootInterpolator;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.widget.AbsListView;
import android.widget.BaseAdapter;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.PopupMenu;
import android.widget.ScrollView;
import android.widget.HorizontalScrollView;
import android.widget.SeekBar;
import android.widget.TextView;
import android.widget.Toast;

import java.text.Collator;
import java.text.Normalizer;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Calendar;
import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class MainActivity extends Activity implements Hub.Listener {

    // Apps de IA que se miden (paquete, nombre): solo Claude y ChatGPT.
    static final String[][] AI = {
            {"com.anthropic.claude", "Claude"},
            {"com.openai.chatgpt", "ChatGPT"},
    };

    // Aura 5: dependen del modo claro u oscuro (Theme)
    static int TXT = 0xFFF4F6FA;
    static int MUTED = 0x99F4F6FA;
    static int FAINT = 0x5CF4F6FA;
    static final int MINT = 0xFF5CF2B0;
    static final int BLUE = 0xFF7AA2FF;
    static final int RED = 0xFFFF4D5E;
    static final int GREEN = 0xFF25D366;
    static final String LETTERS = "#ABCDEFGHIJKLMNOPQRSTUVWXYZ";
    static final Locale ES = new Locale("es", "CO");
    static final int MAX_FAVS = 5;
    static final int REQ_MIC = 7, REQ_ICON = 8, REQ_VOICE = 9, REQ_LOC = 10, REQ_PHOTO = 11;

    SharedPreferences prefs;
    final Handler ui = new Handler(Looper.getMainLooper());
    final ExecutorService bg = Executors.newSingleThreadExecutor();
    final Random rnd = new Random();

    FrameLayout root;
    AmbientFxView ambient;
    View scrim;
    LaunchFxView glow, glowDrawer, fx;
    LinearLayout home;
    FrameLayout pager;
    LinearLayout page1, page2;
    ScrollView page1Scroll;
    ScrollView page2Scroll;
    View dot0, dot1;
    int page;

    TextView clock, dateTv, battPct, speedTv, aiTotal, aiToday;
    BatteryView battery;
    SpeedBarView speedBar;
    LinearLayout aiList, feedBox, screenBox;
    GlyphButton tDnd, tMusic, tPet, tApps, tGear;
    GaugeRowView gauges;
    AiRingsView aiRings;
    LinearLayout sysCard, aiCard, quickRow;
    HomeCirclesView circles;
    LinearLayout searchPill;
    FrameLayout.LayoutParams gearLp;
    TextView statsTv;
    FrameLayout settingsSheet;
    EdgeAiView edgeAi;
    CelestialView celestial;
    FrameLayout splash;
    LoaderView drawerSkeleton;
    final Rect cutRect = new Rect();
    int topInset, islandShift;
    LinearLayout notchRow, notchLeft, notchRight;
    View notchGap;
    ClipDrawable volFill;
    ValueAnimator volFade;
    float volDownX, volDownY;
    int volStart, volMax = 15;
    boolean volDragging, volIgnore;
    long motivUntil, lastMotiv, lastNotchTap;
    String motivText;
    ValueAnimator floatAnim;
    long splashAt;
    View groupFrom;
    final Runnable notchSingle = this::openMusicApp;
    float tempNow;
    int insetBottom;
    boolean touchOnPet;
    TextView dataMobile, dataMobileCap, dataWifi, screenTotal;
    PetView pet;
    DockView dock;
    LowBarView lowBar;
    VolumeOrbView volOrb;
    ClickWheelView wheel;
    AlphaWaveView alpha;
    int battNow = 100;
    boolean battCharging, battKnown, wifiOn, lowShouted;
    long lastDmgHint, lastFeedSeen, peekUntil, lastYawn;
    AppInfo pendingIconApp;
    String pendingPhotoKey;

    /** Abre la galería para poner una foto propia en el estilo de inicio actual. */
    void pickStylePhoto() {
        pickPhotoFor("s" + homeStyle());
    }

    /** Widgets de cristal editables ahí mismo: tamaño, color, orden, texto y quitar, sin ventanas. */
    void glassEditor(LinearLayout box) {
        final String[] gl = {"Transparente (iOS)", "Esmerilado", "Desenfocado (One UI)"};
        segRow(box, "Tipo de vidrio", gl, Math.max(0, Math.min(2, prefs.getInt("glassLvl", 0))), t -> {
            prefs.edit().putInt("glassLvl", t).apply();
            if (styled != null) styled.invalidate();
        });
        TextView hd = text("Widgets de cristal", 15, uiFg(), "sans-serif-medium");
        hd.setTag("srch:widgets cristal vidrio");
        box.addView(hd, lp(-2, -2, 2, 12, 0, 2));
        TextView hint = text("Toca el color, el tamaño o las flechas; también puedes mantener presionado un widget en el inicio", 12, MUTED, "sans-serif");
        hint.setTag("srch:widgets cristal vidrio");
        box.addView(hint, lp(-1, -2, 2, 0, 0, 6));
        java.util.List<GlassHome.Wd> ws = GlassHome.widgets(prefs);
        for (int i = 0; i < ws.size(); i++) {
            final int idx = i;
            final GlassHome.Wd w = ws.get(i);
            LinearLayout card = new LinearLayout(this);
            card.setOrientation(LinearLayout.VERTICAL);
            card.setBackground(round(Theme.ov(0x10FFFFFF), 16));
            card.setPadding(dp(12), dp(10), dp(10), dp(10));
            card.setTag("srch:widget " + GlassHome.TYPE_NAMES[Math.max(0, GlassHome.indexOf(w.type))].toLowerCase(ES) + " cristal vidrio");
            LinearLayout row = new LinearLayout(this);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.addView(text(GlassHome.TYPE_NAMES[Math.max(0, GlassHome.indexOf(w.type))], 14.5f, uiFg(), "sans-serif-medium"), new LinearLayout.LayoutParams(0, -2, 1));
            if (GlassHome.sizesOf(w.type).length > 1) {
                TextView sz = text(GlassHome.SIZE_NAMES[w.size], 12.5f, uiFg(), "sans-serif-medium");
                sz.setPadding(dp(10), dp(6), dp(10), dp(6));
                sz.setBackground(round(Theme.ov(0x1FFFFFFF), 12));
                sz.setOnClickListener(v -> {
                    GlassHome.cycleSize(prefs, idx);
                    glassChanged();
                });
                row.addView(sz, lp(-2, -2, 0, 0, 6, 0));
            }
            int tc = GlassHome.TINTS[w.tint];
            View dot = new View(this);
            GradientDrawable dg = new GradientDrawable();
            dg.setShape(GradientDrawable.OVAL);
            dg.setColor(w.tint == 0 ? 0x55FFFFFF : tc | 0xFF000000);
            dg.setStroke(dp(2), Theme.ov(0xCCFFFFFF));
            dot.setBackground(dg);
            dot.setOnClickListener(v -> {
                GlassHome.setTint(prefs, idx, (w.tint + 1) % GlassHome.TINTS.length);
                glassChanged();
            });
            row.addView(dot, lp(dp(28), dp(28), 0, 0, 6, 0));
            String[] ar = {"↑", "↓", "✕"};
            for (int a2 = 0; a2 < 3; a2++) {
                final int act = a2;
                if (act == 0 && idx == 0) continue;
                if (act == 1 && idx == ws.size() - 1) continue;
                TextView b2 = text(ar[a2], 15, act == 2 ? 0xFFFF7A70 : uiFg(), "sans-serif-medium");
                b2.setGravity(Gravity.CENTER);
                b2.setBackground(round(Theme.ov(0x1AFFFFFF), 14));
                b2.setOnClickListener(v -> {
                    if (act == 2) GlassHome.remove(prefs, idx);
                    else GlassHome.move(prefs, idx, act == 0 ? -1 : 1);
                    glassChanged();
                });
                row.addView(b2, lp(dp(32), dp(32), 0, 0, 6, 0));
            }
            card.addView(row);
            // contenido editable del widget
            if ("notes".equals(w.type) || "chrome".equals(w.type) || "glow".equals(w.type)) {
                final EditText e = new EditText(this);
                e.setText(GlassHome.title(prefs, w));
                e.setTextColor(uiFg());
                e.setTextSize(13.5f);
                e.setBackground(round(Theme.ov(0x14FFFFFF), 10));
                e.setPadding(dp(10), dp(7), dp(10), dp(7));
                if ("notes".equals(w.type)) {
                    e.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
                    e.setMinLines(2);
                } else e.setSingleLine(true);
                final Runnable sv = () -> {
                    prefs.edit().putString("gwT" + w.id, e.getText().toString().trim()).apply();
                    if (styled != null) styled.invalidate();
                };
                e.addTextChangedListener(new TextWatcher() {
                    public void beforeTextChanged(CharSequence a, int b, int c, int d) {
                    }

                    public void onTextChanged(CharSequence a, int b, int c, int d) {
                    }

                    public void afterTextChanged(Editable x) {
                        ui.removeCallbacks(sv);
                        ui.postDelayed(sv, 450);
                    }
                });
                card.addView(e, lp(-1, -2, 0, 8, 0, 0));
            }
            if ("photo".equals(w.type)) {
                TextView pb = text(Bg.hasUser("s46p" + w.id) ? "Cambiar foto" : "Elegir foto", 13, uiFg(), "sans-serif-medium");
                pb.setPadding(dp(12), dp(7), dp(12), dp(7));
                pb.setBackground(round(Theme.ov(0x1FFFFFFF), 12));
                pb.setOnClickListener(v -> pickPhotoFor("s46p" + w.id));
                card.addView(pb, lp(-2, -2, 0, 8, 0, 0));
            }
            box.addView(card, lp(-1, -2, 0, 0, 0, 8));
        }
        // agregar en línea
        String[] addN = new String[GlassHome.TYPE_NAMES.length - 1];
        System.arraycopy(GlassHome.TYPE_NAMES, 0, addN, 0, addN.length);
        segRow(box, "+ Agregar widget", addN, -1, w -> {
            GlassHome.add(prefs, GlassHome.TYPES[w]);
            glassChanged();
            toast(GlassHome.TYPE_NAMES[w] + " agregado");
        });
        srow(box, "Restablecer como el iPhone", "Notas, clima y 4 filas de apps", () -> {
            prefs.edit().remove("gw").apply();
            glassChanged();
        });
    }

    void glassChanged() {
        prevEpoch++;
        if (styled != null) styled.invalidate();
        refreshSettings();
    }

    void glassAdd() {
        new AlertDialog.Builder(this, Theme.dlg())
                .setTitle("Agregar widget de cristal")
                .setItems(GlassHome.TYPE_NAMES, (dl, w) -> {
                    GlassHome.add(prefs, GlassHome.TYPES[w]);
                    glassChanged();
                    toast(GlassHome.TYPE_NAMES[w] + " agregado");
                })
                .show();
    }

    /** Menú de un widget: tamaño, color, texto, foto, orden y quitar. */
    /** Carátula "Asistente": escribir o borrar una de sus 4 tareas. */
    void editTask(final int idx) {
        final String[] t = NewFaces.tasks(prefs);
        if (idx < 0 || idx >= t.length) return;
        final EditText in = new EditText(this);
        in.setSingleLine(true);
        in.setText(t[idx].substring(2));
        in.setSelection(in.getText().length());
        in.setHint("Escribe la tarea");
        in.setTextColor(TXT);
        in.setHintTextColor(MUTED);
        FrameLayout box = new FrameLayout(this);
        box.setPadding(dp(22), dp(8), dp(22), 0);
        box.addView(in);
        new AlertDialog.Builder(this, Theme.dlg()).setTitle("Tarea " + (idx + 1)).setView(box)
                .setPositiveButton("Guardar", (d, w) -> {
                    String v = in.getText().toString().trim().replace("|", "/");
                    t[idx] = (v.isEmpty() ? "0|" : t[idx].substring(0, 2)) + v;
                    NewFaces.saveTasks(prefs, t);
                    if (styled != null) styled.invalidate();
                })
                .setNeutralButton("Borrar", (d, w) -> {
                    t[idx] = "0|";
                    NewFaces.saveTasks(prefs, t);
                    if (styled != null) styled.invalidate();
                })
                .setNegativeButton("Cancelar", null).show();
    }

    void glassWidgetMenu(final int idx) {
        java.util.List<GlassHome.Wd> ws = GlassHome.widgets(prefs);
        if (idx < 0 || idx >= ws.size()) return;
        final GlassHome.Wd w = ws.get(idx);
        final java.util.List<String> names = new java.util.ArrayList<>();
        final java.util.List<Runnable> acts = new java.util.ArrayList<>();
        if (GlassHome.sizesOf(w.type).length > 1) {
            names.add("Tamaño: " + GlassHome.SIZE_NAMES[w.size] + "  (toca para cambiar)");
            acts.add(() -> {
                GlassHome.cycleSize(prefs, idx);
                glassChanged();
            });
        }
        names.add("Color: " + GlassHome.TINT_NAMES[w.tint]);
        acts.add(() -> new AlertDialog.Builder(this, Theme.dlg())
                .setTitle("Color del cristal")
                .setSingleChoiceItems(GlassHome.TINT_NAMES, w.tint, (dl, t) -> {
                    GlassHome.setTint(prefs, idx, t);
                    glassChanged();
                    dl.dismiss();
                }).show());
        if ("notes".equals(w.type)) {
            names.add("Escribir las notas");
            acts.add(() -> askLines("Notas (una por renglón)", "gwT" + w.id, GlassHome.title(prefs, w)));
            names.add("Cambiar el pie (fecha)");
            acts.add(() -> askText("Pie de la nota", "gwS" + w.id, GlassHome.sub(prefs, w)));
        }
        if ("chrome".equals(w.type) || "glow".equals(w.type)) {
            names.add("Cambiar frase");
            acts.add(() -> askText("Frase del widget", "gwT" + w.id, GlassHome.title(prefs, w)));
            names.add("Cambiar cita pequeña");
            acts.add(() -> askText("Cita pequeña", "gwS" + w.id, GlassHome.sub(prefs, w)));
        }
        if ("photo".equals(w.type)) {
            names.add("Elegir foto");
            acts.add(() -> pickPhotoFor("s46p" + w.id));
            if (Bg.hasUser("s46p" + w.id)) {
                names.add("Quitar foto");
                acts.add(() -> {
                    java.io.File f = Bg.userFile("s46p" + w.id);
                    Bg.forget("s46p" + w.id);
                    if (f != null) f.delete();
                    glassChanged();
                });
            }
        }
        if ("apps".equals(w.type)) {
            names.add("Cambiar las apps (mantén presionada cada una)");
            acts.add(() -> toast("Mantén presionado el ícono que quieras cambiar"));
        }
        if (idx > 0) {
            names.add("Subir");
            acts.add(() -> {
                GlassHome.move(prefs, idx, -1);
                glassChanged();
            });
        }
        if (idx < ws.size() - 1) {
            names.add("Bajar");
            acts.add(() -> {
                GlassHome.move(prefs, idx, 1);
                glassChanged();
            });
        }
        names.add("Quitar widget");
        acts.add(() -> {
            GlassHome.remove(prefs, idx);
            glassChanged();
        });
        names.add("+ Agregar otro widget");
        acts.add(this::glassAdd);
        names.add("Cambiar fondo");
        acts.add(() -> pickPhotoFor("s46"));
        final String[] gl = {"Transparente (iOS)", "Esmerilado", "Desenfocado (One UI)"};
        names.add("Tipo de vidrio: " + gl[Math.max(0, Math.min(2, prefs.getInt("glassLvl", 0)))]);
        acts.add(() -> new AlertDialog.Builder(this, Theme.dlg())
                .setTitle("Tipo de vidrio")
                .setSingleChoiceItems(gl, Math.max(0, Math.min(2, prefs.getInt("glassLvl", 0))), (dl, t) -> {
                    prefs.edit().putInt("glassLvl", t).apply();
                    glassChanged();
                    dl.dismiss();
                }).show());
        new AlertDialog.Builder(this, Theme.dlg())
                .setTitle(GlassHome.TYPE_NAMES[Math.max(0, GlassHome.indexOf(w.type))])
                .setItems(names.toArray(new String[0]), (dl, k) -> acts.get(k).run())
                .show();
    }

    void pickPhotoFor(String key) {
        pendingPhotoKey = key;
        Intent pick = new Intent(Intent.ACTION_GET_CONTENT).setType("image/*").addCategory(Intent.CATEGORY_OPENABLE);
        try {
            startActivityForResult(Intent.createChooser(pick, "Elige tu foto"), REQ_PHOTO);
        } catch (Exception e) {
            toast("No hay galería disponible");
        }
    }

    void removeStylePhoto() {
        prevEpoch++;
        String k = "s" + homeStyle();
        java.io.File f = Bg.userFile(k);
        Bg.forget(k);
        if (f != null) f.delete();
        if (styled != null) styled.invalidate();
        refreshSettings();
        toast("Se volvió a la imagen del estilo");
    }

    private void savePhoto(final String key, final Uri uri) {
        bg.execute(() -> {
            boolean ok = false;
            try {
                android.graphics.ImageDecoder.Source src = android.graphics.ImageDecoder.createSource(getContentResolver(), uri);
                Bitmap b = android.graphics.ImageDecoder.decodeBitmap(src, (dec, info, s2) -> {
                    dec.setAllocator(android.graphics.ImageDecoder.ALLOCATOR_SOFTWARE);
                    int m = Math.max(info.getSize().getWidth(), info.getSize().getHeight());
                    if (m > 2400) dec.setTargetSize(info.getSize().getWidth() * 2400 / m, info.getSize().getHeight() * 2400 / m);
                });
                java.io.File f = Bg.userFile(key);
                java.io.File tmp = new java.io.File(f.getParentFile(), f.getName() + ".tmp");
                java.io.FileOutputStream o = new java.io.FileOutputStream(tmp);
                ok = b.compress(Bitmap.CompressFormat.JPEG, 94, o);
                o.close();
                b.recycle();
                Bg.forget(key);
                ok = ok && tmp.renameTo(f);
                prevEpoch++;
            } catch (Throwable ignored) {
            }
            final boolean fine = ok;
            ui.post(() -> {
                toast(fine ? "Foto puesta en el estilo" : "No pude usar esa imagen");
                if (styled != null) styled.invalidate();
                refreshSettings();
            });
        });
    }
    Hub.FeedItem peekItem;
    final Map<String, Long> todayTime = new HashMap<>();
    final List<AppInfo> recentApps = new ArrayList<>();
    AiBarView aiBar;
    SoundBarsView soundBars;

    // Isla de música
    LinearLayout island, islandMini, islandFull;
    GradientDrawable islandBg;
    ImageView miniArt, bigArt, btnPlay;
    TextView miniTitle, bigTitle, bigArtist, bigSource, tCur, tLeft;
    EqView eq;
    SeekLine seek;
    LinearLayout notchIdle, notchIcons, notchPeek;
    TextView notchTime, notchCount, peekText;
    ImageView peekIcon;
    boolean islandOpen, touchInIsland;
    Bitmap lastArt;
    int artTint = 0xFF1A2230;

    // Cajón de apps
    FrameLayout drawer;
    LinearLayout drawerContent;
    ListView list;
    EditText search;
    LinearLayout searchWrap;
    TextView searchGlyph;
    TextView bubble, countTv, segGroups, segAz;
    boolean drawerOpen, groupMode = true;
    FrameLayout groupSheet;
    final List<Object> rows = new ArrayList<>();
    final Map<String, Integer> sectionPos = new HashMap<>();
    DrawerAdapter adapter;

    // Panel de redes
    FrameLayout feedPanel;
    LinearLayout feedContent;
    ListView feedList;
    FeedAdapter feedAdapter;
    boolean feedOpen;

    List<AppInfo> apps = new ArrayList<>();
    final Map<String, AppInfo> byKey = new HashMap<>();
    final Map<String, Integer> colorCache = new HashMap<>();

    MediaSessionManager msm;
    MediaController controller;
    final MediaSessionManager.OnActiveSessionsChangedListener sessionsListener = this::pickSession;
    final MediaController.Callback mediaCb = new MediaController.Callback() {
        @Override
        public void onPlaybackStateChanged(PlaybackState state) {
            bindMedia();
        }

        @Override
        public void onMetadataChanged(MediaMetadata metadata) {
            bindMedia();
        }

        @Override
        public void onSessionDestroyed() {
            controller = null;
            connectMedia();
        }
    };

    ConnectivityManager cm;
    ConnectivityManager.NetworkCallback netCb;
    boolean wifiLinked;

    /** Wi‑Fi encendido o apagado, alarma nueva y Bluetooth: las carátulas se actualizan en vivo. */
    final BroadcastReceiver sysRx = new BroadcastReceiver() {
        @Override
        public void onReceive(Context c, Intent i) {
            refreshStyled();
        }
    };
    boolean online = true;
    long wakeUntil, pausedAt;
    boolean firstResume = true;

    long lastRx = -1, lastTx = -1, lastT = 0;
    boolean resumed;
    GestureDetector gd;

    // ───────────────────────── ciclo de vida ─────────────────────────

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        // 60 fps máximo: las animaciones están hechas para 60 y en pantallas de 120 Hz gastaban el doble
        lowRefresh(this);
        prefs = Hub.prefs(this);
        Theme.load(this);
        TXT = Theme.txt();
        MUTED = Theme.muted();
        FAINT = Theme.faint();
        // Aura 4: arranca con tu boceto (hora grande, fecha, 4 círculos y la barra de Claude).
        // Los demás estilos siguen en Ajustes → Pantalla de inicio. Solo se hace una vez.
        if (!prefs.getBoolean("aura4Home", false))
            prefs.edit().putBoolean("aura4Home", true).putBoolean("panelHome", false).putBoolean("sketchHome", true).apply();
        IconCache.init(this);
        groupMode = false; // menú estilo Niagara: lista A–Z, sin grupos
        Hub.loadFeed(this);
        if (!Hub.feed.isEmpty()) lastFeedSeen = Hub.feed.get(0).time;
        Window w = getWindow();
        w.setStatusBarColor(Color.TRANSPARENT);
        w.setNavigationBarColor(Color.TRANSPARENT);
        w.setNavigationBarContrastEnforced(false);
        w.getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION);

        if (Build.VERSION.SDK_INT >= 28) {
            WindowManager.LayoutParams wl = w.getAttributes();
            wl.layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES;
            w.setAttributes(wl);
        }

        buildUi();
        setContentView(root);
        applyStatusBar();
        if (b == null && prefs.getBoolean("splashOn", false)) showSplash();
        if (b == null) ui.postDelayed(this::maybeAskName, 4300);
        if (b == null) ui.postDelayed(() -> Actualizacion.revisar(this, false), 9000);

        root.setOnApplyWindowInsetsListener((v, ins) -> {
            int top = Math.max(ins.getStableInsetTop(), ins.getSystemWindowInsetTop());
            int bottom = ins.getSystemWindowInsetBottom();
            insetBottom = bottom;
            if (appsBtn != null) {
                FrameLayout.LayoutParams ap = (FrameLayout.LayoutParams) appsBtn.getLayoutParams();
                ap.bottomMargin = bottom + dp(70);
                appsBtn.setLayoutParams(ap);
            }
            topInset = top;
            cutRect.setEmpty();
            if (ins.getDisplayCutout() != null) {
                int sw = getResources().getDisplayMetrics().widthPixels;
                int best = Integer.MAX_VALUE;
                for (Rect cr : ins.getDisplayCutout().getBoundingRects()) {
                    if (cr.top > dp(90)) continue;
                    int d = Math.abs(cr.centerX() - sw / 2);
                    if (d < best) {
                        best = d;
                        cutRect.set(cr);
                    }
                }
            }
            placeIsland();
            if (panelOn()) home.setPadding(0, 0, 0, 0);
            else home.setPadding(dp(20), top + dp(6), dp(20), bottom + dp(8));
            if (arcDrawer != null) arcDrawer.setInsetBottom(bottom);
            if (cursiveDrawer != null) cursiveDrawer.setInsets(top, bottom);
            if (orbitDrawer != null) orbitDrawer.setInsets(top, bottom);
            if (panel != null) panel.setInsetBottom(bottom);
            if (styled != null) styled.setInsetBottom(bottom);
            drawerContent.setPadding(dp(18), top + dp(14), dp(6), bottom + dp(6));
            feedContent.setPadding(dp(18), top + dp(14), dp(18), bottom + dp(6));
            return ins;
        });

        gd = new GestureDetector(this, new GestureDetector.SimpleOnGestureListener() {
            @Override
            public boolean onFling(MotionEvent e1, MotionEvent e2, float vx, float vy) {
                if (e1 == null || e2 == null || touchInIsland || fx.isRunning()) return false;
                float dy = e2.getY() - e1.getY();
                float dx = e2.getX() - e1.getX();
                if (Math.abs(dx) > Math.abs(dy)) {
                    if (drawerOpen || feedOpen || panelOn() || Math.abs(dx) < dp(60) || Math.abs(vx) < 600) return false;
                    setPage(dx < 0 ? 1 : 0, true);
                    return true;
                }
                if (Math.abs(dy) < dp(70) || Math.abs(vy) < 700) return false;
                if (feedOpen) {
                    if (dy > 0 && atTop(feedList)) closeFeed();
                    return true;
                }
                if (!drawerOpen) {
                    if (dy < 0) {
                        if (page == 1 && page2Scroll.canScrollVertically(1)) return false;
                        if (page == 0 && page1Scroll.canScrollVertically(1)) return false;
                        openDrawer();
                    } else {
                        if (page == 1 && page2Scroll.canScrollVertically(-1)) return false;
                        if (page == 0 && page1Scroll.canScrollVertically(-1)) return false;
                        expandNotifications();
                    }
                    return true;
                } else if (groupSheet != null && groupSheet.getVisibility() == View.VISIBLE) {
                    return false;
                } else if (dy > 0 && (drawerMode() >= 2 && !drawerListPeek ? false : arcOn() ? arcDrawer.wasAtTopOnDown() : atTop(list)) && e1.getX() < root.getWidth() - dp(130)) {
                    closeDrawer(true);
                    return true;
                }
                return false;
            }
        });

        msm = (MediaSessionManager) getSystemService(Context.MEDIA_SESSION_SERVICE);

        register(batteryRx, new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
        IntentFilter tf = new IntentFilter(Intent.ACTION_TIME_TICK);
        tf.addAction(Intent.ACTION_TIME_CHANGED);
        tf.addAction(Intent.ACTION_TIMEZONE_CHANGED);
        register(timeRx, tf);
        IntentFilter pf = new IntentFilter(Intent.ACTION_PACKAGE_ADDED);
        pf.addAction(Intent.ACTION_PACKAGE_REMOVED);
        pf.addAction(Intent.ACTION_PACKAGE_CHANGED);
        pf.addAction(Intent.ACTION_PACKAGE_REPLACED);
        pf.addDataScheme("package");
        register(pkgRx, pf);
        IntentFilter sf = new IntentFilter(android.net.wifi.WifiManager.WIFI_STATE_CHANGED_ACTION);
        sf.addAction(android.app.AlarmManager.ACTION_NEXT_ALARM_CLOCK_CHANGED);
        sf.addAction(android.bluetooth.BluetoothAdapter.ACTION_STATE_CHANGED);
        register(sysRx, sf);

        watchNetwork();
        Hub.add(this);
        loadApps();
    }

    @Override
    protected void onResume() {
        super.onResume();
        resumed = true;
        Hub.homeVisible = true;
        if (ambient != null) {
            ambient.load(prefs, "fxHome");
            ambient.setPaused(false);
        }
        if (!fx.isRunning()) restoreAfterFx();
        refreshClock();
        applyWallpaperTint();
        if (computeMode() != mode) applyMode(false);
        fetchWeather(false);
        refreshStorage();
        refreshUsage();
        connectMedia();
        syncHomeIsland();
        if (MediaListener.instance != null) MediaListener.instance.syncCallIsland();
        setAnimating(true);
        lastT = 0;
        ui.removeCallbacks(ticker);
        ui.post(ticker);
        if (MediaListener.instance != null) MediaListener.instance.refreshOverlays();
        renderToggles();
        renderFeedCard();
        updatePet();
        refreshRam();
        if (!prefs.getBoolean("mandaV1", false))
            prefs.edit().putBoolean("mandaV1", true).putInt("auriSkin", AuriPainter.SKIN_MANDA).apply();
        pet.setSkin(prefs.getInt("auriSkin", AuriPainter.SKIN_MANDA));
        pet.careTick();
        long away = System.currentTimeMillis() - pausedAt;
        if (firstResume || away > 20_000L) animateIn();
        if (firstResume || away > 3 * 60_000L) greetOnReturn();
        ui.postDelayed(this::syncPet, 50);
        applyStatusBar();
        pet.setPixel(prefs.getBoolean("pixelPet", true));
        if (!firstResume && away > 3 * 60_000L) ui.postDelayed(() -> showMotivation(null), 1600);
        firstResume = false;
    }

    /** Pide el modo de 60 Hz de la pantalla (Samsung respeta el modo, no solo la tasa preferida). */
    static void lowRefresh(android.app.Activity a) {
        try {
            WindowManager.LayoutParams wlp = a.getWindow().getAttributes();
            wlp.preferredRefreshRate = 60f;
            android.view.Display d = a.getWindowManager().getDefaultDisplay();
            android.view.Display.Mode cur = d.getMode(), best = null;
            for (android.view.Display.Mode m : d.getSupportedModes())
                if (m.getPhysicalWidth() == cur.getPhysicalWidth() && m.getPhysicalHeight() == cur.getPhysicalHeight()
                        && Math.abs(m.getRefreshRate() - 60f) < 1.5f) best = m;
            if (best != null) wlp.preferredDisplayModeId = best.getModeId();
            a.getWindow().setAttributes(wlp);
        } catch (Throwable ignored) {
        }
    }

    @Override
    protected void onStop() {
        super.onStop();
        if (ambient != null) ambient.setPaused(true);
        Bg.trimTo(12L << 20); // fuera del inicio solo queda el fondo actual
    }

    @Override
    protected void onPause() {
        super.onPause();
        if (ambient != null) ambient.setPaused(true);
        resumed = false;
        Hub.homeVisible = false;
        pausedAt = System.currentTimeMillis();
        if (panelEq != null) {
            panelEq.setRunning(false);
            eqRunning = false;
        }
        if (aiBar != null && aiBar.getState() != AiBarView.IDLE) endVoice();
        if (homeIsland != null) homeIsland.stop();
        ui.postDelayed(() -> {
            if (MediaListener.instance != null) MediaListener.instance.syncCallIsland();
        }, 300);
        setAnimating(false);
        ui.removeCallbacks(ticker);
    }

    void setAnimating(boolean on) {
        if (dock != null) dock.setRunning(on);
        battery.setRunning(on);
        speedBar.setRunning(on);
        eq.setRunning(on);
        pet.setRunning(on && petOn());
        lowBar.setRunning(on);
        aiBar.setRunning(on);
        soundBars.setRunning(on);
    }

    @Override
    public void onTrimMemory(int level) {
        super.onTrimMemory(level);
        if (level >= TRIM_MEMORY_UI_HIDDEN) {
            Bg.trimTo(12L << 20);
            if (homeSheet == null || !homeSheet.isShowing()) prevCache.evictAll();
        }
        if (level >= TRIM_MEMORY_BACKGROUND) NewFaces.trim();
        if (level >= TRIM_MEMORY_BACKGROUND) {
            IconCache.trim();
            Bg.trimTo(0);
        }
        if (level >= TRIM_MEMORY_COMPLETE) IconCache.clear();
    }

    @Override
    public void onLowMemory() {
        super.onLowMemory();
        NewFaces.trim();
        IconCache.clear();
        Bg.trimTo(0);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        Hub.remove(this);
        ui.removeCallbacksAndMessages(null);
        if (sr != null) {
            try {
                sr.destroy();
            } catch (Exception ignored) {
            }
            sr = null;
        }
        try {
            if (audioCb != null) ((AudioManager) getSystemService(AUDIO_SERVICE)).unregisterAudioDeviceCallback(audioCb);
            if (wpListener != null) android.app.WallpaperManager.getInstance(this).removeOnColorsChangedListener(wpListener);
        } catch (Exception ignored) {
        }
        try {
            unregisterReceiver(batteryRx);
            unregisterReceiver(timeRx);
            unregisterReceiver(pkgRx);
        } catch (Exception ignored) {
        }
        try {
            unregisterReceiver(sysRx);
        } catch (Exception ignored) {
        }
        try {
            msm.removeOnActiveSessionsChangedListener(sessionsListener);
        } catch (Exception ignored) {
        }
        try {
            if (netCb != null) cm.unregisterNetworkCallback(netCb);
        } catch (Exception ignored) {
        }
        if (controller != null) controller.unregisterCallback(mediaCb);
        bg.shutdownNow();
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        // Botón de inicio estando ya en el launcher
        if (settingsSheet != null) closeSettings();
        if (groupSheet != null && groupSheet.getVisibility() == View.VISIBLE) closeGroup();
        if (drawerOpen) closeDrawer(true);
        if (feedOpen) closeFeed();
        setIsland(false);
        if (!drawerOpen && page == 0 && pet != null) pet.goHome();
        if (!drawerOpen && page != 0) setPage(0, true);
    }

    @SuppressWarnings("deprecation")
    @Override
    public void onBackPressed() {
        if (settingsSheet != null) closeSettings();
        else if (islandOpen) setIsland(false);
        else if (groupSheet != null && groupSheet.getVisibility() == View.VISIBLE) closeGroup();
        else if (feedOpen) closeFeed();
        else if (drawerOpen) closeDrawer(true);
        else if (page != 0) setPage(0, true);
    }

    @Override
    public boolean dispatchTouchEvent(MotionEvent e) {
        if (e.getActionMasked() == MotionEvent.ACTION_DOWN && ambient != null && !drawerOpen && !feedOpen && page == 0) ambient.burst(e.getRawX(), e.getRawY());
        if (e.getActionMasked() == MotionEvent.ACTION_DOWN) {
            Rect r = new Rect();
            island.getGlobalVisibleRect(r);
            touchInIsland = island.getVisibility() == View.VISIBLE && r.contains((int) e.getRawX(), (int) e.getRawY());
            if (!touchInIsland && edgeAi != null && edgeAi.getVisibility() == View.VISIBLE) {
                edgeAi.getGlobalVisibleRect(r);
                touchInIsland = r.contains((int) e.getRawX(), (int) e.getRawY()) && e.getRawX() > r.right - dp(96);
            }
            if (islandOpen && !drawerOpen && !touchInIsland) setIsland(false);
        }
        if (e.getActionMasked() == MotionEvent.ACTION_DOWN) {
            touchOnPet = pet.getVisibility() == View.VISIBLE && pet.hits(e.getX(), e.getY());
        }
        if (!drawerOpen && !feedOpen && page == 0 && !touchOnPet
                && (e.getActionMasked() == MotionEvent.ACTION_DOWN || e.getActionMasked() == MotionEvent.ACTION_MOVE)) {
            pet.lookAt(e.getX(), e.getY());
        }
        if (gd != null && !touchOnPet) gd.onTouchEvent(e);
        return super.dispatchTouchEvent(e);
    }

    @Override
    public void onHubChanged() {
        renderToggles();
        renderFeedCard();
        checkNewFeed();
        if (feedOpen && feedAdapter != null) feedAdapter.notifyDataSetChanged();
        updatePet();
        if (page == 1) renderSession();
    }

    final Runnable ticker = new Runnable() {
        int n;

        @Override
        public void run() {
            updateSpeed();
            updateProgress();
            syncPet();
            if (n % 5 == 0) refreshRam();
            if (++n % 180 == 0) refreshUsage();
            if (n % 60 == 0) {
                refreshStorage();
                updatePet();
                lazyMoment();
                pet.careTick();
            }
            if (peekUntil > 0 && System.currentTimeMillis() > peekUntil) {
                peekUntil = 0;
                renderNotch(true);
            }
            if (motivUntil > 0 && System.currentTimeMillis() > motivUntil) {
                motivUntil = 0;
                renderNotch(true);
            }
            if (n % 420 == 200) autoCurious();
            if (n % 300 == 150 && page == 0 && !drawerOpen && prefs.getBoolean("motiv", true)) showMotivation(null);
            if (resumed) ui.postDelayed(this, 1000);
        }
    };

    // ───────────────────────── interfaz ─────────────────────────

    void buildUi() {
        root = new FrameLayout(this);

        scrim = new View(this);
        scrim.setBackground(new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,
                new int[]{0x8C000000, 0x26000000, 0x33000000, 0xA6000000}));
        root.addView(scrim, new FrameLayout.LayoutParams(-1, -1));

        glow = new LaunchFxView(this);
        root.addView(glow, new FrameLayout.LayoutParams(-1, -1));

        home = new LinearLayout(this);
        home.setOrientation(LinearLayout.VERTICAL);
        home.setClipChildren(false);
        root.addView(home, new FrameLayout.LayoutParams(-1, -1));
        ambient = new AmbientFxView(this);
        ambient.load(prefs, "fxHome");
        root.addView(ambient, new FrameLayout.LayoutParams(-1, -1));

        lowBar = new LowBarView(this);
        lowBar.setVisibility(View.GONE);
        LinearLayout.LayoutParams lbp = new LinearLayout.LayoutParams(-1, dp(4));
        lbp.setMargins(dp(40), dp(2), dp(40), dp(4));
        home.addView(lowBar, lbp);

        buildIsland();

        soundBars = new SoundBarsView(this);
        soundBars.setVisibility(View.GONE);
        soundBars.setUseReal(prefs.getBoolean("realEq", false)
                && checkSelfPermission(Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED);
        LinearLayout.LayoutParams sbl = new LinearLayout.LayoutParams(-1, dp(26));
        sbl.setMargins(dp(26), dp(8), dp(26), 0);
        home.addView(soundBars, sbl);

        pager = new FrameLayout(this);
        pager.setClipChildren(false);
        home.addView(pager, new LinearLayout.LayoutParams(-1, 0, 1));
        buildPage1();
        buildPage2();
        buildPanel();
        pager.addOnLayoutChangeListener((v, l, t, r, b, ol, ot, or, ob) -> {
            if (r - l != or - ol) setPage(page, false);
        });

        LinearLayout dots = new LinearLayout(this);
        dotsRow = dots;
        dots.setGravity(Gravity.CENTER);
        dot0 = new View(this);
        dot1 = new View(this);
        dot0.setBackground(round(TXT, 3));
        dot1.setBackground(round(TXT, 3));
        LinearLayout.LayoutParams d0 = new LinearLayout.LayoutParams(dp(16), dp(5));
        LinearLayout.LayoutParams d1 = new LinearLayout.LayoutParams(dp(5), dp(5));
        d1.leftMargin = dp(6);
        dots.addView(dot0, d0);
        dots.addView(dot1, d1);
        dot0.setOnClickListener(v -> setPage(0, true));
        dot1.setOnClickListener(v -> setPage(1, true));
        LinearLayout.LayoutParams dlp = new LinearLayout.LayoutParams(-1, dp(14));
        dlp.setMargins(0, dp(2), 0, dp(2));
        home.addView(dots, dlp);

        // modo música: acceso discreto al reproductor
        musicChip = text("", 12.5f, TXT, "sans-serif-medium");
        musicChip.setSingleLine(true);
        musicChip.setEllipsize(TextUtils.TruncateAt.END);
        musicChip.setGravity(Gravity.CENTER);
        musicChip.setPadding(dp(16), dp(8), dp(16), dp(8));
        musicChip.setBackground(new GlassDrawable(20, 0x5214202E, 0x660A0F18, getResources().getDisplayMetrics().density));
        musicChip.setVisibility(View.GONE);
        musicChip.setOnClickListener(v -> {
            v.animate().scaleX(0.94f).scaleY(0.94f).setDuration(90).withEndAction(() ->
                    v.animate().scaleX(1f).scaleY(1f).setDuration(220).setInterpolator(new OvershootInterpolator(2f)).start()).start();
            openMusicApp();
        });
        LinearLayout.LayoutParams mcp = new LinearLayout.LayoutParams(-2, -2);
        mcp.gravity = Gravity.CENTER_HORIZONTAL;
        mcp.bottomMargin = dp(6);
        mcp.leftMargin = mcp.rightMargin = dp(40);
        home.addView(musicChip, home.indexOfChild(dots), mcp);

        dock = new DockView(this);
        dock.setListener(new DockView.Listener() {
            @Override
            public void onLaunch(AppInfo a, float cx, float cy) {
                launchAt(a, dock, cx, cy);
            }

            @Override
            public void onLong(AppInfo a, float cx, float cy) {
                appMenu(a, dock);
            }
        });
        home.addView(dock, new LinearLayout.LayoutParams(-1, dp(92)));

        // widgets estilo Pixel en lugar de la fila de íconos
        widgets = new PixelWidgetsView(this);
        widgets.setListener(new PixelWidgetsView.Listener() {
            @Override
            public void onBattery() {
                openBattery();
            }

            @Override
            public void onGlance() {
                if (controller != null || mode == MODE_MUSIC) {
                    if (controller != null) openPlayerApp();
                    else openMusicApp();
                } else safeStart(new Intent(AlarmClock.ACTION_SHOW_ALARMS));
            }

            @Override
            public void onWeather() {
                enableWeather();
            }

            @Override
            public void onPlayPause() {
                widgetMedia(1);
            }

            @Override
            public void onNext() {
                widgetMedia(2);
            }
        });
        home.addView(widgets, home.indexOfChild(dock), new LinearLayout.LayoutParams(-1, -2));

        aiBar = new AiBarView(this);
        aiBar.setListener(new AiBarView.Listener() {
            @Override
            public void onAsk() {
                openAi();
            }

            @Override
            public void onMic() {
                if (aiBar.getState() == AiBarView.LISTENING && sr != null) sr.stopListening();
                else if (aiBar.getState() == AiBarView.IDLE) startVoice();
            }

            @Override
            public void onMicLong() {
                systemVoice();
            }
        });
        home.addView(aiBar, new LinearLayout.LayoutParams(-1, dp(50)));

        // barra de búsqueda (boceto del inicio)
        searchPill = new LinearLayout(this);
        searchPill.setGravity(Gravity.CENTER_VERTICAL);
        searchPill.setPadding(dp(22), 0, dp(22), 0);
        searchPill.setBackground(new GlassDrawable(25, 0x5214202E, 0x660A0F18, getResources().getDisplayMetrics().density));
        TextView sIc = text("⌕", 22, MUTED, "sans-serif");
        searchPill.addView(sIc, new LinearLayout.LayoutParams(-2, -2));
        TextView sTx = text("Buscar", 15, MUTED, "sans-serif");
        searchPill.addView(sTx, lp(-2, -2, 12, 0, 0, 0));
        searchPill.setOnClickListener(v -> {
            v.animate().scaleX(0.97f).scaleY(0.97f).setDuration(90).withEndAction(() ->
                    v.animate().scaleX(1f).scaleY(1f).setDuration(200).start()).start();
            openDrawer();
            ui.postDelayed(() -> showSearch(true), 380);
        });
        LinearLayout.LayoutParams spl = new LinearLayout.LayoutParams(-1, dp(50));
        spl.setMargins(dp(26), dp(2), dp(26), dp(8));
        home.addView(searchPill, spl);
        setPage(0, false);

        // Auri vive encima de toda la pantalla de inicio
        pet = new PetView(this);
        pet.setSkin(prefs.getInt("auriSkin", AuriPainter.SKIN_MANDA));
        pet.setHost(new PetView.Host() {
            @Override
            public void onPoke() {
                wakeUntil = System.currentTimeMillis() + 90_000;
                updatePet();
            }

            @Override
            public void onMusic() {
                openMusicApp();
            }

            @Override
            public void onCare(String what) {
            }

            @Override
            public void onTalk() {
                tellCuriosity();
            }
        });
        root.addView(pet, new FrameLayout.LayoutParams(-1, -1));
        pet.addOnLayoutChangeListener((v, l, t, r, b, ol, ot, or, ob) -> ui.post(this::updateFloors));
        pet.setPixel(prefs.getBoolean("pixelPet", true));

        // muesca lateral de IA (borde derecho)
        edgeAi = new EdgeAiView(this);
        FrameLayout.LayoutParams ep = new FrameLayout.LayoutParams(dp(98), edgeAi.wantedHeight(3), Gravity.END | Gravity.TOP);
        ep.topMargin = (int) (getResources().getDisplayMetrics().heightPixels * 0.24f);
        root.addView(edgeAi, ep);
        edgeAi.setTranslationY(prefs.getFloat("edgeY", 0f));
        if (!prefs.getBoolean("minimalV2", false)) {
            // inicio más limpio: la muesca lateral de IA queda guardada (se abre desde su manija)
            prefs.edit().putBoolean("minimalV2", true).putBoolean("minimalV1", true).putBoolean("edgeOpen", false).apply();
        }
        if (!prefs.getBoolean("minimalV1", false)) {
            // inicio minimalista: la IA queda siempre a la vista en la muesca lateral
            prefs.edit().putBoolean("minimalV1", true).putBoolean("edgeAi", true).putBoolean("edgeOpen", true).apply();
        }
        edgeAi.setOpen(prefs.getBoolean("edgeOpen", true), false);
        edgeAi.setListener(new EdgeAiView.Listener() {
            @Override
            public void onItem(AiRingsView.Item it) {
                if (!hasUsageAccess()) {
                    openUsageSettings();
                    return;
                }
                launch(it.app, null);
            }

            @Override
            public void onLong(AiRingsView.Item it) {
                long t = val(todayTime, it.app.pkg);
                say(it.name + ": " + fmtDur(t) + " hoy 🤖", 2600);
            }

            @Override
            public void onGear() {
                aiEdgeMenu();
            }

            @Override
            public void onToggle(boolean open) {
                prefs.edit().putBoolean("edgeOpen", open).apply();
                applyEdgePadding(true);
            }

            @Override
            public void onMoved(float y) {
                prefs.edit().putFloat("edgeY", y).apply();
            }
        });
        applyEdgePadding(false);
        root.addView(tGear, gearLp);
        appsBtn = new AppsOrbView(this);
        appsBtn.setOnClickListener(v -> openDrawer());
        FrameLayout.LayoutParams abp = new FrameLayout.LayoutParams(dp(48), dp(48), Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL);
        abp.bottomMargin = insetBottom + dp(70);
        root.addView(appsBtn, abp);
        try {
            initModes();
            applyHomeLayout();
        } catch (RuntimeException ex) {
            android.util.Log.e("Aura", "inicio de modos", ex);
        }

        // la muesca alrededor de la cámara va encima de todo el inicio
        FrameLayout.LayoutParams ilp = new FrameLayout.LayoutParams(-2, -2, Gravity.TOP | Gravity.CENTER_HORIZONTAL);
        root.addView(island, ilp);

        // halo de la cámara (reemplaza la barra superior)
        halo = new HaloView(this);
        halo.setListener(new HaloView.Listener() {
            @Override
            public void onTap() {
                if (haloUnread().length > 0) openFeed();
                else if (controller != null && isPlaying()) openPlayerApp();
                else toast("Sin avisos nuevos");
            }

            @Override
            public void onLong() {
                openFeed();
            }
        });
        root.addView(halo, new FrameLayout.LayoutParams(dp(64), dp(64), Gravity.TOP | Gravity.START));

        // arco del pulgar (reemplaza la muesca lateral)
        arc = new ThumbArcView(this);
        arc.setListener(i -> {
            if (i >= 0 && i < arcApps.size()) launch(arcApps.get(i), null);
        });
        root.addView(arc, new FrameLayout.LayoutParams(-1, -1));
        arc.post(this::refreshArc);

        buildDrawer();
        buildFeedPanel();

        celestial = new CelestialView(this);
        celestial.setVisibility(View.GONE);
        root.addView(celestial, new FrameLayout.LayoutParams(-1, -1));

        fx = new LaunchFxView(this);
        root.addView(fx, new FrameLayout.LayoutParams(-1, -1));

        // pantalla de carga
        splash = new FrameLayout(this);
        splash.setBackground(new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, new int[]{0xFF0B0E16, 0xFF05070B}));
        splash.setClickable(true);
        LoaderView orbit = new LoaderView(this, LoaderView.ORBIT);
        splash.addView(orbit, new FrameLayout.LayoutParams(dp(150), dp(150), Gravity.CENTER));
        TextView brand = text("Aura", 30, TXT, "sans-serif-thin");
        brand.setLetterSpacing(0.3f);
        FrameLayout.LayoutParams bp = new FrameLayout.LayoutParams(-2, -2, Gravity.CENTER);
        bp.topMargin = dp(120);
        splash.addView(brand, bp);
        TextView by = text("by: Diego García", 13.5f, 0x5CF5F5F5, "sans-serif-light");
        by.setLetterSpacing(0.1f);
        FrameLayout.LayoutParams byp = new FrameLayout.LayoutParams(-2, -2, Gravity.CENTER);
        byp.topMargin = dp(162);
        splash.addView(by, byp);
        root.addView(splash, new FrameLayout.LayoutParams(-1, -1));
        splashAt = SystemClock.uptimeMillis();
        ui.postDelayed(this::hideSplash, 3000);
    }

    void hideSplash() {
        final FrameLayout s = splash;
        if (s == null) return;
        long wait = 900 - (SystemClock.uptimeMillis() - splashAt);
        if (wait > 0) {
            ui.postDelayed(this::hideSplash, wait);
            return;
        }
        splash = null;
        s.animate().alpha(0f).scaleX(1.08f).scaleY(1.08f).setDuration(520)
                .setInterpolator(new DecelerateInterpolator(2f)).withEndAction(() -> root.removeView(s)).start();
        animateIn();
    }

    /** Oculta la barra de estado en el inicio: la hora y los avisos viven en la muesca. */
    @SuppressWarnings("deprecation")
    void applyStatusBar() {
        boolean hide = prefs.getBoolean("hideStatus", true);
        if (Build.VERSION.SDK_INT >= 30) {
            WindowInsetsController c = getWindow().getInsetsController();
            if (c == null) return;
            if (hide) {
                c.setSystemBarsBehavior(WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE);
                c.hide(WindowInsets.Type.statusBars());
            } else c.show(WindowInsets.Type.statusBars());
        } else {
            int f = View.SYSTEM_UI_FLAG_LAYOUT_STABLE | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION;
            if (hide) f |= View.SYSTEM_UI_FLAG_FULLSCREEN | View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY;
            getWindow().getDecorView().setSystemUiVisibility(f);
        }
    }

    /** Centra la muesca sobre la cámara del teléfono. */
    HaloView halo;
    ThumbArcView arc;
    final List<AppInfo> arcApps = new ArrayList<>();
    long haloSeenAt;
    AppsOrbView appsBtn;
    PanelHomeView panel;
    HomeStylesView styled;
    PanelHomeView.Listener homeListener;
    ArcDrawerView arcDrawer;
    CursiveDrawerView cursiveDrawer;
    OrbitDrawerView orbitDrawer;
    boolean drawerListPeek;
    SoundBarsView panelEq;
    boolean eqRunning;
    android.app.Dialog homeSheet;
    FrameLayout listWrapRef;
    LinearLayout drawerHead, titleColRef;
    TextView drawerTitle, searchLink;
    LinearLayout dotsRow;
    String[] panelPkgs = new String[8];
    int panelAppCount = -1;

    boolean topBar() {
        return prefs.getBoolean("topBar", false);
    }

    /** Colores de las apps con avisos nuevos (máx. 4), sin repetir. */
    int[] haloUnread() {
        long since = Math.max(haloSeenAt, System.currentTimeMillis() - 6 * 3_600_000L);
        List<Integer> cs = new ArrayList<>();
        List<String> seen = new ArrayList<>();
        for (Hub.FeedItem f : Hub.feed) {
            if (f.time < since) break;
            if (seen.contains(f.pkg)) continue;
            seen.add(f.pkg);
            AppInfo a = byPkg(f.pkg);
            cs.add(a != null && a.color != 0 ? a.color | 0xFF000000 : MediaListener.brandColor(f.pkg));
            if (cs.size() >= 4) break;
        }
        int[] o = new int[cs.size()];
        for (int i = 0; i < o.length; i++) o[i] = cs.get(i);
        return o;
    }

    void updateHalo() {
        if (halo == null) return;
        boolean on = !topBar();
        halo.setVisibility(on && !panelOn() && !drawerOpen && !feedOpen ? View.VISIBLE : View.GONE);
        if (!on) return;
        halo.setState(haloUnread(), controller != null && isPlaying(), battNow <= 15 && !battCharging);
    }

    void placeHalo() {
        if (halo == null) return;
        int sw = getResources().getDisplayMetrics().widthPixels;
        boolean cam = !cutRect.isEmpty();
        float cx = cam ? cutRect.exactCenterX() : sw / 2f;
        float cy = cam ? cutRect.exactCenterY() : topInset + dp(14);
        FrameLayout.LayoutParams p = (FrameLayout.LayoutParams) halo.getLayoutParams();
        p.leftMargin = (int) (cx - dp(32));
        p.topMargin = (int) (cy - dp(32));
        halo.setLayoutParams(p);
        halo.setRadius(cam ? Math.max(cutRect.width(), cutRect.height()) / 2f + dp(5) : dp(9));
    }

    /** Las 4 burbujas del arco: Claude, ChatGPT y tus 2 apps más recientes. */
    void refreshArc() {
        if (arc == null) return;
        arcApps.clear();
        for (String[] ai : AI) {
            AppInfo a = byPkg(ai[0]);
            if (a != null) arcApps.add(a);
        }
        for (AppInfo a : recentApps) {
            if (arcApps.size() >= 4) break;
            if (!arcApps.contains(a)) arcApps.add(a);
        }
        for (AppInfo a : apps) {
            if (arcApps.size() >= 4) break;
            if (!arcApps.contains(a)) arcApps.add(a);
        }
        final List<ThumbArcView.Item> its = new ArrayList<>();
        for (int i = 0; i < arcApps.size(); i++) {
            final ThumbArcView.Item it = new ThumbArcView.Item();
            AppInfo a = arcApps.get(i);
            it.label = a.label;
            its.add(it);
            IconCache.getStyled(a, IconCache.ST_BUBBLE, b -> {
                it.icon = b;
                arc.invalidate();
            });
        }
        arc.setItems(its);
    }

    IslandView homeIsland;

    /**
     * Dynamic Island en el inicio: con las skins la isla antigua no se mostraba nunca,
     * así que se pone la misma isla del bloqueo encima de cualquier estilo.
     */
    void syncHomeIsland() {
        boolean want = prefs.getBoolean("homeIsland", true) && (panelOn() || !topBar());
        if (!want) {
            if (homeIsland != null) {
                homeIsland.stop();
                root.removeView(homeIsland);
                homeIsland = null;
            }
            return;
        }
        if (homeIsland == null) {
            homeIsland = new IslandView(this);
            homeIsland.setListener(pkg -> openMusicApp());
            homeIsland.setElevation(dp(24));
            root.addView(homeIsland, new FrameLayout.LayoutParams(-1, dp(300), Gravity.TOP));
        }
        homeIsland.start();
        // saluda al volver al inicio (como mucho cada 10 minutos)
        if (System.currentTimeMillis() - Hub.lastGreet > 10 * 60_000L) {
            Hub.lastGreet = System.currentTimeMillis();
            final IslandView isl = homeIsland;
            ui.postDelayed(() -> {
                if (isl == homeIsland && isl != null) isl.greet();
            }, root.findViewWithTag("splash") != null ? 1900 : 450);
        }
    }

    /** Presentación con el logo de Aura; el inicio "aterriza" cuando el orbe se disuelve. */
    void showSplash() {
        SplashView sv = new SplashView(this, prefs.getInt("auriSkin", AuriPainter.SKIN_MANDA));
        sv.setTag("splash");
        root.addView(sv, new FrameLayout.LayoutParams(-1, -1));
        sv.setElevation(dp(30));
        if (home != null) {
            home.setScaleX(1.08f);
            home.setScaleY(1.08f);
            home.setAlpha(0f);
            ui.postDelayed(() -> home.animate().scaleX(1f).scaleY(1f).alpha(1f).setDuration(560)
                    .setInterpolator(new android.view.animation.PathInterpolator(0.2f, 0f, 0f, 1f)).start(), 1200);
        }
        sv.start(() -> {
            if (home != null) {
                home.setAlpha(1f);
                home.setScaleX(1f);
                home.setScaleY(1f);
            }
            if (pet != null && petOn()) pet.greet();
        });
    }

    void placeIsland() {
        placeHalo();
        if (island == null || notchRow == null) return;
        int sw = getResources().getDisplayMetrics().widthPixels;
        boolean cam = !cutRect.isEmpty();
        FrameLayout.LayoutParams p = (FrameLayout.LayoutParams) island.getLayoutParams();
        p.topMargin = cam ? Math.max(0, cutRect.top - dp(5)) : topInset + dp(4);
        island.setLayoutParams(p);
        islandShift = cam ? cutRect.centerX() - sw / 2 : 0;
        if (!islandOpen) island.setTranslationX(islandShift);
        notchGap.getLayoutParams().width = cam ? cutRect.width() + dp(4) : dp(8);
        notchRow.getLayoutParams().height = cam ? Math.max(dp(22), cutRect.height() + dp(2)) : dp(24);
        notchRow.requestLayout();
    }

    /** Con el panel de IA abierto, el contenido deja espacio a la derecha. */
    void applyEdgePadding(boolean animate) {
        if (page1 == null || edgeAi == null) return;
        boolean on = prefs.getBoolean("edgeAi", true) && edgeAi.isOpen() && !sketchHome();
        int pad = on ? dp(60) : 0;
        if (page1.getPaddingRight() == pad) return;
        if (animate) {
            AutoTransition t = new AutoTransition();
            t.setDuration(380);
            t.setInterpolator(new DecelerateInterpolator(2f));
            TransitionManager.beginDelayedTransition(page1, t);
        }
        page1.setPadding(0, 0, pad, 0);
        ui.postDelayed(this::updateFloors, animate ? 420 : 60);
    }

    void buildPage1() {
        page1Scroll = new ScrollView(this);
        page1Scroll.setFillViewport(true);
        page1Scroll.setVerticalScrollBarEnabled(false);
        page1Scroll.setOverScrollMode(View.OVER_SCROLL_NEVER);
        page1Scroll.setClipChildren(false);
        page1Scroll.setOnScrollChangeListener((v, sx, sy, ox, oy) -> updateFloors());
        page1 = new LinearLayout(this);
        page1.setOrientation(LinearLayout.VERTICAL);
        page1.setClipChildren(false);
        page1.setOnLongClickListener(v -> {
            showHomeSheet();
            return true;
        });

        // fecha · batería · ajustes
        LinearLayout head = new LinearLayout(this);
        head.setGravity(Gravity.CENTER_VERTICAL);
        dateTv = text("", 13, MUTED, "sans-serif-medium");
        dateTv.setLetterSpacing(0.06f);
        dateTv.setSingleLine(true);
        dateTv.setEllipsize(TextUtils.TruncateAt.END);
        dateTv.setGravity(Gravity.CENTER);
        head.addView(dateTv, new LinearLayout.LayoutParams(0, -2, 1));
        dateTv.setOnLongClickListener(v -> {
            showModes();
            return true;
        });
        modeChip = text("", 11, TXT, "sans-serif-medium");
        modeChip.setLetterSpacing(0.08f);
        modeChip.setPadding(dp(10), dp(4), dp(10), dp(4));
        modeChip.setVisibility(View.GONE);
        modeChip.setOnClickListener(v -> showModes());
        head.addView(modeChip, new LinearLayout.LayoutParams(-2, -2));
        LinearLayout batt = new LinearLayout(this);
        batt.setGravity(Gravity.CENTER_VERTICAL);
        batt.setPadding(dp(10), dp(6), dp(12), dp(6));
        batt.setBackground(round(0x26FFFFFF, 16));
        battery = new BatteryView(this);
        batt.addView(battery, new LinearLayout.LayoutParams(dp(34), dp(16)));
        battPct = text("", 13.5f, TXT, "sans-serif-medium");
        batt.addView(battPct, lp(-2, -2, 7, 0, 0, 0));
        batt.setOnClickListener(v -> openBattery());
        // inicio minimalista: la batería ya está en los medidores; la píldora no se muestra
        tGear = new GlyphButton(this, GlyphButton.GEAR, null);
        tGear.setShowLabel(false);
        tGear.setAlpha(0.55f);
        tGear.setOnClickListener(v -> showSettings());
        LinearLayout.LayoutParams gp = new LinearLayout.LayoutParams(dp(38), dp(38));
        gp.leftMargin = dp(8);
        // boceto: el engranaje va arriba a la derecha, fuera de la fila de la fecha
        gearLp = new FrameLayout.LayoutParams(dp(40), dp(40), Gravity.TOP | Gravity.END);
        gearLp.topMargin = dp(104);
        gearLp.rightMargin = dp(16);

        // hora estilo Pixel: horas sobre minutos, grande y en degradado oscuro (Auri camina encima)
        // reloj: horas nítidas, minutos más tenues; tipografía ligera; color según el fondo
        clock = text("", 112, TXT, "sans-serif");
        clock.setTypeface(Typeface.create(Typeface.SANS_SERIF, 250, false));
        clock.setLetterSpacing(-0.03f);
        clock.setIncludeFontPadding(false);
        clock.setLineSpacing(0, 0.82f);
        clock.setShadowLayer(dp(10), 0, dp(1), 0x26000000);
        clock.setOnClickListener(v -> safeStart(new Intent(AlarmClock.ACTION_SHOW_ALARMS)));
        clock.setGravity(Gravity.CENTER_HORIZONTAL);
        clock.setTextAlignment(View.TEXT_ALIGNMENT_CENTER);
        page1.addView(clock, lp(-1, -2, 0, 64, 0, 10));
        page1.addView(head, lp(-1, -2, 4, 0, 0, 0));
        page1.addView(new View(this), new LinearLayout.LayoutParams(-1, 0, 1));

        // sistema: RAM, almacenamiento, batería, temperatura + velocidad
        sysCard = new LinearLayout(this);
        sysCard.setOrientation(LinearLayout.VERTICAL);
        LinearLayout sh = sectionHead("SISTEMA");
        speedTv = text("↓ 0 B/s   ↑ 0 B/s", 11, MUTED, "sans-serif-medium");
        speedTv.setSingleLine(true);
        // velocidad de red: se sigue midiendo pero no se muestra en el inicio
        speedBar = new SpeedBarView(this);
        gauges = new GaugeRowView(this);
        gauges.setListener(i -> {
            if (i == 0) openDeviceCare();
            else if (i == 1) safeStart(new Intent(Settings.ACTION_INTERNAL_STORAGE_SETTINGS));
            else openBattery();
        });
        sysCard.addView(gauges, lp(-1, -2, 0, 0, 0, 0));
        page1.addView(sysCard, lp(-1, -2, 8, 0, 8, 10));
        sysCard.setVisibility(View.GONE); // los datos de los anillos se muestran en los 4 círculos
        circles = new HomeCirclesView(this);
        circles.setListener(i -> {
            if (i == 0) openBattery();
            else if (i == 1) openDeviceCare();
            else {
                AppInfo a = byPkg(i == 2 ? AI[1][0] : AI[0][0]);
                if (a == null) toast("No encontré esa app");
                else if (!hasUsageAccess()) openUsageSettings();
                else launch(a, null);
            }
        });
        page1.addView(circles, lp(-1, -2, 12, 24, 12, 8));
        statsTv = text("", 12, FAINT, "sans-serif-medium");
        statsTv.setLetterSpacing(0.04f);
        statsTv.setSingleLine(true);
        statsTv.setEllipsize(TextUtils.TruncateAt.END);
        statsTv.setOnClickListener(v -> openDeviceCare());
        page1.addView(statsTv, page1.indexOfChild(head) + 1, lp(-1, -2, 4, 6, 0, 0));
        statsTv.setVisibility(View.GONE); // los anillos ya muestran esto
        gauges.onSet = this::updateStats;

        // tus apps hoy: consumo por app, estilo Muelle (la IA vive en la muesca lateral)
        aiCard = card();
        LinearLayout ah = sectionHead("TUS APPS HOY");
        aiToday = text("", 12, TXT, "sans-serif-medium");
        aiToday.setSingleLine(true);
        ah.addView(aiToday);
        TextView more = text("  Ver ›", 12, MINT, "sans-serif-medium");
        more.setPadding(dp(6), dp(4), 0, dp(4));
        more.setOnClickListener(v -> setPage(1, true));
        ah.addView(more);
        aiCard.addView(ah);
        aiRings = new AiRingsView(this);
        aiRings.setListener(new AiRingsView.Listener() {
            @Override
            public void onItem(AiRingsView.Item it) {
                launch(it.app, null);
            }

            @Override
            public void onLong(AiRingsView.Item it) {
                appMenu(it.app, aiRings);
            }

            @Override
            public void onEmpty() {
                if (!hasUsageAccess()) openUsageSettings();
                else setPage(1, true);
            }
        });
        aiCard.addView(aiRings, lp(-1, -2, 0, 10, 0, 0));
        // "Tus apps hoy" pasa a la página Hoy (se agrega en buildPage2)

        // accesos rápidos
        quickRow = new LinearLayout(this);
        tDnd = new GlyphButton(this, GlyphButton.MOON, "No molestar");
        tMusic = new GlyphButton(this, GlyphButton.HEADPHONES, "Audífonos");
        tPet = new GlyphButton(this, GlyphButton.PAW, "Mascota");
        tApps = new GlyphButton(this, GlyphButton.GRID, "Apps");
        for (GlyphButton g : new GlyphButton[]{tDnd, tMusic, tPet, tApps})
            quickRow.addView(g, new LinearLayout.LayoutParams(0, -2, 1));
        tDnd.setOnClickListener(v -> toggleDnd());
        tMusic.setOnClickListener(v -> toggleMusic());
        tMusic.setOnLongClickListener(v -> {
            pickMusicApp();
            return true;
        });
        tPet.setOnClickListener(v -> {
            pet.goHome();
            say(AuriCare.happiness() > 60 ? "¡Aquí estoy! 🥰" : "Te necesito… 🥺", 2200);
        });
        tPet.setOnLongClickListener(v -> {
            pickSkin();
            return true;
        });
        tApps.setOnClickListener(v -> openDrawer());
        // los accesos rápidos también pasan a la página Hoy

        page1Scroll.addView(page1, new FrameLayout.LayoutParams(-1, -2));
        pager.addView(page1Scroll, new FrameLayout.LayoutParams(-1, -1));
    }

    LinearLayout sectionHead(String title) {
        LinearLayout h = new LinearLayout(this);
        h.setGravity(Gravity.CENTER_VERTICAL);
        TextView t = text(title, 11, FAINT, "sans-serif-medium");
        t.setLetterSpacing(0.16f);
        h.addView(t, new LinearLayout.LayoutParams(0, -2, 1));
        return h;
    }

    /** Las tarjetas entran en cascada al volver al inicio. */
    void animateIn() {
        if (styled != null && styled.getVisibility() == View.VISIBLE) styled.playEnter();
        if (page1 == null) return;
        for (int i = 0; i < page1.getChildCount(); i++) {
            View v = page1.getChildAt(i);
            v.animate().cancel();
            v.setAlpha(0f);
            v.setTranslationY(dp(26));
            v.animate().alpha(1f).translationY(0).setStartDelay(40L * i).setDuration(520)
                    .setInterpolator(new DecelerateInterpolator(2.4f)).start();
        }
        if (dock != null) {
            dock.setTranslationY(dp(40));
            dock.setAlpha(0f);
            dock.animate().translationY(0).alpha(1f).setStartDelay(200).setDuration(560)
                    .setInterpolator(new OvershootInterpolator(1.1f)).start();
        }
        gauges.replay();
        aiRings.replay();
        if (edgeAi != null) {
            edgeAi.replay();
            if (edgeAi.getVisibility() == View.VISIBLE && edgeAi.isOpen()) {
                edgeAi.setOpen(false, false);
                ui.postDelayed(() -> edgeAi.setOpen(true, true), 260);
            }
        }
        ui.postDelayed(this::updateFloors, 700);
    }

    /** Pisos para Auri: la hora (su casa), el borde de cada tarjeta y el dock. */
    void updateFloors() {
        if (pet == null || pet.getWidth() == 0 || clock == null) return;
        List<RectF> f = new ArrayList<>();
        int[] pl = new int[2];
        pet.getLocationInWindow(pl);
        if (page != 0 || drawerOpen || feedOpen) {
            // fuera del inicio Auri te acompaña caminando por abajo
            List<RectF> g = new ArrayList<>();
            g.add(new RectF(dp(30), pet.getHeight() - dp(150), pet.getWidth() - dp(30), pet.getHeight() - dp(150) + 1));
            pet.setFloors(g);
            return;
        }
        if (panelOn() && panel != null) {
            View hv = homeStyle() == 0 ? panel : styled;
            List<RectF> src = homeStyle() == 0 ? panel.floorRects() : new ArrayList<>(styled.floorRects());
            int[] ql = new int[2];
            hv.getLocationInWindow(ql);
            for (RectF r : src) {
                float top = r.top + ql[1] - pl[1];
                if (top < dp(60) || top > pet.getHeight() - dp(10)) continue;
                f.add(new RectF(r.left + ql[0] - pl[0], top, r.right + ql[0] - pl[0], top + 1));
            }
            if (!f.isEmpty()) pet.setFloors(f);
            return;
        }
        addFloor(f, clock, pl, clock.getTextSize() * 0.21f, 0);
        addFloor(f, sysCard, pl, 0, dp(10));
        addFloor(f, statsTv, pl, 0, dp(4));
        addFloor(f, dock, pl, dp(24), dp(30));
        addFloor(f, widgets, pl, dp(6), dp(30));
        addFloor(f, circles, pl, dp(2), dp(24));
        addFloor(f, aiBar, pl, dp(4), dp(40));
        if (!f.isEmpty()) {
            // la hora puede ser angosta: dale espacio para pasear
            RectF h = f.get(0);
            if (h.width() < dp(170)) h.right = h.left + dp(170);
            pet.setFloors(f);
        }
    }

    void addFloor(List<RectF> f, View v, int[] pl, float dy, float inset) {
        if (v == null || v.getWidth() == 0 || v.getVisibility() != View.VISIBLE) return;
        int[] l = new int[2];
        v.getLocationInWindow(l);
        float top = l[1] - pl[1] + dy;
        if (top < dp(60) || top > pet.getHeight() - dp(10)) return;
        float left = l[0] - pl[0] + inset;
        f.add(new RectF(left, top, l[0] - pl[0] + v.getWidth() - inset, top + 1));
    }

    boolean petOn() {
        return prefs.getBoolean("petOn", true);
    }

    void setPetOn(boolean on) {
        prefs.edit().putBoolean("petOn", on).apply();
        if (!on && pet != null) {
            pet.setRunning(false);
            pet.setVisibility(View.INVISIBLE);
        }
        if (MediaListener.instance != null) MediaListener.instance.refreshOverlays();
        syncPet();
        if (on && pet != null) {
            pet.goHome();
            ui.postDelayed(() -> say("¡Volví! 🥰", 2000), 400);
        }
    }

    /** Aviso corto: lo dice Auri si está encendida; si no, sale como mensaje normal. */
    void note(String s, long ms) {
        if (petOn()) say(s, ms);
        else toast(s);
    }

    void syncPet() {
        if (pet == null || fx == null || home == null) return;
        syncChrome();
        boolean show = petOn() && settingsSheet == null
                && home.getVisibility() == View.VISIBLE && !fx.isRunning() && mode != MODE_FOCUS;
        int vis = show ? View.VISIBLE : View.INVISIBLE;
        if (pet.getVisibility() != vis) {
            pet.setVisibility(vis);
            if (show) {
                pet.setAlpha(0f);
                pet.animate().alpha(1f).setDuration(260).start();
                pet.setRunning(resumed);
            }
        }
        if (show) updateFloors();
    }

    /** Muesca y panel de IA: solo en la primera página sin nada encima. */
    void syncChrome() {
        boolean home0 = page == 0 && !drawerOpen && !feedOpen && settingsSheet == null;
        if (tGear != null && tGear.getParent() == root) tGear.setVisibility(home0 && !panelOn() ? View.VISIBLE : View.INVISIBLE);
        if (panelEq != null) {
            boolean run = resumed && panelOn() && homeStyle() == 0 && home0;
            if (run != eqRunning) {
                eqRunning = run;
                panelEq.setRunning(run);
            }
            panelEq.setVisibility(panelOn() && homeStyle() == 0 ? View.VISIBLE : View.GONE);
        }
        if (appsBtn != null) appsBtn.setVisibility(!panelOn() && !drawerOpen && !feedOpen && settingsSheet == null && mode != MODE_GAME ? View.VISIBLE : View.GONE);
        if (edgeAi != null) {
            boolean want = home0 && !panelOn() && prefs.getBoolean("edgeAi", true) && !prefs.getBoolean("arc", true) && mode != MODE_FOCUS && mode != MODE_GAME && !sketchHome();
            int vis = want ? View.VISIBLE : View.GONE;
            if (edgeAi.getVisibility() != vis) {
                edgeAi.setVisibility(vis);
                if (want) {
                    edgeAi.setAlpha(0f);
                    edgeAi.animate().alpha(1f).setDuration(240).start();
                }
            }
        }
        if (island != null) {
            boolean want = !drawerOpen && !feedOpen;
            float a = want ? 1f : 0f;
            if (island.getAlpha() != a && island.animate() != null) island.animate().alpha(a).setDuration(200).start();
            island.setVisibility(topBar() && !panelOn() && (want || island.getAlpha() > 0) ? View.VISIBLE : View.INVISIBLE);
        }
        updateHalo();
        if (arc != null) {
            boolean arcOn = prefs.getBoolean("arc", true) && !panelOn() && page == 0 && !drawerOpen && !feedOpen && settingsSheet == null
                    && mode != MODE_FOCUS;
            arc.setVisibility(arcOn ? View.VISIBLE : View.GONE);
        }
    }

    void openDeviceCare() {
        Intent i = getPackageManager().getLaunchIntentForPackage("com.samsung.android.lool");
        if (i != null) safeStart(i);
        else safeStart(new Intent(Settings.ACTION_SETTINGS));
    }

    /** RAM usada (ActivityManager.MemoryInfo). */
    void refreshRam() {
        if (gauges == null) return;
        try {
            android.app.ActivityManager amg = (android.app.ActivityManager) getSystemService(ACTIVITY_SERVICE);
            android.app.ActivityManager.MemoryInfo mi = new android.app.ActivityManager.MemoryInfo();
            amg.getMemoryInfo(mi);
            float used = 1f - mi.availMem / (float) mi.totalMem;
            long nominal = 2;
            while (nominal * 1_000_000_000L < mi.totalMem && nominal < 64) nominal += 2;
            String sub = String.format(ES, "%.1f de %d GB", (mi.totalMem - mi.availMem) / 1e9, nominal);
            int c1 = used > 0.85f ? 0xFFFF6B6B : 0xFFB388FF, c2 = used > 0.85f ? 0xFFFFB86B : 0xFF7AA2FF;
            gauges.set(0, "RAM", used, Math.round(used * 100) + "%", sub, c1, c2);
        } catch (Exception ignored) {
        }
    }

    void buildPage2() {
        page2Scroll = new ScrollView(this);
        page2Scroll.setVerticalScrollBarEnabled(false);
        page2Scroll.setOverScrollMode(View.OVER_SCROLL_NEVER);
        page2 = new LinearLayout(this);
        page2.setOrientation(LinearLayout.VERTICAL);
        page2.setPadding(0, dp(8), 0, dp(12));
        page2Scroll.addView(page2);

        page2.addView(text("Hoy", 34, TXT, "sans-serif-light"), lp(-2, -2, 2, 6, 0, 12));
        page2.addView(aiCard, lp(-1, -2, 0, 0, 0, 12));

        // Redes en un solo sitio
        LinearLayout social = card();
        LinearLayout sh = new LinearLayout(this);
        sh.setGravity(Gravity.CENTER_VERTICAL);
        sh.addView(text("REDES", 11, FAINT, "sans-serif-medium"), new LinearLayout.LayoutParams(0, -2, 1));
        TextView all = text("Ver todo ›", 12.5f, MINT, "sans-serif-medium");
        sh.addView(all);
        social.addView(sh);
        feedBox = new LinearLayout(this);
        feedBox.setOrientation(LinearLayout.VERTICAL);
        social.addView(feedBox, lp(-1, -2, 0, 4, 0, 0));
        social.setOnClickListener(v -> openFeed());
        page2.addView(social, lp(-1, -2, 0, 0, 0, 12));

        // Datos
        LinearLayout data = card();
        data.addView(text("DATOS", 11, FAINT, "sans-serif-medium"));
        LinearLayout dr = new LinearLayout(this);
        dr.setGravity(Gravity.BOTTOM);
        LinearLayout dm = new LinearLayout(this);
        dm.setOrientation(LinearLayout.VERTICAL);
        dataMobile = text("--", 26, TXT, "sans-serif-light");
        dm.addView(dataMobile);
        dataMobileCap = text("datos móviles este mes", 11.5f, MUTED, "sans-serif");
        dm.addView(dataMobileCap);
        dr.addView(dm, new LinearLayout.LayoutParams(0, -2, 1));
        LinearLayout dw = new LinearLayout(this);
        dw.setOrientation(LinearLayout.VERTICAL);
        dw.setGravity(Gravity.END);
        dataWifi = text("--", 18, TXT, "sans-serif-light");
        dw.addView(dataWifi);
        dw.addView(text("Wi-Fi hoy", 11.5f, MUTED, "sans-serif"));
        dr.addView(dw);
        data.addView(dr, lp(-1, -2, 0, 6, 0, 0));
        data.setOnClickListener(v -> {
            if (!hasUsageAccess()) openUsageSettings();
            else safeStart(new Intent(Settings.ACTION_DATA_USAGE_SETTINGS));
        });
        page2.addView(data, lp(-1, -2, 0, 0, 0, 12));

        // Tiempo en pantalla
        LinearLayout scr = card();
        LinearLayout sch = new LinearLayout(this);
        sch.setGravity(Gravity.CENTER_VERTICAL);
        sch.addView(text("TIEMPO EN PANTALLA", 11, FAINT, "sans-serif-medium"), new LinearLayout.LayoutParams(0, -2, 1));
        screenTotal = text("", 12.5f, TXT, "sans-serif-medium");
        sch.addView(screenTotal);
        scr.addView(sch);
        screenBox = new LinearLayout(this);
        screenBox.setOrientation(LinearLayout.VERTICAL);
        scr.addView(screenBox, lp(-1, -2, 0, 4, 0, 0));
        page2.addView(scr, lp(-1, -2, 0, 0, 0, 12));

        // Consumo de IA
        LinearLayout ai = card();
        LinearLayout aiHead = new LinearLayout(this);
        aiHead.setGravity(Gravity.CENTER_VERTICAL);
        aiHead.addView(text("CONSUMO DE IA · HOY", 11, FAINT, "sans-serif-medium"), new LinearLayout.LayoutParams(0, -2, 1));
        aiTotal = text("", 12.5f, TXT, "sans-serif-medium");
        aiHead.addView(aiTotal);
        ai.addView(aiHead);
        aiList = new LinearLayout(this);
        aiList.setOrientation(LinearLayout.VERTICAL);
        ai.addView(aiList, lp(-1, -2, 0, 6, 0, 0));
        page2.addView(ai, lp(-1, -2, 0, 0, 0, 0));

        pager.addView(page2Scroll, new FrameLayout.LayoutParams(-1, -1));
    }

    void setPage(int p, boolean animate) {
        page = p;
        float w = pager.getWidth() > 0 ? pager.getWidth() : getResources().getDisplayMetrics().widthPixels;
        float x1 = -p * w, x2 = (1 - p) * w;
        if (animate) {
            DecelerateInterpolator di = new DecelerateInterpolator(2.2f);
            page1Scroll.animate().translationX(x1).alpha(p == 0 ? 1f : 0.2f).scaleX(p == 0 ? 1f : 0.94f).scaleY(p == 0 ? 1f : 0.94f)
                    .setDuration(420).setInterpolator(di).start();
            if (panel != null)
                panel.animate().translationX(x1).alpha(p == 0 ? 1f : 0.2f).scaleX(p == 0 ? 1f : 0.94f).scaleY(p == 0 ? 1f : 0.94f)
                        .setDuration(420).setInterpolator(di).start();
            page2Scroll.animate().translationX(x2).alpha(p == 1 ? 1f : 0.2f).scaleX(p == 1 ? 1f : 0.94f).scaleY(p == 1 ? 1f : 0.94f)
                    .setDuration(420).setInterpolator(di).start();
        } else {
            page1Scroll.setTranslationX(x1);
            page2Scroll.setTranslationX(x2);
            page1Scroll.setAlpha(p == 0 ? 1f : 0.2f);
            if (panel != null) {
                panel.setTranslationX(x1);
                panel.setAlpha(p == 0 ? 1f : 0.2f);
            }
            page2Scroll.setAlpha(p == 1 ? 1f : 0.2f);
        }
        if (dot0 != null) {
            dot0.getLayoutParams().width = dp(p == 0 ? 16 : 5);
            dot1.getLayoutParams().width = dp(p == 1 ? 16 : 5);
            dot0.setAlpha(p == 0 ? 1f : 0.4f);
            dot1.setAlpha(p == 1 ? 1f : 0.4f);
            dot0.requestLayout();
            dot1.requestLayout();
        }
        if (pet != null) syncPet();
        if (p == 1 && animate) {
            refreshUsage();
            renderSession();
            renderFeedCard();
        }
    }

    void buildIsland() {
        island = new LinearLayout(this);
        island.setOrientation(LinearLayout.VERTICAL);
        islandBg = new GradientDrawable();
        islandBg.setColor(0xF2000000);
        islandBg.setCornerRadius(dp(14));
        islandBg.setStroke(dp(1), 0x1AFFFFFF);
        island.setBackground(islandBg);
        island.setElevation(dp(8));
        island.setClipToOutline(true);
        island.setOnClickListener(v -> notchTap());
        island.setOnLongClickListener(v -> {
            if (!hasNotifAccess()) {
                toast("Activa \"Aura\" para controlar tu música");
                safeStart(new Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS));
                return true;
            }
            setIsland(!islandOpen);
            return true;
        });

        // volumen detrás de la muesca: un brillo de color que se llena al deslizar
        GradientDrawable vg = new GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT,
                new int[]{0xAA5CF2B0, 0xAA7AA2FF, 0xAAFF6FA8});
        volFill = new ClipDrawable(vg, Gravity.START, ClipDrawable.HORIZONTAL);
        volFill.setLevel(0);
        volFill.setAlpha(0);
        island.setBackground(new LayerDrawable(new Drawable[]{islandBg, volFill}));

        islandMini = new LinearLayout(this);
        islandMini.setOrientation(LinearLayout.VERTICAL);
        islandMini.setGravity(Gravity.CENTER_HORIZONTAL);

        // [izquierda] (cámara) [derecha]
        notchRow = new LinearLayout(this);
        notchRow.setGravity(Gravity.CENTER_VERTICAL);
        notchRow.setPadding(dp(5), 0, dp(5), 0);
        notchLeft = new LinearLayout(this);
        notchLeft.setGravity(Gravity.CENTER_VERTICAL | Gravity.START);
        notchRight = new LinearLayout(this);
        notchRight.setGravity(Gravity.CENTER_VERTICAL | Gravity.END);
        notchGap = new View(this);
        notchRow.addView(notchLeft, new LinearLayout.LayoutParams(dp(44), -1));
        notchRow.addView(notchGap, new LinearLayout.LayoutParams(dp(40), -1));
        notchRow.addView(notchRight, new LinearLayout.LayoutParams(dp(44), -1));
        notchIdle = notchRow;
        islandMini.addView(notchRow, new LinearLayout.LayoutParams(-2, dp(24)));

        miniArt = artView(7);
        notchLeft.addView(miniArt, new LinearLayout.LayoutParams(dp(22), dp(22)));
        miniTitle = text("Nada sonando", 11.5f, TXT, "sans-serif-medium");
        miniTitle.setSingleLine(true);
        miniTitle.setEllipsize(TextUtils.TruncateAt.MARQUEE);
        miniTitle.setMarqueeRepeatLimit(-1);
        miniTitle.setSelected(true);
        LinearLayout.LayoutParams mtp = new LinearLayout.LayoutParams(0, -2, 1);
        mtp.leftMargin = dp(6);
        notchLeft.addView(miniTitle, mtp);
        notchTime = text("", 11, TXT, "sans-serif-medium");
        notchTime.setSingleLine(true);
        notchLeft.addView(notchTime, lp(-2, -2, 4, 0, 0, 0));

        notchIcons = new LinearLayout(this);
        notchIcons.setGravity(Gravity.CENTER_VERTICAL);
        notchRight.addView(notchIcons);
        notchCount = text("", 10, MUTED, "sans-serif-medium");
        notchCount.setSingleLine(true);
        notchRight.addView(notchCount, lp(-2, -2, 5, 0, 4, 0));
        eq = new EqView(this);
        notchRight.addView(eq, new LinearLayout.LayoutParams(dp(18), dp(14)));

        // segunda línea: aviso que llega o motivación
        notchPeek = new LinearLayout(this);
        notchPeek.setGravity(Gravity.CENTER_VERTICAL);
        notchPeek.setPadding(dp(16), dp(2), dp(18), dp(12));
        peekIcon = new ImageView(this);
        notchPeek.addView(peekIcon, new LinearLayout.LayoutParams(dp(24), dp(24)));
        peekText = text("", 13, TXT, "sans-serif-medium");
        peekText.setMaxLines(2);
        peekText.setEllipsize(TextUtils.TruncateAt.END);
        peekText.setMaxWidth(dp(250));
        peekText.setLineSpacing(0, 1.1f);
        notchPeek.addView(peekText, lp(-2, -2, 10, 0, 0, 0));
        notchPeek.setVisibility(View.GONE);
        islandMini.addView(notchPeek);
        island.addView(islandMini);
        island.setOnTouchListener(this::notchTouch);

        islandFull = new LinearLayout(this);
        islandFull.setOrientation(LinearLayout.VERTICAL);
        islandFull.setPadding(dp(16), dp(16), dp(16), dp(12));
        islandFull.setVisibility(View.GONE);

        LinearLayout top = new LinearLayout(this);
        top.setGravity(Gravity.CENTER_VERTICAL);
        bigArt = artView(16);
        bigArt.setOnClickListener(v -> openPlayerApp());
        top.addView(bigArt, new LinearLayout.LayoutParams(dp(68), dp(68)));
        LinearLayout info = new LinearLayout(this);
        info.setOrientation(LinearLayout.VERTICAL);
        bigTitle = text("Nada sonando", 17, TXT, "sans-serif-medium");
        bigTitle.setSingleLine(true);
        bigTitle.setEllipsize(TextUtils.TruncateAt.MARQUEE);
        bigTitle.setMarqueeRepeatLimit(-1);
        bigTitle.setSelected(true);
        info.addView(bigTitle);
        bigArtist = text("Toca ▶ para seguir con tu música", 14, MUTED, "sans-serif");
        bigArtist.setSingleLine(true);
        bigArtist.setEllipsize(TextUtils.TruncateAt.END);
        info.addView(bigArtist);
        bigSource = text("", 11, FAINT, "sans-serif-medium");
        bigSource.setLetterSpacing(0.08f);
        info.addView(bigSource, lp(-2, -2, 0, 3, 0, 0));
        LinearLayout.LayoutParams ip = new LinearLayout.LayoutParams(0, -2, 1);
        ip.leftMargin = dp(14);
        top.addView(info, ip);
        volOrb = new VolumeOrbView(this);
        LinearLayout.LayoutParams vop = new LinearLayout.LayoutParams(dp(60), dp(60));
        vop.leftMargin = dp(8);
        top.addView(volOrb, vop);
        islandFull.addView(top);

        seek = new SeekLine(this);
        seek.setOnSeek(f -> {
            if (controller == null || controller.getMetadata() == null) return;
            long dur = controller.getMetadata().getLong(MediaMetadata.METADATA_KEY_DURATION);
            if (dur > 0) controller.getTransportControls().seekTo((long) (f * dur));
        });
        LinearLayout.LayoutParams skp = new LinearLayout.LayoutParams(-1, dp(24));
        skp.topMargin = dp(14);
        islandFull.addView(seek, skp);

        LinearLayout times = new LinearLayout(this);
        tCur = text("0:00", 11, FAINT, "sans-serif-medium");
        times.addView(tCur, new LinearLayout.LayoutParams(0, -2, 1));
        tLeft = text("", 11, FAINT, "sans-serif-medium");
        times.addView(tLeft);
        islandFull.addView(times);

        LinearLayout ctr = new LinearLayout(this);
        ctr.setGravity(Gravity.CENTER);
        ImageView prev = ctrlButton(R.drawable.ic_prev, 30);
        btnPlay = ctrlButton(R.drawable.ic_play, 40);
        ImageView next = ctrlButton(R.drawable.ic_next, 30);
        prev.setOnClickListener(v -> mediaAction(0));
        btnPlay.setOnClickListener(v -> mediaAction(1));
        next.setOnClickListener(v -> mediaAction(2));
        ctr.addView(prev, new LinearLayout.LayoutParams(dp(64), dp(56)));
        LinearLayout.LayoutParams pp = new LinearLayout.LayoutParams(dp(72), dp(56));
        pp.leftMargin = dp(18);
        pp.rightMargin = dp(18);
        ctr.addView(btnPlay, pp);
        ctr.addView(next, new LinearLayout.LayoutParams(dp(64), dp(56)));
        islandFull.addView(ctr, lp(-1, -2, 0, 2, 0, 0));

        island.addView(islandFull);
    }

    void buildDrawer() {
        drawer = new FrameLayout(this);
        drawer.setBackgroundColor(drawerBgColor());
        drawer.setVisibility(View.GONE);
        drawer.setClickable(true);

        glowDrawer = new LaunchFxView(this);
        drawer.addView(glowDrawer, new FrameLayout.LayoutParams(-1, -1));

        arcDrawer = new ArcDrawerView(this);
        arcDrawer.setListener(new ArcDrawerView.Listener() {
            @Override
            public void onLaunch(AppInfo a) {
                launch(a, null);
            }

            @Override
            public void onLong(AppInfo a, float x, float y) {
                appMenu(a, arcDrawer);
            }
        });
        drawer.addView(arcDrawer, new FrameLayout.LayoutParams(-1, -1));

        // cajón vertical en cursiva: lista de íconos de línea sobre tu fondo difuminado
        cursiveDrawer = new CursiveDrawerView(this);
        cursiveDrawer.setListener(new CursiveDrawerView.Listener() {
            @Override
            public void onLaunch(AppInfo a, float x, float y) {
                launch(a, null);
            }

            @Override
            public void onLong(AppInfo a, float x, float y) {
                appMenu(a, cursiveDrawer);
            }

            @Override
            public void onSearch() {
                peekListSearch();
            }

            @Override
            public void onClose() {
                closeDrawer(true);
            }
        });
        drawer.addView(cursiveDrawer, new FrameLayout.LayoutParams(-1, -1));

        // tercer cajón: esfera de burbujas o panal de reloj
        orbitDrawer = new OrbitDrawerView(this);
        orbitDrawer.setListener(new OrbitDrawerView.Listener() {
            @Override
            public void onLaunch(AppInfo a, float x, float y) {
                launch(a, null);
            }

            @Override
            public void onLong(AppInfo a, float x, float y) {
                appMenu(a, orbitDrawer);
            }

            @Override
            public void onSettings() {
                closeDrawer(false);
                showSettings();
            }

            @Override
            public void onClose() {
                closeDrawer(true);
            }

            @Override
            public void onModeChanged(int mode) {
            }

            @Override
            public void onSearch() {
                peekListSearch();
            }
        });
        drawer.addView(orbitDrawer, new FrameLayout.LayoutParams(-1, -1));

        drawerContent = new LinearLayout(this);
        drawerContent.setOrientation(LinearLayout.VERTICAL);

        LinearLayout head = new LinearLayout(this);
        drawerHead = head;
        head.setGravity(Gravity.BOTTOM);
        LinearLayout titleCol = new LinearLayout(this);
        titleColRef = titleCol;
        titleCol.setOrientation(LinearLayout.VERTICAL);
        drawerTitle = text("Apps", 32, TXT, "sans-serif-light");
        titleCol.addView(drawerTitle);
        countTv = text("", 12, FAINT, "sans-serif-medium");
        titleCol.addView(countTv);
        searchLink = text("⌕  buscar", 13, MUTED, "sans-serif");
        searchLink.setPadding(0, dp(12), dp(16), dp(8));
        searchLink.setVisibility(View.GONE);
        searchLink.setOnClickListener(v -> showSearch(searchWrap.getVisibility() != View.VISIBLE));
        titleCol.addView(searchLink);
        titleCol.addOnLayoutChangeListener((v, l, t, r, b, ol, ot, or, ob) -> ui.post(this::placeArcTitle));
        head.addView(titleCol, new LinearLayout.LayoutParams(0, -2, 1));
        searchGlyph = text("⌕", 26, MUTED, "sans-serif-light");
        searchGlyph.setGravity(Gravity.CENTER);
        searchGlyph.setPadding(dp(10), dp(4), dp(14), dp(4));
        searchGlyph.setOnClickListener(v -> showSearch(searchWrap.getVisibility() != View.VISIBLE));
        head.addView(searchGlyph, new LinearLayout.LayoutParams(-2, -2));
        // selector [Grupos | A–Z]
        LinearLayout seg = new LinearLayout(this);
        seg.setBackground(GlassDrawable.dark(18, getResources().getDisplayMetrics().density));
        seg.setPadding(dp(3), dp(3), dp(3), dp(3));
        segGroups = text("Grupos", 12.5f, TXT, "sans-serif-medium");
        segAz = text("A–Z", 12.5f, TXT, "sans-serif-medium");
        for (TextView t : new TextView[]{segGroups, segAz}) {
            t.setGravity(Gravity.CENTER);
            t.setPadding(dp(14), dp(7), dp(14), dp(7));
            seg.addView(t);
        }
        segGroups.setOnClickListener(v -> setGroupMode(true));
        segAz.setOnClickListener(v -> setGroupMode(false));
        LinearLayout.LayoutParams segp = new LinearLayout.LayoutParams(-2, -2);
        segp.rightMargin = dp(12);
        segp.bottomMargin = dp(6);
        // sin selector Grupos/A–Z: la lista es siempre alfabética (estilo Niagara)
        drawerContent.addView(head);

        search = new EditText(this);
        search.setHint("Buscar");
        search.setHintTextColor(FAINT);
        search.setTextColor(TXT);
        search.setTextSize(TypedValue.COMPLEX_UNIT_SP, 18);
        search.setTypeface(Typeface.create("sans-serif-light", Typeface.NORMAL));
        search.setSingleLine(true);
        search.setImeOptions(EditorInfo.IME_ACTION_GO);
        search.setBackground(null);
        search.setPadding(0, 0, dp(12), 0);
                search.addTextChangedListener(new TextWatcher() {
            public void beforeTextChanged(CharSequence s, int a, int b, int c) {
            }

            public void onTextChanged(CharSequence s, int a, int b, int c) {
            }

            public void afterTextChanged(Editable s) {
                rebuildRows();
            }
        });
        search.setOnEditorActionListener((v, id, ev) -> {
            for (Object o : rows) {
                if (o instanceof AppInfo) {
                    launch((AppInfo) o, null);
                    return true;
                }
            }
            return true;
        });
        searchWrap = new LinearLayout(this);
        searchWrap.setOrientation(LinearLayout.VERTICAL);
        searchWrap.setVisibility(View.GONE);
        searchWrap.addView(search, new LinearLayout.LayoutParams(-1, dp(44)));
        View sLine = new View(this);
        sLine.setBackgroundColor(Theme.ov(0x33FFFFFF));
        searchWrap.addView(sLine, new LinearLayout.LayoutParams(-1, 1));
        LinearLayout.LayoutParams sp = new LinearLayout.LayoutParams(-1, -2);
        sp.topMargin = dp(6);
        sp.bottomMargin = dp(4);
        sp.rightMargin = dp(44);
        drawerContent.addView(searchWrap, sp);

        FrameLayout listWrap = new FrameLayout(this);
        list = new ListView(this);
        list.setDivider(null);
        list.setSelector(new GradientDrawable());
        list.setVerticalScrollBarEnabled(false);
        list.setOverScrollMode(View.OVER_SCROLL_NEVER);
        list.setClipToPadding(false);
        list.setPadding(0, 0, dp(44), dp(130));
        adapter = new DrawerAdapter();
        list.setAdapter(adapter);
        list.setOnScrollListener(new AbsListView.OnScrollListener() {
            public void onScrollStateChanged(AbsListView v, int st) {
                if (st != SCROLL_STATE_IDLE) stopRowAnim();
                if (st == SCROLL_STATE_TOUCH_SCROLL) hideKeyboard();
            }

            public void onScroll(AbsListView v, int f, int c, int t) {
                updateWheelLabel();
            }
        });
        listWrap.addView(list, new FrameLayout.LayoutParams(-1, -1));
        // Sin animación por fila: con LayoutAnimation, al llegar la lista completa o al desplazarse,
        // Android dejaba filas viejas dibujadas encima de las nuevas (nombres e íconos montados).
        list.setLayoutAnimation(null);
        // mientras cargan las apps: íconos fantasma con brillo
        drawerSkeleton = new LoaderView(this, LoaderView.SKELETON);
        listWrap.addView(drawerSkeleton, new FrameLayout.LayoutParams(-1, -1));

        // rueda para girar: busca girando el dedo
        wheel = new ClickWheelView(this);
        wheel.setListener(new ClickWheelView.Listener() {
            @Override
            public void onStep(int dir) {
                wheelStep(dir);
            }

            @Override
            public void onCenter() {
                list.setSelection(0);
                updateWheelLabel();
            }
        });
        FrameLayout.LayoutParams wp = new FrameLayout.LayoutParams(dp(112), dp(112), Gravity.END | Gravity.BOTTOM);
        wp.rightMargin = dp(10);
        wp.bottomMargin = dp(14);
        listWrap.addView(wheel, wp);
        wheel.setVisibility(View.GONE); // reemplazada por el abecedario en ola

        alpha = new AlphaWaveView(this);
        alpha.setPadding(0, dp(10), 0, dp(96));
        alpha.setListener(new AlphaWaveView.Listener() {
            @Override
            public void onLetter(String l, float frac) {
                scrollToLetter(l, frac);
                hideKeyboard();
                bubble.setText(l);
                if (bubble.getVisibility() != View.VISIBLE) {
                    bubble.setVisibility(View.VISIBLE);
                    bubble.setAlpha(0f);
                    bubble.setScaleX(0.6f);
                    bubble.setScaleY(0.6f);
                    bubble.animate().alpha(1f).scaleX(1f).scaleY(1f).setDuration(160).start();
                }
            }

            @Override
            public void onRelease() {
                bubble.animate().alpha(0f).scaleX(0.7f).scaleY(0.7f).setDuration(200)
                        .withEndAction(() -> bubble.setVisibility(View.GONE)).start();
            }
        });
        listWrap.addView(alpha, new FrameLayout.LayoutParams(dp(34), -1, Gravity.END));

        bubble = text("", 34, 0xFF0A0C11, "sans-serif-medium");
        bubble.setGravity(Gravity.CENTER);
        GradientDrawable bb = new GradientDrawable(GradientDrawable.Orientation.TL_BR, new int[]{MINT, BLUE});
        bb.setShape(GradientDrawable.OVAL);
        bubble.setBackground(bb);
        bubble.setVisibility(View.GONE);
        listWrap.addView(bubble, new FrameLayout.LayoutParams(dp(76), dp(76), Gravity.CENTER));

        drawerContent.addView(listWrap, new LinearLayout.LayoutParams(-1, 0, 1));
        listWrapRef = listWrap;
        drawer.addView(drawerContent, new FrameLayout.LayoutParams(-1, -1));

        groupSheet = new FrameLayout(this);
        groupSheet.setBackgroundColor(0x99000000);
        groupSheet.setVisibility(View.GONE);
        groupSheet.setOnClickListener(v -> closeGroup());
        drawer.addView(groupSheet, new FrameLayout.LayoutParams(-1, -1));
        styleSeg();
        root.addView(drawer, new FrameLayout.LayoutParams(-1, -1));
        applyDrawerStyle();
    }

    void buildFeedPanel() {
        feedPanel = new FrameLayout(this);
        feedPanel.setBackgroundColor(Theme.light ? 0xEFF2F4F8 : 0xEB0A0C11);
        feedPanel.setVisibility(View.GONE);
        feedPanel.setClickable(true);
        feedContent = new LinearLayout(this);
        feedContent.setOrientation(LinearLayout.VERTICAL);
        LinearLayout head = new LinearLayout(this);
        head.setGravity(Gravity.BOTTOM);
        head.addView(text("Redes", 32, TXT, "sans-serif-light"), new LinearLayout.LayoutParams(0, -2, 1));
        TextView clear = text("Limpiar", 13, MUTED, "sans-serif-medium");
        clear.setPadding(dp(12), dp(8), 0, dp(8));
        clear.setOnClickListener(v -> new AlertDialog.Builder(this, Theme.dlg())
                .setMessage("¿Borrar la lista de redes?")
                .setPositiveButton("Borrar", (d, w) -> Hub.clearFeed(this))
                .setNegativeButton("Cancelar", null).show());
        head.addView(clear);
        feedContent.addView(head);
        feedList = new ListView(this);
        feedList.setDivider(null);
        feedList.setSelector(new GradientDrawable());
        feedList.setVerticalScrollBarEnabled(false);
        feedList.setClipToPadding(false);
        feedList.setPadding(0, dp(10), 0, dp(10));
        feedAdapter = new FeedAdapter();
        feedList.setAdapter(feedAdapter);
        feedList.setOnItemClickListener((p, v, pos, id) -> openFeedItem(Hub.feed.get(pos)));
        feedContent.addView(feedList, new LinearLayout.LayoutParams(-1, 0, 1));
        feedPanel.addView(feedContent, new FrameLayout.LayoutParams(-1, -1));
        root.addView(feedPanel, new FrameLayout.LayoutParams(-1, -1));
    }

    // ───────────────────────── apps ─────────────────────────

    void loadApps() {
        final PackageManager pm = getPackageManager();
        final Map<String, Integer> colorCopy = new HashMap<>(colorCache);
        bg.execute(() -> {
            Intent i = new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER);
            List<ResolveInfo> ris = pm.queryIntentActivities(i, 0);
            final List<AppInfo> out = new ArrayList<>();
            final Map<String, Integer> newColors = new HashMap<>();
            for (ResolveInfo ri : ris) {
                if (ri.activityInfo == null) continue;
                if (getPackageName().equals(ri.activityInfo.packageName)) continue;
                AppInfo a = new AppInfo();
                a.pkg = ri.activityInfo.packageName;
                a.cls = ri.activityInfo.name;
                CharSequence l = ri.loadLabel(pm);
                a.label = l == null ? a.pkg : l.toString().trim();
                a.norm = normalize(a.label);
                char ch = a.norm.isEmpty() ? '#' : Character.toUpperCase(a.norm.charAt(0));
                a.section = (ch >= 'A' && ch <= 'Z') ? String.valueOf(ch) : "#";
                if (ri.activityInfo.applicationInfo != null) a.category = ri.activityInfo.applicationInfo.category;
                a.group = groupOf(a);
                Integer col = colorCopy.get(a.key());
                if (col == null) {
                    Bitmap tiny = IconCache.render(a, 24, IconCache.ORIGINAL);
                    col = IconCache.colorOf(tiny);
                    if (tiny != null) tiny.recycle();
                }
                a.color = col;
                newColors.put(a.key(), a.color);
                out.add(a);
            }
            final Collator col = Collator.getInstance(ES);
            col.setStrength(Collator.PRIMARY);
            Collections.sort(out, (x, y) -> {
                int sx = LETTERS.indexOf(x.section), sy = LETTERS.indexOf(y.section);
                if (sx != sy) return sx - sy;
                return col.compare(x.label, y.label);
            });
            ui.post(() -> {
                apps = out;
                byKey.clear();
                for (AppInfo a : out) byKey.put(a.key(), a);
                colorCache.clear();
                colorCache.putAll(newColors);
                countTv.setText(out.size() + (arcOn() ? " apps · desliza o arrastra\nsobre el arco para ir rápido" : " apps"));
                if (drawerSkeleton != null && drawerSkeleton.getVisibility() == View.VISIBLE) {
                    drawerSkeleton.animate().alpha(0f).setDuration(300).withEndAction(() -> drawerSkeleton.setVisibility(View.GONE)).start();
                    if (drawerOpen) listEnter();
                }
                hideSplash();
                if (!prefs.contains("favs")) prefs.edit().putString("favs", TextUtils.join("|", defaultFavs())).apply();
                renderFavs();
                rebuildRows();
                refreshUsage();
                renderNotch(false);
                renderFeedCard();
                aiBar.setLabel("Pregúntale a " + aiName() + "…");
                if (controller != null) bindMedia();
            });
        });
    }

    /** Color principal de un ícono (para las luces al tocarlo). */
    static int iconColor(Drawable d) {
        try {
            Drawable.ConstantState cs = d.getConstantState();
            if (cs == null) return MINT;
            Drawable dd = cs.newDrawable().mutate();
            Bitmap b = Bitmap.createBitmap(16, 16, Bitmap.Config.ARGB_8888);
            Canvas c = new Canvas(b);
            dd.setBounds(0, 0, 16, 16);
            dd.draw(c);
            float bestS = -1;
            float[] best = null, hsv = new float[3];
            long r = 0, g = 0, bl = 0, n = 0;
            for (int y = 0; y < 16; y++) {
                for (int x = 0; x < 16; x++) {
                    int px = b.getPixel(x, y);
                    if (Color.alpha(px) < 160) continue;
                    Color.colorToHSV(px, hsv);
                    if (hsv[1] > 0.35f && hsv[2] > 0.35f && hsv[1] * hsv[2] > bestS) {
                        bestS = hsv[1] * hsv[2];
                        best = hsv.clone();
                    }
                    r += Color.red(px);
                    g += Color.green(px);
                    bl += Color.blue(px);
                    n++;
                }
            }
            if (best == null) {
                if (n == 0) return MINT;
                Color.colorToHSV(Color.rgb((int) (r / n), (int) (g / n), (int) (bl / n)), hsv);
                best = hsv;
            }
            best[1] = Math.min(1f, Math.max(0.55f, best[1]));
            best[2] = Math.max(0.9f, best[2]);
            return Color.HSVToColor(best);
        } catch (Exception e) {
            return MINT;
        }
    }

    static String normalize(String s) {
        if (s == null) return "";
        String n = Normalizer.normalize(s, Normalizer.Form.NFD).replaceAll("\\p{M}", "");
        return n.toLowerCase(Locale.ROOT).trim();
    }

    List<String> defaultFavs() {
        PackageManager pm = getPackageManager();
        List<String> pkgs = new ArrayList<>();
        Intent[] probes = {
                new Intent(Intent.ACTION_DIAL),
                Intent.makeMainSelectorActivity(Intent.ACTION_MAIN, Intent.CATEGORY_APP_MESSAGING),
                new Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA),
                Intent.makeMainSelectorActivity(Intent.ACTION_MAIN, Intent.CATEGORY_APP_GALLERY),
                Intent.makeMainSelectorActivity(Intent.ACTION_MAIN, Intent.CATEGORY_APP_BROWSER),
        };
        for (Intent p : probes) {
            try {
                ResolveInfo r = pm.resolveActivity(p, PackageManager.MATCH_DEFAULT_ONLY);
                if (r != null && r.activityInfo != null) pkgs.add(r.activityInfo.packageName);
            } catch (Exception ignored) {
            }
        }
        pkgs.add(Math.min(2, pkgs.size()), "com.whatsapp");
        String music = MediaListener.musicPackage(this);
        if (music != null) pkgs.add(music);
        pkgs.add("com.instagram.android");
        pkgs.add("com.facebook.katana");
        List<String> keys = new ArrayList<>();
        for (String p : pkgs) {
            for (AppInfo a : apps) {
                if (a.pkg.equals(p) && !keys.contains(a.key())) {
                    keys.add(a.key());
                    break;
                }
            }
            if (keys.size() >= MAX_FAVS) break;
        }
        return keys;
    }

    List<String> favKeys() {
        String s = prefs.getString("favs", "");
        List<String> l = new ArrayList<>();
        if (s == null || s.isEmpty()) return l;
        l.addAll(Arrays.asList(s.split("\\|")));
        return l;
    }

    void saveFavs(List<String> l) {
        prefs.edit().putString("favs", TextUtils.join("|", l)).apply();
        renderFavs();
    }

    void toggleFav(AppInfo a) {
        List<String> l = favKeys();
        if (l.contains(a.key())) {
            l.remove(a.key());
        } else {
            if (l.size() >= MAX_FAVS) {
                toast("Máximo " + MAX_FAVS + " apps en inicio");
                return;
            }
            l.add(a.key());
            toast(a.label + " en inicio");
        }
        saveFavs(l);
    }

    /** Dock: solo 4 apps, las más usadas de la semana, en vidrio. Si faltan, se completan con las fijadas. */
    static final int DOCK_N = 4;

    void renderFavs() {
        if (dock == null) return;
        List<AppInfo> top = new ArrayList<>();
        // modo juego: tus juegos; modo concentración: las apps que elegiste
        if (mode == MODE_GAME) {
            for (AppInfo a : recentApps) if (top.size() < DOCK_N && isGame(a.pkg)) top.add(a);
            for (AppInfo a : apps) {
                if (top.size() >= DOCK_N) break;
                if (isGame(a.pkg) && !top.contains(a)) top.add(a);
            }
        } else if (mode == MODE_FOCUS) {
            for (String k : prefs.getStringSet("focusApps", new java.util.HashSet<>())) {
                AppInfo a = byPkg(k);
                if (a != null && top.size() < DOCK_N) top.add(a);
            }
        }
        for (AppInfo a : recentApps) {
            if (top.size() >= DOCK_N) break;
            boolean dup = false;
            for (AppInfo t : top) if (t.pkg.equals(a.pkg)) dup = true;
            if (!dup) top.add(a);
        }
        for (String k : favKeys()) {
            if (top.size() >= DOCK_N) break;
            AppInfo a = byKey.get(k);
            if (a == null) continue;
            boolean dup = false;
            for (AppInfo t : top) if (t.pkg.equals(a.pkg)) dup = true;
            if (!dup) top.add(a);
        }
        dock.setApps(top, new ArrayList<>());
        // abajo van los widgets estilo Pixel; la fila de apps solo en Juego/Concentración o si la pides en Ajustes
        boolean sk = sketchHome();
        boolean useWidgets = !sk && !panelOn() && widgets != null && prefs.getBoolean("pixelWidgets", true) && mode != MODE_GAME && mode != MODE_FOCUS;
        if (widgets != null) widgets.setVisibility(useWidgets ? View.VISIBLE : View.GONE);
        boolean hideDock = useWidgets || panelOn() || sk && mode != MODE_GAME && mode != MODE_FOCUS;
        dock.setVisibility(hideDock ? View.GONE : top.isEmpty() ? View.INVISIBLE : View.VISIBLE);
    }

    /** Apps más usadas en los últimos 7 días (para el lado derecho del dock). */
    void loadRecent() {
        if (!hasUsageAccess()) return;
        bg.execute(() -> {
            final List<String> top = new ArrayList<>();
            try {
                android.app.usage.UsageStatsManager um = (android.app.usage.UsageStatsManager) getSystemService(Context.USAGE_STATS_SERVICE);
                long now = System.currentTimeMillis();
                final Map<String, android.app.usage.UsageStats> m = um.queryAndAggregateUsageStats(now - 7 * 86_400_000L, now);
                List<String> keys = new ArrayList<>(m.keySet());
                Collections.sort(keys, (x, y) -> Long.compare(m.get(y).getTotalTimeInForeground(), m.get(x).getTotalTimeInForeground()));
                for (String k : keys) {
                    if (k.equals(getPackageName())) continue;
                    top.add(k);
                    if (top.size() >= 12) break;
                }
            } catch (Exception ignored) {
            }
            ui.post(() -> {
                recentApps.clear();
                for (String pk : top) {
                    AppInfo a = byPkg(pk);
                    if (a != null) recentApps.add(a);
                }
                renderFavs();
            });
        });
    }

    LinearLayout appCell(boolean onHome) {
        LinearLayout cell = new LinearLayout(this);
        cell.setOrientation(LinearLayout.VERTICAL);
        cell.setGravity(Gravity.CENTER_HORIZONTAL);
        cell.setPadding(dp(4), dp(7), dp(4), dp(7));
        ImageView iv = new ImageView(this);
        iv.setScaleType(ImageView.ScaleType.FIT_CENTER);
        int isz = dp((onHome ? 54 : 52) * Math.max(0.8f, Math.min(1.2f, IconCache.scale)));
        cell.addView(iv, new LinearLayout.LayoutParams(isz, isz));
        TextView tv = text("", 11.5f, onHome ? TXT : 0xD9F4F6FA, "sans-serif");
        if (!IconCache.labels) tv.setVisibility(View.GONE);
        tv.setSingleLine(true);
        tv.setEllipsize(TextUtils.TruncateAt.END);
        tv.setGravity(Gravity.CENTER);
        if (onHome) tv.setShadowLayer(dp(3), 0, dp(1), 0x99000000);
        cell.addView(tv, lp(-1, -2, 0, 5, 0, 0));
        return cell;
    }

    void bindCell(LinearLayout cell, final AppInfo a) {
        ImageView iv = (ImageView) cell.getChildAt(0);
        TextView tv = (TextView) cell.getChildAt(1);
        if (a == null) {
            cell.setVisibility(View.INVISIBLE);
            cell.setOnClickListener(null);
            cell.setOnLongClickListener(null);
            cell.setOnTouchListener(null);
            return;
        }
        cell.setVisibility(View.VISIBLE);
        IconCache.into(iv, a);
        tv.setText(a.label);
        cell.setOnTouchListener((v, e) -> {
            if (e.getActionMasked() == MotionEvent.ACTION_DOWN) {
                lightBehind(v, a.color, false);
                v.animate().scaleX(0.9f).scaleY(0.9f).setDuration(90).start();
            } else if (e.getActionMasked() == MotionEvent.ACTION_UP || e.getActionMasked() == MotionEvent.ACTION_CANCEL) {
                v.animate().scaleX(1f).scaleY(1f).setDuration(160).setInterpolator(new OvershootInterpolator(2f)).start();
            }
            return false;
        });
        cell.setOnClickListener(v -> launch(a, v));
        cell.setOnLongClickListener(v -> {
            v.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS);
            appMenu(a, v);
            return true;
        });
    }

    /** Luces detrás del ícono que se toca. */
    void lightBehind(View v, int color, boolean big) {
        LaunchFxView layer = drawerOpen ? glowDrawer : glow;
        int[] a = new int[2], b = new int[2];
        v.getLocationOnScreen(a);
        layer.getLocationOnScreen(b);
        float x = a[0] - b[0] + v.getWidth() / 2f;
        float y = a[1] - b[1] + Math.min(v.getHeight(), dp(66)) / 2f;
        layer.burst(x, y, color, big);
    }

    void appMenu(final AppInfo a, View anchor) {
        PopupMenu m = new PopupMenu(this, anchor);
        final boolean isFav = favKeys().contains(a.key());
        m.getMenu().add(0, 1, 0, isFav ? "Quitar de inicio" : "Poner en inicio");
        if (isFav) m.getMenu().add(0, 4, 1, "Mover a la izquierda");
        m.getMenu().add(0, 6, 2, "Cambiar ícono…");
        m.getMenu().add(0, 8, 2, "Estudio de íconos…");
        if (IconCache.hasCustom(a)) m.getMenu().add(0, 7, 2, "Restaurar ícono");
        m.getMenu().add(0, 5, 2, "Usar para audífonos ♪");
        m.getMenu().add(0, 2, 3, "Información de la app");
        if (!kidMode()) m.getMenu().add(0, 3, 4, "Desinstalar");
        m.setOnMenuItemClickListener(item -> {
            switch (item.getItemId()) {
                case 1:
                    toggleFav(a);
                    break;
                case 2:
                    safeStart(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:" + a.pkg)));
                    break;
                case 3:
                    safeStart(new Intent(Intent.ACTION_DELETE, Uri.parse("package:" + a.pkg)));
                    break;
                case 4:
                    List<String> l = favKeys();
                    int i = l.indexOf(a.key());
                    if (i > 0) {
                        Collections.swap(l, i, i - 1);
                        saveFavs(l);
                    }
                    break;
                case 6:
                    pendingIconApp = a;
                    Intent pick = new Intent(Intent.ACTION_GET_CONTENT).setType("image/*").addCategory(Intent.CATEGORY_OPENABLE);
                    try {
                        startActivityForResult(Intent.createChooser(pick, "Elige una imagen para " + a.label), REQ_ICON);
                    } catch (Exception e) {
                        toast("No hay galería disponible");
                    }
                    break;
                case 7:
                    IconCache.removeCustom(a);
                    iconsChanged();
                    break;
                case 8:
                    if (drawerOpen) closeDrawer(true);
                    ui.postDelayed(this::showIconStudio, 250);
                    break;
                case 5:
                    prefs.edit().putString("musicPkg", a.pkg).putBoolean("autoMusic", true).apply();
                    toast("🎧 Se abrirá " + a.label + " al conectar audífonos");
                    renderToggles();
                    break;
            }
            return true;
        });
        m.show();
    }

    // ───────────────────────── abrir apps con efectos ─────────────────────────

    /** Abre una app como si se tocara en (cx, cy) dentro de la vista host (dock, panel). */
    void launchAt(final AppInfo a, final View host, float cx, float cy) {
        if (fx.isRunning()) return;
        int[] hl = new int[2], gl = new int[2];
        host.getLocationOnScreen(hl);
        glow.getLocationOnScreen(gl);
        glow.burst(hl[0] - gl[0] + cx, hl[1] - gl[1] + cy, a.color, true);
        int[] wl = new int[2];
        host.getLocationInWindow(wl);
        launchCore(a, host, wl[0] + cx, wl[1] + cy);
    }

    void launch(final AppInfo a, final View v) {
        if (fx.isRunning()) return;
        if (v != null) lightBehind(v, a.color, true);
        if (v == null) {
            launchCore(a, null, 0, 0);
            return;
        }
        int[] loc = new int[2];
        v.getLocationInWindow(loc);
        launchCore(a, v, loc[0] + v.getWidth() / 2f, loc[1] + Math.min(v.getHeight(), dp(66)) / 2f);
    }

    void launchCore(final AppInfo a, final View v, final float ox, final float oy) {
        final Intent i = new Intent(Intent.ACTION_MAIN)
                .addCategory(Intent.CATEGORY_LAUNCHER)
                .setComponent(new ComponentName(a.pkg, a.cls))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED);
        String mode = prefs.getString("fx", "fuego");
        if (v == null || "zoom".equals(mode)) {
            Bundle opts = v == null ? null
                    : ActivityOptions.makeScaleUpAnimation(root, (int) ox, (int) oy, 0, 0).toBundle();
            startApp(i, opts, a.label);
            if (drawerOpen) ui.postDelayed(() -> closeDrawer(false), 350);
            return;
        }
        final int fxMode = "desintegrar".equals(mode) ? LaunchFxView.DISSOLVE : LaunchFxView.FIRE;
        final Bitmap bm;
        try {
            bm = Bitmap.createBitmap(root.getWidth(), root.getHeight(), Bitmap.Config.ARGB_8888);
        } catch (Throwable t) {
            startApp(i, null, a.label);
            return;
        }
        // 1) deja ver las luces un instante  2) captura la pantalla  3) la quema y abre la app
        ui.postDelayed(() -> PixelCopy.request(getWindow(), bm, result -> {
            if (result != PixelCopy.SUCCESS) {
                startApp(i, null, a.label);
                return;
            }
            scrim.setVisibility(View.INVISIBLE);
            home.setVisibility(View.INVISIBLE);
            pet.setVisibility(View.INVISIBLE);
            glow.setVisibility(View.INVISIBLE);
            drawer.setVisibility(View.INVISIBLE);
            feedPanel.setVisibility(View.INVISIBLE);
            fx.run(bm, fxMode, ox, oy, () -> {
                Bundle opts = ActivityOptions.makeCustomAnimation(this, R.anim.fx_enter, R.anim.fx_stay).toBundle();
                startApp(i, opts, a.label);
                ui.postDelayed(this::restoreAfterFx, 900);
            });
        }, ui), 90);
    }

    void startApp(Intent i, Bundle opts, String label) {
        try {
            startActivity(i, opts);
        } catch (Exception e) {
            toast("No se pudo abrir " + label);
            restoreAfterFx();
        }
    }

    void restoreAfterFx() {
        if (fx.isRunning()) fx.stop();
        scrim.setVisibility(View.VISIBLE);
        home.setVisibility(View.VISIBLE);
        glow.setVisibility(View.VISIBLE);
        if (drawerOpen) closeDrawer(false);
        if (feedOpen) {
            feedOpen = false;
            feedPanel.setVisibility(View.GONE);
        }
        if (drawer.getVisibility() == View.INVISIBLE) drawer.setVisibility(View.GONE);
        if (feedPanel.getVisibility() == View.INVISIBLE) feedPanel.setVisibility(View.GONE);
    }

    void launchPackage(String pkg, View v) {
        for (AppInfo a : apps) {
            if (a.pkg.equals(pkg)) {
                launch(a, v);
                return;
            }
        }
        Intent i = getPackageManager().getLaunchIntentForPackage(pkg);
        if (i != null) safeStart(i);
    }

    String aiPackage() {
        String p = prefs.getString("aiPkg", null);
        if (p != null && byPkg(p) != null) return p;
        for (String[] ai : AI) if (byPkg(ai[0]) != null) return ai[0];
        return null;
    }

    String aiName() {
        String p = aiPackage();
        if (p == null) return "tu IA";
        for (String[] ai : AI) if (ai[0].equals(p)) return ai[1];
        AppInfo a = byPkg(p);
        return a == null ? "tu IA" : a.label;
    }

    AppInfo byPkg(String pkg) {
        for (AppInfo a : apps) if (a.pkg.equals(pkg)) return a;
        return null;
    }

    void openAi() {
        String p = aiPackage();
        if (p == null) {
            toast("No encontré apps de IA instaladas");
            return;
        }
        AppInfo a = byPkg(p);
        Intent i = getPackageManager().getLaunchIntentForPackage(p);
        if (i == null) return;
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        Bundle o = ActivityOptions.makeScaleUpAnimation(aiBar, 0, 0, aiBar.getWidth(), aiBar.getHeight()).toBundle();
        glow.burst(aiBar.getLeft() + dp(30) + home.getPaddingLeft(), home.getTop() + aiBar.getTop() + aiBar.getHeight() / 2f,
                a != null ? a.color : MINT, true);
        startApp(i, o, aiName());
    }

    // ───────────────────────── cajón ─────────────────────────

    static final String[] GROUPS = {"Sugerencias", "IA", "Social", "Música", "Video", "Juegos", "Fotos",
            "Productividad", "Finanzas", "Compras", "Mapas", "Noticias", "Sistema", "Otras"};
    static final int[] GROUP_COLORS = {0xFF5CF2B0, 0xFFD97757, 0xFF25D366, 0xFFFF6FA8, 0xFFFF5A5F, 0xFF9B7BFF,
            0xFFFFC857, 0xFF7AA2FF, 0xFF3DDC97, 0xFFFF9F43, 0xFF4ECDC4, 0xFFB0BEC5, 0xFF8E9AAF, 0xFF8E9AAF};

    static class Group {
        String name;
        int color;
        final List<AppInfo> apps = new ArrayList<>();
    }

    static boolean has(String s, String... words) {
        for (String w : words) if (s.contains(w)) return true;
        return false;
    }

    /** Decide en qué grupo va una app (categoría de Android + nombre + paquete). */
    String groupOf(AppInfo a) {
        for (String[] ai : AI) if (ai[0].equals(a.pkg)) return "IA";
        String n = a.norm + " " + a.pkg.toLowerCase(Locale.ROOT);
        if (has(n, "dmg", "music", "musica", "spotify", "deezer", "soundcloud", "radio", "podcast", "shazam")) return "Música";
        if (Hub.SOCIAL.containsKey(a.pkg) || Hub.MESSENGERS.contains(a.pkg) || Hub.MAIL.contains(a.pkg)
                || has(n, "whatsapp", "telegram", "instagram", "facebook", "tiktok", "twitter", "threads", "discord", "snapchat", "gmail", "outlook", "messages", "mensajes"))
            return "Social";
        if (has(n, "chatgpt", "gemini", "claude", "copilot", "perplexity", "deepseek", "grok")) return "IA";
        if (has(n, "nequi", "daviplata", "bancolombia", "banco", "bank", "davivienda", "bbva", "pay", "wallet", "billetera", "nu ", "nubank", "dale", "lulo"))
            return "Finanzas";
        if (has(n, "rappi", "mercado", "amazon", "temu", "shein", "aliexpress", "falabella", "exito", "didi food", "ifood", "shop", "tienda"))
            return "Compras";
        switch (a.category) {
            case ApplicationInfo.CATEGORY_GAME:
                return "Juegos";
            case ApplicationInfo.CATEGORY_AUDIO:
                return "Música";
            case ApplicationInfo.CATEGORY_VIDEO:
                return "Video";
            case ApplicationInfo.CATEGORY_IMAGE:
                return "Fotos";
            case ApplicationInfo.CATEGORY_SOCIAL:
                return "Social";
            case ApplicationInfo.CATEGORY_NEWS:
                return "Noticias";
            case ApplicationInfo.CATEGORY_MAPS:
                return "Mapas";
            case ApplicationInfo.CATEGORY_PRODUCTIVITY:
                return "Productividad";
        }
        if (has(n, "youtube", "netflix", "prime video", "disney", "max", "video", "tv", "twitch", "vix", "crunchyroll")) return "Video";
        if (has(n, "camara", "camera", "galeria", "gallery", "photo", "foto", "lightroom", "capcut", "picsart", "snapseed")) return "Fotos";
        if (has(n, "maps", "mapas", "waze", "uber", "didi", "indrive", "cabify", "transmi", "moovit")) return "Mapas";
        if (has(n, "docs", "drive", "sheets", "slides", "office", "word", "excel", "notion", "keep", "notas", "notes", "calendar", "calendario", "calculadora", "calculator", "teams", "zoom", "meet", "code"))
            return "Productividad";
        if (has(n, "news", "noticias", "tiempo", "el tiempo", "semana")) return "Noticias";
        if (n.contains("com.android.") || n.contains("com.samsung.") || n.contains("com.sec.")
                || has(n, "ajustes", "settings", "configuracion", "reloj", "clock", "contactos", "contacts", "telefono", "phone", "archivos", "files", "my files", "play store", "galaxy store"))
            return "Sistema";
        return "Otras";
    }

    List<Group> buildGroups() {
        Map<String, Group> m = new HashMap<>();
        for (int i = 0; i < GROUPS.length; i++) {
            Group g = new Group();
            g.name = GROUPS[i];
            g.color = GROUP_COLORS[i];
            m.put(g.name, g);
        }
        // Sugerencias: lo que más usas hoy y en la semana
        Group sug = m.get("Sugerencias");
        List<AppInfo> byTime = new ArrayList<>();
        for (Map.Entry<String, Long> e : todayTime.entrySet()) {
            AppInfo a = byPkg(e.getKey());
            if (a != null && e.getValue() > 0) byTime.add(a);
        }
        Collections.sort(byTime, (x, y) -> Long.compare(val(todayTime, y.pkg), val(todayTime, x.pkg)));
        for (AppInfo a : byTime) if (sug.apps.size() < 8 && !sug.apps.contains(a)) sug.apps.add(a);
        for (AppInfo a : recentApps) if (sug.apps.size() < 8 && !sug.apps.contains(a)) sug.apps.add(a);
        for (AppInfo a : apps) {
            Group g = m.get(a.group);
            if (g == null) g = m.get("Otras");
            g.apps.add(a);
        }
        List<Group> out = new ArrayList<>();
        for (String n : GROUPS) {
            Group g = m.get(n);
            if (!g.apps.isEmpty()) out.add(g);
        }
        return out;
    }

    void rebuildRows() {
        rows.clear();
        sectionPos.clear();
        String q = search == null ? "" : normalize(search.getText().toString());
        if (!q.isEmpty()) {
            List<AppInfo> hits = new ArrayList<>();
            List<AppInfo> contains = new ArrayList<>();
            for (AppInfo a : apps) {
                if (a.norm.startsWith(q) || a.norm.contains(" " + q)) hits.add(a);
                else if (a.norm.contains(q) || normalize(a.group).startsWith(q)) contains.add(a);
            }
            hits.addAll(contains);
            if (hits.isEmpty()) rows.add("Sin resultados");
            else rows.addAll(hits);
        } else if (groupMode) {
            List<Group> gs = buildGroups();
            for (int i = 0; i < gs.size(); i += 2) {
                Group[] pair = {gs.get(i), i + 1 < gs.size() ? gs.get(i + 1) : null};
                sectionPos.put(pair[0].name, rows.size());
                if (pair[1] != null) sectionPos.put(pair[1].name, rows.size());
                rows.add(pair);
            }
        } else {
            // una app por fila; la letra se muestra solo en la primera de cada sección
            for (AppInfo a : apps) {
                if (!sectionPos.containsKey(a.section)) sectionPos.put(a.section, rows.size());
                rows.add(a);
            }
        }
        if (alpha != null) {
            List<String> ls = new ArrayList<>(), have = new ArrayList<>();
            if (q.isEmpty()) {
                for (int i = 0; i < LETTERS.length(); i++) {
                    String l = String.valueOf(LETTERS.charAt(i));
                    if (sectionPos.containsKey(l)) have.add(l);
                }
                if (!have.isEmpty())
                    for (int i = 0; i < LETTERS.length(); i++) ls.add(String.valueOf(LETTERS.charAt(i)));
            }
            alpha.setLetters(ls, have);
            alpha.setVisibility(ls.isEmpty() ? View.INVISIBLE : View.VISIBLE);
        }
        adapter.notifyDataSetChanged();
        updateWheelLabel();
        if (arcDrawer != null) {
            List<AppInfo> l = new ArrayList<>();
            for (Object o : rows) {
                if (o instanceof AppInfo) l.add((AppInfo) o);
                else if (o instanceof AppInfo[]) for (AppInfo a : (AppInfo[]) o) if (a != null) l.add(a);
            }
            if (l.isEmpty() && q.isEmpty()) l.addAll(apps);
            arcDrawer.setApps(l);
            if (q.isEmpty()) {
                if (cursiveDrawer != null) cursiveDrawer.setApps(l);
                if (orbitDrawer != null) orbitDrawer.setApps(l);
            }
        }
    }

    /** Lleva la lista a la letra pedida; si no tiene apps salta a la siguiente, y avanza dentro de la franja según el dedo. */
    void scrollToLetter(String l, float frac) {
        int idx = LETTERS.indexOf(l);
        if (idx < 0) return;
        int at = -1;
        for (int i = idx; i < LETTERS.length(); i++) if (sectionPos.containsKey(String.valueOf(LETTERS.charAt(i)))) { at = i; break; }
        if (at < 0) for (int i = idx; i >= 0; i--) if (sectionPos.containsKey(String.valueOf(LETTERS.charAt(i)))) { at = i; break; }
        if (at < 0) return;
        int start = sectionPos.get(String.valueOf(LETTERS.charAt(at)));
        int end = rows.size();
        for (int i = at + 1; i < LETTERS.length(); i++) {
            Integer pz = sectionPos.get(String.valueOf(LETTERS.charAt(i)));
            if (pz != null) { end = pz; break; }
        }
        int target = start;
        if (at == idx && end - start > 1) target = start + Math.min(end - start - 1, (int) (frac * (end - start)));
        stopRowAnim();
        list.setSelectionFromTop(target, 0);
    }

    /**
     * Corta la entrada en cascada de las filas. Si se desplaza mientras animan, Android sigue dibujando
     * las filas que salen ("fantasmas") encima de las nuevas: nombres montados y íconos cruzados.
     */
    /** Entrada suave de toda la lista de una vez (no fila por fila). */
    void listEnter() {
        if (list == null) return;
        stopRowAnim();
        list.animate().cancel();
        list.setAlpha(0f);
        list.setTranslationY(dp(22));
        list.animate().alpha(1f).translationY(0).setDuration(300).setInterpolator(new DecelerateInterpolator(2f)).start();
    }

    void stopRowAnim() {
        if (list == null) return;
        for (int i = 0; i < list.getChildCount(); i++) {
            View ch = list.getChildAt(i);
            ch.clearAnimation();
            ch.animate().cancel();
            ch.setTranslationX(0);
        }
        list.clearDisappearingChildren();
        list.invalidate();
    }

    void addRows(List<AppInfo> g) {
        for (int i = 0; i < g.size(); i += 4) {
            AppInfo[] r = new AppInfo[4];
            for (int j = 0; j < 4 && i + j < g.size(); j++) r[j] = g.get(i + j);
            rows.add(r);
        }
    }

    void setGroupMode(boolean g) {
        if (groupMode == g) return;
        groupMode = g;
        prefs.edit().putBoolean("groupMode", g).apply();
        styleSeg();
        list.animate().alpha(0f).setDuration(110).withEndAction(() -> {
            rebuildRows();
            list.setSelection(0);
            listEnter();
            list.animate().alpha(1f).setDuration(180).start();
        }).start();
    }

    void styleSeg() {
        if (segGroups == null) return;
        segGroups.setBackground(groupMode ? round(Theme.ov(0x33FFFFFF), 13) : null);
        segAz.setBackground(groupMode ? null : round(Theme.ov(0x33FFFFFF), 13));
        segGroups.setTextColor(groupMode ? TXT : MUTED);
        segAz.setTextColor(groupMode ? MUTED : TXT);
    }

    /** Un clic de la rueda: en A–Z salta de letra; en grupos baja o sube una fila. */
    void wheelStep(int dir) {
        int first = list.getFirstVisiblePosition();
        if (!groupMode && search.getText().length() == 0) {
            int target = -1;
            if (dir > 0) {
                for (int i = 0; i < LETTERS.length(); i++) {
                    Integer pos = sectionPos.get(String.valueOf(LETTERS.charAt(i)));
                    if (pos != null && pos > first) {
                        target = pos;
                        break;
                    }
                }
            } else {
                for (int i = LETTERS.length() - 1; i >= 0; i--) {
                    Integer pos = sectionPos.get(String.valueOf(LETTERS.charAt(i)));
                    if (pos != null && pos < first) {
                        target = pos;
                        break;
                    }
                }
            }
            if (target >= 0) list.setSelection(target);
        } else {
            list.setSelection(Math.max(0, Math.min(rows.size() - 1, first + dir)));
        }
        hideKeyboard();
        updateWheelLabel();
    }

    void updateWheelLabel() {
        if (alpha != null && !rows.isEmpty()) {
            int f = Math.max(0, Math.min(rows.size() - 1, list.getFirstVisiblePosition()));
            Object o = rows.get(f);
            if (o instanceof AppInfo) alpha.setCurrent(((AppInfo) o).section);
        }
        if (wheel == null || rows.isEmpty()) return;
        int first = Math.max(0, Math.min(rows.size() - 1, list.getFirstVisiblePosition()));
        String label = "↕";
        for (int i = first; i >= 0; i--) {
            Object o = rows.get(i);
            if (o instanceof String) {
                label = ((String) o).length() <= 2 ? (String) o : "🔍";
                break;
            }
            if (o instanceof Group[]) {
                label = ((Group[]) o)[0].name.substring(0, 1);
                break;
            }
            if (o instanceof AppInfo[] && search.getText().length() > 0) {
                label = "🔍";
                break;
            }
        }
        wheel.setText(label);
    }

    class DrawerAdapter extends BaseAdapter {
        public int getCount() {
            return rows.size();
        }

        public Object getItem(int p) {
            return rows.get(p);
        }

        public long getItemId(int p) {
            return p;
        }

        public int getViewTypeCount() {
            return 4;
        }

        public int getItemViewType(int p) {
            Object o = rows.get(p);
            return o instanceof String ? 0 : o instanceof Group[] ? 2 : o instanceof AppInfo ? 3 : 1;
        }

        public boolean isEnabled(int p) {
            return false;
        }

        public View getView(int p, View cv, ViewGroup parent) {
            Object o = rows.get(p);
            if (o instanceof String) {
                TextView t = cv instanceof TextView ? (TextView) cv : null;
                if (t == null) {
                    t = text("", 12, FAINT, "sans-serif");
                    t.setLetterSpacing(0.14f);
                    t.setPadding(dp(10), dp(18), 0, dp(2));
                }
                t.setText((String) o);
                return t;
            }
            if (o instanceof AppInfo) {
                LinearLayout row = cv instanceof LinearLayout && "niagara".equals(cv.getTag()) ? (LinearLayout) cv : null;
                if (row == null) row = niagaraRow();
                AppInfo a = (AppInfo) o;
                boolean first = search.getText().length() == 0 && (p == 0 || !(rows.get(p - 1) instanceof AppInfo)
                        || !((AppInfo) rows.get(p - 1)).section.equals(a.section));
                bindNiagara(row, a, first);
                return row;
            }
            if (o instanceof Group[]) {
                LinearLayout row = cv instanceof LinearLayout && "groups".equals(cv.getTag()) ? (LinearLayout) cv : null;
                if (row == null) {
                    row = new LinearLayout(MainActivity.this);
                    row.setTag("groups");
                    row.setPadding(0, dp(6), 0, dp(6));
                    for (int i = 0; i < 2; i++) {
                        LinearLayout.LayoutParams gp = new LinearLayout.LayoutParams(0, -2, 1);
                        if (i == 0) gp.rightMargin = dp(6);
                        else gp.leftMargin = dp(6);
                        row.addView(groupCard(), gp);
                    }
                }
                Group[] g = (Group[]) o;
                for (int i = 0; i < 2; i++) bindGroup((LinearLayout) row.getChildAt(i), g[i]);
                return row;
            }
            LinearLayout row = cv instanceof LinearLayout ? (LinearLayout) cv : null;
            if (row == null) {
                row = new LinearLayout(MainActivity.this);
                for (int i = 0; i < 4; i++)
                    row.addView(appCell(false), new LinearLayout.LayoutParams(0, -2, 1));
            }
            AppInfo[] r = (AppInfo[]) o;
            for (int i = 0; i < 4; i++) bindCell((LinearLayout) row.getChildAt(i), r[i]);
            return row;
        }
    }

    /** Fila estilo Niagara: [letra] [ícono] Nombre grande. */
    LinearLayout niagaraRow() {
        LinearLayout row = new LinearLayout(this);
        row.setTag("niagara");
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(0, dp(9), dp(8), dp(9));
        TextView letter = text("", 13, FAINT, "sans-serif");
        letter.setGravity(Gravity.CENTER);
        row.addView(letter, new LinearLayout.LayoutParams(dp(30), -2));
        ImageView iv = new ImageView(this);
        iv.setScaleType(ImageView.ScaleType.FIT_CENTER);
        LinearLayout.LayoutParams ip = new LinearLayout.LayoutParams(dp(38), dp(38));
        ip.leftMargin = dp(4);
        ip.rightMargin = dp(16);
        row.addView(iv, ip);
        TextView name = text("", 18, TXT, "sans-serif-light");
        name.setSingleLine(true);
        name.setEllipsize(TextUtils.TruncateAt.END);
        row.addView(name, new LinearLayout.LayoutParams(0, -2, 1));
        return row;
    }

    void bindNiagara(LinearLayout row, final AppInfo a, boolean first) {
        TextView letter = (TextView) row.getChildAt(0);
        ImageView iv = (ImageView) row.getChildAt(1);
        TextView name = (TextView) row.getChildAt(2);
        // una fila reciclada no debe arrastrar animaciones ni desplazamientos de su uso anterior
        row.animate().cancel();
        row.setTranslationX(0);
        name.setTextColor(TXT);
        letter.setText(first ? a.section : "");
        IconCache.into(iv, a);
        name.setText(a.label);
        row.setOnTouchListener((v, e) -> {
            int act = e.getActionMasked();
            if (act == MotionEvent.ACTION_DOWN) {
                v.animate().translationX(dp(8)).setDuration(110).start();
                name.setTextColor(Theme.light ? 0xFF000000 : 0xFFFFFFFF);
            } else if (act == MotionEvent.ACTION_UP || act == MotionEvent.ACTION_CANCEL) {
                v.animate().translationX(0).setDuration(220).setInterpolator(new OvershootInterpolator(2f)).start();
                name.setTextColor(TXT);
            }
            return false;
        });
        row.setOnClickListener(v -> {
            lightBehind(iv, a.color, false);
            launch(a, iv);
        });
        row.setOnLongClickListener(v -> {
            v.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS);
            appMenu(a, v);
            return true;
        });
    }

    /** Tarjeta de grupo estilo "biblioteca": 3 íconos grandes + un mini racimo 2×2. */
    LinearLayout groupCard() {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(12), dp(12), dp(12), dp(10));
        card.setBackground(GlassDrawable.dark(26, getResources().getDisplayMetrics().density));
        for (int r = 0; r < 2; r++) {
            LinearLayout row = new LinearLayout(this);
            for (int c = 0; c < 2; c++) {
                FrameLayout cell = new FrameLayout(this);
                ImageView big = new ImageView(this);
                cell.addView(big, new FrameLayout.LayoutParams(-1, -1));
                GridLayoutMini mini = new GridLayoutMini();
                cell.addView(mini.root, new FrameLayout.LayoutParams(-1, -1));
                cell.setTag(mini);
                LinearLayout.LayoutParams cp = new LinearLayout.LayoutParams(0, dp(58), 1);
                cp.setMargins(dp(5), dp(5), dp(5), dp(5));
                row.addView(cell, cp);
            }
            card.addView(row);
        }
        TextView name = text("", 12.5f, TXT, "sans-serif-medium");
        name.setGravity(Gravity.CENTER);
        name.setSingleLine(true);
        card.addView(name, lp(-1, -2, 0, 4, 0, 0));
        return card;
    }

    /** Racimo de 4 iconitos dentro de una celda. */
    class GridLayoutMini {
        final LinearLayout root = new LinearLayout(MainActivity.this);
        final ImageView[] iv = new ImageView[4];

        GridLayoutMini() {
            root.setOrientation(LinearLayout.VERTICAL);
            root.setPadding(dp(6), dp(6), dp(6), dp(6));
            for (int r = 0; r < 2; r++) {
                LinearLayout row = new LinearLayout(MainActivity.this);
                for (int c = 0; c < 2; c++) {
                    ImageView i = new ImageView(MainActivity.this);
                    iv[r * 2 + c] = i;
                    LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, -1, 1);
                    p.setMargins(dp(2), dp(2), dp(2), dp(2));
                    row.addView(i, p);
                }
                root.addView(row, new LinearLayout.LayoutParams(-1, 0, 1));
            }
            root.setBackground(round(Theme.ov(0x1FFFFFFF), 16));
        }
    }

    void bindGroup(LinearLayout card, final Group g) {
        if (g == null) {
            card.setVisibility(View.INVISIBLE);
            return;
        }
        card.setVisibility(View.VISIBLE);
        if (card.getBackground() instanceof GlassDrawable)
            ((GlassDrawable) card.getBackground()).setColors((blend(g.color, 0xFF1A1F2B, 0.78f) & 0x00FFFFFF) | 0x8C000000, 0x590D1018);
        TextView name = (TextView) card.getChildAt(2);
        name.setText(g.name + "  ·  " + g.apps.size());
        name.setTextColor(blend(g.color, TXT, 0.35f));
        int n = g.apps.size();
        boolean cluster = n > 4;
        for (int k = 0; k < 4; k++) {
            LinearLayout row = (LinearLayout) card.getChildAt(k / 2);
            FrameLayout cell = (FrameLayout) row.getChildAt(k % 2);
            ImageView big = (ImageView) cell.getChildAt(0);
            GridLayoutMini mini = (GridLayoutMini) cell.getTag();
            boolean isCluster = cluster && k == 3;
            mini.root.setVisibility(isCluster ? View.VISIBLE : View.GONE);
            big.setVisibility(isCluster ? View.GONE : View.VISIBLE);
            cell.setOnTouchListener(null);
            if (isCluster) {
                for (int j = 0; j < 4; j++) {
                    AppInfo a = 3 + j < n ? g.apps.get(3 + j) : null;
                    IconCache.into(mini.iv[j], a);
                }
                cell.setOnClickListener(v -> openGroup(g, card));
                cell.setOnLongClickListener(null);
            } else if (k < n) {
                final AppInfo a = g.apps.get(k);
                IconCache.into(big, a);
                cell.setOnTouchListener((v, e) -> {
                    if (e.getActionMasked() == MotionEvent.ACTION_DOWN) {
                        lightBehind(v, a.color, false);
                        v.animate().scaleX(0.88f).scaleY(0.88f).setDuration(90).start();
                    } else if (e.getActionMasked() == MotionEvent.ACTION_UP || e.getActionMasked() == MotionEvent.ACTION_CANCEL) {
                        v.animate().scaleX(1f).scaleY(1f).setDuration(160).setInterpolator(new OvershootInterpolator(2f)).start();
                    }
                    return false;
                });
                cell.setOnClickListener(v -> launch(a, v));
                cell.setOnLongClickListener(v -> {
                    v.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS);
                    appMenu(a, v);
                    return true;
                });
            } else {
                IconCache.into(big, null);
                cell.setOnClickListener(null);
                cell.setOnLongClickListener(null);
            }
        }
        card.setOnClickListener(v -> openGroup(g, v));
    }

    /** Hoja del grupo con todas sus apps. */
    void openGroup(Group g) {
        openGroup(g, null);
    }

    /** La ventana del grupo nace desde la tarjeta que tocaste. */
    void openGroup(Group g, View from) {
        groupFrom = from;
        groupSheet.removeAllViews();
        LinearLayout sheet = new LinearLayout(this);
        sheet.setOrientation(LinearLayout.VERTICAL);
        sheet.setClickable(true);
        sheet.setPadding(dp(16), dp(18), dp(16), dp(14));
        GlassDrawable bgd = new GlassDrawable(32, (blend(g.color, 0xFF0B0E14, 0.8f) & 0x00FFFFFF) | 0xF0000000, 0xF20B0E14,
                getResources().getDisplayMetrics().density);
        sheet.setBackground(bgd);
        sheet.setElevation(dp(12));
        TextView t = text(g.name, 22, TXT, "sans-serif-light");
        sheet.addView(t, lp(-2, -2, 8, 0, 0, 8));
        ScrollView sv = new ScrollView(this);
        sv.setVerticalScrollBarEnabled(false);
        LinearLayout grid = new LinearLayout(this);
        grid.setOrientation(LinearLayout.VERTICAL);
        for (int i = 0; i < g.apps.size(); i += 4) {
            LinearLayout row = new LinearLayout(this);
            for (int j = 0; j < 4; j++) {
                LinearLayout cell = appCell(false);
                bindCell(cell, i + j < g.apps.size() ? g.apps.get(i + j) : null);
                row.addView(cell, new LinearLayout.LayoutParams(0, -2, 1));
            }
            grid.addView(row);
        }
        sv.addView(grid);
        sheet.addView(sv, new LinearLayout.LayoutParams(-1, -2));
        int maxH = (int) (root.getHeight() * 0.62f);
        FrameLayout.LayoutParams sp = new FrameLayout.LayoutParams(-1, -2, Gravity.CENTER);
        sp.setMargins(dp(18), 0, dp(18), 0);
        groupSheet.addView(sheet, sp);
        sv.getLayoutParams().height = Math.min(maxH, dp(96) * ((g.apps.size() + 3) / 4));
        groupSheet.setVisibility(View.VISIBLE);
        groupSheet.setAlpha(0f);
        groupSheet.animate().alpha(1f).setDuration(220).start();
        sheet.setAlpha(0f);
        sheet.post(() -> {
            aimPivot(sheet, groupFrom);
            sheet.setScaleX(0.2f);
            sheet.setScaleY(0.2f);
            sheet.animate().alpha(1f).scaleX(1f).scaleY(1f).setDuration(460)
                    .setInterpolator(new OvershootInterpolator(1.05f)).start();
            for (int i = 0; i < grid.getChildCount(); i++) {
                View row = grid.getChildAt(i);
                row.setAlpha(0f);
                row.setTranslationY(dp(18));
                row.animate().alpha(1f).translationY(0).setStartDelay(160 + 55L * i).setDuration(340).start();
            }
        });
        if (Build.VERSION.SDK_INT >= 31)
            drawerContent.setRenderEffect(RenderEffect.createBlurEffect(dp(10), dp(10), Shader.TileMode.CLAMP));
        hideKeyboard();
    }

    /** Pivote de la ventana = centro de la vista de origen (para que nazca / vuelva ahí). */
    void aimPivot(View sheet, View from) {
        if (from == null || !from.isAttachedToWindow()) {
            sheet.setPivotX(sheet.getWidth() / 2f);
            sheet.setPivotY(sheet.getHeight() / 2f);
            return;
        }
        int[] a = new int[2], b = new int[2];
        from.getLocationInWindow(a);
        sheet.getLocationInWindow(b);
        sheet.setPivotX(a[0] - b[0] + from.getWidth() / 2f);
        sheet.setPivotY(a[1] - b[1] + from.getHeight() / 2f);
    }

    void closeGroup() {
        if (groupSheet == null || groupSheet.getVisibility() != View.VISIBLE) return;
        if (Build.VERSION.SDK_INT >= 31) drawerContent.setRenderEffect(null);
        if (groupSheet.getChildCount() > 0) {
            View sheet = groupSheet.getChildAt(0);
            sheet.animate().cancel();
            aimPivot(sheet, groupFrom);
            sheet.animate().scaleX(0.2f).scaleY(0.2f).alpha(0f).setDuration(260)
                    .setInterpolator(new DecelerateInterpolator(1.6f)).start();
        }
        groupSheet.animate().alpha(0f).setDuration(260).withEndAction(() -> {
            groupSheet.setVisibility(View.GONE);
            groupSheet.removeAllViews();
        }).start();
    }

    static boolean atTop(ListView l) {
        if (l.getChildCount() == 0) return true;
        return l.getFirstVisiblePosition() == 0 && l.getChildAt(0).getTop() >= l.getPaddingTop() - 2;
    }

    void openDrawer() {
        if (drawerOpen) return;
        drawerOpen = true;
        if (styled != null) styled.setCovered(true); // tapado por el cajón y difuminado: no hace falta animarlo
        pet.bringToFront();
        syncPet();
        setIsland(false);
        list.setSelection(0);
        if (arcOn() && arcDrawer != null) arcDrawer.reset();
        int dm = drawerMode();
        if (drawerListPeek) endListPeek();
        drawer.setVisibility(View.VISIBLE);
        drawer.setAlpha(0f);
        drawer.animate().alpha(1f).setDuration(dm >= 2 ? 300 : 240).start();
        if (dm >= 2) {
            // cajones nuevos: tu fondo se difumina detrás y la vista hace su propia entrada
            if (dm == 2) {
                cursiveDrawer.setBattery(battNow, battCharging);
                cursiveDrawer.play();
            } else orbitDrawer.play();
            home.animate().scaleX(0.9f).scaleY(0.9f).alpha(0.55f).setDuration(380)
                    .setInterpolator(new DecelerateInterpolator(2f)).start();
            windowBlur(true);
        } else {
            drawerContent.setTranslationY(dp(90));
            drawerContent.animate().translationY(0).setDuration(420).setInterpolator(new DecelerateInterpolator(2.4f)).start();
            listEnter();
            startFloating();
            home.animate().scaleX(0.93f).scaleY(0.93f).alpha(0.35f).setDuration(320).start();
        }
        if (Build.VERSION.SDK_INT >= 31) {
            float br = dm >= 2 ? dp(34) : prefs.getBoolean("glassDrawer", glassAll()) ? dp(prefs.getInt("glassLvl", 0) == 0 ? 22 : 30) : dp(16);
            home.setRenderEffect(RenderEffect.createBlurEffect(br, br, Shader.TileMode.CLAMP));
        }
    }

    /** Búsqueda minimalista: oculta hasta tocar ⌕; al cerrarla se limpia el filtro. */
    void showSearch(boolean on) {
        if (searchWrap == null) return;
        searchWrap.setVisibility(on ? View.VISIBLE : View.GONE);
        searchGlyph.setTextColor(on ? TXT : MUTED);
        if (on) {
            search.requestFocus();
            InputMethodManager imm = (InputMethodManager) getSystemService(INPUT_METHOD_SERVICE);
            if (imm != null) imm.showSoftInput(search, 0);
        } else {
            if (search.getText().length() > 0) search.setText("");
            search.clearFocus();
            hideKeyboard();
        }
    }

    void closeDrawer(boolean animate) {
        if (!drawerOpen) return;
        drawerOpen = false;
        if (styled != null) styled.setCovered(false);
        stopFloating();
        ui.postDelayed(this::syncPet, animate ? 260 : 0);
        if (groupSheet.getVisibility() == View.VISIBLE) {
            groupSheet.setVisibility(View.GONE);
            groupSheet.removeAllViews();
            if (Build.VERSION.SDK_INT >= 31) drawerContent.setRenderEffect(null);
        }
        hideKeyboard();
        showSearch(false);
        windowBlur(false);
        if (Build.VERSION.SDK_INT >= 31) home.setRenderEffect(null);
        if (animate) {
            drawer.animate().alpha(0f).setDuration(220).withEndAction(() -> {
                if (!drawerOpen) {
                    drawer.setVisibility(View.GONE);
                    if (drawerListPeek) endListPeek();
                    if (cursiveDrawer != null) cursiveDrawer.trim();
                    if (orbitDrawer != null) orbitDrawer.trim();
                }
            }).start();
            drawerContent.animate().translationY(dp(70)).setDuration(260).start();
            home.animate().scaleX(1f).scaleY(1f).alpha(1f).setDuration(320)
                    .setInterpolator(new DecelerateInterpolator(2f)).start();
        } else {
            drawer.setVisibility(View.GONE);
            if (drawerListPeek) endListPeek();
            home.animate().cancel();
            home.setScaleX(1f);
            home.setScaleY(1f);
            home.setAlpha(1f);
        }
    }

    /** Los íconos del cajón flotan suavecito mientras está abierto. */
    void startFloating() {
        if (floatAnim != null) floatAnim.cancel();
        floatAnim = ValueAnimator.ofFloat(0f, 1f);
        floatAnim.setDuration(60_000);
        floatAnim.setRepeatCount(ValueAnimator.INFINITE);
        floatAnim.setInterpolator(null);
        final float amp = dp(1.8f);
        floatAnim.addUpdateListener(a -> {
            if (!drawerOpen) return;
            float tt = (float) a.getAnimatedValue() * 60f * 1.7f;
            int first = list.getFirstVisiblePosition();
            for (int i = 0; i < list.getChildCount(); i++) {
                View row = list.getChildAt(i);
                if (!(row instanceof LinearLayout)) continue;
                LinearLayout rl = (LinearLayout) row;
                for (int j = 0; j < rl.getChildCount(); j++) {
                    View cell = rl.getChildAt(j);
                    float off = (first + i) * 1.3f + j * 0.9f;
                    float y = (float) Math.sin(tt + off) * amp;
                    if ("groups".equals(row.getTag())) cell.setTranslationY(y * 0.6f);
                    else if (cell instanceof LinearLayout && ((LinearLayout) cell).getChildCount() > 0)
                        ((LinearLayout) cell).getChildAt(0).setTranslationY(y);
                }
            }
        });
        floatAnim.start();
    }

    void stopFloating() {
        if (floatAnim != null) floatAnim.cancel();
        floatAnim = null;
    }

    void hideKeyboard() {
        InputMethodManager im = (InputMethodManager) getSystemService(INPUT_METHOD_SERVICE);
        if (im != null) im.hideSoftInputFromWindow(search.getWindowToken(), 0);
    }

    void expandNotifications() {
        try {
            Object sb = getSystemService("statusbar");
            Class.forName("android.app.StatusBarManager").getMethod("expandNotificationsPanel").invoke(sb);
        } catch (Exception ignored) {
        }
    }

    // ───────────────────────── redes en un solo sitio ─────────────────────────

    void renderFeedCard() {
        if (feedBox == null) return;
        feedBox.removeAllViews();
        if (!hasNotifAccess()) {
            feedBox.addView(text("Para ver tus redes aquí (\"Mario te escribió…\", \"María comentó tu foto…\"), dale a Aura acceso a notificaciones.",
                    13, MUTED, "sans-serif"), lp(-1, -2, 0, 6, 0, 10));
            TextView b = button("Permitir acceso");
            b.setOnClickListener(v -> safeStart(new Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)));
            feedBox.addView(b, new LinearLayout.LayoutParams(-2, -2));
            return;
        }
        if (Hub.feed.isEmpty()) {
            feedBox.addView(text("Cuando alguien te escriba, te mande un correo o comente algo, aparece aquí en una sola lista.",
                    13, MUTED, "sans-serif"), lp(-1, -2, 0, 6, 0, 2));
            return;
        }
        for (int i = 0; i < Math.min(4, Hub.feed.size()); i++) {
            final Hub.FeedItem f = Hub.feed.get(i);
            LinearLayout row = feedRow(f, true);
            row.setOnClickListener(v -> openFeedItem(f));
            feedBox.addView(row);
        }
    }

    LinearLayout feedRow(Hub.FeedItem f, boolean compact) {
        LinearLayout row = new LinearLayout(this);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(0, dp(compact ? 7 : 11), 0, dp(compact ? 7 : 11));
        ImageView iv = new ImageView(this);
        AppInfo a = byPkg(f.pkg);
        if (a != null) IconCache.into(iv, a);
        int s = compact ? 28 : 40;
        LinearLayout.LayoutParams ip = new LinearLayout.LayoutParams(dp(s), dp(s));
        ip.gravity = Gravity.TOP;
        row.addView(iv, ip);
        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        TextView t = text(f.sentence, compact ? 13.5f : 15, TXT, "sans-serif");
        t.setMaxLines(compact ? 2 : 4);
        t.setEllipsize(TextUtils.TruncateAt.END);
        col.addView(t);
        col.addView(text(f.app + " · " + ago(f.time), 11.5f, FAINT, "sans-serif-medium"), lp(-2, -2, 0, 2, 0, 0));
        LinearLayout.LayoutParams cp = new LinearLayout.LayoutParams(0, -2, 1);
        cp.leftMargin = dp(12);
        row.addView(col, cp);
        return row;
    }

    class FeedAdapter extends BaseAdapter {
        public int getCount() {
            return Hub.feed.size();
        }

        public Object getItem(int p) {
            return Hub.feed.get(p);
        }

        public long getItemId(int p) {
            return p;
        }

        public View getView(int p, View cv, ViewGroup parent) {
            return feedRow(Hub.feed.get(p), false);
        }
    }

    void openFeed() {
        if (feedOpen) return;
        haloSeenAt = System.currentTimeMillis();
        feedOpen = true;
        pet.bringToFront();
        setIsland(false);
        feedAdapter.notifyDataSetChanged();
        feedPanel.setVisibility(View.VISIBLE);
        feedPanel.setAlpha(0f);
        feedContent.setTranslationY(dp(80));
        feedPanel.animate().alpha(1f).setDuration(240).start();
        feedContent.animate().translationY(0).setDuration(400).setInterpolator(new DecelerateInterpolator(2.4f)).start();
    }

    void closeFeed() {
        if (!feedOpen) return;
        feedOpen = false;
        feedPanel.animate().alpha(0f).setDuration(220).withEndAction(() -> {
            if (!feedOpen) feedPanel.setVisibility(View.GONE);
        }).start();
        feedContent.animate().translationY(dp(60)).setDuration(240).start();
    }

    void openFeedItem(Hub.FeedItem f) {
        try {
            if (f.intent != null) {
                f.intent.send();
                return;
            }
        } catch (PendingIntent.CanceledException ignored) {
        }
        Intent i = getPackageManager().getLaunchIntentForPackage(f.pkg);
        if (i != null) safeStart(i);
    }

    static String ago(long t) {
        long d = System.currentTimeMillis() - t;
        if (d < 60_000) return "ahora";
        if (d < 3_600_000) return "hace " + d / 60_000 + " min";
        if (d < 86_400_000) return "hace " + d / 3_600_000 + " h";
        if (d < 2 * 86_400_000L) return "ayer";
        return new SimpleDateFormat("d MMM", ES).format(new Date(t));
    }

    // ───────────────────────── interruptores ─────────────────────────

    TextView toggle(String label) {
        TextView t = text(label, 12, MUTED, "sans-serif-medium");
        t.setGravity(Gravity.CENTER);
        t.setSingleLine(true);
        t.setEllipsize(TextUtils.TruncateAt.END);
        t.setPadding(dp(6), 0, dp(6), 0);
        return t;
    }

    void styleToggle(TextView t, boolean on, int color) {
        GradientDrawable g = new GradientDrawable();
        g.setCornerRadius(dp(19));
        if (on) {
            g.setColor((color & 0x00FFFFFF) | 0x38000000);
            g.setStroke(dp(1.2f), (color & 0x00FFFFFF) | 0xB3000000);
            t.setTextColor(TXT);
        } else {
            g.setColor(Theme.light ? 0x14000000 : 0x330E1118);
            g.setStroke(dp(1), Theme.ov(0x1FFFFFFF));
            t.setTextColor(MUTED);
        }
        t.setBackground(g);
    }

    void renderToggles() {
        if (tDnd == null) return;
        tDnd.setOn(Hub.dnd, RED);
        tMusic.setOn(prefs.getBoolean("autoMusic", true), MINT);
        tPet.setOn(AuriCare.happiness() < 40, 0xFFFFC857);
    }

    void toggleDnd() {
        MediaListener s = MediaListener.instance;
        if (s == null) {
            toast("Primero activa el acceso a notificaciones de Aura");
            safeStart(new Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS));
            return;
        }
        final boolean want = !Hub.dnd;
        boolean ok = s.setDnd(want);
        tDnd.performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK);
        if (want && !Settings.canDrawOverlays(this) && prefs.getBoolean("edge", true)) {
            toast("Para la luz roja del borde, permite \"Mostrar sobre otras apps\"");
        }
        ui.postDelayed(() -> {
            NotificationManager nm = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
            int f = nm.getCurrentInterruptionFilter();
            boolean isOn = f > NotificationManager.INTERRUPTION_FILTER_ALL;
            if (!ok || isOn != want) {
                Hub.dnd = isOn;
                renderToggles();
                toast("Dale a Aura permiso de \"No molestar\"");
                safeStart(new Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS));
            }
        }, 900);
        renderToggles();
    }

    void toggleMusic() {
        boolean on = !prefs.getBoolean("autoMusic", true);
        prefs.edit().putBoolean("autoMusic", on).apply();
        if (on) {
            String p = MediaListener.musicPackage(this);
            AppInfo a = p == null ? null : byPkg(p);
            toast(a == null ? "Elige tu app de música (mantén presionado)" : "🎧 Abriré " + a.label + " al conectar audífonos");
            if (!Settings.canDrawOverlays(this)) askOverlay();
        }
        renderToggles();
    }

    void pickMusicApp() {
        final List<AppInfo> l = new ArrayList<>(apps);
        String[] names = new String[l.size()];
        for (int i = 0; i < l.size(); i++) names[i] = l.get(i).label;
        new AlertDialog.Builder(this, Theme.dlg())
                .setTitle("App de música al conectar audífonos")
                .setItems(names, (d, w) -> {
                    prefs.edit().putString("musicPkg", l.get(w).pkg).putBoolean("autoMusic", true).apply();
                    toast("🎧 " + l.get(w).label);
                    renderToggles();
                }).show();
    }

    void askOverlay() {
        try {
            startActivity(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:" + getPackageName())));
        } catch (Exception e) {
            safeStart(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION));
        }
    }

    // ───────────────────────── mascota ─────────────────────────

    void watchNetwork() {
        cm = (ConnectivityManager) getSystemService(Context.CONNECTIVITY_SERVICE);
        try {
            NetworkCapabilities c = cm.getNetworkCapabilities(cm.getActiveNetwork());
            online = c != null && c.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED);
            wifiOn = online && c.hasTransport(NetworkCapabilities.TRANSPORT_WIFI);
            wifiLinked = c != null && c.hasTransport(NetworkCapabilities.TRANSPORT_WIFI);
            netCb = new ConnectivityManager.NetworkCallback() {
                @Override
                public void onCapabilitiesChanged(Network n, NetworkCapabilities caps) {
                    boolean v = caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED);
                    boolean wl = caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI);
                    boolean w = v && wl;
                    ui.post(() -> {
                        setOnline(v);
                        setWifi(w);
                        if (wl != wifiLinked) {
                            wifiLinked = wl;
                            refreshStyled();
                        }
                    });
                }

                @Override
                public void onLost(Network n) {
                    ui.post(() -> {
                        setOnline(false);
                        setWifi(false);
                        if (wifiLinked) {
                            wifiLinked = false;
                            refreshStyled();
                        }
                    });
                }
            };
            cm.registerDefaultNetworkCallback(netCb);
        } catch (Exception ignored) {
        }
    }

    final Runnable goOffline = () -> {
        online = false;
        updatePet();
    };

    void setOnline(boolean v) {
        if (v) {
            ui.removeCallbacks(goOffline);
            boolean was = !online;
            online = true;
            updatePet();
            if (was) say("¡Volvió el internet! 😌", 2500);
        } else if (online) {
            ui.removeCallbacks(goOffline);
            ui.postDelayed(goOffline, 2500);
        }
    }

    /** Wi‑Fi conectado: Auri salta y suelta confeti. */
    void setWifi(boolean w) {
        boolean was = wifiOn;
        wifiOn = w;
        if (w && !was) {
            pet.jump();
            say(rnd.nextBoolean() ? "📶 Wi‑Fi conectado: a descargar sin miedo" : "📶 ¡Wi‑Fi! Anotado: datos a salvo", 3200);
        } else if (!w && was) {
            pet.notice();
            say("📵 Se fue el Wi‑Fi: ahora gastas datos", 3000);
        }
    }

    /** De vez en cuando Auri se aburre. */
    void lazyMoment() {
        long now = System.currentTimeMillis();
        if (!resumed || drawerOpen || page != 0 || now - lastYawn < 4 * 60_000L) return;
        if (pet.getMood() != PetView.NORMAL || pet.isDancing() || pet.isPanic()) return;
        if (rnd.nextInt(3) != 0) return;
        lastYawn = now;
        pet.yawn();
        String[] l = {"Tengo pereza… 😪", "Qué pereza todo 🥱", "Cinco minuticos más… 😴", "Hoy no camino mucho 🐢"};
        say(l[rnd.nextInt(l.length)], 3200);
    }

    void recommendMusic() {
        final String mp = MediaListener.musicPackage(this);
        AppInfo a = mp == null ? null : byPkg(mp);
        String name = a == null ? "DMG Sound" : a.label;
        say("🎧 ¿Ponemos " + name + "? Toca aquí", 6000, () -> openMusicApp());
        lastDmgHint = System.currentTimeMillis();
    }

    void openMusicApp() {
        String mp = MediaListener.musicPackage(this);
        if (mp == null) {
            toast("Elige tu app de música (mantén presionado \"Audífonos ♪\")");
            pickMusicApp();
            return;
        }
        AppInfo a = byPkg(mp);
        if (a != null) launchAt(a, island, island.getWidth() / 2f, island.getHeight() / 2f);
        else launchPackage(mp, null);
    }

    void musicStarted(String pkg) {
        String mp = MediaListener.musicPackage(this);
        if (mp != null && !mp.equals(pkg) && System.currentTimeMillis() - lastDmgHint > 30 * 60_000L) {
            AppInfo a = byPkg(mp);
            lastDmgHint = System.currentTimeMillis();
            say("Eso sonaría mejor en " + (a == null ? "DMG Sound" : a.label) + " 😏", 5000, this::openMusicApp);
        } else if (rnd.nextInt(2) == 0) {
            say(rnd.nextBoolean() ? "¡Temazo! 💃" : "♪ A bailar ♪", 2200);
        }
    }

    void updatePet() {
        if (pet == null) return;
        long now = System.currentTimeMillis();
        int hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY);
        int m;
        if (!online) m = PetView.STRESSED;
        else if (Hub.happyUntil > now) m = PetView.HAPPY;
        else if (hour >= 1 && hour < 6 && now > wakeUntil) m = PetView.SLEEP;
        else m = PetView.NORMAL;
        int old = pet.getMood();
        if (m == old) return;
        pet.setMood(m);
        if (m == PetView.STRESSED) say("Sin internet… 😰", 4000);
        else if (m == PetView.HAPPY) say("¡" + (Hub.happyName == null ? "Alguien especial" : Hub.happyName) + " te escribió! 💚", 6000);
    }

    void greetOnReturn() {
        if (pet.getMood() == PetView.SLEEP || pet.getMood() == PetView.STRESSED) return;
        String msg = null;
        if (Hub.lastPkg != null && Hub.lastDur > 15 * 60_000L) {
            AppInfo a = byPkg(Hub.lastPkg);
            if (a != null) msg = "Estuviste " + fmtDur(Hub.lastDur) + " en " + a.label + " 👀";
            Hub.lastDur = 0;
        }
        if (msg == null) msg = timeGreeting();
        final String m = msg;
        ui.postDelayed(() -> {
            pet.greet();
            say(m, 3200);
        }, 450);
        if (!isPlaying() && !pet.isPanic() && System.currentTimeMillis() - lastDmgHint > 20 * 60_000L)
            ui.postDelayed(this::recommendMusic, 4200);
    }

    String timeGreeting() {
        int h = Calendar.getInstance().get(Calendar.HOUR_OF_DAY);
        String name = panelName().isEmpty() ? prefs.getString("name", "") : panelName();
        String n = name == null || name.trim().isEmpty() ? "" : ", " + name.trim();
        if (h < 12) return "¡Buenos días" + n + "! ☀️";
        if (h < 19) return "¡Buenas tardes" + n + "! 👋";
        return "¡Buenas noches" + n + "! 🌙";
    }

    String randomHello() {
        if (pet.getMood() == PetView.STRESSED) return "No hay internet… 😥";
        if (pet.getMood() == PetView.HAPPY) return "💚💚💚";
        String[] s = {"¡Hola! 👋", "¡Hola, hola! ✨", "¡Qué más! 😄", "Aquí estoy 🙂", "¡Hey! 👀", "Hola de nuevo 💫"};
        int h = Calendar.getInstance().get(Calendar.HOUR_OF_DAY);
        if (h >= 1 && h < 6) return "¿Todavía despierto? 😴";
        return s[rnd.nextInt(s.length)];
    }

    void say(String s, long ms) {
        say(s, ms, null);
    }

    void say(String s, long ms, Runnable action) {
        if (pet != null && petOn()) pet.say(s, ms, action);
    }

    // ───────────────────────── muesca ─────────────────────────

    void notchTap() {
        island.performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK);
        pulseIsland();
        if (peekUntil > 0 && peekItem != null) {
            Hub.FeedItem f = peekItem;
            peekUntil = 0;
            renderNotch(true);
            openFeedItem(f);
            return;
        }
        if (islandOpen) {
            setIsland(false);
            return;
        }
        if (controller != null && isPlaying()) {
            setIsland(true);
            return;
        }
        // un toque: tu música · dos toques: una motivación
        long now = SystemClock.uptimeMillis();
        if (now - lastNotchTap < 320) {
            ui.removeCallbacks(notchSingle);
            lastNotchTap = 0;
            showMotivation(null);
            return;
        }
        lastNotchTap = now;
        if (motivUntil > System.currentTimeMillis()) {
            motivUntil = 0;
            renderNotch(true);
        }
        ui.postDelayed(notchSingle, 300);
    }

    /** Rebote suave al tocar la muesca. */
    void pulseIsland() {
        island.animate().cancel();
        island.setScaleX(1.06f);
        island.setScaleY(1.06f);
        island.animate().scaleX(1f).scaleY(1f).setDuration(380).setInterpolator(new OvershootInterpolator(3f)).start();
    }

    /** Deslizar a los lados sobre la muesca = volumen. Deslizar hacia abajo = abrir el reproductor. */
    boolean notchTouch(View v, MotionEvent e) {
        if (islandOpen) return false;
        AudioManager am = (AudioManager) getSystemService(AUDIO_SERVICE);
        switch (e.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                volDownX = e.getRawX();
                volDownY = e.getRawY();
                volDragging = false;
                volIgnore = false;
                if (am != null) {
                    volStart = am.getStreamVolume(AudioManager.STREAM_MUSIC);
                    volMax = Math.max(1, am.getStreamMaxVolume(AudioManager.STREAM_MUSIC));
                }
                return false;
            case MotionEvent.ACTION_MOVE: {
                if (volIgnore) return true;
                float dx = e.getRawX() - volDownX, dy = e.getRawY() - volDownY;
                if (!volDragging && Math.abs(dx) > dp(12) && Math.abs(dx) > Math.abs(dy)) {
                    volDragging = true;
                    v.cancelLongPress();
                    v.setPressed(false);
                    showVolFill(true);
                }
                if (!volDragging && dy > dp(26) && dy > Math.abs(dx) * 1.3f) {
                    v.cancelLongPress();
                    v.setPressed(false);
                    volIgnore = true;
                    if (!hasNotifAccess()) {
                        toast("Activa \"Aura\" para controlar tu música");
                        safeStart(new Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS));
                    } else setIsland(true);
                    return true;
                }
                if (volDragging && am != null) {
                    int target = Math.max(0, Math.min(volMax, volStart + Math.round(dx / dp(12))));
                    if (target != am.getStreamVolume(AudioManager.STREAM_MUSIC)) {
                        try {
                            am.setStreamVolume(AudioManager.STREAM_MUSIC, target, 0);
                        } catch (Exception ignored) {
                        }
                        v.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK);
                    }
                    int pct = Math.round(100f * target / volMax);
                    volFill.setLevel(Math.max(1, pct * 100));
                    notchIcons.setVisibility(View.GONE);
                    eq.setVisibility(View.GONE);
                    notchCount.setVisibility(View.VISIBLE);
                    notchCount.setText((pct == 0 ? "🔇 " : "🔊 ") + pct + "%");
                    notchCount.setTextColor(TXT);
                    return true;
                }
                return false;
            }
            case MotionEvent.ACTION_UP:
            case MotionEvent.ACTION_CANCEL:
                if (volIgnore) {
                    volIgnore = false;
                    return true;
                }
                if (volDragging) {
                    volDragging = false;
                    ui.postDelayed(() -> {
                        showVolFill(false);
                        renderNotch(true);
                    }, 900);
                    return true;
                }
                return false;
        }
        return false;
    }

    void showVolFill(boolean on) {
        if (volFade != null) volFade.cancel();
        volFade = ValueAnimator.ofInt(volFill.getAlpha(), on ? 255 : 0);
        volFade.setDuration(on ? 160 : 420);
        volFade.addUpdateListener(a -> volFill.setAlpha((int) a.getAnimatedValue()));
        volFade.start();
        if (on) {
            AudioManager am = (AudioManager) getSystemService(AUDIO_SERVICE);
            if (am != null) volFill.setLevel(Math.max(1, 10000 * am.getStreamVolume(AudioManager.STREAM_MUSIC) / volMax));
        }
    }

    static final String[] MOTIVATIONS = {
            "Hoy es un buen día para empezar algo ✦",
            "Un paso a la vez también es avanzar 🌱",
            "Respira. Lo estás haciendo bien 💫",
            "Lo pequeño de hoy es lo grande de mañana ✨",
            "Tu energía se nota. Sigue así ⚡",
            "Haz una cosa bien hecha y ya ganaste 🎯",
            "Descansar también es productivo 🌙",
            "Menos scroll, más vida 📵",
            "Tómate un vaso de agua 💧",
            "Eres más capaz de lo que crees 💪",
            "La constancia le gana al talento 🔥",
            "Hoy toca brillar ☀️",
            "Haz que hoy cuente ⭐",
            "Una canción y a darle 🎧",
            "Lo difícil se vuelve fácil con práctica 🧩",
            "No compitas, mejora 📈",
            "Sonríe, el universo está de tu lado 🌌",
            "Pon tu música favorita y arranca 🎶",
            "Tu yo del futuro te lo va a agradecer 🙌",
            "Termina lo que empezaste ✅"};

    /** Muestra una motivación en la muesca (null = una al azar, según la hora). */
    void showMotivation(String text) {
        if (!prefs.getBoolean("motiv", true) && text == null) return;
        if (peekUntil > System.currentTimeMillis() || islandOpen || volDragging) return;
        String m = text;
        if (m == null) {
            int h = Calendar.getInstance().get(Calendar.HOUR_OF_DAY);
            String name = panelName().isEmpty() ? prefs.getString("name", "") : panelName();
            if (rnd.nextInt(5) == 0 && name != null && !name.trim().isEmpty())
                m = name.trim() + ", " + (h < 12 ? "hoy vas con todo ☀️" : h < 19 ? "vas muy bien 💫" : "mereces descansar 🌙");
            else if (h >= 23 || h < 5) m = "Ya es tarde… a dormir rico 🌙";
            else m = MOTIVATIONS[rnd.nextInt(MOTIVATIONS.length)];
        }
        motivText = m;
        motivUntil = System.currentTimeMillis() + 5200;
        lastMotiv = System.currentTimeMillis();
        renderNotch(true);
        pulseIsland();
    }

    /** Elige qué muestra la muesca: aviso nuevo, motivación, música o hora + avisos. */
    void renderNotch(boolean animate) {
        updateHalo();
        if (notchRow == null || islandOpen || volDragging) return;
        long now = System.currentTimeMillis();
        boolean peek = peekUntil > now && peekItem != null;
        boolean motiv = !peek && motivUntil > now && motivText != null;
        boolean media = controller != null && isPlaying();
        if (animate && island.getParent() != null) {
            AutoTransition t = new AutoTransition();
            t.setDuration(420);
            t.setInterpolator(new OvershootInterpolator(0.9f));
            TransitionManager.beginDelayedTransition(root, t);
        }
        int sideW = dp(media ? 84 : 44);
        if (notchLeft.getLayoutParams().width != sideW) {
            notchLeft.getLayoutParams().width = sideW;
            notchRight.getLayoutParams().width = sideW;
            notchRow.requestLayout();
        }
        miniArt.setVisibility(media ? View.VISIBLE : View.GONE);
        miniTitle.setVisibility(media ? View.VISIBLE : View.GONE);
        notchTime.setVisibility(media ? View.GONE : View.VISIBLE);
        eq.setVisibility(media ? View.VISIBLE : View.GONE);
        notchPeek.setVisibility(peek || motiv ? View.VISIBLE : View.GONE);
        if (peek) {
            AppInfo a = byPkg(peekItem.pkg);
            peekIcon.setVisibility(View.VISIBLE);
            IconCache.into(peekIcon, a);
            peekText.setText(peekItem.sentence);
        } else if (motiv) {
            peekIcon.setVisibility(View.GONE);
            peekText.setText(motivText);
        }
        notchIcons.removeAllViews();
        notchIcons.setVisibility(View.VISIBLE);
        notchCount.setVisibility(View.VISIBLE);
        if (media) {
            notchIcons.setVisibility(View.GONE);
            notchCount.setVisibility(View.GONE);
            return;
        }
        List<String> seen = new ArrayList<>();
        int unread = 0;
        long since = now - 6 * 3_600_000L;
        for (Hub.FeedItem f : Hub.feed) {
            if (f.time < since) break;
            unread++;
            if (seen.contains(f.pkg) || seen.size() >= 2) continue;
            AppInfo a = byPkg(f.pkg);
            if (a == null) continue;
            seen.add(f.pkg);
            ImageView iv = new ImageView(this);
            IconCache.into(iv, a);
            LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(dp(18), dp(18));
            p.leftMargin = notchIcons.getChildCount() == 0 ? 0 : -dp(5);
            notchIcons.addView(iv, p);
        }
        if (unread > 0) {
            notchCount.setText(unread > 99 ? "99+" : String.valueOf(unread));
            notchCount.setTextColor(MUTED);
        } else {
            notchCount.setText(battNow + "%" + (battCharging ? " ⚡" : ""));
            notchCount.setTextColor(battNow <= 15 && !battCharging ? 0xFFFF5A6A : battCharging ? MINT : MUTED);
        }
    }

    /** Si llegó algo nuevo: asoma en la muesca y Auri se da cuenta. */
    void checkNewFeed() {
        if (Hub.feed.isEmpty()) return;
        Hub.FeedItem f = Hub.feed.get(0);
        if (f.time <= lastFeedSeen) {
            renderNotch(false);
            return;
        }
        lastFeedSeen = f.time;
        peekItem = f;
        peekUntil = System.currentTimeMillis() + 4200;
        motivUntil = 0;
        renderNotch(true);
        pulseIsland();
        if (pet.getMood() != PetView.SLEEP) pet.notice();
        auriAnnounce(f);
        if (resumed && prefs.getBoolean("celestial", true) && celestial != null && !celestial.isPlaying()) {
            AppInfo a = byPkg(f.pkg);
            int[] il = new int[2], rl = new int[2];
            island.getLocationInWindow(il);
            root.getLocationInWindow(rl);
            celestial.play(a != null ? a.color : 0xFFB9A4FF, il[0] - rl[0] + island.getWidth() / 2f, il[1] - rl[1] + island.getHeight() / 2f);
        }
    }

    // ───────────────────────── reloj, batería, red, almacenamiento ─────────────────────────

    void refreshClock() {
        Date now = new Date();
        boolean h24 = DateFormat.is24HourFormat(this);
        clock.setText(new SimpleDateFormat(h24 ? "HH'\n'mm" : "hh'\n'mm", ES).format(now));
        if (notchTime != null) notchTime.setText(new SimpleDateFormat(h24 ? "HH:mm" : "h:mm", ES).format(now));
        String d = new SimpleDateFormat("EEEE, d 'de' MMMM", ES).format(now);
        dateTv.setText(d.substring(0, 1).toUpperCase(ES) + d.substring(1));
        styleClock();
        refreshPanel();
        if (widgets != null) {
            String wd = new SimpleDateFormat("EEE d MMM", ES).format(now).replace(".", "");
            widgets.setDate(wd.substring(0, 1).toUpperCase(ES) + wd.substring(1));
            String al = null;
            try {
                android.app.AlarmManager am = (android.app.AlarmManager) getSystemService(ALARM_SERVICE);
                android.app.AlarmManager.AlarmClockInfo ai = am.getNextAlarmClock();
                if (ai != null && ai.getTriggerTime() - now.getTime() < 7 * 86_400_000L) {
                    Date at = new Date(ai.getTriggerTime());
                    boolean same = new SimpleDateFormat("yyyyMMdd", ES).format(at).equals(new SimpleDateFormat("yyyyMMdd", ES).format(now));
                    String hh = new SimpleDateFormat(h24 ? "HH:mm" : "h:mm a", ES).format(at);
                    al = same ? "Alarma " + hh : new SimpleDateFormat("EEE", ES).format(at).replace(".", "") + " " + hh;
                }
            } catch (Exception ignored) {
            }
            widgets.setAlarm(al);
        }
    }

    // ───────────────────────── modos contextuales ─────────────────────────

    static final int MODE_NORMAL = 0, MODE_MUSIC = 1, MODE_GAME = 2, MODE_FOCUS = 3;
    int mode = MODE_NORMAL;
    TextView modeChip, musicChip;
    android.media.AudioDeviceCallback audioCb;
    android.app.WallpaperManager.OnColorsChangedListener wpListener;
    boolean headphones;
    int dndBefore = -1;

    static String modeName(int m) {
        return m == MODE_MUSIC ? "Música" : m == MODE_GAME ? "Juego" : m == MODE_FOCUS ? "Concentración" : "Normal";
    }

    int modeAccent() {
        return mode == MODE_GAME ? 0xFF4DA3FF : mode == MODE_MUSIC ? 0xFFC08BFF : 0xFFDCE2EC;
    }

    void initModes() {
        AudioManager am = (AudioManager) getSystemService(AUDIO_SERVICE);
        headphones = headphonesNow(am);
        audioCb = new android.media.AudioDeviceCallback() {
            @Override
            public void onAudioDevicesAdded(android.media.AudioDeviceInfo[] d) {
                onAudioChanged();
            }

            @Override
            public void onAudioDevicesRemoved(android.media.AudioDeviceInfo[] d) {
                onAudioChanged();
            }
        };
        try {
            am.registerAudioDeviceCallback(audioCb, ui);
        } catch (Exception ignored) {
        }
        try {
            wpListener = new android.app.WallpaperManager.OnColorsChangedListener() {
                @Override
                public void onColorsChanged(android.app.WallpaperColors colors, int which) {
                    if ((which & android.app.WallpaperManager.FLAG_SYSTEM) != 0) applyWallpaperTint();
                }
            };
            android.app.WallpaperManager.getInstance(this).addOnColorsChangedListener(wpListener, ui);
        } catch (Exception ignored) {
        }
        mode = computeMode();
        applyMode(false);
        updateAudioName();
        fetchWeather(false);
    }

    boolean headphonesNow(AudioManager am) {
        try {
            for (android.media.AudioDeviceInfo d : am.getDevices(AudioManager.GET_DEVICES_OUTPUTS))
                if (MediaListener.isHeadphone(d.getType())) return true;
        } catch (Exception ignored) {
        }
        return false;
    }

    void onAudioChanged() {
        updateAudioName();
        boolean h = headphonesNow((AudioManager) getSystemService(AUDIO_SERVICE));
        if (h == headphones) return;
        headphones = h;
        if (computeMode() != mode) applyMode(true);
    }

    int computeMode() {
        if (prefs.getBoolean("modeFocus", false)) return MODE_FOCUS;
        if (prefs.getBoolean("modeGame", false)) return MODE_GAME;
        if (prefs.getBoolean("modeMusicAuto", true) && headphones) return MODE_MUSIC;
        return MODE_NORMAL;
    }

    /** Aplica el modo: acento, qué se ve en el inicio, apps del dock y la mascota. */
    void applyMode(boolean announce) {
        int old = mode;
        mode = computeMode();
        int acc = modeAccent();
        if (page1 != null && announce) {
            AutoTransition t = new AutoTransition();
            t.setDuration(320);
            TransitionManager.beginDelayedTransition(page1, t);
        }
        if (gauges != null) gauges.setAccent(acc);
        if (circles != null) circles.setVisibility(mode == MODE_FOCUS ? View.GONE : View.VISIBLE);
        if (dock != null) dock.setAccent(mode == MODE_GAME || mode == MODE_MUSIC ? acc : 0);
        if (aiBar != null) aiBar.setAccent(mode == MODE_NORMAL || mode == MODE_FOCUS ? 0xFF7AA2FF : acc);
        if (pet != null) pet.setGameMode(mode == MODE_GAME);
        if (modeChip != null) {
            modeChip.setVisibility(mode == MODE_NORMAL ? View.GONE : View.VISIBLE);
            modeChip.setText("● " + modeName(mode).toUpperCase(ES));
            modeChip.setTextColor(mode == MODE_FOCUS ? TXT : acc);
            modeChip.setBackground(round((acc & 0x00FFFFFF) | 0x1F000000, 12));
        }
        updateMusicChip();
        if (clock != null) applyWallpaperTint();
        // juego: No molestar solo si el usuario lo pidió y Android dio el permiso
        if (old != mode) {
            NotificationManager nm = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
            if (mode == MODE_GAME && prefs.getBoolean("gameDnd", false) && nm.isNotificationPolicyAccessGranted()) {
                dndBefore = nm.getCurrentInterruptionFilter();
                nm.setInterruptionFilter(NotificationManager.INTERRUPTION_FILTER_PRIORITY);
            } else if (old == MODE_GAME && dndBefore > 0 && nm.isNotificationPolicyAccessGranted()) {
                nm.setInterruptionFilter(dndBefore);
                dndBefore = -1;
            }
        }
        renderFavs();
        if (fx != null) syncPet();
        if (announce && old != mode && pet != null) {
            if (mode == MODE_MUSIC) note("🎧 Modo música", 1800);
            else if (mode == MODE_GAME) note("🎮 Modo juego activado", 1800);
            else if (mode == MODE_FOCUS) toast("Modo concentración");
            else note("De vuelta a lo normal ✨", 1600);
        }
    }

    void updateMusicChip() {
        if (musicChip == null) return;
        boolean wid = widgets != null && widgets.getVisibility() == View.VISIBLE;
        boolean show = mode == MODE_MUSIC && !wid && !sketchHome() && !panelOn();
        String t = null;
        if (controller != null && controller.getMetadata() != null)
            t = controller.getMetadata().getString(MediaMetadata.METADATA_KEY_TITLE);
        if (t == null || t.isEmpty()) {
            String p = MediaListener.musicPackage(this);
            AppInfo a = p == null ? null : byPkg(p);
            t = a == null ? "Abrir música" : "Abrir " + a.label;
        }
        musicChip.setText((isPlaying() ? "♪  " : "🎧  ") + t);
        if (widgets != null) widgets.setHint(mode == MODE_MUSIC && controller == null ? "🎧  " + t : null);
        int vis = show ? View.VISIBLE : View.GONE;
        if (musicChip.getVisibility() != vis) {
            musicChip.setVisibility(vis);
            if (show) {
                musicChip.setAlpha(0f);
                musicChip.setTranslationY(dp(10));
                musicChip.animate().alpha(1f).translationY(0).setDuration(320).setInterpolator(new DecelerateInterpolator(2f)).start();
            }
        }
    }

    boolean isGame(String pkg) {
        try {
            ApplicationInfo ai = getPackageManager().getApplicationInfo(pkg, 0);
            return ai.category == ApplicationInfo.CATEGORY_GAME || (ai.flags & ApplicationInfo.FLAG_IS_GAME) != 0;
        } catch (Exception e) {
            return false;
        }
    }

    void showModes() {
        final String[] items = {
                (prefs.getBoolean("modeMusicAuto", true) ? "✓ " : "  ") + "🎧 Música automática al conectar audífonos",
                (prefs.getBoolean("modeGame", false) ? "✓ " : "  ") + "🎮 Modo juego (acento azul, tus juegos en el dock)",
                (prefs.getBoolean("gameDnd", false) ? "✓ " : "  ") + "🔕 En modo juego, activar No molestar",
                (prefs.getBoolean("modeFocus", false) ? "✓ " : "  ") + "◯ Modo concentración (inicio limpio)",
                "📌 Elegir apps de concentración",
        };
        new AlertDialog.Builder(this, Theme.dlg())
                .setTitle("Modos · ahora: " + modeName(mode))
                .setItems(items, (d, w) -> {
                    SharedPreferences.Editor e = prefs.edit();
                    if (w == 0) e.putBoolean("modeMusicAuto", !prefs.getBoolean("modeMusicAuto", true));
                    else if (w == 1) {
                        boolean on = !prefs.getBoolean("modeGame", false);
                        e.putBoolean("modeGame", on);
                        if (on) e.putBoolean("modeFocus", false);
                    } else if (w == 2) {
                        boolean on = !prefs.getBoolean("gameDnd", false);
                        e.putBoolean("gameDnd", on);
                        NotificationManager nm = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
                        if (on && !nm.isNotificationPolicyAccessGranted()) {
                            toast("Dale a Aura permiso de \"No molestar\"");
                            safeStart(new Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS));
                        }
                    } else if (w == 3) {
                        boolean on = !prefs.getBoolean("modeFocus", false);
                        e.putBoolean("modeFocus", on);
                        if (on) e.putBoolean("modeGame", false);
                        e.apply();
                        if (on && prefs.getStringSet("focusApps", new java.util.HashSet<>()).isEmpty()) {
                            applyMode(true);
                            pickFocusApps();
                            return;
                        }
                    } else {
                        e.apply();
                        pickFocusApps();
                        return;
                    }
                    e.apply();
                    applyMode(true);
                }).show();
    }

    void pickFocusApps() {
        final List<AppInfo> l = new ArrayList<>(apps);
        final java.util.Set<String> sel = new java.util.HashSet<>(prefs.getStringSet("focusApps", new java.util.HashSet<>()));
        String[] names = new String[l.size()];
        boolean[] chk = new boolean[l.size()];
        for (int i = 0; i < l.size(); i++) {
            names[i] = l.get(i).label;
            chk[i] = sel.contains(l.get(i).pkg);
        }
        new AlertDialog.Builder(this, Theme.dlg())
                .setTitle("Apps de concentración (hasta 4)")
                .setMultiChoiceItems(names, chk, (d, w, on) -> {
                    if (on) sel.add(l.get(w).pkg);
                    else sel.remove(l.get(w).pkg);
                })
                .setPositiveButton("Listo", (d, w) -> {
                    prefs.edit().putStringSet("focusApps", sel).apply();
                    if (sel.size() > DOCK_N) toast("En el dock caben " + DOCK_N + "; se muestran las primeras");
                    renderFavs();
                })
                .setNegativeButton("Cancelar", null).show();
    }

    // ───────────────────────── voz → IA ─────────────────────────

    android.speech.SpeechRecognizer sr;

    /** Toca el micrófono: Aura escucha, transcribe y le pasa tu pregunta a la IA elegida. */
    void startVoice() {
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.RECORD_AUDIO}, REQ_VOICE);
            return;
        }
        if (!android.speech.SpeechRecognizer.isRecognitionAvailable(this)) {
            systemVoice();
            return;
        }
        try {
            if (sr == null) {
                sr = android.speech.SpeechRecognizer.createSpeechRecognizer(this);
                sr.setRecognitionListener(voiceListener);
            }
            Intent i = new Intent(android.speech.RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
            i.putExtra(android.speech.RecognizerIntent.EXTRA_LANGUAGE_MODEL, android.speech.RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
            i.putExtra(android.speech.RecognizerIntent.EXTRA_LANGUAGE, "es-CO");
            i.putExtra(android.speech.RecognizerIntent.EXTRA_PARTIAL_RESULTS, true);
            i.putExtra(android.speech.RecognizerIntent.EXTRA_CALLING_PACKAGE, getPackageName());
            aiBar.setState(AiBarView.LISTENING);
            if (pet != null) pet.setListening(true);
            sr.startListening(i);
        } catch (Exception e) {
            endVoice();
            systemVoice();
        }
    }

    /** Asistente de voz del sistema (lo que hacía el micrófono antes). */
    void systemVoice() {
        Intent v = new Intent(Intent.ACTION_VOICE_COMMAND);
        v.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        try {
            startActivity(v);
        } catch (Exception e) {
            safeStart(new Intent(Intent.ACTION_ASSIST));
        }
    }

    void endVoice() {
        if (sr != null) {
            try {
                sr.cancel();
            } catch (Exception ignored) {
            }
        }
        if (aiBar != null) aiBar.setState(AiBarView.IDLE);
        if (pet != null) {
            pet.setListening(false);
            pet.setThinking(false);
        }
    }

    final android.speech.RecognitionListener voiceListener = new android.speech.RecognitionListener() {
        @Override
        public void onReadyForSpeech(Bundle b) {
        }

        @Override
        public void onBeginningOfSpeech() {
        }

        @Override
        public void onRmsChanged(float db) {
            aiBar.setLevel((db + 2f) / 12f);
        }

        @Override
        public void onBufferReceived(byte[] buf) {
        }

        @Override
        public void onEndOfSpeech() {
            aiBar.setState(AiBarView.PROCESSING);
            if (pet != null) pet.setThinking(true);
        }

        @Override
        public void onError(int err) {
            boolean quiet = err == android.speech.SpeechRecognizer.ERROR_NO_MATCH || err == android.speech.SpeechRecognizer.ERROR_SPEECH_TIMEOUT;
            endVoice();
            if (quiet) note("No te escuché bien 🙉 Toca el micrófono otra vez", 2200);
            else if (err == android.speech.SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS) systemVoice();
            else if (err != android.speech.SpeechRecognizer.ERROR_CLIENT) toast("La voz no está disponible ahora");
        }

        @Override
        public void onResults(Bundle b) {
            java.util.ArrayList<String> r = b == null ? null : b.getStringArrayList(android.speech.SpeechRecognizer.RESULTS_RECOGNITION);
            String q = r == null || r.isEmpty() ? "" : r.get(0).trim();
            if (q.isEmpty()) {
                endVoice();
                note("No te entendí 🤔", 1800);
                return;
            }
            aiBar.setTranscript(q);
            aiBar.setState(AiBarView.RESPONDING);
            if (pet != null) {
                pet.setThinking(false);
                pet.greet();
            }
            ui.postDelayed(() -> sendToAi(q), 850);
            ui.postDelayed(() -> {
                if (aiBar.getState() == AiBarView.RESPONDING) aiBar.setState(AiBarView.IDLE);
            }, 2600);
        }

        @Override
        public void onPartialResults(Bundle b) {
            java.util.ArrayList<String> r = b == null ? null : b.getStringArrayList(android.speech.SpeechRecognizer.RESULTS_RECOGNITION);
            if (r != null && !r.isEmpty()) aiBar.setTranscript(r.get(0));
        }

        @Override
        public void onEvent(int t, Bundle b) {
        }
    };

    /** Entrega la pregunta a Claude/ChatGPT por "compartir texto"; si la app no lo acepta, la copia y la abre. */
    void sendToAi(String q) {
        String p = aiPackage();
        if (p == null) {
            toast("No encontré apps de IA instaladas");
            return;
        }
        Intent s = new Intent(Intent.ACTION_SEND);
        s.setType("text/plain");
        s.putExtra(Intent.EXTRA_TEXT, q);
        s.setPackage(p);
        s.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        if (s.resolveActivity(getPackageManager()) != null) {
            try {
                startActivity(s);
                return;
            } catch (Exception ignored) {
            }
        }
        try {
            android.content.ClipboardManager cb = (android.content.ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
            cb.setPrimaryClip(android.content.ClipData.newPlainText("Pregunta", q));
            toast("Copié tu pregunta: pégala en " + aiName());
        } catch (Exception ignored) {
        }
        openAi();
    }

    // ───────────────────────── Auri curiosa (gratis, sin internet) ─────────────────────────

    /** Un dato curioso, un chiste o un consejo: tocar el globo trae otro. */
    void tellCuriosity() {
        if (AuriCare.sleeping) AuriCare.sleep(this, false);
        String t = Curiosities.next();
        pet.greet();
        say(t, Curiosities.readMs(t), this::tellCuriosity);
    }

    /** Auri te cuenta el aviso que acaba de llegar; si parece urgente, lo grita. Todo local, sin API. */
    void auriAnnounce(final Hub.FeedItem f) {
        if (!prefs.getBoolean("petNotif", true) || !resumed || drawerOpen || feedOpen || settingsSheet != null) return;
        if (mode == MODE_FOCUS || pet.isDancing() || pet.isPanic()) return;
        boolean urgent = Hub.urgent(this, f);
        if (!urgent && (Hub.dnd || mode == MODE_GAME || pet.getMood() == PetView.SLEEP)) return;
        if (AuriCare.sleeping && urgent) AuriCare.sleep(this, false);
        String t = f.sentence.length() > 110 ? f.sentence.substring(0, 107) + "…" : f.sentence;
        pet.greet();
        if (urgent) say("🚨 ¡Urgente! " + t, 9000, () -> openFeedItem(f));
        else say("📩 " + t, 5200, () -> openFeedItem(f));
    }

    /** Resumen de avisos sin ver; devuelve true si había algo que contar. */
    boolean tellNotifs() {
        long since = Math.max(haloSeenAt, System.currentTimeMillis() - 3 * 3_600_000L);
        int total = 0, urg = 0;
        Hub.FeedItem firstUrg = null;
        java.util.LinkedHashMap<String, Integer> per = new java.util.LinkedHashMap<>();
        for (Hub.FeedItem f : Hub.feed) {
            if (f.time < since) break;
            total++;
            Integer c = per.get(f.app);
            per.put(f.app, c == null ? 1 : c + 1);
            if (Hub.urgent(this, f)) {
                urg++;
                if (firstUrg == null) firstUrg = f;
            }
        }
        if (total == 0) return false;
        StringBuilder sb = new StringBuilder();
        sb.append(total == 1 ? "Tienes 1 aviso sin ver" : "Tienes " + total + " avisos sin ver");
        int k = 0;
        for (java.util.Map.Entry<String, Integer> e : per.entrySet()) {
            if (k++ >= 3) break;
            sb.append(k == 1 ? ": " : ", ").append(e.getKey());
            if (e.getValue() > 1) sb.append(" (").append(e.getValue()).append(")");
        }
        sb.append(".");
        if (urg > 0) sb.append(urg == 1 ? " 🚨 Uno parece urgente." : " 🚨 " + urg + " parecen urgentes.");
        final Hub.FeedItem target = firstUrg;
        pet.greet();
        say(sb.toString(), urg > 0 ? 8000 : 6000, () -> {
            if (target != null) openFeedItem(target);
            else openFeed();
        });
        return true;
    }

    /** De vez en cuando Auri comparte una curiosidad por su cuenta (se puede apagar en Ajustes). */
    void autoCurious() {
        if (!resumed || drawerOpen || feedOpen || settingsSheet != null) return;
        if (pet.getMood() != PetView.NORMAL || pet.isDancing() || pet.isPanic() || pet.sleepingNow()) return;
        if (prefs.getBoolean("petNotif", true) && !Hub.dnd && tellNotifs()) return;
        if (prefs.getBoolean("curious", true)) tellCuriosity();
    }

    // ───────────────────────── inicio como el boceto ─────────────────────────

    /** Inicio del boceto: hora, fecha, 4 círculos y búsqueda. Sin mascota, dock, widgets ni panel. */
    boolean sketchHome() {
        return prefs.getBoolean("sketchHome", true);
    }

    // ───────────────────────── inicio en panel ─────────────────────────

    boolean panelOn() {
        return prefs.getBoolean("panelHome", false);
    }

    static final String[][] PANEL_DEF = {
            {"com.openai.chatgpt"}, {"com.pinterest"}, {"com.reddit.frontpage"},
            {"org.telegram.messenger", "org.telegram.messenger.web", "org.thunderdog.challegram"},
            {"com.instagram.android"}, {"com.google.android.apps.photos"},
            {"com.google.android.apps.messaging", "com.samsung.android.messaging"},
            {"com.google.android.dialer", "com.samsung.android.dialer", "com.android.dialer"}};
    static final String[] PANEL_POOL = {"com.whatsapp", "com.google.android.youtube", "com.google.android.gm",
            "com.google.android.apps.maps", "com.android.chrome", "com.spotify.music", "com.facebook.katana",
            "com.google.android.calendar", "com.google.android.apps.photos", "com.brave.browser"};

    PanelHomeView.Slot[] panelSlots = new PanelHomeView.Slot[0];

    static final String[] GLYPH_NAMES = {"Automático", "Nudo (ChatGPT)", "Pin (Pinterest)", "Alien (Reddit)", "Avión de papel",
            "Cámara", "Molinete", "Mensaje", "Teléfono", "Letra inicial", "Ícono de la app"};

    /** Glifo elegido para un acceso: -1 automático, 0..7 dibujos, 8 letra, 9 ícono de la app. */
    int slotGlyphPref(int i) {
        return prefs.getInt("pglyph" + i, -1);
    }

    // ───────────────────────── estilos del inicio ─────────────────────────

    static final String[] STYLE_NAMES = {"Panel (barra lateral)", "Burbujas de color", "Reloj analógico", "Diagonal naranja",
            "Calendario blanco", "Barra roja", "Luna roja", "Neumórfico claro", "Pastel", "Editorial oscuro",
            "Tarjetas suaves", "Noche roja", "Hoy naranja", "Noche pixel", "Degradado azul", "Bienvenido", "Tinta blanca",
            "Montañas", "Es jueves", "Tarjeta", "Hoja de otoño", "Tulipán", "Amarillo partido", "Tulipanes", "Hexágonos",
            "Azul petróleo", "Sí puedes", "Molinos", "Puntos y botones", "Gato",
            "Neumórfico suave", "Hoja de arce", "Mosaico", "Cristal táctil", "Ondas oscuras", "Pantalla partida", "Riel rojo",
            "Katana", "Rosa", "Pelirroja", "Columnas", "Retrato urbano", "Hola", "Viernes", "Reloj de puntos", "Jueves", "Cristal personalizable",
            "Hogar de cristal", "Asistente", "Bloques", "Ola amarilla"};
    static final int[] STYLE_ACCENT = {0xFFDDB8FF, 0xFF8E5BD0, 0xFFF07B1E, 0xFFF0A040, 0xFFE53A2F, 0xFFA23A42,
            0xFFC4402F, 0xFF2F6FD8, 0xFF7FD6CF, 0xFF3D7BF0,
            0xFF1EA5D8, 0xFFE8455A, 0xFFFF4A1C, 0xFFFFFFFF, 0xFFD7A21C, 0xFF2A2C33, 0xFF111111, 0xFF8A5644, 0xFFE53935, 0xFF1C2229,
            0xFFB3261E, 0xFF2BE3C6, 0xFFFFB52E, 0xFFB28CFF, 0xFF46E89A, 0xFF0C6E85, 0xFFE53935, 0xFFFFC23D, 0xFFE53935, 0xFF111111,
            0xFF6FD6E8, 0xFFFF8A1E, 0xFFF28C1E, 0xFF3F7BF5, 0xFF2F6BFF, 0xFFE8475A, 0xFFE5484D, 0xFFFFC83D, 0xFF7CF2B0, 0xFFE53935,
            0xFFF26B4F, 0xFFC9B98A, 0xFFFFD43B, 0xFFFFFFFF, 0xFFFFFFFF, 0xFF16A37A, 0xFFB49CFF,
            0xFFF2A23A, 0xFFF2B33D, 0xFFE2453C, 0xFFFFD23F};

    /** Tus apps de siempre: WA Business, Claude, DMG Sound, Facebook, Nequi, WhatsApp, Cámara, Teléfono. */
    static final String[][] FAV_DEF = {{"com.whatsapp.w4b"}, {"com.anthropic.claude", "@claude"}, {"@dmg"},
            {"com.facebook.katana", "com.facebook.lite", "@facebook"}, {"@nequi"}, {"com.whatsapp"},
            {"com.sec.android.app.camera", "com.google.android.GoogleCamera", "@camara", "@camera"}, {"dial"}};

    int homeStyle() {
        int st = prefs.getInt("homeStyle", 0);
        // estilo borrado o fuera de rango: se pasa al siguiente que exista
        if (st < 0 || st >= STYLE_NAMES.length) st = 0;
        int guard = STYLE_NAMES.length;
        while (styleRemoved(st) && guard-- > 0) st = (st + 1) % STYLE_NAMES.length;
        return st;
    }

    int styleAccent(int st) {
        return prefs.getInt("sa" + st, STYLE_ACCENT[Math.max(0, Math.min(STYLE_ACCENT.length - 1, st))]);
    }

    String slotKey(int st, int i) {
        return st == 0 ? "pslot" + i : "st" + st + "_" + i;
    }

    String findSpec(String spec) {
        if ("dial".equals(spec)) return "dial";
        if (spec.startsWith("@")) {
            String q = spec.substring(1);
            for (AppInfo a : apps) if (normalize(a.label).contains(q)) return a.pkg;
            return null;
        }
        return byPkg(spec) != null ? spec : null;
    }

    int slotsOf(int st) {
        return st == 0 ? 8 : HomeStylesView.slotCount(st);
    }

    /** Apps sugeridas para posiciones concretas de algunos estilos (además de tus favoritas). */
    static String[] extraSpec(int st, int i) {
        if (st == 49 && i == 0) return new String[]{"com.whatsapp", "@whatsapp"};
        if (st == 49 && i == 1) return new String[]{"com.sec.android.app.camera", "com.google.android.GoogleCamera", "@cámara", "@camara", "@camera"};
        if (st == 49 && i == 2) return new String[]{"dial"};
        if (st == 49 && i == 3) return new String[]{"com.anthropic.claude", "@claude"};
        if (st == 49 && i == 4) return new String[]{"com.nequi.MobileApp", "@nequi"};
        if (st == 36 && i == 0) return new String[]{"dial"};
        if (st == 36 && i == 1) return new String[]{"com.google.android.apps.messaging", "com.samsung.android.messaging", "@mensajes", "@messages"};
        if (st == 36 && i == 2) return new String[]{"com.google.android.gm", "@gmail", "@correo", "@email"};
        if (st == 32 && i == 19) return new String[]{"com.google.android.apps.photos", "com.sec.android.gallery3d", "@galer", "@fotos", "@photos"};
        if (st == 46 && i == 1) return new String[]{"com.samsung.android.calendar", "com.google.android.calendar", "@calendario", "@calendar"};
        if (st == 46 && i == 2) return new String[]{"com.sec.android.gallery3d", "com.google.android.apps.photos", "@galer", "@fotos"};
        if (st == 46 && i == 3) return new String[]{"com.sec.android.app.camera", "com.google.android.GoogleCamera", "@cámara", "@camara", "@camera"};
        if (st == 46 && i == 7) return new String[]{"com.sec.android.app.clockpackage", "com.google.android.deskclock", "@reloj", "@clock"};
        if (st == 46 && i == 15) return new String[]{"com.android.settings", "@ajustes", "@configuración", "@settings"};
        if (st == 45 && i == 10) return new String[]{"com.sec.android.app.myfiles", "com.google.android.apps.nbu.files", "@archivos", "@files", "@mis archivos"};
        if (st == 45 && i == 11) return new String[]{"com.android.chrome", "com.brave.browser", "com.sec.android.app.sbrowser", "@chrome", "@navegador"};
        return null;
    }

    String[] resolveStylePkgs(int st) {
        int n = slotsOf(st);
        String[] out = new String[n];
        List<String> used = new ArrayList<>();
        for (int i = 0; i < n; i++) {
            String pkg = prefs.getString(slotKey(st, i), null);
            if (pkg != null && !"dial".equals(pkg) && byPkg(pkg) == null) pkg = null;
            out[i] = pkg;
            if (pkg != null) used.add(pkg);
        }
        for (int i = 0; i < n; i++) {
            if (out[i] != null) continue;
            String[] ex = extraSpec(st, i);
            if (ex == null) continue;
            for (String sp : ex) {
                String k = findSpec(sp);
                if (k != null && !used.contains(k)) {
                    out[i] = k;
                    used.add(k);
                    break;
                }
            }
        }
        for (int i = 0; i < Math.min(n, FAV_DEF.length); i++) {
            if (out[i] != null) continue;
            for (String sp : FAV_DEF[i]) {
                String k = findSpec(sp);
                if (k != null && !used.contains(k)) {
                    out[i] = k;
                    used.add(k);
                    break;
                }
            }
        }
        for (int i = 0; i < n; i++) {
            if (out[i] != null) continue;
            for (AppInfo a : recentApps) {
                if (used.contains(a.pkg)) continue;
                out[i] = a.pkg;
                used.add(a.pkg);
                break;
            }
            if (out[i] != null) continue;
            for (String k : PANEL_POOL) {
                if (byPkg(k) == null || used.contains(k)) continue;
                out[i] = k;
                used.add(k);
                break;
            }
            if (out[i] != null) continue;
            for (AppInfo a : apps) {
                if (used.contains(a.pkg)) continue;
                out[i] = a.pkg;
                used.add(a.pkg);
                break;
            }
        }
        return out;
    }

    static int drawnGlyph(String pkg) {
        if (pkg == null) return -1;
        if ("dial".equals(pkg) || pkg.contains("dialer")) return 7;
        if (pkg.equals("com.openai.chatgpt")) return 0;
        if (pkg.equals("com.pinterest")) return 1;
        if (pkg.equals("com.reddit.frontpage")) return 2;
        if (pkg.contains("telegram") || pkg.contains("challegram")) return 3;
        if (pkg.equals("com.instagram.android")) return 4;
        if (pkg.equals("com.google.android.apps.photos")) return 5;
        if (pkg.contains("messaging")) return 6;
        return -1;
    }

    final String[] stylePkgs = new String[20];
    HomeStylesView.Slot[] styleSlots = new HomeStylesView.Slot[0];
    int styleSlotsFor = -1, styleAppCount = -1;

    void resolveStyleSlots() {
        int st = homeStyle();
        String[] res = resolveStylePkgs(st);
        int n = res.length;
        HomeStylesView.Slot[] out = new HomeStylesView.Slot[n];
        int px = dp(28), pxc = dp(60);
        java.util.Arrays.fill(stylePkgs, null);
        for (int i = 0; i < n; i++) {
            stylePkgs[i] = res[i];
            final HomeStylesView.Slot sl = new HomeStylesView.Slot();
            out[i] = sl;
            final AppInfo a = res[i] == null || "dial".equals(res[i]) ? null : byPkg(res[i]);
            sl.ok = res[i] != null;
            sl.pkg = res[i];
            sl.label = a != null ? a.label : "dial".equals(res[i]) ? "Teléfono" : "";
            sl.cat = a != null ? a.category : -1;
            AppInfo src = a;
            if (src == null && "dial".equals(res[i])) {
                for (String k : new String[]{"com.samsung.android.dialer", "com.google.android.dialer", "com.android.dialer"})
                    if (byPkg(k) != null) {
                        src = byPkg(k);
                        break;
                    }
            }
            if (src != null) {
                final AppInfo f = src;
                IconCache.mono(f, px, bm -> {
                    sl.icon = bm;
                    sl.mono = IconCache.isMono(f, px);
                    if (styled != null) styled.invalidate();
                });
                if (st >= 30) IconCache.original(f, pxc, bm -> {
                    sl.color = bm;
                    if (styled != null) styled.invalidate();
                });
            }
        }
        styleSlots = out;
        styleSlotsFor = st;
        styleAppCount = apps.size();
        reloadFaceIcons();
    }

    /** Accesos de otro estilo solo para su vista previa (sin esperar íconos). */
    HomeStylesView.Slot[] previewSlots(int st) {
        String[] res = resolveStylePkgs(st);
        HomeStylesView.Slot[] out = new HomeStylesView.Slot[res.length];
        for (int i = 0; i < res.length; i++) {
            HomeStylesView.Slot sl = new HomeStylesView.Slot();
            AppInfo a = res[i] == null || "dial".equals(res[i]) ? null : byPkg(res[i]);
            sl.ok = res[i] != null;
            sl.pkg = res[i];
            sl.label = a != null ? a.label : "dial".equals(res[i]) ? "Teléfono" : "";
            sl.cat = a != null ? a.category : -1;
            if (a != null) sl.color = IconCache.peek(a);
            out[i] = sl;
        }
        return out;
    }

    void refreshStyled() {
        if (styled == null || !panelOn() || homeStyle() == 0) return;
        int st = homeStyle();
        if (styleSlotsFor != st || styleAppCount != apps.size()) {
            resolveStyleSlots();
            styled.setSlots(styleSlots);
        }
        styled.setStyle(st);
        styled.setData(styleData(st));
    }

    HomeStylesView.Data styleData(int st) {
        Calendar k = Calendar.getInstance();
        HomeStylesView.Data dt = new HomeStylesView.Data();
        dt.hour = k.get(Calendar.HOUR_OF_DAY);
        dt.minute = k.get(Calendar.MINUTE);
        dt.day = k.get(Calendar.DAY_OF_MONTH);
        dt.year = k.get(Calendar.YEAR);
        dt.month = k.get(Calendar.MONTH);
        dt.dow = k.get(Calendar.DAY_OF_WEEK);
        dt.h24 = DateFormat.is24HourFormat(this);
        dt.ampm = dt.hour < 12 ? "am" : "pm";
        Date now = k.getTime();
        String wd = new SimpleDateFormat("EEEE", ES).format(now);
        dt.weekday = wd.substring(0, 1).toUpperCase(ES) + wd.substring(1);
        String ws = new SimpleDateFormat("EEE", ES).format(now).replace(".", "");
        dt.weekdayShort = ws.substring(0, 1).toUpperCase(ES) + ws.substring(1);
        String mn = new SimpleDateFormat("MMMM", ES).format(now);
        dt.monthName = mn.substring(0, 1).toUpperCase(ES) + mn.substring(1);
        String msh = new SimpleDateFormat("MMM", ES).format(now).replace(".", "");
        dt.monthShort = msh;
        boolean wOn = prefs.getBoolean("weatherOn", false)
                && checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED;
        dt.hasWeather = wOn && prefs.contains("wTemp");
        dt.temp = prefs.getInt("wTemp", 0);
        dt.weatherDesc = weatherDesc(prefs.getInt("wCode", 0));
        dt.batt = battNow;
        dt.charging = battCharging;
        dt.name = panelName();
        dt.accent = styleAccent(st);
        int unread = 0;
        for (Hub.FeedItem f : Hub.feed) {
            if (f.time <= haloSeenAt) break;
            unread++;
        }
        dt.notifs = unread;
        dt.musicApp = musicName();
        fillExtras(dt, wOn);
        if (controller != null) {
            MediaMetadata md = controller.getMetadata();
            if (md != null) {
                dt.title = md.getString(MediaMetadata.METADATA_KEY_TITLE);
                if (dt.title == null) dt.title = md.getString(MediaMetadata.METADATA_KEY_DISPLAY_TITLE);
                dt.artist = md.getString(MediaMetadata.METADATA_KEY_ARTIST);
                if (dt.artist == null) dt.artist = md.getString(MediaMetadata.METADATA_KEY_DISPLAY_SUBTITLE);
                dt.art = md.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART);
                if (dt.art == null) dt.art = md.getBitmap(MediaMetadata.METADATA_KEY_ART);
                dt.dur = md.getLong(MediaMetadata.METADATA_KEY_DURATION);
            }
            android.media.session.PlaybackState ps = controller.getPlaybackState();
            if (ps != null) {
                dt.pos = ps.getPosition();
                dt.posAt = ps.getLastPositionUpdateTime();
                dt.speed = ps.getPlaybackSpeed();
            }
            dt.playing = isPlaying();
        }
        return dt;
    }

    /** Wi-Fi, Bluetooth, volumen, alarma, últimos avisos y pronóstico para las carátulas que los muestran. */
    void fillExtras(HomeStylesView.Data dt, boolean wOn) {
        try {
            android.net.wifi.WifiManager wm = (android.net.wifi.WifiManager) getApplicationContext().getSystemService(WIFI_SERVICE);
            dt.wifiOn = wm != null && wm.isWifiEnabled();
        } catch (Exception ignored) {
        }
        dt.wifiLinked = wifiLinked;
        try {
            android.bluetooth.BluetoothManager bm = (android.bluetooth.BluetoothManager) getSystemService(BLUETOOTH_SERVICE);
            dt.btOn = bm != null && bm.getAdapter() != null && bm.getAdapter().isEnabled();
        } catch (Exception ignored) {
        }
        try {
            AudioManager au = (AudioManager) getSystemService(AUDIO_SERVICE);
            int mx = au.getStreamMaxVolume(AudioManager.STREAM_MUSIC);
            dt.vol = mx > 0 ? au.getStreamVolume(AudioManager.STREAM_MUSIC) / (float) mx : -1f;
        } catch (Exception ignored) {
        }
        try {
            android.app.AlarmManager am = (android.app.AlarmManager) getSystemService(ALARM_SERVICE);
            android.app.AlarmManager.AlarmClockInfo ac = am == null ? null : am.getNextAlarmClock();
            alarmShow = ac == null ? null : ac.getShowIntent();
            if (ac == null) {
                // algunos relojes viejos solo dejan el texto de la próxima alarma
                @SuppressWarnings("deprecation")
                String nf = Settings.System.getString(getContentResolver(), Settings.System.NEXT_ALARM_FORMATTED);
                if (nf != null && !nf.trim().isEmpty()) {
                    dt.alarm = nf.trim();
                    java.util.regex.Matcher mt = java.util.regex.Pattern.compile("(\\d{1,2}:\\d{2})\\s*([aApP]\\.?\\s?[mM]\\.?)?").matcher(nf);
                    if (mt.find()) {
                        dt.alarmTime = mt.group(1);
                        dt.alarmAmPm = mt.group(2) == null ? "" : mt.group(2).replace(".", "").replace(" ", "").toLowerCase(ES);
                        String rest = nf.substring(0, mt.start()).trim();
                        dt.alarmDay = rest.isEmpty() ? "Próxima" : rest.substring(0, 1).toUpperCase(ES) + rest.substring(1);
                    }
                }
            } else if (ac.getTriggerTime() > 0) {
                Date when = new Date(ac.getTriggerTime());
                boolean h24 = DateFormat.is24HourFormat(this);
                String f = h24 ? "EEE HH:mm" : "EEE h:mm a";
                dt.alarm = new SimpleDateFormat(f, ES).format(when).replace(".", "");
                dt.alarmTime = new SimpleDateFormat(h24 ? "HH:mm" : "h:mm", ES).format(when);
                dt.alarmAmPm = h24 ? "" : new SimpleDateFormat("a", ES).format(when).replace(".", "").replace(" ", "").toLowerCase(ES);
                Calendar t0 = Calendar.getInstance(), t1 = Calendar.getInstance();
                t1.setTime(when);
                int dd = (t1.get(Calendar.YEAR) - t0.get(Calendar.YEAR)) * 400 + t1.get(Calendar.DAY_OF_YEAR) - t0.get(Calendar.DAY_OF_YEAR);
                String wd = new SimpleDateFormat("EEEE", ES).format(when);
                wd = wd.substring(0, 1).toUpperCase(ES) + wd.substring(1);
                long left = ac.getTriggerTime() - System.currentTimeMillis();
                String in = left < 3600_000L ? "en " + Math.max(1, left / 60_000L) + " min" : "en " + (left / 3600_000L) + " h " + (left / 60_000L % 60) + " min";
                dt.alarmDay = (dd == 0 ? "Hoy" : dd == 1 ? "Mañana" : wd + " " + t1.get(Calendar.DAY_OF_MONTH)) + (left < 86_400_000L ? " · " + in : "");
            }
        } catch (Exception ignored) {
        }
        int nf = Math.min(6, Hub.feed.size());
        dt.nApp = new String[nf];
        dt.nTitle = new String[nf];
        dt.nText = new String[nf];
        dt.nTime = new long[nf];
        for (int i = 0; i < nf; i++) {
            Hub.FeedItem fi = Hub.feed.get(i);
            dt.nApp[i] = fi.app == null ? "" : fi.app;
            String sen = fi.sentence == null ? "" : fi.sentence;
            int c = sen.indexOf(": ");
            dt.nTitle[i] = c > 0 && c < 40 ? sen.substring(0, c) : dt.nApp[i];
            dt.nText[i] = c > 0 && c < 40 ? sen.substring(c + 2) : sen;
            dt.nTime[i] = fi.time;
        }
        if (styleSlots != null) {
            long since = System.currentTimeMillis() - 24 * 3_600_000L;
            for (HomeStylesView.Slot sl : styleSlots) {
                if (sl == null) continue;
                int cnt = 0;
                if (sl.pkg != null) for (Hub.FeedItem fi : Hub.feed) {
                    if (fi.time < since) break;
                    if (sl.pkg.equals(fi.pkg) || ("dial".equals(sl.pkg) && fi.pkg != null && fi.pkg.contains("dialer"))) cnt++;
                }
                sl.badge = cnt;
            }
        }
        if (wOn) {
            dt.wCode = prefs.getInt("wCode", -1);
            dt.hum = prefs.getInt("wHum", -1);
            dt.wind = prefs.getInt("wWind", -1);
            String dl = prefs.getString("wDaily", "");
            String[] ds = dl.isEmpty() ? new String[0] : dl.split(";");
            dt.dMax = new int[ds.length];
            dt.dMin = new int[ds.length];
            dt.dCode = new int[ds.length];
            for (int i = 0; i < ds.length; i++) {
                String[] v = ds[i].split(",");
                try {
                    dt.dMax[i] = Integer.parseInt(v[0]);
                    dt.dMin[i] = Integer.parseInt(v[1]);
                    dt.dCode[i] = Integer.parseInt(v[2]);
                } catch (Exception ignored) {
                }
            }
        }
    }

    /** Estilos que se ofrecen (los borrados por la persona no aparecen). */
    static final int[] REMOVED_STYLES = {40};

    static boolean styleRemoved(int st) {
        for (int r : REMOVED_STYLES) if (r == st) return true;
        return false;
    }

    static int[] visibleStyles() {
        int n = 0;
        for (int i = 0; i < STYLE_NAMES.length; i++) if (!styleRemoved(i)) n++;
        int[] v = new int[n];
        n = 0;
        for (int i = 0; i < STYLE_NAMES.length; i++) if (!styleRemoved(i)) v[n++] = i;
        return v;
    }

    void pickHomeStyle() {
        final int[] vis = visibleStyles();
        final int n = vis.length;
        final String[] names = new String[n + 1];
        int curV = n;
        for (int i = 0; i < n; i++) {
            names[i] = STYLE_NAMES[vis[i]];
            if (panelOn() && vis[i] == homeStyle()) curV = i;
        }
        names[n] = "Clásico (inicio anterior, sin pantalla completa)";
        int cur = curV;
        final boolean prevPanel = panelOn();
        final int prevStyle = homeStyle();
        new AlertDialog.Builder(this, Theme.dlg())
                .setTitle("Estilo del inicio")
                .setSingleChoiceItems(names, cur, (dlg, w) -> {
                    dlg.dismiss();
                    if (homeSheet != null && homeSheet.isShowing()) homeSheet.dismiss();
                    applyStyleChoice(w < n, w < n ? vis[w] : prevStyle);
                    showStyleUndo(names[w], prevPanel, prevStyle);
                }).show();
    }

    void applyStyleChoice(boolean panelMode, int style) {
        ui.post(this::syncHomeIsland);
        prevEpoch++;
        prefs.edit().putBoolean("panelHome", panelMode).putInt("homeStyle", style).apply();
        styleSlotsFor = -1;
        panelAppCount = -1;
        applyHomeLayout();
    }

    LinearLayout undoBar;

    /** Barra para volver al estilo anterior si el nuevo no gusta (se va sola a los 10 s). */
    void showStyleUndo(String name, final boolean prevPanel, final int prevStyle) {
        if (undoBar != null) root.removeView(undoBar);
        undoBar = new LinearLayout(this);
        undoBar.setGravity(Gravity.CENTER_VERTICAL);
        undoBar.setPadding(dp(18), dp(10), dp(10), dp(10));
        GradientDrawable g = new GradientDrawable();
        g.setColor(Theme.light ? 0xF7FFFFFF : 0xF2202226);
        g.setCornerRadius(dp(26));
        g.setStroke(dp(1), Theme.ov(0x33FFFFFF));
        undoBar.setBackground(g);
        undoBar.setElevation(dp(12));
        TextView tv = text(name, 13, TXT, "sans-serif-medium");
        tv.setSingleLine(true);
        tv.setEllipsize(TextUtils.TruncateAt.END);
        undoBar.addView(tv, new LinearLayout.LayoutParams(0, -2, 1));
        TextView back = sheetChip("Volver al anterior");
        back.setOnClickListener(v -> {
            applyStyleChoice(prevPanel, prevStyle);
            root.removeView(undoBar);
            undoBar = null;
        });
        undoBar.addView(back, lp(-2, -2, 10, 0, 0, 0));
        TextView ok = sheetChip("Me gusta");
        ok.setOnClickListener(v -> {
            root.removeView(undoBar);
            undoBar = null;
        });
        undoBar.addView(ok, lp(-2, -2, 8, 0, 0, 0));
        FrameLayout.LayoutParams fp = new FrameLayout.LayoutParams(-1, -2, Gravity.BOTTOM);
        fp.setMargins(dp(14), 0, dp(14), insetBottom + dp(24));
        root.addView(undoBar, fp);
        undoBar.setAlpha(0f);
        undoBar.setTranslationY(dp(30));
        undoBar.animate().alpha(1f).translationY(0).setDuration(260).start();
        final LinearLayout mine = undoBar;
        ui.postDelayed(() -> {
            if (undoBar == mine) {
                root.removeView(mine);
                undoBar = null;
            }
        }, 10_000);
    }

    // ───────────────────────── pantalla de bloqueo ─────────────────────────

    static final String[] AOD_NAMES = {"Apagado", "Solo mientras carga", "Siempre (si la batería pasa del 20 %)"};

    void toggleLock() {
        boolean on = !prefs.getBoolean("lockOn", false);
        if (on && !Settings.canDrawOverlays(this)) {
            toast("Permite \"Mostrar sobre otras apps\" para la pantalla de bloqueo");
            askOverlay();
            return;
        }
        if (on && !hasNotifAccess()) {
            toast("Activa el acceso a notificaciones de Aura: con él sabe cuándo se apaga la pantalla");
            safeStart(new Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS));
            return;
        }
        prefs.edit().putBoolean("lockOn", on).apply();
        toast(on ? "Pantalla de bloqueo de Aura activada" : "Pantalla de bloqueo desactivada");
    }

    void pickLockStyle() {
        new AlertDialog.Builder(this, Theme.dlg())
                .setTitle("Pantalla de bloqueo")
                .setSingleChoiceItems(LockStylesView.NAMES, prefs.getInt("lockStyle", 0), (dlg, w) -> {
                    dlg.dismiss();
                    prefs.edit().putInt("lockStyle", w).apply();
                    previewLock(false);
                    if (homeSheet != null && homeSheet.isShowing()) showHomeSheet();
                }).show();
    }

    void pickAod() {
        new AlertDialog.Builder(this, Theme.dlg())
                .setTitle("Siempre visible (AOD)")
                .setSingleChoiceItems(AOD_NAMES, prefs.getInt("aodMode", 0), (dlg, w) -> {
                    dlg.dismiss();
                    prefs.edit().putInt("aodMode", w).apply();
                    if (w > 0) toast("Tras unos segundos quieta, la pantalla de bloqueo pasa a negro con poco brillo");
                    if (homeSheet != null && homeSheet.isShowing()) showHomeSheet();
                }).show();
    }

    void previewLock(boolean aod) {
        Intent i = new Intent(this, LockActivity.class);
        i.putExtra(LockActivity.EXTRA_PREVIEW, true);
        i.putExtra(LockActivity.EXTRA_AOD, aod);
        safeStart(i);
    }

    // ───────────────────────── vistas previas seleccionables ─────────────────────────

    int screenW() {
        int w = root != null ? root.getWidth() : 0;
        return w > 0 ? w : getResources().getDisplayMetrics().widthPixels;
    }

    int screenH() {
        int h = root != null ? root.getHeight() : 0;
        return h > 0 ? h : getResources().getDisplayMetrics().heightPixels;
    }

    /** Dibuja una vista a tamaño real dentro de una miniatura. */
    Bitmap thumb(View v, int tw) {
        int W = screenW(), H = screenH();
        float sc = tw / (float) W;
        int th = Math.round(H * sc);
        Bitmap b = Bitmap.createBitmap(tw, th, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(b);
        c.scale(sc, sc);
        v.measure(View.MeasureSpec.makeMeasureSpec(W, View.MeasureSpec.EXACTLY), View.MeasureSpec.makeMeasureSpec(H, View.MeasureSpec.EXACTLY));
        v.layout(0, 0, W, H);
        try {
            v.draw(c);
        } catch (Throwable t) {
            android.util.Log.e("Aura", "miniatura", t);
        }
        return b;
    }

    Bitmap previewHome(int st) {
        int tw = dp(92);
        if (st == 0) {
            PanelHomeView pv = new PanelHomeView(this);
            pv.setColors(cBg(), cSide(), cFg(), cAccent());
            if (panelAppCount != apps.size()) resolvePanelSlots();
            pv.setSlots(panelSlots);
            pv.setInsetBottom(insetBottom);
            Date now = new Date();
            boolean h24 = DateFormat.is24HourFormat(this);
            pv.setInfo(new SimpleDateFormat(h24 ? "HH:mm" : "hh:mm", ES).format(now), new SimpleDateFormat("d", ES).format(now),
                    new SimpleDateFormat("EEEE", ES).format(now).toLowerCase(ES), new SimpleDateFormat("MMMM", ES).format(now).toUpperCase(ES),
                    prefs.contains("wTemp") ? "Ahora " + prefs.getInt("wTemp", 0) + "°C" : "Toca para el clima", panelName());
            return thumb(pv, tw);
        }
        HomeStylesView hv = new HomeStylesView(this);
        hv.setStyle(st);
        hv.setInsetBottom(insetBottom);
        if (styleSlots.length == 0) {
            int keep = styleSlotsFor;
            resolveStyleSlots();
            styleSlotsFor = keep;
        }
        hv.setSlots(st == homeStyle() ? styleSlots : previewSlots(st));
        hv.setData(styleData(st));
        return thumb(hv, tw);
    }

    Bitmap previewLockThumb(int st) {
        LockStylesView lv = new LockStylesView(this);
        lv.setLockStyle(st);
        lv.setAmoled(prefs.getBoolean("lockAmoled", true));
        LockStylesView.Data dt = LockActivity.buildData(this, battNow, battCharging);
        dt.accent = prefs.getInt("la" + st, LockStylesView.ACCENT[st]);
        lv.setData(dt);
        return thumb(lv, dp(92));
    }

    /** Fila deslizable de miniaturas; la elegida va con borde de color y ✓. */
    HorizontalScrollView gallery(int n, final java.util.function.IntFunction<Bitmap> render, final String[] names, int sel,
                                 final java.util.function.IntConsumer pick, final java.util.function.IntConsumer longPick) {
        HorizontalScrollView hs = new HorizontalScrollView(this);
        hs.setHorizontalScrollBarEnabled(false);
        final LinearLayout row = new LinearLayout(this);
        row.setPadding(0, dp(4), 0, dp(4));
        final int[] selected = {sel};
        final List<ImageView> imgs = new ArrayList<>();
        final List<TextView> labels = new ArrayList<>();
        final int accent = cAccent();
        final Runnable paint = () -> {
            for (int i = 0; i < imgs.size(); i++) {
                boolean on = i == selected[0];
                GradientDrawable g = new GradientDrawable();
                g.setColor(0xFF15161A);
                g.setCornerRadius(dp(14));
                g.setStroke(dp(on ? 3 : 1), on ? accent : 0x33FFFFFF);
                imgs.get(i).setBackground(g);
                labels.get(i).setTextColor(on ? accent : MUTED);
                labels.get(i).setText((on ? "✓ " : "") + names[i]);
            }
        };
        for (int i = 0; i < n; i++) {
            final int k = i;
            LinearLayout card = new LinearLayout(this);
            card.setOrientation(LinearLayout.VERTICAL);
            card.setGravity(Gravity.CENTER_HORIZONTAL);
            ImageView iv = new ImageView(this);
            iv.setPadding(dp(3), dp(3), dp(3), dp(3));
            iv.setScaleType(ImageView.ScaleType.FIT_CENTER);
            iv.setClipToOutline(true);
            int th = Math.round(dp(92) * screenH() / (float) screenW());
            card.addView(iv, new LinearLayout.LayoutParams(dp(98), th + dp(6)));
            TextView lb = text(names[i], 11, MUTED, "sans-serif-medium");
            lb.setGravity(Gravity.CENTER);
            lb.setMaxLines(2);
            card.addView(lb, new LinearLayout.LayoutParams(dp(98), -2));
            card.setOnClickListener(v -> {
                selected[0] = k;
                paint.run();
                pick.accept(k);
            });
            if (longPick != null) card.setOnLongClickListener(v -> {
                selected[0] = k;
                paint.run();
                longPick.accept(k);
                return true;
            });
            LinearLayout.LayoutParams cp = new LinearLayout.LayoutParams(-2, -2);
            cp.rightMargin = dp(12);
            row.addView(card, cp);
            imgs.add(iv);
            labels.add(lb);
            // se dibujan solo cuando se ven en pantalla: Ajustes abre rápido y no llena la memoria
            final int[] tries = {0};
            final boolean[] seen = {false};
            final Runnable[] load = new Runnable[1];
            load[0] = () -> {
                if (iv.isAttachedToWindow()) seen[0] = true;
                else if (seen[0] || ++tries[0] > 40) return; // Ajustes ya se cerró
                android.graphics.Rect vr = new android.graphics.Rect();
                if (!iv.isAttachedToWindow() || !iv.getGlobalVisibleRect(vr)) {
                    ui.postDelayed(load[0], 300);
                    return;
                }
                try {
                    iv.setImageBitmap(previewCached("g" + n + "_", k, render));
                } catch (Throwable t) {
                    android.util.Log.e("Aura", "vista previa", t);
                }
            };
            ui.postDelayed(load[0], 60L + i * 25L);
        }
        paint.run();
        hs.addView(row);
        if (sel > 1) hs.post(() -> hs.scrollTo(Math.max(0, (sel - 1) * dp(110)), 0));
        return hs;
    }

    /** Íconos de muestra en cada estilo, para elegir viéndolos. */
    HorizontalScrollView iconGallery() {
        AppInfo sample = null;
        for (String k : new String[]{"com.whatsapp.w4b", "com.whatsapp", "com.anthropic.claude"}) if (sample == null) sample = byPkg(k);
        if (sample == null && !apps.isEmpty()) sample = apps.get(0);
        final AppInfo a = sample;
        HorizontalScrollView hs = new HorizontalScrollView(this);
        hs.setHorizontalScrollBarEnabled(false);
        final LinearLayout row = new LinearLayout(this);
        final List<TextView> labels = new ArrayList<>();
        final List<View> frames = new ArrayList<>();
        final int accent = cAccent();
        final int[] sel = {IconCache.style};
        final Runnable paint = () -> {
            for (int i = 0; i < frames.size(); i++) {
                boolean on = i == sel[0];
                GradientDrawable g = new GradientDrawable();
                g.setColor(on ? 0x22FFFFFF : 0x0FFFFFFF);
                g.setCornerRadius(dp(18));
                g.setStroke(dp(on ? 2 : 1), on ? accent : 0x22FFFFFF);
                frames.get(i).setBackground(g);
                labels.get(i).setTextColor(on ? accent : MUTED);
            }
        };
        for (int i = 0; i < IconCache.STYLE_NAMES.length; i++) {
            final int st = i;
            if (st == IconCache.ST_PACK && IconCache.packPkg.isEmpty()) {
                frames.add(new View(this));
                labels.add(new TextView(this));
                continue;
            }
            LinearLayout card = new LinearLayout(this);
            card.setOrientation(LinearLayout.VERTICAL);
            card.setGravity(Gravity.CENTER_HORIZONTAL);
            card.setPadding(dp(8), dp(10), dp(8), dp(8));
            ImageView iv = new ImageView(this);
            card.addView(iv, new LinearLayout.LayoutParams(dp(56), dp(56)));
            TextView lb = text(IconCache.STYLE_NAMES[i], 11, MUTED, "sans-serif-medium");
            lb.setGravity(Gravity.CENTER);
            card.addView(lb, new LinearLayout.LayoutParams(dp(78), -2));
            card.setOnClickListener(v -> {
                sel[0] = st;
                paint.run();
                IconCache.setStyle(st);
                if (arcOn()) prefs.edit().putInt("arcIcons", 1).apply();
                applyColors();
                list.setAdapter(adapter);
                iconsChanged();
                if (dock != null) dock.requestLayout();
                toast("Íconos: " + IconCache.STYLE_NAMES[st]);
            });
            LinearLayout.LayoutParams cp = new LinearLayout.LayoutParams(-2, -2);
            cp.rightMargin = dp(10);
            row.addView(card, cp);
            frames.add(card);
            labels.add(lb);
            if (a != null) ui.postDelayed(() -> {
                try {
                    iv.setImageBitmap(IconCache.preview(a, dp(56), st));
                } catch (Throwable t) {
                    android.util.Log.e("Aura", "ícono de muestra", t);
                }
            }, 80L + i * 50L);
        }
        paint.run();
        hs.addView(row);
        return hs;
    }

    void buildLockSection(LinearLayout box) {
        box.addView(sheetRow("Pantalla de bloqueo de Aura", prefs.getBoolean("lockOn", false) ? "Activada" : "Desactivada", () -> {
            toggleLock();
            showHomeSheet();
        }));
        int ls = prefs.getInt("lockStyle", 0);
        box.addView(text("Toca para elegir · mantén presionado para verla en grande", 12, MUTED, "sans-serif"), lp(-2, -2, 0, 4, 0, 8));
        box.addView(gallery(LockStylesView.NAMES.length, this::previewLockThumb, LockStylesView.NAMES, ls, i -> {
            prefs.edit().putInt("lockStyle", i).apply();
            if (!prefs.getBoolean("lockOn", false)) toast("Elegida. Actívala arriba para usarla");
        }, i -> {
            prefs.edit().putInt("lockStyle", i).apply();
            previewLock(false);
        }));
        box.addView(sheetRow("Siempre visible (AOD)", AOD_NAMES[prefs.getInt("aodMode", 0)], this::pickAod));
        box.addView(sheetRow("Guía de desbloqueo (flechas y huella)", prefs.getBoolean("fpOn", true) ? "Visible" : "Oculta", () -> {
            prefs.edit().putBoolean("fpOn", !prefs.getBoolean("fpOn", true)).apply();
            showHomeSheet();
        }));
        box.addView(text("Color del bloqueo", 13, MUTED, "sans-serif-medium"), lp(-2, -2, 0, 10, 0, 6));
        HorizontalScrollView hs = new HorizontalScrollView(this);
        hs.setHorizontalScrollBarEnabled(false);
        final LinearLayout row = new LinearLayout(this);
        final int[] sw = new int[SW_ACCENT.length + 1];
        final int lsf = ls;
        sw[0] = LockStylesView.ACCENT[Math.min(ls, LockStylesView.ACCENT.length - 1)];
        for (int i = 0; i < SW_ACCENT.length; i++) sw[i + 1] = SW_ACCENT[i];
        for (int i = 0; i < sw.length; i++) {
            final int col = sw[i];
            View v = new View(this);
            LinearLayout.LayoutParams sp = new LinearLayout.LayoutParams(dp(34), dp(34));
            sp.rightMargin = dp(10);
            v.setOnClickListener(x -> {
                prefs.edit().putInt("la" + lsf, col).apply();
                paintSwatches(row, sw, col);
            });
            row.addView(v, sp);
        }
        paintSwatches(row, sw, prefs.getInt("la" + ls, sw[0]));
        hs.addView(row);
        box.addView(hs);
        box.addView(sheetRow("Ver la pantalla de bloqueo", "", () -> previewLock(false)));
        box.addView(sheetRow("Ver en modo siempre visible", "", () -> previewLock(true)));
        box.addView(text("Se muestra encima del bloqueo de Samsung: al deslizar hacia arriba te pide tu huella o PIN como siempre. "
                + "El modo siempre visible deja la pantalla encendida en negro con brillo mínimo, así que gasta algo de batería.", 11, FAINT, "sans-serif"), lp(-2, -2, 0, 8, 0, 0));
    }

    // ───────────────────────── animaciones ─────────────────────────

    void showFxSheet() {
        final LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(20), dp(8), dp(20), dp(4));
        final AmbientFxView pv = new AmbientFxView(this);
        FrameLayout pf = new FrameLayout(this);
        android.graphics.drawable.GradientDrawable gd = new android.graphics.drawable.GradientDrawable(
                android.graphics.drawable.GradientDrawable.Orientation.TOP_BOTTOM, new int[]{0xFF1B1530, 0xFF05060C});
        gd.setCornerRadius(dp(18));
        pf.setBackground(gd);
        pf.setClipToOutline(true);
        pf.addView(pv, new FrameLayout.LayoutParams(-1, -1));
        TextView hint = text("Toca aquí para ver la ráfaga", 11, FAINT, "sans-serif");
        FrameLayout.LayoutParams hl = new FrameLayout.LayoutParams(-2, -2, android.view.Gravity.BOTTOM | android.view.Gravity.CENTER_HORIZONTAL);
        hl.bottomMargin = dp(8);
        pf.addView(hint, hl);
        pf.setOnTouchListener((v, ev) -> {
            if (ev.getActionMasked() == MotionEvent.ACTION_DOWN) pv.burst(ev.getX(), ev.getY());
            return true;
        });
        box.addView(pf, new LinearLayout.LayoutParams(-1, dp(190)));
        final Runnable[] sync = new Runnable[1];
        sync[0] = () -> {
            pv.configure(prefs.getInt("fxSet", 0), prefs.getInt("fxAmount", 1), prefs.getBoolean("fxTap", true),
                    prefs.getString("fxEmojis", AmbientFxView.DEFAULT_EMOJIS));
            pv.setVisibility(View.VISIBLE);
            if (prefs.getInt("fxSet", 0) == 0) pv.setVisibility(View.VISIBLE);
            if (ambient != null) ambient.load(prefs, "fxHome");
        };
        box.addView(text("Efectos (puedes combinar varios)", 13, MUTED, "sans-serif-medium"), lp(-2, -2, 0, 14, 0, 6));
        final LinearLayout[] rows = {new LinearLayout(this), new LinearLayout(this), new LinearLayout(this)};
        final TextView[] chips = new TextView[AmbientFxView.N];
        final Runnable[] paint = new Runnable[1];
        paint[0] = () -> {
            int set = prefs.getInt("fxSet", 0);
            int acc = prefs.getInt("cAccent", 0xFFDDB8FF);
            for (int i = 0; i < chips.length; i++) {
                boolean on = (set & (1 << i)) != 0;
                android.graphics.drawable.GradientDrawable g = new android.graphics.drawable.GradientDrawable();
                g.setCornerRadius(dp(18));
                g.setColor(on ? (acc & 0xFFFFFF) | 0x44000000 : 0x1AFFFFFF);
                g.setStroke(dp(1), on ? acc : 0x22FFFFFF);
                chips[i].setBackground(g);
                chips[i].setTextColor(on ? TXT : MUTED);
            }
        };
        for (int i = 0; i < chips.length; i++) {
            final int k = i;
            TextView c = text(AmbientFxView.ICONS[i] + " " + AmbientFxView.NAMES[i], 13, TXT, "sans-serif-medium");
            c.setGravity(android.view.Gravity.CENTER);
            c.setPadding(dp(12), dp(8), dp(12), dp(8));
            chips[i] = c;
            c.setOnClickListener(v -> {
                prefs.edit().putInt("fxSet", prefs.getInt("fxSet", 0) ^ (1 << k)).apply();
                paint[0].run();
                sync[0].run();
            });
            LinearLayout.LayoutParams cp = new LinearLayout.LayoutParams(0, -2, 1f);
            cp.setMargins(dp(3), dp(3), dp(3), dp(3));
            rows[i / 3].addView(c, cp);
        }
        for (LinearLayout r : rows) box.addView(r, new LinearLayout.LayoutParams(-1, -2));
        paint[0].run();

        box.addView(text("Cantidad", 13, MUTED, "sans-serif-medium"), lp(-2, -2, 0, 14, 0, 6));
        final String[] an = {"Pocas", "Normal", "Muchas"};
        final TextView[] ac = new TextView[3];
        LinearLayout ar = new LinearLayout(this);
        final Runnable[] ap = new Runnable[1];
        ap[0] = () -> {
            int a = prefs.getInt("fxAmount", 1), acc = prefs.getInt("cAccent", 0xFFDDB8FF);
            for (int i = 0; i < 3; i++) {
                android.graphics.drawable.GradientDrawable g = new android.graphics.drawable.GradientDrawable();
                g.setCornerRadius(dp(18));
                g.setColor(i == a ? (acc & 0xFFFFFF) | 0x44000000 : 0x1AFFFFFF);
                g.setStroke(dp(1), i == a ? acc : 0x22FFFFFF);
                ac[i].setBackground(g);
            }
        };
        for (int i = 0; i < 3; i++) {
            final int k = i;
            TextView c = text(an[i], 13, TXT, "sans-serif-medium");
            c.setGravity(android.view.Gravity.CENTER);
            c.setPadding(dp(12), dp(8), dp(12), dp(8));
            ac[i] = c;
            c.setOnClickListener(v -> {
                prefs.edit().putInt("fxAmount", k).apply();
                ap[0].run();
                sync[0].run();
            });
            LinearLayout.LayoutParams cp = new LinearLayout.LayoutParams(0, -2, 1f);
            cp.setMargins(dp(3), 0, dp(3), 0);
            ar.addView(c, cp);
        }
        box.addView(ar, new LinearLayout.LayoutParams(-1, -2));
        ap[0].run();

        box.addView(text("Dónde se ven", 13, MUTED, "sans-serif-medium"), lp(-2, -2, 0, 14, 0, 4));
        final TextView[] wh = new TextView[3];
        wh[0] = text("", 14, TXT, "sans-serif");
        wh[1] = text("", 14, TXT, "sans-serif");
        wh[2] = text("", 14, TXT, "sans-serif");
        final Runnable[] wp = new Runnable[1];
        wp[0] = () -> {
            wh[0].setText("🔒  Pantalla de bloqueo: " + (prefs.getBoolean("fxLock", true) ? "sí" : "no"));
            wh[1].setText("🏠  Inicio: " + (prefs.getBoolean("fxHome", true) ? "sí" : "no"));
            wh[2].setText("👆  Ráfaga al tocar: " + (prefs.getBoolean("fxTap", true) ? "sí" : "no"));
        };
        final String[] wk = {"fxLock", "fxHome", "fxTap"};
        for (int i = 0; i < 3; i++) {
            final int k = i;
            wh[i].setPadding(0, dp(8), 0, dp(8));
            wh[i].setOnClickListener(v -> {
                prefs.edit().putBoolean(wk[k], !prefs.getBoolean(wk[k], true)).apply();
                wp[0].run();
                sync[0].run();
            });
            box.addView(wh[i]);
        }
        wp[0].run();

        box.addView(text("Emojis (para el efecto 😍 Emojis)", 13, MUTED, "sans-serif-medium"), lp(-2, -2, 0, 12, 0, 4));
        final android.widget.EditText ed = new android.widget.EditText(this);
        ed.setText(prefs.getString("fxEmojis", AmbientFxView.DEFAULT_EMOJIS));
        ed.setTextSize(20);
        ed.setTextColor(TXT);
        ed.setSingleLine(true);
        ed.setHint("Escribe tus emojis: 💖✨😍");
        ed.setHintTextColor(0x66FFFFFF);
        ed.addTextChangedListener(new android.text.TextWatcher() {
            public void beforeTextChanged(CharSequence a, int b, int c, int d2) {
            }

            public void onTextChanged(CharSequence a, int b, int c, int d2) {
            }

            public void afterTextChanged(android.text.Editable e) {
                prefs.edit().putString("fxEmojis", e.toString()).apply();
                sync[0].run();
            }
        });
        box.addView(ed, new LinearLayout.LayoutParams(-1, -2));
        sync[0].run();
        android.widget.ScrollView sv = new android.widget.ScrollView(this);
        sv.addView(box);
        new AlertDialog.Builder(this, Theme.dlg())
                .setTitle("Animaciones")
                .setView(sv)
                .setPositiveButton("Listo", null)
                .setNeutralButton("Apagar todas", (dlg, w) -> {
                    prefs.edit().putInt("fxSet", 0).apply();
                    if (ambient != null) ambient.load(prefs, "fxHome");
                })
                .show();
    }

    void pickStyleApp(final int slot, final Runnable after) {
        final int st = homeStyle();
        final List<AppInfo> l = new ArrayList<>(apps);
        String[] names = new String[l.size() + 2];
        names[0] = "↺ Predeterminada";
        names[1] = "📞 Teléfono";
        for (int i = 0; i < l.size(); i++) names[i + 2] = l.get(i).label;
        new AlertDialog.Builder(this, Theme.dlg())
                .setTitle("App para el acceso " + (slot + 1))
                .setItems(names, (dlg, w) -> {
                    if (w == 0) prefs.edit().remove(slotKey(st, slot)).apply();
                    else if (w == 1) prefs.edit().putString(slotKey(st, slot), "dial").apply();
                    else prefs.edit().putString(slotKey(st, slot), l.get(w - 2).pkg).apply();
                    panelAppCount = -1;
                    styleSlotsFor = -1;
                    refreshPanel();
                    if (after != null) after.run();
                }).show();
    }

    void resolvePanelSlots() {
        PanelHomeView.Slot[] out = new PanelHomeView.Slot[8];
        boolean[] isDefault = new boolean[8];
        List<String> used = new ArrayList<>();
        for (int i = 0; i < 8; i++) {
            out[i] = new PanelHomeView.Slot();
        }
        String[] res = resolveStylePkgs(0);
        for (int i = 0; i < 8; i++) {
            panelPkgs[i] = res[i];
        }
        int px = dp(24);
        for (int i = 0; i < 8; i++) {
            final PanelHomeView.Slot sl = out[i];
            String pkg = panelPkgs[i];
            sl.ok = pkg != null;
            final AppInfo a = pkg == null ? null : byPkg(pkg);
            sl.initial = a != null ? a.label : "dial".equals(pkg) ? "Teléfono" : "";
            int g = slotGlyphPref(i);
            if (g < 0) {
                int gg = drawnGlyph(pkg);
                g = gg >= 0 ? gg : 9;
            }
            if (g == 9 && a == null) g = "dial".equals(pkg) ? 7 : 8;
            sl.glyph = g;
            sl.pkg = pkg;
            sl.label = sl.initial;
            sl.cat = a != null ? a.category : -1;
            if (a != null) {
                IconCache.mono(a, px, bm -> {
                    sl.icon = bm;
                    sl.mono = IconCache.isMono(a, px);
                    if (panel != null) panel.invalidate();
                });
            }
        }
        panelSlots = out;
        panelAppCount = apps.size();
    }

    void refreshPanel() {
        refreshStyled();
        if (panel == null) return;
        if (panelAppCount != apps.size()) {
            resolvePanelSlots();
            panel.setSlots(panelSlots);
        }
        Date now = new Date();
        boolean h24 = DateFormat.is24HourFormat(this);
        String time = new SimpleDateFormat(h24 ? "HH:mm" : "hh:mm", ES).format(now);
        String day = new SimpleDateFormat("d", ES).format(now);
        String wd = new SimpleDateFormat("EEEE", ES).format(now).toLowerCase(ES);
        String mo = new SimpleDateFormat("MMMM", ES).format(now).toUpperCase(ES);
        boolean wOn = prefs.getBoolean("weatherOn", false)
                && checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED;
        String w = wOn && prefs.contains("wTemp") ? "Ahora " + prefs.getInt("wTemp", 0) + "°C" : "Toca para el clima";
        panel.setInfo(time, day, wd, mo, w, panelName());
        // música
        String title = null, artist = null;
        Bitmap art = null;
        long pos = -1, at = 0, dur = 0;
        float sp = 1f;
        boolean pl = false;
        if (controller != null) {
            MediaMetadata md = controller.getMetadata();
            if (md != null) {
                title = md.getString(MediaMetadata.METADATA_KEY_TITLE);
                if (title == null) title = md.getString(MediaMetadata.METADATA_KEY_DISPLAY_TITLE);
                artist = md.getString(MediaMetadata.METADATA_KEY_ARTIST);
                if (artist == null) artist = md.getString(MediaMetadata.METADATA_KEY_DISPLAY_SUBTITLE);
                art = md.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART);
                if (art == null) art = md.getBitmap(MediaMetadata.METADATA_KEY_ART);
                dur = md.getLong(MediaMetadata.METADATA_KEY_DURATION);
            }
            android.media.session.PlaybackState ps = controller.getPlaybackState();
            if (ps != null) {
                pos = ps.getPosition();
                at = ps.getLastPositionUpdateTime();
                sp = ps.getPlaybackSpeed();
            }
            pl = isPlaying();
        }
        panel.setMedia(title, artist, "", pl, art, pos, at, sp, dur);
        if (panelEq != null) {
            panelEq.setPlaying(pl);
            panelEq.setTint(cAccent());
            panelEq.setTopColor(cFg());
        }
    }

    void buildPanel() {
        panel = new PanelHomeView(this);
        homeListener = new PanelHomeView.Listener() {
            @Override
            public void onSlot(int i) {
                String p = homeStyle() == 0 ? panelPkgs[i] : stylePkgs[i];
                if (p == null) {
                    toast("Mantén presionado para elegir una app");
                } else if ("dial".equals(p)) {
                    safeStart(new Intent(Intent.ACTION_DIAL));
                } else launchPackage(p, null);
            }

            @Override
            public void onSlotLong(int i) {
                if (homeStyle() == 0) pickPanelApp(i);
                else showFaceEditor(i);
            }

            @Override
            public void onWidgetLong(int idx) {
                if (homeStyle() == 48) editTask(idx);
                else glassWidgetMenu(idx);
            }

            @Override
            public void onName() {
                Intent g = getPackageManager().getLaunchIntentForPackage("com.google.android.googlequicksearchbox");
                if (g != null) safeStart(g);
                else say(panelName().isEmpty() ? "¡Hola! 👋" : "¡Hola, " + panelName() + "! 👋", 2600);
            }

            @Override
            public void onNameLong() {
                askPanelName();
            }

            @Override
            public void onSearch() {
                openDrawer();
                ui.postDelayed(() -> showSearch(true), 380);
            }

            @Override
            public void onWeather() {
                if (prefs.getBoolean("weatherOn", false)) fetchWeather(true);
                else enableWeather();
            }

            @Override
            public void onTitle() {
                openMusicApp();
            }

            @Override
            public void onArt() {
                String mp = MediaListener.musicPackage(MainActivity.this);
                if (controller != null && controller.getPackageName().equals(mp)) openPlayerApp();
                else openMusicApp();
            }

            @Override
            public void onMedia(int what) {
                if (controller == null) {
                    openMusicApp();
                    return;
                }
                MediaController.TransportControls tc = controller.getTransportControls();
                if (what == 0) tc.skipToPrevious();
                else if (what == 2) tc.skipToNext();
                else if (isPlaying()) tc.pause();
                else tc.play();
            }

            @Override
            public void onSeek(float frac) {
                if (controller == null || controller.getMetadata() == null) return;
                long dur = controller.getMetadata().getLong(MediaMetadata.METADATA_KEY_DURATION);
                if (dur > 0) controller.getTransportControls().seekTo((long) (dur * frac));
            }

            @Override
            public void onLong() {
                showHomeSheet();
            }

            @Override
            public void onBattery() {
                openBattery();
            }

            @Override
            public void onClock() {
                openAlarms();
            }

            @Override
            public void onApps() {
                openDrawer();
            }

            @Override
            public void onSystem(int what) {
                Intent si;
                if (what == 0) si = new Intent(Build.VERSION.SDK_INT >= 29 ? Settings.Panel.ACTION_VOLUME : Settings.ACTION_SOUND_SETTINGS);
                else if (what == 1) {
                    try {
                        Intent wi = new Intent(Settings.Panel.ACTION_WIFI).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                        startActivity(wi);
                        return;
                    } catch (Exception e) {
                        si = new Intent(Settings.ACTION_WIFI_SETTINGS);
                    }
                }
                else if (what == 2) si = new Intent(Settings.ACTION_AIRPLANE_MODE_SETTINGS);
                else si = new Intent(Settings.ACTION_BLUETOOTH_SETTINGS);
                safeStart(si);
            }

            @Override
            public void onCalendar() {
                Intent ci = new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_APP_CALENDAR);
                safeStart(ci);
            }

            @Override
            public void onVolume(float frac) {
                try {
                    AudioManager au = (AudioManager) getSystemService(AUDIO_SERVICE);
                    int mx = au.getStreamMaxVolume(AudioManager.STREAM_MUSIC);
                    au.setStreamVolume(AudioManager.STREAM_MUSIC, Math.round(frac * mx), AudioManager.FLAG_SHOW_UI);
                } catch (Exception ignored) {
                }
                refreshPanel();
            }

            @Override
            public void onLetter(char l) {
                openDrawer();
                if (l == '*') return;
                String k = String.valueOf(l);
                if (arcOn() && arcDrawer != null) ui.postDelayed(() -> arcDrawer.jumpToLetter(k), 120);
                else {
                    Integer pos = sectionPos.get(k);
                    if (pos != null) list.setSelectionFromTop(pos, 0);
                }
            }

            @Override
            public void onFeed() {
                openFeed();
            }

            @Override
            public void onVoice() {
                startVoice();
            }
        };
        panel.setListener(homeListener);
        pager.addView(panel, new FrameLayout.LayoutParams(-1, -1));
        styled = new HomeStylesView(this);
        styled.setListener(homeListener);
        styled.setVisibility(View.GONE);
        pager.addView(styled, new FrameLayout.LayoutParams(-1, -1));
        // el primer estilo va sin ecualizador (panelEq queda en null)
    }

    // ───────────────────────── cajón en rueda y colores ─────────────────────────

    boolean arcOn() {
        return drawerMode() == 0;
    }

    static final String[] DRAWER_NAMES = {"Rueda", "Lista", "Cursiva", "Circular"};

    /** 0 rueda, 1 lista clásica, 2 lista vertical en cursiva, 3 circular tipo reloj. */
    int drawerMode() {
        int m = prefs.getInt("drawerMode", -1);
        if (m < 0 || m > 3) m = prefs.getBoolean("arcDrawer", true) ? 0 : 1;
        return m;
    }

    void setDrawerMode(int m) {
        prefs.edit().putInt("drawerMode", m).putBoolean("arcDrawer", m == 0).apply();
        applyDrawerStyle();
    }

    /** Difumina el fondo de pantalla del sistema detrás del cajón (Android 12+, si el teléfono lo permite). */
    void windowBlur(boolean on) {
        if (Build.VERSION.SDK_INT < 31) return;
        try {
            android.view.WindowManager wm = getWindowManager();
            if (on && !wm.isCrossWindowBlurEnabled()) return;
            final android.view.Window w = getWindow();
            final int to = on ? dp(46) : 0;
            final int from = on ? 0 : dp(46);
            android.animation.ValueAnimator va = android.animation.ValueAnimator.ofInt(from, to);
            va.setDuration(on ? 360 : 220);
            va.setInterpolator(new DecelerateInterpolator(1.8f));
            va.addUpdateListener(a -> {
                try {
                    w.setBackgroundBlurRadius((Integer) a.getAnimatedValue());
                } catch (Throwable ignored) {
                }
            });
            va.start();
        } catch (Throwable ignored) {
        }
    }

    /** Desde la lista en cursiva o la esfera: abre la búsqueda de la lista clásica encima, y vuelve al cerrar. */
    void peekListSearch() {
        drawerListPeek = true;
        for (final View dv : new View[]{cursiveDrawer, orbitDrawer})
            if (dv != null && dv.getVisibility() == View.VISIBLE)
                dv.animate().alpha(0f).setDuration(160).withEndAction(() -> {
                    dv.setVisibility(View.GONE);
                    dv.setAlpha(1f);
                }).start();
        drawer.setBackgroundColor(drawerBgColor());
        drawerContent.setVisibility(View.VISIBLE);
        drawerContent.setAlpha(0f);
        drawerContent.setTranslationY(dp(40));
        drawerContent.animate().alpha(1f).translationY(0).setDuration(320).setInterpolator(new DecelerateInterpolator(2.2f)).start();
        showSearch(true);
    }

    void endListPeek() {
        drawerListPeek = false;
        applyDrawerStyle();
    }

    int cAccent() {
        return prefs.getInt("cAccent", 0xFFDDB8FF);
    }

    int cBg() {
        return prefs.getInt("cBg", 0xFF000000);
    }

    int cSide() {
        return prefs.getInt("cSide", 0xFF3E444B);
    }

    int cFg() {
        return prefs.getInt("cFg", 0xFFFFFFFF);
    }

    /** Texto de ajustes y hojas: tu color en modo oscuro, tinta oscura en modo claro. */
    int uiFg() {
        return Theme.light ? Theme.txt() : cFg();
    }

    void applyColors() {
        if (panel != null) panel.setColors(cBg(), cSide(), cFg(), cAccent());
        if (panelEq != null) {
            panelEq.setTint(cAccent());
            panelEq.setTopColor(cFg());
        }
        if (arcDrawer != null) {
            arcDrawer.setColors(cAccent(), cFg(), cBg());
            arcDrawer.setIconMode(prefs.getInt("arcIcons", 0));
        }
        if (drawer != null && arcOn()) drawer.setBackgroundColor((cBg() & 0x00FFFFFF) | 0xF7000000);
        if (drawerTitle != null && arcOn()) drawerTitle.setTextColor(cFg());
    }

    void applyDrawerStyle() {
        boolean a = arcOn();
        int dm = drawerMode();
        if (arcDrawer != null) arcDrawer.setVisibility(a ? View.VISIBLE : View.GONE);
        if (cursiveDrawer != null) {
            cursiveDrawer.animate().cancel();
            cursiveDrawer.setAlpha(1f);
            cursiveDrawer.applyTheme();
            cursiveDrawer.setVisibility(dm == 2 ? View.VISIBLE : View.GONE);
        }
        if (orbitDrawer != null) {
            orbitDrawer.animate().cancel();
            orbitDrawer.setAlpha(1f);
            orbitDrawer.applyTheme();
            orbitDrawer.setVisibility(dm == 3 ? View.VISIBLE : View.GONE);
        }
        if (drawerContent != null) {
            drawerContent.setAlpha(1f);
            drawerContent.setVisibility(dm >= 2 ? View.GONE : View.VISIBLE);
        }
        if (listWrapRef != null) listWrapRef.setVisibility(a ? View.GONE : View.VISIBLE);
        if (searchGlyph != null) searchGlyph.setVisibility(a ? View.GONE : View.VISIBLE);
        if (searchLink != null) searchLink.setVisibility(a ? View.VISIBLE : View.GONE);
        if (drawerTitle != null) {
            drawerTitle.setText(a ? "Elige\ntu app" : "Apps");
            drawerTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, a ? 30 : 32);
            drawerTitle.setTypeface(Typeface.create(a ? "sans-serif" : "sans-serif-light", a ? Typeface.BOLD : Typeface.NORMAL));
            drawerTitle.setLineSpacing(0, a ? 0.92f : 1f);
            drawerTitle.setTextColor(a ? cFg() : TXT);
        }
        if (countTv != null) {
            countTv.setTextSize(TypedValue.COMPLEX_UNIT_SP, a ? 13 : 12);
            countTv.setTypeface(Typeface.create(a ? "sans-serif" : "sans-serif-medium", Typeface.NORMAL));
            if (a) countTv.setPadding(0, dp(8), 0, 0);
            else countTv.setPadding(0, 0, 0, 0);
            if (apps != null) countTv.setText(apps.size() + (a ? " apps · desliza o arrastra\nsobre el arco para ir rápido" : " apps"));
        }
        if (drawerHead != null) {
            ViewGroup.MarginLayoutParams hp = (ViewGroup.MarginLayoutParams) drawerHead.getLayoutParams();
            if (hp != null) {
                hp.topMargin = a ? dp(26) : 0;
                drawerHead.setLayoutParams(hp);
            }
        }
        if (drawer != null && !a) drawer.setBackgroundColor(drawerBgColor());
        applyColors();
        if (drawer != null && dm >= 2) drawer.setBackgroundColor(dm == 2 ? (Theme.light ? 0x4DF4F6FA : 0x38000000) : (Theme.light ? 0xB3F2F4F8 : 0xCC05070B));
        if (arcDrawer != null && (a || dm >= 2)) rebuildRows();
    }

    void placeArcTitle() {
        if (arcDrawer == null || titleColRef == null || titleColRef.getWidth() == 0) return;
        int[] t = new int[2], v = new int[2];
        titleColRef.getLocationInWindow(t);
        arcDrawer.getLocationInWindow(v);
        float right = t[0] - v[0];
        if (drawerTitle != null) right += Math.max(drawerTitle.getWidth(), countTv.getWidth());
        float bottom = t[1] - v[1] + titleColRef.getHeight();
        arcDrawer.setTitleBox(right, bottom);
    }

    static final int[] SW_ACCENT = {0xFFDDB8FF, 0xFFB9A4FF, 0xFF8EC5FF, 0xFF7AF0D0, 0xFFB8F27A, 0xFFFFE07A, 0xFFFFB27A, 0xFFFF8FA8, 0xFFFFFFFF};
    static final int[] SW_BG = {0xFF000000, 0xFF0E0F12, 0xFF16131C, 0xFF0F1620, 0xFF101A15, 0xFF1C1412, 0xFF1E1E22, 0xFF26222E, 0xFFEDEDF0};
    static final int[] SW_SIDE = {0xFF3E444B, 0xFF2A2D33, 0xFF4A4458, 0xFF2F4058, 0xFF36493E, 0xFF5A4038, 0xFF6A6F78, 0xFFDDB8FF, 0xFFF2F2F4};
    static final int[] SW_FG = {0xFFFFFFFF, 0xFFE8E6F0, 0xFFDDB8FF, 0xFFBFE3FF, 0xFFCFF5DC, 0xFFFFE9C2, 0xFF9AA0AA, 0xFF2A2A30, 0xFF000000};

    void showColors() {
        final LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(20), dp(8), dp(20), dp(4));
        buildColorRows(box);
        new AlertDialog.Builder(this, Theme.dlg())
                .setTitle("Colores")
                .setView(box)
                .setPositiveButton("Listo", null)
                .setNeutralButton("Restablecer", (dlg, w) -> {
                    prefs.edit().remove("cAccent").remove("cBg").remove("cSide").remove("cFg").apply();
                    applyColors();
                })
                .show();
    }

    void buildColorRows(final LinearLayout box) {
        final String[] keys = {"cAccent", "cBg", "cSide", "cFg"};
        final String[] names = {"Acento (selección y botones)", "Fondo", "Barra lateral", "Texto e íconos"};
        final int[][] sets = {SW_ACCENT, SW_BG, SW_SIDE, SW_FG};
        final int[] defs = {0xFFDDB8FF, 0xFF000000, 0xFF3E444B, 0xFFFFFFFF};
        for (int k = 0; k < 4; k++) {
            final int kk = k;
            box.addView(text(names[k], 13, MUTED, "sans-serif-medium"), lp(-2, -2, 0, k == 0 ? 4 : 16, 0, 6));
            HorizontalScrollView hs = new HorizontalScrollView(this);
            hs.setHorizontalScrollBarEnabled(false);
            final LinearLayout row = new LinearLayout(this);
            for (int i = 0; i < sets[k].length; i++) {
                final int col = sets[k][i];
                View sw = new View(this);
                LinearLayout.LayoutParams sp = new LinearLayout.LayoutParams(dp(34), dp(34));
                sp.rightMargin = dp(10);
                sw.setOnClickListener(v -> {
                    prefs.edit().putInt(keys[kk], col).apply();
                    paintSwatches(row, sets[kk], col);
                    applyColors();
                });
                row.addView(sw, sp);
            }
            paintSwatches(row, sets[k], prefs.getInt(keys[k], defs[k]));
            hs.addView(row);
            box.addView(hs);
        }
    }

    void paintSwatches(LinearLayout row, int[] cols, int sel) {
        for (int i = 0; i < row.getChildCount(); i++) {
            GradientDrawable g = new GradientDrawable();
            g.setShape(GradientDrawable.OVAL);
            g.setColor(cols[i]);
            boolean on = (cols[i] | 0xFF000000) == (sel | 0xFF000000);
            g.setStroke(dp(on ? 3 : 1), on ? 0xFFFFFFFF : 0x44FFFFFF);
            row.getChildAt(i).setBackground(g);
        }
    }

    void placePanelEq() {
        if (panelEq == null || panel == null) return;
        RectF e = panel.eqRect;
        FrameLayout.LayoutParams lp = (FrameLayout.LayoutParams) panelEq.getLayoutParams();
        int w = Math.max(1, Math.round(e.width())), h = Math.max(1, Math.round(e.height()));
        if (lp.width == w && lp.height == h && lp.leftMargin == Math.round(e.left) && lp.topMargin == Math.round(e.top)) return;
        lp.width = w;
        lp.height = h;
        lp.gravity = Gravity.TOP | Gravity.START;
        lp.leftMargin = Math.round(e.left);
        lp.topMargin = Math.round(e.top);
        panelEq.setLayoutParams(lp);
    }

    /** Hoja "Personalizar inicio": colores, accesos del panel, sus íconos, nombre y más. */
    void secStyle(LinearLayout box) {
        TextView sh = text("Estilo de inicio · toca una pantalla para usarla", 12.5f, MUTED, "sans-serif");
        sh.setTag("srch:estilo de inicio pantalla diseño skin tema");
        box.addView(sh, lp(-2, -2, 0, 0, 0, 8));
        final int[] vis = visibleStyles();
        final String[] vn = new String[vis.length];
        int selV = -1;
        for (int k = 0; k < vis.length; k++) {
            vn[k] = STYLE_NAMES[vis[k]];
            if (panelOn() && vis[k] == homeStyle()) selV = k;
        }
        box.addView(gallery(vis.length, k -> previewHome(vis[k]), vn, selV, k -> {
            boolean prevP = panelOn();
            int prevS = homeStyle();
            applyStyleChoice(true, vis[k]);
            showStyleUndo(STYLE_NAMES[vis[k]], prevP, prevS);
        }, null));
        box.addView(sheetRow(panelOn() ? "Usar el inicio clásico" : "Inicio clásico (en uso)", "", () -> {
            if (!panelOn()) return;
            boolean prevP = panelOn();
            int prevS = homeStyle();
            applyStyleChoice(false, prevS);
            showStyleUndo("Clásico", prevP, prevS);
            showHomeSheet();
        }));

    }

    void secColors(LinearLayout box) {
        final int cst = homeStyle();
        if (cst == 0 || !panelOn()) buildColorRows(box);
        else {
            box.addView(text("Color del estilo", 13, MUTED, "sans-serif-medium"), lp(-2, -2, 0, 4, 0, 6));
            HorizontalScrollView hs = new HorizontalScrollView(this);
            hs.setHorizontalScrollBarEnabled(false);
            final LinearLayout row = new LinearLayout(this);
            final int[] sw = new int[SW_ACCENT.length + 1];
            sw[0] = STYLE_ACCENT[cst];
            for (int i = 0; i < SW_ACCENT.length; i++) sw[i + 1] = SW_ACCENT[i];
            for (int i = 0; i < sw.length; i++) {
                final int col = sw[i];
                View v = new View(this);
                LinearLayout.LayoutParams sp = new LinearLayout.LayoutParams(dp(34), dp(34));
                sp.rightMargin = dp(10);
                v.setOnClickListener(x -> {
                    prefs.edit().putInt("sa" + cst, col).apply();
                    prevEpoch++;
                    paintSwatches(row, sw, col);
                    refreshStyled();
                });
                row.addView(v, sp);
            }
            paintSwatches(row, sw, styleAccent(cst));
            hs.addView(row);
            box.addView(hs);
            box.addView(text("Los colores de fondo vienen del diseño de cada estilo; el panel admite fondo, barra y texto.", 11, FAINT, "sans-serif"), lp(-2, -2, 0, 8, 0, 0));
        }

    }

    void secSlots(LinearLayout box) {
        final boolean isPanel = homeStyle() == 0;
        if (!isPanel && panelOn()) box.addView(sheetRow("Editar íconos de esta carátula", "Tamaño, aspecto, paquetes de otras apps y un ícono por acceso", () -> {
            if (homeSheet != null) homeSheet.dismiss();
            ui.postDelayed(() -> showFaceEditor(0), 200);
        }));
        if (isPanel && panelAppCount != apps.size()) resolvePanelSlots();
        if (!isPanel && (styleSlotsFor != homeStyle() || styleAppCount != apps.size())) resolveStyleSlots();
        for (int i = 0; i < slotsOf(homeStyle()); i++) {
            final int k = i;
            String p = isPanel ? panelPkgs[i] : stylePkgs[i];
            AppInfo a = p == null ? null : byPkg(p);
            String name = a != null ? a.label : "dial".equals(p) ? "Teléfono" : "Vacío";
            int g = slotGlyphPref(i);
            String gn = g < 0 ? "Automático" : GLYPH_NAMES[g + 1];
            LinearLayout row = new LinearLayout(this);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(0, dp(6), 0, dp(6));
            LinearLayout col = new LinearLayout(this);
            col.setOrientation(LinearLayout.VERTICAL);
            col.addView(text((i + 1) + "  ·  " + name, 15, TXT, "sans-serif"));
            if (isPanel) col.addView(text("Ícono: " + gn, 12, MUTED, "sans-serif"));
            row.addView(col, new LinearLayout.LayoutParams(0, -2, 1));
            TextView bApp = sheetChip("App");
            bApp.setOnClickListener(v -> {
                if (isPanel) pickPanelApp(k, this::showHomeSheet);
                else pickStyleApp(k, this::showHomeSheet);
            });
            row.addView(bApp);
            if (isPanel) {
                TextView bIc = sheetChip("Ícono");
                bIc.setOnClickListener(v -> pickSlotGlyph(k));
                row.addView(bIc, lp(-2, -2, 8, 0, 0, 0));
            }
            box.addView(row);
        }

    }

    void secAppIcons(LinearLayout box) {
        box.addView(sheetRow("Pantalla de apps", DRAWER_NAMES[drawerMode()], () -> {
            setDrawerMode((drawerMode() + 1) % 4);
            showHomeSheet();
        }));
        if (arcOn()) box.addView(sheetRow("Íconos en la rueda", prefs.getInt("arcIcons", 0) == 0 ? "Línea blanca" : "Con estilo (" + IconCache.STYLE_NAMES[IconCache.style] + ")", () -> {
            prefs.edit().putInt("arcIcons", prefs.getInt("arcIcons", 0) == 0 ? 1 : 0).apply();
            applyColors();
            showHomeSheet();
        }));
        box.addView(text("Estilo de los íconos", 13, MUTED, "sans-serif-medium"), lp(-2, -2, 0, 10, 0, 8));
        box.addView(iconGallery());
        box.addView(sheetRow("Estudio de íconos (tamaño, forma, nombres)", "", () -> {
            if (homeSheet != null) homeSheet.dismiss();
            showIconStudio();
        }));

    }

    /** Los antiguos "Personalizar inicio" y "Ajustes" ahora son una sola pantalla. */
    void showHomeSheet() {
        if (homeSheet != null && homeSheet.isShowing()) refreshSettings();
        else showSettings();
    }

    String musicName() {
        String mp = MediaListener.musicPackage(this);
        AppInfo a = mp == null ? null : byPkg(mp);
        return a == null ? "Elegir" : a.label;
    }

    TextView sheetHead(String t) {
        TextView v = text(t, 11, cAccent(), "sans-serif-medium");
        v.setLetterSpacing(0.16f);
        v.setPadding(0, dp(22), 0, dp(8));
        return v;
    }

    TextView sheetChip(String t) {
        TextView v = text(t, 13, 0xFF141418, "sans-serif-medium");
        v.setPadding(dp(14), dp(7), dp(14), dp(7));
        GradientDrawable g = new GradientDrawable();
        g.setColor(cAccent());
        g.setCornerRadius(dp(16));
        v.setBackground(g);
        return v;
    }

    LinearLayout sheetRow(String title, String value, Runnable r) {
        LinearLayout row = new LinearLayout(this);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(0, dp(15), 0, dp(15));
        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.addView(text(title, 17, TXT, "sans-serif"));
        if (value != null && !value.isEmpty()) col.addView(text(value, 14, MUTED, "sans-serif"), lp(-1, -2, 0, 2, 0, 0));
        row.addView(col, new LinearLayout.LayoutParams(0, -2, 1));
        row.setTag("srch:" + (title + " " + value).toLowerCase(ES));
        row.setOnClickListener(v -> {
            v.performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK);
            r.run();
        });
        return row;
    }

    void pickSlotGlyph(final int slot) {
        new AlertDialog.Builder(this, Theme.dlg())
                .setTitle("Ícono del acceso " + (slot + 1))
                .setItems(GLYPH_NAMES, (dlg, w) -> {
                    if (w == 0) prefs.edit().remove("pglyph" + slot).apply();
                    else prefs.edit().putInt("pglyph" + slot, w - 1).apply();
                    panelAppCount = -1;
                    refreshPanel();
                    showHomeSheet();
                }).show();
    }

    void pickPanelApp(final int slot) {
        pickPanelApp(slot, null);
    }

    void pickPanelApp(final int slot, final Runnable after) {
        final List<AppInfo> l = new ArrayList<>(apps);
        String[] names = new String[l.size() + 1];
        names[0] = "↺ Original";
        for (int i = 0; i < l.size(); i++) names[i + 1] = l.get(i).label;
        new AlertDialog.Builder(this, Theme.dlg())
                .setTitle("App para este acceso")
                .setItems(names, (dlg, w) -> {
                    if (w == 0) prefs.edit().remove("pslot" + slot).apply();
                    else prefs.edit().putString("pslot" + slot, l.get(w - 1).pkg).apply();
                    panelAppCount = -1;
                    refreshPanel();
                    if (after != null) after.run();
                }).show();
    }

    /** Nombre de la persona (vacío si aún no lo ha dicho). */
    String panelName() {
        return prefs.getString("panelName", "").trim();
    }

    /** Primera vez: Auri pregunta cómo te llamas. */
    void maybeAskName() {
        if (isFinishing() || isDestroyed() || prefs.getBoolean("askedName", false)) return;
        prefs.edit().putBoolean("askedName", true).apply();
        if (!panelName().isEmpty()) return;
        final EditText et = new EditText(this);
        et.setHint("Tu nombre");
        et.setSingleLine(true);
        et.setInputType(android.text.InputType.TYPE_CLASS_TEXT | android.text.InputType.TYPE_TEXT_FLAG_CAP_WORDS);
        et.setPadding(dp(24), dp(12), dp(24), dp(12));
        new AlertDialog.Builder(this, Theme.dlg())
                .setTitle("¡Hola! Soy Auri. ¿Cómo te llamas?")
                .setMessage("Lo uso para saludarte. Puedes cambiarlo en Ajustes.")
                .setView(et)
                .setPositiveButton("Guardar", (dlg, w) -> {
                    String t = et.getText().toString().trim();
                    if (t.isEmpty()) return;
                    prefs.edit().putString("panelName", t).apply();
                    refreshPanel();
                    if (homeIsland != null) homeIsland.greet();
                })
                .setNegativeButton("Ahora no", null)
                .show();
    }

    void askPanelName() {
        final EditText et = new EditText(this);
        et.setText(panelName());
        et.setSingleLine(true);
        et.setPadding(dp(24), dp(12), dp(24), dp(12));
        new AlertDialog.Builder(this, Theme.dlg())
                .setTitle("Nombre en la barra lateral")
                .setView(et)
                .setPositiveButton("Guardar", (dlg, w) -> {
                    String t = et.getText().toString().trim();
                    prefs.edit().putString("panelName", t).apply();
                    refreshPanel();
                    if (homeSheet != null && homeSheet.isShowing()) showHomeSheet();
                })
                .setNegativeButton("Cancelar", null)
                .show();
    }

    void applyHomeLayout() {
        boolean sk = sketchHome();
        boolean pm = panelOn();
        boolean st0 = homeStyle() == 0;
        if (panel != null) panel.setVisibility(pm && st0 ? View.VISIBLE : View.GONE);
        if (styled != null) styled.setVisibility(pm && !st0 ? View.VISIBLE : View.GONE);
        if (pm) {
            setPage(0, false);
            if (lowBar != null) lowBar.setVisibility(View.GONE);
            if (soundBars != null) soundBars.setVisibility(View.GONE);
        }
        if (dotsRow != null) dotsRow.setVisibility(pm ? View.GONE : View.VISIBLE);
        if (root != null) root.requestApplyInsets();
        applyColors();
        if (page1Scroll != null) page1Scroll.setVisibility(pm ? View.GONE : View.VISIBLE);
        refreshPanel();
        // abajo siempre va Claude (la búsqueda de apps está en el cajón: desliza hacia arriba)
        if (aiBar != null) aiBar.setVisibility(pm ? View.GONE : View.VISIBLE);
        if (searchPill != null) searchPill.setVisibility(View.GONE);
        if (circles != null) circles.setVisibility(sk && mode != MODE_FOCUS ? View.VISIBLE : View.GONE);
        if (sysCard != null) sysCard.setVisibility(!sk && mode != MODE_FOCUS ? View.VISIBLE : View.GONE);
        if (statsTv != null) statsTv.setVisibility(View.GONE);
        if (tGear != null) tGear.setAlpha(sk ? 0.7f : 0.55f);
        renderFavs();
        updateMusicChip();
        applyEdgePadding(false);
        syncChrome();
        syncPet();
    }

    // ───────────────────────── widgets estilo Pixel ─────────────────────────

    PixelWidgetsView widgets;

    /** Colores tonales Material You del sistema (Android 12+) o derivados del fondo. */
    void applyWidgetPalette(int wallPrimary) {
        if (widgets == null) return;
        if (Build.VERSION.SDK_INT >= 31) {
            try {
                widgets.setPalette(
                        (getColor(android.R.color.system_neutral1_800) & 0x00FFFFFF) | 0xF2000000,
                        getColor(android.R.color.system_accent2_700),
                        getColor(android.R.color.system_neutral1_50),
                        getColor(android.R.color.system_neutral2_200),
                        getColor(android.R.color.system_accent1_200),
                        getColor(android.R.color.system_accent1_800));
                return;
            } catch (Exception ignored) {
            }
        }
        int base = wallPrimary;
        widgets.setPalette(
                (AuriPainter.mix(0xFF15171C, base, 0.12f) & 0x00FFFFFF) | 0xF2000000,
                AuriPainter.mix(0xFF2A2E38, base, 0.35f),
                0xFFE9ECF3,
                0xB3C6CBD6,
                AuriPainter.mix(0xFFFFFFFF, base, 0.45f),
                AuriPainter.mix(0xFF101318, base, 0.3f));
    }

    void updateWidgetMedia() {
        if (widgets == null) return;
        if (controller == null) {
            widgets.setMedia(null, null, false, null);
            refreshPanel();
            return;
        }
        MediaMetadata md = controller.getMetadata();
        String title = null, artist = null;
        Bitmap art = null;
        if (md != null) {
            title = md.getString(MediaMetadata.METADATA_KEY_TITLE);
            if (title == null) title = md.getString(MediaMetadata.METADATA_KEY_DISPLAY_TITLE);
            artist = md.getString(MediaMetadata.METADATA_KEY_ARTIST);
            if (artist == null) artist = md.getString(MediaMetadata.METADATA_KEY_DISPLAY_SUBTITLE);
            art = md.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART);
            if (art == null) art = md.getBitmap(MediaMetadata.METADATA_KEY_ART);
        }
        if (title == null || title.isEmpty()) title = appLabel(controller.getPackageName());
        widgets.setMedia(title, artist, isPlaying(), art);
        refreshPanel();
    }

    void widgetMedia(int what) {
        if (controller == null) {
            openMusicApp();
            return;
        }
        MediaController.TransportControls tc = controller.getTransportControls();
        if (what == 2) tc.skipToNext();
        else if (isPlaying()) tc.pause();
        else tc.play();
    }

    void updateAudioName() {
        if (widgets == null) return;
        String name = null;
        try {
            AudioManager am = (AudioManager) getSystemService(AUDIO_SERVICE);
            for (android.media.AudioDeviceInfo d : am.getDevices(AudioManager.GET_DEVICES_OUTPUTS)) {
                if (!MediaListener.isHeadphone(d.getType())) continue;
                CharSequence pn = d.getProductName();
                name = pn != null && pn.length() > 0 ? pn.toString() : "Audífonos";
                break;
            }
        } catch (Exception ignored) {
        }
        widgets.setAudioDevice(name);
    }

    // ───────────────────────── clima (Open-Meteo, sin clave) ─────────────────────────

    void enableWeather() {
        if (checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            toast("Ubicación aproximada: solo para el clima del widget");
            requestPermissions(new String[]{Manifest.permission.ACCESS_COARSE_LOCATION}, REQ_LOC);
            return;
        }
        prefs.edit().putBoolean("weatherOn", true).apply();
        fetchWeather(true);
    }

    void fetchWeather(boolean force) {
        if (widgets == null) return;
        boolean on = prefs.getBoolean("weatherOn", false)
                && checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED;
        if (!on) {
            widgets.setWeather(true, Integer.MIN_VALUE, -1, null);
            refreshPanel();
            return;
        }
        long last = prefs.getLong("wAt", 0);
        if (prefs.contains("wTemp"))
            widgets.setWeather(false, prefs.getInt("wTemp", 0), prefs.getInt("wCode", 0), weatherDesc(prefs.getInt("wCode", 0)));
        else widgets.setWeather(false, Integer.MIN_VALUE, -1, null);
        refreshPanel();
        if (!force && System.currentTimeMillis() - last < 30 * 60_000L) return;
        android.location.LocationManager lm = (android.location.LocationManager) getSystemService(LOCATION_SERVICE);
        android.location.Location best = null;
        try {
            for (String pr : lm.getProviders(true)) {
                android.location.Location l = lm.getLastKnownLocation(pr);
                if (l != null && (best == null || l.getTime() > best.getTime())) best = l;
            }
        } catch (SecurityException ignored) {
        }
        if (best != null) loadWeather(best.getLatitude(), best.getLongitude());
        else if (Build.VERSION.SDK_INT >= 30) {
            try {
                lm.getCurrentLocation(android.location.LocationManager.NETWORK_PROVIDER, null, getMainExecutor(), l -> {
                    if (l != null) loadWeather(l.getLatitude(), l.getLongitude());
                });
            } catch (Exception ignored) {
            }
        }
    }

    void loadWeather(double lat, double lon) {
        bg.execute(() -> {
            java.net.HttpURLConnection con = null;
            try {
                java.net.URL u = new java.net.URL(String.format(java.util.Locale.US,
                        "https://api.open-meteo.com/v1/forecast?latitude=%.3f&longitude=%.3f&current=temperature_2m,weather_code,relative_humidity_2m,wind_speed_10m"
                                + "&daily=temperature_2m_max,temperature_2m_min,weather_code&forecast_days=5&timezone=auto", lat, lon));
                con = (java.net.HttpURLConnection) u.openConnection();
                con.setConnectTimeout(8000);
                con.setReadTimeout(8000);
                java.io.InputStream in = con.getInputStream();
                java.io.ByteArrayOutputStream bo = new java.io.ByteArrayOutputStream();
                byte[] buf = new byte[4096];
                int n;
                while ((n = in.read(buf)) > 0) bo.write(buf, 0, n);
                in.close();
                org.json.JSONObject all = new org.json.JSONObject(bo.toString("UTF-8"));
                org.json.JSONObject cur = all.getJSONObject("current");
                final int temp = (int) Math.round(cur.getDouble("temperature_2m"));
                final int code = cur.getInt("weather_code");
                final int hum = (int) Math.round(cur.optDouble("relative_humidity_2m", -1));
                final int wind = (int) Math.round(cur.optDouble("wind_speed_10m", -1));
                StringBuilder dsb = new StringBuilder();
                org.json.JSONObject dly = all.optJSONObject("daily");
                if (dly != null) {
                    org.json.JSONArray mx = dly.optJSONArray("temperature_2m_max"), mn = dly.optJSONArray("temperature_2m_min"), wc = dly.optJSONArray("weather_code");
                    for (int i = 0; mx != null && mn != null && wc != null && i < mx.length(); i++) {
                        if (dsb.length() > 0) dsb.append(';');
                        dsb.append(Math.round(mx.optDouble(i))).append(',').append(Math.round(mn.optDouble(i))).append(',').append(wc.optInt(i));
                    }
                }
                final String daily = dsb.toString();
                ui.post(() -> {
                    prefs.edit().putInt("wTemp", temp).putInt("wCode", code).putInt("wHum", hum).putInt("wWind", wind)
                            .putString("wDaily", daily).putLong("wAt", System.currentTimeMillis()).apply();
                    widgets.setWeather(false, temp, code, weatherDesc(code));
                    refreshPanel();
                });
            } catch (Exception ignored) {
            } finally {
                if (con != null) con.disconnect();
            }
        });
    }

    static String weatherDesc(int c) {
        if (c == 0) return "Despejado";
        if (c <= 2) return "Parcialmente nublado";
        if (c == 3) return "Nublado";
        if (c == 45 || c == 48) return "Niebla";
        if (c >= 51 && c <= 57) return "Llovizna";
        if (c >= 61 && c <= 67) return "Lluvia";
        if (c >= 71 && c <= 77) return "Nieve";
        if (c >= 80 && c <= 82) return "Aguaceros";
        if (c >= 95) return "Tormenta";
        return "";
    }

    // ───────────────────────── reloj adaptado al fondo ─────────────────────────

    int clockHi = 0xFFF6F7FA, clockLo = 0x9EE4E8F0, dateCol = MUTED;

    /** Lee los colores del fondo de pantalla (sin permisos) y ajusta reloj y fecha. */
    void applyWallpaperTint() {
        boolean darkText = false;
        int primary = 0xFF7AA2FF;
        try {
            android.app.WallpaperManager wm = android.app.WallpaperManager.getInstance(this);
            android.app.WallpaperColors wc = wm.getWallpaperColors(android.app.WallpaperManager.FLAG_SYSTEM);
            if (wc != null) {
                darkText = (wc.getColorHints() & android.app.WallpaperColors.HINT_SUPPORTS_DARK_TEXT) != 0;
                primary = wc.getPrimaryColor().toArgb() | 0xFF000000;
            }
        } catch (Exception ignored) {
        }
        int tint = mode == MODE_NORMAL || mode == MODE_FOCUS ? primary : modeAccent();
        if (darkText) {
            clockHi = 0xFF0E1117;
            clockLo = (AuriPainter.mix(0xFF0E1117, tint, 0.25f) & 0x00FFFFFF) | 0x9E000000;
            dateCol = 0xB30E1117;
            clock.setShadowLayer(dp(10), 0, dp(1), 0x1AFFFFFF);
        } else {
            clockHi = 0xFFF6F7FA;
            clockLo = (AuriPainter.mix(0xFFFFFFFF, tint, 0.22f) & 0x00FFFFFF) | 0xA6000000;
            dateCol = MUTED;
            clock.setShadowLayer(dp(10), 0, dp(1), 0x26000000);
        }
        if (dateTv != null) dateTv.setTextColor(dateCol);
        styleClock();
        applyWidgetPalette(primary);
    }

    /** Horas con color pleno y minutos atenuados (mismo tamaño, jerarquía por tono). */
    void styleClock() {
        if (clock == null) return;
        CharSequence cs = clock.getText();
        String txt = cs == null ? "" : cs.toString();
        int nl = txt.indexOf('\n');
        if (nl < 0) return;
        android.text.SpannableString sp = new android.text.SpannableString(txt);
        sp.setSpan(new android.text.style.ForegroundColorSpan(clockHi), 0, nl, 0);
        sp.setSpan(new android.text.style.ForegroundColorSpan(clockLo), nl + 1, txt.length(), 0);
        clock.setText(sp);
    }

    final BroadcastReceiver timeRx = new BroadcastReceiver() {
        @Override
        public void onReceive(Context c, Intent i) {
            refreshClock();
            updatePet();
        }
    };

    final BroadcastReceiver pkgRx = new BroadcastReceiver() {
        @Override
        public void onReceive(Context c, Intent i) {
            loadApps();
        }
    };

    final BroadcastReceiver batteryRx = new BroadcastReceiver() {
        @Override
        public void onReceive(Context c, Intent i) {
            int level = i.getIntExtra(BatteryManager.EXTRA_LEVEL, -1);
            int scale = i.getIntExtra(BatteryManager.EXTRA_SCALE, 100);
            int status = i.getIntExtra(BatteryManager.EXTRA_STATUS, -1);
            int plugged = i.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0);
            if (level < 0) return;
            boolean charging = plugged != 0 || status == BatteryManager.BATTERY_STATUS_CHARGING;
            int pct = scale > 0 ? Math.round(level * 100f / scale) : level;
            battery.set(pct, charging);
            battPct.setText(pct + "%");
            onBattery(pct, charging);
            float temp = i.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0) / 10f;
            if (temp > 0) {
                tempNow = temp;
                String st = temp >= 41 ? "caliente 🔥" : temp >= 37 ? "tibio" : "fresco";
                int t1 = temp >= 41 ? 0xFFFF5A6A : temp >= 37 ? 0xFFFFC857 : 0xFF5CE1F2;
                gauges.set(3, "TEMP.", (temp - 20) / 30f, String.format(ES, "%.0f°", temp), st, t1, 0xFF7AA2FF);
            }
        }
    };

    /** Batería baja: barra roja arriba y Auri grita. Al cargar: celebra. */
    int lastPctNote = -1;
    EdgeLightView lowEdge;

    /** Borde rojo al quedarse sin batería: en todo el teléfono (si hay permiso) o al menos dentro de Aura. */
    void setLowBatt(boolean low) {
        boolean overlay = Settings.canDrawOverlays(this) && MediaListener.instance != null && prefs.getBoolean("edge", true);
        if (Hub.lowBatt != low) {
            Hub.lowBatt = low;
            if (MediaListener.instance != null) MediaListener.instance.refreshOverlays();
        }
        boolean inApp = low && !overlay && prefs.getBoolean("edge", true);
        if (inApp && lowEdge == null) {
            lowEdge = new EdgeLightView(this);
            lowEdge.setColor(0xFFFF3B4E);
            lowEdge.setClickable(false);
            root.addView(lowEdge, new FrameLayout.LayoutParams(-1, -1));
        } else if (!inApp && lowEdge != null) {
            root.removeView(lowEdge);
            lowEdge = null;
        }
    }

    /** Luz verde al conectar el cargador. Si Aura puede dibujar sobre otras apps, la pone el servicio en todo
     *  el teléfono; si no, se ve al menos dentro de Aura. */
    EdgeLightView chargeEdge;

    void flashChargeInApp() {
        boolean overlay = Settings.canDrawOverlays(this) && MediaListener.instance != null;
        if (overlay || lowEdge != null || !prefs.getBoolean("edge", true) || !prefs.getBoolean("chargeEdge", true)) return;
        if (chargeEdge == null) {
            chargeEdge = new EdgeLightView(this);
            chargeEdge.setColor(MediaListener.GREEN);
            chargeEdge.setClickable(false);
            root.addView(chargeEdge, new FrameLayout.LayoutParams(-1, -1));
        }
        chargeEdge.animate().cancel();
        chargeEdge.setAlpha(1f);
        ui.removeCallbacks(chargeEdgeOff);
        ui.postDelayed(chargeEdgeOff, MediaListener.CHARGE_FLASH_MS);
    }

    final Runnable chargeEdgeOff = () -> {
        if (chargeEdge == null) return;
        final EdgeLightView v = chargeEdge;
        chargeEdge = null;
        v.animate().alpha(0f).setDuration(700).withEndAction(() -> root.removeView(v)).start();
    };

    void onBattery(int pct, boolean charging) {
        boolean wasCharging = battCharging;
        boolean known = battKnown;
        battNow = pct;
        battCharging = charging;
        refreshStyled();
        if (widgets != null) widgets.setBattery(pct, charging);
        battKnown = true;
        boolean low = pct <= 15 && !charging;
        pet.setPanic(low);
        lowBar.setLevel(pct);
        if (low != (lowBar.getVisibility() == View.VISIBLE)) {
            lowBar.setVisibility(low && !panelOn() ? View.VISIBLE : View.GONE);
            lowBar.setRunning(low && resumed);
        }
        battPct.setTextColor(low ? 0xFFFF5A6A : TXT);
        int b1 = low ? 0xFFFF5A6A : pct < 35 ? 0xFFFFC857 : 0xFF5CF2B0;
        gauges.set(2, "BATERÍA", pct / 100f, pct + "%", charging ? "cargando ⚡" : low ? "¡baja!" : "", b1, charging ? 0xFFFFE066 : 0xFF2BD9C9);
        if (low && !lowShouted) {
            lowShouted = true;
            say("¡AAAAH! ¡Me quedo sin batería! 😱 " + pct + "%", 5000,
                    () -> openBattery());
        }
        if (!low && pct > 20) lowShouted = false;
        if (known && charging && !wasCharging) {
            flashChargeInApp();
            pet.celebrate();
            say("⚡ Cargador conectado · " + pct + "%", 3000);
        } else if (known && !charging && wasCharging) {
            ui.removeCallbacks(chargeEdgeOff);
            chargeEdgeOff.run();
            pet.notice();
            say(pct >= 95 ? "🔌 Cargador fuera · " + pct + "% ¡llenito!" : "🔌 Cargador fuera · " + pct + "%", 3000);
        }
        if (known && !charging && pct == 20 && lastPctNote != 20) note("🪫 Ojo: 20% de batería", 3000);
        lastPctNote = pct;
        setLowBatt(low);
        updateHalo();
        if (!isPlaying() && !volDragging) renderNotch(false);
    }

    void updateSpeed() {
        long rx = TrafficStats.getTotalRxBytes();
        long tx = TrafficStats.getTotalTxBytes();
        long t = SystemClock.elapsedRealtime();
        if (rx == TrafficStats.UNSUPPORTED || tx == TrafficStats.UNSUPPORTED) {
            speedTv.setText("No disponible");
            return;
        }
        if (lastT > 0 && t > lastT) {
            long dr = Math.max(0, (rx - lastRx) * 1000 / (t - lastT));
            long du = Math.max(0, (tx - lastTx) * 1000 / (t - lastT));
            speedTv.setText("↓ " + fmtSpeed(dr) + "   ↑ " + fmtSpeed(du));
            speedBar.setSpeed(dr + du);
        }
        lastRx = rx;
        lastTx = tx;
        lastT = t;
    }

    static String fmtSpeed(long b) {
        if (b < 1000) return b + " B/s";
        if (b < 1_000_000) return String.format(ES, "%.0f KB/s", b / 1000f);
        return String.format(ES, "%.1f MB/s", b / 1_000_000f);
    }

    static String fmtBytes(long b) {
        if (b < 0) return "--";
        if (b < 1_000_000) return String.format(ES, "%.0f KB", b / 1e3);
        double g = b / 1e9;
        if (g >= 10) return String.format(ES, "%.1f GB", g);
        if (g >= 1) return String.format(ES, "%.2f GB", g);
        return String.format(ES, "%.0f MB", b / 1e6);
    }

    void refreshStorage() {
        try {
            StatFs s = new StatFs(Environment.getDataDirectory().getPath());
            long free = s.getAvailableBytes();
            long total = s.getTotalBytes();
            double fg = free / 1e9;
            long nominal = 16;
            while (nominal * 1e9 < total && nominal < 4096) nominal *= 2;
            float used = 1f - free / (float) total;
            boolean low = free < total * 0.08;
            gauges.set(1, "ESPACIO", used, fg >= 100 ? String.format(ES, "%.0f", fg) : String.format(ES, "%.1f", fg),
                    "GB libres de " + nominal, low ? 0xFFFFC857 : 0xFF5CF2B0, low ? 0xFFFF6B6B : 0xFF2BD9C9);
        } catch (Exception ignored) {
        }
    }

    // ───────────────────────── uso: IA, tiempo en pantalla, datos ─────────────────────────

    boolean hasUsageAccess() {
        try {
            AppOpsManager ao = (AppOpsManager) getSystemService(Context.APP_OPS_SERVICE);
            int m = ao.unsafeCheckOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS,
                    android.os.Process.myUid(), getPackageName());
            if (m == AppOpsManager.MODE_DEFAULT)
                return checkSelfPermission(Manifest.permission.PACKAGE_USAGE_STATS) == PackageManager.PERMISSION_GRANTED;
            return m == AppOpsManager.MODE_ALLOWED;
        } catch (Exception e) {
            return false;
        }
    }

    void refreshUsage() {
        if (aiList == null || apps.isEmpty()) return;
        if (!hasUsageAccess()) {
            needUsage(aiList, aiTotal, "Para medir cuánto usas tus IA hoy, dale a Aura acceso de uso.");
            needUsage(screenBox, screenTotal, "Para ver cuánto tiempo llevas en cada app, dale a Aura acceso de uso.");
            dataMobile.setText("--");
            dataWifi.setText("--");
            dataMobileCap.setText("toca para dar acceso de uso");
            renderAiRings(new HashMap<>(), false);
            aiToday.setText("");
            aiRings.setItems(new ArrayList<>(), "Toca para dar acceso de uso y ver tus apps");
            aiRings.requestLayout();
            return;
        }
        loadRecent();
        final int cut = prefs.getInt("cutDay", 1);
        bg.execute(() -> {
            final Map<String, Long> time = new HashMap<>();
            final Map<String, Integer> opens = new HashMap<>();
            UsageHelper.today(this, time, opens);
            final long[] data = UsageHelper.data(this, cut);
            final long[][] aiData = new long[AI.length][];
            long t0 = UsageHelper.startOfToday();
            for (int i = 0; i < AI.length; i++)
                aiData[i] = byPkg(AI[i][0]) == null ? null : new long[]{UsageHelper.appData(this, AI[i][0], t0)};
            ui.post(() -> {
                todayTime.clear();
                todayTime.putAll(time);
                renderAi(time, opens);
                renderScreen(time, opens);
                renderApps(time);
                renderAiData(aiData);
                dataMobile.setText(fmtBytes(data[0]));
                dataWifi.setText(fmtBytes(data[1]));
                dataMobileCap.setText(cut == 1 ? "datos móviles este mes" : "datos móviles desde el día " + cut);
            });
        });
    }

    /** Línea minimalista: "RAM 62%  ·  45,3 GB libres  ·  Bat. 81%  ·  34°". Solo las alertas se pintan. */
    void updateStats() {
        if (statsTv == null || gauges == null) return;
        StringBuilder sb = new StringBuilder();
        String[] v = gauges.value;
        if (v[0] != null) sb.append("RAM ").append(v[0]);
        if (v[1] != null) sb.append(sb.length() > 0 ? "   ·   " : "").append(v[1]).append(" GB libres");
        if (v[2] != null) sb.append(sb.length() > 0 ? "   ·   " : "").append("Bat. ").append(v[2]);
        if (v[3] != null) sb.append(sb.length() > 0 ? "   ·   " : "").append(v[3]);
        statsTv.setText(sb.toString());
        if (circles != null) {
            circles.setGauge(0, gauges.target[3], gauges.value[3], gauges.color[3]);
            circles.setGauge(1, gauges.target[0], gauges.value[0], gauges.color[0]);
        }
    }

    /** Barra de IA: datos que han gastado hoy Claude y ChatGPT. */
    void renderAiData(long[][] d) {
        if (circles != null) {
            for (int i = 0; i < AI.length; i++) {
                final int idx = AI[i][0].contains("openai") ? 2 : 3;
                AppInfo a = byPkg(AI[i][0]);
                if (a == null || d[i] == null) continue;
                circles.setAi(idx, null, d[i][0] < 0 ? "" : fmtBytes(d[i][0]));
                if (circles.icon[idx] == null)
                    IconCache.getStyled(a, IconCache.ST_BUBBLE, b -> circles.setAi(idx, b, circles.sub[idx]));
            }
        }
        if (aiBar == null) return;
        if (sketchHome()) {
            aiBar.setUsage(null, null, null, null);
            return;
        }
        List<String> n = new ArrayList<>(), v = new ArrayList<>();
        List<Integer> cl = new ArrayList<>();
        for (int i = 0; i < AI.length; i++) {
            if (d[i] == null) continue;
            n.add(AI[i][1]);
            v.add(d[i][0] < 0 ? "--" : fmtBytes(d[i][0]));
            cl.add(aiColor(AI[i][1]));
        }
        if (n.isEmpty()) {
            aiBar.setUsage(null, null, null, null);
            return;
        }
        int[] cols = new int[cl.size()];
        for (int i = 0; i < cols.length; i++) cols[i] = cl.get(i);
        aiBar.setUsage("CONSUMO DE DATOS HOY", n.toArray(new String[0]), v.toArray(new String[0]), cols);
    }

    void needUsage(LinearLayout box, TextView total, String msg) {
        box.removeAllViews();
        total.setText("");
        box.addView(text(msg, 13, MUTED, "sans-serif"), lp(-1, -2, 0, 6, 0, 10));
        TextView btn = button("Permitir acceso");
        btn.setOnClickListener(v -> openUsageSettings());
        box.addView(btn, new LinearLayout.LayoutParams(-2, -2));
    }

    void renderAi(final Map<String, Long> time, Map<String, Integer> opens) {
        aiList.removeAllViews();
        List<AppInfo> installed = new ArrayList<>();
        final Map<String, String> names = new HashMap<>();
        for (String[] ai : AI) {
            AppInfo a = byPkg(ai[0]);
            if (a != null) {
                installed.add(a);
                names.put(a.pkg, ai[1]);
            }
        }
        renderAiRings(time, true);
        if (installed.isEmpty()) {
            aiTotal.setText("");
            aiList.addView(text("No encontré apps de IA instaladas (Claude, ChatGPT, Gemini…)", 13, MUTED, "sans-serif"),
                    lp(-1, -2, 0, 6, 0, 2));
            return;
        }
        Collections.sort(installed, (x, y) -> Long.compare(val(time, y.pkg), val(time, x.pkg)));
        long total = 0, max = 30 * 60_000L;
        for (AppInfo a : installed) {
            total += val(time, a.pkg);
            max = Math.max(max, val(time, a.pkg));
        }
        aiTotal.setText(fmtDur(total));
        for (int i = 0; i < Math.min(4, installed.size()); i++) {
            AppInfo a = installed.get(i);
            aiList.addView(usageRow(a, names.get(a.pkg), val(time, a.pkg), opens.get(a.pkg), max));
        }
    }

    static int aiColor(String name) {
        switch (name) {
            case "Claude":
                return 0xFFE07A5F;
            case "ChatGPT":
                return 0xFF19C37D;
            case "Gemini":
                return 0xFFFFC857;
            case "Copilot":
                return 0xFF7B9BFF;
            case "Perplexity":
                return 0xFF20B8CD;
            case "DeepSeek":
                return 0xFF4D6BFE;
            case "Grok":
                return 0xFFE6E6E6;
            default:
                return 0xFFC08BFF;
        }
    }

    /** Anillos del panel negro: tiempo de hoy frente a tu meta diaria (por defecto 60 min). */
    /** Tarjeta "IA hoy": anillo = tiempo de hoy frente a tu meta diaria; adentro el ícono real. */
    void renderAiRings(Map<String, Long> time, boolean access) {
        if (aiRings == null) return;
        List<AiRingsView.Item> items = new ArrayList<>();
        long goal = Math.max(5, prefs.getInt("aiGoal", 60)) * 60_000L;
        long total = 0;
        for (String[] ai : AI) {
            AppInfo a = byPkg(ai[0]);
            if (a == null) continue;
            final AiRingsView.Item it = new AiRingsView.Item();
            it.app = a;
            it.name = ai[1];
            it.color = aiColor(ai[1]);
            long t = val(time, a.pkg);
            total += t;
            it.target = access ? Math.min(2f, t / (float) goal) : 0f;
            it.pct = access ? Math.round(100f * t / goal) + "%" : "--";
            it.mins = access ? fmtDur(t) : "toca para medir";
            items.add(it);
        }
        Collections.sort(items, (x, y) -> Float.compare(y.target, x.target));
        while (items.size() > 4) items.remove(items.size() - 1);
        if (edgeAi == null) return;
        edgeAi.setItems(items);
        for (final AiRingsView.Item it : items) {
            if (it.icon == null) IconCache.mono(it.app, dp(40), b -> {
                it.icon = b;
                edgeAi.invalidate();
            });
        }
    }

    /** "Tus apps hoy": las 5 apps donde más tiempo llevas hoy, con su anillo (estilo Muelle). */
    void renderApps(Map<String, Long> time) {
        if (aiRings == null) return;
        List<AppInfo> top = new ArrayList<>();
        long total = 0;
        for (Map.Entry<String, Long> e : time.entrySet()) {
            if (e.getKey().equals(getPackageName()) || e.getValue() < 60_000L) continue;
            AppInfo a = byPkg(e.getKey());
            if (a == null) continue;
            total += e.getValue();
            top.add(a);
        }
        Collections.sort(top, (x, y) -> Long.compare(val(time, y.pkg), val(time, x.pkg)));
        long max = top.isEmpty() ? 1 : Math.max(30 * 60_000L, val(time, top.get(0).pkg));
        List<AiRingsView.Item> items = new ArrayList<>();
        for (int i = 0; i < Math.min(5, top.size()); i++) {
            AppInfo a = top.get(i);
            AiRingsView.Item it = new AiRingsView.Item();
            it.app = a;
            it.name = a.label;
            it.color = a.color != 0 ? a.color : MINT;
            long t = val(time, a.pkg);
            it.target = Math.min(1f, t / (float) max);
            it.pct = fmtShort(t);
            it.mins = a.label;
            items.add(it);
        }
        aiToday.setText(total > 0 ? fmtDur(total) + " en pantalla" : "");
        aiRings.setItems(items, "Aún no hay tiempo registrado hoy");
        aiRings.requestLayout();
        for (final AiRingsView.Item it : items)
            if (it.icon == null) IconCache.get(it.app, b -> {
                it.icon = b;
                aiRings.invalidate();
            });
        if (dock != null) dock.setUsage(time);
    }

    static String fmtShort(long ms) {
        long min = ms / 60_000;
        if (min < 1) return "<1m";
        if (min < 60) return min + "m";
        return (min / 60) + "h " + (min % 60) + "m";
    }

    void aiEdgeMenu() {
        String[] items = {
                "Meta diaria de IA: " + prefs.getInt("aiGoal", 60) + " min",
                "IA de la barra de abajo: " + aiName(),
                hasUsageAccess() ? "Ver tiempo en pantalla" : "Dar acceso de uso (para medir)",
        };
        new AlertDialog.Builder(this, Theme.dlg())
                .setTitle("Consumo de IA")
                .setItems(items, (d, w) -> {
                    if (w == 0) pickAiGoal();
                    else if (w == 1) pickAi();
                    else if (hasUsageAccess()) setPage(1, true);
                    else openUsageSettings();
                }).show();
    }

    void pickAiGoal() {
        final int[] mins = {15, 30, 45, 60, 90, 120, 180};
        String[] names = new String[mins.length];
        for (int i = 0; i < mins.length; i++) names[i] = fmtDur(mins[i] * 60_000L) + " al día";
        new AlertDialog.Builder(this, Theme.dlg())
                .setTitle("¿Cuánto es el 100 %?")
                .setItems(names, (d, w) -> {
                    prefs.edit().putInt("aiGoal", mins[w]).apply();
                    refreshUsage();
                }).show();
    }

    void renderScreen(Map<String, Long> time, Map<String, Integer> opens) {
        screenBox.removeAllViews();
        List<AppInfo> top = new ArrayList<>();
        long total = 0, max = 30 * 60_000L;
        for (Map.Entry<String, Long> e : time.entrySet()) {
            if (e.getKey().equals(getPackageName())) continue;
            AppInfo a = byPkg(e.getKey());
            if (a == null) continue;
            total += e.getValue();
            top.add(a);
        }
        Collections.sort(top, (x, y) -> Long.compare(val(time, y.pkg), val(time, x.pkg)));
        screenTotal.setText(fmtDur(total));
        TextView session = text("", 13, MINT, "sans-serif-medium");
        session.setTag("session");
        screenBox.addView(session, lp(-1, -2, 0, 6, 0, 2));
        renderSession();
        for (AppInfo a : top) max = Math.max(max, val(time, a.pkg));
        for (int i = 0; i < Math.min(4, top.size()); i++) {
            AppInfo a = top.get(i);
            screenBox.addView(usageRow(a, a.label, val(time, a.pkg), opens.get(a.pkg), max));
        }
        if (top.isEmpty()) screenBox.addView(text("Aún no hay tiempo registrado hoy.", 13, MUTED, "sans-serif"));
    }

    /** "Ahora: TikTok · 12 min" o "Última: Instagram · 23 min". */
    void renderSession() {
        if (screenBox == null) return;
        View v = screenBox.findViewWithTag("session");
        if (!(v instanceof TextView)) return;
        TextView t = (TextView) v;
        String txt = "";
        if (Hub.lastPkg != null) {
            AppInfo a = byPkg(Hub.lastPkg);
            if (a != null && Hub.lastDur > 0) txt = "Última vez: " + a.label + " · " + fmtDur(Hub.lastDur) + " seguidos";
        }
        t.setText(txt);
        t.setVisibility(txt.isEmpty() ? View.GONE : View.VISIBLE);
    }

    LinearLayout usageRow(final AppInfo a, String name, long t, Integer o, long max) {
        LinearLayout row = new LinearLayout(this);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(0, dp(7), 0, dp(7));
        ImageView iv = new ImageView(this);
        IconCache.into(iv, a);
        row.addView(iv, new LinearLayout.LayoutParams(dp(28), dp(28)));
        LinearLayout mid = new LinearLayout(this);
        mid.setOrientation(LinearLayout.VERTICAL);
        LinearLayout top = new LinearLayout(this);
        top.setGravity(Gravity.CENTER_VERTICAL);
        TextView nt = text(name, 14, TXT, "sans-serif-medium");
        nt.setSingleLine(true);
        nt.setEllipsize(TextUtils.TruncateAt.END);
        top.addView(nt, new LinearLayout.LayoutParams(0, -2, 1));
        String right = fmtDur(t);
        if (o != null && o > 0) right += "  ·  " + o + (o == 1 ? " vez" : " veces");
        top.addView(text(right, 12, MUTED, "sans-serif"));
        mid.addView(top);
        LinearLayout bar = new LinearLayout(this);
        bar.setBackground(round(Theme.ov(0x1AFFFFFF), 3));
        View fill = new View(this);
        GradientDrawable gfill = new GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT,
                new int[]{a.color, blend(a.color, BLUE, 0.5f)});
        gfill.setCornerRadius(dp(3));
        fill.setBackground(gfill);
        float f = t <= 0 ? 0.015f : Math.max(0.03f, Math.min(1f, (float) t / max));
        bar.addView(fill, new LinearLayout.LayoutParams(0, -1, f));
        bar.addView(new View(this), new LinearLayout.LayoutParams(0, -1, Math.max(0f, 1f - f)));
        LinearLayout.LayoutParams barp = new LinearLayout.LayoutParams(-1, dp(5));
        barp.topMargin = dp(6);
        mid.addView(bar, barp);
        LinearLayout.LayoutParams mp = new LinearLayout.LayoutParams(0, -2, 1);
        mp.leftMargin = dp(12);
        row.addView(mid, mp);
        row.setOnClickListener(v -> launch(a, null));
        return row;
    }

    static long val(Map<String, Long> m, String k) {
        Long v = m.get(k);
        return v == null ? 0 : v;
    }

    static String fmtDur(long ms) {
        long min = ms / 60_000;
        if (min < 1) return ms > 0 ? "< 1 min" : "0 min";
        if (min < 60) return min + " min";
        return (min / 60) + " h " + String.format(Locale.ROOT, "%02d", min % 60) + " min";
    }

    void openUsageSettings() {
        Intent i = new Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS, Uri.parse("package:" + getPackageName()));
        try {
            startActivity(i);
        } catch (Exception e) {
            safeStart(new Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS));
        }
    }

    // ───────────────────────── música (isla) ─────────────────────────

    ComponentName listenerName() {
        return new ComponentName(this, MediaListener.class);
    }

    boolean hasNotifAccess() {
        String s = Settings.Secure.getString(getContentResolver(), "enabled_notification_listeners");
        return s != null && s.contains(getPackageName());
    }

    void connectMedia() {
        if (!hasNotifAccess()) {
            controller = null;
            bindMedia();
            return;
        }
        try {
            msm.removeOnActiveSessionsChangedListener(sessionsListener);
            msm.addOnActiveSessionsChangedListener(sessionsListener, listenerName());
            pickSession(msm.getActiveSessions(listenerName()));
        } catch (SecurityException e) {
            controller = null;
            bindMedia();
        }
    }

    void pickSession(List<MediaController> l) {
        MediaController best = null;
        if (l != null) {
            for (MediaController m : l) {
                PlaybackState s = m.getPlaybackState();
                if (s != null && s.getState() == PlaybackState.STATE_PLAYING) {
                    best = m;
                    break;
                }
                if (best == null) best = m;
            }
        }
        if (controller != null && best != null && controller.getSessionToken().equals(best.getSessionToken())) {
            bindMedia();
            return;
        }
        if (controller != null) controller.unregisterCallback(mediaCb);
        controller = best;
        if (controller != null) controller.registerCallback(mediaCb, ui);
        bindMedia();
    }

    boolean isPlaying() {
        if (controller == null) return false;
        PlaybackState s = controller.getPlaybackState();
        return s != null && (s.getState() == PlaybackState.STATE_PLAYING || s.getState() == PlaybackState.STATE_BUFFERING);
    }

    void showSoundBars(boolean show) {
        boolean vis = soundBars.getVisibility() == View.VISIBLE;
        soundBars.setPlaying(show);
        if (show == vis) return;
        if (show && panelOn()) return;
        if (show) {
            soundBars.setVisibility(View.VISIBLE);
            soundBars.setAlpha(0f);
            soundBars.animate().alpha(1f).setDuration(300).start();
        } else {
            soundBars.animate().alpha(0f).setDuration(300).withEndAction(() -> {
                if (!isPlaying()) soundBars.setVisibility(View.GONE);
            }).start();
        }
    }

    void bindMedia() {
        updateMusicChip();
        updateHalo();
        updateWidgetMedia();
        if (controller == null) {
            boolean access = hasNotifAccess();
            miniTitle.setText(access ? "Nada sonando" : "Activar control de música");
            bigTitle.setText("Nada sonando");
            bigArtist.setText("Toca ▶ para seguir con tu música");
            bigSource.setText("");
            miniArt.setImageResource(R.drawable.ic_note);
            miniArt.setScaleType(ImageView.ScaleType.CENTER_INSIDE);
            bigArt.setImageResource(R.drawable.ic_note);
            bigArt.setScaleType(ImageView.ScaleType.CENTER_INSIDE);
            btnPlay.setImageResource(R.drawable.ic_play);
            eq.setPlaying(false);
            eq.setVisibility(View.GONE);
            tCur.setText("");
            tLeft.setText("");
            seek.setProgress(0);
            lastArt = null;
            setTint(0xFF1A2230);
            showSoundBars(false);
            pet.setDancing(false);
            renderNotch(true);
            return;
        }
        MediaMetadata md = controller.getMetadata();
        String pkg = controller.getPackageName();
        String appName = appLabel(pkg);
        String title = null, artist = null;
        Bitmap art = null;
        if (md != null) {
            title = md.getString(MediaMetadata.METADATA_KEY_TITLE);
            if (title == null) title = md.getString(MediaMetadata.METADATA_KEY_DISPLAY_TITLE);
            artist = md.getString(MediaMetadata.METADATA_KEY_ARTIST);
            if (artist == null) artist = md.getString(MediaMetadata.METADATA_KEY_ALBUM_ARTIST);
            if (artist == null) artist = md.getString(MediaMetadata.METADATA_KEY_DISPLAY_SUBTITLE);
            art = md.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART);
            if (art == null) art = md.getBitmap(MediaMetadata.METADATA_KEY_ART);
            if (art == null) art = md.getBitmap(MediaMetadata.METADATA_KEY_DISPLAY_ICON);
        }
        if (title == null || title.isEmpty()) title = appName;
        if (!title.equals(miniTitle.getText().toString())) {
            miniTitle.setText(title);
            bigTitle.setText(title);
        }
        bigArtist.setText(artist == null ? "" : artist);
        bigSource.setText(appName.toUpperCase(ES));

        if (art != null) {
            if (art != lastArt) {
                lastArt = art;
                miniArt.setScaleType(ImageView.ScaleType.CENTER_CROP);
                bigArt.setScaleType(ImageView.ScaleType.CENTER_CROP);
                miniArt.setImageBitmap(art);
                bigArt.setImageBitmap(art);
                setTint(averageColor(art));
            }
        } else {
            lastArt = null;
            AppInfo a = byPkg(pkg);
            miniArt.setScaleType(ImageView.ScaleType.FIT_CENTER);
            bigArt.setScaleType(ImageView.ScaleType.FIT_CENTER);
            if (a != null) {
                IconCache.into(miniArt, a);
                IconCache.into(bigArt, a);
                setTint(a.color);
            } else {
                miniArt.setImageResource(R.drawable.ic_note);
                bigArt.setImageResource(R.drawable.ic_note);
                setTint(0xFF1A2230);
            }
        }
        boolean playing = isPlaying();
        btnPlay.setImageResource(playing ? R.drawable.ic_pause : R.drawable.ic_play);
        eq.setVisibility(View.VISIBLE);
        eq.setPlaying(playing);
        showSoundBars(playing);
        boolean wasDancing = pet.isDancing();
        pet.setDancing(playing);
        if (playing && !wasDancing) musicStarted(pkg);
        renderNotch(true);
        updateProgress();
    }

    void updateProgress() {
        if (controller == null || !islandOpen) return;
        PlaybackState st = controller.getPlaybackState();
        MediaMetadata md = controller.getMetadata();
        if (st == null) return;
        long dur = md == null ? 0 : md.getLong(MediaMetadata.METADATA_KEY_DURATION);
        long pos = st.getPosition();
        if (st.getState() == PlaybackState.STATE_PLAYING) {
            long dt = SystemClock.elapsedRealtime() - st.getLastPositionUpdateTime();
            pos += (long) (dt * st.getPlaybackSpeed());
        }
        if (dur > 0) {
            pos = Math.max(0, Math.min(dur, pos));
            seek.setProgress(pos / (float) dur);
            tCur.setText(fmtTime(pos));
            tLeft.setText("-" + fmtTime(dur - pos));
        } else {
            seek.setProgress(0);
            tCur.setText(pos > 0 ? fmtTime(pos) : "");
            tLeft.setText("");
        }
    }

    static String fmtTime(long ms) {
        long s = ms / 1000;
        if (s >= 3600) return String.format(Locale.ROOT, "%d:%02d:%02d", s / 3600, (s / 60) % 60, s % 60);
        return String.format(Locale.ROOT, "%d:%02d", s / 60, s % 60);
    }

    /** 0 = anterior, 1 = play/pausa, 2 = siguiente */
    void mediaAction(int what) {
        btnPlay.performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK);
        if (controller != null) {
            MediaController.TransportControls tc = controller.getTransportControls();
            if (what == 0) tc.skipToPrevious();
            else if (what == 2) tc.skipToNext();
            else if (isPlaying()) tc.pause();
            else tc.play();
            return;
        }
        int code = what == 0 ? KeyEvent.KEYCODE_MEDIA_PREVIOUS
                : what == 2 ? KeyEvent.KEYCODE_MEDIA_NEXT : KeyEvent.KEYCODE_MEDIA_PLAY;
        AudioManager am = (AudioManager) getSystemService(AUDIO_SERVICE);
        am.dispatchMediaKeyEvent(new KeyEvent(KeyEvent.ACTION_DOWN, code));
        am.dispatchMediaKeyEvent(new KeyEvent(KeyEvent.ACTION_UP, code));
        ui.postDelayed(this::connectMedia, 700);
    }

    void openPlayerApp() {
        if (controller == null) return;
        PendingIntent pi = controller.getSessionActivity();
        try {
            if (pi != null) {
                pi.send();
                return;
            }
        } catch (Exception ignored) {
        }
        Intent i = getPackageManager().getLaunchIntentForPackage(controller.getPackageName());
        if (i != null) safeStart(i);
    }

    void setIsland(boolean open) {
        if (open == islandOpen) return;
        islandOpen = open;
        AutoTransition t = new AutoTransition();
        t.setOrdering(AutoTransition.ORDERING_TOGETHER);
        t.setDuration(open ? 480 : 360);
        t.setInterpolator(open ? new OvershootInterpolator(0.9f) : new DecelerateInterpolator(2f));
        TransitionManager.beginDelayedTransition(root, t);
        FrameLayout.LayoutParams p = (FrameLayout.LayoutParams) island.getLayoutParams();
        p.width = open ? ViewGroup.LayoutParams.MATCH_PARENT : ViewGroup.LayoutParams.WRAP_CONTENT;
        p.leftMargin = p.rightMargin = open ? dp(10) : 0;
        island.setLayoutParams(p);
        island.animate().translationX(open ? 0 : islandShift).setDuration(open ? 480 : 360).start();
        islandMini.setVisibility(open ? View.GONE : View.VISIBLE);
        islandFull.setVisibility(open ? View.VISIBLE : View.GONE);
        ValueAnimator r = ValueAnimator.ofFloat(islandBg.getCornerRadius(), dp(open ? 34 : 14));
        r.setDuration(open ? 480 : 360);
        r.addUpdateListener(a -> {
            islandBg.setCornerRadius((float) a.getAnimatedValue());
            island.invalidateOutline();
        });
        r.start();
        setTint(artTint);
        island.performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK);
        if (open) {
            volOrb.sync();
            updateProgress();
            for (int i = 0; i < islandFull.getChildCount(); i++) {
                View c = islandFull.getChildAt(i);
                c.setAlpha(0f);
                c.setTranslationY(-dp(10));
                c.animate().alpha(1f).translationY(0).setStartDelay(120 + 50L * i).setDuration(320).start();
            }
        } else renderNotch(false);
    }

    void setTint(int c) {
        artTint = c;
        int dark = blend(c, 0xFF000000, 0.55f);
        if (islandOpen) {
            islandBg.setOrientation(GradientDrawable.Orientation.TL_BR);
            islandBg.setColors(new int[]{dark, 0xF5000000});
        } else {
            islandBg.setColors(new int[]{0xFF000000, 0xFF000000});
        }
        eq.setColor(blend(c, 0xFFFFFFFF, 0.45f));
        soundBars.setTint(blend(c, MINT, 0.25f));
    }

    static int blend(int a, int b, float f) {
        int r = (int) (Color.red(a) * (1 - f) + Color.red(b) * f);
        int g = (int) (Color.green(a) * (1 - f) + Color.green(b) * f);
        int bl = (int) (Color.blue(a) * (1 - f) + Color.blue(b) * f);
        return Color.rgb(r, g, bl);
    }

    static int averageColor(Bitmap b) {
        try {
            Bitmap src = b;
            if (b.getConfig() == Bitmap.Config.HARDWARE) src = b.copy(Bitmap.Config.ARGB_8888, false);
            Bitmap one = Bitmap.createScaledBitmap(src, 1, 1, true);
            int c = one.getPixel(0, 0);
            float[] hsv = new float[3];
            Color.colorToHSV(c, hsv);
            hsv[1] = Math.min(1f, hsv[1] * 1.4f);
            hsv[2] = Math.max(0.35f, hsv[2]);
            return Color.HSVToColor(hsv);
        } catch (Exception e) {
            return 0xFF1A2230;
        }
    }

    String appLabel(String pkg) {
        AppInfo a = byPkg(pkg);
        if (a != null) return a.label;
        try {
            PackageManager pm = getPackageManager();
            return pm.getApplicationLabel(pm.getApplicationInfo(pkg, 0)).toString();
        } catch (Exception e) {
            return pkg;
        }
    }

    // ───────────────────────── ajustes ─────────────────────────

    interface Act {
        void run();
    }

    /** Ajustes en una hoja de vidrio que sube desde abajo. */
    // ═════════════════════ Ajustes: una sola pantalla, secciones que se abren en su sitio ═════════════════════

    // ═════════════════════════ AJUSTES ESTILO PIXEL ═════════════════════════
    // Lista tradicional por categorías (como los Ajustes de un Google Pixel): cada categoría abre su
    // propia página con un título grande que se pliega al bajar, filas agrupadas en tarjetas redondeadas,
    // interruptores Material 3 y transiciones laterales. Atrás vuelve a la página anterior.

    private LinearLayout setPage;   // cuerpo de la página visible (lo usan las filas)
    private ScrollView setScroll;
    private boolean setSkipFocus;
    private FrameLayout pxStack;
    private final ArrayList<PxPage> pxPages = new ArrayList<>();
    private ArrayList<String> pxLastRoute = new ArrayList<>();
    private long pxLastClose;
    private boolean kidPass;
    private boolean pxClosing;

    static final class PxPage {
        String id, title;
        FrameLayout root;
        ScrollView sc;
        LinearLayout body;
        View bar;
        TextView small, big;
        GradientDrawable barBg;
    }

    boolean glassAll() {
        return prefs.getBoolean("glassAll", false);
    }

    boolean glassSettings() {
        return prefs.getBoolean("glassSet", glassAll());
    }

    boolean kidMode() {
        return prefs.getBoolean("kidMode", false);
    }

    float animK() {
        int s = prefs.getInt("animSpeed", 1);
        return s == 0 ? 0.7f : s == 2 ? 1.35f : 1f;
    }

    /** Superficie de las tarjetas: gris cálido teñido del color de acento (Material You). */
    int pxSurface() {
        if (glassSettings()) return Theme.light ? 0x8CFFFFFF : 0x24FFFFFF;
        return Theme.card(cAccent());
    }

    int pxBgColor() {
        return Theme.page(cAccent());
    }

    void showSettings() {
        if (homeSheet != null && homeSheet.isShowing()) return;
        if (kidMode() && !kidPass && System.currentTimeMillis() - pxLastClose > 5000) {
            askAdult(() -> {
                kidPass = true;
                showSettings();
            });
            return;
        }
        if (islandOpen) setIsland(false);
        if (page1 != null) page1.performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK);
        final FrameLayout rootF = new FrameLayout(this);
        if (glassSettings()) {
            ImageView bgI = new ImageView(this);
            bgI.setScaleType(ImageView.ScaleType.CENTER_CROP);
            try {
                bgI.setImageBitmap(previewCached("h", homeStyle(), this::previewHome));
            } catch (Throwable ignored) {
            }
            if (Build.VERSION.SDK_INT >= 31) bgI.setRenderEffect(RenderEffect.createBlurEffect(dp(26), dp(26), Shader.TileMode.CLAMP));
            rootF.addView(bgI, new FrameLayout.LayoutParams(-1, -1));
            View dim = new View(this);
            dim.setBackgroundColor(Theme.light ? 0xA6F4F6FA : 0xA6070910);
            rootF.addView(dim, new FrameLayout.LayoutParams(-1, -1));
        } else rootF.setBackgroundColor(pxBgColor());
        pxStack = new FrameLayout(this);
        rootF.addView(pxStack, new FrameLayout.LayoutParams(-1, -1));
        pxPages.clear();
        pxClosing = false;
        final ArrayList<String> route = System.currentTimeMillis() - pxLastClose < 5000 ? new ArrayList<>(pxLastRoute) : new ArrayList<>();
        setSkipFocus = true;
        homeSheet = new android.app.Dialog(this, android.R.style.Theme_DeviceDefault_NoActionBar) {
            @Override
            public void onWindowFocusChanged(boolean hasFocus) {
                super.onWindowFocusChanged(hasFocus);
                if (!hasFocus) return;
                if (setSkipFocus) setSkipFocus = false;
                else refreshSettings();
            }

            @SuppressWarnings("deprecation")
            @Override
            public void onBackPressed() {
                pxBack();
            }
        };
        pxPush("main", false);
        if (!route.isEmpty() && pxKeepY > 0 && !pxPages.isEmpty()) {
            final ScrollView msc = pxPages.get(0).sc;
            final int ky = pxKeepY;
            msc.post(() -> msc.scrollTo(0, ky));
        }
        homeSheet.setContentView(rootF);
        try {
            Window w = homeSheet.getWindow();
            w.setBackgroundDrawable(new android.graphics.drawable.ColorDrawable(0));
            w.setStatusBarColor(Color.TRANSPARENT);
            w.setNavigationBarColor(Color.TRANSPARENT);
            w.setLayout(-1, -1);
            w.setWindowAnimations(0);
            if (Build.VERSION.SDK_INT >= 30) w.setDecorFitsSystemWindows(false);
            else w.getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LAYOUT_STABLE | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION);
            w.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
        } catch (Exception ignored) {
        }
        homeSheet.setOnDismissListener(d -> {
            pxLastRoute = new ArrayList<>();
            if (!pxClosing) for (PxPage p : pxPages) pxLastRoute.add(p.id);
            pxLastClose = pxClosing ? 0 : System.currentTimeMillis();
            pxPages.clear();
            pxGroupIds.clear();
            pxGroupViews.clear();
            prevCache.evictAll();   // las vistas previas solo hacen falta con Ajustes abierto
            kidPass = false;
            // Aura 5: al salir de Ajustes tras cambiar de modo, el inicio y los cajones se rearman con los colores nuevos
            if (themeDirty) {
                themeDirty = false;
                ui.postDelayed(this::recreate, 260);
            }
        });
        try {
            if (Build.VERSION.SDK_INT >= 30) {
                WindowInsetsController ic = homeSheet.getWindow().getInsetsController();
                if (ic != null) {
                    int m = WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS | WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS;
                    ic.setSystemBarsAppearance(Theme.light ? m : 0, m);
                }
            }
        } catch (Exception ignored) {
        }
        homeSheet.show();
        if (themeShot != null) {
            // cambio de modo: la pantalla anterior se abre en círculo desde el botón
            final Theme.Reveal rv = new Theme.Reveal(this, themeShot, themeFromX, themeFromY);
            rootF.addView(rv, new FrameLayout.LayoutParams(-1, -1));
            final Bitmap old = themeShot;
            themeShot = null;
            rv.post(() -> rv.run(() -> {
                rootF.removeView(rv);
                old.recycle();
            }));
            return;
        }
        rootF.setAlpha(0f);
        rootF.setTranslationY(dp(36));
        rootF.animate().alpha(1f).translationY(0).setDuration((long) (360 * animK())).setInterpolator(PixelUi.EMPH).start();
    }

    @Override
    public void onConfigurationChanged(android.content.res.Configuration nc) {
        super.onConfigurationChanged(nc);
        // modo Automático: si el sistema pasa de claro a oscuro (o al revés), Aura lo sigue
        if (Theme.mode == 2) {
            boolean was = Theme.light;
            Theme.load(this);
            if (was != Theme.light) {
                TXT = Theme.txt();
                MUTED = Theme.muted();
                FAINT = Theme.faint();
                if (homeSheet != null && homeSheet.isShowing()) {
                    themeDirty = true;
                    pxRestart();
                } else ui.post(this::recreate);
            }
        }
    }

    // ───────── Aura 5 · modo claro y oscuro ─────────
    boolean themeDirty;
    Bitmap themeShot;
    float themeFromX, themeFromY;

    /** Tres muestras (oscuro, claro, automático) que cambian toda la interfaz al tocarlas. */
    View themePicker() {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setTag("gap");
        row.setPadding(dp(4), dp(4), dp(4), dp(14));
        final ArrayList<Theme.Card> cards = new ArrayList<>();
        for (int i = 0; i < 3; i++) {
            final int k = i;
            LinearLayout col = new LinearLayout(this);
            col.setOrientation(LinearLayout.VERTICAL);
            col.setGravity(Gravity.CENTER_HORIZONTAL);
            final Theme.Card cv = new Theme.Card(this, i, cAccent(), Theme.mode == i);
            cards.add(cv);
            col.addView(cv, new LinearLayout.LayoutParams(-1, dp(150)));
            TextView t = text(Theme.NAMES[i], 14, Theme.mode == i ? TXT : MUTED, "sans-serif-medium");
            t.setGravity(Gravity.CENTER);
            col.addView(t, lp(-1, -2, 0, 8, 0, 0));
            col.setOnClickListener(v -> {
                if (Theme.mode == k) return;
                v.performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK);
                for (Theme.Card c : cards) c.select(c == cv);
                v.animate().scaleX(0.96f).scaleY(0.96f).setDuration(90).withEndAction(() ->
                        v.animate().scaleX(1f).scaleY(1f).setDuration(260).setInterpolator(new OvershootInterpolator(2.2f)).start()).start();
                ui.postDelayed(() -> switchTheme(k, cv), 170);
            });
            LinearLayout.LayoutParams l = new LinearLayout.LayoutParams(0, -2, 1);
            l.setMargins(dp(5), 0, dp(5), 0);
            row.addView(col, l);
        }
        return row;
    }

    void switchTheme(int m, View from) {
        if (homeSheet == null || !homeSheet.isShowing()) return;
        try {
            View dv = homeSheet.getWindow().getDecorView();
            Bitmap b = Bitmap.createBitmap(dv.getWidth(), dv.getHeight(), Bitmap.Config.ARGB_8888);
            dv.draw(new Canvas(b));
            themeShot = b;
            int[] lo = new int[2], ro = new int[2];
            from.getLocationOnScreen(lo);
            dv.getLocationOnScreen(ro);
            themeFromX = lo[0] - ro[0] + from.getWidth() / 2f;
            themeFromY = lo[1] - ro[1] + from.getHeight() / 2f;
        } catch (Throwable oom) {
            themeShot = null;
        }
        prefs.edit().putInt("uiTheme", m).apply();
        Theme.load(this);
        TXT = Theme.txt();
        MUTED = Theme.muted();
        FAINT = Theme.faint();
        themeDirty = true;
        prevEpoch++;
        pxRestart();
    }

    /** Cierra Ajustes con la animación de salida (el gesto Atrás desde la página principal). */
    void closeSettingsSheet() {
        if (homeSheet == null || !homeSheet.isShowing()) return;
        pxClosing = true;
        final android.app.Dialog dlg = homeSheet;
        View r = pxStack == null ? null : (View) pxStack.getParent();
        if (r == null) {
            dlg.dismiss();
            return;
        }
        r.animate().alpha(0f).translationY(dp(40)).setDuration((long) (240 * animK())).setInterpolator(PixelUi.EMPH_ACC)
                .withEndAction(() -> {
                    try {
                        dlg.dismiss();
                    } catch (Exception ignored) {
                    }
                }).start();
    }

    void pxBack() {
        if (pxPages.size() > 1) pxPop();
        else closeSettingsSheet();
    }

    int insetTop() {
        int id = getResources().getIdentifier("status_bar_height", "dimen", "android");
        return id > 0 ? getResources().getDimensionPixelSize(id) : dp(24);
    }

    static final String[] PX_IDS = {"estilo", "inicio", "glass", "apps", "bloqueo", "isla", "musica", "ia", "auri", "anim", "facil", "bateria", "sistema", "acerca", "buscar"};
    static final String[] PX_TITLES = {"Fondo y estilo", "Pantalla de inicio", "Modo Glass", "Apps e íconos", "Pantalla de bloqueo", "Dynamic Island",
            "Música · DMG Sound", "Asistente y modos", "Auri", "Animaciones", "Modo fácil y niños", "Batería y rendimiento", "Sistema", "Acerca de Aura", "Buscar"};

    int pxKeepY;

    /** Abre el grupo donde vive una sección y lo sube hasta arriba ("esencial" = arriba del todo). */
    void pxJump(String id) {
        String g = pxGroupOf(id);
        if (g == null) {
            if (setScroll != null) setScroll.smoothScrollTo(0, 0);
            return;
        }
        pxToggleGroup(g, true);
    }

    String pxTitle(String id) {
        if ("main".equals(id)) return "Ajustes";
        for (int i = 0; i < PX_IDS.length; i++) if (PX_IDS[i].equals(id)) return PX_TITLES[i];
        return "Ajustes";
    }

    /** Abre una página nueva encima, deslizándola desde la derecha. */
    void pxPush(String id, boolean animate) {
        if (pxStack == null) return;
        final PxPage pg = new PxPage();
        pg.id = id;
        pg.title = pxTitle(id);
        pg.root = new FrameLayout(this);
        pg.sc = new ScrollView(this);
        pg.sc.setVerticalScrollBarEnabled(false);
        pg.sc.setFillViewport(true);
        pg.body = new LinearLayout(this);
        pg.body.setOrientation(LinearLayout.VERTICAL);
        pg.body.setPadding(dp(14), 0, dp(14), dp(56) + insetBottom);
        pg.sc.addView(pg.body);
        pg.root.addView(pg.sc, new FrameLayout.LayoutParams(-1, -1));
        // barra superior: flecha atrás y título pequeño que aparece al bajar
        LinearLayout bar = new LinearLayout(this);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        bar.setPadding(dp(6), insetTop() + dp(6), dp(12), dp(6));
        pg.barBg = new GradientDrawable();
        pg.barBg.setColor(glassSettings() ? 0xF2121318 : pxBgColor());
        bar.setBackground(pg.barBg);
        pg.barBg.setAlpha(0);
        if (!"main".equals(id)) {
            View back = new View(this);
            back.setBackground(new PixelUi.Icon(PixelUi.IC_BACK, 0, uiFg()));
            FrameLayout bw = new FrameLayout(this);
            bw.setForeground(new android.graphics.drawable.RippleDrawable(android.content.res.ColorStateList.valueOf(Theme.ov(0x33FFFFFF)), null, round(0xFFFFFFFF, 24)));
            bw.addView(back, new FrameLayout.LayoutParams(dp(24), dp(24), Gravity.CENTER));
            bw.setOnClickListener(v -> pxBack());
            bw.setContentDescription("Atrás");
            bar.addView(bw, new LinearLayout.LayoutParams(dp(48), dp(48)));
        } else bar.addView(new View(this), new LinearLayout.LayoutParams(dp(12), dp(48)));
        pg.small = text(pg.title, 21, uiFg(), "sans-serif");
        pg.small.setAlpha(0f);
        pg.small.setSingleLine(true);
        pg.small.setEllipsize(TextUtils.TruncateAt.END);
        bar.addView(pg.small, lp(0, -2, 8, 0, 0, 0));
        ((LinearLayout.LayoutParams) pg.small.getLayoutParams()).weight = 1;
        pg.bar = bar;
        pg.root.addView(bar, new FrameLayout.LayoutParams(-1, -2, Gravity.TOP));
        pg.sc.setOnScrollChangeListener((v, x, y, ox, oy) -> {
            float f = Math.max(0f, Math.min(1f, (y - dp(40)) / (float) dp(56)));
            pg.small.setAlpha(f);
            if (pg.big != null) pg.big.setAlpha(1f - f);
            pg.barBg.setAlpha((int) (255 * f));
            pg.bar.setElevation(f * dp(2));
        });
        final PxPage prev = pxPages.isEmpty() ? null : pxPages.get(pxPages.size() - 1);
        pxPages.add(pg);
        pxStack.addView(pg.root, new FrameLayout.LayoutParams(-1, -1));
        setPage = pg.body;
        setScroll = pg.sc;
        pxBuild(pg);
        if (prev == null) return;
        float w = getResources().getDisplayMetrics().widthPixels;
        if (animate) {
            pg.root.setTranslationX(w * 0.28f);
            pg.root.setAlpha(0f);
            pg.root.animate().translationX(0).alpha(1f).setDuration((long) (380 * animK())).setInterpolator(PixelUi.EMPH).start();
            prev.root.animate().translationX(-w * 0.1f).alpha(0f).setDuration((long) (300 * animK())).setInterpolator(PixelUi.EMPH)
                    .withEndAction(() -> {
                        if (pxPages.contains(prev) && pxPages.get(pxPages.size() - 1) != prev) prev.root.setVisibility(View.GONE);
                    }).start();
        } else prev.root.setVisibility(View.GONE);
    }

    /** Vuelve a la página anterior deslizando la actual hacia la derecha. */
    void pxPop() {
        if (pxPages.size() < 2) return;
        hideKeyboard();
        final PxPage top = pxPages.remove(pxPages.size() - 1);
        final PxPage under = pxPages.get(pxPages.size() - 1);
        float w = getResources().getDisplayMetrics().widthPixels;
        under.root.animate().cancel();
        under.root.setVisibility(View.VISIBLE);
        under.root.setTranslationX(-w * 0.1f);
        under.root.setAlpha(0f);
        setPage = under.body;
        setScroll = under.sc;
        final int y = under.sc.getScrollY();
        pxBuild(under);
        under.sc.post(() -> under.sc.scrollTo(0, y));
        under.root.animate().translationX(0).alpha(1f).setDuration((long) (340 * animK())).setInterpolator(PixelUi.EMPH).start();
        top.root.animate().translationX(w * 0.3f).alpha(0f).setDuration((long) (260 * animK())).setInterpolator(PixelUi.EMPH_ACC)
                .withEndAction(() -> pxStack.removeView(top.root)).start();
    }

    /** Vuelve a dibujar la página visible sin cerrarla ni perder el lugar donde estás. */
    void refreshSettings() {
        if (homeSheet == null || !homeSheet.isShowing() || pxPages.isEmpty()) return;
        final PxPage pg = pxPages.get(pxPages.size() - 1);
        if ("buscar".equals(pg.id)) return; // no borra lo que estás escribiendo
        final int y = pg.sc.getScrollY();
        setPage = pg.body;
        setScroll = pg.sc;
        pxBuild(pg);
        pg.sc.post(() -> pg.sc.scrollTo(0, y));
    }

    /** Arma el contenido de una página. */
    private void pxBuild(PxPage pg) {
        LinearLayout b = pg.body;
        b.removeAllViews();
        b.addView(new View(this), new LinearLayout.LayoutParams(-1, insetTop() + dp(60)));
        pg.big = text(pg.title, "main".equals(pg.id) ? 40 : 34, uiFg(), "sans-serif");
        pg.big.setPadding(dp(10), dp("main".equals(pg.id) ? 26 : 30), dp(10), dp(22));
        b.addView(pg.big);
        int from = b.getChildCount();
        switch (pg.id) {
            case "main":
                pxMain(b);
                return;
            case "buscar":
                pxSearch(b);
                return;
            default: {
                String g = pxGroupOf(pg.id);
                if (g != null) pxFillGroup(g, b);
                return;
            }
        }
    }

    // ───────── página principal ─────────

    /** Grupos de "Personaliza más": uno abierto a la vez, dentro de la misma pantalla. */
    static final String[] PX_GROUPS = {"g_inicio", "g_apps", "g_bloqueo", "g_isla", "g_musica", "g_auri", "g_efectos", "g_facil", "g_sistema"};
    static final String[] PX_GROUP_TITLES = {"Pantalla de inicio", "Apps e íconos", "Pantalla de bloqueo", "Dynamic Island", "Música y asistente",
            "Auri", "Animaciones y vidrio", "Modo fácil y niños", "Batería y sistema"};
    static final int[] PX_GROUP_ICONS = {PixelUi.IC_HOME, PixelUi.IC_APPS, PixelUi.IC_LOCK, PixelUi.IC_ISLAND, PixelUi.IC_MUSIC,
            PixelUi.IC_PET, PixelUi.IC_ANIM, PixelUi.IC_EASY, PixelUi.IC_BATT};
    static final int[] PX_GROUP_COLORS = {0xFFA8C7FA, 0xFF8FE3C7, 0xFFDDB8FF, 0xFFE8E8EC, 0xFFFFB1C8, 0xFFFFE08A, 0xFF9EE7FF, 0xFFC6EE8F, 0xFFFFB68A};
    String pxOpen;
    final ArrayList<String> pxGroupIds = new ArrayList<>();
    final ArrayList<View[]> pxGroupViews = new ArrayList<>();   // {fila, contenido, flecha}
    private final android.animation.ValueAnimator[] pxAnims = new android.animation.ValueAnimator[PX_GROUPS.length];

    /** A qué grupo pertenece una sección antigua (para el buscador y los atajos). Null = "Lo esencial". */
    static String pxGroupOf(String id) {
        if (id == null) return null;
        if (id.startsWith("g_")) return id;
        switch (id) {
            case "esencial":
                return null;
            case "estilo":
            case "inicio":
                return "g_inicio";
            case "apps":
                return "g_apps";
            case "bloqueo":
                return "g_bloqueo";
            case "isla":
                return "g_isla";
            case "musica":
            case "ia":
                return "g_musica";
            case "auri":
                return "g_auri";
            case "anim":
            case "glass":
                return "g_efectos";
            case "facil":
                return "g_facil";
            default:
                return "g_sistema";
        }
    }

    static String pxGroupTitle(String id) {
        String g = pxGroupOf(id);
        if (g == null) return "Lo esencial";
        for (int i = 0; i < PX_GROUPS.length; i++) if (PX_GROUPS[i].equals(g)) return PX_GROUP_TITLES[i];
        return "Ajustes";
    }

    /** Lo que muestra cada grupo cuando lo abres. */
    private void pxFillGroup(String gid, LinearLayout box) {
        box.removeAllViews();
        switch (gid) {
            case "g_inicio":
                fillSection(0, box);
                break;
            case "g_apps":
                pxAppsGroup(box);
                break;
            case "g_bloqueo":
                fillSection(2, box);
                pxHead(box, "Pantalla");
                tog(box, "Fondo negro AMOLED", "Todas las pantallas de bloqueo sobre negro puro: ahorra batería", prefs.getBoolean("lockAmoled", true), () -> {
                    prefs.edit().putBoolean("lockAmoled", !prefs.getBoolean("lockAmoled", true)).apply();
                    prevEpoch++;
                });
                break;
            case "g_isla":
                pxIslandPage(box);
                break;
            case "g_musica":
                pxMusicPage(box);
                pxHead(box, "Asistente y modos");
                fillSection(8, box);
                break;
            case "g_auri":
                pxAuriHero(box);
                fillSection(4, box);
                break;
            case "g_efectos":
                pxAnimPage(box);
                pxHead(box, "Vidrio");
                pxGlassPage(box);
                break;
            case "g_facil":
                pxEasyPage(box);
                break;
            default:
                pxBatteryPage(box);
                pxHead(box, "Sistema");
                fillSection(7, box);
                pxAbout(box);
                break;
        }
        pixelize(box, 0);
    }

    /** Apps e íconos: opciones del menú que usas y cómo se ven los íconos. */
    private void pxAppsGroup(LinearLayout b) {
        int dm = drawerMode();
        if (dm == 0) {
            pxHead(b, "Menú en rueda");
            tog(b, "Íconos de la rueda con estilo", "Apagado = línea blanca", prefs.getInt("arcIcons", 0) != 0, () -> {
                prefs.edit().putInt("arcIcons", prefs.getInt("arcIcons", 0) == 0 ? 1 : 0).apply();
                applyColors();
            });
        } else if (dm == 3) {
            pxHead(b, "Menú circular");
            segRow(b, "Forma", new String[]{"Esfera", "Panal"}, prefs.getInt("orbitMode", 0), w -> {
                prefs.edit().putInt("orbitMode", w).apply();
                if (orbitDrawer != null) orbitDrawer.setMode(w, false);
            });
            Runnable orbLive = () -> {
                if (orbitDrawer != null) orbitDrawer.readSizes();
            };
            stepRow(b, "Tamaño de los íconos (%)", "orbIcon", 100, 60, 150, 10, "%", orbLive);
            stepRow(b, "Tamaño de la esfera (%)", "orbSize", 100, 70, 140, 10, "%", orbLive);
        }
        pxHead(b, "Íconos");
        tog(b, "Íconos con tema", "Todos del mismo tono, como en Pixel", IconCache.style == IconCache.ST_MONO, () -> {
            if (IconCache.style == IconCache.ST_MONO) applyIconStyle(prefs.getInt("iconStyleThemed", IconCache.ST_LIQUID));
            else {
                prefs.edit().putInt("iconStyleThemed", IconCache.style).apply();
                applyIconStyle(IconCache.ST_MONO);
            }
        });
        TextView ih = text("Acabado de los íconos", 13, MUTED, "sans-serif-medium");
        ih.setTag("srch:acabado iconos");
        b.addView(ih);
        b.addView(iconGallery());
        srow(b, "Forma, tamaño y nombres", "Estudio de íconos", () -> {
            closeSettingsSheet();
            ui.postDelayed(this::showIconStudio, 260);
        });
    }

    private String pxGroupSummary(String gid) {
        switch (gid) {
            case "g_inicio":
                return panelOn() ? STYLE_NAMES[homeStyle()] : "Inicio clásico";
            case "g_apps":
                return "Menú " + DRAWER_NAMES[drawerMode()].toLowerCase(ES) + " · íconos " + IconCache.STYLE_NAMES[IconCache.style].toLowerCase(ES);
            case "g_bloqueo":
                return "Estilo, reloj y siempre visible";
            case "g_isla": {
                int sh = Math.max(0, Math.min(IslandView.SHAPES.length - 1, prefs.getInt("islShape", 0)));
                return "Forma " + IslandView.SHAPES[sh].toLowerCase(ES) + ", tamaño y luces";
            }
            case "g_musica":
                return appLabelOr(MediaListener.musicPackage(this), "DMG Sound") + " · " + aiName();
            case "g_auri":
                return petOn() ? AuriPainter.SKIN_NAMES[Math.max(0, Math.min(AuriPainter.SKIN_NAMES.length - 1, prefs.getInt("auriSkin", AuriPainter.SKIN_MANDA)))] : "Oculto";
            case "g_efectos":
                return new String[]{"Rápidas", "Normales", "Suaves"}[Math.max(0, Math.min(2, prefs.getInt("animSpeed", 1)))] + (glassAll() ? " · vidrio activo" : " · sin vidrio");
            case "g_facil":
                return (prefs.getBoolean("easyMode", false) ? "Modo fácil activo" : "Letra normal") + (kidMode() ? " · niños" : "");
            default:
                return "Memoria, ahorro y permisos";
        }
    }

    private void pxMain(LinearLayout b) {
        // tarjeta de perfil con Auri
        LinearLayout prof = new LinearLayout(this);
        prof.setGravity(Gravity.CENTER_VERTICAL);
        prof.setPadding(dp(16), dp(14), dp(16), dp(14));
        prof.setBackground(round(pxSurface(), 26));
        prof.setTag("gap");
        PixelUi.AuriBadge ab = new PixelUi.AuriBadge(this, prefs.getInt("auriSkin", AuriPainter.SKIN_MANDA), Theme.tone(cAccent(), 1f) & 0x33FFFFFF | 0x33000000);
        prof.addView(ab, new LinearLayout.LayoutParams(dp(58), dp(58)));
        LinearLayout pc = new LinearLayout(this);
        pc.setOrientation(LinearLayout.VERTICAL);
        pc.addView(text(panelName().isEmpty() ? "Auri" : panelName(), 20, uiFg(), "sans-serif-medium"));
        pc.addView(text("Aura · " + (panelOn() ? STYLE_NAMES[homeStyle()] : "Inicio clásico"), 14, MUTED, "sans-serif"));
        prof.addView(pc, lp(0, -2, 16, 0, 0, 0));
        ((LinearLayout.LayoutParams) pc.getLayoutParams()).weight = 1;
        prof.setForeground(new android.graphics.drawable.RippleDrawable(android.content.res.ColorStateList.valueOf(Theme.ov(0x22FFFFFF)), null, round(0xFFFFFFFF, 26)));
        prof.setOnClickListener(v -> pxJump("g_auri"));
        b.addView(prof, lp(-1, -2, 0, 0, 0, 10));
        // buscador
        LinearLayout sr = new LinearLayout(this);
        sr.setGravity(Gravity.CENTER_VERTICAL);
        sr.setPadding(dp(18), 0, dp(18), 0);
        sr.setBackground(round(pxSurface(), 28));
        sr.setTag("gap");
        View si = new View(this);
        si.setBackground(new PixelUi.Icon(PixelUi.IC_SEARCH, 0, MUTED));
        sr.addView(si, new LinearLayout.LayoutParams(dp(22), dp(22)));
        sr.addView(text("Buscar un ajuste", 16, MUTED, "sans-serif"), lp(-2, -2, 14, 0, 0, 0));
        sr.setForeground(new android.graphics.drawable.RippleDrawable(android.content.res.ColorStateList.valueOf(Theme.ov(0x22FFFFFF)), null, round(0xFFFFFFFF, 28)));
        sr.setOnClickListener(v -> pxPush("buscar", true));
        b.addView(sr, lp(-1, dp(54), 0, 0, 0, 14));
        // sugerencia (como las de Pixel) solo si falta algo importante
        if (!hasNotifAccess()) {
            LinearLayout sg = new LinearLayout(this);
            sg.setOrientation(LinearLayout.VERTICAL);
            sg.setPadding(dp(18), dp(16), dp(18), dp(14));
            sg.setBackground(round(Theme.tone(cAccent(), 0f), 26));
            sg.setTag("gap");
            sg.addView(text("Activa la Dynamic Island", 17, Theme.tone(cAccent(), 1f), "sans-serif-medium"));
            sg.addView(text("Aura necesita el acceso a notificaciones para mostrar tu música de DMG Sound en la isla y en el bloqueo.", 14, Theme.tone(cAccent(), 1f) & 0xCCFFFFFF, "sans-serif"), lp(-1, -2, 0, 4, 0, 10));
            TextView go = text("Activar", 14, Theme.tone(cAccent(), 0f), "sans-serif-medium");
            go.setBackground(round(Theme.tone(cAccent(), 1f), 20));
            go.setPadding(dp(18), dp(9), dp(18), dp(9));
            go.setOnClickListener(v -> safeStart(new Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)));
            sg.addView(go, new LinearLayout.LayoutParams(-2, -2));
            b.addView(sg, lp(-1, -2, 0, 0, 0, 14));
        }
        // ── Lo esencial: lo que casi todos cambian, sin abrir nada ──
        int from = b.getChildCount();
        pxHero(b);
        pxHead(b, "Apariencia");
        b.addView(themePicker());
        b.addView(pxPalette());
        pxHead(b, "Lo básico");
        segRow(b, "Menú de apps", DRAWER_NAMES, drawerMode(), w -> {
            setDrawerMode(w);
            refreshSettings();
        });
        editRow(b, "Tu nombre", "panelName", "", false, this::refreshPanel);
        srow(b, "Fondo de pantalla", "Galería o fondos de Samsung", () -> safeStart(Intent.createChooser(new Intent(Intent.ACTION_SET_WALLPAPER), "Fondo de pantalla")));
        pixelize(b, from);
        // ── Personaliza más: un grupo abierto a la vez ──
        TextView more = text("Personaliza más", 22, uiFg(), "sans-serif");
        more.setTag("gap");
        more.setPadding(dp(10), dp(22), dp(10), dp(10));
        b.addView(more, new LinearLayout.LayoutParams(-1, -2));
        pxGroupIds.clear();
        pxGroupViews.clear();
        for (int i = 0; i < PX_GROUPS.length; i++) pxGroupRow(b, i);
        pxRestyleGroups();
        TextView foot = text("Aura · by: Diego García", 12.5f, FAINT, "sans-serif");
        foot.setGravity(Gravity.CENTER);
        foot.setTag("foot");
        b.addView(foot, lp(-1, -2, 0, 22, 0, 0));
    }

    /** Vista previa grande del bloqueo y del inicio; cada una abre su grupo. */
    private void pxHero(LinearLayout b) {
        LinearLayout hero = new LinearLayout(this);
        hero.setGravity(Gravity.CENTER);
        hero.setPadding(dp(10), dp(16), dp(10), dp(16));
        int tw = (getResources().getDisplayMetrics().widthPixels - dp(28) - dp(56)) / 2;
        int th = Math.round(tw * screenH() / (float) screenW());
        final ImageView lv = new ImageView(this), hv = new ImageView(this);
        for (ImageView iv : new ImageView[]{lv, hv}) {
            iv.setScaleType(ImageView.ScaleType.CENTER_CROP);
            iv.setBackground(round(0xFF15161A, 22));
            iv.setClipToOutline(true);
            iv.setElevation(dp(3));
        }
        LinearLayout c1 = new LinearLayout(this), c2 = new LinearLayout(this);
        c1.setOrientation(LinearLayout.VERTICAL);
        c2.setOrientation(LinearLayout.VERTICAL);
        c1.setGravity(Gravity.CENTER_HORIZONTAL);
        c2.setGravity(Gravity.CENTER_HORIZONTAL);
        c1.addView(lv, new LinearLayout.LayoutParams(tw, th));
        c2.addView(hv, new LinearLayout.LayoutParams(tw, th));
        c1.addView(text("Bloqueo", 13.5f, MUTED, "sans-serif-medium"), lp(-2, -2, 0, 8, 0, 0));
        c2.addView(text("Inicio", 13.5f, MUTED, "sans-serif-medium"), lp(-2, -2, 0, 8, 0, 0));
        hero.addView(c1, lp(-2, -2, 0, 0, 14, 0));
        hero.addView(c2);
        lv.setOnClickListener(v -> pxJump("g_bloqueo"));
        hv.setOnClickListener(v -> pxJump("g_inicio"));
        b.addView(hero);
        ui.postDelayed(() -> {
            try {
                hv.setImageBitmap(previewCached("h", homeStyle(), this::previewHome));
                lv.setImageBitmap(previewCached("l", prefs.getInt("lockStyle", 0), this::previewLockThumb));
            } catch (Throwable ignored) {
            }
        }, 40);
    }

    /** Fila de un grupo: ícono de color, título, resumen de lo que tienes puesto y flecha. */
    private void pxGroupRow(LinearLayout b, int gi) {
        final String gid = PX_GROUPS[gi];
        LinearLayout r = new LinearLayout(this);
        r.setGravity(Gravity.CENTER_VERTICAL);
        r.setPadding(dp(16), dp(14), dp(12), dp(14));
        r.setTag("grp");
        int col = PX_GROUP_COLORS[gi];
        View ic = new View(this);
        ic.setBackground(new PixelUi.Icon(PX_GROUP_ICONS[gi], glassSettings() ? (col & 0x00FFFFFF) | 0xE6000000 : col, Theme.tone(col, 0f)));
        r.addView(ic, new LinearLayout.LayoutParams(dp(40), dp(40)));
        LinearLayout c = new LinearLayout(this);
        c.setOrientation(LinearLayout.VERTICAL);
        c.addView(text(PX_GROUP_TITLES[gi], 17, uiFg(), "sans-serif"));
        String sum = "";
        try {
            sum = pxGroupSummary(gid);
        } catch (Throwable ignored) {
        }
        TextView s = text(sum, 13.5f, MUTED, "sans-serif");
        s.setSingleLine(true);
        s.setEllipsize(TextUtils.TruncateAt.END);
        c.addView(s);
        r.addView(c, lp(0, -2, 16, 0, 8, 0));
        ((LinearLayout.LayoutParams) c.getLayoutParams()).weight = 1;
        TextView chev = text("›", 26, MUTED, "sans-serif-light");
        chev.setGravity(Gravity.CENTER);
        chev.setIncludeFontPadding(false);
        r.addView(chev, new LinearLayout.LayoutParams(dp(28), dp(28)));
        r.setContentDescription(PX_GROUP_TITLES[gi]);
        r.setOnClickListener(v -> {
            v.performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK);
            pxToggleGroup(gid, false);
        });
        b.addView(r, new LinearLayout.LayoutParams(-1, -2));
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setTag("gap");
        box.setVisibility(View.GONE);
        b.addView(box, new LinearLayout.LayoutParams(-1, -2));
        pxGroupIds.add(gid);
        pxGroupViews.add(new View[]{r, box, chev});
        if (gid.equals(pxOpen)) {
            try {
                pxFillGroup(gid, box);
            } catch (Throwable t) {
                box.removeAllViews();
            }
            box.setVisibility(View.VISIBLE);
            chev.setRotation(90);
        }
    }

    /** Esquinas como en Pixel: la lista es una tarjeta, y se abre en dos donde hay un grupo abierto. */
    private void pxRestyleGroups() {
        int n = pxGroupViews.size();
        float big = dp(26), sm = dp(6);
        int surf = pxSurface();
        for (int i = 0; i < n; i++) {
            View r = pxGroupViews.get(i)[0];
            boolean selfOpen = pxGroupIds.get(i).equals(pxOpen);
            boolean prevOpen = i > 0 && pxGroupIds.get(i - 1).equals(pxOpen);
            float top = i == 0 || prevOpen ? big : sm, bot = i == n - 1 || selfOpen ? big : sm;
            float[] rad = {top, top, top, top, bot, bot, bot, bot};
            GradientDrawable g = new GradientDrawable();
            g.setColor(selfOpen ? Theme.tone(cAccent(), 0f) : surf);
            g.setCornerRadii(rad);
            if (glassSettings()) g.setStroke(1, Theme.ov(0x1FFFFFFF));
            r.setBackground(g);
            GradientDrawable m = new GradientDrawable();
            m.setColor(0xFFFFFFFF);
            m.setCornerRadii(rad);
            r.setForeground(new android.graphics.drawable.RippleDrawable(android.content.res.ColorStateList.valueOf(Theme.ov(0x22FFFFFF)), null, m));
            r.setClipToOutline(true);
            LinearLayout.LayoutParams ll = (LinearLayout.LayoutParams) r.getLayoutParams();
            ll.topMargin = i == 0 ? 0 : prevOpen ? dp(4) : dp(2);
            r.setLayoutParams(ll);
            View box = pxGroupViews.get(i)[1];
            LinearLayout.LayoutParams bl = (LinearLayout.LayoutParams) box.getLayoutParams();
            bl.topMargin = dp(10);
            bl.bottomMargin = dp(6);
            box.setLayoutParams(bl);
        }
    }

    /** Abre (o cierra) un grupo con una animación suave y lo sube hasta arriba. */
    void pxToggleGroup(String gid, boolean forceOpen) {
        int idx = pxGroupIds.indexOf(gid);
        if (idx < 0) return;
        boolean isOpen = gid.equals(pxOpen);
        if (isOpen && forceOpen) {
            pxChaseScroll(idx, true);
            return;
        }
        if (pxOpen != null) {
            int oi = pxGroupIds.indexOf(pxOpen);
            if (oi >= 0) pxCollapse(oi);
        }
        if (isOpen) {
            pxOpen = null;
            pxRestyleGroups();
            return;
        }
        pxOpen = gid;
        pxRestyleGroups();
        pxExpand(idx);
    }

    private void pxExpand(final int i) {
        final LinearLayout box = (LinearLayout) pxGroupViews.get(i)[1];
        View chev = pxGroupViews.get(i)[2];
        if (pxAnims[i] != null) pxAnims[i].cancel();
        try {
            pxFillGroup(pxGroupIds.get(i), box);
        } catch (Throwable t) {
            box.removeAllViews();
            TextView err = text("No pude abrir esta parte. Cierra y vuelve a abrir Ajustes.", 14, MUTED, "sans-serif");
            err.setTag("head");
            box.addView(err);
        }
        box.setVisibility(View.VISIBLE);
        chev.animate().rotation(90).setDuration((long) (300 * animK())).setInterpolator(PixelUi.EMPH).start();
        View parent = (View) box.getParent();
        int w = parent.getWidth() - parent.getPaddingLeft() - parent.getPaddingRight();
        if (w <= 0 || animK() <= 0.01f) {
            box.getLayoutParams().height = -2;
            box.requestLayout();
            pxChaseScroll(i, true);
            return;
        }
        box.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY), View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED));
        final int h = Math.max(1, box.getMeasuredHeight());
        box.getLayoutParams().height = 1;
        box.setAlpha(0f);
        box.requestLayout();
        android.animation.ValueAnimator va = android.animation.ValueAnimator.ofFloat(0f, 1f);
        va.setDuration((long) (Math.min(520, 300 + h / 12) * animK()));
        va.setInterpolator(PixelUi.EMPH);
        va.addUpdateListener(a -> {
            float f = (float) a.getAnimatedValue();
            box.getLayoutParams().height = Math.max(1, Math.round(h * f));
            box.setAlpha(Math.min(1f, f * 1.4f));
            box.requestLayout();
            pxChaseScroll(i, false);
        });
        va.addListener(new android.animation.AnimatorListenerAdapter() {
            boolean cancelled;

            @Override
            public void onAnimationCancel(android.animation.Animator a) {
                cancelled = true;
            }

            @Override
            public void onAnimationEnd(android.animation.Animator a) {
                box.getLayoutParams().height = -2;
                box.setAlpha(1f);
                box.requestLayout();
                if (!cancelled) box.post(() -> pxChaseScroll(i, true));
            }
        });
        pxAnims[i] = va;
        va.start();
    }

    private void pxCollapse(final int i) {
        final LinearLayout box = (LinearLayout) pxGroupViews.get(i)[1];
        View chev = pxGroupViews.get(i)[2];
        if (pxAnims[i] != null) pxAnims[i].cancel();
        chev.animate().rotation(0).setDuration((long) (260 * animK())).setInterpolator(PixelUi.EMPH).start();
        final int h = box.getHeight();
        if (h <= 0 || box.getVisibility() != View.VISIBLE || animK() <= 0.01f) {
            box.removeAllViews();
            box.setVisibility(View.GONE);
            box.getLayoutParams().height = -2;
            return;
        }
        android.animation.ValueAnimator va = android.animation.ValueAnimator.ofFloat(1f, 0f);
        va.setDuration((long) (Math.min(420, 240 + h / 16) * animK()));
        va.setInterpolator(PixelUi.EMPH);
        va.addUpdateListener(a -> {
            float f = (float) a.getAnimatedValue();
            box.getLayoutParams().height = Math.max(1, Math.round(h * f));
            box.setAlpha(f);
            box.requestLayout();
        });
        va.addListener(new android.animation.AnimatorListenerAdapter() {
            boolean cancelled;

            @Override
            public void onAnimationCancel(android.animation.Animator a) {
                cancelled = true;
            }

            @Override
            public void onAnimationEnd(android.animation.Animator a) {
                if (cancelled) return;
                box.removeAllViews();   // suelta la memoria del grupo cerrado
                box.setVisibility(View.GONE);
                box.getLayoutParams().height = -2;
                box.setAlpha(1f);
            }
        });
        pxAnims[i] = va;
        va.start();
    }

    /** Lleva la fila del grupo hacia arriba; durante la animación la va siguiendo poco a poco. */
    private void pxChaseScroll(int i, boolean exact) {
        if (setScroll == null || i < 0 || i >= pxGroupViews.size()) return;
        View r = pxGroupViews.get(i)[0];
        int y = 0;
        for (View v = r; v != null && v != setScroll; v = v.getParent() instanceof View ? (View) v.getParent() : null) y += v.getTop();
        int target = Math.max(0, y - insetTop() - dp(64));
        int cur = setScroll.getScrollY();
        if (exact) setScroll.smoothScrollTo(0, target);
        else setScroll.scrollTo(0, cur + Math.round((target - cur) * 0.22f));
    }

    /** Fila de categoría: círculo de color con símbolo, título y resumen; abre su página. */
    private void pxNavRow(LinearLayout l, int icon, int color, final String id, String title, String sum) {
        LinearLayout r = new LinearLayout(this);
        r.setGravity(Gravity.CENTER_VERTICAL);
        r.setPadding(dp(16), dp(16), dp(16), dp(16));
        View ic = new View(this);
        ic.setBackground(new PixelUi.Icon(icon, glassSettings() ? (color & 0x00FFFFFF) | 0xE6000000 : color, Theme.tone(color, 0f)));
        r.addView(ic, new LinearLayout.LayoutParams(dp(42), dp(42)));
        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.addView(text(title, 17, uiFg(), "sans-serif"));
        TextView s = text(sum, 14, MUTED, "sans-serif");
        s.setSingleLine(true);
        s.setEllipsize(TextUtils.TruncateAt.END);
        col.addView(s);
        r.addView(col, lp(0, -2, 18, 0, 0, 0));
        ((LinearLayout.LayoutParams) col.getLayoutParams()).weight = 1;
        r.setTag("srch:" + (title + " " + sum).toLowerCase(ES));
        r.setOnClickListener(v -> {
            v.performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK);
            pxPush(id, true);
        });
        l.addView(r);
    }

    /** Título de sección dentro de una página (color de acento, como en Pixel). */
    private void pxHead(LinearLayout l, String t) {
        TextView h = text(t, 14, Theme.tone(cAccent(), 1f), "sans-serif-medium");
        h.setTag("head");
        l.addView(h);
    }

    /** Agrupa las filas en tarjetas redondeadas (esquinas grandes arriba y abajo del grupo, 2 dp entre filas). */
    private void pixelize(LinearLayout box, int from) {
        for (int i = box.getChildCount() - 1; i >= from; i--) if ("div".equals(box.getChildAt(i).getTag())) box.removeViewAt(i);
        int n = box.getChildCount();
        int i = from;
        int surf = pxSurface();
        while (i < n) {
            View v = box.getChildAt(i);
            if (isPxHeader(v)) {
                styleHeader((TextView) v, v.getTag());
                i++;
                continue;
            }
            if (pxSkip(v)) {
                i++;
                continue;
            }
            int j = i;
            while (j < n && !isPxHeader(box.getChildAt(j)) && !pxSkip(box.getChildAt(j))) j++;
            for (int k = i; k < j; k++) {
                View r = box.getChildAt(k);
                float big = dp(26), sm = dp(6);
                float top = k == i ? big : sm, bot = k == j - 1 ? big : sm;
                float[] rad = {top, top, top, top, bot, bot, bot, bot};
                GradientDrawable g = new GradientDrawable();
                g.setColor(surf);
                g.setCornerRadii(rad);
                if (glassSettings()) g.setStroke(1, Theme.ov(0x1FFFFFFF));
                r.setBackground(g);
                ViewGroup.LayoutParams lpp = r.getLayoutParams();
                LinearLayout.LayoutParams ll = lpp instanceof LinearLayout.LayoutParams ? (LinearLayout.LayoutParams) lpp : new LinearLayout.LayoutParams(-1, -2);
                ll.width = -1;
                ll.topMargin = k == i ? 0 : dp(2);
                ll.bottomMargin = k == j - 1 ? dp(10) : 0;
                ll.leftMargin = 0;
                ll.rightMargin = 0;
                r.setLayoutParams(ll);
                if (r instanceof HorizontalScrollView) {
                    r.setPadding(dp(14), dp(14), dp(14), dp(14));
                    ((HorizontalScrollView) r).setClipToPadding(false);
                } else r.setPadding(Math.max(r.getPaddingLeft(), dp(18)), Math.max(r.getPaddingTop(), dp(12)), Math.max(r.getPaddingRight(), dp(16)), Math.max(r.getPaddingBottom(), dp(12)));
                if (r.hasOnClickListeners()) {
                    GradientDrawable m = new GradientDrawable();
                    m.setColor(0xFFFFFFFF);
                    m.setCornerRadii(rad);
                    r.setForeground(new android.graphics.drawable.RippleDrawable(android.content.res.ColorStateList.valueOf(Theme.ov(0x22FFFFFF)), null, m));
                }
                r.setClipToOutline(true);
            }
            i = j;
        }
    }

    private static boolean pxSkip(View v) {
        Object t = v.getTag();
        return "gap".equals(t) || "foot".equals(t) || "grp".equals(t) || v.getVisibility() == View.GONE;
    }

    private static boolean isPxHeader(View v) {
        if (!(v instanceof TextView) || v.hasOnClickListeners()) return false;
        Object t = v.getTag();
        return t == null || "head".equals(t) || (t instanceof String && ((String) t).startsWith("srch:"));
    }

    private void styleHeader(TextView t, Object tag) {
        String s = t.getText().toString();
        boolean caption = !"head".equals(tag) && (s.length() > 38 || t.getCurrentTextColor() == FAINT);
        LinearLayout.LayoutParams ll = new LinearLayout.LayoutParams(-1, -2);
        if (caption) {
            t.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f * textK());
            t.setTextColor(MUTED);
            t.setPadding(dp(14), dp(2), dp(14), dp(10));
        } else {
            t.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14 * textK());
            t.setTextColor(Theme.tone(cAccent(), 1f));
            t.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
            t.setPadding(dp(14), dp(14), dp(14), dp(10));
        }
        t.setLayoutParams(ll);
        t.setBackground(null);
    }

    // ───────── buscador (índice fijo: no arma páginas por dentro, así no gasta memoria) ─────────

    static final String[][] PX_INDEX = {
            {"fondo pantalla wallpaper imagen foto", "Fondo de pantalla", "esencial"},
            {"color colores acento tono material you paleta", "Colores", "esencial"},
            {"iconos con tema monocromo themed", "Íconos con tema", "apps"},
            {"forma iconos estilo acabado tamaño nombres estudio", "Estilo y forma de los íconos", "apps"},
            {"skin estilo inicio pantalla principal diseño tema", "Estilo del inicio (skins)", "inicio"},
            {"widgets widget clima tiempo", "Widgets y clima", "inicio"},
            {"accesos barra dock apps favoritas nombre", "Accesos y nombre de la barra", "inicio"},
            {"cristal widgets iphone ios glass personalizable", "Inicio Cristal y sus widgets", "glass"},
            {"glass vidrio liquido transparente esmerilado desenfoque ios 27", "Modo Glass", "glass"},
            {"iconos de colores cristal ios", "Íconos Cristal iOS de colores", "glass"},
            {"cajon apps rueda lista menu circular cursiva", "Menú de apps", "esencial"},
            {"esfera panal circular tamaño", "Menú circular: forma y tamaño", "apps"},
            {"bloqueo lockscreen pantalla de bloqueo estilos", "Pantalla de bloqueo", "bloqueo"},
            {"siempre visible aod always on", "Siempre visible (AOD)", "bloqueo"},
            {"huella desbloqueo guia", "Guía de desbloqueo", "bloqueo"},
            {"isla dynamic island muesca barra superior camara", "Dynamic Island", "isla"},
            {"arco pulgar borde muesca lateral", "Arco y muesca lateral", "isla"},
            {"barra de estado hora bateria sistema ocultar", "Barra de estado", "isla"},
            {"musica dmg sound reproductor app audio", "App de música", "musica"},
            {"audifonos auriculares bluetooth abrir musica", "Abrir música con audífonos", "musica"},
            {"ecualizador eq barras", "Ecualizador", "musica"},
            {"ia inteligencia artificial claude chatgpt asistente meta", "Asistente IA", "ia"},
            {"modos juego concentracion musica", "Modos", "ia"},
            {"auri mascota personaje perrito cacao mandarina", "Auri", "auri"},
            {"whatsapp asoma contactos nombre curiosidades", "Auri en WhatsApp y avisos", "auri"},
            {"animaciones efectos destellos estrellas corazones", "Efectos y animaciones", "anim"},
            {"abrir app fuego desintegrar zoom", "Animación al abrir apps", "anim"},
            {"luz borde celestial notificacion", "Luz en el borde", "anim"},
            {"velocidad transiciones rapidas suaves", "Velocidad de las transiciones", "anim"},
            {"presentacion logo inicio splash", "Presentación al abrir", "anim"},
            {"facil letra grande texto tamaño accesibilidad abuelo", "Modo fácil y tamaño de letra", "facil"},
            {"niños niño control parental candado desinstalar", "Modo niños", "facil"},
            {"bateria ahorro consumo energia", "Ahorro de batería", "bateria"},
            {"memoria ram liberar rendimiento", "Memoria", "bateria"},
            {"permisos notificaciones uso acceso", "Permisos", "sistema"},
            {"predeterminado inicio launcher", "Usar Aura como inicio", "sistema"},
            {"datos corte dia", "Día de corte de tus datos", "sistema"},
            {"dock restablecer", "Restablecer dock", "sistema"},
            {"version acerca logo actualizacion", "Acerca de Aura", "acerca"},
            {"nombre tu nombre saludo", "Tu nombre", "esencial"},
            {"modo claro oscuro tema interfaz noche", "Modo claro u oscuro", "esencial"},
            {"isla forma circulo muesca gota pildora tamaño", "Forma y tamaño de la isla", "isla"},
    };

    private void pxSearch(final LinearLayout b) {
        final EditText q = new EditText(this);
        q.setHint("Buscar en Ajustes");
        q.setHintTextColor(FAINT);
        q.setTextColor(uiFg());
        q.setTextSize(17);
        q.setSingleLine(true);
        q.setBackground(round(pxSurface(), 28));
        q.setPadding(dp(22), 0, dp(22), 0);
        b.addView(q, lp(-1, dp(56), 0, 0, 0, 14));
        final LinearLayout res = new LinearLayout(this);
        res.setOrientation(LinearLayout.VERTICAL);
        b.addView(res);
        final Runnable fill = () -> {
            res.removeAllViews();
            String s = norm(q.getText().toString().trim());
            int shown = 0;
            for (String[] e : PX_INDEX) {
                if (!s.isEmpty() && !(norm(e[0]).contains(s) || norm(e[1]).contains(s))) continue;
                if (s.isEmpty() && shown >= 8) break;
                final String id = e[2];
                LinearLayout r = new LinearLayout(this);
                r.setOrientation(LinearLayout.VERTICAL);
                r.setPadding(dp(18), dp(14), dp(16), dp(14));
                r.addView(text(e[1], 16.5f, uiFg(), "sans-serif"));
                r.addView(text("Ajustes › " + pxGroupTitle(id), 13.5f, MUTED, "sans-serif"));
                r.setOnClickListener(v -> {
                    hideKeyboard();
                    pxOpen = pxGroupOf(id);
                    pxPop();
                    final String g = pxOpen;
                    ui.postDelayed(() -> pxJump(g == null ? "esencial" : g), 420);
                });
                res.addView(r);
                shown++;
            }
            if (shown == 0) {
                TextView none = text("No encontré ese ajuste. Prueba con otra palabra: fondo, reloj, música, Auri…", 14, MUTED, "sans-serif");
                none.setTag("head");
                none.setPadding(dp(14), dp(10), dp(14), 0);
                res.addView(none);
                return;
            }
            pixelize(res, 0);
        };
        q.addTextChangedListener(new TextWatcher() {
            public void beforeTextChanged(CharSequence a, int x, int y, int z) {
            }

            public void onTextChanged(CharSequence a, int x, int y, int z) {
            }

            public void afterTextChanged(Editable e) {
                fill.run();
            }
        });
        fill.run();
        q.requestFocus();
        ui.postDelayed(() -> {
            InputMethodManager imm = (InputMethodManager) getSystemService(INPUT_METHOD_SERVICE);
            if (imm != null) imm.showSoftInput(q, 0);
        }, 320);
    }

    static String norm(String s) {
        String n = java.text.Normalizer.normalize(s.toLowerCase(ES), java.text.Normalizer.Form.NFD);
        return n.replaceAll("\\p{M}", "");
    }

    static final int[] PX_PALETTE = {0xFFDDB8FF, 0xFFA8C7FA, 0xFF9EE7FF, 0xFF8FE3C7, 0xFFC6EE8F, 0xFFFFE08A, 0xFFFFB68A, 0xFFFFB1C8, 0xFFE8E8EC};

    /** Paleta tipo Material You: cada muestra con tres tonos; la actual lleva palomita. */
    private View pxPalette() {
        HorizontalScrollView hs = new HorizontalScrollView(this);
        hs.setHorizontalScrollBarEnabled(false);
        LinearLayout row = new LinearLayout(this);
        int cur = cAccent() | 0xFF000000;
        // primero, colores sacados del fondo actual
        java.util.LinkedHashSet<Integer> cols = new java.util.LinkedHashSet<>();
        try {
            Bitmap pv = previewCached("h", homeStyle(), this::previewHome);
            if (pv != null) {
                int w = pv.getWidth(), h = pv.getHeight();
                for (int k = 0; k < 4; k++) {
                    Bitmap q = Bitmap.createBitmap(pv, (k % 2) * w / 2, (k / 2) * h / 2, w / 2, h / 2);
                    cols.add(IconCache.colorOf(q) | 0xFF000000);
                    if (q != pv) q.recycle();
                }
            }
        } catch (Throwable ignored) {
        }
        for (int c : PX_PALETTE) cols.add(c);
        for (final int c : cols) {
            final boolean on = Math.abs(((c >> 16) & 255) - ((cur >> 16) & 255)) + Math.abs(((c >> 8) & 255) - ((cur >> 8) & 255)) + Math.abs((c & 255) - (cur & 255)) < 12;
            View sw = new View(this) {
                final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
                final RectF rr = new RectF();

                @Override
                protected void onDraw(Canvas cv) {
                    float w = getWidth(), h = getHeight(), r0 = Math.min(w, h) / 2f - dp(4);
                    float cx = w / 2f, cy = h / 2f;
                    rr.set(cx - r0, cy - r0, cx + r0, cy + r0);
                    p.setStyle(Paint.Style.FILL);
                    p.setColor(Theme.tone(c, 1f));
                    cv.drawArc(rr, 180, 180, true, p);
                    p.setColor(c);
                    cv.drawArc(rr, 90, 90, true, p);
                    p.setColor(PixelUi.mix(c, 0xFF000000, 0.45f));
                    cv.drawArc(rr, 0, 90, true, p);
                    if (on) {
                        p.setStyle(Paint.Style.STROKE);
                        p.setStrokeWidth(dp(2.5f));
                        p.setColor(uiFg());
                        cv.drawCircle(cx, cy, r0 + dp(2.5f), p);
                        p.setStyle(Paint.Style.FILL);
                        p.setColor(Theme.tone(c, 0f));
                        cv.drawCircle(cx, cy, dp(11), p);
                        p.setStyle(Paint.Style.STROKE);
                        p.setStrokeWidth(dp(2));
                        p.setStrokeCap(Paint.Cap.ROUND);
                        p.setColor(Theme.tone(c, 1f));
                        Path ck = new Path();
                        ck.moveTo(cx - dp(5), cy);
                        ck.lineTo(cx - dp(1.5f), cy + dp(3.5f));
                        ck.lineTo(cx + dp(5), cy - dp(3.5f));
                        cv.drawPath(ck, p);
                    }
                }
            };
            sw.setOnClickListener(v -> {
                v.performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK);
                SharedPreferences.Editor e = prefs.edit().putInt("cAccent", c);
                if (panelOn() && homeStyle() != 0) e.putInt("sa" + homeStyle(), c);
                e.apply();
                prevEpoch++;
                applyColors();
                refreshStyled();
                refreshSettings();
            });
            row.addView(sw, new LinearLayout.LayoutParams(dp(62), dp(62)));
        }
        hs.addView(row);
        return hs;
    }

    /** Cambia el acabado de todos los íconos (lo usan la galería, el tema y el modo Glass). */
    void applyIconStyle(int st) {
        IconCache.setStyle(st);
        if (arcOn()) prefs.edit().putInt("arcIcons", 1).apply();
        applyColors();
        if (list != null) list.setAdapter(adapter);
        iconsChanged();
        if (dock != null) dock.requestLayout();
    }

    // ───────── Modo Glass ─────────

    private void pxGlassPage(LinearLayout b) {
        TextView intro = text("Vidrio líquido como en iOS 27: los íconos se vuelven piezas de cristal de colores, el cajón de apps y los ajustes dejan ver tu fondo desenfocado. Tu estilo de inicio no cambia.", 13.5f, MUTED, "sans-serif");
        b.addView(intro);
        tog(b, "Usar Modo Glass", "Activa todo el vidrio de una vez", glassAll(), () -> setGlassAll(!glassAll()));
        pxHead(b, "Partes de vidrio");
        tog(b, "Íconos Cristal iOS de colores", "Squircle de color con borde de luz", IconCache.style == IconCache.ST_LIQUID, () -> {
            if (IconCache.style == IconCache.ST_LIQUID) applyIconStyle(prefs.getInt("iconStyleBeforeGlass", IconCache.ST_CIRCO));
            else {
                prefs.edit().putInt("iconStyleBeforeGlass", IconCache.style).apply();
                applyIconStyle(IconCache.ST_LIQUID);
            }
        });
        tog(b, "Cajón de apps de vidrio", "Se ve tu inicio desenfocado detrás", prefs.getBoolean("glassDrawer", glassAll()), () -> {
            prefs.edit().putBoolean("glassDrawer", !prefs.getBoolean("glassDrawer", glassAll())).apply();
            applyDrawerGlass();
        });
        tog(b, "Ajustes de vidrio", "Esta pantalla sobre tu fondo", glassSettings(), () -> {
            prefs.edit().putBoolean("glassSet", !glassSettings()).apply();
            pxRestart();
        });
        int gl = prefs.getInt("glassLvl", 0);
        segRow(b, "Tipo de vidrio", new String[]{"Transparente (iOS)", "Esmerilado", "Desenfocado"}, gl, w -> {
            prefs.edit().putInt("glassLvl", w).apply();
            prevEpoch++;
            refreshStyled();
            applyDrawerGlass();
        });
        pxHead(b, "Inicio de cristal");
        srow(b, panelOn() && homeStyle() == 46 ? "Inicio Cristal (en uso)" : "Usar el inicio Cristal", "Widgets de vidrio y apps con nombre, como en el iPhone", () -> {
            if (!(panelOn() && homeStyle() == 46)) {
                boolean prevP = panelOn();
                int prevS = homeStyle();
                applyStyleChoice(true, 46);
                showStyleUndo(STYLE_NAMES[46], prevP, prevS);
            }
        });
        if (panelOn() && homeStyle() == 46) glassEditor(b);
    }

    void setGlassAll(boolean on) {
        SharedPreferences.Editor e = prefs.edit().putBoolean("glassAll", on).putBoolean("glassDrawer", on).putBoolean("glassSet", on);
        if (on && IconCache.style != IconCache.ST_LIQUID) {
            e.putInt("iconStyleBeforeGlass", IconCache.style);
            e.apply();
            applyIconStyle(IconCache.ST_LIQUID);
        } else if (!on && IconCache.style == IconCache.ST_LIQUID) {
            e.apply();
            applyIconStyle(prefs.getInt("iconStyleBeforeGlass", IconCache.ST_CIRCO));
        } else e.apply();
        applyDrawerGlass();
        pxRestart();
    }

    /** Reabre Ajustes en la misma página (cuando cambia el fondo de la propia pantalla). */
    void pxRestart() {
        if (homeSheet == null || !homeSheet.isShowing()) return;
        pxLastRoute = new ArrayList<>();
        for (PxPage p : pxPages) pxLastRoute.add(p.id);
        pxKeepY = pxPages.isEmpty() ? 0 : pxPages.get(0).sc.getScrollY();
        final ArrayList<String> keep = pxLastRoute;
        pxClosing = true;
        homeSheet.setOnDismissListener(null);
        homeSheet.dismiss();
        pxPages.clear();
        pxLastRoute = keep;
        pxLastClose = System.currentTimeMillis();
        boolean kp = kidPass;
        ui.post(() -> {
            kidPass = kp;
            showSettings();
        });
    }

    int drawerBgColor() {
        if (prefs.getBoolean("glassDrawer", glassAll())) {
            return Theme.scrim(prefs.getInt("glassLvl", 0));
        }
        return Theme.solidScrim();
    }

    void applyDrawerGlass() {
        if (drawer != null && !arcOn()) drawer.setBackgroundColor(drawerBgColor());
    }

    // ───────── Dynamic Island ─────────

    private void pxIslandPage(LinearLayout b) {
        TextView intro = text("La isla vive junto a la cámara: muestra tu música con carátula y controles, la carga y los avisos, y se abre con un toque.", 13.5f, MUTED, "sans-serif");
        b.addView(intro);
        pxHead(b, "Dónde aparece");
        fillSection(6, b);
        tog(b, "Siempre visible", "Píldora negra junto a la cámara aunque no suene nada; tócala para tu música", prefs.getBoolean("islandAlways", true), () -> {
            prefs.edit().putBoolean("islandAlways", !prefs.getBoolean("islandAlways", true)).apply();
            if (homeIsland != null) {
                homeIsland.stop();
                root.removeView(homeIsland);
                homeIsland = null;
            }
            syncHomeIsland();
        });
        tog(b, "En el inicio (con cualquier skin)", "Tu música junto a la cámara, encima del estilo que uses", prefs.getBoolean("homeIsland", true), () -> {
            prefs.edit().putBoolean("homeIsland", !prefs.getBoolean("homeIsland", true)).apply();
            syncHomeIsland();
        });
        tog(b, "En la pantalla de bloqueo", "Música, carga y Auri sobre tu bloqueo", prefs.getBoolean("lockIsland", true), () ->
                prefs.edit().putBoolean("lockIsland", !prefs.getBoolean("lockIsland", true)).apply());
        pxHead(b, "Tamaño y forma");
        // vista previa en vivo: cambia al instante con cada − / +
        FrameLayout pv = new FrameLayout(this);
        GradientDrawable pg = new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, new int[]{0xFF6A4C93, 0xFF2A2350});
        pg.setCornerRadius(dp(26));
        pv.setBackground(pg);
        pv.setClipToOutline(true);
        final IslandView demo = new IslandView(this);
        demo.setPreview();
        pv.addView(demo, new FrameLayout.LayoutParams(-1, dp(150)));
        pv.setTag("gap");
        b.addView(pv, lp(-1, dp(150), 0, 0, 0, 8));
        // la isla cambia de tamaño según lo que muestra: aquí eliges cuál ver
        LinearLayout st = new LinearLayout(this);
        st.setTag("gap");
        st.setGravity(Gravity.CENTER);
        final String[] sn = {"Reposo", "Música", "Llamada", "Entrante", "Saludo"};
        final List<TextView> scs = new ArrayList<>();
        final int chOn = Theme.tone(cAccent(), 0f), chTx = Theme.tone(cAccent(), 1f);
        for (int i = 0; i < sn.length; i++) {
            final int k = i;
            TextView ch = text("", 13.5f, uiFg(), "sans-serif-medium");
            ch.setTag(sn[i]);
            ch.setSingleLine(true);
            ch.setPadding(dp(13), dp(8), dp(13), dp(8));
            ch.setOnClickListener(v -> {
                for (int j = 0; j < scs.size(); j++) paintChip(scs.get(j), j == k, chOn, chTx);
                demo.showDemo(k);
            });
            paintChip(ch, i == 1, chOn, chTx);
            st.addView(ch, lp(-2, -2, 3, 0, 3, 0));
            scs.add(ch);
        }
        HorizontalScrollView sth = new HorizontalScrollView(this);
        sth.setHorizontalScrollBarEnabled(false);
        sth.setFillViewport(true);
        sth.setTag("gap");
        sth.addView(st, new FrameLayout.LayoutParams(-2, -2, Gravity.CENTER_HORIZONTAL));
        b.addView(sth, lp(-1, -2, 0, 0, 0, 6));
        demo.post(() -> demo.showDemo(1));
        TextView tip = text("Así se ve en tu pantalla. Con música se alarga, en llamada se hace más grande y al tocarla se abre con el tiempo de la llamada. Al volver al inicio te saluda.", 12.5f, MUTED, "sans-serif");
        tip.setTag("gap");
        tip.setPadding(dp(14), dp(4), dp(14), dp(10));
        b.addView(tip);
        final Runnable live = () -> {
            Hub.callChanged(); // todas las islas releen sus ajustes al instante
            if (homeIsland != null) homeIsland.invalidate();
        };
        int shp = prefs.getInt("islShape", 0);
        segRow(b, "Forma", IslandView.SHAPES, shp, w -> {
            prefs.edit().putInt("islShape", w).apply();
            live.run();
            ui.postDelayed(this::refreshSettings, 200);
        });
        if (shp == 1 || shp == 3) stepRow(b, "Tamaño del círculo en reposo", "islCircle", 30, 14, 60, 2, "% dp", live);
        if (shp != 1) stepRow(b, "Redondez de las esquinas", "islRound", 100, 15, 100, 5, "%", live);
        if (shp >= 2) stepRow(b, "Curva donde se une al borde", "islEar", 9, 0, 24, 1, "% dp", live);
        stepRow(b, "Ancho (%)", "islW", 100, 30, 160, 5, "%", live);
        stepRow(b, "Altura (grosor de la isla)", "islH", 34, 10, 52, 2, "% dp", live);
        stepRow(b, "Posición (más abajo con +)", "islY", 0, -10, 40, 2, "% dp", live);
        stepRow(b, "Grosor del borde", "islStroke", 2, 0, 8, 1, "% dp", live);
        segRow(b, "Borde", new String[]{"Sin borde", "Color", "Degradado"}, prefs.getInt("islBorder", 0), w -> {
            prefs.edit().putInt("islBorder", w).apply();
            live.run();
            ui.postDelayed(this::refreshSettings, 200);
        });
        if (prefs.getInt("islBorder", 0) == 1) {
            HorizontalScrollView hs = new HorizontalScrollView(this);
            hs.setHorizontalScrollBarEnabled(false);
            final LinearLayout row = new LinearLayout(this);
            final int[] sw = {0xFFFFFFFF, 0xFF2E8BFF, 0xFFB43CFF, 0xFFFF2E9A, 0xFFFF8A1F, 0xFFFFD23F, 0xFF34C759, 0xFF00E0FF, 0xFFFF3B30};
            for (int i = 0; i < sw.length; i++) {
                final int col = sw[i];
                View v = new View(this);
                LinearLayout.LayoutParams sp = new LinearLayout.LayoutParams(dp(36), dp(36));
                sp.rightMargin = dp(12);
                v.setOnClickListener(x -> {
                    prefs.edit().putInt("islBorderCol", col).apply();
                    paintSwatches(row, sw, col);
                    live.run();
                });
                row.addView(v, sp);
            }
            paintSwatches(row, sw, prefs.getInt("islBorderCol", 0xFFFFFFFF));
            hs.addView(row);
            b.addView(hs);
        }
        segRow(b, "Animación", new String[]{"Suave", "Rebote", "Gelatina", "Respira"}, prefs.getInt("islAnim", 1), w -> {
            prefs.edit().putInt("islAnim", w).apply();
            live.run();
        });
        pxHead(b, "Luces");
        tog(b, "Halo de reproducción", "Al sonar música, la isla brilla con el color de la canción", prefs.getBoolean("islGlowMusic", true), () -> {
            prefs.edit().putBoolean("islGlowMusic", !prefs.getBoolean("islGlowMusic", true)).apply();
            live.run();
        });
        tog(b, "Avisos junto a la isla", "Llegan como un punto al lado de la isla con una onda verde. Tócalo para verlo o responder; deslízalo para descartarlo", prefs.getBoolean("islGlowNotif", true), () -> {
            prefs.edit().putBoolean("islGlowNotif", !prefs.getBoolean("islGlowNotif", true)).apply();
            live.run();
        });
        srow(b, "Probar un aviso", "Muestra cómo llega un aviso a la isla", () -> {
            closeSettingsSheet();
            ui.postDelayed(() -> IslandView.demoNotif(this), 600);
        });
        pxHead(b, "Llamadas");
        tog(b, "Llamadas encima de otras apps", "Tiempo de la llamada y botones contestar o colgar donde estés", prefs.getBoolean("islandCalls", true), () -> {
            boolean on = !prefs.getBoolean("islandCalls", true);
            prefs.edit().putBoolean("islandCalls", on).apply();
            if (on && !Settings.canDrawOverlays(this)) askOverlay();
        });
        pxHead(b, "Qué muestra");
        tog(b, "Carga de la batería", "Un destello verde al conectar el cargador", prefs.getBoolean("islandCharge", true), () ->
                prefs.edit().putBoolean("islandCharge", !prefs.getBoolean("islandCharge", true)).apply());
        tog(b, "Auri se mezcla con la isla", "Se acomoda en la punta, mueve la cola, se estira y baila con tu música", prefs.getBoolean("auriIsland", true), () -> {
            prefs.edit().putBoolean("auriIsland", !prefs.getBoolean("auriIsland", true)).apply();
            Hub.callChanged();
        });
        if (!hasNotifAccess()) srow(b, "Permitir leer la música", "Necesario para la carátula y los controles", () -> safeStart(new Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)));
    }

    // ───────── Música ─────────

    private void pxMusicPage(LinearLayout b) {
        String mp = MediaListener.musicPackage(this);
        TextView intro = text("Aura trata a " + appLabelOr(mp, "DMG Sound") + " como tu reproductor: la isla, el bloqueo, Auri y el botón de música lo usan.", 13.5f, MUTED, "sans-serif");
        b.addView(intro);
        fillSection(5, b);
        tog(b, "Abrir la música al conectar audífonos", "Bluetooth o con cable", prefs.getBoolean("autoMusic", true), () ->
                prefs.edit().putBoolean("autoMusic", !prefs.getBoolean("autoMusic", true)).apply());
        AppInfo a = mp == null ? null : byPkg(mp);
        if (a != null) srow(b, "Abrir " + a.label, "", this::openMusicApp);
    }

    // ───────── Auri ─────────

    private void pxAuriHero(LinearLayout b) {
        LinearLayout h = new LinearLayout(this);
        h.setGravity(Gravity.CENTER);
        h.setOrientation(LinearLayout.VERTICAL);
        h.setPadding(0, dp(8), 0, dp(14));
        PixelUi.AuriBadge ab = new PixelUi.AuriBadge(this, prefs.getInt("auriSkin", AuriPainter.SKIN_MANDA), (Theme.tone(cAccent(), 0f) & 0x00FFFFFF) | 0x99000000);
        h.addView(ab, new LinearLayout.LayoutParams(dp(112), dp(112)));
        TextView t = text(petOn() ? "Auri vive en tu inicio, el bloqueo, la isla y esta pantalla" : "Auri está escondida", 13.5f, MUTED, "sans-serif");
        t.setGravity(Gravity.CENTER);
        h.addView(t, lp(-1, -2, 0, 10, 0, 0));
        h.setTag("gap");
        b.addView(h);
    }

    // ───────── Animaciones ─────────

    private void pxAnimPage(LinearLayout b) {
        segRow(b, "Velocidad de las transiciones", new String[]{"Rápidas", "Normales", "Suaves"}, prefs.getInt("animSpeed", 1), w -> prefs.edit().putInt("animSpeed", w).apply());
        int fset = prefs.getInt("fxSet", 0), famt = prefs.getInt("fxAmount", 1);
        segRow(b, "Efectos en pantalla", new String[]{"Ninguno", "Suaves", "Muchos"}, fset == 0 ? 0 : famt >= 2 ? 2 : 1, w -> {
            int set = w == 0 ? 0 : w == 1 ? (1 | (1 << 8)) : (1 | 2 | 4 | 8);
            prefs.edit().putInt("fxSet", set).putInt("fxAmount", w == 2 ? 2 : 0).putBoolean("fxHome", true).putBoolean("fxLock", true).apply();
            if (ambient != null) ambient.load(prefs, "fxHome");
        });
        tog(b, "Presentación al abrir Aura", "El logo con Auri saludando", prefs.getBoolean("splashOn", false), () ->
                prefs.edit().putBoolean("splashOn", !prefs.getBoolean("splashOn", false)).apply());
        pxHead(b, "Detalles");
        fillSection(3, b);
    }

    // ───────── Modo fácil y niños ─────────

    float textK() {
        int s = prefs.getInt("textSize", 0);
        return s == 1 ? 1.12f : s == 2 ? 1.25f : 1f;
    }

    private void pxEasyPage(LinearLayout b) {
        TextView intro = text("Para que cualquiera lo use: letra más grande, íconos grandes con nombre y un candado para que los niños no cambien ni borren nada.", 13.5f, MUTED, "sans-serif");
        b.addView(intro);
        pxHead(b, "Ver mejor");
        segRow(b, "Tamaño de la letra", new String[]{"Normal", "Grande", "Muy grande"}, prefs.getInt("textSize", 0), w -> {
            prefs.edit().putInt("textSize", w).apply();
            refreshSettings();
        });
        tog(b, "Modo fácil", "Íconos grandes con nombre y letra grande", prefs.getBoolean("easyMode", false), () -> {
            boolean on = !prefs.getBoolean("easyMode", false);
            SharedPreferences.Editor e = prefs.edit().putBoolean("easyMode", on);
            if (on) {
                e.putInt("scaleBeforeEasy", Math.round(IconCache.scale * 100)).putInt("textSize", Math.max(1, prefs.getInt("textSize", 0)));
                e.apply();
                IconCache.setScale(118);
                IconCache.setLabels(true);
            } else {
                e.putInt("textSize", 0).apply();
                IconCache.setScale(prefs.getInt("scaleBeforeEasy", 100));
            }
            iconsChanged();
            if (list != null) list.setAdapter(adapter);
        });
        pxHead(b, "Para niños");
        tog(b, "Modo niños", "Pide una pregunta de adulto para entrar a Ajustes y quita \"Desinstalar\"", kidMode(), () -> {
            if (kidMode()) askAdult(() -> {
                prefs.edit().putBoolean("kidMode", false).apply();
                refreshSettings();
            });
            else {
                prefs.edit().putBoolean("kidMode", true).apply();
                kidPass = true;
                toast("Modo niños activado. Para volver a Ajustes te pediré una multiplicación.");
            }
        });
        tog(b, "Sin efectos que distraigan", "Quita destellos y brillos de la pantalla", prefs.getInt("fxSet", 0) == 0, () -> {
            boolean off = prefs.getInt("fxSet", 0) == 0;
            prefs.edit().putInt("fxSet", off ? (1 | (1 << 8)) : 0).apply();
            if (ambient != null) ambient.load(prefs, "fxHome");
        });
    }

    /** Pregunta de adulto (multiplicación) antes de algo que un niño no debería cambiar. */
    void askAdult(final Runnable ok) {
        final int a = 6 + (int) (Math.random() * 4), c = 6 + (int) (Math.random() * 4);
        final EditText in = new EditText(this);
        in.setInputType(InputType.TYPE_CLASS_NUMBER);
        in.setTextSize(22);
        in.setGravity(Gravity.CENTER);
        FrameLayout box = new FrameLayout(this);
        box.setPadding(dp(24), dp(8), dp(24), 0);
        box.addView(in);
        new AlertDialog.Builder(this, Theme.dlg())
                .setTitle("Pregunta para adultos")
                .setMessage("¿Cuánto es " + a + " × " + c + "?")
                .setView(box)
                .setPositiveButton("Entrar", (d, w) -> {
                    if (in.getText().toString().trim().equals(String.valueOf(a * c))) ok.run();
                    else toast("Esa no es. Pídele ayuda a un adulto 🙂");
                })
                .setNegativeButton("Cancelar", null)
                .show();
    }

    // ───────── Batería y rendimiento ─────────

    /** Memoria real de Aura (PSS): {total, java, nativa/imágenes, gráficos} en MB. */
    long[] auraMemory() {
        try {
            android.os.Debug.MemoryInfo mi = new android.os.Debug.MemoryInfo();
            android.os.Debug.getMemoryInfo(mi);
            long tot = mi.getTotalPss() / 1024;
            long jav = parseMem(mi.getMemoryStat("summary.java-heap")), nat = parseMem(mi.getMemoryStat("summary.native-heap")), gfx = parseMem(mi.getMemoryStat("summary.graphics"));
            if (tot > 0) return new long[]{tot, jav, nat, gfx};
        } catch (Throwable ignored) {
        }
        Runtime rt = Runtime.getRuntime();
        long jav = (rt.totalMemory() - rt.freeMemory()) >> 20, nat = android.os.Debug.getNativeHeapAllocatedSize() >> 20;
        return new long[]{jav + nat, jav, nat, 0};
    }

    private static long parseMem(String kb) {
        try {
            return kb == null ? 0 : Long.parseLong(kb.trim()) / 1024;
        } catch (Exception e) {
            return 0;
        }
    }

    private void pxBatteryPage(LinearLayout b) {
        final Runtime rt = Runtime.getRuntime();
        long[] m = auraMemory();
        LinearLayout st = new LinearLayout(this);
        st.setOrientation(LinearLayout.VERTICAL);
        st.addView(text(m[0] + " MB", 34, uiFg(), "sans-serif-light"));
        String det = "Memoria que usa Aura ahora";
        if (m[1] > 0 || m[2] > 0) det += " (código " + m[1] + " MB · imágenes " + m[2] + " MB" + (m[3] > 0 ? " · pantalla " + m[3] + " MB" : "") + ")";
        st.addView(text(det, 13.5f, MUTED, "sans-serif"));
        b.addView(st);
        srow(b, "Liberar memoria ahora", "Suelta imágenes y vistas previas guardadas", () -> {
            final long before = auraMemory()[0];
            prevCache.evictAll();
            Bg.trimTo(0);
            IconCache.trim();
            System.gc();
            ui.postDelayed(() -> {
                long after = auraMemory()[0];
                toast("Listo: " + Math.max(0, before - after) + " MB liberados");
                refreshSettings();
            }, 400);
        });
        pxHead(b, "Ahorro");
        tog(b, "Ahorro de batería", "Apaga efectos, luz celestial y ecualizador real", prefs.getBoolean("ecoMode", false), () -> {
            boolean on = !prefs.getBoolean("ecoMode", false);
            SharedPreferences.Editor e = prefs.edit().putBoolean("ecoMode", on);
            if (on) e.putInt("fxBeforeEco", prefs.getInt("fxSet", 0)).putInt("fxSet", 0).putBoolean("celestial", false).putBoolean("realEq", false);
            else e.putInt("fxSet", prefs.getInt("fxBeforeEco", 1 | (1 << 8))).putBoolean("celestial", true);
            e.apply();
            if (ambient != null) ambient.load(prefs, "fxHome");
        });
        TextView n = text("Aura ya limita la pantalla a 60 Hz, pausa las animaciones cuando no la ves y deja la isla quieta en modo siempre visible.", 12, FAINT, "sans-serif");
        b.addView(n);
    }

    // ───────── Acerca de ─────────

    private void pxAbout(LinearLayout b) {
        LinearLayout h = new LinearLayout(this);
        h.setOrientation(LinearLayout.VERTICAL);
        h.setGravity(Gravity.CENTER);
        h.setTag("gap");
        ImageView lg = new ImageView(this);
        try (java.io.InputStream in = getAssets().open("bg/aura_logo.webp")) {
            BitmapFactory.Options o = new BitmapFactory.Options();
            o.inSampleSize = 2;
            lg.setImageBitmap(BitmapFactory.decodeStream(in, null, o));
        } catch (Exception ignored) {
        }
        lg.setScaleType(ImageView.ScaleType.CENTER_CROP);
        lg.setBackground(round(0xFF000000, 44));
        lg.setClipToOutline(true);
        h.addView(lg, new LinearLayout.LayoutParams(dp(150), dp(150)));
        TextView nm = text("Aura", 30, TXT, "sans-serif-light");
        nm.setLetterSpacing(0.2f);
        h.addView(nm, lp(-2, -2, 0, 14, 0, 0));
        h.addView(text("by: Diego García", 14, TXT, "sans-serif"), lp(-2, -2, 0, 2, 0, 0));
        String ver = "";
        try {
            ver = getPackageManager().getPackageInfo(getPackageName(), 0).versionName;
        } catch (Exception ignored) {
        }
        h.addView(text("Versión " + ver + (panelName().isEmpty() ? "" : " · hecho para " + panelName()), 13.5f, MUTED, "sans-serif"), lp(-2, -2, 0, 4, 0, 18));
        b.addView(h);
        srow(b, "Buscar actualización", "Mira si hay una versión nueva de Aura", () -> Actualizacion.revisar(this, true));
        srow(b, "Ver la presentación", "El logo y Auri saludando", () -> {
            closeSettingsSheet();
            ui.postDelayed(this::showSplash, 320);
        });
    }

    // ── vistas previas en caché (la página entera se redibuja sin volver a pintar todo) ──
    static int prevEpoch;
    /** Vistas previas de Ajustes: máximo 10 MB; se sueltan al cerrar Ajustes. */
    private final android.util.LruCache<String, Bitmap> prevCache = new android.util.LruCache<String, Bitmap>(10 * 1024) {
        @Override
        protected int sizeOf(String k, Bitmap b) {
            return Math.max(1, b.getByteCount() / 1024);
        }
    };

    Bitmap previewCached(String kind, int st, java.util.function.IntFunction<Bitmap> render) {
        String k = kind + st + "|" + prevEpoch + "|" + (System.currentTimeMillis() / 300_000L);
        Bitmap b = prevCache.get(k);
        if (b == null || b.isRecycled()) {
            b = render.apply(st);
            if (b != null) prevCache.put(k, b);
        }
        return b;
    }

    /** Opciones en chips (Material 3): la elegida va rellena con palomita. */
    void segRow(LinearLayout l, String title, String[] opts, int sel, final java.util.function.IntConsumer pick) {
        LinearLayout r = new LinearLayout(this);
        r.setOrientation(LinearLayout.VERTICAL);
        r.setPadding(dp(2), dp(14), dp(2), dp(14));
        r.setTag("srch:" + (title + " " + TextUtils.join(" ", opts)).toLowerCase(ES));
        r.addView(text(title, 17, uiFg(), "sans-serif"));
        HorizontalScrollView hs = new HorizontalScrollView(this);
        hs.setHorizontalScrollBarEnabled(false);
        LinearLayout row = new LinearLayout(this);
        final List<TextView> cs = new ArrayList<>();
        final int on = Theme.tone(cAccent(), 0f), onTx = Theme.tone(cAccent(), 1f);
        final Runnable paint = () -> {
        };
        for (int i = 0; i < opts.length; i++) {
            final int k = i;
            TextView ch = text("", 14, uiFg(), "sans-serif-medium");
            ch.setPadding(dp(16), dp(9), dp(16), dp(9));
            ch.setTag(opts[i]);
            ch.setOnClickListener(v -> {
                v.performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK);
                for (int j = 0; j < cs.size(); j++) paintChip(cs.get(j), j == k, on, onTx);
                pick.accept(k);
            });
            paintChip(ch, i == sel, on, onTx);
            row.addView(ch, lp(-2, -2, 0, 0, 8, 0));
            cs.add(ch);
        }
        hs.addView(row);
        r.addView(hs, lp(-1, -2, 0, 10, 0, 0));
        l.addView(r);
        divider(l);
    }

    private void paintChip(TextView ch, boolean sel, int on, int onTx) {
        GradientDrawable g = new GradientDrawable();
        g.setCornerRadius(dp(10));
        if (sel) g.setColor(on);
        else g.setStroke(dp(1), Theme.ov(0x40FFFFFF));
        ch.setBackground(g);
        ch.setTextColor(sel ? onTx : uiFg());
        ch.setText((sel ? "✓  " : "") + ch.getTag());
    }

    /** Campo de texto en la misma pantalla: se guarda mientras escribes. */
    void editRow(LinearLayout l, String title, final String key, String def, boolean multi, final Runnable after) {
        LinearLayout r = new LinearLayout(this);
        r.setOrientation(LinearLayout.VERTICAL);
        r.setPadding(dp(2), dp(14), dp(2), dp(14));
        r.setTag("srch:" + title.toLowerCase(ES));
        r.addView(text(title, 17, uiFg(), "sans-serif"));
        final EditText e = new EditText(this);
        e.setText(prefs.getString(key, def));
        e.setTextColor(uiFg());
        e.setHintTextColor(FAINT);
        e.setHint(def.isEmpty() ? "Escribe aquí" : def);
        e.setTextSize(15.5f);
        e.setBackground(round(Theme.ov(0x14FFFFFF), 14));
        e.setPadding(dp(14), dp(11), dp(14), dp(11));
        if (multi) {
            e.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
            e.setMinLines(2);
        } else e.setSingleLine(true);
        final Runnable save = () -> {
            prefs.edit().putString(key, e.getText().toString().trim()).apply();
            if (after != null) after.run();
        };
        e.addTextChangedListener(new TextWatcher() {
            public void beforeTextChanged(CharSequence a, int b, int c, int d) {
            }

            public void onTextChanged(CharSequence a, int b, int c, int d) {
            }

            public void afterTextChanged(Editable x) {
                ui.removeCallbacks(save);
                ui.postDelayed(save, 450);
            }
        });
        r.addView(e, lp(-1, -2, 0, 10, 0, 0));
        l.addView(r);
        divider(l);
    }

    /** Número con − y + en la misma fila. */
    void stepRow(LinearLayout l, String title, final String key, int def, final int min, final int max, final int step, final String unit, final Runnable after) {
        LinearLayout r = new LinearLayout(this);
        r.setGravity(Gravity.CENTER_VERTICAL);
        r.setPadding(dp(2), dp(14), dp(2), dp(14));
        r.setTag("srch:" + title.toLowerCase(ES));
        r.addView(text(title, 17, uiFg(), "sans-serif"), new LinearLayout.LayoutParams(0, -2, 1));
        final TextView val = text(unit.replace("%", String.valueOf(prefs.getInt(key, def))), 15, uiFg(), "sans-serif-medium");
        val.setGravity(Gravity.CENTER);
        TextView minus = text("−", 19, uiFg(), "sans-serif-medium"), plus = text("+", 19, uiFg(), "sans-serif-medium");
        for (TextView b : new TextView[]{minus, plus}) {
            b.setGravity(Gravity.CENTER);
            b.setBackground(round(Theme.ov(0x1FFFFFFF), 18));
        }
        View.OnClickListener ck = v -> {
            int nv = Math.max(min, Math.min(max, prefs.getInt(key, def) + (v == plus ? step : -step)));
            prefs.edit().putInt(key, nv).apply();
            val.setText(unit.replace("%", String.valueOf(nv)));
            v.performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK);
            if (after != null) after.run();
        };
        minus.setOnClickListener(ck);
        plus.setOnClickListener(ck);
        r.addView(minus, new LinearLayout.LayoutParams(dp(40), dp(40)));
        r.addView(val, new LinearLayout.LayoutParams(dp(80), -2));
        r.addView(plus, new LinearLayout.LayoutParams(dp(40), dp(40)));
        l.addView(r);
        divider(l);
    }

    /** Fila Pixel: título grande y resumen debajo; abre una lista o hace una acción. */
    void srow(LinearLayout l, String title, String value, final Act act) {
        LinearLayout r = new LinearLayout(this);
        r.setGravity(Gravity.CENTER_VERTICAL);
        r.setPadding(dp(2), dp(16), dp(2), dp(16));
        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.addView(text(title, 17, uiFg(), "sans-serif"));
        if (value != null && !value.isEmpty()) {
            TextView v = text(value, 14, MUTED, "sans-serif");
            v.setMaxLines(2);
            v.setEllipsize(TextUtils.TruncateAt.END);
            col.addView(v, lp(-1, -2, 0, 2, 0, 0));
        }
        r.addView(col, new LinearLayout.LayoutParams(0, -2, 1));
        r.setTag("srch:" + (title + " " + (value == null ? "" : value)).toLowerCase(ES));
        r.setOnClickListener(v -> {
            v.performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK);
            act.run();
            ui.postDelayed(this::refreshSettings, 260);
        });
        l.addView(r);
        divider(l);
    }

    /** Interruptor Material 3: se mueve con animación y la acción se aplica al instante. */
    void tog(LinearLayout l, String title, String sub, boolean on, final Act act) {
        LinearLayout r = new LinearLayout(this);
        r.setGravity(Gravity.CENTER_VERTICAL);
        r.setPadding(dp(2), dp(15), dp(2), dp(15));
        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.addView(text(title, 17, uiFg(), "sans-serif"));
        if (sub != null && !sub.isEmpty()) col.addView(text(sub, 14, MUTED, "sans-serif"), lp(-1, -2, 0, 2, 0, 0));
        r.addView(col, new LinearLayout.LayoutParams(0, -2, 1));
        final PixelUi.Switch sw = new PixelUi.Switch(this, on, Theme.tone(cAccent(), 1f));
        r.addView(sw, lp(dp(60), dp(40), 12, 0, 0, 0));
        r.setTag("srch:" + (title + " " + (sub == null ? "" : sub)).toLowerCase(ES));
        r.setOnClickListener(v -> {
            v.performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK);
            sw.setOn(!sw.isOn(), true);
            act.run();
            ui.postDelayed(this::refreshSettings, 300);
        });
        l.addView(r);
        divider(l);
    }

    void divider(LinearLayout l) {
        View d = new View(this);
        d.setTag("div");
        d.setBackgroundColor(Theme.ov(0x14FFFFFF));
        l.addView(d, new LinearLayout.LayoutParams(-1, 1));
    }

    private void fillSection(int k, LinearLayout box) {
        switch (k) {
            case 0: // Inicio
                secStyle(box);
                if (panelOn() && HomeStylesView.takesPhoto(homeStyle())) {
                    boolean mine = Bg.hasUser("s" + homeStyle());
                    srow(box, "Foto del estilo", mine ? "Tu foto · toca para cambiarla" : "Pon una foto tuya en este estilo", this::pickStylePhoto);
                    if (mine) srow(box, "Quitar mi foto", "Vuelve a la imagen original", this::removeStylePhoto);
                }
                if (panelOn() && homeStyle() == 46) glassEditor(box);
                if (panelOn() && homeStyle() != 0 && prefs.contains("sa" + homeStyle())) {
                    final int cs = homeStyle();
                    srow(box, "Volver al color original del estilo", "El color lo eliges arriba, en Apariencia", () -> {
                        prefs.edit().remove("sa" + cs).apply();
                        prevEpoch++;
                        refreshStyled();
                        refreshSettings();
                    });
                }
                box.addView(text("Accesos de la barra", 13, MUTED, "sans-serif-medium"), lp(-2, -2, 0, 14, 0, 4));
                secSlots(box);
                divider(box);
                tog(box, "Inicio completo", "Mascota y widgets; apagado = tu boceto", !sketchHome(), () -> {
                    prefs.edit().putBoolean("sketchHome", !sketchHome()).apply();
                    applyHomeLayout();
                });
                tog(box, "Widgets Pixel abajo", "Apagado = fila de 4 apps", prefs.getBoolean("pixelWidgets", true), () -> {
                    prefs.edit().putBoolean("pixelWidgets", !prefs.getBoolean("pixelWidgets", true)).apply();
                    renderFavs();
                    updateMusicChip();
                });
                tog(box, "Clima en el widget", "", prefs.getBoolean("weatherOn", false), () -> {
                    if (prefs.getBoolean("weatherOn", false)) {
                        prefs.edit().putBoolean("weatherOn", false).apply();
                        widgets.setWeather(true, Integer.MIN_VALUE, -1, null);
                        refreshPanel();
                    } else enableWeather();
                });
                srow(box, "Colores avanzados", "Acento, fondo, barra y texto", this::showColors);
                break;
            case 1: // Apps e íconos
                secAppIcons(box);
                break;
            case 2: // Bloqueo
                buildLockSection(box);
                break;
            case 3: // Animaciones
                srow(box, "Animaciones ambientales", "Destellos, luces, estrellas, corazones, emojis", this::showFxSheet);
                {
                    final String[] fk = {"fuego", "desintegrar", "zoom"};
                    int fs = java.util.Arrays.asList(fk).indexOf(prefs.getString("fx", "fuego"));
                    segRow(box, "Al abrir una app", new String[]{"🔥 Fuego", "✨ Desintegrar", "Zoom"}, Math.max(0, fs), w -> prefs.edit().putString("fx", fk[w]).apply());
                }
                tog(box, "Luz en el borde", "Brilla con los avisos", prefs.getBoolean("edge", true), () -> {
                    prefs.edit().putBoolean("edge", !prefs.getBoolean("edge", true)).apply();
                    if (MediaListener.instance != null) MediaListener.instance.refreshOverlays();
                    if (!Settings.canDrawOverlays(this)) askOverlay();
                });
                tog(box, "Luz celestial", "Al llegar una notificación", prefs.getBoolean("celestial", true), () -> {
                    boolean on = !prefs.getBoolean("celestial", true);
                    prefs.edit().putBoolean("celestial", on).apply();
                    if (on) celestial.play(0xFFB9A4FF, island.getX() + island.getWidth() / 2f, island.getY() + island.getHeight() / 2f);
                    if (on && !Settings.canDrawOverlays(this)) toast("Para verla también dentro de otras apps, permite \"mostrar sobre otras apps\"");
                });
                tog(box, "Motivaciones en la muesca", "Toca dos veces la muesca", prefs.getBoolean("motiv", true), () -> {
                    boolean on = !prefs.getBoolean("motiv", true);
                    prefs.edit().putBoolean("motiv", on).apply();
                    if (on) showMotivation(null);
                });
                break;
            case 4: { // Auri
                String skin = AuriPainter.SKIN_NAMES[Math.max(0, Math.min(AuriPainter.SKIN_NAMES.length - 1, prefs.getInt("auriSkin", AuriPainter.SKIN_MANDA)))];
                tog(box, "Mostrar a Auri", "", petOn(), () -> setPetOn(!petOn()));
                segRow(box, "Personaje", AuriPainter.SKIN_NAMES, prefs.getInt("auriSkin", AuriPainter.SKIN_MANDA), w -> {
                    prefs.edit().putInt("auriSkin", w).apply();
                    pet.setSkin(w);
                    pet.goHome();
                    pet.celebrate();
                });
                tog(box, "Estilo pixel-art", "Apagado = suavecito", prefs.getBoolean("pixelPet", true), () -> {
                    boolean px = !prefs.getBoolean("pixelPet", true);
                    prefs.edit().putBoolean("pixelPet", px).apply();
                    pet.setPixel(px);
                    pet.goHome();
                });
                srow(box, "Que haga algo ahora", "Mago, fútbol, DJ…", () -> {
                    pet.goHome();
                    ui.postDelayed(() -> pet.startPlay(-1, true), 900);
                });
                tog(box, "Se asoma en WhatsApp", "", prefs.getBoolean("auriWa", true), () -> {
                    boolean on = !prefs.getBoolean("auriWa", true);
                    prefs.edit().putBoolean("auriWa", on).apply();
                    if (on && !Settings.canDrawOverlays(this)) askOverlay();
                    if (MediaListener.instance != null) MediaListener.instance.refreshOverlays();
                });
                tog(box, "Habla de tus avisos", "Grita los urgentes", prefs.getBoolean("petNotif", true), () ->
                        prefs.edit().putBoolean("petNotif", !prefs.getBoolean("petNotif", true)).apply());
                tog(box, "Curiosidades", "Datos curiosos cada tanto", prefs.getBoolean("curious", true), () ->
                        prefs.edit().putBoolean("curious", !prefs.getBoolean("curious", true)).apply());
                srow(box, "Contactos importantes", prefs.getString("vip", "").isEmpty() ? "Ninguno" : prefs.getString("vip", ""),
                        () -> askText("Nombres como aparecen en WhatsApp, separados por coma. Cuando te escriban, tu mascota se pone feliz.", "vip", "Mamá, Laura, Andrés"));
                break;
            }
            case 5: // Música
                srow(box, "App de música", appLabelOr(MediaListener.musicPackage(this), "Elegir"), this::pickMusicApp);
                tog(box, "Ecualizador con audio real", "Apagado = simulado", prefs.getBoolean("realEq", false), this::toggleRealEq);
                break;
            case 8: // IA y modos
                srow(box, "IA de la barra de abajo", aiName(), this::pickAi);
                srow(box, "Meta diaria de IA", fmtDur(prefs.getInt("aiGoal", 60) * 60_000L), this::pickAiGoal);
                srow(box, "Modos", "Música, juego, concentración · " + modeName(mode), this::showModes);
                break;
            case 6: // Barra y bordes
                tog(box, "Barra superior (isla)", "Apagada = halo en la cámara", topBar(), () -> {
                    prefs.edit().putBoolean("topBar", !topBar()).apply();
                    syncChrome();
                });
                tog(box, "Arco del pulgar", "Borde derecho", prefs.getBoolean("arc", true), () -> {
                    prefs.edit().putBoolean("arc", !prefs.getBoolean("arc", true)).apply();
                    syncChrome();
                });
                tog(box, "Muesca lateral de IA", "", prefs.getBoolean("edgeAi", true), () -> {
                    boolean on = !prefs.getBoolean("edgeAi", true);
                    prefs.edit().putBoolean("edgeAi", on).putBoolean("edgeOpen", true).apply();
                    if (on) edgeAi.setOpen(true, true);
                    syncChrome();
                    applyEdgePadding(true);
                });
                tog(box, "Ocultar barra de estado", "Más limpio, sin hora ni batería del sistema", prefs.getBoolean("hideStatus", true), () -> {
                    prefs.edit().putBoolean("hideStatus", !prefs.getBoolean("hideStatus", true)).apply();
                    applyStatusBar();
                });
                break;
            default: // Sistema
                srow(box, "Usar Aura como inicio", "", () -> safeStart(new Intent(Settings.ACTION_HOME_SETTINGS)));
                srow(box, "Permisos", "", this::showPermissions);
                stepRow(box, "Día de corte de tus datos", "cutDay", 1, 1, 28, 1, "Día %", this::refreshUsage);
                srow(box, "Restablecer dock", "", () -> saveFavs(defaultFavs()));
        }
    }

    /** Fondo de hojas (ajustes, estudio): vidrio Aero casi opaco, esquinas redondas. */
    android.graphics.drawable.Drawable sheetBg() {
        if (Theme.light) return new GlassDrawable(32, 0xF7FFFFFF, 0xF7EEF1F6, getResources().getDisplayMetrics().density);
        return new GlassDrawable(32, 0xF21E2B42, 0xF70A0F1A, getResources().getDisplayMetrics().density);
    }

    /** Estudio de íconos: estilo, tamaño y nombres, con vista previa en vivo. */
    void showIconStudio() {
        if (settingsSheet != null) return;
        final FrameLayout dim = new FrameLayout(this);
        dim.setBackgroundColor(0x8C000000);
        dim.setOnClickListener(v -> closeSettings());
        final LinearLayout sheet = new LinearLayout(this);
        sheet.setOrientation(LinearLayout.VERTICAL);
        sheet.setClickable(true);
        sheet.setPadding(dp(18), dp(10), dp(18), insetBottom + dp(16));
        sheet.setBackground(sheetBg());
        View handle = new View(this);
        handle.setBackground(round(Theme.ov(0x40FFFFFF), 3));
        LinearLayout.LayoutParams hp = new LinearLayout.LayoutParams(dp(40), dp(5));
        hp.gravity = Gravity.CENTER_HORIZONTAL;
        hp.bottomMargin = dp(12);
        sheet.addView(handle, hp);
        sheet.addView(text("Estudio de íconos", 24, TXT, "sans-serif-light"), lp(-2, -2, 4, 0, 0, 2));
        sheet.addView(text("Elige el acabado, la forma y el tamaño.", 13, MUTED, "sans-serif"), lp(-2, -2, 4, 0, 0, 14));

        // muestra en vivo
        final List<AppInfo> sample = new ArrayList<>();
        for (String k : favKeys()) {
            AppInfo a = byKey.get(k);
            if (a != null && sample.size() < 5) sample.add(a);
        }
        for (AppInfo a : apps) if (sample.size() < 5 && !sample.contains(a)) sample.add(a);
        final LinearLayout preview = new LinearLayout(this);
        preview.setGravity(Gravity.CENTER);
        preview.setPadding(dp(8), dp(16), dp(8), dp(16));
        preview.setBackground(GlassDrawable.dark(26, getResources().getDisplayMetrics().density));
        final ImageView[] pv = new ImageView[sample.size()];
        for (int i = 0; i < sample.size(); i++) {
            pv[i] = new ImageView(this);
            preview.addView(pv[i], new LinearLayout.LayoutParams(0, dp(54), 1));
        }
        sheet.addView(preview, lp(-1, -2, 0, 0, 0, 16));
        final int[] chosen = {IconCache.style};
        final int[] chosenShape = {IconCache.shape == IconCache.ORIGINAL ? IconCache.CIRCLE : IconCache.shape};
        final int[] size = {Math.round(IconCache.scale * 100)};
        final Runnable[] refresh = new Runnable[1];

        // estilos
        sheet.addView(sectionHead("ACABADO"), lp(-1, -2, 4, 0, 0, 8));
        HorizontalScrollView hs = new HorizontalScrollView(this);
        hs.setHorizontalScrollBarEnabled(false);
        LinearLayout chips = new LinearLayout(this);
        final List<LinearLayout> chipViews = new ArrayList<>();
        for (int st = 0; st < IconCache.STYLE_NAMES.length; st++) {
            final int fst = st;
            LinearLayout chip = new LinearLayout(this);
            chip.setOrientation(LinearLayout.VERTICAL);
            chip.setGravity(Gravity.CENTER);
            chip.setPadding(dp(12), dp(12), dp(12), dp(10));
            ImageView iv = new ImageView(this);
            chip.addView(iv, new LinearLayout.LayoutParams(dp(46), dp(46)));
            TextView tn = text(IconCache.STYLE_NAMES[st], 12, TXT, "sans-serif-medium");
            tn.setGravity(Gravity.CENTER);
            chip.addView(tn, lp(-2, -2, 0, 6, 0, 0));
            if (!sample.isEmpty()) {
                final AppInfo a0 = sample.get(0);
                bg.execute(() -> {
                    final Bitmap b = IconCache.preview(a0, dp(46), fst);
                    ui.post(() -> iv.setImageBitmap(b));
                });
            }
            chip.setOnClickListener(v -> {
                v.performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK);
                chosen[0] = fst;
                refresh[0].run();
            });
            chipViews.add(chip);
            chips.addView(chip, lp(-2, -2, 0, 0, 8, 0));
        }
        hs.addView(chips);
        sheet.addView(hs, lp(-1, -2, 0, 0, 0, 10));

        // paquete instalado (Arcticons, Lawnicons, cualquier paquete de F-Droid o Play)
        final TextView packTv = text("", 13, TXT, "sans-serif-medium");
        packTv.setPadding(dp(14), dp(11), dp(14), dp(11));
        packTv.setBackground(GlassDrawable.dark(18, getResources().getDisplayMetrics().density));
        final Runnable packLabel = () -> {
            String name = "Ninguno";
            for (String[] pk : IconCache.installedPacks()) if (pk[0].equals(IconCache.packPkg)) name = pk[1];
            packTv.setText("📦  Paquete instalado: " + name + "  ›");
        };
        packLabel.run();
        packTv.setOnClickListener(v -> {
            final List<String[]> packs = IconCache.installedPacks();
            if (packs.isEmpty()) {
                toast("No hay paquetes de íconos instalados. Instala uno gratis desde F-Droid o Play (Arcticons, Lawnicons, Delta…) y vuelve aquí.");
                return;
            }
            String[] names = new String[packs.size()];
            for (int i = 0; i < names.length; i++) names[i] = packs.get(i)[1];
            new AlertDialog.Builder(this, Theme.dlg())
                    .setTitle("Paquete de íconos")
                    .setItems(names, (d, w) -> {
                        IconCache.setPack(packs.get(w)[0]);
                        chosen[0] = IconCache.ST_PACK;
                        packLabel.run();
                        refresh[0].run();
                    }).show();
        });
        sheet.addView(packTv, lp(-1, -2, 0, 0, 0, 16));

        // formas
        sheet.addView(sectionHead("FORMA"), lp(-1, -2, 4, 0, 0, 8));
        HorizontalScrollView hs2 = new HorizontalScrollView(this);
        hs2.setHorizontalScrollBarEnabled(false);
        LinearLayout shapeRow = new LinearLayout(this);
        final List<LinearLayout> shapeViews = new ArrayList<>();
        final List<ImageView> shapeIcons = new ArrayList<>();
        for (int i = 0; i < IconCache.SHAPES.length; i++) {
            final int shp = IconCache.SHAPES[i];
            LinearLayout chip = new LinearLayout(this);
            chip.setOrientation(LinearLayout.VERTICAL);
            chip.setGravity(Gravity.CENTER);
            chip.setPadding(dp(10), dp(10), dp(10), dp(8));
            ImageView iv = new ImageView(this);
            chip.addView(iv, new LinearLayout.LayoutParams(dp(40), dp(40)));
            TextView tn = text(IconCache.SHAPE_NAMES[i], 11.5f, TXT, "sans-serif-medium");
            tn.setGravity(Gravity.CENTER);
            chip.addView(tn, lp(-2, -2, 0, 5, 0, 0));
            chip.setOnClickListener(v -> {
                v.performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK);
                chosenShape[0] = shp;
                refresh[0].run();
            });
            chip.setTag(shp);
            shapeViews.add(chip);
            shapeIcons.add(iv);
            shapeRow.addView(chip, lp(-2, -2, 0, 0, 8, 0));
        }
        hs2.addView(shapeRow);
        sheet.addView(hs2, lp(-1, -2, 0, 0, 0, 16));

        // tamaño
        LinearLayout sh = sectionHead("TAMAÑO");
        final TextView sizeTv = text(size[0] + "%", 12, TXT, "sans-serif-medium");
        sh.addView(sizeTv);
        sheet.addView(sh, lp(-1, -2, 4, 0, 0, 4));
        SeekBar sb = new SeekBar(this);
        sb.setMax(35);
        sb.setProgress(size[0] - 85);
        sb.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            public void onProgressChanged(SeekBar b, int v, boolean u) {
                size[0] = 85 + v;
                sizeTv.setText(size[0] + "%");
                for (ImageView i : pv) {
                    i.setScaleX(size[0] / 100f);
                    i.setScaleY(size[0] / 100f);
                }
            }

            public void onStartTrackingTouch(SeekBar b) {
            }

            public void onStopTrackingTouch(SeekBar b) {
            }
        });
        sheet.addView(sb, lp(-1, -2, 0, 0, 0, 12));

        // nombres + botón aplicar
        final boolean[] labels = {IconCache.labels};
        LinearLayout bottom = new LinearLayout(this);
        bottom.setGravity(Gravity.CENTER_VERTICAL);
        final TextView lab = text("", 14, TXT, "sans-serif-medium");
        lab.setPadding(dp(14), dp(10), dp(14), dp(10));
        lab.setBackground(GlassDrawable.dark(18, getResources().getDisplayMetrics().density));
        lab.setOnClickListener(v -> {
            labels[0] = !labels[0];
            lab.setText(labels[0] ? "Aa  Con nombres" : "Aa  Sin nombres");
        });
        lab.setText(labels[0] ? "Aa  Con nombres" : "Aa  Sin nombres");
        bottom.addView(lab);
        bottom.addView(new View(this), new LinearLayout.LayoutParams(0, 1, 1));
        TextView apply = button("Aplicar");
        apply.setOnClickListener(v -> {
            if (chosen[0] == IconCache.ST_PACK && IconCache.packPkg.isEmpty()) chosen[0] = IconCache.ST_GLASS;
            IconCache.setStyle(chosen[0]);
            IconCache.setShape(chosenShape[0]);
            IconCache.setScale(size[0]);
            IconCache.setLabels(labels[0]);
            closeSettings();
            list.setAdapter(adapter);
            iconsChanged();
            dock.requestLayout();
            say("¡Íconos nuevos! ✨", 2000);
        });
        bottom.addView(apply);
        sheet.addView(bottom, lp(-1, -2, 0, 4, 0, 6));
        sheet.addView(text("Tip: mantén presionada una app → \"Cambiar ícono…\" para usar tu propia imagen.", 12, FAINT, "sans-serif"),
                lp(-1, -2, 4, 10, 0, 0));

        refresh[0] = () -> {
            for (int i = 0; i < chipViews.size(); i++)
                chipViews.get(i).setBackground(i == chosen[0] ? round(0x335CF2B0, 20) : round(Theme.ov(0x14FFFFFF), 20));
            for (int i = 0; i < shapeViews.size(); i++) {
                final int shp = IconCache.SHAPES[i];
                shapeViews.get(i).setBackground(shp == chosenShape[0] ? round(0x335CF2B0, 18) : round(Theme.ov(0x14FFFFFF), 18));
                if (!sample.isEmpty()) {
                    final ImageView siv = shapeIcons.get(i);
                    final AppInfo a0 = sample.get(0);
                    final int st0 = chosen[0];
                    bg.execute(() -> {
                        final Bitmap b = IconCache.preview(a0, dp(40), st0, shp);
                        ui.post(() -> siv.setImageBitmap(b));
                    });
                }
            }
            for (int i = 0; i < sample.size(); i++) {
                final AppInfo a = sample.get(i);
                final ImageView iv = pv[i];
                final int st = chosen[0];
                iv.setScaleX(size[0] / 100f);
                iv.setScaleY(size[0] / 100f);
                bg.execute(() -> {
                    final Bitmap b = IconCache.preview(a, dp(54), st, chosenShape[0]);
                    ui.post(() -> {
                        iv.setImageBitmap(b);
                        iv.setAlpha(0f);
                        iv.setTranslationY(dp(6));
                        iv.animate().alpha(1f).translationY(0).setDuration(260).start();
                    });
                });
            }
        };
        refresh[0].run();

        dim.addView(sheet, new FrameLayout.LayoutParams(-1, -2, Gravity.BOTTOM));
        root.addView(dim, root.indexOfChild(fx), new FrameLayout.LayoutParams(-1, -1));
        settingsSheet = dim;
        syncPet();
        dim.setAlpha(0f);
        dim.animate().alpha(1f).setDuration(220).start();
        sheet.setTranslationY(getResources().getDisplayMetrics().heightPixels * 0.7f);
        sheet.animate().translationY(0).setDuration(460).setInterpolator(new DecelerateInterpolator(2.6f)).start();
    }

    // ───────── Editor de íconos por carátula ─────────

    static final int REQ_FACE = 12;
    int pendingFaceSlot = -1, pendingFaceStyle = -1;
    Runnable faceRefresh;

    AppInfo faceApp(String p) {
        if (p == null) return null;
        if (!"dial".equals(p)) return byPkg(p);
        for (String k : new String[]{"com.samsung.android.dialer", "com.google.android.dialer", "com.android.dialer"})
            if (byPkg(k) != null) return byPkg(k);
        return null;
    }

    /** Vuelve a leer los íconos propios de la carátula actual (galería, paquete, originales) y su tamaño. */
    void reloadFaceIcons() {
        final int st = homeStyle();
        final HomeStylesView.Slot[] ss = styleSlots;
        final AppInfo[] as = new AppInfo[ss.length];
        for (int i = 0; i < ss.length; i++) as[i] = ss[i] != null && ss[i].ok ? faceApp(stylePkgs[i]) : null;
        final int px = dp(72);
        if (styled != null) styled.setIconScale(FaceIcons.size(prefs, st) / 100f);
        bg.execute(() -> {
            final Bitmap[] out = new Bitmap[ss.length];
            for (int i = 0; i < ss.length; i++)
                if (ss[i] != null && ss[i].ok) out[i] = FaceIcons.resolve(this, st, i, as[i], px);
            ui.post(() -> {
                if (styleSlots != ss) return;
                for (int i = 0; i < ss.length; i++) if (ss[i] != null) ss[i].custom = out[i];
                if (styled != null) styled.invalidate();
                if (faceRefresh != null) faceRefresh.run();
            });
        });
    }

    /** Hoja para cambiar los íconos de la carátula que tienes puesta, con el inicio visible detrás. */
    void showFaceEditor(int focus) {
        if (settingsSheet != null) return;
        if (homeSheet != null && homeSheet.isShowing()) homeSheet.dismiss();
        final int st = homeStyle();
        if (!panelOn() || st == 0 || styled == null) {
            toast("Elige primero un estilo de inicio con accesos");
            return;
        }
        if (styleSlotsFor != st || styleAppCount != apps.size()) {
            resolveStyleSlots();
            styled.setSlots(styleSlots);
        }
        final int n = Math.min(styleSlots.length, slotsOf(st));
        if (n == 0) {
            toast("Esta carátula no tiene accesos de apps");
            return;
        }
        final int[] sel = {Math.max(0, Math.min(n - 1, focus))};
        final float den = getResources().getDisplayMetrics().density;

        final FrameLayout dim = new FrameLayout(this);
        dim.setBackgroundColor(0x2E000000);
        dim.setOnClickListener(v -> closeSettings());
        final LinearLayout sheet = new LinearLayout(this);
        sheet.setOrientation(LinearLayout.VERTICAL);
        sheet.setClickable(true);
        sheet.setPadding(dp(18), dp(10), dp(18), insetBottom + dp(16));
        sheet.setBackground(sheetBg());
        View handle = new View(this);
        handle.setBackground(round(Theme.ov(0x40FFFFFF), 3));
        LinearLayout.LayoutParams hp = new LinearLayout.LayoutParams(dp(40), dp(5));
        hp.gravity = Gravity.CENTER_HORIZONTAL;
        hp.bottomMargin = dp(12);
        sheet.addView(handle, hp);
        sheet.addView(text("Íconos de esta carátula", 24, TXT, "sans-serif-light"), lp(-2, -2, 4, 0, 0, 2));
        sheet.addView(text(STYLE_NAMES[st] + " · los cambios se ven al momento", 13, MUTED, "sans-serif"), lp(-2, -2, 4, 0, 0, 14));

        // ── accesos de la carátula ──
        sheet.addView(sectionHead("ACCESOS"), lp(-1, -2, 4, 0, 0, 8));
        HorizontalScrollView hs = new HorizontalScrollView(this);
        hs.setHorizontalScrollBarEnabled(false);
        hs.setClipToPadding(false);
        final LinearLayout cells = new LinearLayout(this);
        final List<View> cellViews = new ArrayList<>();
        final Paint cp = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
        final RectF cr = new RectF();
        for (int i = 0; i < n; i++) {
            final int k = i;
            View cell = new View(this) {
                float pick;
                long t0;

                @Override
                protected void onDraw(Canvas c) {
                    float w = getWidth(), h = getHeight(), cx = w / 2f, cy = dp(34);
                    boolean on = sel[0] == k;
                    float target = on ? 1f : 0f;
                    long now = android.os.SystemClock.uptimeMillis();
                    if (t0 == 0) t0 = now;
                    float dt = Math.min(48, now - t0) / 1000f;
                    t0 = now;
                    pick += (target - pick) * Math.min(1f, dt * 14f);
                    if (Math.abs(target - pick) > 0.004f) postInvalidateOnAnimation();
                    else pick = target;
                    cp.setStyle(Paint.Style.FILL);
                    cp.setColor(Theme.ov(0x14FFFFFF));
                    cr.set(dp(3), dp(3), w - dp(3), h - dp(3));
                    c.drawRoundRect(cr, dp(20), dp(20), cp);
                    if (pick > 0.01f) {
                        cp.setStyle(Paint.Style.STROKE);
                        cp.setStrokeWidth(dp(2));
                        cp.setColor((Math.round(pick * 255) << 24) | (cAccent() & 0xFFFFFF));
                        c.drawRoundRect(cr, dp(20), dp(20), cp);
                        cp.setStyle(Paint.Style.FILL);
                    }
                    float sz = dp(44) * (1f + pick * 0.08f);
                    HomeStylesView.Slot s = k < styleSlots.length ? styleSlots[k] : null;
                    if (s == null || !s.ok) {
                        cp.setColor(Theme.ov(0x33FFFFFF));
                        c.drawCircle(cx, cy, dp(5), cp);
                    } else if (s.custom != null && !s.custom.isRecycled()) {
                        cr.set(cx - sz / 2, cy - sz / 2, cx + sz / 2, cy + sz / 2);
                        c.drawBitmap(s.custom, null, cr, cp);
                    } else {
                        IconPack.button(c, s.pkg, s.label, s.cat, s.icon, s.mono, cx, cy, sz);
                        if (s.icon == null) Frames.later(this, 160);
                    }
                    String lb = s == null || !s.ok ? "Vacío" : s.label;
                    cp.setColor(on ? TXT : MUTED);
                    cp.setTextSize(dp(11));
                    cp.setTextAlign(Paint.Align.CENTER);
                    cp.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
                    CharSequence el = android.text.TextUtils.ellipsize(lb, new android.text.TextPaint(cp), w - dp(12), android.text.TextUtils.TruncateAt.END);
                    c.drawText(el.toString(), cx, h - dp(13), cp);
                }
            };
            cell.setOnClickListener(v -> {
                v.performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK);
                sel[0] = k;
                for (View o : cellViews) o.invalidate();
                v.animate().scaleX(0.92f).scaleY(0.92f).setDuration(90).withEndAction(() ->
                        v.animate().scaleX(1f).scaleY(1f).setDuration(260).setInterpolator(new android.view.animation.OvershootInterpolator(2.4f)).start()).start();
            });
            cellViews.add(cell);
            cells.addView(cell, lp(78, 96, 0, 0, 8, 0));
        }
        hs.addView(cells);
        sheet.addView(hs, lp(-1, -2, 0, 0, 0, 10));

        // acciones del acceso elegido
        HorizontalScrollView as = new HorizontalScrollView(this);
        as.setHorizontalScrollBarEnabled(false);
        LinearLayout acts = new LinearLayout(this);
        final Runnable reload = () -> reloadFaceIcons();
        String[][] actNames = {{"App", "Cambiar la app"}, {"Galería", "Imagen tuya"}, {"Paquete", "De otra app"}, {"Original", "A color"}, {"↺", "Restablecer"}};
        for (int a = 0; a < actNames.length; a++) {
            final int fa = a;
            LinearLayout chip = new LinearLayout(this);
            chip.setOrientation(LinearLayout.VERTICAL);
            chip.setPadding(dp(14), dp(9), dp(14), dp(9));
            chip.setBackground(round(Theme.ov(0x1AFFFFFF), 16));
            chip.addView(text(actNames[a][0], 14, TXT, "sans-serif-medium"));
            chip.addView(text(actNames[a][1], 11, MUTED, "sans-serif"));
            chip.setOnClickListener(v -> {
                v.performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK);
                final int i = sel[0];
                switch (fa) {
                    case 0:
                        pickStyleApp(i, null);
                        break;
                    case 1: {
                        pendingFaceSlot = i;
                        pendingFaceStyle = st;
                        Intent pick = new Intent(Intent.ACTION_GET_CONTENT).setType("image/*").addCategory(Intent.CATEGORY_OPENABLE);
                        try {
                            startActivityForResult(Intent.createChooser(pick, "Imagen para este acceso"), REQ_FACE);
                        } catch (Exception e) {
                            toast("No encontré una galería");
                        }
                        break;
                    }
                    case 2:
                        choosePackFor(st, i);
                        break;
                    case 3:
                        prefs.edit().putString("fi_" + st + "_" + i, "orig").apply();
                        reload.run();
                        break;
                    default:
                        FaceIcons.reset(this, st, i);
                        reload.run();
                }
            });
            acts.addView(chip, lp(-2, -2, 0, 0, 8, 0));
        }
        as.addView(acts);
        sheet.addView(as, lp(-1, -2, 0, 0, 0, 16));

        // ── aspecto de toda la carátula ──
        sheet.addView(sectionHead("ASPECTO DE TODOS"), lp(-1, -2, 4, 0, 0, 8));
        final LinearLayout looks = new LinearLayout(this);
        final Runnable[] paintLooks = new Runnable[1];
        for (int lk = 0; lk < FaceIcons.LOOKS.length; lk++) {
            final int flk = lk;
            TextView t = text(FaceIcons.LOOKS[lk], 14, TXT, "sans-serif-medium");
            t.setGravity(Gravity.CENTER);
            t.setPadding(0, dp(11), 0, dp(11));
            t.setOnClickListener(v -> {
                v.performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK);
                if (flk == 2) {
                    final List<String[]> packs = IconCache.installedPacks();
                    if (packs.isEmpty()) {
                        toast("No hay paquetes de íconos instalados. Instala uno (Arcticons, Lawnicons, Delta…) y vuelve aquí.");
                        return;
                    }
                    String[] names = new String[packs.size()];
                    for (int i = 0; i < names.length; i++) names[i] = packs.get(i)[1];
                    new AlertDialog.Builder(this, Theme.dlg())
                            .setTitle("Paquete para esta carátula")
                            .setItems(names, (d, w) -> {
                                prefs.edit().putInt("fiLook" + st, 2).putString("fiPack" + st, packs.get(w)[0]).apply();
                                paintLooks[0].run();
                                reload.run();
                            }).show();
                    return;
                }
                prefs.edit().putInt("fiLook" + st, flk).apply();
                paintLooks[0].run();
                reload.run();
            });
            looks.addView(t, new LinearLayout.LayoutParams(0, -2, 1));
        }
        paintLooks[0] = () -> {
            int cur = FaceIcons.look(prefs, st);
            for (int i = 0; i < looks.getChildCount(); i++) {
                TextView t = (TextView) looks.getChildAt(i);
                boolean on = i == cur;
                t.setBackground(round(on ? cAccent() : Theme.ov(0x14FFFFFF), 14));
                t.setTextColor(on ? 0xFF101216 : TXT);
                ((LinearLayout.LayoutParams) t.getLayoutParams()).setMargins(i == 0 ? 0 : dp(4), 0, i == looks.getChildCount() - 1 ? 0 : dp(4), 0);
            }
        };
        paintLooks[0].run();
        sheet.addView(looks, lp(-1, -2, 0, 0, 0, 16));

        // ── tamaño ──
        final TextView sizeTv = text("", 13, MUTED, "sans-serif-medium");
        LinearLayout sh = new LinearLayout(this);
        sh.setGravity(Gravity.CENTER_VERTICAL);
        sh.addView(sectionHead("TAMAÑO"), new LinearLayout.LayoutParams(0, -2, 1));
        sh.addView(sizeTv);
        sheet.addView(sh, lp(-1, -2, 4, 0, 4, 2));
        final SeekBar sb = new SeekBar(this);
        sb.setMax(80);
        sb.setProgress(FaceIcons.size(prefs, st) - 70);
        android.content.res.ColorStateList acc = android.content.res.ColorStateList.valueOf(cAccent());
        sb.setProgressTintList(acc);
        sb.setThumbTintList(acc);
        sb.setProgressBackgroundTintList(android.content.res.ColorStateList.valueOf(Theme.ov(0x40FFFFFF)));
        sizeTv.setText(FaceIcons.size(prefs, st) + " %");
        sb.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            int lastTick = -1;

            @Override
            public void onProgressChanged(SeekBar s, int pr, boolean user) {
                int v = 70 + Math.round(pr / 5f) * 5;
                sizeTv.setText(v + " %");
                if (styled != null) styled.setIconScale(v / 100f);
                if (user && v != lastTick) {
                    lastTick = v;
                    s.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK);
                }
            }

            @Override
            public void onStartTrackingTouch(SeekBar s) {
            }

            @Override
            public void onStopTrackingTouch(SeekBar s) {
                int v = 70 + Math.round(s.getProgress() / 5f) * 5;
                prefs.edit().putInt("fiSz" + st, v).apply();
                s.setProgress(v - 70);
                if (styled != null) styled.setIconScale(v / 100f);
            }
        });
        sheet.addView(sb, lp(-1, -2, 0, 0, 0, 12));

        LinearLayout bottom = new LinearLayout(this);
        bottom.setGravity(Gravity.CENTER_VERTICAL);
        TextView resetAll = text("Restablecer todo", 13, MUTED, "sans-serif-medium");
        resetAll.setPadding(dp(14), dp(10), dp(14), dp(10));
        resetAll.setBackground(round(Theme.ov(0x14FFFFFF), 16));
        resetAll.setOnClickListener(v -> {
            FaceIcons.resetAll(this, st, n);
            sb.setProgress(30);
            sizeTv.setText("100 %");
            paintLooks[0].run();
            reload.run();
        });
        bottom.addView(resetAll);
        bottom.addView(new View(this), new LinearLayout.LayoutParams(0, 1, 1));
        TextView done = button("Listo");
        done.setOnClickListener(v -> closeSettings());
        bottom.addView(done);
        sheet.addView(bottom, lp(-1, -2, 0, 4, 0, 4));

        faceRefresh = () -> {
            for (View o : cellViews) o.invalidate();
        };
        dim.addView(sheet, new FrameLayout.LayoutParams(-1, -2, Gravity.BOTTOM));
        root.addView(dim, root.indexOfChild(fx), new FrameLayout.LayoutParams(-1, -1));
        settingsSheet = dim;
        syncPet();
        dim.setAlpha(0f);
        dim.animate().alpha(1f).setDuration(220).start();
        sheet.setTranslationY(getResources().getDisplayMetrics().heightPixels * 0.6f);
        sheet.animate().translationY(0).setDuration(480).setInterpolator(new DecelerateInterpolator(2.6f)).start();
        // las celdas entran una tras otra
        for (int i = 0; i < cellViews.size(); i++) {
            View cv = cellViews.get(i);
            cv.setAlpha(0f);
            cv.setTranslationY(dp(18));
            cv.animate().alpha(1f).translationY(0).setStartDelay(140 + i * 28L).setDuration(380)
                    .setInterpolator(new DecelerateInterpolator(2.2f)).start();
        }
        final int fsel = sel[0];
        hs.post(() -> {
            View c0 = cellViews.get(fsel);
            hs.smoothScrollTo(Math.max(0, c0.getLeft() - dp(40)), 0);
        });
    }

    /** Elige un paquete instalado y luego el dibujo exacto para un acceso. */
    void choosePackFor(final int st, final int slot) {
        final List<String[]> packs = IconCache.installedPacks();
        if (packs.isEmpty()) {
            toast("No hay paquetes de íconos instalados. Instala uno (Arcticons, Lawnicons, Delta…) y vuelve aquí.");
            return;
        }
        String cur = FaceIcons.pack(prefs, st);
        if (packs.size() == 1) {
            showPackGrid(st, slot, packs.get(0)[0], packs.get(0)[1]);
            return;
        }
        String[] names = new String[packs.size()];
        for (int i = 0; i < names.length; i++) names[i] = packs.get(i)[1] + (packs.get(i)[0].equals(cur) ? "  ✓" : "");
        new AlertDialog.Builder(this, Theme.dlg())
                .setTitle("¿De qué paquete?")
                .setItems(names, (d, w) -> showPackGrid(st, slot, packs.get(w)[0], packs.get(w)[1])).show();
    }

    /** Cuadrícula con todos los íconos del paquete, con buscador; el sugerido para la app va primero. */
    void showPackGrid(final int st, final int slot, final String pack, String packName) {
        final AppInfo app = slot < stylePkgs.length ? faceApp(stylePkgs[slot]) : null;
        final List<String> all = new ArrayList<>();
        final List<String> shown = new ArrayList<>();
        final int cellPx = dp(56);
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(16), dp(6), dp(16), 0);
        final EditText q = new EditText(this);
        q.setHint("Buscar ícono…");
        q.setSingleLine(true);
        q.setTextColor(TXT);
        q.setHintTextColor(FAINT);
        q.setBackground(round(Theme.ov(0x14FFFFFF), 14));
        q.setPadding(dp(14), dp(10), dp(14), dp(10));
        box.addView(q, lp(-1, -2, 0, 0, 0, 8));
        final TextView info = text("Cargando " + packName + "…", 12, MUTED, "sans-serif");
        box.addView(info, lp(-2, -2, 4, 0, 0, 6));
        final android.widget.GridView grid = new android.widget.GridView(this);
        grid.setNumColumns(android.widget.GridView.AUTO_FIT);
        grid.setColumnWidth(dp(72));
        grid.setVerticalSpacing(dp(6));
        grid.setSelector(new android.graphics.drawable.ColorDrawable(0));
        final android.util.LruCache<String, Bitmap> mem = new android.util.LruCache<String, Bitmap>(4 * 1024) {
            @Override
            protected int sizeOf(String k, Bitmap b) {
                return b.getByteCount() / 1024;
            }
        };
        final BaseAdapter ad = new BaseAdapter() {
            @Override
            public int getCount() {
                return shown.size();
            }

            @Override
            public Object getItem(int i) {
                return shown.get(i);
            }

            @Override
            public long getItemId(int i) {
                return i;
            }

            @Override
            public View getView(int i, View cv, ViewGroup parent) {
                LinearLayout c = (LinearLayout) cv;
                if (c == null) {
                    c = new LinearLayout(MainActivity.this);
                    c.setOrientation(LinearLayout.VERTICAL);
                    c.setGravity(Gravity.CENTER_HORIZONTAL);
                    c.setPadding(0, dp(6), 0, dp(4));
                    ImageView iv = new ImageView(MainActivity.this);
                    c.addView(iv, new LinearLayout.LayoutParams(cellPx, cellPx));
                    TextView tv = text("", 10, MUTED, "sans-serif");
                    tv.setSingleLine(true);
                    tv.setEllipsize(android.text.TextUtils.TruncateAt.END);
                    tv.setGravity(Gravity.CENTER);
                    c.addView(tv, new LinearLayout.LayoutParams(dp(70), -2));
                }
                final String name = shown.get(i);
                final ImageView iv = (ImageView) c.getChildAt(0);
                ((TextView) c.getChildAt(1)).setText(FaceIcons.pretty(name));
                iv.setTag(name);
                Bitmap hit = mem.get(name);
                if (hit != null) iv.setImageBitmap(hit);
                else {
                    iv.setImageDrawable(null);
                    bg.execute(() -> {
                        if (!name.equals(iv.getTag())) return;
                        final Bitmap b = FaceIcons.packIcon(MainActivity.this, pack, name, cellPx);
                        if (b != null) mem.put(name, b);
                        ui.post(() -> {
                            if (name.equals(iv.getTag())) {
                                iv.setImageBitmap(b);
                                iv.setAlpha(0f);
                                iv.animate().alpha(1f).setDuration(160).start();
                            }
                        });
                    });
                }
                return c;
            }
        };
        grid.setAdapter(ad);
        box.addView(grid, new LinearLayout.LayoutParams(-1, (int) (getResources().getDisplayMetrics().heightPixels * 0.5f)));
        final AlertDialog dlg = new AlertDialog.Builder(this, Theme.dlg())
                .setTitle("Ícono de " + (app != null ? app.label : "este acceso"))
                .setView(box)
                .setNegativeButton("Cerrar", null)
                .create();
        final Runnable filter = () -> {
            String f = q.getText().toString().trim().toLowerCase(ES).replace(' ', '_');
            shown.clear();
            for (String s : all) if (f.isEmpty() || s.toLowerCase(ES).contains(f)) shown.add(s);
            ad.notifyDataSetChanged();
            info.setText(shown.size() + " íconos en " + packName);
        };
        q.addTextChangedListener(new android.text.TextWatcher() {
            public void beforeTextChanged(CharSequence s, int a, int b, int c) {
            }

            public void onTextChanged(CharSequence s, int a, int b, int c) {
            }

            public void afterTextChanged(android.text.Editable s) {
                filter.run();
            }
        });
        grid.setOnItemClickListener((p, v, pos, id) -> {
            prefs.edit().putString("fi_" + st + "_" + slot, "pack:" + pack + "|" + shown.get(pos)).apply();
            dlg.dismiss();
            reloadFaceIcons();
        });
        dlg.show();
        bg.execute(() -> {
            final List<String> names = FaceIcons.names(this, pack);
            final String best = app != null ? FaceIcons.nameFor(this, pack, app) : null;
            ui.post(() -> {
                all.clear();
                if (best != null) {
                    all.add(best);
                    names.remove(best);
                }
                all.addAll(names);
                if (all.isEmpty()) info.setText("No pude leer los íconos de " + packName);
                else filter.run();
            });
        });
    }

    void closeSettings() {
        final FrameLayout d = settingsSheet;
        if (d == null) return;
        settingsSheet = null;
        faceRefresh = null;
        View sheet = d.getChildAt(0);
        sheet.animate().translationY(sheet.getHeight()).setDuration(260).setInterpolator(new DecelerateInterpolator()).start();
        d.animate().alpha(0f).setDuration(260).withEndAction(() -> {
            root.removeView(d);
            syncPet();
        }).start();
    }

    void group(LinearLayout l, String title) {
        TextView t = text(title, 11, FAINT, "sans-serif-medium");
        t.setLetterSpacing(0.16f);
        l.addView(t, lp(-2, -2, 6, 16, 0, 6));
    }

    void row(LinearLayout l, String emoji, String title, String value, final Act act) {
        LinearLayout r = new LinearLayout(this);
        r.setGravity(Gravity.CENTER_VERTICAL);
        r.setPadding(dp(10), dp(9), dp(12), dp(9));
        r.setBackground(round(Theme.ov(0x14FFFFFF), 18));
        TextView ic = text(emoji, 17, TXT, "sans-serif");
        ic.setGravity(Gravity.CENTER);
        ic.setBackground(round(Theme.ov(0x1FFFFFFF), 18));
        r.addView(ic, new LinearLayout.LayoutParams(dp(38), dp(38)));
        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.addView(text(title, 15, TXT, "sans-serif-medium"));
        if (value != null && !value.isEmpty()) {
            TextView v = text(value, 12.5f, MUTED, "sans-serif");
            v.setSingleLine(true);
            v.setEllipsize(TextUtils.TruncateAt.END);
            col.addView(v);
        }
        r.addView(col, lp(0, -2, 12, 0, 0, 0));
        ((LinearLayout.LayoutParams) col.getLayoutParams()).weight = 1;
        r.addView(text("›", 22, FAINT, "sans-serif-light"));
        r.setOnClickListener(v -> {
            v.performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK);
            closeSettings();
            ui.postDelayed(act::run, 200);
        });
        r.setOnTouchListener((v, e) -> {
            if (e.getActionMasked() == MotionEvent.ACTION_DOWN) v.animate().scaleX(0.97f).scaleY(0.97f).setDuration(80).start();
            else if (e.getActionMasked() == MotionEvent.ACTION_UP || e.getActionMasked() == MotionEvent.ACTION_CANCEL)
                v.animate().scaleX(1f).scaleY(1f).setDuration(160).start();
            return false;
        });
        l.addView(r, lp(-1, -2, 0, 0, 0, 6));
    }

    String appLabelOr(String pkg, String def) {
        if (pkg == null) return def;
        AppInfo a = byPkg(pkg);
        return a == null ? def : a.label;
    }

    void pickSkin() {
        new AlertDialog.Builder(this, Theme.dlg())
                .setTitle("Elige tu mascota")
                .setItems(AuriPainter.SKIN_NAMES, (d, w) -> {
                    prefs.edit().putInt("auriSkin", w).apply();
                    pet.setSkin(w);
                    pet.goHome();
                    pet.celebrate();
                    say(w == AuriPainter.SKIN_MANDA ? "¡Hola, soy Mandarina! 🧡" : w == AuriPainter.SKIN_PUPPY ? "¡Guau! 🐶" : w == AuriPainter.SKIN_CACAO ? "¡Hola, soy Cacao! 🤎" : "¡Hola, soy Auri! 🌱", 2400);
                }).show();
    }

    void askLines(String title, final String key, String cur) {
        final EditText in = new EditText(this);
        in.setText(prefs.getString(key, cur));
        in.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        in.setMinLines(3);
        FrameLayout box = new FrameLayout(this);
        box.setPadding(dp(22), dp(8), dp(22), 0);
        box.addView(in);
        new AlertDialog.Builder(this, Theme.dlg())
                .setMessage(title)
                .setView(box)
                .setPositiveButton("Guardar", (d, w) -> {
                    prefs.edit().putString(key, in.getText().toString().trim()).apply();
                    if (styled != null) styled.invalidate();
                })
                .setNegativeButton("Cancelar", null)
                .show();
    }

    void askText(String title, final String key, String hint) {
        final EditText in = new EditText(this);
        in.setText(prefs.getString(key, ""));
        in.setHint(hint);
        in.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_WORDS);
        FrameLayout box = new FrameLayout(this);
        box.setPadding(dp(22), dp(8), dp(22), 0);
        box.addView(in);
        new AlertDialog.Builder(this, Theme.dlg())
                .setMessage(title)
                .setView(box)
                .setPositiveButton("Guardar", (d, w) -> {
                    prefs.edit().putString(key, in.getText().toString().trim()).apply();
                    if (styled != null) styled.invalidate();
                })
                .setNegativeButton("Cancelar", null)
                .show();
    }

    void pickFx() {
        final String[] keys = {"fuego", "desintegrar", "zoom"};
        String[] names = {"🔥 Fuego (la pantalla se quema, estilo Linux)", "✨ Desintegrar (se deshace en pedacitos)", "Zoom simple"};
        new AlertDialog.Builder(this, Theme.dlg())
                .setTitle("Animación al abrir apps")
                .setItems(names, (d, w) -> prefs.edit().putString("fx", keys[w]).apply())
                .show();
    }

    void pickShape() {
        new AlertDialog.Builder(this, Theme.dlg())
                .setTitle("Forma de los íconos")
                .setItems(IconCache.SHAPE_NAMES, (d, w) -> {
                    IconCache.setShape(IconCache.SHAPES[w]);
                    iconsChanged();
                }).show();
    }

    /** Vuelve a pintar todo lo que muestra íconos. */
    void iconsChanged() {
        if (arcDrawer != null) arcDrawer.clearIcons();
        if (cursiveDrawer != null) cursiveDrawer.trim();
        if (orbitDrawer != null) orbitDrawer.trim();
        renderFavs();
        adapter.notifyDataSetChanged();
        renderFeedCard();
        renderNotch(false);
        refreshUsage();
        if (controller != null) {
            lastArt = null;
            bindMedia();
        }
    }

    @Override
    protected void onActivityResult(int code, int res, Intent data) {
        super.onActivityResult(code, res, data);
        if (code == REQ_PHOTO) {
            if (res == RESULT_OK && data != null && data.getData() != null && pendingPhotoKey != null) savePhoto(pendingPhotoKey, data.getData());
            pendingPhotoKey = null;
            return;
        }
        if (code == REQ_FACE) {
            final int fs = pendingFaceSlot, fst = pendingFaceStyle;
            pendingFaceSlot = pendingFaceStyle = -1;
            if (res != RESULT_OK || data == null || data.getData() == null || fs < 0) return;
            final Uri furi = data.getData();
            bg.execute(() -> {
                boolean ok = false;
                try {
                    android.graphics.ImageDecoder.Source src = android.graphics.ImageDecoder.createSource(getContentResolver(), furi);
                    Bitmap b = android.graphics.ImageDecoder.decodeBitmap(src, (dec, info, s2) -> {
                        dec.setAllocator(android.graphics.ImageDecoder.ALLOCATOR_SOFTWARE);
                        int m = Math.max(info.getSize().getWidth(), info.getSize().getHeight());
                        dec.setTargetSampleSize(Math.max(1, m / 512));
                    });
                    ok = FaceIcons.saveFile(this, fst, fs, b);
                    b.recycle();
                } catch (Exception ignored) {
                }
                final boolean fine = ok;
                ui.post(() -> {
                    if (!fine) toast("No pude usar esa imagen");
                    reloadFaceIcons();
                });
            });
            return;
        }
        if (code != REQ_ICON || res != RESULT_OK || data == null || data.getData() == null || pendingIconApp == null) return;
        final AppInfo a = pendingIconApp;
        final Uri uri = data.getData();
        pendingIconApp = null;
        bg.execute(() -> {
            boolean ok = false;
            try {
                android.graphics.ImageDecoder.Source src = android.graphics.ImageDecoder.createSource(getContentResolver(), uri);
                Bitmap b = android.graphics.ImageDecoder.decodeBitmap(src, (dec, info, s2) -> {
                    dec.setAllocator(android.graphics.ImageDecoder.ALLOCATOR_SOFTWARE);
                    int m = Math.max(info.getSize().getWidth(), info.getSize().getHeight());
                    dec.setTargetSampleSize(Math.max(1, m / 512));
                });
                ok = IconCache.saveCustom(a, b);
                b.recycle();
            } catch (Exception ignored) {
            }
            final boolean fine = ok;
            ui.post(() -> {
                toast(fine ? "Ícono de " + a.label + " cambiado" : "No pude usar esa imagen");
                iconsChanged();
            });
        });
    }

    void pickAi() {
        final List<String[]> l = new ArrayList<>();
        for (String[] ai : AI) if (byPkg(ai[0]) != null) l.add(ai);
        if (l.isEmpty()) {
            toast("No encontré apps de IA instaladas");
            return;
        }
        String[] names = new String[l.size()];
        for (int i = 0; i < l.size(); i++) names[i] = l.get(i)[1];
        new AlertDialog.Builder(this, Theme.dlg())
                .setTitle("IA de la barra de abajo")
                .setItems(names, (d, w) -> {
                    prefs.edit().putString("aiPkg", l.get(w)[0]).apply();
                    aiBar.setLabel("Pregúntale a " + aiName() + "…");
                }).show();
    }

    void pickCutDay() {
        String[] days = new String[28];
        for (int i = 0; i < 28; i++) days[i] = "Día " + (i + 1);
        new AlertDialog.Builder(this, Theme.dlg())
                .setTitle("¿Qué día empieza tu plan de datos?")
                .setItems(days, (d, w) -> {
                    prefs.edit().putInt("cutDay", w + 1).apply();
                    refreshUsage();
                }).show();
    }

    void toggleRealEq() {
        boolean on = !prefs.getBoolean("realEq", false);
        if (on && checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            toast("Android lo llama \"micrófono\": solo se usa para leer el ritmo de la música");
            requestPermissions(new String[]{Manifest.permission.RECORD_AUDIO}, REQ_MIC);
            return;
        }
        prefs.edit().putBoolean("realEq", on).apply();
        soundBars.setUseReal(on);
        if (panelEq != null) panelEq.setUseReal(on);
    }

    @Override
    public void onRequestPermissionsResult(int code, String[] perms, int[] res) {
        super.onRequestPermissionsResult(code, perms, res);
        if (code == REQ_LOC) {
            boolean ok = res.length > 0 && res[0] == PackageManager.PERMISSION_GRANTED;
            prefs.edit().putBoolean("weatherOn", ok).apply();
            if (ok) fetchWeather(true);
            else toast("Sin ubicación no puedo mostrar el clima");
            return;
        }
        if (code == REQ_VOICE) {
            boolean ok = res.length > 0 && res[0] == PackageManager.PERMISSION_GRANTED;
            if (ok) startVoice();
            else systemVoice();
            return;
        }
        if (code == REQ_MIC) {
            boolean ok = res.length > 0 && res[0] == PackageManager.PERMISSION_GRANTED;
            prefs.edit().putBoolean("realEq", ok).apply();
            soundBars.setUseReal(ok);
            if (panelEq != null) panelEq.setUseReal(ok);
        }
    }

    void showPermissions() {
        NotificationManager nm = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
        String[] items = {
                (hasNotifAccess() ? "✓ " : "✗ ") + "Notificaciones (música, redes, chats)",
                (hasUsageAccess() ? "✓ " : "✗ ") + "Acceso de uso (tiempo, IA, gigas, juegos)",
                (Settings.canDrawOverlays(this) ? "✓ " : "✗ ") + "Mostrar sobre otras apps (luz, chat, audífonos)",
                (nm.isNotificationPolicyAccessGranted() ? "✓ " : "✗ ") + "No molestar",
        };
        new AlertDialog.Builder(this, Theme.dlg())
                .setTitle("Permisos de Aura")
                .setItems(items, (d, w) -> {
                    if (w == 0) safeStart(new Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS));
                    else if (w == 1) openUsageSettings();
                    else if (w == 2) askOverlay();
                    else safeStart(new Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS));
                }).show();
    }

    // ───────────────────────── utilidades ─────────────────────────

    void register(BroadcastReceiver r, IntentFilter f) {
        if (Build.VERSION.SDK_INT >= 33) registerReceiver(r, f, Context.RECEIVER_EXPORTED);
        else registerReceiver(r, f);
    }

    /** Pantalla de la próxima alarma que avisó el reloj (abre esa alarma en su app). */
    static android.app.PendingIntent alarmShow;

    /** Abre la alarma: primero la que avisó el reloj, luego la lista de alarmas, luego el reloj de Samsung o de Google. */
    void openAlarms() {
        if (alarmShow != null) {
            try {
                if (Build.VERSION.SDK_INT >= 34) {
                    android.app.ActivityOptions ao = android.app.ActivityOptions.makeBasic();
                    ao.setPendingIntentBackgroundActivityStartMode(android.app.ActivityOptions.MODE_BACKGROUND_ACTIVITY_START_ALLOWED);
                    alarmShow.send(this, 0, null, null, null, null, ao.toBundle());
                } else alarmShow.send();
                return;
            } catch (Exception ignored) {
            }
        }
        if (tryStart(new Intent(AlarmClock.ACTION_SHOW_ALARMS))) return;
        for (String pk : new String[]{"com.sec.android.app.clockpackage", "com.google.android.deskclock", "com.android.deskclock"}) {
            Intent li = getPackageManager().getLaunchIntentForPackage(pk);
            if (li != null && tryStart(li)) return;
        }
        if (tryStart(new Intent(AlarmClock.ACTION_SET_ALARM))) return;
        toast("No encontré la app del reloj");
    }

    /** Crear una alarma nueva en el reloj del teléfono. */
    void newAlarm() {
        if (tryStart(new Intent(AlarmClock.ACTION_SET_ALARM))) return;
        alarmShow = null;
        openAlarms();
    }

    boolean tryStart(Intent t) {
        try {
            t.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(t);
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    /** Uso de batería; si el teléfono no tiene esa pantalla, ahorro de batería o los ajustes. */
    void openBattery() {
        Intent[] tries = {new Intent(Intent.ACTION_POWER_USAGE_SUMMARY), new Intent(Settings.ACTION_BATTERY_SAVER_SETTINGS), new Intent(Settings.ACTION_SETTINGS)};
        for (Intent t : tries) {
            try {
                t.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                startActivity(t);
                return;
            } catch (Exception ignored) {
            }
        }
        toast("No disponible en este teléfono");
    }

    void safeStart(Intent i) {
        try {
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(i);
        } catch (Exception e) {
            toast("No disponible en este teléfono");
        }
    }

    void toast(String s) {
        Toast.makeText(this, s, Toast.LENGTH_SHORT).show();
    }

    int dp(float v) {
        return Math.round(v * getResources().getDisplayMetrics().density);
    }

    TextView text(String s, float sp, int color, String family) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextSize(TypedValue.COMPLEX_UNIT_SP, sp * textK());
        t.setTextColor(color);
        t.setTypeface(Typeface.create(family, Typeface.NORMAL));
        return t;
    }

    TextView button(String s) {
        TextView btn = text(s, 13.5f, 0xFF0A0C11, "sans-serif-medium");
        btn.setGravity(Gravity.CENTER);
        GradientDrawable g = new GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT, new int[]{MINT, BLUE});
        g.setCornerRadius(dp(14));
        btn.setBackground(g);
        btn.setPadding(dp(16), dp(9), dp(16), dp(9));
        return btn;
    }

    LinearLayout.LayoutParams lp(int w, int h, int l, int t, int r, int b) {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(w, h);
        p.setMargins(dp(l), dp(t), dp(r), dp(b));
        return p;
    }

    GradientDrawable round(int color, float radiusDp) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(color);
        g.setCornerRadius(dp(radiusDp));
        return g;
    }

    LinearLayout card() {
        LinearLayout l = new LinearLayout(this);
        l.setOrientation(LinearLayout.VERTICAL);
        l.setPadding(dp(18), dp(15), dp(16), dp(15));
        l.setBackground(GlassDrawable.dark(28, getResources().getDisplayMetrics().density));
        l.setElevation(dp(2));
        return l;
    }

    LinearLayout statCol() {
        LinearLayout c = new LinearLayout(this);
        c.setOrientation(LinearLayout.VERTICAL);
        c.setGravity(Gravity.CENTER);
        return c;
    }

    View divider() {
        View v = new View(this);
        v.setBackgroundColor(Theme.ov(0x1FFFFFFF));
        return v;
    }

    ImageView artView(int radiusDp) {
        ImageView iv = new ImageView(this);
        iv.setBackground(round(Theme.ov(0x26FFFFFF), radiusDp));
        iv.setClipToOutline(true);
        iv.setScaleType(ImageView.ScaleType.CENTER_INSIDE);
        iv.setImageResource(R.drawable.ic_note);
        return iv;
    }

    ImageView ctrlButton(int res, int iconDp) {
        ImageView iv = new ImageView(this);
        iv.setImageResource(res);
        iv.setScaleType(ImageView.ScaleType.FIT_CENTER);
        int pad = dp((56 - iconDp) / 2f);
        iv.setPadding(0, pad, 0, pad);
        iv.setOnTouchListener((v, e) -> {
            if (e.getActionMasked() == MotionEvent.ACTION_DOWN) v.setAlpha(0.5f);
            else if (e.getActionMasked() == MotionEvent.ACTION_UP || e.getActionMasked() == MotionEvent.ACTION_CANCEL) v.setAlpha(1f);
            return false;
        });
        return iv;
    }
}
