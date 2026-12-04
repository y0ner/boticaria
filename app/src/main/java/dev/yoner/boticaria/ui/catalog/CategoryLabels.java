package dev.yoner.boticaria.ui.catalog;

import androidx.annotation.Nullable;
import androidx.annotation.StringRes;

import dev.yoner.boticaria.R;
import dev.yoner.boticaria.data.model.Product;

/** Traduce las constantes de categoría de {@link Product} a recursos de texto localizados. */
public final class CategoryLabels {

    private CategoryLabels() {
    }

    /** Devuelve el identificador de cadena correspondiente a la categoría indicada. */
    @StringRes
    public static int labelRes(@Nullable String category) {
        if (Product.CATEGORY_MEDICINES.equals(category)) {
            return R.string.category_medicines;
        }
        if (Product.CATEGORY_PERSONAL_CARE.equals(category)) {
            return R.string.category_personal_care;
        }
        if (Product.CATEGORY_BABY.equals(category)) {
            return R.string.category_baby;
        }
        if (Product.CATEGORY_WELLNESS.equals(category)) {
            return R.string.category_wellness;
        }
        return R.string.category_other;
    }
}
