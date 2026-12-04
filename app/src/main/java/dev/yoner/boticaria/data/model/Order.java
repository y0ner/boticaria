package dev.yoner.boticaria.data.model;

import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "orders")
public class Order {
    @PrimaryKey(autoGenerate = true)
    private int id;
    private int userId;
    private int deliveryDriverId;
    private int prescriptionId;
    private double totalPrice;
    private String address;
    private String status; // "Pendiente", "Preparando", "En camino", "Entregado"
    private String createdAt;
    private boolean isSynced; // true si ya se sincronizó con el webservice/nube, false si se guardó offline
    private String paymentMethod; // "Tarjeta" o "Contraentrega"
    private String couponCode;    // Código de cupón aplicado (puede ser null)
    private double discount;      // Descuento aplicado por cupón

    @androidx.room.Ignore
    public Order(int userId, int deliveryDriverId, int prescriptionId, double totalPrice, String address, String status, String createdAt, boolean isSynced) {
        this.userId = userId;
        this.deliveryDriverId = deliveryDriverId;
        this.prescriptionId = prescriptionId;
        this.totalPrice = totalPrice;
        this.address = address;
        this.status = status;
        this.createdAt = createdAt;
        this.isSynced = isSynced;
        this.paymentMethod = "Tarjeta";
        this.couponCode = null;
        this.discount = 0.0;
    }

    public Order(int userId, int deliveryDriverId, int prescriptionId, double totalPrice, String address, String status, String createdAt, boolean isSynced, String paymentMethod, String couponCode, double discount) {
        this.userId = userId;
        this.deliveryDriverId = deliveryDriverId;
        this.prescriptionId = prescriptionId;
        this.totalPrice = totalPrice;
        this.address = address;
        this.status = status;
        this.createdAt = createdAt;
        this.isSynced = isSynced;
        this.paymentMethod = paymentMethod;
        this.couponCode = couponCode;
        this.discount = discount;
    }

    // Getters and Setters
    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    public int getUserId() { return userId; }
    public void setUserId(int userId) { this.userId = userId; }

    public int getDeliveryDriverId() { return deliveryDriverId; }
    public void setDeliveryDriverId(int deliveryDriverId) { this.deliveryDriverId = deliveryDriverId; }

    public int getPrescriptionId() { return prescriptionId; }
    public void setPrescriptionId(int prescriptionId) { this.prescriptionId = prescriptionId; }

    public double getTotalPrice() { return totalPrice; }
    public void setTotalPrice(double totalPrice) { this.totalPrice = totalPrice; }

    public String getAddress() { return address; }
    public void setAddress(String address) { this.address = address; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getCreatedAt() { return createdAt; }
    public void setCreatedAt(String createdAt) { this.createdAt = createdAt; }

    public boolean isSynced() { return isSynced; }
    public void setSynced(boolean synced) { isSynced = synced; }

    public String getPaymentMethod() { return paymentMethod; }
    public void setPaymentMethod(String paymentMethod) { this.paymentMethod = paymentMethod; }

    public String getCouponCode() { return couponCode; }
    public void setCouponCode(String couponCode) { this.couponCode = couponCode; }

    public double getDiscount() { return discount; }
    public void setDiscount(double discount) { this.discount = discount; }
}
