package dev.yoner.boticaria.data.local;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;

import java.util.List;

import dev.yoner.boticaria.data.model.DeliveryDriver;

/** DAO para consultar domiciliarios disponibles y su detalle. */
@Dao
public interface DriverDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void insertAll(List<DeliveryDriver> drivers);

    @Query("SELECT * FROM drivers WHERE available = 1 ORDER BY rating DESC, id")
    LiveData<List<DeliveryDriver>> observeAvailable();

    @Query("SELECT * FROM drivers WHERE id = :id")
    LiveData<DeliveryDriver> observeById(long id);

    @Query("SELECT * FROM drivers WHERE id = :id")
    DeliveryDriver findById(long id);
}
