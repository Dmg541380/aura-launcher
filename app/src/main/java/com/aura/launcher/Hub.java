package com.aura.launcher;

import android.app.Notification;
import android.app.PendingIntent;
import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** Estado compartido entre el servicio (notificaciones, overlays) y la pantalla de inicio. Todo en el hilo principal. */
final class Hub {
    private Hub() {
    }

    interface Listener {
        void onHubChanged();
    }

    static class FeedItem {
        String pkg, app, sentence;
        long time;
        PendingIntent intent;
    }

    static class Msg {
        String text, sender;
        long time;
        boolean mine;
    }

    static class Chat {
        String key, title;
        long time;
        int unread;
        final List<Msg> msgs = new ArrayList<>();
        Notification.Action reply;
        PendingIntent open;

        Msg last() {
            return msgs.isEmpty() ? null : msgs.get(msgs.size() - 1);
        }
    }

    /** Llamada en curso o entrando (la lee el servicio de notificaciones; la muestra la Dynamic Island). */
    static final class Call {
        String key, pkg, name;
        boolean ringing;
        long since;          // inicio de la llamada (para el cronómetro)
        PendingIntent answer, decline, open;
    }

    static Call call;
    /** Último aviso que debe encender el borde de la isla (solo luz, sin íconos ni números). */
    static long lastGreet;
    static int glowColor;
    static long glowAt;

    static void notifGlow(int color) {
        glowColor = color;
        glowAt = android.os.SystemClock.uptimeMillis();
        callChanged();
    }
    // ───────── avisos junto a la isla (Aura 5.5) ─────────

    /** Un aviso de cualquier app, listo para verse como punto junto a la isla y abrirse en ella. */
    static final class Notif {
        String key, pkg, app, title, text;
        long time;
        int color;
        boolean autoCancel;
        PendingIntent open;
        android.app.Notification.Action reply;
        android.graphics.Bitmap icon, photo;
    }

    /** Avisos pendientes, el más nuevo primero. */
    static final List<Notif> notifs = new ArrayList<>();
    /** Cuándo llegó el último aviso nuevo (para la onda verde de la isla). */
    static long notifAt;

    static Notif notif(String key) {
        for (Notif n : notifs) if (n.key.equals(key)) return n;
        return null;
    }

    /** Quita el aviso de la isla y de la barra de Android. */
    static void dismissNotif(Notif n) {
        if (n == null) return;
        notifs.remove(n);
        try {
            if (MediaListener.instance != null) MediaListener.instance.cancelNotification(n.key);
        } catch (Exception ignored) {
        }
        callChanged();
    }

    static final List<Runnable> callWatchers = new ArrayList<>();

    static void callChanged() {
        for (Runnable r : new ArrayList<>(callWatchers)) {
            try {
                r.run();
            } catch (Exception ignored) {
            }
        }
    }

    static final List<FeedItem> feed = new ArrayList<>();       // más reciente primero
    static final Map<String, Chat> chats = new LinkedHashMap<>();

    static String currentPkg = "";
    static long sessionStart;
    static String lastPkg;
    static long lastDur;

    static long happyUntil;
    static String happyName;

    static boolean dnd, gaming, listenerOn, lowBatt;
    static volatile boolean homeVisible; // el inicio de Aura está en pantalla

    private static final List<Listener> listeners = new ArrayList<>();
    private static boolean feedLoaded;

    static void add(Listener l) {
        if (!listeners.contains(l)) listeners.add(l);
    }

    static void remove(Listener l) {
        listeners.remove(l);
    }

    static void changed() {
        for (Listener l : new ArrayList<>(listeners)) {
            try {
                l.onHubChanged();
            } catch (Exception ignored) {
            }
        }
    }

    static List<Chat> sortedChats() {
        List<Chat> l = new ArrayList<>(chats.values());
        Collections.sort(l, (a, b) -> Long.compare(b.time, a.time));
        return l;
    }

    static int unreadChats() {
        int n = 0;
        for (Chat c : chats.values()) if (c.unread > 0) n++;
        return n;
    }

    // ── persistencia del feed (sin los PendingIntent, que no se pueden guardar) ──

    static void loadFeed(Context c) {
        if (feedLoaded) return;
        feedLoaded = true;
        try {
            String s = prefs(c).getString("feed", "[]");
            JSONArray a = new JSONArray(s);
            for (int i = 0; i < a.length(); i++) {
                JSONObject o = a.getJSONObject(i);
                FeedItem f = new FeedItem();
                f.pkg = o.getString("p");
                f.app = o.getString("a");
                f.sentence = o.getString("s");
                f.time = o.getLong("t");
                feed.add(f);
            }
        } catch (Exception ignored) {
        }
    }

