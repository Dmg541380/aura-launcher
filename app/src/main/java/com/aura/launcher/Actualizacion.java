package com.aura.launcher;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;
import android.widget.Toast;

import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;

/** Revisa una vez al día (o al pedirlo en Ajustes › Acerca de) si hay una versión nueva en GitHub. */
final class Actualizacion {
    private static final String FUENTE = "https://raw.githubusercontent.com/Dmg541380/aura-launcher/main/descargas/version.json";
    private static final String PAGINA = "https://github.com/Dmg541380/aura-launcher";
    private static final String PREFS = "actualizacion";
    private static final long CADA = 24L * 60 * 60 * 1000;
    private static volatile boolean corriendo;

    private Actualizacion() {
    }

    static void revisar(final Activity a, final boolean manual) {
        final Context app = a.getApplicationContext();
        final SharedPreferences sp = app.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        final long ahora = System.currentTimeMillis();
        if (corriendo) return;
        if (!manual && ahora - sp.getLong("ultima", 0) < CADA) return;
        corriendo = true;
        new Thread(() -> {
            final Handler main = new Handler(Looper.getMainLooper());
            try {
                JSONObject j = new JSONObject(bajar(FUENTE)).getJSONObject("android");
                sp.edit().putLong("ultima", ahora).apply();
                final int code = j.getInt("versionCode");
                final String nombre = j.optString("versionName", "");
                final String notas = j.optString("notas", "");
                String url = j.optString("url", "");
                final String destino = seguro(url) ? url : PAGINA;
                int mia = app.getPackageManager().getPackageInfo(app.getPackageName(), 0).versionCode;
                final boolean hay = code > mia && (manual || code != sp.getInt("saltar", 0));
                main.post(() -> {
                    if (a.isFinishing() || a.isDestroyed()) return;
                    if (hay) mostrar(a, sp, code, nombre, notas, destino);
                    else if (manual) Toast.makeText(a, "Ya tienes la última versión", Toast.LENGTH_SHORT).show();
                });
            } catch (Throwable t) {
                if (manual) main.post(() -> {
                    if (!a.isFinishing()) Toast.makeText(a, "Sin conexión. Inténtalo más tarde", Toast.LENGTH_SHORT).show();
                });
            } finally {
                corriendo = false;
            }
        }, "actualizacion").start();
    }

    private static void mostrar(final Activity a, final SharedPreferences sp, final int code, String nombre, String notas, final String url) {
        new AlertDialog.Builder(a, Theme.dlg())
                .setTitle("Hay una versión nueva" + (nombre.isEmpty() ? "" : " (" + nombre + ")"))
                .setMessage(notas.isEmpty() ? "Descárgala para tener las últimas mejoras." : notas)
                .setPositiveButton("Descargar", (d, w) -> {
                    try {
                        a.startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url)));
                    } catch (Throwable ignored) {
                    }
                })
                .setNegativeButton("Ahora no", (d, w) -> sp.edit().putInt("saltar", code).apply())
                .show();
    }

    /** Solo se abren enlaces del propio proyecto. */
    private static boolean seguro(String u) {
        return u.startsWith("https://github.com/Dmg541380/") || u.startsWith("https://dmg541380.github.io/");
    }

    private static String bajar(String u) throws Exception {
        HttpURLConnection c = (HttpURLConnection) new URL(u).openConnection();
        c.setConnectTimeout(8000);
        c.setReadTimeout(8000);
        c.setUseCaches(false);
        try (InputStream in = c.getInputStream()) {
            ByteArrayOutputStream o = new ByteArrayOutputStream();
            byte[] b = new byte[4096];
            int n;
            while ((n = in.read(b)) > 0 && o.size() < 65536) o.write(b, 0, n);
            return o.toString("UTF-8");
        } finally {
            c.disconnect();
        }
    }
}
