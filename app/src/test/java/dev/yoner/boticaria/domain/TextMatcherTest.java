package dev.yoner.boticaria.domain;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

/** Pruebas unitarias de {@link TextMatcher}. */
public class TextMatcherTest {

    @Test
    public void casaSinTildesYConVariasPalabras() {
        assertTrue(TextMatcher.matches("Acetaminofén 500 mg", "acetaminofen 500"));
        assertTrue(TextMatcher.matches("Acetaminofén 500 mg", "500 acetaminofen"));
    }

    @Test
    public void casaConEneYMayusculas() {
        assertTrue(TextMatcher.matches("Pañales etapa 3", "PAÑALES"));
    }

    @Test
    public void noCasaCuandoAlgunaPalabraNoEstaPresente() {
        assertFalse(TextMatcher.matches("Ibuprofeno 400 mg", "ibuprofeno 800"));
        assertFalse(TextMatcher.matches(null, "ibuprofeno"));
    }

    @Test
    public void consultaVaciaONullCasaConTodo() {
        assertTrue(TextMatcher.matches("Ibuprofeno 400 mg", ""));
        assertTrue(TextMatcher.matches("Ibuprofeno 400 mg", "   "));
        assertTrue(TextMatcher.matches("Ibuprofeno 400 mg", null));
        assertTrue(TextMatcher.matches(null, null));
    }

    @Test
    public void normalizeQuitaTildesColapsaEspaciosYManejaNull() {
        assertEquals("", TextMatcher.normalize(null));
        assertEquals("acido ascorbico 1 g", TextMatcher.normalize("  Ácido   ascórbico\t1 g "));
        assertEquals("unguento topico", TextMatcher.normalize("Ungüento Tópico"));
    }
}
