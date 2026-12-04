package dev.yoner.boticaria.domain;

/** Estado de disponibilidad de una fórmula médica respecto a los pedidos. */
public enum PrescriptionState {
    AVAILABLE,
    ATTACHED,
    USED;

    /**
     * Calcula el estado de la receta: {@code AVAILABLE} si {@code orderId} es {@code null};
     * {@code USED} si el pedido ya está en {@link OrderStage#DELIVERED}; y {@code ATTACHED}
     * en cualquier otra etapa (o si {@code orderStage} es {@code null} teniendo {@code orderId}).
     */
    public static PrescriptionState of(Long orderId, OrderStage orderStage) {
        if (orderId == null) {
            return AVAILABLE;
        }
        return orderStage == OrderStage.DELIVERED ? USED : ATTACHED;
    }
}
