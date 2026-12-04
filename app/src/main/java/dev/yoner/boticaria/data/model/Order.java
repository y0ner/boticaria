package dev.yoner.boticaria.data.model;

import androidx.room.Entity;
import androidx.room.ForeignKey;
import androidx.room.Ignore;
import androidx.room.Index;
import androidx.room.PrimaryKey;

/** Pedido local cuyos montos están en pesos enteros y la etapa se calcula desde createdAt. */
@Entity(
        tableName = "orders",
        foreignKeys = {
                @ForeignKey(
                        entity = User.class,
                        parentColumns = "id",
                        childColumns = "userId",
                        onDelete = ForeignKey.CASCADE
                ),
                @ForeignKey(
                        entity = DeliveryDriver.class,
                        parentColumns = "id",
                        childColumns = "driverId"
                )
        },
        indices = {
                @Index("userId"),
                @Index("driverId")
        }
)
public class Order {
    public static final String PAYMENT_CASH = "cash";
    public static final String PAYMENT_CARD_TERMINAL = "card_terminal";

    @PrimaryKey(autoGenerate = true)
    private long id;
    private long userId;
    private long driverId;
    private long subtotal;
    private long discount;
    private long shipping;
    private long total;
    private String couponCode;
    private String paymentMethod;
    private String address;
    private long createdAt;

    public Order() {
    }

    @Ignore
    public Order(
            long userId,
            long driverId,
            long subtotal,
            long discount,
            long shipping,
            long total,
            String couponCode,
            String paymentMethod,
            String address,
            long createdAt
    ) {
        this.userId = userId;
        this.driverId = driverId;
        this.subtotal = subtotal;
        this.discount = discount;
        this.shipping = shipping;
        this.total = total;
        this.couponCode = couponCode;
        this.paymentMethod = paymentMethod;
        this.address = address;
        this.createdAt = createdAt;
    }

    public long getId() {
        return id;
    }

    public void setId(long id) {
        this.id = id;
    }

    public long getUserId() {
        return userId;
    }

    public void setUserId(long userId) {
        this.userId = userId;
    }

    public long getDriverId() {
        return driverId;
    }

    public void setDriverId(long driverId) {
        this.driverId = driverId;
    }

    public long getSubtotal() {
        return subtotal;
    }

    public void setSubtotal(long subtotal) {
        this.subtotal = subtotal;
    }

    public long getDiscount() {
        return discount;
    }

    public void setDiscount(long discount) {
        this.discount = discount;
    }

    public long getShipping() {
        return shipping;
    }

    public void setShipping(long shipping) {
        this.shipping = shipping;
    }

    public long getTotal() {
        return total;
    }

    public void setTotal(long total) {
        this.total = total;
    }

    public String getCouponCode() {
        return couponCode;
    }

    public void setCouponCode(String couponCode) {
        this.couponCode = couponCode;
    }

    public String getPaymentMethod() {
        return paymentMethod;
    }

    public void setPaymentMethod(String paymentMethod) {
        this.paymentMethod = paymentMethod;
    }

    public String getAddress() {
        return address;
    }

    public void setAddress(String address) {
        this.address = address;
    }

    public long getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(long createdAt) {
        this.createdAt = createdAt;
    }
}
