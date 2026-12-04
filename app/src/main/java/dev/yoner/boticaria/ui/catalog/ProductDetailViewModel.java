package dev.yoner.boticaria.ui.catalog;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MediatorLiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.Transformations;

import dev.yoner.boticaria.BoticariaApp;
import dev.yoner.boticaria.data.cart.CartStore;
import dev.yoner.boticaria.data.model.Product;
import dev.yoner.boticaria.data.repository.BoticariaRepository;
import dev.yoner.boticaria.ui.common.Event;

import java.util.Objects;

/** Estado y acciones de la pantalla de detalle de producto. */
public final class ProductDetailViewModel extends AndroidViewModel {

    public static final int MIN_QUANTITY = 1;
    public static final int MAX_QUANTITY = 10;

    private final CartStore cart;
    private final MutableLiveData<Long> productId = new MutableLiveData<>();
    private final LiveData<Product> product;
    private final MutableLiveData<Integer> quantity = new MutableLiveData<>(MIN_QUANTITY);
    private final MediatorLiveData<Long> total = new MediatorLiveData<>();
    private final MutableLiveData<Event<AddedToCart>> addedToCartEvent = new MutableLiveData<>();
    private boolean loaded;

    /** Construye el ViewModel usando las dependencias compartidas de {@link BoticariaApp}. */
    public ProductDetailViewModel(@NonNull Application application) {
        this(application, BoticariaApp.from(application).repository(), BoticariaApp.from(application).cart());
    }

    /** Construye el ViewModel con dependencias explícitas para pruebas o inyección directa. */
    public ProductDetailViewModel(@NonNull Application application,
                                      @NonNull BoticariaRepository repository,
                                      @NonNull CartStore cart) {
        super(application);
        Objects.requireNonNull(repository, "repository requerido");
        this.cart = Objects.requireNonNull(cart, "cart requerido");
        this.product = Transformations.switchMap(productId, id -> {
            if (id == null || id <= 0) {
                return new MutableLiveData<>(null);
            }
            return repository.product(id);
        });
        this.total.addSource(this.product, p -> updateTotal(p, currentQuantity()));
        this.total.addSource(this.quantity, q -> {
            Product current = this.product.getValue();
            if (current != null) {
                updateTotal(current, q == null ? MIN_QUANTITY : q);
            }
        });
    }

    /** Carga el producto indicado; solo tiene efecto en la primera llamada. */
    public void load(long id) {
        if (loaded) {
            return;
        }
        loaded = true;
        productId.setValue(id);
    }

    /** Producto observado o {@code null} si no existe. */
    @NonNull
    public LiveData<Product> product() {
        return product;
    }

    /** Cantidad seleccionada entre {@link #MIN_QUANTITY} y {@link #MAX_QUANTITY}. */
    @NonNull
    public LiveData<Integer> quantity() {
        return quantity;
    }

    /** Valor total en pesos (precio unitario por cantidad). */
    @NonNull
    public LiveData<Long> total() {
        return total;
    }

    /** Evento de una sola vez emitido al agregar unidades al carrito. */
    @NonNull
    public LiveData<Event<AddedToCart>> addedToCartEvent() {
        return addedToCartEvent;
    }

    /** Aumenta en 1 la cantidad seleccionada sin superar {@link #MAX_QUANTITY}. */
    public void increment() {
        int current = currentQuantity();
        if (current < MAX_QUANTITY) {
            quantity.setValue(current + 1);
        }
    }

    /** Disminuye en 1 la cantidad seleccionada sin bajar de {@link #MIN_QUANTITY}. */
    public void decrement() {
        int current = currentQuantity();
        if (current > MIN_QUANTITY) {
            quantity.setValue(current - 1);
        }
    }

    /** Agrega la cantidad seleccionada del producto actual al carrito. */
    public void add() {
        Product currentProduct = product.getValue();
        if (currentProduct == null) {
            return;
        }
        int currentQty = currentQuantity();
        cart.add(currentProduct, currentQty);
        String name = currentProduct.getName() == null ? "" : currentProduct.getName();
        addedToCartEvent.setValue(new Event<>(new AddedToCart(name, currentQty)));
    }

    private int currentQuantity() {
        Integer current = quantity.getValue();
        return current == null ? MIN_QUANTITY : current;
    }

    private void updateTotal(@Nullable Product currentProduct, int currentQty) {
        if (currentProduct == null) {
            total.setValue(0L);
            return;
        }
        total.setValue(currentProduct.getPrice() * currentQty);
    }

    /** Carga útil del evento emitido al agregar unidades desde el detalle. */
    public static final class AddedToCart {
        private final String productName;
        private final int quantity;

        public AddedToCart(@NonNull String productName, int quantity) {
            this.productName = productName;
            this.quantity = quantity;
        }

        @NonNull
        public String productName() {
            return productName;
        }

        public int quantity() {
            return quantity;
        }
    }
}
