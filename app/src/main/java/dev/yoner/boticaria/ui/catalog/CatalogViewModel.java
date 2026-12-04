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
import dev.yoner.boticaria.domain.TextMatcher;
import dev.yoner.boticaria.ui.common.Event;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

/** Estado y filtrado reactivo del catálogo por categoría y búsqueda de texto. */
public final class CatalogViewModel extends AndroidViewModel {

    public static final String CATEGORY_ALL = "";

    private final CartStore cart;
    private final LiveData<List<Product>> sourceProducts;
    private final MutableLiveData<String> selectedCategory = new MutableLiveData<>(CATEGORY_ALL);
    private final MutableLiveData<String> searchQuery = new MutableLiveData<>("");
    private final MediatorLiveData<List<Product>> filteredProducts = new MediatorLiveData<>();
    private final LiveData<String> deliveryAddress;
    private final MutableLiveData<Event<String>> addedToCartEvent = new MutableLiveData<>();

    /** Construye el ViewModel usando las dependencias compartidas de {@link BoticariaApp}. */
    public CatalogViewModel(@NonNull Application application) {
        this(application, BoticariaApp.from(application).repository(), BoticariaApp.from(application).cart());
    }

    /** Construye el ViewModel con dependencias explícitas para pruebas o inyección directa. */
    public CatalogViewModel(@NonNull Application application,
                            @NonNull BoticariaRepository repository,
                            @NonNull CartStore cart) {
        super(application);
        Objects.requireNonNull(repository, "repository requerido");
        this.cart = Objects.requireNonNull(cart, "cart requerido");
        this.sourceProducts = repository.products();
        this.deliveryAddress = Transformations.map(repository.currentUser(), user -> {
            if (user == null || user.getAddress() == null) {
                return "";
            }
            return user.getAddress().trim();
        });

        this.filteredProducts.addSource(this.sourceProducts, products -> applyFilters());
        this.filteredProducts.addSource(this.selectedCategory, category -> applyFilters());
        this.filteredProducts.addSource(this.searchQuery, query -> applyFilters());
    }

    /** Lista filtrada de productos según categoría y consulta actual. */
    @NonNull
    public LiveData<List<Product>> products() {
        return filteredProducts;
    }

    /** Dirección de entrega de la usuaria con sesión activa o cadena vacía si no hay. */
    @NonNull
    public LiveData<String> deliveryAddress() {
        return deliveryAddress;
    }

    /** Categoría seleccionada actualmente ({@link #CATEGORY_ALL} para todas). */
    @NonNull
    public LiveData<String> selectedCategory() {
        return selectedCategory;
    }

    /** Consulta de búsqueda actual. */
    @NonNull
    public LiveData<String> searchQuery() {
        return searchQuery;
    }

    /** Evento de una sola vez emitido al agregar un producto al carrito. */
    @NonNull
    public LiveData<Event<String>> addedToCartEvent() {
        return addedToCartEvent;
    }

    /** Actualiza el filtro de categoría. */
    public void setCategory(@Nullable String category) {
        String next = category == null ? CATEGORY_ALL : category.trim();
        if (!Objects.equals(selectedCategory.getValue(), next)) {
            selectedCategory.setValue(next);
        }
    }

    /** Actualiza el texto de búsqueda. */
    public void setSearchQuery(@Nullable String query) {
        String next = query == null ? "" : query;
        if (!Objects.equals(searchQuery.getValue(), next)) {
            searchQuery.setValue(next);
        }
    }

    /** Restablece la categoría a todas y limpia la búsqueda. */
    public void clearFilters() {
        setCategory(CATEGORY_ALL);
        setSearchQuery("");
    }

    /** Devuelve la consulta actual sin suscripción para mensajes de estado vacío. */
    @NonNull
    public String currentSearchQuery() {
        String current = searchQuery.getValue();
        return current == null ? "" : current;
    }

    /** Agrega una unidad del producto al carrito y emite el evento de confirmación. */
    public void addToCart(@NonNull Product product) {
        if (product == null) {
            return;
        }
        cart.add(product, 1);
        String name = product.getName() == null ? "" : product.getName();
        addedToCartEvent.setValue(new Event<>(name));
    }

    private void applyFilters() {
        List<Product> all = sourceProducts.getValue();
        if (all == null) {
            return;
        }
        String category = selectedCategory.getValue();
        String query = searchQuery.getValue();
        boolean allCategories = category == null || category.trim().isEmpty();

        List<Product> filtered = new ArrayList<>();
        for (Product product : all) {
            if (!allCategories && !category.equals(product.getCategory())) {
                continue;
            }
            String name = product.getName() == null ? "" : product.getName();
            String activeIngredient = product.getActiveIngredient();
            String searchable = activeIngredient == null
                    ? name
                    : name + " " + activeIngredient;
            if (TextMatcher.matches(searchable, query)) {
                filtered.add(product);
            }
        }
        filteredProducts.setValue(Collections.unmodifiableList(filtered));
    }
}
