package com.aura.launcher;

import android.app.usage.NetworkStats;
import android.app.usage.NetworkStatsManager;
import android.app.usage.UsageEvents;
import android.app.usage.UsageStatsManager;
import android.content.Context;
import android.net.ConnectivityManager;

import java.util.Calendar;
import java.util.HashMap;
import java.util.Map;

/** Tiempo de uso de hoy por app y datos gastados (requiere "Acceso de uso"). Llamar en segundo plano. */
final class UsageHelper {
    private UsageHelper() {
    }

    static long startOfDay() {
        Calendar c = Calendar.getInstance();
        c.set(Calendar.HOUR_OF_DAY, 0);
        c.set(Calendar.MINUTE, 0);
        c.set(Calendar.SECOND, 0);
        c.set(Calendar.MILLISECOND, 0);
        return c.getTimeInMillis();
    }

    /** Llena time (ms en primer plano) y opens (veces abierta) para todas las apps desde la medianoche. */
    static void today(Context ctx, Map<String, Long> time, Map<String, Integer> opens) {
        try {
            UsageStatsManager um = (UsageStatsManager) ctx.getSystemService(Context.USAGE_STATS_SERVICE);
            long start = startOfDay(), now = System.currentTimeMillis();
            UsageEvents evs = um.queryEvents(start, now);
            UsageEvents.Event e = new UsageEvents.Event();
            Map<String, Long> fg = new HashMap<>();
            Map<String, Long> lastOut = new HashMap<>();
            while (evs.hasNextEvent()) {
                evs.getNextEvent(e);
                String p = e.getPackageName();
                int type = e.getEventType();
                long ts = e.getTimeStamp();
                if (type == UsageEvents.Event.ACTIVITY_RESUMED) {
                    if (!fg.containsKey(p)) {
                        fg.put(p, ts);
                        Long lo = lastOut.get(p);
                        if (lo == null || ts - lo > 60_000) {
                            Integer o = opens.get(p);
                            opens.put(p, o == null ? 1 : o + 1);
                        }
                    }
                } else if (type == UsageEvents.Event.ACTIVITY_PAUSED || type == UsageEvents.Event.ACTIVITY_STOPPED) {
                    Long s0 = fg.remove(p);
                    if (s0 != null) {
                        Long t0 = time.get(p);
                        time.put(p, (t0 == null ? 0 : t0) + (ts - s0));
                        lastOut.put(p, ts);
                    }
                }
            }
            for (Map.Entry<String, Long> en : fg.entrySet()) {
                Long t0 = time.get(en.getKey());
                time.put(en.getKey(), (t0 == null ? 0 : t0) + (now - en.getValue()));
            }
        } catch (Exception ignored) {
        }
    }

    /** {datos móviles desde el día de corte, wifi hoy} en bytes; -1 si no se pudo. */
    /** Datos (móvil + wifi, bajada + subida) que gastó una app desde 'start'. -1 si no se puede medir. */
    static long appData(Context ctx, String pkg, long start) {
        try {
            int uid = ctx.getPackageManager().getApplicationInfo(pkg, 0).uid;
            NetworkStatsManager nsm = (NetworkStatsManager) ctx.getSystemService(Context.NETWORK_STATS_SERVICE);
            long now = System.currentTimeMillis(), total = 0;
            for (int type : new int[]{ConnectivityManager.TYPE_MOBILE, ConnectivityManager.TYPE_WIFI}) {
                NetworkStats ns = null;
                try {
                    ns = nsm.queryDetailsForUid(type, null, start, now, uid);
                    NetworkStats.Bucket b = new NetworkStats.Bucket();
                    while (ns.hasNextBucket()) {
                        ns.getNextBucket(b);
                        total += b.getRxBytes() + b.getTxBytes();
                    }
                } catch (Exception ignored) {
                } finally {
                    if (ns != null) ns.close();
                }
            }
            return total;
        } catch (Exception e) {
            return -1;
        }
    }

    static long startOfToday() {
        return startOfDay();
    }

    static long[] data(Context ctx, int cutDay) {
        long[] out = {-1, -1};
        try {
            NetworkStatsManager nsm = (NetworkStatsManager) ctx.getSystemService(Context.NETWORK_STATS_SERVICE);
            long now = System.currentTimeMillis();
            Calendar c = Calendar.getInstance();
            c.set(Calendar.HOUR_OF_DAY, 0);
            c.set(Calendar.MINUTE, 0);
            c.set(Calendar.SECOND, 0);
            c.set(Calendar.MILLISECOND, 0);
            int day = Math.max(1, Math.min(28, cutDay));
            if (c.get(Calendar.DAY_OF_MONTH) < day) c.add(Calendar.MONTH, -1);
            c.set(Calendar.DAY_OF_MONTH, day);
            try {
                NetworkStats.Bucket b = nsm.querySummaryForDevice(ConnectivityManager.TYPE_MOBILE, null, c.getTimeInMillis(), now);
                if (b != null) out[0] = b.getRxBytes() + b.getTxBytes();
            } catch (Exception ignored) {
            }
            try {
                NetworkStats.Bucket b = nsm.querySummaryForDevice(ConnectivityManager.TYPE_WIFI, null, startOfDay(), now);
                if (b != null) out[1] = b.getRxBytes() + b.getTxBytes();
            } catch (Exception ignored) {
            }
        } catch (Exception ignored) {
        }
        return out;
    }
}
