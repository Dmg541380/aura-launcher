package com.aura.launcher;

import android.app.Notification;
import android.app.NotificationManager;
import android.app.Person;
import android.app.usage.UsageEvents;
import android.app.usage.UsageStatsManager;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.media.AudioDeviceCallback;
import android.media.AudioDeviceInfo;
import android.media.AudioManager;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.Parcelable;
import android.os.PowerManager;
import android.provider.Settings;
import android.service.notification.NotificationListenerService;
import android.service.notification.StatusBarNotification;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.WindowManager;
import android.widget.Toast;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.Map;
import java.util.Set;

/**
 * El "cerebro" de Aura. Android lo mantiene vivo porque es un servicio de notificaciones:
 * arma el feed de redes, los chats de WhatsApp, el modo no molestar, abre la música al conectar
 * audífonos, detecta qué app usas (y si es un juego) y dibuja la luz del borde y el chat lateral.
 */
public class MediaListener extends NotificationListenerService {
    static MediaListener instance;

    static final int RED = 0xFFFF3B4E;
    static final int BLUE = 0xFF3D8BFF;
    static final int GREEN = 0xFF2BE38A;
    /** Cuánto dura la luz verde al conectar el cargador. */
    static final long CHARGE_FLASH_MS = 12_000L;
    long chargeFlashUntil;
    android.content.BroadcastReceiver powerRx;
    private final Runnable chargeFlashEnd = this::endChargeFlash;

    final Handler h = new Handler(Looper.getMainLooper());
    SharedPreferences prefs;
    AudioManager am;
    WindowManager wm;
    EdgeLightView edge;
    PeekView peek;
    final Set<Integer> knownDevices = new HashSet<>();
    boolean devicesReady;
    long lastHeadphones;
    long lastPoll;
    final Map<String, Boolean> gameCache = new HashMap<>();

    // ───────── ciclo de vida ─────────

    @Override
    public void onListenerConnected() {
        instance = this;
        Hub.listenerOn = true;
        prefs = Hub.prefs(this);
        am = (AudioManager) getSystemService(Context.AUDIO_SERVICE);
        wm = (WindowManager) getSystemService(Context.WINDOW_SERVICE);
        Hub.loadFeed(this);
        int f = getCurrentInterruptionFilter();
        Hub.dnd = f > INTERRUPTION_FILTER_ALL;
        try {
            StatusBarNotification[] act = getActiveNotifications();
            if (act != null) for (StatusBarNotification s : act) {
                readCall(s);
                islandNotif(s, false);
                ingest(s, false);
            }
        } catch (Exception ignored) {
        }
        registerAudio();
        try {
            if (screenRx != null) unregisterReceiver(screenRx);
            screenRx = new android.content.BroadcastReceiver() {
                @Override
                public void onReceive(Context c, android.content.Intent i) {
                    if (android.content.Intent.ACTION_SCREEN_OFF.equals(i.getAction())) LockActivity.onScreenOff(c);
                }
            };
            registerReceiver(screenRx, new android.content.IntentFilter(android.content.Intent.ACTION_SCREEN_OFF));
        } catch (Exception ignored) {
        }
        try {
            if (powerRx != null) unregisterReceiver(powerRx);
            powerRx = new android.content.BroadcastReceiver() {
                @Override
                public void onReceive(Context c, android.content.Intent i) {
                    if (android.content.Intent.ACTION_POWER_CONNECTED.equals(i.getAction())) startChargeFlash();
                    else endChargeFlash();
                }
            };
            android.content.IntentFilter pf = new android.content.IntentFilter(android.content.Intent.ACTION_POWER_CONNECTED);
            pf.addAction(android.content.Intent.ACTION_POWER_DISCONNECTED);
            registerReceiver(powerRx, pf);
        } catch (Exception ignored) {
        }
        try {
            android.hardware.display.DisplayManager dm = (android.hardware.display.DisplayManager) getSystemService(Context.DISPLAY_SERVICE);
            dm.unregisterDisplayListener(dispCb);
            dm.registerDisplayListener(dispCb, h);
        } catch (Exception ignored) {
        }
        refreshOverlays();
        h.removeCallbacks(poller);
        h.post(poller);
        Hub.changed();
    }

    @Override
    public void onListenerDisconnected() {
        cleanup();
        Hub.listenerOn = false;
        Hub.changed();
        try {
            requestRebind(new ComponentName(this, MediaListener.class));
        } catch (Exception ignored) {
        }
    }

    @Override
    public void onDestroy() {
        cleanup();
        super.onDestroy();
    }

    android.content.BroadcastReceiver screenRx;

