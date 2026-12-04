package dev.yoner.boticaria.domain;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

/** Pruebas unitarias de {@link CartLine}. */
public class CartLineTest {

    @Test(expected = IllegalArgumentException.class)
    public void rechazaCantidadCero() {
        new CartLine(1L, "Acetaminofén 500 mg", "img_prod_acetaminofen", 3200L, 0, false);
    }

    @Test(expected = IllegalArgumentException.class)
    public void rechazaCantidadNegativa() {
        new CartLine(1L, "Acetaminofén 500 mg", "img_prod_acetaminofen", 3200L, -2, false);
    }

    @Test(expected = IllegalArgumentException.class)
    public void rechazaPrecioNegativo() {
        new CartLine(1L, "Acetaminofén 500 mg", "img_prod_acetaminofen", -1L, 1, false);
    }

    @Test
    public void permitePrecioCeroConCantidadValida() {
        CartLine freeSample = new CartLine(99L, "Muestra", "img_sample", 0L, 1, false);
        assertEquals(0L, freeSample.lineTotal());
    }

    @Test
    public void calculaLineTotalMultiplicandoPrecioYCantidad() {
        CartLine line = new CartLine(11L, "Crema dental con flúor", "img_prod_crema_dental", 7900L, 2, false);
        assertEquals(15800L, line.lineTotal());

        CartLine highTotal = new CartLine(12L, "Lote", "img_lote", 1_000_000_000L, 3, false);
        assertEquals(3_000_000_000L, highTotal.lineTotal());
    }

    @Test
    public void withQuantityDevuelveCopiaSinModificarElOriginal() {
        CartLine original = new CartLine(2L, "Amoxicilina 500 mg", "img_prod_amoxicilina", 12900L, 1, true);
        CartLine updated = original.withQuantity(4);

        assertEquals(1, original.quantity());
        assertEquals(12900L, original.lineTotal());

        assertEquals(4, updated.quantity());
        assertEquals(51600L, updated.lineTotal());
        assertEquals(original.productId(), updated.productId());
        assertEquals(original.name(), updated.name());
        assertEquals(original.imageName(), updated.imageName());
        assertEquals(original.unitPrice(), updated.unitPrice());
        assertTrue(updated.requiresPrescription());
    }

    @Test(expected = IllegalArgumentException.class)
    public void withQuantityRechazaCantidadInvalida() {
        CartLine original = new CartLine(1L, "Acetaminofén 500 mg", "img_prod_acetaminofen", 3200L, 2, false);
        original.withQuantity(0);
    }

    @Test
    public void equalsYHashCodeComparanTodosLosCampos() {
        CartLine a = new CartLine(1L, "Producto", "img_a", 5000L, 2, true);
        CartLine b = new CartLine(1L, "Producto", "img_a", 5000L, 2, true);
        CartLine differentQty = new CartLine(1L, "Producto", "img_a", 5000L, 3, true);
        CartLine differentRx = new CartLine(1L, "Producto", "img_a", 5000L, 2, false);

        assertEquals(a, b);
        assertEquals(a.hashCode(), b.hashCode());
        assertNotEquals(a, differentQty);
        assertNotEquals(a, differentRx);
        assertFalse(a.toString().isEmpty());
    }
}
