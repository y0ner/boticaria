package dev.yoner.boticaria.domain;

import java.util.Objects;

/** Línea inmutable del carrito con un producto y su cantidad. */
public final class CartLine {

    private final long productId;
    private final String name;
    private final String imageName;
    private final long unitPrice;
    private final int quantity;
    private final boolean requiresPrescription;

    /**
     * Crea una línea validando que {@code quantity >= 1} y {@code unitPrice >= 0}.
     *
     * @throws IllegalArgumentException si la cantidad o el precio unitario son inválidos.
     */
    public CartLine(
            long productId,
            String name,
            String imageName,
            long unitPrice,
            int quantity,
            boolean requiresPrescription) {
        if (quantity < 1) {
            throw new IllegalArgumentException("La cantidad debe ser al menos 1: " + quantity);
        }
        if (unitPrice < 0) {
            throw new IllegalArgumentException("El precio unitario no puede ser negativo: " + unitPrice);
        }
        this.productId = productId;
        this.name = name;
        this.imageName = imageName;
        this.unitPrice = unitPrice;
        this.quantity = quantity;
        this.requiresPrescription = requiresPrescription;
    }

    public long productId() {
        return productId;
    }

    public String name() {
        return name;
    }

    public String imageName() {
        return imageName;
    }

    public long unitPrice() {
        return unitPrice;
    }

    public int quantity() {
        return quantity;
    }

    public boolean requiresPrescription() {
        return requiresPrescription;
    }

    /** Total de la línea en pesos enteros ({@code unitPrice * quantity}). */
    public long lineTotal() {
        return unitPrice * quantity;
    }

    /** Devuelve una copia con la nueva cantidad sin alterar esta instancia. */
    public CartLine withQuantity(int quantity) {
        return new CartLine(productId, name, imageName, unitPrice, quantity, requiresPrescription);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof CartLine)) {
            return false;
        }
        CartLine other = (CartLine) o;
        return productId == other.productId
                && unitPrice == other.unitPrice
                && quantity == other.quantity
                && requiresPrescription == other.requiresPrescription
                && Objects.equals(name, other.name)
                && Objects.equals(imageName, other.imageName);
    }

    @Override
    public int hashCode() {
        return Objects.hash(productId, name, imageName, unitPrice, quantity, requiresPrescription);
    }

    @Override
    public String toString() {
        return "CartLine{"
                + "productId=" + productId
                + ", name='" + name + '\''
                + ", imageName='" + imageName + '\''
                + ", unitPrice=" + unitPrice
                + ", quantity=" + quantity
                + ", requiresPrescription=" + requiresPrescription
                + '}';
    }
}