    private void cleanup() {
        if (instance == this) instance = null;
        try {
            ((android.hardware.display.DisplayManager) getSystemService(Context.DISPLAY_SERVICE)).unregisterDisplayListener(dispCb);
        } catch (Exception ignored) {
        }
        h.removeCallbacks(relayout);
        try {
            if (screenRx != null) unregisterReceiver(screenRx);
        } catch (Exception ignored) {
        }
        screenRx = null;
        try {
            if (powerRx != null) unregisterReceiver(powerRx);
        } catch (Exception ignored) {
        }
        powerRx = null;
        h.removeCallbacks(chargeFlashEnd);
        h.removeCallbacks(poller);
        try {
            if (am != null) am.unregisterAudioDeviceCallback(audioCb);
        } catch (Exception ignored) {
        }
        removeEdge();
        if (sky != null) {
            try {
                wm.removeView(sky);
            } catch (Exception ignored) {
            }
            sky = null;
        }
        if (peek != null) {
            peek.hide();
            peek = null;
        }
    }

    // ───────── notificaciones → feed de redes y chats ─────────

    @Override
    public void onNotificationPosted(StatusBarNotification sbn) {
        readCall(sbn);
        if (!islandNotif(sbn, true)) glowFor(sbn);
        ingest(sbn, true);
    }

    private final Map<String, Long> lastGlow = new HashMap<>();
    private final Map<String, Integer> appColors = new HashMap<>();

    /** WhatsApp y demás: enciende el borde de la isla con el color de la app (solo luz). */
    private void glowFor(StatusBarNotification sbn) {
        try {
            if (isCallNotif(sbn) || sbn.isOngoing()) return;
            String pkg = sbn.getPackageName();
            if (pkg.equals(getPackageName()) || pkg.equals("android") || pkg.startsWith("com.android.systemui")) return;
            Notification n = sbn.getNotification();
            if ((n.flags & Notification.FLAG_GROUP_SUMMARY) != 0) return;
            if ((n.flags & Notification.FLAG_ONLY_ALERT_ONCE) != 0 && lastGlow.containsKey(sbn.getKey())) return;
            long now = System.currentTimeMillis();
            Long last = lastGlow.get(pkg);
            if (last != null && now - last < 2500) return;
            if (lastGlow.size() > 300) {
                java.util.Iterator<Map.Entry<String, Long>> it = lastGlow.entrySet().iterator();
                while (it.hasNext()) if (now - it.next().getValue() > 600_000) it.remove();
                if (lastGlow.size() > 300) lastGlow.clear();
            }
            lastGlow.put(pkg, now);
            lastGlow.put(sbn.getKey(), now);
            final int col = appColor(pkg);
            h.post(() -> Hub.notifGlow(col));
        } catch (Exception ignored) {
        }
    }

