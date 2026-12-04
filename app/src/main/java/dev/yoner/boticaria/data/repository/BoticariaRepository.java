package dev.yoner.boticaria.data.repository;

import android.content.Context;
import android.util.Log;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import dev.yoner.boticaria.data.local.BoticariaDao;
import dev.yoner.boticaria.data.local.BoticariaDatabase;
import dev.yoner.boticaria.data.model.DeliveryDriver;
import dev.yoner.boticaria.data.model.Order;
import dev.yoner.boticaria.data.model.OrderItem;
import dev.yoner.boticaria.data.model.Prescription;
import dev.yoner.boticaria.data.model.Product;
import dev.yoner.boticaria.data.model.User;
import dev.yoner.boticaria.data.remote.BoticariaApi;
import dev.yoner.boticaria.data.remote.NetworkMonitor;
import dev.yoner.boticaria.data.remote.RetrofitClient;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;

import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;
import com.google.firebase.firestore.QueryDocumentSnapshot;
import com.google.firebase.firestore.WriteBatch;
import com.google.firebase.storage.FirebaseStorage;
import com.google.firebase.storage.StorageReference;

import java.io.File;

public class BoticariaRepository {

    private static final String TAG = "BoticariaRepository";

    // Sesión de usuario compartida de manera estática entre ViewModels
    private static User loggedInUser = null;

    public static User getLoggedInUser() { return loggedInUser; }
    public static void setLoggedInUser(User user) { loggedInUser = user; }

    private final BoticariaDao boticariaDao;
    private final BoticariaApi boticariaApi;
    private final ExecutorService executor;
    private final NetworkMonitor networkMonitor;
    private final Context context;
    private final FirebaseFirestore firestore;
    private final FirebaseStorage storage;

    // Listeners en tiempo real de Firestore (para limpiarlos al cerrar sesión)
    private ListenerRegistration userListener;
    private ListenerRegistration productsListener;
    private ListenerRegistration ordersListener;
    private ListenerRegistration prescriptionsListener;

    // LiveData para propagar cambios del usuario desde Firestore al ViewModel
    private final MutableLiveData<User> firestoreUserLiveData = new MutableLiveData<>();

    public BoticariaRepository(Context context) {
        this.context = context.getApplicationContext();
        BoticariaDatabase db = BoticariaDatabase.getDatabase(context);
        this.boticariaDao = db.boticariaDao();
        this.boticariaApi = RetrofitClient.getApi();
        this.executor = BoticariaDatabase.databaseWriteExecutor;
        this.networkMonitor = NetworkMonitor.getInstance(context);
        this.firestore = FirebaseFirestore.getInstance();
        this.storage = FirebaseStorage.getInstance();

        // Escuchar cambios de red para sincronizar automáticamente
        this.networkMonitor.observeForever(isOnline -> {
            if (isOnline != null && isOnline) {
                Log.d(TAG, "Conexión detectada. Iniciando autosincronización...");
                syncPendingData();
            }
        });

        // Iniciar listener de productos en tiempo real (siempre activo)
        startProductsRealtimeListener();
    }

    // ──────────────────────────────────────────────────────────
    //  LISTENER EN TIEMPO REAL: Productos
    //  Cuando alguien cambia un precio o nombre en Firestore,
    //  se actualiza Room automáticamente y Room notifica la UI.
    // ──────────────────────────────────────────────────────────
    private void startProductsRealtimeListener() {
        if (productsListener != null) return; // ya está activo

        productsListener = firestore.collection("products")
            .addSnapshotListener((snapshots, error) -> {
                if (error != null) {
                    Log.w(TAG, "Error en listener de productos: " + error.getMessage());
                    return;
                }
                if (snapshots == null || snapshots.isEmpty()) return;

                executor.execute(() -> {
                    for (QueryDocumentSnapshot doc : snapshots) {
                        try {
                            String name        = doc.getString("name");
                            String description = doc.getString("description");
                            Double price       = doc.getDouble("price");
                            String imageRes    = doc.getString("imageRes");
                            String category    = doc.getString("category");
                            Boolean reqPres    = doc.getBoolean("requiresPrescription");

                            if (name == null || price == null) continue;

                            Product p = new Product(
                                name,
                                description != null ? description : "",
                                price,
                                imageRes != null ? imageRes : "",
                                category != null ? category : "Medicamentos",
                                reqPres != null && reqPres
                            );
                            // Usar el ID del documento si existe como número
                            if (doc.getLong("id") != null) {
                                p.setId(doc.getLong("id").intValue());
                            }
                            boticariaDao.insertProduct(p);
                            Log.d(TAG, "[RT] Producto actualizado desde Firestore: " + name);
                        } catch (Exception e) {
                            Log.e(TAG, "Error al procesar producto de Firestore: " + e.getMessage());
                        }
                    }
                });
            });
    }

