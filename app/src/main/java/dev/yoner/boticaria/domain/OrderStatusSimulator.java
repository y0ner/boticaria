package dev.yoner.boticaria.domain;

/** Simula el avance temporal de un pedido local desde su creación hasta la entrega. */
public final class OrderStatusSimulator {

    public static final long PREPARED_AFTER_MS = 2 * 60_000L;
    public static final long ON_THE_WAY_AFTER_MS = 5 * 60_000L;
    public static final long DELIVERED_AFTER_MS = 15 * 60_000L;

    private static final long MINUTE_MS = 60_000L;

    private OrderStatusSimulator() {
    }

    /**
     * Etapa según el tiempo transcurrido desde {@code createdAtMillis}. Los límites son cerrados
     * por la izquierda; si {@code nowMillis < createdAtMillis}, devuelve {@link OrderStage#RECEIVED}.
     */
    public static OrderStage stageAt(long createdAtMillis, long nowMillis) {
        long elapsed = elapsedSince(createdAtMillis, nowMillis);
        if (elapsed < PREPARED_AFTER_MS) {
            return OrderStage.RECEIVED;
        }
        if (elapsed < ON_THE_WAY_AFTER_MS) {
            return OrderStage.PREPARED;
        }
        if (elapsed < DELIVERED_AFTER_MS) {
            return OrderStage.ON_THE_WAY;
        }
        return OrderStage.DELIVERED;
    }

    /**
     * Minutos restantes hasta {@link OrderStage#DELIVERED}, redondeados hacia arriba; devuelve 0
     * si el pedido ya fue entregado.
     */
    public static int minutesToDelivery(long createdAtMillis, long nowMillis) {
        long elapsed = elapsedSince(createdAtMillis, nowMillis);
        if (elapsed >= DELIVERED_AFTER_MS) {
            return 0;
        }
        long remaining = DELIVERED_AFTER_MS - elapsed;
        return (int) ((remaining + MINUTE_MS - 1L) / MINUTE_MS);
    }

    /**
     * Milisegundos restantes hasta el próximo cambio de etapa, o {@code -1} si ya alcanzó
     * {@link OrderStage#DELIVERED}.
     */
    public static long millisToNextStage(long createdAtMillis, long nowMillis) {
        long elapsed = elapsedSince(createdAtMillis, nowMillis);
        if (elapsed < PREPARED_AFTER_MS) {
            return PREPARED_AFTER_MS - elapsed;
        }
        if (elapsed < ON_THE_WAY_AFTER_MS) {
            return ON_THE_WAY_AFTER_MS - elapsed;
        }
        if (elapsed < DELIVERED_AFTER_MS) {
            return DELIVERED_AFTER_MS - elapsed;
        }
        return -1L;
    }

    private static long elapsedSince(long createdAtMillis, long nowMillis) {
        if (nowMillis <= createdAtMillis) {
            return 0L;
        }
        long diff = nowMillis - createdAtMillis;
        return diff < 0L ? Long.MAX_VALUE : diff;
    }
}
