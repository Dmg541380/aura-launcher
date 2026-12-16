package com.aura.launcher;

import android.content.Context;
import android.graphics.Typeface;

import java.util.HashMap;

/** Tipografías incluidas en assets/fonts (todas con licencia libre OFL/Apache). */
final class Fx {
    private static Context app;
    private static final HashMap<String, Typeface> cache = new HashMap<>();

    private Fx() {
    }

    static void init(Context c) {
        if (app == null && c != null) app = c.getApplicationContext();
    }

    /** Ej.: f("montserrat_800"). Si falta el archivo, usa la letra del sistema. */
    static synchronized Typeface f(String name) {
        Typeface t = cache.get(name);
        if (t != null) return t;
        try {
            t = Typeface.createFromAsset(app.getAssets(), "fonts/" + name + ".ttf");
        } catch (Throwable e) {
            t = Typeface.DEFAULT;
        }
        cache.put(name, t);
        return t;
    }
}
