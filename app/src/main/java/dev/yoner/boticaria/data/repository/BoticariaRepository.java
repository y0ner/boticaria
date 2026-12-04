package dev.yoner.boticaria.data.repository;

import android.database.sqlite.SQLiteConstraintException;
import android.os.Looper;

import androidx.annotation.StringRes;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.Transformations;

import dev.yoner.boticaria.R;
import dev.yoner.boticaria.data.local.BoticariaDatabase;
import dev.yoner.boticaria.data.local.SeedData;
import dev.yoner.boticaria.data.model.DeliveryDriver;
import dev.yoner.boticaria.data.model.Order;
import dev.yoner.boticaria.data.model.OrderItem;
import dev.yoner.boticaria.data.model.Prescription;
import dev.yoner.boticaria.data.model.Product;
import dev.yoner.boticaria.data.model.User;
import dev.yoner.boticaria.data.security.PasswordHasher;
import dev.yoner.boticaria.data.session.SessionStore;
import dev.yoner.boticaria.domain.CartCalculator;
import dev.yoner.boticaria.domain.CartLine;
import dev.yoner.boticaria.domain.CartSummary;

import java.io.File;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.concurrent.Executor;
import java.util.function.LongSupplier;
import java.util.regex.Pattern;

/** Repositorio único de datos locales sobre Room, sesión persistente y reglas del negocio. */
public final class BoticariaRepository {

    private static final long NO_SESSION = -1L;
    private static final int MIN_PASSWORD_LENGTH = 8;
    private static final Pattern EMAIL_PATTERN =
            Pattern.compile("^[^\\s@]+@[^\\s@.]+(\\.[^\\s@.]+)+$");

    private final BoticariaDatabase db;
    private final SessionStore session;
    private final PasswordHasher hasher;
    private final Executor io;
    private final Executor main;
    private final LongSupplier clock;
    private final MutableLiveData<Long> sessionUserId;

    /** Crea el repositorio con sus dependencias inyectadas para ejecución real o pruebas. */
    public BoticariaRepository(BoticariaDatabase db, SessionStore session, PasswordHasher hasher,
                               Executor io, Executor main, LongSupplier clock) {
        this.db = Objects.requireNonNull(db, "db requerida");
        this.session = Objects.requireNonNull(session, "session requerida");
        this.hasher = Objects.requireNonNull(hasher, "hasher requerido");
        this.io = Objects.requireNonNull(io, "executor io requerido");
        this.main = Objects.requireNonNull(main, "executor main requerido");
        this.clock = Objects.requireNonNull(clock, "clock requerido");
        this.sessionUserId = new MutableLiveData<>(session.userId());
    }

    // --- SESIÓN Y USUARIO ---

    /** Usuario actual de la sesión o {@code null} si no hay sesión; se actualiza al editar el perfil. */
    public LiveData<User> currentUser() {
        return Transformations.switchMap(sessionUserId, id -> {
            if (id == null || id <= 0) {
                return new MutableLiveData<>(null);
            }
            return db.userDao().observeById(id);
        });
    }

    /** Indica si existe una sesión guardada. */
    public boolean hasSession() {
        return session.userId() > 0;
    }

    /** Devuelve el identificador del usuario en sesión o {@code -1} si no hay sesión. */
    public long currentUserId() {
        return session.userId();
    }

    /** Autentica con correo normalizado y verificación PBKDF2. */
    public void login(String email, String password, Callback<User> callback) {
        String cleanEmail = normalizeEmail(email);
        if (cleanEmail.isEmpty() || password == null || password.isEmpty()) {
            deliverError(callback, R.string.error_required_fields);
            return;
        }
        io.execute(() -> {
            try {
                User user = db.userDao().findByEmail(cleanEmail);
                if (user == null || !hasher.verify(password, user.getPasswordHash())) {
                    deliverError(callback, R.string.error_invalid_credentials);
                    return;
                }
                session.save(user.getId());
                deliverSuccessWithSession(user.getId(), callback, user);
            } catch (Exception e) {
                deliverError(callback, R.string.error_generic);
            }
        });
    }

