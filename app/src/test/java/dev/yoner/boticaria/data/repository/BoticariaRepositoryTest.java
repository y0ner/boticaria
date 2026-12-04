package dev.yoner.boticaria.data.repository;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import android.content.Context;

import androidx.arch.core.executor.testing.InstantTaskExecutorRule;
import androidx.test.core.app.ApplicationProvider;

import dev.yoner.boticaria.R;
import dev.yoner.boticaria.data.local.BoticariaDatabase;
import dev.yoner.boticaria.data.local.SeedData;
import dev.yoner.boticaria.data.model.DeliveryDriver;
import dev.yoner.boticaria.data.model.Order;
import dev.yoner.boticaria.data.model.OrderItem;
import dev.yoner.boticaria.data.model.Prescription;
import dev.yoner.boticaria.data.model.Product;
import dev.yoner.boticaria.data.model.User;
import dev.yoner.boticaria.data.security.PasswordHasher;
import dev.yoner.boticaria.data.session.SessionStore;
import dev.yoner.boticaria.domain.CartLine;
import dev.yoner.boticaria.testutil.LiveDataTestUtil;

import org.junit.After;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.util.Collections;
import java.util.List;

/** Pruebas de integración local de {@link BoticariaRepository} con Room en memoria. */
@RunWith(RobolectricTestRunner.class)
public class BoticariaRepositoryTest {

    private static final long NOW = 1_700_000_000_000L;

    @Rule
    public final InstantTaskExecutorRule instantRule = new InstantTaskExecutorRule();

    private Context context;
    private BoticariaDatabase db;
    private PasswordHasher hasher;
    private SessionStore session;
    private BoticariaRepository repository;

    @Before
    public void setUp() {
        context = ApplicationProvider.getApplicationContext();
        context.getSharedPreferences("session", Context.MODE_PRIVATE).edit().clear().commit();
        db = BoticariaDatabase.inMemory(context);
        hasher = new PasswordHasher(1000);
        SeedData.populate(db, hasher, NOW);
        session = new SessionStore(context);
        repository = new BoticariaRepository(db, session, hasher, Runnable::run, Runnable::run, () -> NOW);
    }

    @After
    public void tearDown() {
        db.close();
    }

    @Test
    public void loginDemoDejaSesionEnAna() {
        ResultCapture<User> cap = new ResultCapture<>();
        repository.loginDemo(cap);

        assertTrue(cap.succeeded);
        assertTrue(repository.hasSession());
        assertEquals(1L, repository.currentUserId());
        assertEquals("Ana Gómez", cap.value.getName());

        User current = LiveDataTestUtil.getOrAwaitValue(repository.currentUser());
        assertNotNull(current);
        assertEquals("Ana Gómez", current.getName());
    }

    @Test
    public void loginNormalizaMayusculasYEspaciosEnCorreo() {
        ResultCapture<User> cap = new ResultCapture<>();
        repository.login("  ANA@DEMO.BOTICARIA  ", SeedData.DEMO_PASSWORD, cap);

        assertTrue(cap.succeeded);
        assertEquals(1L, repository.currentUserId());
        assertEquals(SeedData.DEMO_EMAIL, cap.value.getEmail());
    }

    @Test
    public void claveErradaYCorreoInexistenteDanMismoError() {
        ResultCapture<User> wrongPass = new ResultCapture<>();
        repository.login(SeedData.DEMO_EMAIL, "claveIncorrecta", wrongPass);

        ResultCapture<User> unknownEmail = new ResultCapture<>();
        repository.login("noexiste@demo.boticaria", SeedData.DEMO_PASSWORD, unknownEmail);

        assertTrue(wrongPass.failed);
        assertTrue(unknownEmail.failed);
        assertEquals(R.string.error_invalid_credentials, wrongPass.errorRes);
        assertEquals(R.string.error_invalid_credentials, unknownEmail.errorRes);
        assertFalse(repository.hasSession());
    }

