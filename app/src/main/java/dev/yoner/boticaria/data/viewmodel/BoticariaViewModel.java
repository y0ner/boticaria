package dev.yoner.boticaria.data.viewmodel;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MediatorLiveData;
import androidx.lifecycle.MutableLiveData;

import dev.yoner.boticaria.BoticariaApp;
import dev.yoner.boticaria.data.cart.CartStore;
import dev.yoner.boticaria.data.model.DeliveryDriver;
import dev.yoner.boticaria.data.model.Order;
import dev.yoner.boticaria.data.model.Prescription;
import dev.yoner.boticaria.data.model.Product;
import dev.yoner.boticaria.data.model.User;
import dev.yoner.boticaria.data.repository.BoticariaRepository;
import dev.yoner.boticaria.data.repository.Callback;
import dev.yoner.boticaria.data.repository.OrderRequest;
import dev.yoner.boticaria.domain.CartCalculator;
import dev.yoner.boticaria.domain.CartLine;
import dev.yoner.boticaria.domain.CartSummary;
import dev.yoner.boticaria.domain.TextMatcher;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Fachada temporal sobre {@link BoticariaRepository} y {@link CartStore} para mantener compilando
 * y operando las pantallas actuales. Se elimina en la oleada 2 al migrar cada pantalla a su propio ViewModel.
 */
public class BoticariaViewModel extends AndroidViewModel {

    public static final String CATEGORY_ALL = "all";

    private final BoticariaRepository repository;
    private final CartStore cart;

    private final MutableLiveData<DeliveryDriver> selectedDriver = new MutableLiveData<>(null);
    private final MutableLiveData<Prescription> selectedPrescription = new MutableLiveData<>(null);
    private final MutableLiveData<String> selectedCategory = new MutableLiveData<>(CATEGORY_ALL);
    private final MutableLiveData<String> searchQuery = new MutableLiveData<>("");
    private final MediatorLiveData<List<Product>> filteredProducts = new MediatorLiveData<>();

    public BoticariaViewModel(@NonNull Application application) {
        super(application);
        BoticariaApp app = BoticariaApp.from(application);
        this.repository = app.repository();
        this.cart = app.cart();

        LiveData<List<Product>> allProducts = repository.products();
        filteredProducts.addSource(allProducts,
                products -> applyProductFilter(products, selectedCategory.getValue(), searchQuery.getValue()));
        filteredProducts.addSource(selectedCategory,
                category -> applyProductFilter(allProducts.getValue(), category, searchQuery.getValue()));
        filteredProducts.addSource(searchQuery,
                query -> applyProductFilter(allProducts.getValue(), selectedCategory.getValue(), query));
    }

    // --- SESIÓN Y USUARIO ---

    public BoticariaRepository repository() {
        return repository;
    }

    public boolean hasSession() {
        return repository.hasSession();
    }

    public LiveData<User> getCurrentUser() {
        return repository.currentUser();
    }

    public void login(String email, String password, Callback<User> callback) {
        repository.login(email, password, callback);
    }

    public void loginDemo(Callback<User> callback) {
        repository.loginDemo(callback);
    }

    public void register(String name, String email, String password, String phone,
                         String address, Callback<User> callback) {
        repository.register(name, email, password, phone, address, callback);
    }

    public void updateUserProfile(String name, String phone, String address, Callback<User> callback) {
        repository.updateProfile(name, phone, address, callback);
    }

    public void logout() {
        clearCart();
        repository.logout();
    }

    // --- PRODUCTOS ---

    public LiveData<List<Product>> getProducts() {
        return filteredProducts;
    }

    public void setCategoryFilter(String category) {
        selectedCategory.setValue(category != null ? category : CATEGORY_ALL);
    }

    public void setSearchQuery(String query) {
        searchQuery.setValue(query != null ? query : "");
    }

    public LiveData<String> getSelectedCategory() {
        return selectedCategory;
    }