    // ──────────────────────────────────────────────────────────
    //  LISTENER EN TIEMPO REAL: Usuario logueado
    //  Cuando alguien cambia dirección/nombre/teléfono en
    //  Firestore, se actualiza el perfil al instante.
    // ──────────────────────────────────────────────────────────
    public void startUserRealtimeListener(String email, int userId) {
        stopUserListener(); // limpiar el anterior si existe

        // ESTRATEGIA: intentamos escuchar el documento por EMAIL (esquema nuevo).
        // Si ese documento no existe, buscamos por el campo "email" dentro de la colección
        // (que cubre documentos con ID numérico como users/1 que tienen email:"usuario@example.com").
        // De esta forma, cualquier cambio en el documento de Firebase llega a la app en tiempo real.

        userListener = firestore.collection("users")
            .document(email)
            .addSnapshotListener((snapshot, error) -> {
                if (error != null) {
                    Log.w(TAG, "Error en listener de usuario (email-key): " + error.getMessage());
                    return;
                }
                if (snapshot != null && snapshot.exists()) {
                    // ✅ Documento encontrado con clave por email (esquema nuevo)
                    applyUserSnapshot(snapshot, userId);
                } else {
                    // El documento users/email no existe todavía.
                    // Buscar el documento real con una query por el campo "email"
                    // (esto cubre el caso users/1 que tiene email:"usuario@example.com")
                    Log.d(TAG, "users/" + email + " no existe. Buscando por campo email en la colección...");
                    startLegacyUserListener(email, userId);
                }
            });
    }

    /**
     * Listener de respaldo para usuarios cuyo documento en Firestore tiene como ID
     * su número (ej. "1") en lugar de su email. Escucha en tiempo real usando
     * una query por el campo "email", así cualquier cambio hecho en la consola
     * de Firebase llega instantáneamente a la app.
     */
    private ListenerRegistration legacyUserListener = null;

    private void startLegacyUserListener(String email, int userId) {
        // Evitar múltiples instancias del listener de respaldo
        if (legacyUserListener != null) {
            legacyUserListener.remove();
            legacyUserListener = null;
        }

        legacyUserListener = firestore.collection("users")
            .whereEqualTo("email", email)
            .addSnapshotListener((snapshots, error) -> {
                if (error != null) {
                    Log.w(TAG, "Error en listener de usuario (legacy): " + error.getMessage());
                    return;
                }
                if (snapshots == null || snapshots.isEmpty()) {
                    Log.w(TAG, "Usuario con email " + email + " no encontrado en Firestore.");
                    return;
                }

                DocumentSnapshot doc = snapshots.getDocuments().get(0);
                Log.d(TAG, "[RT-Legacy] Cambio detectado en documento legado: " + doc.getId());
                applyUserSnapshot(doc, userId);

                // Migrar automáticamente al nuevo esquema (email como ID de documento)
                // para que en el futuro el listener principal funcione directamente.
                java.util.Map<String, Object> data = doc.getData();
                if (data != null) {
                    data.put("email", email);
                    firestore.collection("users")
                        .document(email)
                        .set(data)
                        .addOnSuccessListener(v -> {
                            Log.d(TAG, "✅ Usuario migrado a email-key: users/" + email);
                            // Ahora que el documento existe por email, el listener
                            // principal lo detectará automáticamente en la próxima actualización.
                        })
                        .addOnFailureListener(e ->
                            Log.e(TAG, "Error migrando usuario: " + e.getMessage()));
                }
            });
    }


