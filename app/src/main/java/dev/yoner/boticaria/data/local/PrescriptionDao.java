package dev.yoner.boticaria.data.local;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Delete;
import androidx.room.Insert;
import androidx.room.Query;

import java.util.List;

import dev.yoner.boticaria.data.model.Prescription;

/** DAO para gestionar fórmulas médicas y su vinculación con pedidos. */
@Dao
public interface PrescriptionDao {
    @Insert
    long insert(Prescription prescription);

    @Delete
    int delete(Prescription prescription);

    @Query("SELECT * FROM prescriptions WHERE id = :id")
    Prescription findById(long id);

    @Query("SELECT * FROM prescriptions WHERE userId = :userId ORDER BY createdAt DESC, id DESC")
    LiveData<List<Prescription>> observeForUser(long userId);

    @Query("SELECT * FROM prescriptions WHERE orderId = :orderId LIMIT 1")
    LiveData<Prescription> observeForOrder(long orderId);

    @Query("UPDATE prescriptions SET orderId = :orderId WHERE id = :prescriptionId AND orderId IS NULL")
    int attachToOrder(long prescriptionId, long orderId);
}
