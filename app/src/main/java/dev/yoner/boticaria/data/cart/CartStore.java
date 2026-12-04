package dev.yoner.boticaria.data.cart;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import dev.yoner.boticaria.data.model.Product;
import dev.yoner.boticaria.domain.CartLine;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Carrito en memoria compartido por las pantallas; debe usarse solo desde el hilo principal. */
public final class CartStore {

    private final MutableLiveData<List<CartLine>> lines = new MutableLiveData<>(Collections.emptyList());
    private final MutableLiveData<Integer> unitCount = new MutableLiveData<>(0);

    /** Crea un carrito vacío. */
    public CartStore() {
    }

    /** Líneas actuales del carrito en orden de inserción (lista inmutable). */
    public LiveData<List<CartLine>> lines() {
        return lines;
    }

    /** Suma total de unidades en el carrito. */
    public LiveData<Integer> unitCount() {
        return unitCount;
    }

    /** Copia inmutable instantánea de las líneas actuales del carrito. */
    public List<CartLine> snapshot() {
        List<CartLine> current = lines.getValue();
        return current == null ? Collections.emptyList() : current;
    }

    /** Agrega un producto al carrito o suma {@code quantity} si ya existe; {@code quantity >= 1}. */
    public void add(Product product, int quantity) {
        if (product == null) {
            throw new IllegalArgumentException("Producto requerido");
        }
        if (quantity < 1) {
            throw new IllegalArgumentException("La cantidad debe ser al menos 1");
        }
        List<CartLine> next = new ArrayList<>(snapshot());
        int index = indexOfProduct(next, product.getId());
        if (index >= 0) {
            CartLine existing = next.get(index);
            next.set(index, existing.withQuantity(existing.quantity() + quantity));
        } else {
            next.add(new CartLine(
                    product.getId(),
                    product.getName(),
                    product.getImageName(),
                    product.getPrice(),
                    quantity,
                    product.isRequiresPrescription()
            ));
        }
        publish(next);
    }

    /** Incrementa en 1 la cantidad del producto si está en el carrito. */
    public void increment(long productId) {
        List<CartLine> next = new ArrayList<>(snapshot());
        int index = indexOfProduct(next, productId);
        if (index < 0) {
            return;
        }
        CartLine existing = next.get(index);
        next.set(index, existing.withQuantity(existing.quantity() + 1));
        publish(next);
    }

    /** Decrementa en 1 la cantidad del producto o lo retira si tenía 1 unidad. */
    public void decrement(long productId) {
        List<CartLine> next = new ArrayList<>(snapshot());
        int index = indexOfProduct(next, productId);
        if (index < 0) {
            return;
        }
        CartLine existing = next.get(index);
        if (existing.quantity() <= 1) {
            next.remove(index);
        } else {
            next.set(index, existing.withQuantity(existing.quantity() - 1));
        }
        publish(next);
    }

    /** Elimina la línea del producto indicado si existe en el carrito. */
    public void remove(long productId) {
        List<CartLine> next = new ArrayList<>(snapshot());
        int index = indexOfProduct(next, productId);
        if (index < 0) {
            return;
        }
        next.remove(index);
        publish(next);
    }

    /** Vacía todas las líneas del carrito. */
    public void clear() {
        if (snapshot().isEmpty()) {
            return;
        }
        lines.setValue(Collections.emptyList());
        unitCount.setValue(0);
    }

    private int indexOfProduct(List<CartLine> items, long productId) {
        for (int i = 0; i < items.size(); i++) {
            if (items.get(i).productId() == productId) {
                return i;
            }
        }
        return -1;
    }

    private void publish(List<CartLine> next) {
        int units = 0;
        for (CartLine line : next) {
            units += line.quantity();
        }
        lines.setValue(Collections.unmodifiableList(new ArrayList<>(next)));
        unitCount.setValue(units);
    }
}
