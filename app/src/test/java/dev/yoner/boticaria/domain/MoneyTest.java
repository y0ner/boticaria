package dev.yoner.boticaria.domain;

import static org.junit.Assert.assertEquals;

import java.util.Locale;

import org.junit.Test;

/** Pruebas unitarias de {@link Money}. */
public class MoneyTest {

    @Test
    public void formateaCeroConSignoYEspacio() {
        assertEquals("$ 0", Money.format(0));
    }

    @Test
    public void formateaCentenasSinSeparadorDeMiles() {
        assertEquals("$ 999", Money.format(999));
    }

    @Test
    public void formateaMilConPuntoDeMiles() {
        assertEquals("$ 1.000", Money.format(1000));
    }

    @Test
    public void formateaDecenasDeMiles() {
        assertEquals("$ 12.900", Money.format(12900));
    }

    @Test
    public void formateaMillonesConMultiplesPuntos() {
        assertEquals("$ 1.234.567", Money.format(1234567));
    }

    @Test
    public void formateaNegativosConSignoAntesDelSimbolo() {
        assertEquals("-$ 5.000", Money.format(-5000));
        assertEquals("-$ 500", Money.format(-500));
    }

    @Test
    public void mantieneFormatoSinImportarElLocaleDelSistema() {
        Locale previous = Locale.getDefault();
        try {
            Locale.setDefault(Locale.US);
            assertEquals("$ 1.234.567", Money.format(1234567));
            assertEquals("-$ 5.000", Money.format(-5000));
        } finally {
            Locale.setDefault(previous);
        }
    }
}
