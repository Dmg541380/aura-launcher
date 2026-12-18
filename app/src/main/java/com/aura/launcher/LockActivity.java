package com.aura.launcher;

import android.app.Activity;
import android.app.KeyguardManager;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.SharedPreferences;
import android.media.AudioManager;
import android.os.BatteryManager;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.MediaStore;
import android.view.KeyEvent;
import android.view.View;
import android.view.WindowInsets;
import android.view.WindowInsetsController;
import android.view.WindowManager;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;

/**
 * Pantalla de bloqueo de Aura. Se muestra encima del bloqueo del sistema (que sigue protegiendo el
 * teléfono): al deslizar hacia arriba se pide la huella o el PIN de siempre. Con "siempre visible"
 * se queda en negro con poco brillo mientras la pantalla está "apagada".
 */
public class LockActivity extends Activity {
    static final String EXTRA_AOD = "aod", EXTRA_PREVIEW = "preview";
    static volatile boolean showing, aodShowing;
    static volatile long lastAodEnd;

    private LockStylesView view;
    private AmbientFxView ambient;
    private IslandView island;
    private boolean battKnown;
    private SharedPreferences prefs;
    private final Handler ui = new Handler(Looper.getMainLooper());
    private boolean preview;
    private long lastTouch;
    private int batt = 100;
    private boolean charging;

    private final BroadcastReceiver rx = new BroadcastReceiver() {
        @Override
        public void onReceive(Context c, Intent i) {
            String a = i.getAction();
            if (Intent.ACTION_USER_PRESENT.equals(a)) {
                finish();
            } else if (Intent.ACTION_BATTERY_CHANGED.equals(a)) {
                int lv = i.getIntExtra(BatteryManager.EXTRA_LEVEL, -1), sc = i.getIntExtra(BatteryManager.EXTRA_SCALE, 100);
                if (lv >= 0) batt = Math.round(lv * 100f / sc);
                int stt = i.getIntExtra(BatteryManager.EXTRA_STATUS, -1);
                boolean was = charging;
                charging = stt == BatteryManager.BATTERY_STATUS_CHARGING || stt == BatteryManager.BATTERY_STATUS_FULL;
                if (battKnown && charging && !was && island != null) island.flashCharge(batt);
                battKnown = true;
                refresh();
                checkAod();
            } else if (Intent.ACTION_SCREEN_ON.equals(a)) {
                setAod(false);
                lastTouch = System.currentTimeMillis();
                if (view != null) view.wakeFp();
            }
        }
    };