    private void applyProductFilter(List<Product> source, String category, String query) {
        if (source == null) {
            filteredProducts.setValue(Collections.emptyList());
            return;
        }
        List<Product> result = new ArrayList<>();
        for (Product product : source) {
            boolean matchCategory = category == null || category.isEmpty() || CATEGORY_ALL.equals(category)
                    || category.equals(product.getCategory());
            boolean matchQuery = TextMatcher.matches(product.getName(), query)
                    || TextMatcher.matches(product.getDescription(), query)
                    || (product.getActiveIngredient() != null
                    && TextMatcher.matches(product.getActiveIngredient(), query));
            if (matchCategory && matchQuery) {
                result.add(product);
            }
        }
        filteredProducts.setValue(result);
    }

    // --- DOMICILIARIOS ---

    public LiveData<List<DeliveryDriver>> getDrivers() {
        return repository.drivers();
    }

    public LiveData<DeliveryDriver> getSelectedDriver() {
        return selectedDriver;
    }

    public void selectDriver(DeliveryDriver driver) {
        selectedDriver.setValue(driver);
    }

    // --- RECETAS MÉDICAS ---

    public LiveData<List<Prescription>> getMyPrescriptions() {
        return repository.prescriptions();
    }

    public LiveData<Prescription> getSelectedPrescription() {
        return selectedPrescription;
    }

    public void selectPrescription(Prescription prescription) {
        selectedPrescription.setValue(prescription);
    }

    public void addPrescription(String title, String imagePath, String notes,
                                Callback<Prescription> callback) {
        repository.addPrescription(title, imagePath, notes, new Callback<Prescription>() {
            @Override
            public void onSuccess(Prescription value) {
                selectedPrescription.setValue(value);
                if (callback != null) {
                    callback.onSuccess(value);
                }
            }

            @Override
            public void onError(int message) {
                if (callback != null) {
                    callback.onError(message);
                }
            }
        });
    }

    public void deletePrescription(Prescription prescription, Callback<Void> callback) {
        if (prescription == null) {
            return;
        }
        Prescription currentSelected = selectedPrescription.getValue();
        if (currentSelected != null && currentSelected.getId() == prescription.getId()) {
            selectedPrescription.setValue(null);
        }
        repository.deletePrescription(prescription.getId(), callback);
    }

    // --- CARRITO ---

    public LiveData<List<CartLine>> getCartLines() {
        return cart.lines();
    }

    public LiveData<Integer> getCartUnitCount() {
        return cart.unitCount();
    }

    public void addToCart(Product product) {
        cart.add(product, 1);
    }

    public void incrementCartItem(long productId) {
        cart.increment(productId);
    }

    public void decrementCartItem(long productId) {
        cart.decrement(productId);
    }

    public void clearCart() {
        cart.clear();
        selectedDriver.setValue(null);
        selectedPrescription.setValue(null);
    }

    public CartSummary summarizeCart(String couponCode) {
        return CartCalculator.summarize(cart.snapshot(), couponCode);
    }

    public boolean cartRequiresPrescription() {
        return CartCalculator.summarize(cart.snapshot(), null).requiresPrescription();
    }

    // --- PEDIDOS ---

    public void checkout(String address, String paymentMethod, String couponCode, Callback<Order> callback) {
        DeliveryDriver driver = selectedDriver.getValue();
        long driverId = driver != null ? driver.getId() : -1L;
        Prescription prescription = selectedPrescription.getValue();
        Long prescriptionId = prescription != null ? prescription.getId() : null;

        OrderRequest request = new OrderRequest(
                cart.snapshot(),
                driverId,
                paymentMethod,
                couponCode,
                address,
                prescriptionId
        );

        repository.placeOrder(request, new Callback<Order>() {
            @Override
            public void onSuccess(Order order) {
                clearCart();
                if (callback != null) {
                    callback.onSuccess(order);
                }
            }

            @Override
            public void onError(int message) {
                if (callback != null) {
                    callback.onError(message);
                }
            }
        });
    }

    public LiveData<List<Order>> getMyOrders() {
        return repository.orders();
    }

    public LiveData<Order> getOrderById(long orderId) {
        return repository.order(orderId);
    }

    public LiveData<Prescription> prescriptionForOrder(long orderId) {
        return repository.prescriptionForOrder(orderId);
    }
}
