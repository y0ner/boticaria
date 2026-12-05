package dev.yoner.boticaria.ui.prescription;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import android.app.Application;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.net.Uri;

import androidx.arch.core.executor.testing.InstantTaskExecutorRule;
import androidx.test.core.app.ApplicationProvider;

import org.junit.After;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.GraphicsMode;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.AbstractExecutorService;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

import dev.yoner.boticaria.R;
import dev.yoner.boticaria.data.cart.CartStore;
import dev.yoner.boticaria.data.images.PrescriptionImages;
import dev.yoner.boticaria.data.local.BoticariaDatabase;
import dev.yoner.boticaria.data.local.SeedData;
import dev.yoner.boticaria.data.model.Order;
import dev.yoner.boticaria.data.model.User;
import dev.yoner.boticaria.data.repository.BoticariaRepository;
import dev.yoner.boticaria.data.repository.Callback;
import dev.yoner.boticaria.data.repository.OrderRequest;
import dev.yoner.boticaria.data.security.PasswordHasher;
import dev.yoner.boticaria.data.session.SessionStore;
import dev.yoner.boticaria.domain.CartLine;
import dev.yoner.boticaria.domain.PrescriptionState;
import dev.yoner.boticaria.testutil.LiveDataTestUtil;
import dev.yoner.boticaria.ui.common.Event;