    private void applyUserSnapshot(com.google.firebase.firestore.DocumentSnapshot snapshot, int userId) {
        String name    = snapshot.getString("name");
        String dbEmail = snapshot.getString("email");
        String password= snapshot.getString("password");
        String phone   = snapshot.getString("phone");
        String address = snapshot.getString("address");

        if (name == null || dbEmail == null) return;

        User updatedUser = new User(
            name,
            dbEmail,
            password != null ? password : "",
            phone != null ? phone : "",
            address != null ? address : ""
        );
        updatedUser.setId(userId);

        // Actualizar en Room
        executor.execute(() -> boticariaDao.insertUser(updatedUser));

        // Propagar al ViewModel via LiveData
        setLoggedInUser(updatedUser);
        firestoreUserLiveData.postValue(updatedUser);
        Log.d(TAG, "[RT] Perfil de usuario actualizado desde Firestore.");
    }

    public LiveData<User> getFirestoreUserLiveData() {
        return firestoreUserLiveData;
    }

    // ──────────────────────────────────────────────────────────
    //  LISTENER EN TIEMPO REAL: Pedidos del usuario
    //  Cuando el estado de un pedido cambia en Firestore
    //  (e.g. "Pendiente" → "En camino"), se actualiza en Room.
    // ──────────────────────────────────────────────────────────
    public void startOrdersRealtimeListener(String email, int userId) {
        stopOrdersListener();

        // Escuchar pedidos propios: busca tanto por userEmail (nuevo esquema)
        // como por userId (esquema antiguo, sin userEmail)
        ordersListener = firestore.collection("orders")
            .whereEqualTo("userEmail", email)
            .addSnapshotListener((snapshots, error) -> {
                if (error != null) {
                    Log.w(TAG, "Error en listener de pedidos (email): " + error.getMessage());
                    return;
                }
                if (snapshots != null) {
                    executor.execute(() -> {
                        for (QueryDocumentSnapshot doc : snapshots) {
                            processOrderDocument(doc, userId);
                        }
                    });
                }
            });

        // También escuchar pedidos con el userId numérico (esquema antiguo sin userEmail)
        firestore.collection("orders")
            .whereEqualTo("userId", userId)
            .addSnapshotListener((snapshots, error) -> {
                if (error != null) {
                    Log.w(TAG, "Error en listener de pedidos (userId): " + error.getMessage());
                    return;
                }
                if (snapshots != null) {
                    executor.execute(() -> {
                        for (QueryDocumentSnapshot doc : snapshots) {
                            // Solo procesar si no tiene userEmail (esquema antiguo)
                            if (doc.getString("userEmail") == null || doc.getString("userEmail").isEmpty()) {
                                processOrderDocument(doc, userId);
                            }
                        }
                    });
                }
            });
    }

    private void processOrderDocument(QueryDocumentSnapshot doc, int userId) {
        try {
            int id             = doc.getLong("id") != null ? doc.getLong("id").intValue() : 0;
            int driverId       = doc.getLong("deliveryDriverId") != null ? doc.getLong("deliveryDriverId").intValue() : 0;
            int prescriptionId = doc.getLong("prescriptionId") != null ? doc.getLong("prescriptionId").intValue() : 0;
            double totalPrice  = doc.getDouble("totalPrice") != null ? doc.getDouble("totalPrice") : 0.0;
            String address     = doc.getString("address");
            String status      = doc.getString("status");
            String createdAt   = doc.getString("createdAt");
            String paymentMethod = doc.getString("paymentMethod");
            String couponCode  = doc.getString("couponCode");
            double discount    = doc.getDouble("discount") != null ? doc.getDouble("discount") : 0.0;

            Order order = new Order(userId, driverId, prescriptionId, totalPrice,
                address, status != null ? status : "Pendiente", createdAt, true,
                paymentMethod != null ? paymentMethod : "Tarjeta", couponCode, discount);
            order.setId(id);
            boticariaDao.insertOrder(order);
            Log.d(TAG, "[RT] Pedido #" + id + " actualizado desde Firestore. Estado: " + status);
        } catch (Exception e) {
            Log.e(TAG, "Error al procesar pedido de Firestore: " + e.getMessage());
        }
    }

