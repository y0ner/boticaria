package dev.yoner.boticaria;

import android.app.Application;
import android.content.Context;

import androidx.core.content.ContextCompat;

import dev.yoner.boticaria.data.cart.CartStore;
import dev.yoner.boticaria.data.local.BoticariaDatabase;
import dev.yoner.boticaria.data.prefs.ThemePrefs;
import dev.yoner.boticaria.data.repository.BoticariaRepository;
import dev.yoner.boticaria.data.security.PasswordHasher;
import dev.yoner.boticaria.data.session.SessionStore;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** Punto de entrada de la app que crea y comparte de forma perezosa sus dependencias locales. */
public final class BoticariaApp extends Application {

    private volatile ThemePrefs themePrefs;
    private volatile CartStore cart;
    private volatile BoticariaRepository repository;
    private volatile ExecutorService ioExecutor;

    @Override
    public void onCreate() {
        super.onCreate();
        themePrefs().apply();
    }

    /** Devuelve la instancia de {@link BoticariaApp} asociada al contexto dado. */
    public static BoticariaApp from(Context context) {
        if (context == null) {
            throw new IllegalArgumentException("Context requerido");
        }
        return (BoticariaApp) context.getApplicationContext();
    }

    /** Devuelve la única instancia perezosa del repositorio local. */
    public BoticariaRepository repository() {
        if (repository == null) {
            synchronized (this) {
                if (repository == null) {
                    if (ioExecutor == null) {
                        ioExecutor = Executors.newSingleThreadExecutor();
                    }
                    repository = new BoticariaRepository(
                            BoticariaDatabase.getInstance(this),
                            new SessionStore(this),
                            new PasswordHasher(),
                            ioExecutor,
                            ContextCompat.getMainExecutor(this),
                            System::currentTimeMillis
                    );
                }
            }
        }
        return repository;
    }

    /** Devuelve el carrito compartido en memoria. */
    public CartStore cart() {
        if (cart == null) {
            synchronized (this) {
                if (cart == null) {
                    cart = new CartStore();
                }
            }
        }
        return cart;
    }

    /** Devuelve las preferencias de tema de la aplicación. */
    public ThemePrefs themePrefs() {
        if (themePrefs == null) {
            synchronized (this) {
                if (themePrefs == null) {
                    themePrefs = new ThemePrefs(this);
                }
            }
        }
        return themePrefs;
    }
}
