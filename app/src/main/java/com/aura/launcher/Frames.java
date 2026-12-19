package com.aura.launcher;

import android.view.View;

import java.lang.ref.WeakReference;
import java.util.WeakHashMap;

/**
 * Aura 5.6: un solo redibujo pendiente por vista.
 *
 * postInvalidateDelayed() de Android no junta los pedidos: cada vez que una vista se dibujaba por
 * otro motivo (un aviso, la batería, la música) quedaba una "cadena" más de redibujos que nunca se
 * apagaba. Con las horas la isla y Auri terminaban dibujándose a 60–120 cuadros por segundo en vez
 * de 5–15, y eso calentaba el teléfono. Aquí cada vista tiene un único pedido: si llega otro, el
 * anterior se cancela.
 */
final class Frames {
    private Frames() {
    }

    private static final WeakHashMap<View, Redraw> PENDING = new WeakHashMap<>();

    private static final class Redraw implements Runnable {
        final WeakReference<View> v;

        Redraw(View view) {
            v = new WeakReference<>(view);
        }

        @Override
        public void run() {
            View view = v.get();
            if (view != null) view.invalidate();
        }
    }

    /** Redibuja la vista dentro de {@code ms} milisegundos, sin acumular pedidos. */
    static void later(View v, long ms) {
        if (v == null) return;
        Redraw r = PENDING.get(v);
        if (r == null) {
            r = new Redraw(v);
            PENDING.put(v, r);
        }
        v.removeCallbacks(r);
        if (!v.isAttachedToWindow()) return; // fuera de pantalla no hace falta seguir
        v.postDelayed(r, Math.max(0, ms));
    }
}
