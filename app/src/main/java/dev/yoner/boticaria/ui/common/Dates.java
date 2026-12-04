package dev.yoner.boticaria.ui.common;

import android.content.Context;
import android.content.res.Configuration;

import androidx.core.os.ConfigurationCompat;
import androidx.core.os.LocaleListCompat;

import java.text.DateFormat;
import java.util.Date;
import java.util.Locale;

/** Utilidades para formatear fechas en el idioma configurado en el contexto. */
public final class Dates {

    private Dates() {
    }

    /**
     * Formatea una marca temporal en milisegundos usando {@link DateFormat#MEDIUM}
     * con el idioma del contexto actual (por ejemplo, {@code "21 nov 2026"} o {@code "Nov 21, 2026"}).
     */
    public static String shortDate(Context context, long millis) {
        Locale locale = resolveLocale(context);
        return DateFormat.getDateInstance(DateFormat.MEDIUM, locale).format(new Date(millis));
    }

    private static Locale resolveLocale(Context context) {
        if (context == null) {
            return Locale.getDefault();
        }
        Configuration configuration = context.getResources().getConfiguration();
        LocaleListCompat locales = ConfigurationCompat.getLocales(configuration);
        Locale primary = locales.isEmpty() ? null : locales.get(0);
        return primary != null ? primary : Locale.getDefault();
    }
}
