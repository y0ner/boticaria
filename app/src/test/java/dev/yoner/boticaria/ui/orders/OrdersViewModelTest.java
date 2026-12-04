package dev.yoner.boticaria.ui.orders;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import android.app.Application;
import android.content.Context;
import android.os.Looper;

import androidx.arch.core.executor.testing.InstantTaskExecutorRule;
import androidx.lifecycle.Observer;
import androidx.test.core.app.ApplicationProvider;

import org.junit.After;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.Shadows;

import java.util.Collections;
import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.atomic.AtomicReference;

import dev.yoner.boticaria.R;
import dev.yoner.boticaria.data.cart.CartStore;
import dev.yoner.boticaria.data.local.BoticariaDatabase;
import dev.yoner.boticaria.data.local.SeedData;
import dev.yoner.boticaria.data.model.DeliveryDriver;
import dev.yoner.boticaria.data.model.Order;
import dev.yoner.boticaria.data.model.OrderItem;
import dev.yoner.boticaria.data.model.Prescription;
import dev.yoner.boticaria.data.model.Product;
import dev.yoner.boticaria.data.model.User;
import dev.yoner.boticaria.data.repository.BoticariaRepository;
import dev.yoner.boticaria.data.repository.Callback;
import dev.yoner.boticaria.data.repository.OrderRequest;
import dev.yoner.boticaria.data.security.PasswordHasher;
import dev.yoner.boticaria.data.session.SessionStore;
import dev.yoner.boticaria.domain.CartLine;
import dev.yoner.boticaria.domain.OrderStage;
import dev.yoner.boticaria.testutil.LiveDataTestUtil;

/** Pruebas unitarias de {@link OrdersViewModel} con Room en memoria y reloj controlado. */
@RunWith(RobolectricTestRunner.class)
public class OrdersViewModelTest {

    private static final long NOW = 1_700_000_000_000L;
    private static final long MINUTE_MS = 60_000L;

    @Rule
    public final InstantTaskExecutorRule instantRule = new InstantTaskExecutorRule();

    private Application app;
    private BoticariaDatabase db;
    private BoticariaRepository repository;
    private CartStore cart;
    private AtomicLong clock;
    private OrdersViewModel viewModel;

    @Before
    public void setUp() {
        app = ApplicationProvider.getApplicationContext();
        app.getSharedPreferences("session", Context.MODE_PRIVATE).edit().clear().commit();
        db = BoticariaDatabase.inMemory(app);
        PasswordHasher hasher = new PasswordHasher(1000);
        SeedData.populate(db, hasher, NOW);

        clock = new AtomicLong(NOW);
        SessionStore session = new SessionStore(app);
        repository = new BoticariaRepository(
                db, session, hasher, Runnable::run, Runnable::run, clock::get);
        cart = new CartStore();

        ResultCapture<User> login = new ResultCapture<>();
        repository.loginDemo(login);
        assertTrue(login.succeeded);

        viewModel = new OrdersViewModel(app, repository, cart, clock::get);
    }

    @After
    public void tearDown() {
        if (viewModel != null) {
            viewModel.stopTicking();
        }
        db.close();
    }

    @Test
    public void conSemillaNoHayPedidoActivoYHistorialOrdenadoEntregado() {
        OrdersViewModel.ActiveOrder active = LiveDataTestUtil.getOrAwaitValue(viewModel.activeOrder());
        assertNull(active);

        List<OrdersViewModel.HistoryOrder> history =
                LiveDataTestUtil.getOrAwaitValue(viewModel.history());
        assertEquals(3, history.size());
        assertEquals(1038L, history.get(0).order().getId());
        assertEquals(1031L, history.get(1).order().getId());
        assertEquals(1027L, history.get(2).order().getId());
        for (OrdersViewModel.HistoryOrder item : history) {
            assertEquals(OrderStage.DELIVERED, item.stage());
        }
    }