    @Test
    public void registroInvalidoReportaErrorCorrespondiente() {
        ResultCapture<User> duplicate = new ResultCapture<>();
        repository.register("Ana Otra", "  ANA@demo.boticaria ", "clave1234", "3001112233", "Calle 1", duplicate);
        assertTrue(duplicate.failed);
        assertEquals(R.string.error_email_taken, duplicate.errorRes);

        ResultCapture<User> badEmail = new ResultCapture<>();
        repository.register("Luis", "correo-invalido", "clave1234", "3001112233", "Calle 1", badEmail);
        assertTrue(badEmail.failed);
        assertEquals(R.string.error_invalid_email, badEmail.errorRes);

        ResultCapture<User> shortPassword = new ResultCapture<>();
        repository.register("Luis", "luis@correo.com", "1234567", "3001112233", "Calle 1", shortPassword);
        assertTrue(shortPassword.failed);
        assertEquals(R.string.error_weak_password, shortPassword.errorRes);

        ResultCapture<User> emptyFields = new ResultCapture<>();
        repository.register("   ", "luis@correo.com", "clave1234", "3001112233", "Calle 1", emptyFields);
        assertTrue(emptyFields.failed);
        assertEquals(R.string.error_required_fields, emptyFields.errorRes);
    }

    @Test
    public void registroValidoAbreSesionYGuardaHashVerificable() {
        ResultCapture<User> cap = new ResultCapture<>();
        repository.register("Carlos Ruiz", "  Carlos@Ejemplo.COM ", "secreto123", "3109998877", "Cra 7 # 12-30", cap);

        assertTrue(cap.succeeded);
        assertTrue(repository.hasSession());
        assertEquals(cap.value.getId(), repository.currentUserId());

        User saved = db.userDao().findByEmail("carlos@ejemplo.com");
        assertNotNull(saved);
        assertNotEquals("secreto123", saved.getPasswordHash());
        assertTrue(hasher.verify("secreto123", saved.getPasswordHash()));

        User current = LiveDataTestUtil.getOrAwaitValue(repository.currentUser());
        assertNotNull(current);
        assertEquals("Carlos Ruiz", current.getName());
    }

    @Test
    public void updateProfileCambiaDatosSinTocarCorreo() {
        repository.loginDemo(new ResultCapture<>());

        ResultCapture<User> cap = new ResultCapture<>();
        repository.updateProfile("Ana María Gómez", "3115556677", "Calle 45 # 10-20", cap);

        assertTrue(cap.succeeded);
        User current = LiveDataTestUtil.getOrAwaitValue(repository.currentUser());
        assertNotNull(current);
        assertEquals("Ana María Gómez", current.getName());
        assertEquals("3115556677", current.getPhone());
        assertEquals("Calle 45 # 10-20", current.getAddress());
        assertEquals(SeedData.DEMO_EMAIL, current.getEmail());
    }

    @Test
    public void logoutLimpiaSesionYCurrentUser() {
        repository.loginDemo(new ResultCapture<>());
        assertTrue(repository.hasSession());

        repository.logout();

        assertFalse(repository.hasSession());
        assertEquals(-1L, repository.currentUserId());
        assertNull(LiveDataTestUtil.getOrAwaitValue(repository.currentUser()));
    }

    @Test
    public void placeOrderCalculaTotalesYCopiaLineaEnPedido1039() {
        repository.loginDemo(new ResultCapture<>());
        Product acetaminophen = db.productDao().findById(1L);
        assertNotNull(acetaminophen);

        CartLine line = toCartLine(acetaminophen, 1);
        OrderRequest request = new OrderRequest(
                Collections.singletonList(line),
                1L,
                Order.PAYMENT_CASH,
                "BOTICARIA10",
                "Cra. 15 # 22-40, apto 302",
                null
        );

        ResultCapture<Order> cap = new ResultCapture<>();
        repository.placeOrder(request, cap);

        assertTrue(cap.succeeded);
        Order order = cap.value;
        assertEquals(1039L, order.getId());
        assertEquals(3200L, order.getSubtotal());
        assertEquals(320L, order.getDiscount());
        assertEquals(5000L, order.getShipping());
        assertEquals(7880L, order.getTotal());
        assertEquals("BOTICARIA10", order.getCouponCode());
        assertEquals(NOW, order.getCreatedAt());

        List<OrderItem> items = db.orderDao().findItems(1039L);
        assertEquals(1, items.size());
        OrderItem item = items.get(0);
        assertEquals(acetaminophen.getId(), item.getProductId());
        assertEquals(acetaminophen.getName(), item.getProductName());
        assertEquals(acetaminophen.getImageName(), item.getImageName());
        assertEquals(3200L, item.getUnitPrice());
        assertEquals(1, item.getQuantity());
    }