    private final Runnable tick = new Runnable() {
        @Override
        public void run() {
            refresh();
            checkAod();
            // alineado al cambio de segundo para que los segundos avancen parejos, sin saltos
            long now = System.currentTimeMillis();
            ui.postDelayed(this, view != null && view.isAod() ? 30_000 : 1000 - now % 1000 + 20);
        }
    };

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        MainActivity.lowRefresh(this);
        prefs = Hub.prefs(this);
        preview = getIntent().getBooleanExtra(EXTRA_PREVIEW, false);
        setShowWhenLocked(true);
        boolean wantAod = getIntent().getBooleanExtra(EXTRA_AOD, false);
        setTurnScreenOn(wantAod);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS);
        getWindow().getAttributes().layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES;
        view = new LockStylesView(this);
        view.setLockStyle(prefs.getInt("lockStyle", 0));
        view.setAmoled(prefs.getBoolean("lockAmoled", true));
        view.setFingerprint(prefs.getBoolean("fpOn", true), prefs.getInt("fpY", 88) / 100f);
        view.setListener(new LockStylesView.Listener() {
            @Override
            public void onUnlock() {
                unlockThen(null);
            }

            @Override
            public void onAction(int a) {
                lastTouch = System.currentTimeMillis();
                if (view.isAod()) {
                    setAod(false);
                    return;
                }
                doAction(a);
            }
        });
        android.widget.FrameLayout box = new android.widget.FrameLayout(this);
        box.addView(view, new android.widget.FrameLayout.LayoutParams(-1, -1));
        ambient = new AmbientFxView(this);
        ambient.load(prefs, "fxLock");
        box.addView(ambient, new android.widget.FrameLayout.LayoutParams(-1, -1));
        if (prefs.getBoolean("lockIsland", true)) {
            // Dynamic Island: música (DMG Sound), carga y Auri, junto a la cámara
            island = new IslandView(this);
            island.setListener(pkg -> {
                String mp = pkg != null ? pkg : MediaListener.musicPackage(this);
                Intent i = mp == null ? null : getPackageManager().getLaunchIntentForPackage(mp);
                if (i != null) unlockThen(i);
            });
            island.setOpener((pi, pkg) -> unlockThenSend(pi, pkg));
            box.addView(island, new android.widget.FrameLayout.LayoutParams(-1, Math.round(300 * getResources().getDisplayMetrics().density)));
        }
        setContentView(box);
        hideBars();
        IntentFilter f = new IntentFilter(Intent.ACTION_USER_PRESENT);
        f.addAction(Intent.ACTION_BATTERY_CHANGED);
        f.addAction(Intent.ACTION_SCREEN_ON);
        registerReceiver(rx, f);
        try {
            torchCb = new android.hardware.camera2.CameraManager.TorchCallback() {
                @Override
                public void onTorchModeChanged(String cameraId, boolean enabled) {
                    if (cameraId.equals(torchId())) {
                        torchOn = enabled;
                        refresh();
                    }
                }
            };
            ((android.hardware.camera2.CameraManager) getSystemService(CAMERA_SERVICE)).registerTorchCallback(torchCb, ui);
        } catch (Exception ignored) {
        }
        lastTouch = System.currentTimeMillis();
        refresh();
        if (wantAod) setAod(true);
    }

    @Override
    protected void onNewIntent(Intent i) {
        super.onNewIntent(i);
        if (view != null) view.setLockStyle(prefs.getInt("lockStyle", 0));
        boolean wantAod = i.getBooleanExtra(EXTRA_AOD, false);
        setTurnScreenOn(wantAod);
        setAod(wantAod);
        lastTouch = System.currentTimeMillis();
    }

    @Override
    protected void onResume() {
        super.onResume();
        showing = true;
        if (ambient != null) {
            ambient.load(prefs, "fxLock");
            ambient.setPaused(view != null && view.isAod());
        }
        if (view != null) view.setFingerprint(prefs.getBoolean("fpOn", true), prefs.getInt("fpY", 88) / 100f);
        if (view != null) view.setAmoled(prefs.getBoolean("lockAmoled", true));
        if (island != null) {
            island.start();
            island.setAod(view != null && view.isAod());
            if ((view == null || !view.isAod()) && System.currentTimeMillis() - Hub.lastGreet > 10 * 60_000L) {
                Hub.lastGreet = System.currentTimeMillis();
                ui.postDelayed(() -> {
                    if (island != null) island.greet();
                }, 500);
            }
        }
        hideBars();
        ui.removeCallbacks(tick);
        ui.post(tick);
    }

    @Override
    protected void onPause() {
        super.onPause();
        ui.removeCallbacks(tick);
        if (ambient != null) ambient.setPaused(true);
        if (island != null) island.stop();
        ui.postDelayed(() -> {
            if (MediaListener.instance != null) MediaListener.instance.syncCallIsland();
        }, 300);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        showing = false;
        if (MediaListener.instance != null) MediaListener.instance.syncCallIsland();
        if (aodShowing) lastAodEnd = System.currentTimeMillis();
        aodShowing = false;
        try {
            unregisterReceiver(rx);
        } catch (Exception ignored) {
        }
        try {
            if (torchCb != null) ((android.hardware.camera2.CameraManager) getSystemService(CAMERA_SERVICE)).unregisterTorchCallback(torchCb);
        } catch (Exception ignored) {
        }
    }

    @Override
    public boolean dispatchTouchEvent(android.view.MotionEvent e) {
        if (e.getActionMasked() == android.view.MotionEvent.ACTION_DOWN && ambient != null && view != null && !view.isAod()) ambient.burst(e.getX(), e.getY());
        return super.dispatchTouchEvent(e);
    }

    @Override
    public void onBackPressed() {
        if (preview) finish();
    }

    @Override
    public boolean dispatchKeyEvent(KeyEvent e) {
        if (e.getKeyCode() == KeyEvent.KEYCODE_BACK) {
            if (preview && e.getAction() == KeyEvent.ACTION_UP) finish();
            return true;
        }
        return super.dispatchKeyEvent(e);
    }

    private void hideBars() {
        try {
            WindowInsetsController c = getWindow().getInsetsController();
            if (c != null) {
                c.setSystemBarsBehavior(WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE);
                c.hide(WindowInsets.Type.statusBars() | WindowInsets.Type.navigationBars());
            }
        } catch (Throwable ignored) {
        }
    }

    // ───────────────────────── siempre visible ─────────────────────────

    /** 0 apagado · 1 solo cargando · 2 siempre (si la batería pasa del 20 %). */
    static boolean aodAllowed(Context c, int batt, boolean charging) {
        int m = Hub.prefs(c).getInt("aodMode", 0);
        if (m == 1) return charging;
        if (m == 2) return charging || batt > 20;
        return false;
    }

    private void checkAod() {
        if (preview || view == null) return;
        boolean idle = System.currentTimeMillis() - lastTouch > 12_000;
        if (!view.isAod() && idle && aodAllowed(this, batt, charging)) setAod(true);
        if (view.isAod() && !aodAllowed(this, batt, charging)) {
            setAod(false);
        }
    }

    private void setAod(boolean on) {
        if (view == null) return;
        if (on && !aodAllowed(this, batt, charging) && !preview) on = false;
        aodShowing = on;
        view.setAod(on);
        if (ambient != null) ambient.setPaused(on);
        if (island != null) island.setAod(on);
        WindowManager.LayoutParams lp = getWindow().getAttributes();
        lp.screenBrightness = on ? 0.02f : WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE;
        getWindow().setAttributes(lp);
        if (on) getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        else getWindow().clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        refresh();
    }

    // ───────────────────────── datos ─────────────────────────

    private void refresh() {
        if (view == null) return;
        view.setData(buildData(this, batt, charging));
    }

    static LockStylesView.Data buildData(Context c, int batt, boolean charging) {
        SharedPreferences prefs = Hub.prefs(c);
        Locale es = new Locale("es", "CO");
        Calendar k = Calendar.getInstance();
        Date now = k.getTime();
        LockStylesView.Data dt = new LockStylesView.Data();
        dt.hour = k.get(Calendar.HOUR_OF_DAY);
        dt.minute = k.get(Calendar.MINUTE);
        dt.second = k.get(Calendar.SECOND);
        dt.day = k.get(Calendar.DAY_OF_MONTH);
        dt.month = k.get(Calendar.MONTH);
        dt.year = k.get(Calendar.YEAR);
        dt.h24 = android.text.format.DateFormat.is24HourFormat(c);
        dt.weekday = cap(new SimpleDateFormat("EEEE", es).format(now));
        dt.weekdayShort = cap(new SimpleDateFormat("EEE", es).format(now).replace(".", ""));
        dt.monthName = cap(new SimpleDateFormat("MMMM", es).format(now));
        dt.hasWeather = prefs.getBoolean("weatherOn", false) && prefs.contains("wTemp");
        dt.temp = prefs.getInt("wTemp", 0);
        dt.weatherDesc = MainActivity.weatherDesc(prefs.getInt("wCode", 0));
        dt.batt = batt;
        dt.charging = charging;
        dt.name = prefs.getString("panelName", "").trim();
        dt.torch = torchOn;
        int st = prefs.getInt("lockStyle", 0);
        dt.accent = prefs.getInt("la" + st, LockStylesView.ACCENT[Math.max(0, Math.min(LockStylesView.ACCENT.length - 1, st))]);
        try {
            dt.playing = ((AudioManager) c.getSystemService(AUDIO_SERVICE)).isMusicActive();
        } catch (Exception ignored) {
        }
        return dt;
    }

    private static String cap(String s) {
        return s == null || s.isEmpty() ? "" : s.substring(0, 1).toUpperCase() + s.substring(1);
    }

    // ───────────────────────── acciones ─────────────────────────

    private void doAction(int a) {
        switch (a) {
            case LockStylesView.A_CAMERA:
                start(new Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA_SECURE), false);
                break;
            case LockStylesView.A_PHONE:
                unlockThen(new Intent(Intent.ACTION_DIAL));
                break;
            case LockStylesView.A_CHAT: {
                Intent i = getPackageManager().getLaunchIntentForPackage("com.whatsapp.w4b");
                if (i == null) i = getPackageManager().getLaunchIntentForPackage("com.whatsapp");
                if (i != null) unlockThen(i);
                break;
            }
            case LockStylesView.A_MUSIC: {
                String mp = MediaListener.musicPackage(this);
                Intent i = mp == null ? null : getPackageManager().getLaunchIntentForPackage(mp);
                if (i != null) unlockThen(i);
                break;
            }
            case LockStylesView.A_TORCH:
                toggleTorch();
                break;
            case LockStylesView.A_CALC: {
                try {
                    Intent i = Intent.makeMainSelectorActivity(Intent.ACTION_MAIN, Intent.CATEGORY_APP_CALCULATOR);
                    i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                    unlockThen(i);
                } catch (Exception ignored) {
                }
                break;
            }
            case LockStylesView.A_PLAY: {
                AudioManager am = (AudioManager) getSystemService(AUDIO_SERVICE);
                am.dispatchMediaKeyEvent(new KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE));
                am.dispatchMediaKeyEvent(new KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE));
                ui.postDelayed(this::refresh, 400);
                break;
            }
            default:
                if (a >= LockStylesView.A_APP && a - LockStylesView.A_APP < LockStylesView.APPS.length) {
                    for (String pk : LockStylesView.APPS[a - LockStylesView.A_APP]) {
                        Intent i = getPackageManager().getLaunchIntentForPackage(pk);
                        if (i != null) {
                            unlockThen(i);
                            break;
                        }
                    }
                }
        }
    }

    static volatile boolean torchOn;
    private android.hardware.camera2.CameraManager.TorchCallback torchCb;

    private String torchId() {
        try {
            android.hardware.camera2.CameraManager cm = (android.hardware.camera2.CameraManager) getSystemService(CAMERA_SERVICE);
            for (String id : cm.getCameraIdList()) {
                Boolean fl = cm.getCameraCharacteristics(id).get(android.hardware.camera2.CameraCharacteristics.FLASH_INFO_AVAILABLE);
                if (fl != null && fl) return id;
            }
        } catch (Exception ignored) {
        }
        return null;
    }

    private void toggleTorch() {
        String id = torchId();
        if (id == null) return;
        try {
            ((android.hardware.camera2.CameraManager) getSystemService(CAMERA_SERVICE)).setTorchMode(id, !torchOn);
            torchOn = !torchOn;
        } catch (Exception ignored) {
        }
        refresh();
    }

    private void start(Intent i, boolean close) {
        try {
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(i);
        } catch (Exception ignored) {
        }
        if (close) finish();
    }

    /** Abre un aviso desde la isla: primero desbloquea y luego abre la app en ese chat o pantalla. */
    private void unlockThenSend(final android.app.PendingIntent pi, final String pkg) {
        KeyguardManager km = (KeyguardManager) getSystemService(KEYGUARD_SERVICE);
        if (preview || km == null || !km.isKeyguardLocked()) {
            IslandView.sendPi(this, pi, pkg);
            finish();
            return;
        }
        km.requestDismissKeyguard(this, new KeyguardManager.KeyguardDismissCallback() {
            @Override
            public void onDismissSucceeded() {
                IslandView.sendPi(LockActivity.this, pi, pkg);
                finish();
            }
        });
    }

    private void unlockThen(final Intent next) {
        if (preview) {
            if (next != null) start(next, false);
            finish();
            return;
        }
        KeyguardManager km = (KeyguardManager) getSystemService(KEYGUARD_SERVICE);
        if (km == null || !km.isKeyguardLocked()) {
            if (next != null) start(next, false);
            finish();
            return;
        }
        km.requestDismissKeyguard(this, new KeyguardManager.KeyguardDismissCallback() {
            @Override
            public void onDismissSucceeded() {
                if (next != null) start(next, false);
                finish();
            }
        });
    }

    // ───────────────────────── lanzamiento desde el servicio ─────────────────────────

    /** Al apagarse la pantalla: prepara la pantalla de bloqueo (y el AOD si toca). */
    static void onScreenOff(Context c) {
        SharedPreferences p = Hub.prefs(c);
        if (!p.getBoolean("lockOn", false)) return;
        if (!android.provider.Settings.canDrawOverlays(c)) return;
        Intent bi = c.registerReceiver(null, new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
        int b = 100;
        boolean ch = false;
        if (bi != null) {
            int lv = bi.getIntExtra(BatteryManager.EXTRA_LEVEL, -1), sc = bi.getIntExtra(BatteryManager.EXTRA_SCALE, 100);
            if (lv >= 0) b = Math.round(lv * 100f / sc);
            int stt = bi.getIntExtra(BatteryManager.EXTRA_STATUS, -1);
            ch = stt == BatteryManager.BATTERY_STATUS_CHARGING || stt == BatteryManager.BATTERY_STATUS_FULL;
        }
        // si el AOD estaba encendido y apagaste con el botón, esta vez se apaga de verdad
        boolean aod = aodAllowed(c, b, ch) && !aodShowing && System.currentTimeMillis() - lastAodEnd > 3000;
        if (aodShowing) {
            aodShowing = false;
            lastAodEnd = System.currentTimeMillis();
        }
        Intent i = new Intent(c, LockActivity.class);
        i.putExtra(EXTRA_AOD, aod);
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_NO_ANIMATION | Intent.FLAG_ACTIVITY_EXCLUDE_FROM_RECENTS);
        try {
            c.startActivity(i);
        } catch (Exception ignored) {
        }
    }
}
