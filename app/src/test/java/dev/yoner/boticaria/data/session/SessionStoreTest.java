package dev.yoner.boticaria.data.session;

import static org.junit.Assert.assertEquals;

import android.content.Context;

import androidx.test.core.app.ApplicationProvider;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;

/** Pruebas unitarias de {@link SessionStore} sobre SharedPreferences en Robolectric. */
@RunWith(RobolectricTestRunner.class)
public class SessionStoreTest {

    private Context context;

    @Before
    public void setUp() {
        context = ApplicationProvider.getApplicationContext();
        context.getSharedPreferences("session", Context.MODE_PRIVATE).edit().clear().commit();
    }

    @Test
    public void sinSesionGuardadaDevuelveMenosUno() {
        SessionStore store = new SessionStore(context);
        assertEquals(-1L, store.userId());
    }

    @Test
    public void savePersisteIdEntreInstanciasYClearLoLimpia() {
        SessionStore store = new SessionStore(context);
        store.save(42L);

        assertEquals(42L, store.userId());
        assertEquals(42L, new SessionStore(context).userId());

        store.clear();
        assertEquals(-1L, store.userId());
        assertEquals(-1L, new SessionStore(context).userId());
    }
}
