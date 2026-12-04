package dev.yoner.boticaria.data.local;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import android.content.Context;
import android.content.res.Resources;

import androidx.arch.core.executor.testing.InstantTaskExecutorRule;
import androidx.test.core.app.ApplicationProvider;

import org.junit.After;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;

import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

import dev.yoner.boticaria.data.model.DeliveryDriver;
import dev.yoner.boticaria.data.model.Order;
import dev.yoner.boticaria.data.model.OrderItem;
import dev.yoner.boticaria.data.model.Prescription;
import dev.yoner.boticaria.data.model.Product;
import dev.yoner.boticaria.data.model.User;
import dev.yoner.boticaria.data.security.PasswordHasher;
import dev.yoner.boticaria.testutil.LiveDataTestUtil;

/** Pruebas de integración para SeedData sobre Room en memoria. */
@RunWith(RobolectricTestRunner.class)
public class SeedDataTest {

    private static final long NOW = 1_700_000_000_000L;
    private static final long DAY_MS = 86_400_000L;

    @Rule
    public InstantTaskExecutorRule instantTaskExecutorRule = new InstantTaskExecutorRule();

    private BoticariaDatabase db;
    private PasswordHasher hasher;

    @Before
    public void setUp() {
        db = BoticariaDatabase.inMemory(ApplicationProvider.getApplicationContext());
        hasher = new PasswordHasher(1000);
        SeedData.populate(db, hasher, NOW);
    }

    @After
    public void tearDown() {
        db.close();
    }

    @Test
    public void catalogoTiene17ProductosEnOrdenConPreciosYFormulaCorrectos() {
        List<Product> products = LiveDataTestUtil.getOrAwaitValue(db.productDao().observeAll());
        assertEquals(17, products.size());

        long[] expectedPrices = {
                3_200L, 12_900L, 38_000L, 14_500L, 4_500L, 5_800L, 9_900L, 6_700L,
                8_400L, 13_200L, 7_900L, 21_500L, 9_800L, 41_000L, 16_900L, 52_000L, 24_900L
        };
        Set<String> validCategories = new HashSet<>(Arrays.asList(
                Product.CATEGORY_MEDICINES,
                Product.CATEGORY_PERSONAL_CARE,
                Product.CATEGORY_BABY,
                Product.CATEGORY_WELLNESS
        ));
        Set<String> imageNames = new HashSet<>();

        for (int i = 0; i < products.size(); i++) {
            Product product = products.get(i);
            long expectedId = i + 1L;
            assertEquals(expectedId, product.getId());
            assertEquals(expectedPrices[i], product.getPrice());
            assertTrue(validCategories.contains(product.getCategory()));
            assertNotNull(product.getImageName());
            assertTrue(product.getImageName().startsWith("img_prod_"));
            assertTrue("imageName repetido: " + product.getImageName(), imageNames.add(product.getImageName()));

            boolean expectedPrescription = expectedId == 2L || expectedId == 7L;
            assertEquals(expectedPrescription, product.isRequiresPrescription());
        }
    }

    @Test
    public void domiciliariosSonCuatroDisponibles() {
        List<DeliveryDriver> drivers = LiveDataTestUtil.getOrAwaitValue(db.driverDao().observeAvailable());
        assertEquals(4, drivers.size());
        assertEquals(1L, drivers.get(0).getId());
        assertEquals(2L, drivers.get(1).getId());
        assertNull(drivers.get(1).getPlate());
        assertEquals(DeliveryDriver.VEHICLE_BICYCLE, drivers.get(1).getVehicle());
    }

    @Test
    public void usuariaDemoExisteYVerificaContrasena() {
        User ana = db.userDao().findByEmail(SeedData.DEMO_EMAIL);
        assertNotNull(ana);
        assertEquals("Ana Gómez", ana.getName());
        assertEquals("300 000 0000", ana.getPhone());
        assertEquals("Cra. 15 # 22-40, apto 302", ana.getAddress());
        assertEquals(NOW - 60L * DAY_MS, ana.getCreatedAt());
        assertTrue(hasher.verify(SeedData.DEMO_PASSWORD, ana.getPasswordHash()));
    }

