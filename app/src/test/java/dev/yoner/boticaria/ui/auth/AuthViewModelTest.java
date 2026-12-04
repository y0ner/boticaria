package dev.yoner.boticaria.ui.auth;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import android.app.Application;
import android.content.Context;

import androidx.arch.core.executor.testing.InstantTaskExecutorRule;
import androidx.test.core.app.ApplicationProvider;

import dev.yoner.boticaria.R;
import dev.yoner.boticaria.data.cart.CartStore;
import dev.yoner.boticaria.data.local.BoticariaDatabase;
import dev.yoner.boticaria.data.local.SeedData;
import dev.yoner.boticaria.data.repository.BoticariaRepository;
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

import java.util.ArrayDeque;
import java.util.Queue;

/** Pruebas unitarias de {@link AuthViewModel} sobre Room en memoria y repositorio local. */
@RunWith(RobolectricTestRunner.class)
public class AuthViewModelTest {

    private static final long NOW = 1_700_000_000_000L;

    @Rule
    public final InstantTaskExecutorRule instantRule = new InstantTaskExecutorRule();

    private BoticariaDatabase db;
    private BoticariaRepository repository;
    private AuthViewModel viewModel;

    @Before
    public void setUp() {
        Application application = ApplicationProvider.getApplicationContext();
        application.getSharedPreferences("session", Context.MODE_PRIVATE).edit().clear().commit();
        db = BoticariaDatabase.inMemory(application);
        PasswordHasher hasher = new PasswordHasher(1000);
        SeedData.populate(db, hasher, NOW);
        SessionStore session = new SessionStore(application);
        repository = new BoticariaRepository(db, session, hasher, Runnable::run, Runnable::run, () -> NOW);
        viewModel = new AuthViewModel(application, repository, new CartStore());
    }

    @After
    public void tearDown() {
        db.close();
    }

    @Test
    public void cuentaDemoEmiteEntrar() {
        viewModel.loginDemo();

        Event<Boolean> event = LiveDataTestUtil.getOrAwaitValue(viewModel.enterEvent());
        assertNotNull(event);
        assertEquals(Boolean.TRUE, event.consume());
        assertFalse(LiveDataTestUtil.getOrAwaitValue(viewModel.loading()));
        assertTrue(repository.hasSession());
        assertNull(viewModel.messageEvent().getValue());
    }

    @Test
    public void claveErradaDejaErrorEnContrasenaYCargandoEnFalse() {
        viewModel.login(SeedData.DEMO_EMAIL, "claveIncorrecta");

        assertEquals(
                Integer.valueOf(R.string.error_invalid_credentials),
                LiveDataTestUtil.getOrAwaitValue(viewModel.passwordError())
        );
        assertEquals(Integer.valueOf(0), LiveDataTestUtil.getOrAwaitValue(viewModel.emailError()));
        assertFalse(LiveDataTestUtil.getOrAwaitValue(viewModel.loading()));
        assertNull(viewModel.enterEvent().getValue());
        assertFalse(repository.hasSession());
    }

    @Test
    public void registrarseConCorreoExistenteMarcaCorreo() {
        viewModel.setMode(AuthViewModel.Mode.REGISTER);
        viewModel.register("Ana Otra", SeedData.DEMO_EMAIL, "clave1234", "3001112233", "Calle 1 # 2-3");

        assertEquals(
                Integer.valueOf(R.string.error_email_taken),
                LiveDataTestUtil.getOrAwaitValue(viewModel.emailError())
        );
        assertFalse(LiveDataTestUtil.getOrAwaitValue(viewModel.loading()));
        assertNull(viewModel.enterEvent().getValue());
    }

    @Test
    public void claveDeSieteCaracteresMarcaContrasena() {
        viewModel.setMode(AuthViewModel.Mode.REGISTER);
        viewModel.register("Luis Pérez", "luis@correo.com", "1234567", "3001112233", "Calle 1 # 2-3");

        assertEquals(
                Integer.valueOf(R.string.error_weak_password),
                LiveDataTestUtil.getOrAwaitValue(viewModel.passwordError())
        );
        assertFalse(LiveDataTestUtil.getOrAwaitValue(viewModel.loading()));
        assertNull(viewModel.enterEvent().getValue());
    }

    @Test
    public void registroValidoEmiteEntrar() {
        viewModel.setMode(AuthViewModel.Mode.REGISTER);
        viewModel.register("Carlos Ruiz", "carlos@ejemplo.com", "secreto123", "3109998877", "Cra 7 # 12-30");

        Event<Boolean> event = LiveDataTestUtil.getOrAwaitValue(viewModel.enterEvent());
        assertNotNull(event);
        assertEquals(Boolean.TRUE, event.consume());
        assertFalse(LiveDataTestUtil.getOrAwaitValue(viewModel.loading()));
        assertTrue(repository.hasSession());
    }

    @Test
    public void modoSeConservaYAlCambiarloNoSePierdeElCorreo() {
        assertEquals(AuthViewModel.Mode.LOGIN, LiveDataTestUtil.getOrAwaitValue(viewModel.mode()));
        viewModel.onEmailChanged("carlos@ejemplo.com");

        viewModel.toggleMode();
        assertEquals(AuthViewModel.Mode.REGISTER, LiveDataTestUtil.getOrAwaitValue(viewModel.mode()));
        assertEquals("carlos@ejemplo.com", LiveDataTestUtil.getOrAwaitValue(viewModel.email()));

        viewModel.toggleMode();
        assertEquals(AuthViewModel.Mode.LOGIN, LiveDataTestUtil.getOrAwaitValue(viewModel.mode()));
        assertEquals("carlos@ejemplo.com", LiveDataTestUtil.getOrAwaitValue(viewModel.email()));
    }

