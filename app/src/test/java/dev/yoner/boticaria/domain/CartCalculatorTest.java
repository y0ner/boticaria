package dev.yoner.boticaria.domain;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import java.util.Arrays;
import java.util.Collections;

import org.junit.Test;

/** Pruebas unitarias de {@link CartCalculator} y {@link CartSummary}. */
public class CartCalculatorTest {

    @Test
    public void listaVaciaDevuelveTodoEnCeroYEmpty() {
        CartSummary summary = CartCalculator.summarize(Collections.<CartLine>emptyList(), null);

        assertEquals(0, summary.units());
        assertEquals(0L, summary.subtotal());
        assertEquals(0, summary.discountPercent());
        assertNull(summary.couponCode());
        assertEquals(0L, summary.discount());
        assertEquals(0L, summary.shipping());
        assertEquals(0L, summary.total());
        assertFalse(summary.requiresPrescription());
        assertTrue(summary.isEmpty());
    }

    @Test
    public void listaNullDevuelveTodoEnCeroYEmpty() {
        CartSummary summary = CartCalculator.summarize(null, null);

        assertEquals(0, summary.units());
        assertEquals(0L, summary.subtotal());
        assertEquals(0L, summary.shipping());
        assertEquals(0L, summary.total());
        assertTrue(summary.isEmpty());
    }

    @Test
    public void unaYDosUnidadesPaganEnvioDeCincoMil() {
        CartLine oneUnit = new CartLine(1L, "Acetaminofén 500 mg", "img_prod_acetaminofen", 3200L, 1, false);
        CartSummary oneSummary = CartCalculator.summarize(Collections.singletonList(oneUnit), null);

        assertEquals(1, oneSummary.units());
        assertEquals(5000L, oneSummary.shipping());
        assertEquals(8200L, oneSummary.total());
        assertFalse(oneSummary.isEmpty());

        CartLine twoUnits = oneUnit.withQuantity(2);
        CartSummary twoSummary = CartCalculator.summarize(Collections.singletonList(twoUnits), null);

        assertEquals(2, twoSummary.units());
        assertEquals(5000L, twoSummary.shipping());
        assertEquals(11400L, twoSummary.total());
    }

    @Test
    public void tresUnidadesTienenEnvioGratis() {
        CartLine lineA = new CartLine(1L, "Acetaminofén 500 mg", "img_prod_acetaminofen", 3200L, 2, false);
        CartLine lineB = new CartLine(4L, "Vitamina C 1 g efervescente", "img_prod_vitamina_c", 14500L, 1, false);

        CartSummary summary = CartCalculator.summarize(Arrays.asList(lineA, lineB), null);

        assertEquals(3, summary.units());
        assertEquals(20900L, summary.subtotal());
        assertEquals(0L, summary.shipping());
        assertEquals(20900L, summary.total());
    }

    @Test
    public void descuentoSoloSeAplicaAlSubtotalYNuncaAlEnvio() {
        CartLine line = new CartLine(10L, "Producto de prueba", "img_prod_a", 10000L, 1, false);

        CartSummary summary = CartCalculator.summarize(Collections.singletonList(line), Coupons.BOTICARIA10);

        assertEquals(10000L, summary.subtotal());
        assertEquals(10, summary.discountPercent());
        assertEquals(Coupons.BOTICARIA10, summary.couponCode());
        assertEquals(1000L, summary.discount());
        assertEquals(5000L, summary.shipping());
        assertEquals(14000L, summary.total());
    }

    @Test
    public void redondeaDescuentoAhorroCincoSobre4510() {
        CartLine line = new CartLine(5L, "Ibuprofeno 400 mg", "img_prod_ibuprofeno", 4510L, 1, false);

        CartSummary summary = CartCalculator.summarize(Collections.singletonList(line), Coupons.AHORRO5);

        assertEquals(4510L, summary.subtotal());
        assertEquals(5, summary.discountPercent());
        assertEquals(226L, summary.discount());
        assertEquals(5000L, summary.shipping());
        assertEquals(9284L, summary.total());
    }

    @Test
    public void cuponInvalidoDejaDescuentoCeroYCodigoNull() {
        CartLine line = new CartLine(1L, "Acetaminofén 500 mg", "img_prod_acetaminofen", 3200L, 1, false);

        CartSummary summary = CartCalculator.summarize(Collections.singletonList(line), "NOEXISTE");

        assertEquals(0, summary.discountPercent());
        assertNull(summary.couponCode());
        assertEquals(0L, summary.discount());
        assertEquals(5000L, summary.shipping());
        assertEquals(8200L, summary.total());
    }

    @Test
    public void requiresPrescriptionEsTrueSiAlgunaLineaLaPide() {
        CartLine otc = new CartLine(5L, "Ibuprofeno 400 mg", "img_prod_ibuprofeno", 4500L, 1, false);
        CartLine rx = new CartLine(2L, "Amoxicilina 500 mg", "img_prod_amoxicilina", 12900L, 1, true);

        CartSummary withoutRx = CartCalculator.summarize(Collections.singletonList(otc), null);
        CartSummary withRx = CartCalculator.summarize(Arrays.asList(otc, rx), null);

        assertFalse(withoutRx.requiresPrescription());
        assertTrue(withRx.requiresPrescription());
    }

    @Test
    public void calculaEjemploDelContratoConSalud20() {
        CartLine sunscreen = new CartLine(3L, "Protector solar FPS 50", "img_prod_protector_solar", 38000L, 1, false);
        CartLine toothpaste = new CartLine(11L, "Crema dental con flúor", "img_prod_crema_dental", 7900L, 2, false);

        CartSummary summary = CartCalculator.summarize(
                Arrays.asList(sunscreen, toothpaste),
                "  salud20 ");

        assertEquals(3, summary.units());
        assertEquals(53800L, summary.subtotal());
        assertEquals(20, summary.discountPercent());
        assertEquals(Coupons.SALUD20, summary.couponCode());
        assertEquals(10760L, summary.discount());
        assertEquals(0L, summary.shipping());
        assertEquals(43040L, summary.total());
        assertFalse(summary.requiresPrescription());
        assertFalse(summary.isEmpty());
    }
}
