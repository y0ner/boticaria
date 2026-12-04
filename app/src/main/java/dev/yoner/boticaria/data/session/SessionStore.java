package dev.yoner.boticaria.data.session;

import android.content.Context;
import android.content.SharedPreferences;

/** Almacena de forma persistente el identificador del usuario con sesión activa. */
public final class SessionStore {

    private static final String PREFS_NAME = "session";
    private static final String KEY_USER_ID = "user_id";
    private static final long NO_SESSION = -1L;

    private final SharedPreferences prefs;

    /** Crea el almacén de sesión respaldado por {@code SharedPreferences("session")}. */
    public SessionStore(Context context) {
        if (context == null) {
            throw new IllegalArgumentException("Context requerido");
        }
        Context appContext = context.getApplicationContext();
        this.prefs = (appContext != null ? appContext : context)
                .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
    }

    /** Devuelve el id del usuario en sesión o {@code -1} si no hay sesión activa. */
    public long userId() {
        return prefs.getLong(KEY_USER_ID, NO_SESSION);
    }

    /** Guarda el id del usuario con sesión activa. */
    public void save(long userId) {
        prefs.edit().putLong(KEY_USER_ID, userId).apply();
    }

    /** Limpia la sesión actual. */
    public void clear() {
        prefs.edit().remove(KEY_USER_ID).apply();
    }
}
