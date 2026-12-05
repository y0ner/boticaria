package dev.yoner.boticaria.data.repository;

import androidx.annotation.StringRes;

/** Resultado asíncrono de una operación del repositorio entregado en el hilo principal. */
public interface Callback<T> {

    /** Se invoca cuando la operación finaliza correctamente. */
    void onSuccess(T value);

    /** Se invoca cuando ocurre una falla de validación o persistencia. */
    void onError(@StringRes int message);
}