    // ──────────────────────────────────────────────────────────
    //  LIMPIEZA DE LISTENERS (llamar al cerrar sesión)
    // ──────────────────────────────────────────────────────────
    public void removeListeners() {
        stopUserListener();
        stopOrdersListener();
        stopPrescriptionsListener();
        // El listener de productos se mantiene; se podría limpiar si la app se cierra
        if (productsListener != null) {
            productsListener.remove();
            productsListener = null;
        }
        Log.d(TAG, "Todos los listeners de Firestore han sido eliminados.");
    }

    private void stopUserListener() {
        if (userListener != null) {
            userListener.remove();
            userListener = null;
        }
        if (legacyUserListener != null) {
            legacyUserListener.remove();
            legacyUserListener = null;
        }
    }

    private void stopOrdersListener() {
        if (ordersListener != null) {
            ordersListener.remove();
            ordersListener = null;
        }
    }

    public void startPrescriptionsRealtimeListener(String email, int userId) {
        stopPrescriptionsListener();

        // Escuchar recetas por userEmail (nuevo esquema)
        prescriptionsListener = firestore.collection("prescriptions")
            .whereEqualTo("userEmail", email)
            .addSnapshotListener((snapshots, error) -> {
                if (error != null) {
                    Log.w(TAG, "Error en listener de recetas (email): " + error.getMessage());
                    return;
                }
                if (snapshots != null) {
                    executor.execute(() -> {
                        for (QueryDocumentSnapshot doc : snapshots) {
                            processPrescriptionDocument(doc, userId);
                        }
                    });
                }
            });

        // También escuchar recetas con userId numérico (esquema antiguo sin userEmail)
        firestore.collection("prescriptions")
            .whereEqualTo("userId", userId)
            .addSnapshotListener((snapshots, error) -> {
                if (error != null) {
                    Log.w(TAG, "Error en listener de recetas (userId): " + error.getMessage());
                    return;
                }
                if (snapshots != null) {
                    executor.execute(() -> {
                        for (QueryDocumentSnapshot doc : snapshots) {
                            // Solo procesar si no tiene userEmail (esquema antiguo)
                            if (doc.getString("userEmail") == null || doc.getString("userEmail").isEmpty()) {
                                processPrescriptionDocument(doc, userId);
                            }
                        }
                    });
                }
            });
    }

    private void processPrescriptionDocument(QueryDocumentSnapshot doc, int userId) {
        try {
            int id             = doc.getLong("id") != null ? doc.getLong("id").intValue() : 0;
            String imageUrl    = doc.getString("imageUrl");
            String notes       = doc.getString("notes");
            String status      = doc.getString("status");
            String uploadDate  = doc.getString("uploadDate");
            boolean consent    = doc.getBoolean("consentAccepted") != null ? doc.getBoolean("consentAccepted") : true;

            Prescription prescription = new Prescription(userId, imageUrl, notes,
                status != null ? status : "Aprobada", uploadDate, consent);
            prescription.setId(id);
            boticariaDao.insertPrescription(prescription);
            Log.d(TAG, "[RT] Receta #" + id + " actualizada desde Firestore. Estado: " + status);
        } catch (Exception e) {
            Log.e(TAG, "Error al procesar receta de Firestore: " + e.getMessage());
        }
    }

    private void stopPrescriptionsListener() {
        if (prescriptionsListener != null) {
            prescriptionsListener.remove();
            prescriptionsListener = null;
        }
    }

