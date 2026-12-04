package dev.yoner.boticaria.data.local;

import android.content.Context;

import androidx.annotation.NonNull;
import androidx.room.Database;
import androidx.room.Room;
import androidx.room.RoomDatabase;
import androidx.sqlite.db.SupportSQLiteDatabase;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import dev.yoner.boticaria.data.model.DeliveryDriver;
import dev.yoner.boticaria.data.model.Order;
import dev.yoner.boticaria.data.model.OrderItem;
import dev.yoner.boticaria.data.model.Prescription;
import dev.yoner.boticaria.data.model.Product;
import dev.yoner.boticaria.data.model.User;
import dev.yoner.boticaria.data.security.PasswordHasher;

/** Base de datos local de Room para Boticaria (versión 1, esquema exportado). */
@Database(entities = {User.class, Product.class, DeliveryDriver.class,
        Prescription.class, Order.class, OrderItem.class},
        version = 1, exportSchema = true)
public abstract class BoticariaDatabase extends RoomDatabase {
    public static final String NAME = "boticaria.db";

    private static volatile BoticariaDatabase instance;
    private static final ExecutorService SEED_EXECUTOR = Executors.newSingleThreadExecutor();

    public abstract UserDao userDao();

    public abstract ProductDao productDao();

    public abstract DriverDao driverDao();

    public abstract PrescriptionDao prescriptionDao();

    public abstract OrderDao orderDao();

    /** Base en disco (singleton). Al crearse por primera vez siembra los datos
     *  con SeedData.populate en un hilo de fondo propio. */
    public static BoticariaDatabase getInstance(Context context) {
        if (instance == null) {
            synchronized (BoticariaDatabase.class) {
                if (instance == null) {
                    Context appContext = context.getApplicationContext() != null
                            ? context.getApplicationContext()
                            : context;
                    instance = Room.databaseBuilder(appContext, BoticariaDatabase.class, NAME)
                            .addCallback(new RoomDatabase.Callback() {
                                @Override
                                public void onCreate(@NonNull SupportSQLiteDatabase db) {
                                    super.onCreate(db);
                                    SEED_EXECUTOR.execute(() -> SeedData.populate(
                                            getInstance(appContext),
                                            new PasswordHasher(),
                                            System.currentTimeMillis()
                                    ));
                                }
                            })
                            .build();
                }
            }
        }
        return instance;
    }

    /** Para pruebas: base en memoria y sin semilla. */
    public static BoticariaDatabase inMemory(Context context) {
        Context appContext = context.getApplicationContext() != null
                ? context.getApplicationContext()
                : context;
        return Room.inMemoryDatabaseBuilder(appContext, BoticariaDatabase.class)
                .allowMainThreadQueries()
                .build();
    }
}
