package dev.yoner.boticaria.ui.profile;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import android.app.Application;
import android.content.Context;

import androidx.appcompat.app.AppCompatDelegate;
import androidx.arch.core.executor.testing.InstantTaskExecutorRule;
import androidx.test.core.app.ApplicationProvider;

import dev.yoner.boticaria.R;
import dev.yoner.boticaria.data.cart.CartStore;
import dev.yoner.boticaria.data.local.BoticariaDatabase;
import dev.yoner.boticaria.data.local.SeedData;
import dev.yoner.boticaria.data.model.Product;
import dev.yoner.boticaria.data.model.User;
import dev.yoner.boticaria.data.prefs.ThemePrefs;
import dev.yoner.boticaria.data.repository.BoticariaRepository;
import dev.yoner.boticaria.data.repository.Callback;
import dev.yoner.boticaria.data.security.PasswordHasher;
import dev.yoner.boticaria.data.session.SessionStore;
import dev.yoner.boticaria.testutil.LiveDataTestUtil;
import dev.yoner.boticaria.ui.common.Event;

import org.junit.After;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;

/** Pruebas unitarias de {@link ProfileViewModel}. */
@RunWith(RobolectricTestRunner.class)
public class ProfileViewModelTest {

    private static final long NOW = 1_700_000_000_000L;

    @Rule
    public final InstantTaskExecutorRule instantRule = new InstantTaskExecutorRule();

    private Application app;
    private BoticariaDatabase db;
    private BoticariaRepository repository;
    private CartStore cart;
    private ThemePrefs themePrefs;
    private ProfileViewModel viewModel;

    @Before
    public void setUp() {
        app = ApplicationProvider.getApplicationContext();
        app.getSharedPreferences("session", Context.MODE_PRIVATE).edit().clear().commit();
        app.getSharedPreferences("settings", Context.MODE_PRIVATE).edit().clear().commit();
        AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM);

        db = BoticariaDatabase.inMemory(app);
        PasswordHasher hasher = new PasswordHasher(1000);
        SeedData.populate(db, hasher, NOW);
        SessionStore session = new SessionStore(app);
        repository = new BoticariaRepository(db, session, hasher, Runnable::run, Runnable::run, () -> NOW);
        cart = new CartStore();
        themePrefs = new ThemePrefs(app);