    // --- PRODUCTOS ---
    public LiveData<List<Product>> getAllProducts() {
        return boticariaDao.getAllProducts();
    }

    // --- DOMICILIARIOS ---
    public LiveData<List<DeliveryDriver>> getAllDrivers() {
        return boticariaDao.getAllDrivers();
    }

    // --- AUTENTICACIÓN ---
    public interface AuthCallback {
        void onSuccess(User user);
        void onError(String message);
    }

    public void registerUser(String name, String email, String password, String phone, String address, AuthCallback callback) {
        executor.execute(() -> {
            User existing = boticariaDao.getUserByEmail(email);
            if (existing != null) {
                callback.onError("El correo ya está registrado.");
                return;
            }

            User user = new User(name, email, password, phone, address);
            long id = boticariaDao.insertUser(user);
            user.setId((int) id);

            if (networkMonitor.isOnline()) {
                java.util.Map<String, Object> userMap = new java.util.HashMap<>();
                userMap.put("id", user.getId());
                userMap.put("name", user.getName());
                userMap.put("email", user.getEmail());
                userMap.put("password", user.getPassword());
                userMap.put("phone", user.getPhone());
                userMap.put("address", user.getAddress());

                firestore.collection("users")
                    .document(user.getEmail())
                    .set(userMap)
                    .addOnSuccessListener(aVoid -> Log.d(TAG, "Registro sincronizado en Firestore exitosamente."))
                    .addOnFailureListener(e -> Log.e(TAG, "Error al registrar en Firestore: " + e.getMessage(), e));
            }

            // Iniciar listeners en tiempo real para el nuevo usuario
            startUserRealtimeListener(user.getEmail(), user.getId());
            startOrdersRealtimeListener(user.getEmail(), user.getId());
            startPrescriptionsRealtimeListener(user.getEmail(), user.getId());

            callback.onSuccess(user);
        });
    }

    /** Callback para la actualización de perfil. true = guardado en Firestore, false = solo local */
    public interface UpdateProfileCallback {
        void onResult(boolean savedToCloud);
    }

    /** Actualiza el perfil del usuario en Room y en Firestore. */
    public void updateUserProfile(User user, UpdateProfileCallback callback) {
        // 1. Guardar en Room de inmediato
        executor.execute(() -> boticariaDao.insertUser(user));

        // 2. Intentar guardar en Firestore si hay conexión
        if (networkMonitor.isOnline()) {
            java.util.Map<String, Object> userMap = new java.util.HashMap<>();
            userMap.put("id",       user.getId());
            userMap.put("name",     user.getName());
            userMap.put("email",    user.getEmail());
            userMap.put("password", user.getPassword());
            userMap.put("phone",    user.getPhone());
            userMap.put("address",  user.getAddress());

            firestore.collection("users")
                .document(user.getEmail())
                .set(userMap)
                .addOnSuccessListener(aVoid -> {
                    Log.d(TAG, "Perfil de usuario actualizado en Firestore.");
                    if (callback != null) callback.onResult(true);
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Error al actualizar perfil en Firestore: " + e.getMessage(), e);
                    if (callback != null) callback.onResult(false);
                });
        } else {
            Log.d(TAG, "Perfil guardado solo localmente (offline).");
            if (callback != null) callback.onResult(false);
        }
    }

