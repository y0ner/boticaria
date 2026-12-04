package dev.yoner.boticaria.ui.cart;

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
import dev.yoner.boticaria.data.model.DeliveryDriver;
import dev.yoner.boticaria.data.model.Order;
import dev.yoner.boticaria.data.model.OrderItem;
import dev.yoner.boticaria.data.model.Prescription;
import dev.yoner.boticaria.data.model.Product;
import dev.yoner.boticaria.data.model.User;
import dev.yoner.boticaria.data.repository.BoticariaRepository;
import dev.yoner.boticaria.data.repository.Callback;
import dev.yoner.boticaria.data.security.PasswordHasher;
import dev.yoner.boticaria.data.session.SessionStore;
import dev.yoner.boticaria.domain.CartSummary;
import dev.yoner.boticaria.testutil.LiveDataTestUtil;
import dev.yoner.boticaria.ui.common.Event;

import org.junit.After;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;

import java.util.List;

/** Pruebas unitarias de {@link CartViewModel} con Room en memoria y dependencias locales. */
@RunWith(RobolectricTestRunner.class)
public class CartViewModelTest {

    private static final long NOW = 1_700_000_000_000L;

    @Rule
    public final InstantTaskExecutorRule instantRule = new InstantTaskExecutorRule();

    private BoticariaDatabase db;
    private BoticariaRepository repository;
    private CartStore cart;
    private CartViewModel viewModel;

    @Before
    public void setUp() {
        Application application = ApplicationProvider.getApplicationContext();
        application.getSharedPreferences("session", Context.MODE_PRIVATE).edit().clear().commit();
        db = BoticariaDatabase.inMemory(application);
        PasswordHasher hasher = new PasswordHasher(1000);
        SeedData.populate(db, hasher, NOW);
        SessionStore session = new SessionStore(application);
        repository = new BoticariaRepository(db, session, hasher, Runnable::run, Runnable::run, () -> NOW);
        loginDemoSync();
        cart = new CartStore();
        viewModel = new CartViewModel(application, repository, cart);
    }

    @After
    public void tearDown() {
        db.close();
    }

    @Test
    public void resumenCambiaAlAgregarLineasYConSalud20() {
        CartSummary initial = LiveDataTestUtil.getOrAwaitValue(viewModel.summary());
        assertTrue(initial.isEmpty());
        assertEquals(0, initial.units());
        assertEquals(0L, initial.total());

        Product acetaminophen = db.productDao().findById(1L);
        assertNotNull(acetaminophen);

        cart.add(acetaminophen, 1);
        CartSummary oneUnit = LiveDataTestUtil.getOrAwaitValue(viewModel.summary());
        assertEquals(1, oneUnit.units());
        assertEquals(3_200L, oneUnit.subtotal());
        assertEquals(5_000L, oneUnit.shipping());
        assertEquals(0L, oneUnit.discount());
        assertEquals(8_200L, oneUnit.total());

        viewModel.increment(1L);
        viewModel.increment(1L);
        CartSummary threeUnits = LiveDataTestUtil.getOrAwaitValue(viewModel.summary());
        assertEquals(3, threeUnits.units());
        assertEquals(9_600L, threeUnits.subtotal());
        assertEquals(0L, threeUnits.shipping());
        assertEquals(9_600L, threeUnits.total());

        viewModel.applyCoupon("  salud20 ");
        CartSummary withCoupon = LiveDataTestUtil.getOrAwaitValue(viewModel.summary());
        assertEquals("SALUD20", withCoupon.couponCode());
        assertEquals(20, withCoupon.discountPercent());
        assertEquals(1_920L, withCoupon.discount());
        assertEquals(0L, withCoupon.shipping());
        assertEquals(7_680L, withCoupon.total());
        assertNull(LiveDataTestUtil.getOrAwaitValue(viewModel.couponError()));

        viewModel.removeCoupon();
        viewModel.decrement(1L);
        CartSummary twoUnits = LiveDataTestUtil.getOrAwaitValue(viewModel.summary());
        assertNull(twoUnits.couponCode());
        assertEquals(2, twoUnits.units());
        assertEquals(0L, twoUnits.discount());
        assertEquals(5_000L, twoUnits.shipping());
        assertEquals(11_400L, twoUnits.total());
    }

    @Test
    public void cuponInvalidoDejaElErrorYNoDescuenta() {
        Product acetaminophen = db.productDao().findById(1L);
        assertNotNull(acetaminophen);
        cart.add(acetaminophen, 1);

        viewModel.applyCoupon("NOEXISTE");

        Integer errorRes = LiveDataTestUtil.getOrAwaitValue(viewModel.couponError());
        assertEquals(Integer.valueOf(R.string.cart_coupon_invalid), errorRes);

        CartSummary summary = LiveDataTestUtil.getOrAwaitValue(viewModel.summary());
        assertNull(summary.couponCode());
        assertEquals(0L, summary.discount());
        assertEquals(8_200L, summary.total());
    }

    @Test
    public void domiciliarioPorDefectoEsAndresP() {
        DeliveryDriver driver = LiveDataTestUtil.getOrAwaitValue(viewModel.selectedDriver());
        assertNotNull(driver);
        assertEquals(1L, driver.getId());
        assertEquals("Andrés P.", driver.getName());
        assertEquals(4.9, driver.getRating(), 0.001);
    }

