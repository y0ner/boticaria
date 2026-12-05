package dev.yoner.boticaria.ui.prescription;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import dev.yoner.boticaria.data.model.Prescription;
import dev.yoner.boticaria.domain.PrescriptionState;

import java.util.Objects;

/** Elemento de lista que agrupa una fórmula médica con su estado real y número de pedido. */
public final class PrescriptionItem {

    private final Prescription prescription;
    private final PrescriptionState state;
    @Nullable
    private final Long orderId;

    /** Crea el elemento inmutable para mostrar en la lista o detalle de recetas. */
    public PrescriptionItem(
            @NonNull Prescription prescription,
            @NonNull PrescriptionState state,
            @Nullable Long orderId
    ) {
        this.prescription = Objects.requireNonNull(prescription, "prescription requerida");
        this.state = Objects.requireNonNull(state, "state requerido");
        this.orderId = orderId;
    }

    @NonNull
    public Prescription getPrescription() {
        return prescription;
    }

    @NonNull
    public PrescriptionState getState() {
        return state;
    }

    @Nullable
    public Long getOrderId() {
        return orderId;
    }

    public long getId() {
        return prescription.getId();
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof PrescriptionItem)) {
            return false;
        }
        PrescriptionItem other = (PrescriptionItem) o;
        return prescription.getId() == other.prescription.getId()
                && prescription.getUserId() == other.prescription.getUserId()
                && prescription.getCreatedAt() == other.prescription.getCreatedAt()
                && prescription.isConsentAccepted() == other.prescription.isConsentAccepted()
                && Objects.equals(prescription.getTitle(), other.prescription.getTitle())
                && Objects.equals(prescription.getImagePath(), other.prescription.getImagePath())
                && Objects.equals(prescription.getNotes(), other.prescription.getNotes())
                && Objects.equals(prescription.getOrderId(), other.prescription.getOrderId())
                && state == other.state
                && Objects.equals(orderId, other.orderId);
    }

    @Override
    public int hashCode() {
        return Objects.hash(
                prescription.getId(),
                prescription.getUserId(),
                prescription.getTitle(),
                prescription.getImagePath(),
                prescription.getNotes(),
                prescription.getCreatedAt(),
                prescription.isConsentAccepted(),
                prescription.getOrderId(),
                state,
                orderId
        );
    }
}