    /** Inicia sesión con la cuenta de demostración definida en {@link SeedData}. */
    public void loginDemo(Callback<User> callback) {
        io.execute(() -> {
            try {
                String demoEmail = normalizeEmail(SeedData.DEMO_EMAIL);
                User user = db.userDao().findByEmail(demoEmail);
                if (user == null) {
                    SeedData.populate(db, hasher, clock.getAsLong());
                    user = db.userDao().findByEmail(demoEmail);
                }
                if (user == null || !hasher.verify(SeedData.DEMO_PASSWORD, user.getPasswordHash())) {
                    deliverError(callback, R.string.error_invalid_credentials);
                    return;
                }
                session.save(user.getId());
                deliverSuccessWithSession(user.getId(), callback, user);
            } catch (Exception e) {
                deliverError(callback, R.string.error_generic);
            }
        });
    }

    /** Registra un nuevo usuario con hash de contraseña y abre sesión automáticamente. */
    public void register(String name, String email, String password, String phone,
                         String address, Callback<User> callback) {
        String cleanName = trimToEmpty(name);
        String cleanEmail = normalizeEmail(email);
        String cleanPhone = trimToEmpty(phone);
        String cleanAddress = trimToEmpty(address);

        if (cleanName.isEmpty() || cleanEmail.isEmpty() || cleanPhone.isEmpty()
                || cleanAddress.isEmpty() || password == null || password.trim().isEmpty()) {
            deliverError(callback, R.string.error_required_fields);
            return;
        }
        if (!EMAIL_PATTERN.matcher(cleanEmail).matches()) {
            deliverError(callback, R.string.error_invalid_email);
            return;
        }
        if (password.length() < MIN_PASSWORD_LENGTH) {
            deliverError(callback, R.string.error_weak_password);
            return;
        }

        io.execute(() -> {
            try {
                if (db.userDao().findByEmail(cleanEmail) != null) {
                    deliverError(callback, R.string.error_email_taken);
                    return;
                }
                User user = new User();
                user.setName(cleanName);
                user.setEmail(cleanEmail);
                user.setPasswordHash(hasher.hash(password));
                user.setPhone(cleanPhone);
                user.setAddress(cleanAddress);
                user.setCreatedAt(clock.getAsLong());

                long id = db.userDao().insert(user);
                user.setId(id);
                session.save(id);
                deliverSuccessWithSession(id, callback, user);
            } catch (SQLiteConstraintException e) {
                deliverError(callback, R.string.error_email_taken);
            } catch (Exception e) {
                deliverError(callback, R.string.error_generic);
            }
        });
    }

    /** Actualiza nombre, teléfono y dirección del usuario en sesión sin modificar su correo. */
    public void updateProfile(String name, String phone, String address, Callback<User> callback) {
        long userId = session.userId();
        if (userId <= 0) {
            deliverError(callback, R.string.error_no_session);
            return;
        }
        String cleanName = trimToEmpty(name);
        String cleanPhone = trimToEmpty(phone);
        String cleanAddress = trimToEmpty(address);
        if (cleanName.isEmpty() || cleanPhone.isEmpty() || cleanAddress.isEmpty()) {
            deliverError(callback, R.string.error_required_fields);
            return;
        }

        io.execute(() -> {
            try {
                long currentId = session.userId();
                if (currentId <= 0) {
                    deliverError(callback, R.string.error_no_session);
                    return;
                }
                User user = db.userDao().findById(currentId);
                if (user == null) {
                    deliverError(callback, R.string.error_no_session);
                    return;
                }
                user.setName(cleanName);
                user.setPhone(cleanPhone);
                user.setAddress(cleanAddress);
                int updated = db.userDao().update(user);
                if (updated <= 0) {
                    deliverError(callback, R.string.error_generic);
                    return;
                }
                deliverSuccess(callback, user);
            } catch (Exception e) {
                deliverError(callback, R.string.error_generic);
            }
        });
    }

    /** Cierra la sesión guardada y limpia el estado observable de usuario. */
    public void logout() {
        session.clear();
        if (Looper.myLooper() == Looper.getMainLooper()) {
            sessionUserId.setValue(NO_SESSION);
        } else {
            sessionUserId.postValue(NO_SESSION);
        }
    }

    // --- CATÁLOGO Y DOMICILIARIOS ---

    /** Lista completa de productos en orden de catálogo. */
    public LiveData<List<Product>> products() {
        return db.productDao().observeAll();
    }

    /** Producto observado por su identificador. */
    public LiveData<Product> product(long id) {
        return db.productDao().observeById(id);
    }

    /** Domiciliarios disponibles ordenados por calificación. */
    public LiveData<List<DeliveryDriver>> drivers() {
        return db.driverDao().observeAvailable();
    }

    /** Domiciliario observado por su identificador. */
    public LiveData<DeliveryDriver> driver(long id) {
        return db.driverDao().observeById(id);
    }

