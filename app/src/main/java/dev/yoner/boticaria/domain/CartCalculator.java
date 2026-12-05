package dev.yoner.boticaria.domain;

import java.util.List;

/** Calcula unidades, subtotal, descuento por cupón, envío y total del carrito. */
public final class CartCalculator {

    public static final long SHIPPING_FEE = 5_000;
    public static final int FREE_SHIPPING_MIN_UNITS = 3;

    private CartCalculator() {
    }

    /**
     * Resume las líneas del carrito aplicando cupón (solo sobre el subtotal) y tarifa de envío:
     * 0 si no hay unidades, {@value #SHIPPING_FEE} para 1 o 2 unidades, y 0 desde
     * {@value #FREE_SHIPPING_MIN_UNITS} unidades.
     */
    public static CartSummary summarize(List<CartLine> lines, String couponCode) {
        int units = 0;
        long subtotal = 0L;
        boolean requiresPrescription = false;

        if (lines != null) {
            for (CartLine line : lines) {
                if (line == null) {
                    continue;
                }
                units += line.quantity();
                subtotal += line.lineTotal();
                if (line.requiresPrescription()) {
                    requiresPrescription = true;
                }
            }
        }

        String normalizedCoupon = Coupons.normalize(couponCode);
        int discountPercent = Coupons.percentFor(normalizedCoupon);
        long discount = discountPercent == 0
                ? 0L
                : Math.round(subtotal * discountPercent / 100.0);
        long shipping = (units == 0 || units >= FREE_SHIPPING_MIN_UNITS) ? 0L : SHIPPING_FEE;
        long total = subtotal - discount + shipping;

        return new CartSummary(
                units,
                subtotal,
                discountPercent,
                normalizedCoupon,
                discount,
                shipping,
                total,
                requiresPrescription);
    }
}