/** Pruebas unitarias de {@link PrescriptionViewModel} sobre repositorio en memoria y reloj fijo. */
@RunWith(RobolectricTestRunner.class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class PrescriptionViewModelTest {

    private static final long NOW = 1_700_000_000_000L;

    @Rule
    public final InstantTaskExecutorRule instantRule = new InstantTaskExecutorRule();

    private Application application;
    private BoticariaDatabase db;
    private BoticariaRepository repository;
    private CartStore cart;
    private PrescriptionViewModel viewModel;
    private final List<File> tempFiles = new ArrayList<>();

    @Before
    public void setUp() {
        application = ApplicationProvider.getApplicationContext();
        application.getSharedPreferences("session", Context.MODE_PRIVATE).edit().clear().commit();
        db = BoticariaDatabase.inMemory(application);
        PasswordHasher hasher = new PasswordHasher(1000);
        SeedData.populate(db, hasher, NOW);
        SessionStore session = new SessionStore(application);
        repository = new BoticariaRepository(db, session, hasher, Runnable::run, Runnable::run, () -> NOW);
        cart = new CartStore();

        loginDemo();

        viewModel = new PrescriptionViewModel(
                application,
                repository,
                cart,
                () -> NOW,
                new PrescriptionImages(application),
                new DirectExecutorService(),
                false
        );
    }

    @After
    public void tearDown() {
        db.close();
        for (File file : tempFiles) {
            if (file.exists()) {
                file.delete();
            }
        }
    }

    @Test
    public void conSemillaControlDeTensionEstaDisponibleYMedicinaGeneralUsada() {
        List<PrescriptionItem> items = LiveDataTestUtil.getOrAwaitValue(viewModel.items());
        assertEquals(2, items.size());

        PrescriptionItem controlTension = findById(items, 2L);
        assertEquals("Control de tensión", controlTension.getPrescription().getTitle());
        assertEquals(PrescriptionState.AVAILABLE, controlTension.getState());
        assertNull(controlTension.getOrderId());

        PrescriptionItem medicinaGeneral = findById(items, 1L);
        assertEquals("Medicina general", medicinaGeneral.getPrescription().getTitle());
        assertEquals(PrescriptionState.USED, medicinaGeneral.getState());
        assertEquals(Long.valueOf(1038L), medicinaGeneral.getOrderId());
    }

    @Test
    public void pedidoNuevoConReceta2LaDejaAdjuntaAlPedido1039() {
        CartLine amoxicillin = new CartLine(
                2L,
                "Amoxicilina 500 mg",
                "img_prod_amoxicilina",
                12_900L,
                1,
                true
        );
        OrderRequest request = new OrderRequest(
                Collections.singletonList(amoxicillin),
                1L,
                Order.PAYMENT_CASH,
                null,
                "Cra. 15 # 22-40, apto 302",
                2L
        );

        AtomicReference<Order> createdOrder = new AtomicReference<>();
        repository.placeOrder(request, new Callback<Order>() {
            @Override
            public void onSuccess(Order value) {
                createdOrder.set(value);
            }

            @Override
            public void onError(int message) {
                throw new AssertionError("No se esperaba error al crear el pedido: " + message);
            }
        });
        assertNotNull(createdOrder.get());
        assertEquals(1039L, createdOrder.get().getId());

        List<PrescriptionItem> items = LiveDataTestUtil.getOrAwaitValue(viewModel.items());
        PrescriptionItem controlTension = findById(items, 2L);
        assertEquals(PrescriptionState.ATTACHED, controlTension.getState());
        assertEquals(Long.valueOf(1039L), controlTension.getOrderId());

        PrescriptionItem medicinaGeneral = findById(items, 1L);
        assertEquals(PrescriptionState.USED, medicinaGeneral.getState());
    }

    @Test
    public void borrarReceta1EmiteErrorPrescriptionInUse() {
        viewModel.deletePrescription(1L);

        Event<Integer> messageEvent = LiveDataTestUtil.getOrAwaitValue(viewModel.messages());
        assertNotNull(messageEvent);
        assertEquals(Integer.valueOf(R.string.error_prescription_in_use), messageEvent.consume());
    }

    @Test
    public void importarCancelarYGuardarFormulaConConsentimientoFuncionaCorrectamente() throws IOException {
        File source = writeTempJpeg("rx_upload.jpg", 800, 600);

        viewModel.importFromUri(Uri.fromFile(source));
        PrescriptionViewModel.PendingImport firstPending =
                LiveDataTestUtil.getOrAwaitValue(viewModel.pendingImport());
        assertNotNull(firstPending);
        File firstImportedFile = new File(firstPending.getImagePath());
        tempFiles.add(firstImportedFile);
        assertTrue(firstImportedFile.exists());
        assertFalse(viewModel.canSavePending());

        viewModel.cancelPendingImport();
        assertNull(LiveDataTestUtil.getOrAwaitValue(viewModel.pendingImport()));
        assertFalse(firstImportedFile.exists());

        viewModel.importFromUri(Uri.fromFile(source));
        PrescriptionViewModel.PendingImport secondPending =
                LiveDataTestUtil.getOrAwaitValue(viewModel.pendingImport());
        assertNotNull(secondPending);
        File secondImportedFile = new File(secondPending.getImagePath());
        tempFiles.add(secondImportedFile);

        viewModel.setDraftTitle("Dermatología");
        assertFalse(viewModel.canSavePending());

        viewModel.setDraftConsent(true);
        viewModel.setDraftNotes("Aplicar cada 12 horas");
        assertTrue(viewModel.canSavePending());

        viewModel.savePendingPrescription();
        assertNull(LiveDataTestUtil.getOrAwaitValue(viewModel.pendingImport()));
        Event<Integer> savedEvent = LiveDataTestUtil.getOrAwaitValue(viewModel.messages());
        assertEquals(Integer.valueOf(R.string.rx_saved), savedEvent.consume());

        List<PrescriptionItem> items = LiveDataTestUtil.getOrAwaitValue(viewModel.items());
        assertEquals(3, items.size());
        PrescriptionItem savedItem = items.get(0);
        assertEquals("Dermatología", savedItem.getPrescription().getTitle());
        assertEquals("Aplicar cada 12 horas", savedItem.getPrescription().getNotes());
        assertEquals(PrescriptionState.AVAILABLE, savedItem.getState());
        assertTrue(secondImportedFile.exists());

        viewModel.deletePrescription(savedItem.getId());
        Event<Integer> deletedEvent = LiveDataTestUtil.getOrAwaitValue(viewModel.messages());
        assertEquals(Integer.valueOf(R.string.rx_deleted), deletedEvent.consume());
        assertFalse(secondImportedFile.exists());
        assertEquals(2, LiveDataTestUtil.getOrAwaitValue(viewModel.items()).size());
    }

    @Test
    public void constructorDeTresArgumentosCargaRecetasExistentes() {
        PrescriptionViewModel standardVm = new PrescriptionViewModel(application, repository, cart);
        List<PrescriptionItem> items = LiveDataTestUtil.getOrAwaitValue(standardVm.items());
        assertEquals(2, items.size());
    }

    private void loginDemo() {
        AtomicReference<User> loggedIn = new AtomicReference<>();
        repository.loginDemo(new Callback<User>() {
            @Override
            public void onSuccess(User value) {
                loggedIn.set(value);
            }

            @Override
            public void onError(int message) {
                throw new AssertionError("No se pudo iniciar sesión demo: " + message);
            }
        });
        assertNotNull(loggedIn.get());
    }

    private static PrescriptionItem findById(List<PrescriptionItem> items, long id) {
        for (PrescriptionItem item : items) {
            if (item.getId() == id) {
                return item;
            }
        }
        throw new AssertionError("No se encontró la receta #" + id);
    }

    private File writeTempJpeg(String name, int width, int height) throws IOException {
        File file = new File(application.getCacheDir(), name);
        tempFiles.add(file);
        Bitmap bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888);
        bitmap.eraseColor(Color.WHITE);
        try (FileOutputStream out = new FileOutputStream(file)) {
            assertTrue(bitmap.compress(Bitmap.CompressFormat.JPEG, 85, out));
            out.flush();
        } finally {
            bitmap.recycle();
        }
        return file;
    }

    private static final class DirectExecutorService extends AbstractExecutorService {
        private boolean shutdown;

        @Override
        public void shutdown() {
            shutdown = true;
        }

        @Override
        public List<Runnable> shutdownNow() {
            shutdown = true;
            return Collections.emptyList();
        }

        @Override
        public boolean isShutdown() {
            return shutdown;
        }

        @Override
        public boolean isTerminated() {
            return shutdown;
        }

        @Override
        public boolean awaitTermination(long timeout, TimeUnit unit) {
            return true;
        }

        @Override
        public void execute(Runnable command) {
            command.run();
        }
    }
}
