package dev.yoner.boticaria.data.local;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;
import androidx.room.Update;

import dev.yoner.boticaria.data.model.DeliveryDriver;
import dev.yoner.boticaria.data.model.Order;
import dev.yoner.boticaria.data.model.OrderItem;
import dev.yoner.boticaria.data.model.Prescription;
import dev.yoner.boticaria.data.model.Product;
import dev.yoner.boticaria.data.model.User;

import java.util.List;

@Dao
public interface BoticariaDao {

    // --- USER ---
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    long insertUser(User user);

    @Update
    void updateUser(User user);

    @Query("SELECT * FROM users WHERE email = :email AND password = :password LIMIT 1")
    User login(String email, String password);

    @Query("SELECT * FROM users WHERE id = :userId LIMIT 1")
    LiveData<User> getUserById(int userId);

    @Query("SELECT * FROM users WHERE id = :userId LIMIT 1")
    User getUserByIdSync(int userId);

    @Query("SELECT * FROM users WHERE email = :email LIMIT 1")
    User getUserByEmail(String email);


    // --- PRODUCT ---
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void insertProducts(List<Product> products);

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void insertProduct(Product product);

    @Query("SELECT * FROM products")
    LiveData<List<Product>> getAllProducts();

    @Query("SELECT * FROM products WHERE id = :productId LIMIT 1")
    Product getProductById(int productId);



    // --- DELIVERY DRIVERS ---
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void insertDrivers(List<DeliveryDriver> drivers);

    @Query("SELECT * FROM delivery_drivers")
    LiveData<List<DeliveryDriver>> getAllDrivers();

    @Query("SELECT * FROM delivery_drivers WHERE id = :driverId LIMIT 1")
    DeliveryDriver getDriverById(int driverId);


    // --- PRESCRIPTION ---
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    long insertPrescription(Prescription prescription);

    @Query("SELECT * FROM prescriptions WHERE id = :id LIMIT 1")
    Prescription getPrescriptionById(int id);

    @Query("SELECT * FROM prescriptions WHERE userId = :userId ORDER BY id DESC")
    LiveData<List<Prescription>> getPrescriptionsForUser(int userId);

    @androidx.room.Delete
    void deletePrescription(Prescription prescription);


    // --- ORDER ---
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    long insertOrder(Order order);

    @Update
    void updateOrder(Order order);

    @Query("SELECT * FROM orders WHERE userId = :userId ORDER BY id DESC")
    LiveData<List<Order>> getOrdersForUser(int userId);

    @Query("SELECT * FROM orders WHERE isSynced = 0")
    List<Order> getUnsyncedOrders();

    @Query("SELECT * FROM orders WHERE id = :orderId LIMIT 1")
    LiveData<Order> getOrderById(int orderId);

    @Query("UPDATE orders SET isSynced = 0")
    void resetAllOrdersSyncStatus();


    // --- ORDER ITEMS ---
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void insertOrderItem(OrderItem item);

    @Query("SELECT * FROM order_items WHERE orderId = :orderId")
    List<OrderItem> getItemsForOrder(int orderId);
}
