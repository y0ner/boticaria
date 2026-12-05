package dev.yoner.boticaria.ui.common;

import android.annotation.SuppressLint;
import android.content.Context;

import androidx.annotation.DrawableRes;

/** Utilidades para resolver identificadores de recursos gráficos de la aplicación. */
public final class Images {

    private static final String DRAWABLE_PREFIX = "drawable:";

    private Images() {
    }

    /**
     * Devuelve el id del recurso drawable para nombres como {@code "img_prod_x"} o
     * {@code "drawable:img_rx_demo_1"}, o {@code 0} si el valor es nulo, está vacío,
     * representa una ruta de archivo (empieza por {@code /}) o no existe.
     */
    @SuppressLint("DiscouragedApi")
    public static @DrawableRes int drawableId(Context context, String nameOrPath) {
        if (context == null || nameOrPath == null) {
            return 0;
        }
        String trimmed = nameOrPath.trim();
        if (trimmed.isEmpty() || trimmed.startsWith("/")) {
            return 0;
        }
        String resourceName = trimmed.startsWith(DRAWABLE_PREFIX)
                ? trimmed.substring(DRAWABLE_PREFIX.length()).trim()
                : trimmed;
        if (resourceName.isEmpty() || resourceName.startsWith("/")) {
            return 0;
        }
        return context.getResources().getIdentifier(
                resourceName,
                "drawable",
                context.getPackageName()
        );
    }
}
