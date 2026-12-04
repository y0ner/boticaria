package dev.yoner.boticaria.data.local;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import android.database.sqlite.SQLiteConstraintException;

import androidx.arch.core.executor.testing.InstantTaskExecutorRule;
import androidx.test.core.app.ApplicationProvider;

import org.junit.After;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import dev.yoner.boticaria.data.model.DeliveryDriver;
import dev.yoner.boticaria.data.model.Order;
import dev.yoner.boticaria.data.model.OrderItem;
import dev.yoner.boticaria.data.model.Prescription;
import dev.yoner.boticaria.data.model.User;
import dev.yoner.boticaria.testutil.LiveDataTestUtil;

/** Pruebas de integración con Room en memoria para los cinco DAOs y restricciones SQL. */
@RunWith(RobolectricTestRunner.class)
public class DaoTest {

    @Rule
    public InstantTaskExecutorRule instantTaskExecutorRule = new InstantTaskExecutorRule();

    private BoticariaDatabase db;

    @Before
    public void setUp() {
        db = BoticariaDatabase.inMemory(ApplicationProvider.getApplicationContext());
    }

    @After
    public void tearDown() {
        db.close();
    }

    @Test
    public void correoRepetidoLanzaConstraintExceptionYFindByEmailLoEncuentra() {
        User first = new User("Ana", "ana@demo.boticaria", "hash1", "3000000000", "Dir 1", 1000L);
        long insertedId = db.userDao().insert(first);
        assertTrue(insertedId > 0);

        User found = db.userDao().findByEmail("ana@demo.boticaria");
        assertNotNull(found);
        assertEquals(insertedId, found.getId());
        assertEquals("Ana", found.getName());
        assertNull(db.userDao().findByEmail("inexistente@demo.boticaria"));

        User duplicate = new User("Otra", "ana@demo.boticaria", "hash2", "3000000001", "Dir 2", 2000L);
        boolean threw = false;
        try {
            db.userDao().insert(duplicate);
        } catch (SQLiteConstraintException expected) {
            threw = true;
        }
        assertTrue("Debió lanzar SQLiteConstraintException por correo duplicado", threw);
    }

    @Test
    public void observeAvailableExcluyeNoDisponiblesYOrdenaPorCalificacion() {
        db.driverDao().insertAll(Arrays.asList(
                new DeliveryDriver(1L, "Uno", "3001", 4.5, DeliveryDriver.VEHICLE_MOTORCYCLE, "AAA111", "img_avatar_1", true),
                new DeliveryDriver(2L, "Dos", "3002", 5.0, DeliveryDriver.VEHICLE_MOTORCYCLE, "BBB222", "img_avatar_2", false),
                new DeliveryDriver(3L, "Tres", "3003", 4.8, DeliveryDriver.VEHICLE_BICYCLE, null, "img_avatar_3", true),
                new DeliveryDriver(4L, "Cuatro", "3004", 4.8, DeliveryDriver.VEHICLE_MOTORCYCLE, "CCC333", "img_avatar_4", true)
        ));

        List<DeliveryDriver> available = LiveDataTestUtil.getOrAwaitValue(db.driverDao().observeAvailable());
        assertEquals(3, available.size());
        assertEquals(3L, available.get(0).getId());
        assertEquals(4L, available.get(1).getId());
        assertEquals(1L, available.get(2).getId());
    }

    @Test
    public void observeForUserDePedidosYRecetasOrdenaDelMasRecienteAlMasViejo() {
        long user1 = db.userDao().insert(new User("Ana", "ana@test.com", "h1", "300", "Dir 1", 100L));
        long user2 = db.userDao().insert(new User("Luis", "luis@test.com", "h2", "301", "Dir 2", 100L));
        db.driverDao().insertAll(Collections.singletonList(
                new DeliveryDriver(1L, "Andrés", "3001", 4.9, DeliveryDriver.VEHICLE_MOTORCYCLE, "ABC12D", "img_avatar_1", true)
        ));

        db.orderDao().insert(new Order(user1, 1L, 1000L, 0L, 5000L, 6000L, null, Order.PAYMENT_CASH, "Dir 1", 1000L));
        db.orderDao().insert(new Order(user1, 1L, 2000L, 0L, 5000L, 7000L, null, Order.PAYMENT_CASH, "Dir 1", 3000L));
        db.orderDao().insert(new Order(user1, 1L, 3000L, 0L, 5000L, 8000L, null, Order.PAYMENT_CASH, "Dir 1", 2000L));
        db.orderDao().insert(new Order(user2, 1L, 4000L, 0L, 5000L, 9000L, null, Order.PAYMENT_CASH, "Dir 2", 5000L));

        List<Order> user1Orders = LiveDataTestUtil.getOrAwaitValue(db.orderDao().observeForUser(user1));
        assertEquals(3, user1Orders.size());
        assertEquals(3000L, user1Orders.get(0).getCreatedAt());
        assertEquals(2000L, user1Orders.get(1).getCreatedAt());
        assertEquals(1000L, user1Orders.get(2).getCreatedAt());

        db.prescriptionDao().insert(new Prescription(user1, "Receta A", "drawable:img_rx_demo_1", null, 1000L, true, null));
        db.prescriptionDao().insert(new Prescription(user1, "Receta B", "drawable:img_rx_demo_2", null, 3000L, true, null));
        db.prescriptionDao().insert(new Prescription(user1, "Receta C", "drawable:img_rx_demo_1", null, 2000L, true, null));
        db.prescriptionDao().insert(new Prescription(user2, "Receta D", "drawable:img_rx_demo_2", null, 5000L, true, null));

        List<Prescription> user1Prescriptions = LiveDataTestUtil.getOrAwaitValue(db.prescriptionDao().observeForUser(user1));
        assertEquals(3, user1Prescriptions.size());
        assertEquals(3000L, user1Prescriptions.get(0).getCreatedAt());
        assertEquals(2000L, user1Prescriptions.get(1).getCreatedAt());
        assertEquals(1000L, user1Prescriptions.get(2).getCreatedAt());
    }