    // --- RECETAS MÉDICAS ---

    /** Recetas médicas de la sesión actual ordenadas de la más reciente a la más antigua. */
    public LiveData<List<Prescription>> prescriptions() {
        return Transformations.switchMap(sessionUserId, id -> {
            if (id == null || id <= 0) {
                return new MutableLiveData<>(Collections.emptyList());
            }
            return db.prescriptionDao().observeForUser(id);
        });
    }

    /** Registra una nueva receta médica para el usuario en sesión. */
    public void addPrescription(String title, String imagePath, String notes,
                                Callback<Prescription> callback) {
        long userId = session.userId();
        if (userId <= 0) {
            deliverError(callback, R.string.error_no_session);
            return;
        }
        String cleanTitle = trimToEmpty(title);
        String cleanImagePath = trimToEmpty(imagePath);
        String cleanNotes = trimToNull(notes);
        if (cleanTitle.isEmpty() || cleanImagePath.isEmpty()) {
            deliverError(callback, R.string.error_required_fields);
            return;
        }

        io.execute(() -> {
            try {
                long currentId = session.userId();
                if (currentId <= 0 || db.userDao().findById(currentId) == null) {
                    deliverError(callback, R.string.error_no_session);
                    return;
                }
                Prescription prescription = new Prescription();
                prescription.setUserId(currentId);
                prescription.setTitle(cleanTitle);
                prescription.setImagePath(cleanImagePath);
                prescription.setNotes(cleanNotes);
                prescription.setCreatedAt(clock.getAsLong());
                prescription.setConsentAccepted(true);
                prescription.setOrderId(null);

                long id = db.prescriptionDao().insert(prescription);
                prescription.setId(id);
                deliverSuccess(callback, prescription);
            } catch (Exception e) {
                deliverError(callback, R.string.error_generic);
            }
        });
    }

    /** Elimina una receta libre del usuario y borra su archivo local si corresponde. */
    public void deletePrescription(long prescriptionId, Callback<Void> callback) {
        long userId = session.userId();
        if (userId <= 0) {
            deliverError(callback, R.string.error_no_session);
            return;
        }

        io.execute(() -> {
            try {
                long currentId = session.userId();
                if (currentId <= 0) {
                    deliverError(callback, R.string.error_no_session);
                    return;
                }
                Prescription prescription = db.prescriptionDao().findById(prescriptionId);
                if (prescription == null || prescription.getUserId() != currentId) {
                    deliverError(callback, R.string.error_generic);
                    return;
                }
                if (prescription.getOrderId() != null) {
                    deliverError(callback, R.string.error_prescription_in_use);
                    return;
                }
                int deleted = db.prescriptionDao().delete(prescription);
                if (deleted <= 0) {
                    deliverError(callback, R.string.error_generic);
                    return;
                }
                deleteLocalFileIfExists(prescription.getImagePath());
                deliverSuccess(callback, null);
            } catch (Exception e) {
                deliverError(callback, R.string.error_generic);
            }
        });
    }

    // --- PEDIDOS ---

