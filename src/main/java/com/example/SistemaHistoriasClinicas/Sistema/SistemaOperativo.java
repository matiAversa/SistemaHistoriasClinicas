package com.example.SistemaHistoriasClinicas.Sistema;

import java.util.Locale;

public enum SistemaOperativo {
    WINDOWS, MAC, LINUX;

    public static SistemaOperativo actual() {
        String nombre = System.getProperty("os.name", "").toLowerCase(Locale.ROOT);
        if (nombre.contains("win")) {
            return WINDOWS;
        }
        if (nombre.contains("mac") || nombre.contains("darwin")) {
            return MAC;
        }
        return LINUX;
    }
}
