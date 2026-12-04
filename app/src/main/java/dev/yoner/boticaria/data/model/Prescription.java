package dev.yoner.boticaria.data.model;

import androidx.room.Entity;
import androidx.room.ForeignKey;
import androidx.room.Ignore;
import androidx.room.Index;
import androidx.room.PrimaryKey;

/** Fórmula médica asociada a una usuaria y opcionalmente vinculada a un pedido. */
@Entity(
        tableName = "prescriptions",
        foreignKeys = @ForeignKey(
                entity = User.class,
                parentColumns = "id",
                childColumns = "userId",
                onDelete = ForeignKey.CASCADE
        ),
        indices = {
                @Index("userId"),
                @Index("orderId")
        }
)
public class Prescription {
    @PrimaryKey(autoGenerate = true)
    private long id;
    private long userId;
    private String title;
    private String imagePath;
    private String notes;
    private long createdAt;
    private boolean consentAccepted;
    private Long orderId;

    public Prescription() {
    }

    @Ignore
    public Prescription(
            long userId,
            String title,
            String imagePath,
            String notes,
            long createdAt,
            boolean consentAccepted,
            Long orderId
    ) {
        this.userId = userId;
        this.title = title;
        this.imagePath = imagePath;
        this.notes = notes;
        this.createdAt = createdAt;
        this.consentAccepted = consentAccepted;
        this.orderId = orderId;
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

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getImagePath() {
        return imagePath;
    }

    public void setImagePath(String imagePath) {
        this.imagePath = imagePath;
    }

    public String getNotes() {
        return notes;
    }

    public void setNotes(String notes) {
        this.notes = notes;
    }

    public long getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(long createdAt) {
        this.createdAt = createdAt;
    }

    public boolean isConsentAccepted() {
        return consentAccepted;
    }

    public void setConsentAccepted(boolean consentAccepted) {
        this.consentAccepted = consentAccepted;
    }

    public Long getOrderId() {
        return orderId;
    }

    public void setOrderId(Long orderId) {
        this.orderId = orderId;
    }
}
