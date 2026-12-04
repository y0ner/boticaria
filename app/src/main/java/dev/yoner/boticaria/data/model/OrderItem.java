package dev.yoner.boticaria.data.model;

import androidx.room.Entity;
import androidx.room.ForeignKey;
import androidx.room.Ignore;
import androidx.room.Index;
import androidx.room.PrimaryKey;

/** Línea de pedido que conserva nombre, imagen y precio del producto en el momento de compra. */
@Entity(
        tableName = "order_items",
        foreignKeys = @ForeignKey(
                entity = Order.class,
                parentColumns = "id",
                childColumns = "orderId",
                onDelete = ForeignKey.CASCADE
        ),
        indices = @Index("orderId")
)
public class OrderItem {
    @PrimaryKey(autoGenerate = true)
    private long id;
    private long orderId;
    private long productId;
    private String productName;
    private String imageName;
    private long unitPrice;
    private int quantity;

    public OrderItem() {
    }

    @Ignore
    public OrderItem(
            long orderId,
            long productId,
            String productName,
            String imageName,
            long unitPrice,
            int quantity
    ) {
        this.orderId = orderId;
        this.productId = productId;
        this.productName = productName;
        this.imageName = imageName;
        this.unitPrice = unitPrice;
        this.quantity = quantity;
    }

    public long getId() {
        return id;
    }

    public void setId(long id) {
        this.id = id;
    }

    public long getOrderId() {
        return orderId;
    }

    public void setOrderId(long orderId) {
        this.orderId = orderId;
    }

    public long getProductId() {
        return productId;
    }

    public void setProductId(long productId) {
        this.productId = productId;
    }

    public String getProductName() {
        return productName;
    }

    public void setProductName(String productName) {
        this.productName = productName;
    }

    public String getImageName() {
        return imageName;
    }

    public void setImageName(String imageName) {
        this.imageName = imageName;
    }

    public long getUnitPrice() {
        return unitPrice;
    }

    public void setUnitPrice(long unitPrice) {
        this.unitPrice = unitPrice;
    }

    public int getQuantity() {
        return quantity;
    }

    public void setQuantity(int quantity) {
        this.quantity = quantity;
    }
}