    @Test
    public void placeOrderConProductoDeFormulaValidaAdjuntoYRechazaReuso() {
        repository.loginDemo(new ResultCapture<>());
        Product amoxicillin = db.productDao().findById(2L);
        assertNotNull(amoxicillin);
        CartLine line = toCartLine(amoxicillin, 1);

        ResultCapture<Order> missingRx = new ResultCapture<>();
        repository.placeOrder(new OrderRequest(
                Collections.singletonList(line), 1L, Order.PAYMENT_CARD_TERMINAL, null, "Calle 1", null
        ), missingRx);
        assertTrue(missingRx.failed);
        assertEquals(R.string.error_prescription_required, missingRx.errorRes);

        ResultCapture<Order> validOrder = new ResultCapture<>();
        repository.placeOrder(new OrderRequest(
                Collections.singletonList(line), 1L, Order.PAYMENT_CARD_TERMINAL, null, "Calle 1", 2L
        ), validOrder);
        assertTrue(validOrder.succeeded);

        Prescription attached = db.prescriptionDao().findById(2L);
        assertNotNull(attached);
        assertEquals(Long.valueOf(validOrder.value.getId()), attached.getOrderId());

        Prescription observedForOrder = LiveDataTestUtil.getOrAwaitValue(
                repository.prescriptionForOrder(validOrder.value.getId()));
        assertNotNull(observedForOrder);
        assertEquals(2L, observedForOrder.getId());

        ResultCapture<Order> reusedRx = new ResultCapture<>();
        repository.placeOrder(new OrderRequest(
                Collections.singletonList(line), 1L, Order.PAYMENT_CARD_TERMINAL, null, "Calle 1", 2L
        ), reusedRx);
        assertTrue(reusedRx.failed);
        assertEquals(R.string.error_prescription_in_use, reusedRx.errorRes);
    }

    @Test
    public void placeOrderValidaCarritoDomiciliarioPagoDireccionYSesion() {
        repository.loginDemo(new ResultCapture<>());
        Product acetaminophen = db.productDao().findById(1L);
        CartLine line = toCartLine(acetaminophen, 1);

        ResultCapture<Order> emptyCart = new ResultCapture<>();
        repository.placeOrder(new OrderRequest(
                Collections.emptyList(), 1L, Order.PAYMENT_CASH, null, "Calle 1", null
        ), emptyCart);
        assertTrue(emptyCart.failed);
        assertEquals(R.string.error_cart_empty, emptyCart.errorRes);

        ResultCapture<Order> missingDriver = new ResultCapture<>();
        repository.placeOrder(new OrderRequest(
                Collections.singletonList(line), 999L, Order.PAYMENT_CASH, null, "Calle 1", null
        ), missingDriver);
        assertTrue(missingDriver.failed);
        assertEquals(R.string.error_driver_unavailable, missingDriver.errorRes);

        DeliveryDriver unavailable = new DeliveryDriver();
        unavailable.setId(5L);
        unavailable.setName("Inactivo");
        unavailable.setPhone("3000000005");
        unavailable.setRating(4.5);
        unavailable.setVehicle(DeliveryDriver.VEHICLE_BICYCLE);
        unavailable.setPlate(null);
        unavailable.setAvatarName("img_avatar_1");
        unavailable.setAvailable(false);
        db.driverDao().insertAll(Collections.singletonList(unavailable));

        ResultCapture<Order> unavailableDriver = new ResultCapture<>();
        repository.placeOrder(new OrderRequest(
                Collections.singletonList(line), 5L, Order.PAYMENT_CASH, null, "Calle 1", null
        ), unavailableDriver);
        assertTrue(unavailableDriver.failed);
        assertEquals(R.string.error_driver_unavailable, unavailableDriver.errorRes);

        ResultCapture<Order> badPayment = new ResultCapture<>();
        repository.placeOrder(new OrderRequest(
                Collections.singletonList(line), 1L, "tarjeta", null, "Calle 1", null
        ), badPayment);
        assertTrue(badPayment.failed);
        assertEquals(R.string.error_invalid_payment, badPayment.errorRes);

        ResultCapture<Order> emptyAddress = new ResultCapture<>();
        repository.placeOrder(new OrderRequest(
                Collections.singletonList(line), 1L, Order.PAYMENT_CASH, null, "   ", null
        ), emptyAddress);
        assertTrue(emptyAddress.failed);
        assertEquals(R.string.error_address_required, emptyAddress.errorRes);

        repository.logout();
        ResultCapture<Order> noSession = new ResultCapture<>();
        repository.placeOrder(new OrderRequest(
                Collections.singletonList(line), 1L, Order.PAYMENT_CASH, null, "Calle 1", null
        ), noSession);
        assertTrue(noSession.failed);
        assertEquals(R.string.error_no_session, noSession.errorRes);
    }

