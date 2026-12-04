package dev.yoner.boticaria.data.local;

import android.content.Context;

import androidx.annotation.NonNull;
import androidx.room.Database;
import androidx.room.Room;
import androidx.room.RoomDatabase;
import androidx.room.migration.Migration;
import androidx.sqlite.db.SupportSQLiteDatabase;

import dev.yoner.boticaria.data.model.DeliveryDriver;
import dev.yoner.boticaria.data.model.Order;
import dev.yoner.boticaria.data.model.OrderItem;
import dev.yoner.boticaria.data.model.Prescription;
import dev.yoner.boticaria.data.model.Product;
import dev.yoner.boticaria.data.model.User;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

@Database(entities = {Product.class, User.class, Order.class, OrderItem.class, DeliveryDriver.class, Prescription.class}, version = 4, exportSchema = false)
public abstract class BoticariaDatabase extends RoomDatabase {

    public abstract BoticariaDao boticariaDao();

    private static volatile BoticariaDatabase INSTANCE;
    private static final int NUMBER_OF_THREADS = 4;
    public static final ExecutorService databaseWriteExecutor = Executors.newFixedThreadPool(NUMBER_OF_THREADS);

    // Migración v1 → v2: agregar columnas de vehículo y edad al domiciliario
    static final Migration MIGRATION_1_2 = new Migration(1, 2) {
        @Override
        public void migrate(@NonNull SupportSQLiteDatabase database) {
            database.execSQL("ALTER TABLE delivery_drivers ADD COLUMN age INTEGER NOT NULL DEFAULT 0");
            database.execSQL("ALTER TABLE delivery_drivers ADD COLUMN vehiclePlate TEXT NOT NULL DEFAULT ''");
            database.execSQL("ALTER TABLE delivery_drivers ADD COLUMN vehicleType TEXT NOT NULL DEFAULT 'Moto'");
        }
    };

    // Migración v2 → v3: agregar campos de pago y cupón a orders
    static final Migration MIGRATION_2_3 = new Migration(2, 3) {
        @Override
        public void migrate(@NonNull SupportSQLiteDatabase database) {
            database.execSQL("ALTER TABLE orders ADD COLUMN paymentMethod TEXT NOT NULL DEFAULT 'Tarjeta'");
            database.execSQL("ALTER TABLE orders ADD COLUMN couponCode TEXT");
            database.execSQL("ALTER TABLE orders ADD COLUMN discount REAL NOT NULL DEFAULT 0.0");
        }
    };

    // Migración v3 → v4: agregar campo de consentimiento legal a prescriptions
    static final Migration MIGRATION_3_4 = new Migration(3, 4) {
        @Override
        public void migrate(@NonNull SupportSQLiteDatabase database) {
            database.execSQL("ALTER TABLE prescriptions ADD COLUMN consentAccepted INTEGER NOT NULL DEFAULT 1");
        }
    };

    public static BoticariaDatabase getDatabase(final Context context) {
        if (INSTANCE == null) {
            synchronized (BoticariaDatabase.class) {
                if (INSTANCE == null) {
                    INSTANCE = Room.databaseBuilder(context.getApplicationContext(),
                                    BoticariaDatabase.class, "boticaria.db")
                            .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4)
                            .addCallback(sRoomDatabaseCallback)
                            .build();
                }
            }
        }
        return INSTANCE;
    }

    private static final RoomDatabase.Callback sRoomDatabaseCallback = new RoomDatabase.Callback() {
        @Override
        public void onCreate(@NonNull SupportSQLiteDatabase db) {
            super.onCreate(db);

            databaseWriteExecutor.execute(() -> {
                BoticariaDao dao = INSTANCE.boticariaDao();

                // Pre-poblar Productos
                List<Product> products = new ArrayList<>();
                products.add(new Product("Acetaminofén 500mg (10 Tab)", "Analgésico y antipirético para aliviar el dolor y la fiebre.", 1500.0, "ic_acetaminophen", "Medicamentos", false));
                products.add(new Product("Amoxicilina 500mg (10 Cap)", "Antibiótico bactericida de amplio espectro. REQUIERE FÓRMULA MÉDICA.", 8000.0, "ic_amoxicillin", "Medicamentos", true));
                products.add(new Product("Loratadina 10mg (10 Tab)", "Antihistamínico para el alivio de alergias y rinitis.", 2500.0, "ic_loratadine", "Medicamentos", false));
                products.add(new Product("Ibuprofeno 400mg (10 Tab)", "Antiinflamatorio no esteroideo indicado para dolores musculares y articulares.", 3200.0, "ic_ibuprofen", "Medicamentos", false));
                products.add(new Product("Omeprazol 20mg (10 Cap)", "Inhibidor de la bomba de protones indicado para la gastritis y reflujo.", 4000.0, "ic_omeprazole", "Medicamentos", false));
                products.add(new Product("Losartán 50mg (30 Tab)", "Antihipertensivo indicado para el tratamiento de la hipertensión arterial. REQUIERE FÓRMULA MÉDICA.", 6500.0, "ic_losartan", "Medicamentos", true));
                products.add(new Product("Crema dental con flúor (100 ml)", "Limpieza diaria y protección contra la caries.", 12500.0, "ic_toothpaste", "Cuidado Personal", false));
                products.add(new Product("Champú anticaspa (400 ml)", "Limpia el cuero cabelludo y controla la caspa.", 18900.0, "ic_shampoo", "Cuidado Personal", false));
                products.add(new Product("Protector solar FPS 50 (60 ml)", "Protección solar facial de toque seco para uso diario.", 42000.0, "ic_sunscreen", "Cuidado Personal", false));
                products.add(new Product("Pañales etapa 3 (30 und)", "Pañales de alta absorción para bebés de 6 a 10 kg.", 35000.0, "ic_diapers", "Bebés", false));
                products.add(new Product("Fórmula infantil etapa 1 (400 g)", "Fórmula de inicio para lactantes de 0 a 6 meses.", 85000.0, "ic_baby_milk", "Bebés", false));
                products.add(new Product("Vitamina C 1 g efervescente (10 tab)", "Suplemento de vitamina C en tabletas efervescentes.", 15200.0, "ic_vitamin_c", "Bienestar", false));
                dao.insertProducts(products);

                // Pre-poblar Domiciliarios con datos completos
                List<DeliveryDriver> drivers = new ArrayList<>();
                drivers.add(new DeliveryDriver("Carlos Mendoza",  "300 000 0001", 4.8f, "Disponible", "ic_driver_1", 28, "ABC 123", "Motocicleta"));
                drivers.add(new DeliveryDriver("Diana Guerrero",  "300 000 0002", 4.9f, "Disponible", "ic_driver_2", 31, "XYZ 456", "Motocicleta"));
                drivers.add(new DeliveryDriver("Julián Estrada",  "300 000 0003", 4.7f, "Disponible", "ic_driver_3", 25, "DEF 789", "Bicicleta Eléctrica"));
                drivers.add(new DeliveryDriver("Marta Rincón",    "300 000 0004", 4.9f, "Disponible", "ic_driver_4", 34, "GHI 321", "Motocicleta"));
                dao.insertDrivers(drivers);
            });
        }
    };
}