    @Test
    public void conAmoxicilinaPideFormulaYLaDisponibleEsSoloLaReceta2() {
        Product amoxicillin = db.productDao().findById(2L);
        assertNotNull(amoxicillin);
        cart.add(amoxicillin, 1);

        CartSummary summary = LiveDataTestUtil.getOrAwaitValue(viewModel.summary());
        assertTrue(summary.requiresPrescription());

        List<Prescription> available = LiveDataTestUtil.getOrAwaitValue(viewModel.availablePrescriptions());
        assertEquals(1, available.size());
        assertEquals(2L, available.get(0).getId());
        assertEquals("Control de tensión", available.get(0).getTitle());

        Prescription chosen = LiveDataTestUtil.getOrAwaitValue(viewModel.selectedPrescription());
        assertNotNull(chosen);
        assertEquals(2L, chosen.getId());
    }

    @Test
    public void pedirConEfectivoEmiteExitoConId1039YDejaCarritoVacio() {
        assertEquals(Order.PAYMENT_CASH, LiveDataTestUtil.getOrAwaitValue(viewModel.paymentMethod()));
        assertNotNull(LiveDataTestUtil.getOrAwaitValue(viewModel.selectedDriver()));
        assertEquals("Cra. 15 # 22-40, apto 302", LiveDataTestUtil.getOrAwaitValue(viewModel.address()));

        Product acetaminophen = db.productDao().findById(1L);
        assertNotNull(acetaminophen);
        cart.add(acetaminophen, 2);
        viewModel.applyCoupon("SALUD20");
        viewModel.selectPaymentMethod(Order.PAYMENT_CASH);

        viewModel.placeOrder();

        Event<Long> event = LiveDataTestUtil.getOrAwaitValue(viewModel.orderPlacedEvent());
        assertNotNull(event);
        assertEquals(Long.valueOf(1039L), event.consume());
        assertTrue(cart.snapshot().isEmpty());

        CartSummary summaryAfter = LiveDataTestUtil.getOrAwaitValue(viewModel.summary());
        assertTrue(summaryAfter.isEmpty());
        assertNull(summaryAfter.couponCode());

        Order savedOrder = LiveDataTestUtil.getOrAwaitValue(repository.order(1039L));
        assertNotNull(savedOrder);
        assertEquals(Order.PAYMENT_CASH, savedOrder.getPaymentMethod());
        assertEquals(1L, savedOrder.getDriverId());
        List<OrderItem> savedItems = db.orderDao().findItems(1039L);
        assertEquals(1, savedItems.size());
        assertEquals(2, savedItems.get(0).getQuantity());
    }

    @Test
    public void pedirAmoxicilinaSinRecetaElegidaEmiteErrorPrescriptionRequired() {
        assertNotNull(LiveDataTestUtil.getOrAwaitValue(viewModel.selectedDriver()));
        assertEquals("Cra. 15 # 22-40, apto 302", LiveDataTestUtil.getOrAwaitValue(viewModel.address()));

        Product amoxicillin = db.productDao().findById(2L);
        assertNotNull(amoxicillin);
        cart.add(amoxicillin, 1);

        viewModel.selectPrescription(null);
        viewModel.placeOrder();

        Event<Integer> error = LiveDataTestUtil.getOrAwaitValue(viewModel.errorEvent());
        assertNotNull(error);
        assertEquals(Integer.valueOf(R.string.error_prescription_required), error.consume());
        assertFalse(cart.snapshot().isEmpty());
    }

    @Test
    public void pedirAmoxicilinaConDatafonoYValentinaAdjuntaLaReceta2() {
        assertNotNull(LiveDataTestUtil.getOrAwaitValue(viewModel.selectedDriver()));
        assertEquals("Cra. 15 # 22-40, apto 302", LiveDataTestUtil.getOrAwaitValue(viewModel.address()));

        Product amoxicillin = db.productDao().findById(2L);
        assertNotNull(amoxicillin);
        cart.add(amoxicillin, 1);

        viewModel.selectDriver(2L);
        DeliveryDriver chosenDriver = LiveDataTestUtil.getOrAwaitValue(viewModel.selectedDriver());
        assertNotNull(chosenDriver);
        assertEquals(2L, chosenDriver.getId());
        assertEquals("Valentina R.", chosenDriver.getName());

        viewModel.selectPaymentMethod(Order.PAYMENT_CARD_TERMINAL);
        Prescription chosenRx = LiveDataTestUtil.getOrAwaitValue(viewModel.selectedPrescription());
        assertNotNull(chosenRx);
        assertEquals(2L, chosenRx.getId());

        viewModel.placeOrder();

        Event<Long> event = LiveDataTestUtil.getOrAwaitValue(viewModel.orderPlacedEvent());
        assertNotNull(event);
        assertEquals(Long.valueOf(1039L), event.consume());
        assertTrue(cart.snapshot().isEmpty());

        Order savedOrder = LiveDataTestUtil.getOrAwaitValue(repository.order(1039L));
        assertNotNull(savedOrder);
        assertEquals(Order.PAYMENT_CARD_TERMINAL, savedOrder.getPaymentMethod());
        assertEquals(2L, savedOrder.getDriverId());

        Prescription attached = db.prescriptionDao().findById(2L);
        assertNotNull(attached);
        assertEquals(Long.valueOf(1039L), attached.getOrderId());
        assertTrue(LiveDataTestUtil.getOrAwaitValue(viewModel.availablePrescriptions()).isEmpty());
    }

    private void loginDemoSync() {
        final boolean[] ok = new boolean[1];
        repository.loginDemo(new Callback<User>() {
            @Override
            public void onSuccess(User value) {
                ok[0] = true;
            }

            @Override
            public void onError(int message) {
                ok[0] = false;
            }
        });
        assertTrue(ok[0]);
    }
}