    @Test
    public void deletePrescriptionRechazaAdjuntaYBorraArchivoLocalSiLibre() throws IOException {
        repository.loginDemo(new ResultCapture<>());

        ResultCapture<Void> attachedDelete = new ResultCapture<>();
        repository.deletePrescription(1L, attachedDelete);
        assertTrue(attachedDelete.failed);
        assertEquals(R.string.error_prescription_in_use, attachedDelete.errorRes);
        assertNotNull(db.prescriptionDao().findById(1L));

        File dir = new File(context.getFilesDir(), "recetas");
        assertTrue(dir.exists() || dir.mkdirs());
        File imageFile = new File(dir, "rx_test_delete.jpg");
        try (FileOutputStream fos = new FileOutputStream(imageFile)) {
            fos.write(new byte[]{1, 2, 3, 4});
        }
        assertTrue(imageFile.exists());

        ResultCapture<Prescription> addCap = new ResultCapture<>();
        repository.addPrescription("Receta de prueba", imageFile.getAbsolutePath(), "Notas", addCap);
        assertTrue(addCap.succeeded);
        long createdId = addCap.value.getId();

        ResultCapture<Void> deleteCap = new ResultCapture<>();
        repository.deletePrescription(createdId, deleteCap);
        assertTrue(deleteCap.succeeded);
        assertNull(db.prescriptionDao().findById(createdId));
        assertFalse(imageFile.exists());
    }

    @Test
    public void ordersYPrescriptionsSoloTraenLosDeLaSesion() {
        assertTrue(LiveDataTestUtil.getOrAwaitValue(repository.orders()).isEmpty());
        assertTrue(LiveDataTestUtil.getOrAwaitValue(repository.prescriptions()).isEmpty());

        repository.loginDemo(new ResultCapture<>());
        assertEquals(3, LiveDataTestUtil.getOrAwaitValue(repository.orders()).size());
        assertEquals(2, LiveDataTestUtil.getOrAwaitValue(repository.prescriptions()).size());

        ResultCapture<User> otherUser = new ResultCapture<>();
        repository.register("Pedro Pérez", "pedro@ejemplo.com", "clave1234", "3009990000", "Calle 9", otherUser);
        assertTrue(otherUser.succeeded);

        assertTrue(LiveDataTestUtil.getOrAwaitValue(repository.orders()).isEmpty());
        assertTrue(LiveDataTestUtil.getOrAwaitValue(repository.prescriptions()).isEmpty());
    }

    private static CartLine toCartLine(Product product, int quantity) {
        return new CartLine(
                product.getId(),
                product.getName(),
                product.getImageName(),
                product.getPrice(),
                quantity,
                product.isRequiresPrescription()
        );
    }

    private static final class ResultCapture<T> implements Callback<T> {
        boolean succeeded;
        boolean failed;
        T value;
        int errorRes;

        @Override
        public void onSuccess(T value) {
            this.succeeded = true;
            this.value = value;
        }

        @Override
        public void onError(int message) {
            this.failed = true;
            this.errorRes = message;
        }
    }
}