        repository.loginDemo(new NoOpCallback<>());
        viewModel = new ProfileViewModel(app, repository, cart, themePrefs);
    }

    @After
    public void tearDown() {
        viewModel.onCleared();
        AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM);
        db.close();
    }

    @Test
    public void cargaAAnaYDatosInicialesDelBorrador() {
        User user = LiveDataTestUtil.getOrAwaitValue(viewModel.currentUser());
        assertNotNull(user);
        assertEquals("Ana Gómez", user.getName());
        assertEquals(SeedData.DEMO_EMAIL, user.getEmail());
        assertEquals("Ana Gómez", LiveDataTestUtil.getOrAwaitValue(viewModel.name()));
        assertEquals("300 000 0000", LiveDataTestUtil.getOrAwaitValue(viewModel.phone()));
        assertEquals("Cra. 15 # 22-40, apto 302", LiveDataTestUtil.getOrAwaitValue(viewModel.address()));
        assertFalse(Boolean.TRUE.equals(LiveDataTestUtil.getOrAwaitValue(viewModel.hasChanges())));
        assertFalse(Boolean.TRUE.equals(LiveDataTestUtil.getOrAwaitValue(viewModel.canSave())));
        assertEquals(Integer.valueOf(ThemePrefs.MODE_SYSTEM), LiveDataTestUtil.getOrAwaitValue(viewModel.themeMode()));
    }

    @Test
    public void sinCambiosNoSePuedeGuardar() {
        assertFalse(Boolean.TRUE.equals(LiveDataTestUtil.getOrAwaitValue(viewModel.canSave())));
        viewModel.save();

        assertFalse(Boolean.TRUE.equals(LiveDataTestUtil.getOrAwaitValue(viewModel.saving())));
        assertNull(viewModel.messageEvent().getValue());

        viewModel.setPhone("311 555 0101");
        assertTrue(Boolean.TRUE.equals(LiveDataTestUtil.getOrAwaitValue(viewModel.hasChanges())));
        assertTrue(Boolean.TRUE.equals(LiveDataTestUtil.getOrAwaitValue(viewModel.canSave())));

        viewModel.setPhone("300 000 0000");
        assertFalse(Boolean.TRUE.equals(LiveDataTestUtil.getOrAwaitValue(viewModel.hasChanges())));
        assertFalse(Boolean.TRUE.equals(LiveDataTestUtil.getOrAwaitValue(viewModel.canSave())));
    }

    @Test
    public void conNombreVacioMarcaErrorRequiredFieldsYDesactivaGuardar() {
        viewModel.setName("   ");

        assertEquals(
                Integer.valueOf(R.string.error_required_fields),
                LiveDataTestUtil.getOrAwaitValue(viewModel.nameError())
        );
        assertNull(LiveDataTestUtil.getOrAwaitValue(viewModel.phoneError()));
        assertNull(LiveDataTestUtil.getOrAwaitValue(viewModel.addressError()));
        assertFalse(Boolean.TRUE.equals(LiveDataTestUtil.getOrAwaitValue(viewModel.canSave())));

        viewModel.save();
        assertNull(viewModel.messageEvent().getValue());
        User persisted = db.userDao().findById(1L);
        assertNotNull(persisted);
        assertEquals("Ana Gómez", persisted.getName());
    }

    @Test
    public void guardarNuevoTelefonoLoDejaEnLaBaseYConservaCorreo() {
        viewModel.setPhone("311 555 0199");
        assertTrue(Boolean.TRUE.equals(LiveDataTestUtil.getOrAwaitValue(viewModel.canSave())));

        viewModel.save();

        User persisted = db.userDao().findById(1L);
        assertNotNull(persisted);
        assertEquals("311 555 0199", persisted.getPhone());
        assertEquals(SeedData.DEMO_EMAIL, persisted.getEmail());

        User current = LiveDataTestUtil.getOrAwaitValue(viewModel.currentUser());
        assertNotNull(current);
        assertEquals("311 555 0199", current.getPhone());
        assertEquals(SeedData.DEMO_EMAIL, current.getEmail());

        Event<Integer> message = LiveDataTestUtil.getOrAwaitValue(viewModel.messageEvent());
        assertNotNull(message);
        assertEquals(Integer.valueOf(R.string.profile_saved), message.consume());
        assertFalse(Boolean.TRUE.equals(LiveDataTestUtil.getOrAwaitValue(viewModel.hasChanges())));
        assertFalse(Boolean.TRUE.equals(LiveDataTestUtil.getOrAwaitValue(viewModel.canSave())));
    }

    @Test
    public void setThemeModeDarkLoGuardaYAplica() {
        viewModel.setThemeMode(ThemePrefs.MODE_DARK);

        assertEquals(Integer.valueOf(ThemePrefs.MODE_DARK), LiveDataTestUtil.getOrAwaitValue(viewModel.themeMode()));
        assertEquals(ThemePrefs.MODE_DARK, themePrefs.mode());
        assertEquals(ThemePrefs.MODE_DARK, new ThemePrefs(app).mode());
        assertEquals(AppCompatDelegate.MODE_NIGHT_YES, AppCompatDelegate.getDefaultNightMode());
    }

    @Test
    public void cerrarSesionDejaHasSessionEnFalseYCarritoVacio() {
        Product product = db.productDao().findById(1L);
        assertNotNull(product);
        cart.add(product, 2);
        assertTrue(repository.hasSession());
        assertFalse(cart.snapshot().isEmpty());

        viewModel.logout();

        assertFalse(repository.hasSession());
        assertTrue(cart.snapshot().isEmpty());
        assertEquals(Integer.valueOf(0), LiveDataTestUtil.getOrAwaitValue(cart.unitCount()));
        Event<Boolean> loggedOut = LiveDataTestUtil.getOrAwaitValue(viewModel.loggedOutEvent());
        assertNotNull(loggedOut);
        assertEquals(Boolean.TRUE, loggedOut.consume());
    }

    @Test
    public void constructorComunDeTresArgumentosInicializaSinErrores() {
        ProfileViewModel commonVm = new ProfileViewModel(app, repository, cart);
        try {
            User user = LiveDataTestUtil.getOrAwaitValue(commonVm.currentUser());
            assertNotNull(user);
            assertEquals("Ana Gómez", user.getName());
        } finally {
            commonVm.onCleared();
        }
    }

    @Test
    public void telefonoODireccionVaciosMarcanErrorEnSuCampo() {
        viewModel.setPhone("");
        assertEquals(
                Integer.valueOf(R.string.error_required_fields),
                LiveDataTestUtil.getOrAwaitValue(viewModel.phoneError())
        );
        assertNull(LiveDataTestUtil.getOrAwaitValue(viewModel.addressError()));
        assertFalse(Boolean.TRUE.equals(LiveDataTestUtil.getOrAwaitValue(viewModel.canSave())));

        viewModel.setPhone("300 111 2233");
        assertNull(LiveDataTestUtil.getOrAwaitValue(viewModel.phoneError()));

        viewModel.setAddress("  ");
        assertEquals(
                Integer.valueOf(R.string.error_required_fields),
                LiveDataTestUtil.getOrAwaitValue(viewModel.addressError())
        );
        assertFalse(Boolean.TRUE.equals(LiveDataTestUtil.getOrAwaitValue(viewModel.canSave())));
    }

    @Test
    public void guardarNombreYDireccionActualizaBaseYRecortaEspacios() {
        viewModel.setName("  Ana María Gómez  ");
        viewModel.setAddress("  Calle 45 # 10-20, piso 2  ");
        assertTrue(Boolean.TRUE.equals(LiveDataTestUtil.getOrAwaitValue(viewModel.canSave())));

        viewModel.save();

        User persisted = db.userDao().findById(1L);
        assertNotNull(persisted);
        assertEquals("Ana María Gómez", persisted.getName());
        assertEquals("Calle 45 # 10-20, piso 2", persisted.getAddress());
        assertEquals(SeedData.DEMO_EMAIL, persisted.getEmail());

        assertEquals("Ana María Gómez", LiveDataTestUtil.getOrAwaitValue(viewModel.name()));
        assertEquals("Calle 45 # 10-20, piso 2", LiveDataTestUtil.getOrAwaitValue(viewModel.address()));
        assertFalse(Boolean.TRUE.equals(LiveDataTestUtil.getOrAwaitValue(viewModel.hasChanges())));
    }

    @Test
    public void setThemeModeLightYSystemActualizanValorYPreferencias() {
        viewModel.setThemeMode(ThemePrefs.MODE_LIGHT);
        assertEquals(Integer.valueOf(ThemePrefs.MODE_LIGHT), LiveDataTestUtil.getOrAwaitValue(viewModel.themeMode()));
        assertEquals(ThemePrefs.MODE_LIGHT, themePrefs.mode());
        assertEquals(AppCompatDelegate.MODE_NIGHT_NO, AppCompatDelegate.getDefaultNightMode());

        viewModel.setThemeMode(ThemePrefs.MODE_SYSTEM);
        assertEquals(Integer.valueOf(ThemePrefs.MODE_SYSTEM), LiveDataTestUtil.getOrAwaitValue(viewModel.themeMode()));
        assertEquals(ThemePrefs.MODE_SYSTEM, themePrefs.mode());
        assertEquals(AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM, AppCompatDelegate.getDefaultNightMode());
    }

    @Test
    public void guardarSinSesionEmiteErrorNoSession() {
        viewModel.logout();
        assertNull(LiveDataTestUtil.getOrAwaitValue(viewModel.currentUser()));

        viewModel.save();
        Event<Integer> message = LiveDataTestUtil.getOrAwaitValue(viewModel.messageEvent());
        assertNotNull(message);
        assertEquals(Integer.valueOf(R.string.error_no_session), message.consume());
    }

    private static final class NoOpCallback<T> implements Callback<T> {
        @Override
        public void onSuccess(T value) {
        }

        @Override
        public void onError(int message) {
        }
    }
}