    @Test
    public void camposVaciosMarcanElPrimerCampoVacio() {
        viewModel.login("", "");
        assertEquals(
                Integer.valueOf(R.string.error_required_fields),
                LiveDataTestUtil.getOrAwaitValue(viewModel.emailError())
        );
        assertEquals(Integer.valueOf(0), LiveDataTestUtil.getOrAwaitValue(viewModel.passwordError()));

        viewModel.login(SeedData.DEMO_EMAIL, "");
        assertEquals(Integer.valueOf(0), LiveDataTestUtil.getOrAwaitValue(viewModel.emailError()));
        assertEquals(
                Integer.valueOf(R.string.error_required_fields),
                LiveDataTestUtil.getOrAwaitValue(viewModel.passwordError())
        );

        viewModel.setMode(AuthViewModel.Mode.REGISTER);
        viewModel.register("   ", "luis@correo.com", "clave1234", "3001112233", "Calle 1");
        assertEquals(
                Integer.valueOf(R.string.error_required_fields),
                LiveDataTestUtil.getOrAwaitValue(viewModel.nameError())
        );
        viewModel.onNameChanged("Luis");
        assertEquals(Integer.valueOf(0), LiveDataTestUtil.getOrAwaitValue(viewModel.nameError()));

        viewModel.register("Luis", "   ", "clave1234", "3001112233", "Calle 1");
        assertEquals(
                Integer.valueOf(R.string.error_required_fields),
                LiveDataTestUtil.getOrAwaitValue(viewModel.emailError())
        );

        viewModel.register("Luis", "luis@correo.com", "clave1234", "   ", "Calle 1");
        assertEquals(
                Integer.valueOf(R.string.error_required_fields),
                LiveDataTestUtil.getOrAwaitValue(viewModel.phoneError())
        );
        viewModel.onPhoneChanged("3001112233");
        assertEquals(Integer.valueOf(0), LiveDataTestUtil.getOrAwaitValue(viewModel.phoneError()));

        viewModel.register("Luis", "luis@correo.com", "clave1234", "3001112233", "");
        assertEquals(
                Integer.valueOf(R.string.error_required_fields),
                LiveDataTestUtil.getOrAwaitValue(viewModel.addressError())
        );
        viewModel.onAddressChanged("Calle 1");
        assertEquals(Integer.valueOf(0), LiveDataTestUtil.getOrAwaitValue(viewModel.addressError()));

        viewModel.register("Luis", "luis@correo.com", "   ", "3001112233", "Calle 1");
        assertEquals(
                Integer.valueOf(R.string.error_required_fields),
                LiveDataTestUtil.getOrAwaitValue(viewModel.passwordError())
        );
        viewModel.onPasswordChanged("clave1234");
        assertEquals(Integer.valueOf(0), LiveDataTestUtil.getOrAwaitValue(viewModel.passwordError()));
    }

    @Test
    public void correoInvalidoMarcaCorreoYEscribirBorraError() {
        viewModel.setMode(AuthViewModel.Mode.REGISTER);
        viewModel.register("Luis", "correo-invalido", "clave1234", "3001112233", "Calle 1");

        assertEquals(
                Integer.valueOf(R.string.error_invalid_email),
                LiveDataTestUtil.getOrAwaitValue(viewModel.emailError())
        );

        // Si el valor no cambia (p. ej. restauración de estado), el error se conserva.
        viewModel.onEmailChanged("correo-invalido");
        assertEquals(
                Integer.valueOf(R.string.error_invalid_email),
                LiveDataTestUtil.getOrAwaitValue(viewModel.emailError())
        );

        // Al editar el texto del campo se borra su error.
        viewModel.onEmailChanged("luis@correo.com");
        assertEquals(Integer.valueOf(0), LiveDataTestUtil.getOrAwaitValue(viewModel.emailError()));
    }

    @Test
    public void cargandoBloqueaAccionesHastaCompletar() {
        Application application = ApplicationProvider.getApplicationContext();
        Queue<Runnable> pendingIo = new ArrayDeque<>();
        BoticariaRepository asyncRepo = new BoticariaRepository(
                db,
                new SessionStore(application),
                new PasswordHasher(1000),
                pendingIo::add,
                Runnable::run,
                () -> NOW
        );
        AuthViewModel asyncViewModel = new AuthViewModel(application, asyncRepo, new CartStore());

        asyncViewModel.loginDemo();
        assertTrue(LiveDataTestUtil.getOrAwaitValue(asyncViewModel.loading()));
        assertEquals(1, pendingIo.size());

        // Mientras está cargando, no encola acciones ni cambia el modo.
        asyncViewModel.login(SeedData.DEMO_EMAIL, SeedData.DEMO_PASSWORD);
        asyncViewModel.toggleMode();
        assertEquals(1, pendingIo.size());
        assertEquals(AuthViewModel.Mode.LOGIN, LiveDataTestUtil.getOrAwaitValue(asyncViewModel.mode()));

        pendingIo.remove().run();
        assertFalse(LiveDataTestUtil.getOrAwaitValue(asyncViewModel.loading()));
        Event<Boolean> event = LiveDataTestUtil.getOrAwaitValue(asyncViewModel.enterEvent());
        assertNotNull(event);
        assertEquals(Boolean.TRUE, event.consume());
    }

    @Test
    public void errorGenericoEmiteMensajeEnSnackbar() {
        db.close();
        viewModel.loginDemo();

        assertFalse(LiveDataTestUtil.getOrAwaitValue(viewModel.loading()));
        assertNull(viewModel.enterEvent().getValue());
        Event<Integer> message = LiveDataTestUtil.getOrAwaitValue(viewModel.messageEvent());
        assertNotNull(message);
        assertEquals(Integer.valueOf(R.string.error_generic), message.consume());
    }
}
