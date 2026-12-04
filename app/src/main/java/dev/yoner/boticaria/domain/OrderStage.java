package dev.yoner.boticaria.domain;

/** Etapas secuenciales por las que avanza un pedido simulado. */
public enum OrderStage {
    RECEIVED(1),
    PREPARED(2),
    ON_THE_WAY(3),
    DELIVERED(4);

    private final int stepNumber;

    OrderStage(int stepNumber) {
        this.stepNumber = stepNumber;
    }

    /** Número de paso del 1 al 4 correspondiente a esta etapa. */
    public int stepNumber() {
        return stepNumber;
    }
}
