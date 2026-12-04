package dev.yoner.boticaria.data.local;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.Query;

import java.util.List;

import dev.yoner.boticaria.data.model.Order;
import dev.yoner.boticaria.data.model.OrderItem;

/** DAO para registrar y consultar pedidos locales y sus líneas de detalle. */
@Dao
public interface OrderDao {
    @Insert
    long insert(Order order);

    @Insert
    void insertItems(List<OrderItem> items);

    @Query("SELECT * FROM orders WHERE userId = :userId ORDER BY createdAt DESC, id DESC")
    LiveData<List<Order>> observeForUser(long userId);

    @Query("SELECT * FROM orders WHERE id = :id")
    LiveData<Order> observeById(long id);

    @Query("SELECT * FROM order_items WHERE orderId = :orderId ORDER BY id")
    LiveData<List<OrderItem>> observeItems(long orderId);

    @Query("SELECT * FROM order_items WHERE orderId = :orderId ORDER BY id")
    List<OrderItem> findItems(long orderId);
}