    @Test
    public void attachToOrderDevuelveUnoLaPrimeraVezYCeroSiYaTienePedido() {
        long userId = db.userDao().insert(new User("Ana", "ana@test.com", "h", "300", "Dir", 100L));
        db.driverDao().insertAll(Collections.singletonList(
                new DeliveryDriver(1L, "Andrés", "3001", 4.9, DeliveryDriver.VEHICLE_MOTORCYCLE, "ABC12D", "img_avatar_1", true)
        ));
        long order1 = db.orderDao().insert(new Order(userId, 1L, 12900L, 0L, 5000L, 17900L, null, Order.PAYMENT_CASH, "Dir", 1000L));
        long order2 = db.orderDao().insert(new Order(userId, 1L, 9900L, 0L, 5000L, 14900L, null, Order.PAYMENT_CASH, "Dir", 2000L));
        long rxId = db.prescriptionDao().insert(new Prescription(userId, "Medicina general", "drawable:img_rx_demo_1", null, 500L, true, null));

        assertEquals(1, db.prescriptionDao().attachToOrder(rxId, order1));
        assertEquals(Long.valueOf(order1), db.prescriptionDao().findById(rxId).getOrderId());

        assertEquals(0, db.prescriptionDao().attachToOrder(rxId, order2));
        assertEquals(Long.valueOf(order1), db.prescriptionDao().findById(rxId).getOrderId());
    }

    @Test
    public void borrarUsuarioBorraEnCascadaPedidosLineasYRecetas() {
        long user1 = db.userDao().insert(new User("Ana", "ana@test.com", "h1", "300", "Dir 1", 100L));
        long user2 = db.userDao().insert(new User("Luis", "luis@test.com", "h2", "301", "Dir 2", 100L));
        db.driverDao().insertAll(Collections.singletonList(
                new DeliveryDriver(1L, "Andrés", "3001", 4.9, DeliveryDriver.VEHICLE_MOTORCYCLE, "ABC12D", "img_avatar_1", true)
        ));

        long order1 = db.orderDao().insert(new Order(user1, 1L, 6400L, 0L, 5000L, 11400L, null, Order.PAYMENT_CASH, "Dir 1", 1000L));
        db.orderDao().insertItems(Collections.singletonList(
                new OrderItem(order1, 1L, "Acetaminofén 500 mg", "img_prod_acetaminofen", 3200L, 2)
        ));
        long rx1 = db.prescriptionDao().insert(new Prescription(user1, "Receta 1", "drawable:img_rx_demo_1", null, 900L, true, order1));

        long order2 = db.orderDao().insert(new Order(user2, 1L, 3200L, 0L, 5000L, 8200L, null, Order.PAYMENT_CASH, "Dir 2", 1000L));
        db.orderDao().insertItems(Collections.singletonList(
                new OrderItem(order2, 1L, "Acetaminofén 500 mg", "img_prod_acetaminofen", 3200L, 1)
        ));
        long rx2 = db.prescriptionDao().insert(new Prescription(user2, "Receta 2", "drawable:img_rx_demo_2", null, 900L, true, null));

        db.getOpenHelper().getWritableDatabase().execSQL("DELETE FROM users WHERE id = ?", new Object[]{user1});

        assertNull(db.userDao().findById(user1));
        assertTrue(LiveDataTestUtil.getOrAwaitValue(db.orderDao().observeForUser(user1)).isEmpty());
        assertTrue(db.orderDao().findItems(order1).isEmpty());
        assertNull(db.prescriptionDao().findById(rx1));
        assertTrue(LiveDataTestUtil.getOrAwaitValue(db.prescriptionDao().observeForUser(user1)).isEmpty());

        assertNotNull(db.userDao().findById(user2));
        assertEquals(1, LiveDataTestUtil.getOrAwaitValue(db.orderDao().observeForUser(user2)).size());
        assertEquals(1, db.orderDao().findItems(order2).size());
        assertNotNull(db.prescriptionDao().findById(rx2));
    }
}
