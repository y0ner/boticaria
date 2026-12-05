package dev.yoner.boticaria.data.prefs;

import android.content.Context;
import android.content.SharedPreferences;

import androidx.appcompat.app.AppCompatDelegate;

/** Gestiona la preferencia del tema de la aplicación (automático, claro u oscuro). */
public final class ThemePrefs {

    public static final int MODE_SYSTEM = 0;
    public static final int MODE_LIGHT = 1;
    public static final int MODE_DARK = 2;

    private static final String PREFS_NAME = "settings";
    private static final String KEY_THEME_MODE = "theme_mode";

    private final SharedPreferences prefs;

    /** Crea el gestor de preferencias de tema respaldado por {@code SharedPreferences("settings")}. */
    public ThemePrefs(Context context) {
        if (context == null) {
            throw new IllegalArgumentException("Context requerido");
        }
        Context appContext = context.getApplicationContext();
        this.prefs = (appContext != null ? appContext : context)
                .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
    }

    /** Devuelve el modo guardado o {@link #MODE_SYSTEM} por defecto. */
    public int mode() {
        return normalizeMode(prefs.getInt(KEY_THEME_MODE, MODE_SYSTEM));
    }

    /** Guarda el modo de tema y lo aplica con {@link AppCompatDelegate#setDefaultNightMode(int)}. */
    public void setMode(int mode) {
        int normalized = normalizeMode(mode);
        prefs.edit().putInt(KEY_THEME_MODE, normalized).apply();
        applyNightMode(normalized);
    }

    /** Aplica el modo guardado; se invoca al iniciar {@code BoticariaApp}. */
    public void apply() {
        applyNightMode(mode());
    }

    private static int normalizeMode(int mode) {
        if (mode == MODE_LIGHT || mode == MODE_DARK) {
            return mode;
        }
        return MODE_SYSTEM;
    }

    private static void applyNightMode(int mode) {
        switch (mode) {
            case MODE_LIGHT:
                AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO);
                break;
            case MODE_DARK:
                AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_YES);
                break;
            default:
                AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM);
                break;
        }
    }
}