    /**
     * Avisos junto a la isla: guarda el aviso (app, título, texto, foto, abrir y responder) para que la isla
     * lo muestre como un punto a su lado, con una onda verde al llegar. Devuelve true si lo tomó.
     */
    boolean islandNotif(StatusBarNotification sbn, boolean fresh) {
        try {
            if (prefs == null || !prefs.getBoolean("islGlowNotif", true)) return false;
            if (isCallNotif(sbn) || sbn.isOngoing() || !sbn.isClearable()) return false;
            String pkg = sbn.getPackageName();
            if (pkg.equals(getPackageName()) || pkg.equals("android") || pkg.startsWith("com.android.systemui")) return false;
            Notification n = sbn.getNotification();
            if ((n.flags & Notification.FLAG_GROUP_SUMMARY) != 0) return false;
            Bundle x = n.extras;
            if (x == null || x.containsKey(Notification.EXTRA_MEDIA_SESSION)) return false;
            if (Notification.CATEGORY_TRANSPORT.equals(n.category) || Notification.CATEGORY_PROGRESS.equals(n.category)) return false;
            String title = str(x.getCharSequence(Notification.EXTRA_TITLE));
            String text = str(x.getCharSequence(Notification.EXTRA_TEXT));
            String conv = str(x.getCharSequence(Notification.EXTRA_CONVERSATION_TITLE));
            Parcelable[] msgs = x.getParcelableArray(Notification.EXTRA_MESSAGES);
            if (msgs != null && msgs.length > 0 && msgs[msgs.length - 1] instanceof Bundle) {
                Bundle last = (Bundle) msgs[msgs.length - 1];
                String b = str(last.getCharSequence("text"));
                if (b != null && !b.isEmpty()) text = b;
                String who = senderOf(last);
                if (conv != null && !conv.isEmpty() && who != null && !conv.equals(who)) text = who + ": " + text;
            }
            if (conv != null && !conv.isEmpty()) title = conv;
            if (text == null || text.isEmpty()) {
                text = str(x.getCharSequence(Notification.EXTRA_BIG_TEXT));
                if (text == null) text = "";
            }
            if ((title == null || title.isEmpty()) && text.isEmpty()) return false;
            final String key = sbn.getKey();
            final boolean again = (n.flags & Notification.FLAG_ONLY_ALERT_ONCE) != 0;
            final Hub.Notif it = new Hub.Notif();
            it.key = key;
            it.pkg = pkg;
            it.title = title == null ? "" : title;
            it.text = text.length() > 300 ? text.substring(0, 297) + "…" : text;
            it.time = sbn.getPostTime();
            it.color = appColor(pkg);
            it.open = n.contentIntent;
            it.autoCancel = (n.flags & Notification.FLAG_AUTO_CANCEL) != 0;
            android.content.pm.PackageManager pm = getPackageManager();
            try {
                it.app = pm.getApplicationLabel(pm.getApplicationInfo(pkg, 0)).toString();
            } catch (Exception e) {
                it.app = Hub.SOCIAL.containsKey(pkg) ? Hub.SOCIAL.get(pkg) : pkg;
            }
            if (n.actions != null) for (Notification.Action a : n.actions) {
                if (a.actionIntent != null && a.getRemoteInputs() != null && a.getRemoteInputs().length > 0) {
                    it.reply = a;
                    break;
                }
            }
            it.icon = iconBitmap(pm, pkg);
            try {
                android.graphics.drawable.Icon li = n.getLargeIcon();
                if (li != null) it.photo = toBitmap(li.loadDrawable(this), 96);
            } catch (Exception ignored) {
            }
            h.post(() -> {
                Hub.Notif old = Hub.notif(key);
                boolean wave = fresh && !(again && old != null);
                if (old != null) Hub.notifs.remove(old);
                Hub.notifs.add(0, it);
                while (Hub.notifs.size() > 12) Hub.notifs.remove(Hub.notifs.size() - 1);
                if (wave) Hub.notifAt = android.os.SystemClock.uptimeMillis();
                Hub.callChanged();
            });
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    private final Map<String, android.graphics.Bitmap> iconCache = new HashMap<>();

    private android.graphics.Bitmap iconBitmap(android.content.pm.PackageManager pm, String pkg) {
        android.graphics.Bitmap b = iconCache.get(pkg);
        if (b != null) return b;
        try {
            b = toBitmap(pm.getApplicationIcon(pkg), 72);
        } catch (Exception ignored) {
        }
        if (b != null) {
            if (iconCache.size() > 30) iconCache.clear();
            iconCache.put(pkg, b);
        }
        return b;
    }

    static android.graphics.Bitmap toBitmap(android.graphics.drawable.Drawable dr, int px) {
        if (dr == null) return null;
        android.graphics.Bitmap b = android.graphics.Bitmap.createBitmap(px, px, android.graphics.Bitmap.Config.ARGB_8888);
        android.graphics.Canvas cv = new android.graphics.Canvas(b);
        dr.setBounds(0, 0, px, px);
        dr.draw(cv);
        return b;
    }

    int appColor(String pkg) {
        Integer c = appColors.get(pkg);
        if (c != null) return c;
        int col = brandColor(pkg);
        if (col == 0xFFB9A4FF) {
            try {
                android.graphics.drawable.Drawable d = getPackageManager().getApplicationIcon(pkg);
                android.graphics.Bitmap b = android.graphics.Bitmap.createBitmap(48, 48, android.graphics.Bitmap.Config.ARGB_8888);
                android.graphics.Canvas cv = new android.graphics.Canvas(b);
                d.setBounds(0, 0, 48, 48);
                d.draw(cv);
                col = IconCache.colorOf(b);
                b.recycle();
            } catch (Exception ignored) {
            }
        }
        appColors.put(pkg, col);
        return col;
    }

    // ───────── isla de llamada encima de otras apps ─────────

    IslandView callIsland;

    void syncCallIsland() {
        try {
            if (prefs == null) prefs = Hub.prefs(this);
            boolean want = Hub.call != null && !Hub.homeVisible && !LockActivity.showing
                    && prefs.getBoolean("islandCalls", true) && Settings.canDrawOverlays(this);
            if (!want) {
                if (callIsland != null) {
                    callIsland.stop();
                    try {
                        wm.removeView(callIsland);
                    } catch (Exception ignored) {
                    }
                    callIsland = null;
                }
                return;
            }
            float dn = getResources().getDisplayMetrics().density;
            boolean ring = Hub.call.ringing;
            WindowManager.LayoutParams p = new WindowManager.LayoutParams(
                    WindowManager.LayoutParams.MATCH_PARENT, Math.round((ring ? 132 : 64) * dn),
                    WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                    WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN
                            | WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS | WindowManager.LayoutParams.FLAG_HARDWARE_ACCELERATED,
                    PixelFormat.TRANSLUCENT);
            p.gravity = Gravity.TOP | Gravity.START;
            p.x = 0;
            p.y = 0;
            if (Build.VERSION.SDK_INT >= 30) {
                p.layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS;
                p.setFitInsetsTypes(0);
            } else p.layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES;
            if (callIsland == null) {
                callIsland = new IslandView(this);
                callIsland.setOverlay();
                final float dn2 = dn;
                callIsland.setSizeWish(tall -> {
                    try {
                        if (callIsland == null) return;
                        WindowManager.LayoutParams lp = (WindowManager.LayoutParams) callIsland.getLayoutParams();
                        int hWant = Math.round((tall ? 148 : 64) * dn2);
                        if (lp.height != hWant) {
                            lp.height = hWant;
                            wm.updateViewLayout(callIsland, lp);
                        }
                    } catch (Exception ignored) {
                    }
                });
                wm.addView(callIsland, p);
                callIsland.start();
            } else {
                WindowManager.LayoutParams cur = (WindowManager.LayoutParams) callIsland.getLayoutParams();
                if (cur != null && cur.height > p.height) p.height = cur.height; // si está abierta, no la recorta
                wm.updateViewLayout(callIsland, p);
            }
        } catch (Exception e) {
            callIsland = null;
        }
    }

    // ───────── llamadas (para la Dynamic Island) ─────────

    static boolean isCallNotif(StatusBarNotification sbn) {
        Notification n = sbn.getNotification();
        if (Notification.CATEGORY_CALL.equals(n.category)) return true;
        String p = sbn.getPackageName();
        return (p.contains("incallui") || p.contains("dialer") || p.equals("com.android.server.telecom")) && sbn.isOngoing();
    }

    private static boolean has(CharSequence t, String... w) {
        if (t == null) return false;
        String s = t.toString().toLowerCase();
        for (String x : w) if (s.contains(x)) return true;
        return false;
    }

    void readCall(StatusBarNotification sbn) {
        try {
            if (!isCallNotif(sbn)) return;
            Notification n = sbn.getNotification();
            Bundle x = n.extras;
            Hub.Call c = Hub.call != null && sbn.getKey().equals(Hub.call.key) ? Hub.call : new Hub.Call();
            c.key = sbn.getKey();
            c.pkg = sbn.getPackageName();
            String name = null;
            if (x != null) {
                if (Build.VERSION.SDK_INT >= 31) {
                    Person who = x.getParcelable(Notification.EXTRA_CALL_PERSON);
                    if (who != null && who.getName() != null) name = who.getName().toString();
                }
                if (name == null) name = str(x.getCharSequence(Notification.EXTRA_TITLE));
            }
            c.name = name == null || name.isEmpty() ? "Llamada" : name;
            c.open = n.contentIntent != null ? n.contentIntent : n.fullScreenIntent;
            c.answer = null;
            c.decline = null;
            boolean ringing = false;
            int type = x == null ? 0 : x.getInt("android.callType", 0); // 1 entrante · 2 en curso · 3 filtrando
            if (n.actions != null) for (Notification.Action a : n.actions) {
                if (has(a.title, "contest", "answer", "aceptar", "responder")) {
                    c.answer = a.actionIntent;
                    ringing = true;
                } else if (has(a.title, "rechaz", "declin", "colgar", "finaliz", "hang", "end", "terminar")) c.decline = a.actionIntent;
            }
            if (type == 1) ringing = true;
            else if (type == 2) ringing = false;
            boolean chrono = x != null && x.getBoolean(Notification.EXTRA_SHOW_CHRONOMETER, false);
            if (c.ringing && !ringing || c.since == 0) c.since = chrono && n.when > 0 ? n.when : System.currentTimeMillis();
            if (!ringing && chrono && n.when > 0) c.since = n.when;
            c.ringing = ringing;
            Hub.call = c;
            h.post(() -> {
                Hub.callChanged();
                syncCallIsland();
            });
        } catch (Exception ignored) {
        }
    }

    @Override
    public void onNotificationRemoved(StatusBarNotification sbn) {
        final String rk = sbn.getKey();
        h.post(() -> {
            Hub.Notif gone = Hub.notif(rk);
            if (gone != null) {
                Hub.notifs.remove(gone);
                Hub.callChanged();
            }
        });
        if (Hub.call != null && sbn.getKey().equals(Hub.call.key)) {
            Hub.call = null;
            h.post(() -> {
                Hub.callChanged();
                syncCallIsland();
            });
        }
        if (!Hub.isWhatsApp(sbn.getPackageName())) return;
        // El usuario lo leyó en WhatsApp: ya no está "sin leer"
        String key = chatKey(sbn.getNotification().extras);
        Hub.Chat c = key == null ? null : Hub.chats.get(key);
        if (c != null) {
            c.unread = 0;
            Hub.changed();
        }
    }

    static String str(CharSequence c) {
        return c == null ? null : c.toString().trim();
    }

    static String chatKey(Bundle x) {
        String conv = str(x.getCharSequence(Notification.EXTRA_CONVERSATION_TITLE));
        if (conv != null && !conv.isEmpty()) return conv;
        return str(x.getCharSequence(Notification.EXTRA_TITLE));
    }

    static String senderOf(Bundle m) {
        CharSequence s = m.getCharSequence("sender");
        if (s != null) return s.toString();
        try {
            Parcelable p = m.getParcelable("sender_person");
            if (p instanceof Person && ((Person) p).getName() != null) return ((Person) p).getName().toString();
        } catch (Exception ignored) {
        }
        return null;
    }

    void ingest(StatusBarNotification sbn, boolean fresh) {
        try {
            String pkg = sbn.getPackageName();
            String app = Hub.SOCIAL.get(pkg);
            if (app == null) return;
            Notification n = sbn.getNotification();
            if ((n.flags & Notification.FLAG_GROUP_SUMMARY) != 0) return;
            if (sbn.isOngoing()) return;
            Bundle x = n.extras;
            if (x == null) return;
            String title = str(x.getCharSequence(Notification.EXTRA_TITLE));
            String text = str(x.getCharSequence(Notification.EXTRA_TEXT));
            String conv = str(x.getCharSequence(Notification.EXTRA_CONVERSATION_TITLE));
            Parcelable[] msgs = x.getParcelableArray(Notification.EXTRA_MESSAGES);
            String sender = title, bodyTxt = text;
            if (msgs != null && msgs.length > 0 && msgs[msgs.length - 1] instanceof Bundle) {
                Bundle last = (Bundle) msgs[msgs.length - 1];
                String b = str(last.getCharSequence("text"));
                if (b != null) bodyTxt = b;
                String s = senderOf(last);
                if (s != null) sender = s;
            }
            if (bodyTxt == null || bodyTxt.isEmpty()) return;
            if (title != null && title.equalsIgnoreCase(app) && bodyTxt.matches("(?i).*(mensajes nuevos|new messages|comprobando).*")) return;

            String sentence;
            if (Hub.MESSENGERS.contains(pkg)) {
                if (conv != null && !conv.isEmpty() && sender != null && !conv.equals(sender))
                    sentence = sender + " en " + conv + ": " + bodyTxt;
                else sentence = (sender == null ? "Alguien" : sender) + " te escribió: " + bodyTxt;
            } else if (Hub.MAIL.contains(pkg)) {
                sentence = "Tienes un correo de " + (title == null ? "alguien" : title) + ": " + bodyTxt;
            } else {
                if (title == null || title.equalsIgnoreCase(app) || bodyTxt.contains(title))
                    sentence = "En " + app + ", " + bodyTxt;
                else sentence = "En " + app + ", " + title + ": " + bodyTxt;
            }
            if (sentence.length() > 240) sentence = sentence.substring(0, 237) + "…";

            boolean dup = false;
            for (int i = 0; i < Math.min(15, Hub.feed.size()); i++) {
                Hub.FeedItem f = Hub.feed.get(i);
                if (f.pkg.equals(pkg) && f.sentence.equals(sentence)) {
                    dup = true;
                    if (f.intent == null) f.intent = n.contentIntent;
                    break;
                }
            }
            if (!dup) {
                Hub.FeedItem f = new Hub.FeedItem();
                f.pkg = pkg;
                f.app = app;
                f.sentence = sentence;
                f.time = sbn.getPostTime();
                f.intent = n.contentIntent;
                int pos = 0;
                while (pos < Hub.feed.size() && Hub.feed.get(pos).time > f.time) pos++;
                Hub.feed.add(pos, f);
                while (Hub.feed.size() > 80) Hub.feed.remove(Hub.feed.size() - 1);
                Hub.saveFeedLater(this);
            }

            if (fresh && !dup) h.post(() -> showCelestial(pkg));
            if (Hub.isWhatsApp(pkg)) updateChat(sbn, n, x, msgs, fresh && !dup);

            if (fresh && !dup && Hub.MESSENGERS.contains(pkg)) {
                String who = sender != null ? sender : title;
                if (Hub.isImportant(this, who) || Hub.isImportant(this, title)) {
                    Hub.happyUntil = System.currentTimeMillis() + 15 * 60_000L;
                    Hub.happyName = who;
                }
            }
            Hub.changed();
        } catch (Exception ignored) {
        }
    }

    void updateChat(StatusBarNotification sbn, Notification n, Bundle x, Parcelable[] msgs, boolean fresh) {
        String key = chatKey(x);
        if (key == null || key.isEmpty()) return;
        Hub.Chat c = Hub.chats.get(key);
        if (c == null) {
            c = new Hub.Chat();
            c.key = key;
            c.title = key;
            Hub.chats.put(key, c);
        }
        if (msgs != null && msgs.length > 0) {
            // Reemplaza los recibidos con lo que trae la notificación y conserva lo que tú enviaste
            Iterator<Hub.Msg> it = c.msgs.iterator();
            while (it.hasNext()) if (!it.next().mine) it.remove();
            for (Parcelable p : msgs) {
                if (!(p instanceof Bundle)) continue;
                Bundle b = (Bundle) p;
                Hub.Msg m = new Hub.Msg();
                m.text = str(b.getCharSequence("text"));
                if (m.text == null) continue;
                m.time = b.getLong("time");
                m.sender = senderOf(b);
                m.mine = m.sender == null;
                if (m.mine) {
                    boolean seen = false;
                    for (Hub.Msg o : c.msgs) if (o.mine && m.text.equals(o.text)) seen = true;
                    if (seen) continue;
                }
                c.msgs.add(m);
            }
            java.util.Collections.sort(c.msgs, (a, b) -> Long.compare(a.time, b.time));
        } else {
            Hub.Msg m = new Hub.Msg();
            m.text = str(x.getCharSequence(Notification.EXTRA_TEXT));
            m.sender = str(x.getCharSequence(Notification.EXTRA_TITLE));
            m.time = sbn.getPostTime();
            Hub.Msg last = c.last();
            if (m.text != null && (last == null || !m.text.equals(last.text))) c.msgs.add(m);
        }
        while (c.msgs.size() > 60) c.msgs.remove(0);
        c.time = Math.max(c.time, sbn.getPostTime());
        if (fresh) c.unread++;
        c.open = n.contentIntent;
        if (n.actions != null) {
            for (Notification.Action a : n.actions) {
                if (a.getRemoteInputs() != null && a.getRemoteInputs().length > 0) {
                    c.reply = a;
                    break;
                }
            }
        }
    }

    // ───────── no molestar ─────────

    @Override
    public void onInterruptionFilterChanged(int f) {
        Hub.dnd = f > INTERRUPTION_FILTER_ALL;
        refreshOverlays();
        Hub.changed();
    }

    /** Devuelve false si Android no dejó cambiarlo (falta el permiso de "No molestar"). */
    boolean setDnd(boolean on) {
        int filter = on ? INTERRUPTION_FILTER_PRIORITY : INTERRUPTION_FILTER_ALL;
        NotificationManager nm = (NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);
        try {
            if (nm.isNotificationPolicyAccessGranted()) {
                nm.setInterruptionFilter(on ? NotificationManager.INTERRUPTION_FILTER_PRIORITY : NotificationManager.INTERRUPTION_FILTER_ALL);
            } else {
                requestInterruptionFilter(filter);
            }
        } catch (Exception e) {
            return false;
        }
        Hub.dnd = on;
        refreshOverlays();
        Hub.changed();
        return true;
    }

    // ───────── audífonos → abrir música ─────────

    final AudioDeviceCallback audioCb = new AudioDeviceCallback() {
        @Override
        public void onAudioDevicesAdded(AudioDeviceInfo[] ds) {
            for (AudioDeviceInfo d : ds) {
                if (!d.isSink() || knownDevices.contains(d.getId())) continue;
                knownDevices.add(d.getId());
                if (devicesReady && isHeadphone(d.getType())) onHeadphones();
            }
        }

        @Override
        public void onAudioDevicesRemoved(AudioDeviceInfo[] ds) {
            for (AudioDeviceInfo d : ds) knownDevices.remove(d.getId());
        }
    };

    void registerAudio() {
        try {
            knownDevices.clear();
            for (AudioDeviceInfo d : am.getDevices(AudioManager.GET_DEVICES_OUTPUTS)) knownDevices.add(d.getId());
            devicesReady = false;
            am.registerAudioDeviceCallback(audioCb, h);
            h.postDelayed(() -> devicesReady = true, 2000);
        } catch (Exception ignored) {
        }
    }

    static boolean isHeadphone(int t) {
        return t == AudioDeviceInfo.TYPE_WIRED_HEADSET || t == AudioDeviceInfo.TYPE_WIRED_HEADPHONES
                || t == AudioDeviceInfo.TYPE_BLUETOOTH_A2DP || t == AudioDeviceInfo.TYPE_USB_HEADSET
                || t == 26 /* TYPE_BLE_HEADSET */ || t == 30 /* TYPE_BLE_BROADCAST */;
    }

    void onHeadphones() {
        long now = System.currentTimeMillis();
        if (now - lastHeadphones < 10_000) return;
        lastHeadphones = now;
        if (!prefs.getBoolean("autoMusic", true)) return;
        String pkg = musicPackage(this);
        if (pkg == null) return;
        Intent i = getPackageManager().getLaunchIntentForPackage(pkg);
        if (i == null) return;
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED);
        try {
            startActivity(i);
            Toast.makeText(this, "🎧 Audífonos conectados", Toast.LENGTH_SHORT).show();
        } catch (Exception ignored) {
        }
        if (prefs.getBoolean("autoPlay", true)) {
            h.postDelayed(() -> {
                if (!am.isMusicActive()) {
                    am.dispatchMediaKeyEvent(new KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_MEDIA_PLAY));
                    am.dispatchMediaKeyEvent(new KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_MEDIA_PLAY));
                }
            }, 2500);
        }
    }

    /** App de música elegida; si no hay, busca DMG Sound, YouTube Music o Spotify. */
    static String musicPackage(Context c) {
        PackageManager pm = c.getPackageManager();
        String p = Hub.prefs(c).getString("musicPkg", null);
        if (p != null && pm.getLaunchIntentForPackage(p) != null) return p;
        Intent li = new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER);
        for (android.content.pm.ResolveInfo ri : pm.queryIntentActivities(li, 0)) {
            CharSequence l = ri.loadLabel(pm);
            if (l != null && l.toString().toLowerCase().contains("dmg")) return ri.activityInfo.packageName;
        }
        String[] known = {"com.google.android.apps.youtube.music", "com.spotify.music", "deezer.android.app",
                "com.apple.android.music", "com.sec.android.app.music"};
        for (String k : known) if (pm.getLaunchIntentForPackage(k) != null) return k;
        return null;
    }

    // ───────── app en primer plano (tiempo en la app y modo juego) ─────────

    final Runnable poller = new Runnable() {
        @Override
        public void run() {
            pollForeground();
            boolean on = true;
            try {
                on = ((PowerManager) getSystemService(Context.POWER_SERVICE)).isInteractive();
            } catch (Exception ignored) {
            }
            h.postDelayed(this, on ? 5000 : 60_000); // cada 5 s con pantalla encendida; apagada casi no despierta
        }
    };

    void pollForeground() {
        try {
            PowerManager pw = (PowerManager) getSystemService(Context.POWER_SERVICE);
            if (!pw.isInteractive()) {
                lastPoll = 0;
                return;
            }
            UsageStatsManager um = (UsageStatsManager) getSystemService(Context.USAGE_STATS_SERVICE);
            long now = System.currentTimeMillis();
            long from = lastPoll == 0 ? now - 60_000 : lastPoll - 500;
            UsageEvents ev = um.queryEvents(from, now);
            UsageEvents.Event e = new UsageEvents.Event();
            String fg = null;
            long ts = 0;
            while (ev.hasNextEvent()) {
                ev.getNextEvent(e);
                if (e.getEventType() == UsageEvents.Event.ACTIVITY_RESUMED) {
                    fg = e.getPackageName();
                    ts = e.getTimeStamp();
                }
            }
            lastPoll = now;
            if (fg == null || fg.equals(Hub.currentPkg)) return;
            if (!Hub.currentPkg.isEmpty() && !isHomeLike(Hub.currentPkg)) {
                Hub.lastPkg = Hub.currentPkg;
                Hub.lastDur = ts - Hub.sessionStart;
            }
            Hub.currentPkg = fg;
            Hub.sessionStart = ts;
            updatePeek();
            boolean g = isGame(fg);
            if (g != Hub.gaming) {
                Hub.gaming = g;
                refreshOverlays();
            }
            Hub.changed();
        } catch (Exception ignored) {
        }
    }

    boolean isHomeLike(String p) {
        return p.equals(getPackageName()) || p.equals("com.sec.android.app.launcher")
                || p.equals("com.android.systemui") || p.equals("com.google.android.apps.nexuslauncher");
    }

    boolean isGame(String pkg) {
        Boolean c = gameCache.get(pkg);
        if (c != null) return c;
        boolean g = false;
        try {
            ApplicationInfo ai = getPackageManager().getApplicationInfo(pkg, 0);
            g = ai.category == ApplicationInfo.CATEGORY_GAME || (ai.flags & ApplicationInfo.FLAG_IS_GAME) != 0;
        } catch (Exception ignored) {
        }
        gameCache.put(pkg, g);
        return g;
    }

    // ───────── overlays ─────────

    void refreshOverlays() {
        if (prefs == null) return;
        boolean can = Settings.canDrawOverlays(this);
        int color = 0;
        if (prefs.getBoolean("edge", true)) {
            if (Hub.lowBatt) color = RED;
            else if (System.currentTimeMillis() < chargeFlashUntil) color = GREEN;
            else if (Hub.gaming) color = BLUE;
            else if (Hub.dnd) color = RED;
        }
        if (color != 0 && can) {
            if (edge == null) {
                edge = new EdgeLightView(this);
                try {
                    wm.addView(edge, edgeParams());
                } catch (Exception e) {
                    edge = null;
                }
            }
            if (edge != null) {
                edge.animate().cancel();
                edge.setAlpha(1f);
                edge.setColor(color);
            }
        } else removeEdge();
        updatePeek();
    }

    /** Auri se asoma por el borde mientras estás en WhatsApp. */
    void updatePeek() {
        if (prefs == null) return;
        boolean want = Settings.canDrawOverlays(this) && prefs.getBoolean("auriWa", true) && prefs.getBoolean("petOn", true)
                && Hub.isWhatsApp(Hub.currentPkg) && !Hub.gaming;
        if (want) {
            if (peek == null) peek = new PeekView(this);
            peek.show();
        } else if (peek != null) {
            peek.hide();
        }
    }

    // ───────── luz celestial en todo el teléfono ─────────

    private CelestialView sky;

    static int brandColor(String pkg) {
        if (pkg == null) return 0xFFB9A4FF;
        if (pkg.contains("whatsapp")) return 0xFF25D366;
        if (pkg.contains("instagram")) return 0xFFE1306C;
        if (pkg.contains("facebook") || pkg.contains("messenger") || pkg.contains("orca")) return 0xFF1877F2;
        if (pkg.contains("gm") || pkg.contains("mail")) return 0xFFEA4335;
        if (pkg.contains("telegram")) return 0xFF2AABEE;
        if (pkg.contains("tiktok") || pkg.contains("musically")) return 0xFFFE2C55;
        if (pkg.contains("twitter") || pkg.contains("x.android")) return 0xFFE7E9EA;
        return 0xFFB9A4FF;
    }

    /** Cuando llega algo y no estás en el inicio: la luz baja desde arriba. */
    void showCelestial(String pkg) {
        try {
            if (prefs == null || !prefs.getBoolean("celestial", true) || !Settings.canDrawOverlays(this)) return;
            if (Hub.gaming || Hub.dnd) return;
            if (Hub.homeVisible || getPackageName().equals(Hub.currentPkg)) return; // el inicio tiene la suya
            if (sky != null) return;
            sky = new CelestialView(this);
            final CelestialView v = sky;
            v.setOnDone(() -> h.post(() -> {
                try {
                    wm.removeView(v);
                } catch (Exception ignored) {
                }
                if (sky == v) sky = null;
            }));
            wm.addView(v, edgeParams());
            v.play(brandColor(pkg), -1, 0);
        } catch (Exception e) {
            sky = null;
        }
    }

    /** Cargador conectado: el borde se enciende en verde unos segundos, como el rojo de batería baja. */
    void startChargeFlash() {
        if (prefs == null || !prefs.getBoolean("edge", true) || !prefs.getBoolean("chargeEdge", true)) return;
        chargeFlashUntil = System.currentTimeMillis() + CHARGE_FLASH_MS;
        h.removeCallbacks(chargeFlashEnd);
        h.postDelayed(chargeFlashEnd, CHARGE_FLASH_MS + 50);
        refreshOverlays();
    }

    /** Se apaga la luz verde con un desvanecido suave. */
    void endChargeFlash() {
        h.removeCallbacks(chargeFlashEnd);
        boolean was = chargeFlashUntil != 0;
        chargeFlashUntil = 0;
        if (!was) return;
        if (edge != null && !Hub.lowBatt && !Hub.gaming && !Hub.dnd) {
            edge.animate().alpha(0f).setDuration(700).withEndAction(this::refreshOverlays).start();
        } else refreshOverlays();
    }

    private void removeEdge() {
        if (edge == null) return;
        try {
            wm.removeView(edge);
        } catch (Exception ignored) {
        }
        edge = null;
    }

    /** Tamaño real de la pantalla en la orientación actual (vertical u horizontal). */
    @SuppressWarnings("deprecation")
    static android.graphics.Point realSize(Context c) {
        android.graphics.Point pt = new android.graphics.Point();
        try {
            android.hardware.display.DisplayManager dm = (android.hardware.display.DisplayManager) c.getSystemService(Context.DISPLAY_SERVICE);
            dm.getDisplay(android.view.Display.DEFAULT_DISPLAY).getRealSize(pt);
        } catch (Exception ignored) {
        }
        if (pt.x <= 0 || pt.y <= 0) {
            pt.x = c.getResources().getDisplayMetrics().widthPixels;
            pt.y = c.getResources().getDisplayMetrics().heightPixels;
        }
        return pt;
    }

    /** Al girar el teléfono, los bordes de luz y Auri se ajustan a la nueva forma de la pantalla. */
    private final Runnable relayout = () -> {
        if (wm == null) return;
        try {
            if (edge != null) wm.updateViewLayout(edge, edgeParams());
        } catch (Exception ignored) {
        }
        try {
            if (sky != null) wm.updateViewLayout(sky, edgeParams());
        } catch (Exception ignored) {
        }
        if (peek != null) peek.fitScreen(realSize(this).y);
    };

    private final android.hardware.display.DisplayManager.DisplayListener dispCb = new android.hardware.display.DisplayManager.DisplayListener() {
        @Override
        public void onDisplayAdded(int id) {
        }

        @Override
        public void onDisplayRemoved(int id) {
        }

        @Override
        public void onDisplayChanged(int id) {
            if (id != android.view.Display.DEFAULT_DISPLAY) return;
            h.removeCallbacks(relayout);
            h.post(relayout);
            h.postDelayed(relayout, 350);
        }
    };

    @Override
    public void onConfigurationChanged(android.content.res.Configuration nc) {
        super.onConfigurationChanged(nc);
        h.removeCallbacks(relayout);
        h.post(relayout);
        h.postDelayed(relayout, 350);
    }

    private WindowManager.LayoutParams edgeParams() {
        android.graphics.Point sz = realSize(this);
        WindowManager.LayoutParams p = new WindowManager.LayoutParams(sz.x, sz.y,
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE | WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
                        | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN | WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS
                        | WindowManager.LayoutParams.FLAG_HARDWARE_ACCELERATED,
                PixelFormat.TRANSLUCENT);
        p.gravity = Gravity.TOP | Gravity.START;
        p.alpha = 0.8f; // por debajo del límite de Android para que los toques pasen
        if (Build.VERSION.SDK_INT >= 30) {
            p.layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS;
            p.setFitInsetsTypes(0);
        } else {
            p.layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES;
        }
        return p;
    }
}
