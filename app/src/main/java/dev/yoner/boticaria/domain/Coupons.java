package dev.yoner.boticaria.domain;

import java.util.Collections;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

/** Catálogo y validación de cupones promocionales locales. */
public final class Coupons {

    public static final String BOTICARIA10 = "BOTICARIA10";
    public static final String SALUD20 = "SALUD20";
    public static final String BIENVENIDA15 = "BIENVENIDA15";
    public static final String AHORRO5 = "AHORRO5";

    private static final Map<String, Integer> PERCENTS;

    static {
        Map<String, Integer> map = new HashMap<>();
        map.put(BOTICARIA10, 10);
        map.put(SALUD20, 20);
        map.put(BIENVENIDA15, 15);
        map.put(AHORRO5, 5);
        PERCENTS = Collections.unmodifiableMap(map);
    }

    private Coupons() {
    }

    /**
     * Devuelve el código en mayúsculas y sin espacios alrededor, o {@code null} si no
     * corresponde a un cupón existente ({@code null} y vacío incluidos).
     */
    public static String normalize(String code) {
        if (code == null) {
            return null;
        }
        String candidate = code.trim().toUpperCase(Locale.ROOT);
        return PERCENTS.containsKey(candidate) ? candidate : null;
    }

    /** Porcentaje entero entre 0 y 100; devuelve 0 si el código no existe. */
    public static int percentFor(String code) {
        String normalized = normalize(code);
        if (normalized == null) {
            return 0;
        }
        Integer percent = PERCENTS.get(normalized);
        return percent != null ? percent : 0;
    }

    /** Indica si el código corresponde a un cupón válido tras normalizarlo. */
    public static boolean isValid(String code) {
        return normalize(code) != null;
    }
}
