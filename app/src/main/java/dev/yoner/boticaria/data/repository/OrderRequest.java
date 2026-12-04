package dev.yoner.boticaria.data.repository;

import dev.yoner.boticaria.domain.CartLine;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Datos de entrada validados para registrar un pedido local. */
public final class OrderRequest {

    private final List<CartLine> lines;
    private final long driverId;
    private final String paymentMethod;
    private final String couponCode;
    private final String address;
    private final Long prescriptionId;

    /** Construye la solicitud de pedido con una copia inmutable de las líneas del carrito. */
    public OrderRequest(List<CartLine> lines, long driverId, String paymentMethod,
                        String couponCode, String address, Long prescriptionId) {
        this.lines = lines == null
                ? Collections.emptyList()
                : Collections.unmodifiableList(new ArrayList<>(lines));
        this.driverId = driverId;
        this.paymentMethod = paymentMethod;
        this.couponCode = couponCode;
        this.address = address;
        this.prescriptionId = prescriptionId;
    }

    public List<CartLine> lines() {
        return lines;
    }

    public long driverId() {
        return driverId;
    }

    public String paymentMethod() {
        return paymentMethod;
    }

    public String couponCode() {
        return couponCode;
    }

    public String address() {
        return address;
    }

    public Long prescriptionId() {
        return prescriptionId;
    }
}