    public void loginUser(String email, String password, AuthCallback callback) {

        if (networkMonitor.isOnline()) {
            firestore.collection("users")
                .whereEqualTo("email", email)
                .get()
                .addOnCompleteListener(task -> {
                    if (task.isSuccessful() && task.getResult() != null && !task.getResult().isEmpty()) {
                        DocumentSnapshot doc = task.getResult().getDocuments().get(0);
                        String dbPassword = doc.getString("password");
                        if (password.equals(dbPassword)) {
                            int id      = doc.getLong("id") != null ? doc.getLong("id").intValue() : 0;
                            String name = doc.getString("name");
                            String phone= doc.getString("phone");
                            String addr = doc.getString("address");
                            User user   = new User(name, email, password, phone, addr);
                            user.setId(id);

                            executor.execute(() -> {
                                User localUser = boticariaDao.getUserByEmail(email);
                                if (localUser == null) {
                                    user.setId(0); // Forzar auto-generación de ID local en Room para evitar colisiones
                                    long newId = boticariaDao.insertUser(user);
                                    user.setId((int) newId);
                                } else {
                                    user.setId(localUser.getId());
                                    boticariaDao.insertUser(user);
                                }
                                // Iniciar listeners en tiempo real para este usuario
                                // (después de saber el ID real asignado localmente)
                                startUserRealtimeListener(user.getEmail(), user.getId());
                                startOrdersRealtimeListener(user.getEmail(), user.getId());
                                startPrescriptionsRealtimeListener(user.getEmail(), user.getId());

                                // Notificar éxito una vez los listeners están activos
                                callback.onSuccess(user);
                            });
                        } else {
                            callback.onError("Correo o contraseña incorrectos.");
                        }
                    } else {
                        Log.w(TAG, "Usuario no encontrado en Firestore online, intentando local...");
                        loginLocal(email, password, callback);
                    }
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Error al iniciar sesión en Firestore: " + e.getMessage(), e);
                    loginLocal(email, password, callback);
                });
        } else {
            loginLocal(email, password, callback);
        }
    }

    private void loginLocal(String email, String password, AuthCallback callback) {
        executor.execute(() -> {
            User user = boticariaDao.login(email, password);
            if (user != null) {
                // Iniciar listeners en tiempo real también en modo offline/local (se activarán cuando haya red)
                startUserRealtimeListener(user.getEmail(), user.getId());
                startOrdersRealtimeListener(user.getEmail(), user.getId());
                startPrescriptionsRealtimeListener(user.getEmail(), user.getId());
                callback.onSuccess(user);
            } else {
                callback.onError("Correo o contraseña incorrectos.");
            }
        });
    }

    // --- RECETAS MÉDICAS ---
    public interface PrescriptionCallback {
        void onSuccess(Prescription prescription);
    }

    public void uploadPrescription(int userId, String imagePath, String notes, String date, PrescriptionCallback callback) {
        executor.execute(() -> {
            // Guardar primero en Room con la ruta local como placeholder
            Prescription prescription = new Prescription(userId, imagePath, notes, "Subida", date, true);
            long id = boticariaDao.insertPrescription(prescription);
            prescription.setId((int) id);

            // Obtener email del usuario
            String email;
            User loggedIn = getLoggedInUser();
            if (loggedIn != null && loggedIn.getId() == userId) {
                email = loggedIn.getEmail();
            } else {
                User dbUser = boticariaDao.getUserByIdSync(userId);
                email = dbUser != null ? dbUser.getEmail() : "";
            }

            final String userEmail = email;
            final String docId = userEmail + "_" + prescription.getId();

            // Notificar éxito inmediato con ruta local (se actualiza luego con URL de Storage)
            callback.onSuccess(prescription);

            if (!networkMonitor.isOnline()) {
                Log.d(TAG, "Sin conexión. Receta guardada localmente, se sincronizará al reconectarse.");
                return;
            }

            // Si hay imagen local, subirla a Firebase Storage
            File imageFile = new File(imagePath);
            if (imageFile.exists()) {
                // Ruta en Storage: prescriptions/{email}/{docId}.jpg
                StorageReference storageRef = storage.getReference()
                    .child("prescriptions")
                    .child(userEmail)
                    .child(docId + ".jpg");

                storageRef.putFile(android.net.Uri.fromFile(imageFile))
                    .addOnSuccessListener(taskSnapshot -> {
                        // Obtener la URL pública de descarga permanente
                        storageRef.getDownloadUrl().addOnSuccessListener(downloadUri -> {
                            String downloadUrl = downloadUri.toString();
                            Log.d(TAG, "✅ Imagen subida a Firebase Storage: " + downloadUrl);

                            // Actualizar la receta en Room con la URL permanente
                            executor.execute(() -> {
                                prescription.setImageUrl(downloadUrl);
                                prescription.setStatus("Aprobada");
                                boticariaDao.insertPrescription(prescription);
                            });

                            // Guardar en Firestore con la URL permanente
                            saveToFirestore(docId, prescription, userEmail, downloadUrl);
                        });
                    })
                    .addOnFailureListener(e -> {
                        Log.e(TAG, "Error subiendo imagen a Firebase Storage: " + e.getMessage(), e);
                        // Aún así guardamos el registro en Firestore con la ruta local
                        saveToFirestore(docId, prescription, userEmail, imagePath);
                    });
            } else {
                // No hay imagen local — guardar en Firestore solo con los metadatos
                saveToFirestore(docId, prescription, userEmail, imagePath);
            }
        });
    }

