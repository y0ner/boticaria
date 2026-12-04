package dev.yoner.boticaria.domain;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

/** Pruebas unitarias de {@link PrescriptionState}. */
public class PrescriptionStateTest {

    @Test
    public void orderIdNullDevuelveAvailableSinImportarLaEtapa() {
        assertEquals(PrescriptionState.AVAILABLE, PrescriptionState.of(null, null));
        assertEquals(PrescriptionState.AVAILABLE, PrescriptionState.of(null, OrderStage.RECEIVED));
        assertEquals(PrescriptionState.AVAILABLE, PrescriptionState.of(null, OrderStage.DELIVERED));
    }

    @Test
    public void orderIdConEtapaDeliveredDevuelveUsed() {
        assertEquals(PrescriptionState.USED, PrescriptionState.of(1038L, OrderStage.DELIVERED));
    }

    @Test
    public void orderIdConEtapasNoEntregadasDevuelveAttached() {
        assertEquals(PrescriptionState.ATTACHED, PrescriptionState.of(1039L, OrderStage.RECEIVED));
        assertEquals(PrescriptionState.ATTACHED, PrescriptionState.of(1039L, OrderStage.PREPARED));
        assertEquals(PrescriptionState.ATTACHED, PrescriptionState.of(1039L, OrderStage.ON_THE_WAY));
    }

    @Test
    public void orderIdConEtapaNullDevuelveAttached() {
        assertEquals(PrescriptionState.ATTACHED, PrescriptionState.of(1039L, null));
    }
}
