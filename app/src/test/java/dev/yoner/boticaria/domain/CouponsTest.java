package dev.yoner.boticaria.domain;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

/** Pruebas unitarias de {@link Coupons}. */
public class CouponsTest {

    @Test
    public void devuelveElPorcentajeDeLosCuatroCodigosValidos() {
        assertEquals(10, Coupons.percentFor(Coupons.BOTICARIA10));
        assertEquals(20, Coupons.percentFor(Coupons.SALUD20));
        assertEquals(15, Coupons.percentFor(Coupons.BIENVENIDA15));
        assertEquals(5, Coupons.percentFor(Coupons.AHORRO5));

        assertTrue(Coupons.isValid(Coupons.BOTICARIA10));
        assertTrue(Coupons.isValid(Coupons.SALUD20));
        assertTrue(Coupons.isValid(Coupons.BIENVENIDA15));
        assertTrue(Coupons.isValid(Coupons.AHORRO5));
    }

    @Test
    public void aceptaMinusculasYEspaciosAlrededor() {
        assertEquals(20, Coupons.percentFor("  salud20 "));
        assertEquals("SALUD20", Coupons.normalize("  salud20 "));
        assertTrue(Coupons.isValid("  salud20 "));

        assertEquals(15, Coupons.percentFor(" bienvenida15 "));
        assertEquals("BIENVENIDA15", Coupons.normalize(" bienvenida15 "));
    }

    @Test
    public void codigoInexistenteDevuelveCeroYNormalizeNull() {
        assertEquals(0, Coupons.percentFor("DESCUENTO99"));
        assertNull(Coupons.normalize("DESCUENTO99"));
        assertFalse(Coupons.isValid("DESCUENTO99"));
    }

    @Test
    public void cadenaVaciaDevuelveCeroYNormalizeNull() {
        assertEquals(0, Coupons.percentFor(""));
        assertNull(Coupons.normalize(""));
        assertFalse(Coupons.isValid(""));

        assertEquals(0, Coupons.percentFor("   "));
        assertNull(Coupons.normalize("   "));
        assertFalse(Coupons.isValid("   "));
    }

    @Test
    public void nullDevuelveCeroYNormalizeNull() {
        assertEquals(0, Coupons.percentFor(null));
        assertNull(Coupons.normalize(null));
        assertFalse(Coupons.isValid(null));
    }
}
