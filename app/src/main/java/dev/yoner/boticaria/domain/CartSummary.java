package dev.yoner.boticaria.domain;

import java.util.Objects;

/** Resumen inmutable de totales, envío y descuento del carrito. */
public final class CartSummary {

    private final int units;
    private final long subtotal;
    private final int discountPercent;
    private final String couponCode;
    private final long discount;
    private final long shipping;
    private final long total;
    private final boolean requiresPrescription;

    CartSummary(
            int units,
            long subtotal,
            int discountPercent,
            String couponCode,
            long discount,
            long shipping,
            long total,
            boolean requiresPrescription) {
        this.units = units;
        this.subtotal = subtotal;
        this.discountPercent = discountPercent;
        this.couponCode = couponCode;
        this.discount = discount;
        this.shipping = shipping;
        this.total = total;
        this.requiresPrescription = requiresPrescription;
    }

    public int units() {
        return units;
    }

    public long subtotal() {
        return subtotal;
    }

    public int discountPercent() {
        return discountPercent;
    }

    public String couponCode() {
        return couponCode;
    }

    public long discount() {
        return discount;
    }

    public long shipping() {
        return shipping;
    }

    public long total() {
        return total;
    }

    public boolean requiresPrescription() {
        return requiresPrescription;
    }

    public boolean isEmpty() {
        return units == 0;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof CartSummary)) {
            return false;
        }
        CartSummary other = (CartSummary) o;
        return units == other.units
                && subtotal == other.subtotal
                && discountPercent == other.discountPercent
                && discount == other.discount
                && shipping == other.shipping
                && total == other.total
                && requiresPrescription == other.requiresPrescription
                && Objects.equals(couponCode, other.couponCode);
    }

    @Override
    public int hashCode() {
        return Objects.hash(
                units,
                subtotal,
                discountPercent,
                couponCode,
                discount,
                shipping,
                total,
                requiresPrescription);
    }

    @Override
    public String toString() {
        return "CartSummary{"
                + "units=" + units
                + ", subtotal=" + subtotal
                + ", discountPercent=" + discountPercent
                + ", couponCode='" + couponCode + '\''
                + ", discount=" + discount
                + ", shipping=" + shipping
                + ", total=" + total
                + ", requiresPrescription=" + requiresPrescription
                + '}';
    }
}
