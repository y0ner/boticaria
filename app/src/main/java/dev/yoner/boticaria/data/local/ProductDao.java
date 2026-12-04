package dev.yoner.boticaria.data.local;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;

import java.util.List;

import dev.yoner.boticaria.data.model.Product;

/** DAO para consultar y sembrar productos del catálogo. */
@Dao
public interface ProductDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void insertAll(List<Product> products);

    @Query("SELECT * FROM products ORDER BY id")
    LiveData<List<Product>> observeAll();

    @Query("SELECT * FROM products WHERE id = :id")
    LiveData<Product> observeById(long id);

    @Query("SELECT * FROM products WHERE id = :id")
    Product findById(long id);

    @Query("SELECT COUNT(*) FROM products")
    int count();
}