    private void saveToFirestore(String docId, Prescription prescription, String userEmail, String imageUrl) {
        java.util.Map<String, Object> presMap = new java.util.HashMap<>();
        presMap.put("id", prescription.getId());
        presMap.put("userId", prescription.getUserId());
        presMap.put("userEmail", userEmail);
        presMap.put("imageUrl", imageUrl);
        presMap.put("notes", prescription.getNotes());
        presMap.put("status", "Aprobada");
        presMap.put("uploadDate", prescription.getUploadDate());
        presMap.put("consentAccepted", true);

        firestore.collection("prescriptions")
            .document(docId)
            .set(presMap)
            .addOnSuccessListener(aVoid -> Log.d(TAG, "Receta " + docId + " sincronizada en Firestore."))
            .addOnFailureListener(e -> Log.e(TAG, "Error subiendo receta a Firestore: " + e.getMessage(), e));
    }

    public void deletePrescription(Prescription prescription, Runnable onSuccess) {
        executor.execute(() -> {
            // 1. Eliminar de Room
            boticariaDao.deletePrescription(prescription);

            // 2. Eliminar de Firestore si está online
            if (networkMonitor.isOnline()) {
                String email = "";
                User loggedIn = getLoggedInUser();
                if (loggedIn != null && loggedIn.getId() == prescription.getUserId()) {
                    email = loggedIn.getEmail();
                } else {
                    User dbUser = boticariaDao.getUserByIdSync(prescription.getUserId());
                    if (dbUser != null) {
                        email = dbUser.getEmail();
                    }
                }
                String docId = email + "_" + prescription.getId();

                firestore.collection("prescriptions")
                    .document(docId)
                    .delete()
                    .addOnSuccessListener(aVoid -> Log.d(TAG, "Receta " + docId + " eliminada de Firestore."))
                    .addOnFailureListener(e -> Log.e(TAG, "Error al eliminar receta de Firestore: " + e.getMessage()));
            }

            if (onSuccess != null) {
                onSuccess.run();
            }
        });
    }

    public LiveData<List<Prescription>> getPrescriptionsForUser(int userId) {
        return boticariaDao.getPrescriptionsForUser(userId);
    }

    // --- PEDIDOS ---
    public interface OrderCallback {
        void onSuccess(Order order);
    }