    @Test
    public void pedidosDemoTienenMontosYLineasConsistentes() {
        User ana = db.userDao().findByEmail(SeedData.DEMO_EMAIL);
        assertNotNull(ana);

        List<Order> orders = LiveDataTestUtil.getOrAwaitValue(db.orderDao().observeForUser(ana.getId()));
        assertEquals(3, orders.size());

        Map<Long, Order> byId = new HashMap<>();
        for (Order order : orders) {
            byId.put(order.getId(), order);
            assertEquals(ana.getAddress(), order.getAddress());

            List<OrderItem> items = db.orderDao().findItems(order.getId());
            assertFalse(items.isEmpty());
            long lineSum = 0L;
            for (OrderItem item : items) {
                Product catalogProduct = db.productDao().findById(item.getProductId());
                assertNotNull(catalogProduct);
                assertEquals(catalogProduct.getName(), item.getProductName());
                assertEquals(catalogProduct.getImageName(), item.getImageName());
                assertEquals(catalogProduct.getPrice(), item.getUnitPrice());
                lineSum += item.getUnitPrice() * item.getQuantity();
            }
            assertEquals(order.getSubtotal(), lineSum);
        }

        Order o1027 = byId.get(1027L);
        assertNotNull(o1027);
        assertEquals(2L, o1027.getDriverId());
        assertEquals(Order.PAYMENT_CASH, o1027.getPaymentMethod());
        assertNull(o1027.getCouponCode());
        assertEquals(20_900L, o1027.getSubtotal());
        assertEquals(0L, o1027.getDiscount());
        assertEquals(0L, o1027.getShipping());
        assertEquals(20_900L, o1027.getTotal());
        assertEquals(NOW - 35L * DAY_MS, o1027.getCreatedAt());

        Order o1031 = byId.get(1031L);
        assertNotNull(o1031);
        assertEquals(1L, o1031.getDriverId());
        assertEquals(Order.PAYMENT_CARD_TERMINAL, o1031.getPaymentMethod());
        assertEquals("SALUD20", o1031.getCouponCode());
        assertEquals(53_800L, o1031.getSubtotal());
        assertEquals(10_760L, o1031.getDiscount());
        assertEquals(0L, o1031.getShipping());
        assertEquals(43_040L, o1031.getTotal());
        assertEquals(NOW - 25L * DAY_MS, o1031.getCreatedAt());

        Order o1038 = byId.get(1038L);
        assertNotNull(o1038);
        assertEquals(3L, o1038.getDriverId());
        assertEquals(Order.PAYMENT_CASH, o1038.getPaymentMethod());
        assertNull(o1038.getCouponCode());
        assertEquals(17_400L, o1038.getSubtotal());
        assertEquals(0L, o1038.getDiscount());
        assertEquals(5_000L, o1038.getShipping());
        assertEquals(22_400L, o1038.getTotal());
        assertEquals(NOW - 13L * DAY_MS, o1038.getCreatedAt());
    }

    @Test
    public void recetasDemoTienenOrderIdCorrectos() {
        Prescription rx1 = db.prescriptionDao().findById(1L);
        assertNotNull(rx1);
        assertEquals("Medicina general", rx1.getTitle());
        assertEquals("drawable:img_rx_demo_1", rx1.getImagePath());
        assertEquals(Long.valueOf(1038L), rx1.getOrderId());
        assertTrue(rx1.isConsentAccepted());
        assertNull(rx1.getNotes());

        Prescription rx2 = db.prescriptionDao().findById(2L);
        assertNotNull(rx2);
        assertEquals("Control de tensión", rx2.getTitle());
        assertEquals("drawable:img_rx_demo_2", rx2.getImagePath());
        assertNull(rx2.getOrderId());
        assertTrue(rx2.isConsentAccepted());
        assertNull(rx2.getNotes());
    }

    @Test
    public void populateEsIdempotente() {
        User ana = db.userDao().findByEmail(SeedData.DEMO_EMAIL);
        assertNotNull(ana);

        SeedData.populate(db, hasher, NOW + DAY_MS);

        assertEquals(17, db.productDao().count());
        assertEquals(3, LiveDataTestUtil.getOrAwaitValue(db.orderDao().observeForUser(ana.getId())).size());
    }

    @Test
    public void nuevoPedidoInsertadoSinIdRecibeEl1039() {
        User ana = db.userDao().findByEmail(SeedData.DEMO_EMAIL);
        assertNotNull(ana);

        Order newOrder = new Order(
                ana.getId(),
                1L,
                3_200L,
                0L,
                5_000L,
                8_200L,
                null,
                Order.PAYMENT_CASH,
                ana.getAddress(),
                NOW
        );
        long insertedId = db.orderDao().insert(newOrder);
        assertEquals(1039L, insertedId);
    }

    @Test
    public void catalogoNoContieneMarcasNiCadenasComerciales() {
        List<String> forbidden = Arrays.asList(
                "dolex", "advil", "tylenol", "colgate", "head & shoulders",
                "pedialyte", "huggies", "pampers", "bayer", "genfar",
                "rebaja", "cruz verde", "farmatodo", "locatel", "pasteur"
        );
        List<Product> products = LiveDataTestUtil.getOrAwaitValue(db.productDao().observeAll());
        for (Product product : products) {
            String nameLower = product.getName().toLowerCase(Locale.ROOT);
            String descLower = product.getDescription().toLowerCase(Locale.ROOT);
            for (String word : forbidden) {
                assertFalse("Nombre prohibido (" + word + "): " + product.getName(), nameLower.contains(word));
                assertFalse("Descripción prohibida (" + word + "): " + product.getDescription(), descLower.contains(word));
            }
        }
    }

    @Test
    public void drawablesDeSemillaExistenEnRecursos() {
        Context context = ApplicationProvider.getApplicationContext();
        Resources resources = context.getResources();
        String pkg = context.getPackageName();

        for (Product product : SeedData.products()) {
            assertNotEquals(
                    "Falta drawable " + product.getImageName(),
                    0,
                    resources.getIdentifier(product.getImageName(), "drawable", pkg)
            );
        }
        for (DeliveryDriver driver : SeedData.drivers()) {
            assertNotEquals(
                    "Falta drawable " + driver.getAvatarName(),
                    0,
                    resources.getIdentifier(driver.getAvatarName(), "drawable", pkg)
            );
        }
        User ana = db.userDao().findByEmail(SeedData.DEMO_EMAIL);
        assertNotNull(ana);
        List<Prescription> prescriptions = LiveDataTestUtil.getOrAwaitValue(db.prescriptionDao().observeForUser(ana.getId()));
        for (Prescription prescription : prescriptions) {
            String path = prescription.getImagePath();
            if (path != null && path.startsWith("drawable:")) {
                String drawableName = path.substring("drawable:".length());
                assertNotEquals(
                        "Falta drawable " + drawableName,
                        0,
                        resources.getIdentifier(drawableName, "drawable", pkg)
                );
            }
        }
    }
}
