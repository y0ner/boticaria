package dev.yoner.boticaria.ui.common;

/**
 * Envoltorio para eventos de una sola vez emitidos a través de {@code LiveData}.
 * Está pensado para consumirse desde el hilo principal.
 */
public final class Event<T> {

    private final T content;
    private boolean consumed;

    /** Crea un evento pendiente con el contenido indicado. */
    public Event(T content) {
        this.content = content;
    }

    /** Devuelve el contenido la primera vez y {@code null} en las llamadas siguientes. */
    public T consume() {
        if (consumed) {
            return null;
        }
        consumed = true;
        return content;
    }

    /** Devuelve el contenido sin marcar el evento como consumido. */
    public T peek() {
        return content;
    }
}
