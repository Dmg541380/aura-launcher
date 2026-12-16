package com.aura.launcher;

import android.content.Context;
import android.content.SharedPreferences;

/**
 * Las necesidades de Auri, estilo Tamagotchi. Se guardan en preferencias y se calculan
 * por tiempo transcurrido (no hay nada corriendo en segundo plano: cero batería extra).
 * Valores 0..100 (100 = perfecto).
 */
final class AuriCare {
    private AuriCare() {
    }

    static float food = 80, energy = 80, clean = 90, fun = 70;
    static int poops;
    static boolean sleeping;
    static boolean wantsIce;
    static long last, lastAte, lastIce;
    private static boolean loaded;
    private static final java.util.Random rnd = new java.util.Random();

    static void load(Context c) {
        if (loaded) return;
        SharedPreferences p = Hub.prefs(c);
        food = p.getFloat("au_food", 80);
        energy = p.getFloat("au_energy", 80);
        clean = p.getFloat("au_clean", 90);
        fun = p.getFloat("au_fun", 70);
        poops = p.getInt("au_poops", 0);
        sleeping = p.getBoolean("au_sleep", false);
        wantsIce = p.getBoolean("au_ice", false);
        last = p.getLong("au_last", System.currentTimeMillis());
        lastAte = p.getLong("au_ate", 0);
        lastIce = p.getLong("au_iceT", 0);
        loaded = true;
    }

    static void save(Context c) {
        Hub.prefs(c).edit()
                .putFloat("au_food", food).putFloat("au_energy", energy)
                .putFloat("au_clean", clean).putFloat("au_fun", fun)
                .putInt("au_poops", poops).putBoolean("au_sleep", sleeping)
                .putBoolean("au_ice", wantsIce).putLong("au_last", last)
                .putLong("au_ate", lastAte).putLong("au_iceT", lastIce).apply();
    }

    private static float clamp(float v) {
        return Math.max(0, Math.min(100, v));
    }

    /**
     * Avanza el tiempo. musicOn: escuchar música lo divierte.
     * @return true si cambió algo visible (popó nuevo, antojo, se despertó…)
     */
    static boolean tick(Context c, boolean musicOn) {
        load(c);
        long now = System.currentTimeMillis();
        float h = Math.min(48f, Math.max(0, (now - last) / 3_600_000f));
        last = now;
        if (h <= 0) return false;
        boolean changed = false;
        food = clamp(food - h * (sleeping ? 3f : 7f));
        clean = clamp(clean - h * (3f + poops * 4f));
        if (sleeping) {
            energy = clamp(energy + h * 14f);
            if (energy >= 99) {
                sleeping = false;
                changed = true;
            }
        } else {
            energy = clamp(energy - h * 5f);
            fun = clamp(fun - h * 6f + (musicOn ? h * 30f : 0));
        }
        // la comida sale por algún lado… entre 1 y 3 horas después de comer
        if (lastAte > 0 && poops < 3 && now - lastAte > 3_600_000L && rnd.nextFloat() < h * 0.6f) {
            poops++;
            lastAte = poops < 3 && rnd.nextBoolean() ? now : 0;
            changed = true;
        }
        if (!wantsIce && !sleeping && now - lastIce > 5 * 3_600_000L && rnd.nextFloat() < h * 0.25f) {
            wantsIce = true;
            changed = true;
        }
        save(c);
        return changed;
    }

    static boolean hungry() {
        return food < 30;
    }

    static boolean dirty() {
        return clean < 35 || poops > 0;
    }

    static boolean tired() {
        return energy < 20;
    }

    static boolean bored() {
        return fun < 25;
    }

    /** Felicidad general 0..100. */
    static int happiness() {
        return Math.round((food + energy + clean + fun) / 4f - poops * 6);
    }

    static void feed(Context c) {
        food = clamp(food + 35);
        fun = clamp(fun + 4);
        lastAte = System.currentTimeMillis();
        save(c);
    }

    static void iceCream(Context c) {
        food = clamp(food + 12);
        fun = clamp(fun + 25);
        wantsIce = false;
        lastIce = System.currentTimeMillis();
        lastAte = lastIce;
        save(c);
    }

    static void bath(Context c) {
        clean = 100;
        save(c);
    }

    static void cleanPoop(Context c) {
        if (poops > 0) poops--;
        clean = clamp(clean + 12);
        save(c);
    }

    static void sleep(Context c, boolean s) {
        sleeping = s;
        save(c);
    }

    static void play(Context c, float amount) {
        fun = clamp(fun + amount);
        energy = clamp(energy - amount * 0.15f);
        save(c);
    }
}
