package dev.yoner.boticaria.data.viewmodel;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.Transformations;

import dev.yoner.boticaria.data.model.DeliveryDriver;
import dev.yoner.boticaria.data.model.Order;
import dev.yoner.boticaria.data.model.OrderItem;
import dev.yoner.boticaria.data.model.Prescription;
import dev.yoner.boticaria.data.model.Product;
import dev.yoner.boticaria.data.model.User;
import dev.yoner.boticaria.data.remote.NetworkMonitor;
import dev.yoner.boticaria.data.repository.BoticariaRepository;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class BoticariaViewModel extends AndroidViewModel {

    private final BoticariaRepository repository;
    private final NetworkMonitor networkMonitor;

    // Usuario activo
    private final MutableLiveData<User> currentUser = new MutableLiveData<>(null);

    // Carrito de compras: Producto -> Cantidad
    private final MutableLiveData<Map<Product, Integer>> cart = new MutableLiveData<>(new HashMap<>());

    // Domiciliario seleccionado para el pedido
    private final MutableLiveData<DeliveryDriver> selectedDriver = new MutableLiveData<>(null);

    // Receta médica adjunta para el pedido
    private final MutableLiveData<Prescription> selectedPrescription = new MutableLiveData<>(null);

    // Filtros de Catálogo
    private final MutableLiveData<String> selectedCategory = new MutableLiveData<>("Todos");
    private final MutableLiveData<String> searchQuery = new MutableLiveData<>("");

    public BoticariaViewModel(@NonNull Application application) {
        super(application);
        this.repository = new BoticariaRepository(application);
        this.networkMonitor = NetworkMonitor.getInstance(application);

        // Cargar sesión de usuario compartida
        User sessionUser = BoticariaRepository.getLoggedInUser();
        if (sessionUser != null) {
            this.currentUser.setValue(sessionUser);
            // Reanudar listeners en tiempo real si ya había sesión activa
            repository.startUserRealtimeListener(sessionUser.getEmail(), sessionUser.getId());
            repository.startOrdersRealtimeListener(sessionUser.getEmail(), sessionUser.getId());
            repository.startPrescriptionsRealtimeListener(sessionUser.getEmail(), sessionUser.getId());
        }

        // Propagar actualizaciones en tiempo real de Firestore al currentUser
        repository.getFirestoreUserLiveData().observeForever(updatedUser -> {
            if (updatedUser != null) {
                BoticariaRepository.setLoggedInUser(updatedUser);
                currentUser.postValue(updatedUser);
            }
        });
    }

    // --- MONITOREO DE RED ---
    public LiveData<Boolean> getNetworkStatus() {
        return networkMonitor;
    }

    public void setForceOffline(boolean force) {
        NetworkMonitor.setForceOffline(force, getApplication());
    }

    public boolean isForceOffline() {
        return NetworkMonitor.isForceOffline();
    }

    // --- USUARIO ---
    public LiveData<User> getCurrentUser() {
        return currentUser;
    }

    public void setCurrentUser(User user) {
        BoticariaRepository.setLoggedInUser(user);
        currentUser.setValue(user);
    }

    /** Guarda el perfil del usuario en Room y en Firestore. */
    public void updateUserProfile(User user, BoticariaRepository.UpdateProfileCallback callback) {
        BoticariaRepository.setLoggedInUser(user);
        currentUser.postValue(user);
        repository.updateUserProfile(user, callback);
    }

    public void register(String name, String email, String password, String phone, String address, BoticariaRepository.AuthCallback callback) {
        repository.registerUser(name, email, password, phone, address, new BoticariaRepository.AuthCallback() {
            @Override
            public void onSuccess(User user) {
                BoticariaRepository.setLoggedInUser(user);
                currentUser.postValue(user);
                callback.onSuccess(user);
            }

            @Override
            public void onError(String message) {
                callback.onError(message);
            }
        });
    }

    public void login(String email, String password, BoticariaRepository.AuthCallback callback) {
        repository.loginUser(email, password, new BoticariaRepository.AuthCallback() {
            @Override
            public void onSuccess(User user) {
                BoticariaRepository.setLoggedInUser(user);
                currentUser.postValue(user);
                callback.onSuccess(user);
            }

            @Override
            public void onError(String message) {
                callback.onError(message);
            }
        });
    }

    public void logout() {
        BoticariaRepository.setLoggedInUser(null);
        currentUser.setValue(null);
        clearCart();
        repository.removeListeners(); // Limpiar listeners de Firestore al cerrar sesión
    }

    @Override
    protected void onCleared() {
        super.onCleared();
        repository.removeListeners(); // Limpiar listeners cuando el ViewModel se destruye
    }

    // --- PRODUCTOS ---
    public LiveData<List<Product>> getProducts() {
        // Combinamos la consulta de productos con los filtros de categoría y búsqueda
        LiveData<List<Product>> allProducts = repository.getAllProducts();
        
        return Transformations.switchMap(allProducts, products -> {
            MutableLiveData<List<Product>> filteredProducts = new MutableLiveData<>();
            filterAndPost(products, filteredProducts);
            
            // Re-filtrar cuando cambie la categoría o búsqueda
            selectedCategory.observeForever(category -> filterAndPost(products, filteredProducts));
            searchQuery.observeForever(query -> filterAndPost(products, filteredProducts));

            return filteredProducts;
        });
    }

    private void filterAndPost(List<Product> source, MutableLiveData<List<Product>> target) {
        if (source == null) {
            target.setValue(new ArrayList<>());
            return;
        }

        String category = selectedCategory.getValue();
        String query = searchQuery.getValue().toLowerCase().trim();

        List<Product> result = new ArrayList<>();
        for (Product p : source) {
            boolean matchCategory = category.equals("Todos") || p.getCategory().equalsIgnoreCase(category);
            boolean matchQuery = query.isEmpty() || p.getName().toLowerCase().contains(query) || p.getDescription().toLowerCase().contains(query);

            if (matchCategory && matchQuery) {
                result.add(p);
            }
        }
        target.setValue(result);
    }

    public void setCategoryFilter(String category) {
        selectedCategory.setValue(category);
    }

    public void setSearchQuery(String query) {
        searchQuery.setValue(query);
    }

    public LiveData<String> getSelectedCategory() {
        return selectedCategory;
    }

    // --- DOMICILIARIOS ---
    public LiveData<List<DeliveryDriver>> getDrivers() {
        return repository.getAllDrivers();
    }

    public LiveData<DeliveryDriver> getSelectedDriver() {
        return selectedDriver;
    }

    public void selectDriver(DeliveryDriver driver) {
        selectedDriver.setValue(driver);
    }

    // --- RECETAS MÉDICAS ---
    public LiveData<Prescription> getSelectedPrescription() {
        return selectedPrescription;
    }

    public void selectPrescription(Prescription prescription) {
        selectedPrescription.setValue(prescription);
    }

    public void uploadPrescription(String imagePath, String notes, BoticariaRepository.PrescriptionCallback callback) {
        User user = currentUser.getValue();
        if (user == null) return;

        String currentDate = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()).format(new Date());
        repository.uploadPrescription(user.getId(), imagePath, notes, currentDate, prescription -> {
            selectedPrescription.postValue(prescription);
            callback.onSuccess(prescription);
        });
    }

    public LiveData<List<Prescription>> getMyPrescriptions() {
        User user = currentUser.getValue();
        if (user == null) {
            MutableLiveData<List<Prescription>> empty = new MutableLiveData<>();
            empty.setValue(new ArrayList<>());
            return empty;
        }
        return repository.getPrescriptionsForUser(user.getId());
    }

    public void deletePrescription(Prescription prescription, Runnable onSuccess) {
        Prescription currentSelected = selectedPrescription.getValue();
        if (currentSelected != null && currentSelected.getId() == prescription.getId()) {
            selectedPrescription.setValue(null);
        }
        repository.deletePrescription(prescription, onSuccess);
    }

    // --- CARRITO ---
    public LiveData<Map<Product, Integer>> getCart() {
        return cart;
    }

    public void addToCart(Product product) {
        Map<Product, Integer> currentCart = cart.getValue();
        if (currentCart == null) currentCart = new HashMap<>();

        // Buscar producto existente por ID para evitar duplicados por referencia
        Product existingProduct = null;
        for (Product p : currentCart.keySet()) {
            if (p.getId() == product.getId()) {
                existingProduct = p;
                break;
            }
        }

        if (existingProduct != null) {
            currentCart.put(existingProduct, currentCart.get(existingProduct) + 1);
        } else {
            currentCart.put(product, 1);
        }
        cart.setValue(currentCart);
    }

    public void removeFromCart(Product product) {
        Map<Product, Integer> currentCart = cart.getValue();
        if (currentCart == null) return;

        Product existingProduct = null;
        for (Product p : currentCart.keySet()) {
            if (p.getId() == product.getId()) {
                existingProduct = p;
                break;
            }
        }

        if (existingProduct != null) {
            int qty = currentCart.get(existingProduct);
            if (qty > 1) {
                currentCart.put(existingProduct, qty - 1);
            } else {
                currentCart.remove(existingProduct);
            }
            cart.setValue(currentCart);
        }
    }

    public void clearCart() {
        cart.setValue(new HashMap<>());
        selectedDriver.setValue(null);
        selectedPrescription.setValue(null);
    }

    public double getCartTotal() {
        Map<Product, Integer> currentCart = cart.getValue();
        if (currentCart == null) return 0.0;

        double total = 0.0;
        for (Map.Entry<Product, Integer> entry : currentCart.entrySet()) {
            total += entry.getKey().getPrice() * entry.getValue();
        }
        return total;
    }

    public boolean cartRequiresPrescription() {
        Map<Product, Integer> currentCart = cart.getValue();
        if (currentCart == null) return false;

        for (Product p : currentCart.keySet()) {
            if (p.isRequiresPrescription()) {
                return true;
            }
        }
        return false;
    }

    /** Retorna el número total de unidades (sumando cantidades) en el carrito. */
    public int getCartItemCount() {
        Map<Product, Integer> currentCart = cart.getValue();
        if (currentCart == null) return 0;
        int count = 0;
        for (int qty : currentCart.values()) {
            count += qty;
        }
        return count;
    }

    /**
     * Lógica de domicilio:
     * - 2 productos o menos → $5.000 de costo de envío
     * - Más de 2 productos   → Envío GRATIS
     */
    public double getShippingCost() {
        return getCartItemCount() <= 2 ? 5000.0 : 0.0;
    }

    // --- PEDIDOS ---
    // Cupones válidos simulados (código -> porcentaje de descuento)
    private static final java.util.HashMap<String, Double> VALID_COUPONS = new java.util.HashMap<String, Double>() {{
        put("BOTICARIA10", 0.10); // 10% de descuento
        put("SALUD20", 0.20);   // 20% de descuento
        put("BIENVENIDA15", 0.15); // 15% de descuento
        put("AHORRO5", 0.05);   // 5% de descuento
    }};

    /**
     * Valida un cupón y devuelve el porcentaje de descuento (0.0 si no es válido).
     * @return valor entre 0.0 y 1.0 (e.g. 0.10 = 10%)
     */
    public double validateCoupon(String code) {
        if (code == null || code.isEmpty()) return 0.0;
        Double discount = VALID_COUPONS.get(code.trim().toUpperCase());
        return discount != null ? discount : 0.0;
    }

    public void checkout(String address, String paymentMethod, String couponCode, double discountFraction, BoticariaRepository.OrderCallback callback) {
        User user = currentUser.getValue();
        Map<Product, Integer> currentCart = cart.getValue();
        if (user == null || currentCart == null || currentCart.isEmpty()) return;

        DeliveryDriver driver = selectedDriver.getValue();
        int driverId = (driver != null) ? driver.getId() : 0;

        Prescription prescription = selectedPrescription.getValue();
        int prescriptionId = (prescription != null) ? prescription.getId() : 0;

        double subtotal = getCartTotal();
        double shipping = getShippingCost();
        double discount = subtotal * discountFraction;
        double total = subtotal + shipping - discount;
        String currentDate = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()).format(new Date());

        List<OrderItem> items = new ArrayList<>();
        for (Map.Entry<Product, Integer> entry : currentCart.entrySet()) {
            items.add(new OrderItem(0, entry.getKey().getId(), entry.getValue(), entry.getKey().getPrice()));
        }

        String finalPaymentMethod = (paymentMethod != null && !paymentMethod.isEmpty()) ? paymentMethod : "Tarjeta";
        String finalCoupon = (couponCode != null && !couponCode.isEmpty()) ? couponCode.trim().toUpperCase() : null;

        repository.placeOrder(user.getId(), driverId, prescriptionId, total, address, items, currentDate,
                finalPaymentMethod, finalCoupon, discount, order -> {
            cart.postValue(new HashMap<>());
            selectedDriver.postValue(null);
            selectedPrescription.postValue(null);
            callback.onSuccess(order);
        });
    }

    public LiveData<List<Order>> getMyOrders() {
        // Reactivo: si cambia el usuario logueado, los pedidos se actualizan automáticamente
        return Transformations.switchMap(currentUser, user -> {
            if (user == null) {
                MutableLiveData<List<Order>> empty = new MutableLiveData<>();
                empty.setValue(new ArrayList<>());
                return empty;
            }
            return repository.getOrdersForUser(user.getId());
        });
    }

    public LiveData<Order> getOrderById(int orderId) {
        return repository.getOrderById(orderId);
    }
}