    /** Valida el pedido, calcula totales con {@link CartCalculator} y guarda pedido, líneas y receta en transacción. */
    public void placeOrder(OrderRequest request, Callback<Order> callback) {
        long userId = session.userId();
        if (userId <= 0) {
            deliverError(callback, R.string.error_no_session);
            return;
        }
        if (request == null || request.lines().isEmpty()) {
            deliverError(callback, R.string.error_cart_empty);
            return;
        }

        io.execute(() -> {
            try {
                long currentId = session.userId();
                if (currentId <= 0 || db.userDao().findById(currentId) == null) {
                    deliverError(callback, R.string.error_no_session);
                    return;
                }

                DeliveryDriver driver = db.driverDao().findById(request.driverId());
                if (driver == null || !driver.isAvailable()) {
                    deliverError(callback, R.string.error_driver_unavailable);
                    return;
                }

                String paymentMethod = request.paymentMethod();
                if (!Order.PAYMENT_CASH.equals(paymentMethod)
                        && !Order.PAYMENT_CARD_TERMINAL.equals(paymentMethod)) {
                    deliverError(callback, R.string.error_invalid_payment);
                    return;
                }

                String cleanAddress = trimToEmpty(request.address());
                if (cleanAddress.isEmpty()) {
                    deliverError(callback, R.string.error_address_required);
                    return;
                }

                CartSummary summary = CartCalculator.summarize(request.lines(), request.couponCode());
                if (summary.isEmpty()) {
                    deliverError(callback, R.string.error_cart_empty);
                    return;
                }

                Long prescriptionId = request.prescriptionId();
                if (summary.requiresPrescription()) {
                    if (prescriptionId == null) {
                        deliverError(callback, R.string.error_prescription_required);
                        return;
                    }
                    Prescription prescription = db.prescriptionDao().findById(prescriptionId);
                    if (prescription == null || prescription.getUserId() != currentId) {
                        deliverError(callback, R.string.error_prescription_required);
                        return;
                    }
                    if (prescription.getOrderId() != null) {
                        deliverError(callback, R.string.error_prescription_in_use);
                        return;
                    }
                }

                Order order = new Order();
                order.setUserId(currentId);
                order.setDriverId(request.driverId());
                order.setSubtotal(summary.subtotal());
                order.setDiscount(summary.discount());
                order.setShipping(summary.shipping());
                order.setTotal(summary.total());
                order.setCouponCode(summary.couponCode());
                order.setPaymentMethod(paymentMethod);
                order.setAddress(cleanAddress);
                order.setCreatedAt(clock.getAsLong());

                db.runInTransaction(() -> {
                    long orderId = db.orderDao().insert(order);
                    order.setId(orderId);

                    List<OrderItem> items = new ArrayList<>(request.lines().size());
                    for (CartLine line : request.lines()) {
                        OrderItem item = new OrderItem();
                        item.setOrderId(orderId);
                        item.setProductId(line.productId());
                        item.setProductName(line.name());
                        item.setImageName(line.imageName());
                        item.setUnitPrice(line.unitPrice());
                        item.setQuantity(line.quantity());
                        items.add(item);
                    }
                    db.orderDao().insertItems(items);

                    if (summary.requiresPrescription()) {
                        int attached = db.prescriptionDao().attachToOrder(prescriptionId, orderId);
                        if (attached == 0) {
                            throw new OrderValidationException(R.string.error_prescription_in_use);
                        }
                    }
                });

                deliverSuccess(callback, order);
            } catch (OrderValidationException e) {
                deliverError(callback, e.messageRes);
            } catch (Exception e) {
                deliverError(callback, R.string.error_generic);
            }
        });
    }

    /** Pedidos de la sesión actual ordenados del más reciente al más antiguo. */
    public LiveData<List<Order>> orders() {
        return Transformations.switchMap(sessionUserId, id -> {
            if (id == null || id <= 0) {
                return new MutableLiveData<>(Collections.emptyList());
            }
            return db.orderDao().observeForUser(id);
        });
    }

    /** Pedido observado por su identificador. */
    public LiveData<Order> order(long id) {
        return db.orderDao().observeById(id);
    }

    /** Líneas de un pedido observadas por su identificador. */
    public LiveData<List<OrderItem>> orderItems(long orderId) {
        return db.orderDao().observeItems(orderId);
    }

    /** Receta adjunta a un pedido o {@code null} si no aplica. */
    public LiveData<Prescription> prescriptionForOrder(long orderId) {
        return db.prescriptionDao().observeForOrder(orderId);
    }

    // --- UTILIDADES INTERNAS ---

    private void deliverSuccessWithSession(long userId, Callback<User> callback, User user) {
        main.execute(() -> {
            sessionUserId.setValue(userId);
            if (callback != null) {
                callback.onSuccess(user);
            }
        });
    }

    private <T> void deliverSuccess(Callback<T> callback, T value) {
        if (callback == null) {
            return;
        }
        main.execute(() -> callback.onSuccess(value));
    }

    private <T> void deliverError(Callback<T> callback, @StringRes int message) {
        if (callback == null) {
            return;
        }
        main.execute(() -> callback.onError(message));
    }

    private static String normalizeEmail(String email) {
        return email == null ? "" : email.trim().toLowerCase(Locale.ROOT);
    }

    private static String trimToEmpty(String value) {
        return value == null ? "" : value.trim();
    }

    private static String trimToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    private static void deleteLocalFileIfExists(String imagePath) {
        if (imagePath == null || !imagePath.startsWith("/")) {
            return;
        }
        File file = new File(imagePath);
        if (file.isFile() && file.exists()) {
            // Mejor esfuerzo: la fila en Room ya fue eliminada.
            file.delete();
        }
    }

    private static final class OrderValidationException extends RuntimeException {
        @StringRes
        final int messageRes;

        OrderValidationException(@StringRes int messageRes) {
            this.messageRes = messageRes;
        }
    }
}