    static void saveFeed(Context c) {
        try {
            JSONArray a = new JSONArray();
            for (int i = 0; i < Math.min(80, feed.size()); i++) {
                FeedItem f = feed.get(i);
                JSONObject o = new JSONObject();
                o.put("p", f.pkg);
                o.put("a", f.app);
                o.put("s", f.sentence);
                o.put("t", f.time);
                a.put(o);
            }
            prefs(c).edit().putString("feed", a.toString()).apply();
        } catch (Exception ignored) {
        }
    }

    // guardar el historial cuesta; con muchas notificaciones seguidas se agrupa en una sola escritura
    private static final android.os.Handler hFeed = new android.os.Handler(android.os.Looper.getMainLooper());
    private static Context feedCtx;
    private static final Runnable feedSave = () -> {
        if (feedCtx != null) saveFeed(feedCtx);
    };

    static void saveFeedLater(Context c) {
        feedCtx = c.getApplicationContext();
        hFeed.removeCallbacks(feedSave);
        hFeed.postDelayed(feedSave, 3000);
    }

    static void clearFeed(Context c) {
        feed.clear();
        saveFeed(c);
        changed();
    }

    static SharedPreferences prefs(Context c) {
        return c.getSharedPreferences("aura", Context.MODE_PRIVATE);
    }

    // ── redes sociales conocidas ──

    static final Map<String, String> SOCIAL = new HashMap<>();
    static final List<String> MESSENGERS = new ArrayList<>();
    static final List<String> MAIL = new ArrayList<>();

    static {
        SOCIAL.put("com.whatsapp", "WhatsApp");
        SOCIAL.put("com.whatsapp.w4b", "WhatsApp Business");
        SOCIAL.put("org.telegram.messenger", "Telegram");
        SOCIAL.put("com.facebook.orca", "Messenger");
        SOCIAL.put("com.facebook.katana", "Facebook");
        SOCIAL.put("com.facebook.lite", "Facebook");
        SOCIAL.put("com.instagram.android", "Instagram");
        SOCIAL.put("com.zhiliaoapp.musically", "TikTok");
        SOCIAL.put("com.ss.android.ugc.trill", "TikTok");
        SOCIAL.put("com.twitter.android", "X");
        SOCIAL.put("com.instagram.barcelona", "Threads");
        SOCIAL.put("com.snapchat.android", "Snapchat");
        SOCIAL.put("com.linkedin.android", "LinkedIn");
        SOCIAL.put("com.google.android.youtube", "YouTube");
        SOCIAL.put("com.discord", "Discord");
        SOCIAL.put("com.google.android.gm", "Gmail");
        SOCIAL.put("com.microsoft.office.outlook", "Outlook");
        SOCIAL.put("com.samsung.android.email.provider", "Correo");
        SOCIAL.put("com.google.android.apps.messaging", "Mensajes");
        SOCIAL.put("com.samsung.android.messaging", "Mensajes");
        MESSENGERS.add("com.whatsapp");
        MESSENGERS.add("com.whatsapp.w4b");
        MESSENGERS.add("org.telegram.messenger");
        MESSENGERS.add("com.facebook.orca");
        MESSENGERS.add("com.discord");
        MESSENGERS.add("com.google.android.apps.messaging");
        MESSENGERS.add("com.samsung.android.messaging");
        MAIL.add("com.google.android.gm");
        MAIL.add("com.microsoft.office.outlook");
        MAIL.add("com.samsung.android.email.provider");
    }

    static boolean isWhatsApp(String pkg) {
        return "com.whatsapp".equals(pkg) || "com.whatsapp.w4b".equals(pkg);
    }

    static boolean isImportant(Context c, String name) {
        if (name == null) return false;
        String list = prefs(c).getString("vip", "");
        if (list == null || list.trim().isEmpty()) return false;
        String n = MainActivity.normalize(name);
        for (String v : list.split(",")) {
            String t = MainActivity.normalize(v);
            if (!t.isEmpty() && (n.equals(t) || n.startsWith(t + " ") || n.contains(t))) return true;
        }
        return false;
    }

    private static final String[] URGENT = {"urgente", "urgencia", "emergencia", "importante", "ayuda", "auxilio",
            "llamame", "llama ya", "contestame", "respondeme", "responde ya", "cuanto antes", "ya mismo", "ahora mismo",
            "hospital", "accidente", "ultimo aviso", "vence hoy", "te necesito", "es grave", "no contestas"};

    /** ¿Este aviso parece urgente? Reglas locales (palabras, "!!", contactos VIP), sin IA ni internet. */
    static boolean urgent(Context c, FeedItem f) {
        if (f == null || f.sentence == null) return false;
        String s = " " + MainActivity.normalize(f.sentence) + " ";
        for (String k : URGENT) if (s.contains(" " + k)) return true;
        if (f.sentence.contains("!!") || f.sentence.contains("🚨")) return true;
        int cut = f.sentence.indexOf(':');
        String who = cut > 0 ? f.sentence.substring(0, cut) : "";
        return !who.isEmpty() && isImportant(c, who);
    }

    static String lower(String s) {
        return s == null ? "" : s.toLowerCase(Locale.ROOT);
    }
}
