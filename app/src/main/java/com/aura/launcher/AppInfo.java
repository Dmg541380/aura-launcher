package com.aura.launcher;

/** Datos livianos de una app. El ícono NO se guarda aquí: lo entrega IconCache (memoria limitada). */
class AppInfo {
    String label;
    String norm;
    String pkg;
    String cls;
    String section;
    String group = "Otras";
    int category = -1;
    int color = 0xFF5CF2B0;

    String key() {
        return pkg + "/" + cls;
    }
}
