package dev.yoner.boticaria.ui;

import androidx.annotation.IdRes;

/** Contrato de navegación principal implementado por {@link dev.yoner.boticaria.MainActivity}. */
public interface MainNavigator {

    /** Selecciona la pestaña indicada y vacía la pila de navegación atrás. */
    void showTab(@IdRes int tabId);

    /** Abre el detalle del producto indicado agregándolo a la pila de navegación atrás. */
    void showProductDetail(long productId);
}
