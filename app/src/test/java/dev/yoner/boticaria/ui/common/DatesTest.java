package dev.yoner.boticaria.ui.common;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import android.content.Context;

import androidx.test.core.app.ApplicationProvider;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

import java.util.Calendar;
import java.util.GregorianCalendar;
import java.util.Locale;

/** Pruebas unitarias de {@link Dates} verificando el formato por idioma en Robolectric. */
@RunWith(RobolectricTestRunner.class)
public class DatesTest {

    private static long fixedDateMillis() {
        Calendar calendar = new GregorianCalendar(2026, Calendar.JANUARY, 15, 12, 0, 0);
        return calendar.getTimeInMillis();
    }

    @Test
    @Config(qualifiers = "es")
    public void shortDateEnEspanolContieneElAnoYNoEstaVacia() {
        Context context = ApplicationProvider.getApplicationContext();
        String formatted = Dates.shortDate(context, fixedDateMillis());

        assertNotNull(formatted);
        assertFalse(formatted.trim().isEmpty());
        assertTrue("Texto esperado con año 2026, fue: " + formatted, formatted.contains("2026"));
        assertTrue("Texto esperado en español, fue: " + formatted,
                formatted.toLowerCase(Locale.ROOT).contains("ene"));
    }

    @Test
    @Config(qualifiers = "en")
    public void shortDateEnInglesContieneElAnoYNoEstaVacia() {
        Context context = ApplicationProvider.getApplicationContext();
        String formatted = Dates.shortDate(context, fixedDateMillis());

        assertNotNull(formatted);
        assertFalse(formatted.trim().isEmpty());
        assertTrue("Texto esperado con año 2026, fue: " + formatted, formatted.contains("2026"));
        assertTrue("Texto esperado en inglés, fue: " + formatted, formatted.contains("Jan"));
        assertNotEquals("ene", formatted.toLowerCase(Locale.ROOT));
    }
}