    private void syncOrderToFirestore(Order order, List<OrderItem> items) {
        java.util.Map<String, Object> orderMap = new java.util.HashMap<>();
        orderMap.put("id", order.getId());
        orderMap.put("userId", order.getUserId());

        // Obtener el correo del usuario síncronamente desde Room para evitar colisión de IDs en Firestore
        String email = "";
        User loggedIn = getLoggedInUser();
        if (loggedIn != null && loggedIn.getId() == order.getUserId()) {
            email = loggedIn.getEmail();
        } else {
            User dbUser = boticariaDao.getUserByIdSync(order.getUserId());
            if (dbUser != null) {
                email = dbUser.getEmail();
            }
        }
        orderMap.put("userEmail", email);

        orderMap.put("deliveryDriverId", order.getDeliveryDriverId());
        orderMap.put("prescriptionId", order.getPrescriptionId());
        orderMap.put("totalPrice", order.getTotalPrice());
        orderMap.put("address", order.getAddress());
        orderMap.put("status", "Preparando");
        orderMap.put("createdAt", order.getCreatedAt());
        orderMap.put("paymentMethod", order.getPaymentMethod() != null ? order.getPaymentMethod() : "Tarjeta");
        orderMap.put("couponCode", order.getCouponCode());
        orderMap.put("discount", order.getDiscount());

        firestore.collection("orders")
            .document(String.valueOf(order.getId()))
            .set(orderMap)
            .addOnSuccessListener(aVoid -> {
                Log.d(TAG, "Orden " + order.getId() + " guardada en Firestore. Sincronizando items...");
                WriteBatch batch = firestore.batch();
                for (OrderItem item : items) {
                    java.util.Map<String, Object> itemMap = new java.util.HashMap<>();
                    itemMap.put("id", item.getId());
                    itemMap.put("orderId", item.getOrderId());
                    itemMap.put("productId", item.getProductId());
                    itemMap.put("quantity", item.getQuantity());
                    itemMap.put("price", item.getPrice());

                    DocumentReference itemRef = firestore.collection("orders")
                        .document(String.valueOf(order.getId()))
                        .collection("items")
                        .document(String.valueOf(item.getId()));
                    batch.set(itemRef, itemMap);
                }
                batch.commit()
                    .addOnSuccessListener(aVoid2 -> {
                        Log.d(TAG, "Items del pedido " + order.getId() + " sincronizados en Firestore.");
                        executor.execute(() -> {
                            order.setSynced(true);
                            order.setStatus("Preparando");
                            boticariaDao.updateOrder(order);
                        });
                    })
                    .addOnFailureListener(e -> Log.e(TAG, "Error al subir items de orden a Firestore: " + e.getMessage(), e));
            })
            .addOnFailureListener(e -> Log.e(TAG, "Error al subir orden a Firestore: " + e.getMessage(), e));
    }

    public void placeOrder(int userId, int driverId, int prescriptionId, double total, String address, List<OrderItem> items, String date,
                           String paymentMethod, String couponCode, double discount, OrderCallback callback) {
        executor.execute(() -> {
            boolean isOnline = networkMonitor.isOnline();
            Order order = new Order(userId, driverId, prescriptionId, total, address, "Pendiente", date, false,
                    paymentMethod, couponCode, discount);
            long orderId = boticariaDao.insertOrder(order);
            order.setId((int) orderId);

            for (OrderItem item : items) {
                item.setOrderId((int) orderId);
                boticariaDao.insertOrderItem(item);
            }

            if (isOnline) {
                List<OrderItem> savedItems = boticariaDao.getItemsForOrder((int) orderId);
                syncOrderToFirestore(order, savedItems);
            } else {
                Log.d(TAG, "Pedido " + orderId + " guardado localmente (Offline).");
            }

            callback.onSuccess(order);
        });
    }

    public LiveData<List<Order>> getOrdersForUser(int userId) {
        return boticariaDao.getOrdersForUser(userId);
    }

    public LiveData<Order> getOrderById(int orderId) {
        return boticariaDao.getOrderById(orderId);
    }

    // --- SINCRONIZACIÓN EN SEGUNDO PLANO / AL VOLVER A CONECTARSE ---
    public void syncPendingData() {
        executor.execute(() -> {
            if (!networkMonitor.isOnline()) {
                Log.d(TAG, "Intento de sincronización cancelado: el dispositivo está offline.");
                return;
            }

            List<Order> unsyncedOrders = boticariaDao.getUnsyncedOrders();
            if (unsyncedOrders == null || unsyncedOrders.isEmpty()) {
                Log.d(TAG, "No hay pedidos pendientes por sincronizar.");
                return;
            }

            Log.d(TAG, "Sincronizando " + unsyncedOrders.size() + " pedidos pendientes con Firestore...");
            for (Order order : unsyncedOrders) {
                List<OrderItem> savedItems = boticariaDao.getItemsForOrder(order.getId());
                syncOrderToFirestore(order, savedItems);
            }
        });
    }
}
