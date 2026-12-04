package dev.yoner.boticaria.domain;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

/** Pruebas unitarias de {@link OrderStatusSimulator} y {@link OrderStage}. */
public class OrderStatusSimulatorTest {

    private static final long CREATED_AT = 1_700_000_000_000L;

    @Test
    public void etapaEnCeroYAntesDeDosMinutosEsReceived() {
        assertEquals(OrderStage.RECEIVED, OrderStatusSimulator.stageAt(CREATED_AT, CREATED_AT));
        assertEquals(OrderStage.RECEIVED, OrderStatusSimulator.stageAt(CREATED_AT, CREATED_AT + 119_999L));
    }

    @Test
    public void etapaEntreDosYAntesDeCincoMinutosEsPrepared() {
        assertEquals(OrderStage.PREPARED, OrderStatusSimulator.stageAt(CREATED_AT, CREATED_AT + 120_000L));
        assertEquals(OrderStage.PREPARED, OrderStatusSimulator.stageAt(CREATED_AT, CREATED_AT + 299_999L));
    }

    @Test
    public void etapaEntreCincoYAntesDeQuinceMinutosEsOnTheWay() {
        assertEquals(OrderStage.ON_THE_WAY, OrderStatusSimulator.stageAt(CREATED_AT, CREATED_AT + 300_000L));
        assertEquals(OrderStage.ON_THE_WAY, OrderStatusSimulator.stageAt(CREATED_AT, CREATED_AT + 899_999L));
    }

    @Test
    public void etapaDesdeQuinceMinutosEsDelivered() {
        assertEquals(OrderStage.DELIVERED, OrderStatusSimulator.stageAt(CREATED_AT, CREATED_AT + 900_000L));
        assertEquals(OrderStage.DELIVERED, OrderStatusSimulator.stageAt(CREATED_AT, CREATED_AT + 1_200_000L));
    }

    @Test
    public void etapaConNowAnteriorACreatedAtEsReceived() {
        assertEquals(OrderStage.RECEIVED, OrderStatusSimulator.stageAt(CREATED_AT, CREATED_AT - 5_000L));
    }

    @Test
    public void minutesToDeliveryRedondeaHaciaArribaYEsCeroAlEntregar() {
        assertEquals(15, OrderStatusSimulator.minutesToDelivery(CREATED_AT, CREATED_AT));
        assertEquals(1, OrderStatusSimulator.minutesToDelivery(CREATED_AT, CREATED_AT + 14 * 60_000L + 1L));
        assertEquals(0, OrderStatusSimulator.minutesToDelivery(CREATED_AT, CREATED_AT + 15 * 60_000L));
        assertEquals(0, OrderStatusSimulator.minutesToDelivery(CREATED_AT, CREATED_AT + 20 * 60_000L));
    }

    @Test
    public void millisToNextStageCalculaRestanteYMenosUnoSiEntregado() {
        assertEquals(120_000L, OrderStatusSimulator.millisToNextStage(CREATED_AT, CREATED_AT));
        assertEquals(180_000L, OrderStatusSimulator.millisToNextStage(CREATED_AT, CREATED_AT + 2 * 60_000L));
        assertEquals(540_000L, OrderStatusSimulator.millisToNextStage(CREATED_AT, CREATED_AT + 6 * 60_000L));
        assertEquals(-1L, OrderStatusSimulator.millisToNextStage(CREATED_AT, CREATED_AT + 15 * 60_000L));
        assertEquals(-1L, OrderStatusSimulator.millisToNextStage(CREATED_AT, CREATED_AT + 25 * 60_000L));
    }

    @Test
    public void stepNumberDeLasCuatroEtapasEsUnoACuatro() {
        assertEquals(1, OrderStage.RECEIVED.stepNumber());
        assertEquals(2, OrderStage.PREPARED.stepNumber());
        assertEquals(3, OrderStage.ON_THE_WAY.stepNumber());
        assertEquals(4, OrderStage.DELIVERED.stepNumber());
    }
}