    @Test
    public void pedidoNuevoAvanzaEnEtapasYAlEntregarsePasaAlHistorial() {
        Order created = placeSampleOrder(2L);
        assertEquals(1039L, created.getId());

        OrdersViewModel.ActiveOrder atStart =
                LiveDataTestUtil.getOrAwaitValue(viewModel.activeOrder());
        assertNotNull(atStart);
        assertEquals(1039L, atStart.order().getId());
        assertEquals(OrderStage.RECEIVED, atStart.stage());
        assertEquals(15, atStart.minutesRemaining());
        assertEquals(2L, atStart.driver().getId());
        assertEquals("Valentina R.", atStart.driver().getName());

        clock.set(NOW + 6L * MINUTE_MS);
        viewModel.refreshNow();

        OrdersViewModel.ActiveOrder atSixMin =
                LiveDataTestUtil.getOrAwaitValue(viewModel.activeOrder());
        assertNotNull(atSixMin);
        assertEquals(1039L, atSixMin.order().getId());
        assertEquals(OrderStage.ON_THE_WAY, atSixMin.stage());
        assertEquals(9, atSixMin.minutesRemaining());

        clock.set(NOW + 16L * MINUTE_MS);
        viewModel.refreshNow();

        OrdersViewModel.ActiveOrder atSixteenMin =
                LiveDataTestUtil.getOrAwaitValue(viewModel.activeOrder());
        assertNull(atSixteenMin);

        List<OrdersViewModel.HistoryOrder> history =
                LiveDataTestUtil.getOrAwaitValue(viewModel.history());
        assertEquals(4, history.size());
        assertEquals(1039L, history.get(0).order().getId());
        assertEquals(OrderStage.DELIVERED, history.get(0).stage());
        assertEquals(1038L, history.get(1).order().getId());
        assertEquals(1031L, history.get(2).order().getId());
        assertEquals(1027L, history.get(3).order().getId());
    }

    @Test
    public void detalleExponeLineasRecetaYDomiciliario() {
        List<OrderItem> items1038 = LiveDataTestUtil.getOrAwaitValue(viewModel.orderItems(1038L));
        assertEquals(2, items1038.size());
        assertEquals(2L, items1038.get(0).getProductId());
        assertEquals(5L, items1038.get(1).getProductId());

        Prescription rx1038 = LiveDataTestUtil.getOrAwaitValue(viewModel.prescriptionForOrder(1038L));
        assertNotNull(rx1038);
        assertEquals("Medicina general", rx1038.getTitle());

        Prescription rx1031 = LiveDataTestUtil.getOrAwaitValue(viewModel.prescriptionForOrder(1031L));
        assertNull(rx1031);

        DeliveryDriver driver = LiveDataTestUtil.getOrAwaitValue(viewModel.driver(3L));
        assertNotNull(driver);
        assertEquals("Camilo T.", driver.getName());
    }

    @Test
    public void startTickingActualizaEtapaYStopTickingDetieneTemporizador() {
        placeSampleOrder(1L);

        AtomicReference<OrdersViewModel.ActiveOrder> latest = new AtomicReference<>();
        Observer<OrdersViewModel.ActiveOrder> observer = latest::set;
        viewModel.activeOrder().observeForever(observer);
        try {
            assertNotNull(latest.get());
            assertEquals(OrderStage.RECEIVED, latest.get().stage());

            viewModel.startTicking();
            clock.set(NOW + 2L * MINUTE_MS);
            Shadows.shadowOf(Looper.getMainLooper()).idleFor(2L * MINUTE_MS, TimeUnit.MILLISECONDS);
            assertNotNull(latest.get());
            assertEquals(OrderStage.PREPARED, latest.get().stage());

            viewModel.stopTicking();
            clock.set(NOW + 16L * MINUTE_MS);
            Shadows.shadowOf(Looper.getMainLooper()).idleFor(14L * MINUTE_MS, TimeUnit.MILLISECONDS);
            assertNotNull(latest.get());
            assertEquals(OrderStage.PREPARED, latest.get().stage());
        } finally {
            viewModel.activeOrder().removeObserver(observer);
        }
    }

    @Test
    public void stageLabelsMapeaTodasLasEtapas() {
        assertEquals(R.string.order_stage_received, StageLabels.labelRes(OrderStage.RECEIVED));
        assertEquals(R.string.order_stage_prepared, StageLabels.labelRes(OrderStage.PREPARED));
        assertEquals(R.string.order_stage_on_the_way, StageLabels.labelRes(OrderStage.ON_THE_WAY));
        assertEquals(R.string.order_stage_delivered, StageLabels.labelRes(OrderStage.DELIVERED));
    }

    private Order placeSampleOrder(long driverId) {
        Product acetaminophen = db.productDao().findById(1L);
        assertNotNull(acetaminophen);
        CartLine line = new CartLine(
                acetaminophen.getId(),
                acetaminophen.getName(),
                acetaminophen.getImageName(),
                acetaminophen.getPrice(),
                1,
                acetaminophen.isRequiresPrescription()
        );
        OrderRequest request = new OrderRequest(
                Collections.singletonList(line),
                driverId,
                Order.PAYMENT_CASH,
                null,
                "Cra. 15 # 22-40, apto 302",
                null
        );
        ResultCapture<Order> capture = new ResultCapture<>();
        repository.placeOrder(request, capture);
        assertTrue(capture.succeeded);
        return capture.value;
    }

    private static final class ResultCapture<T> implements Callback<T> {
        boolean succeeded;
        T value;

        @Override
        public void onSuccess(T value) {
            this.succeeded = true;
            this.value = value;
        }

        @Override
        public void onError(int message) {
            this.succeeded = false;
        }
    }
}
