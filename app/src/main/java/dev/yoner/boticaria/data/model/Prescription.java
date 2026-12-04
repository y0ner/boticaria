package dev.yoner.boticaria.data.model;

import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "prescriptions")
public class Prescription {
    @PrimaryKey(autoGenerate = true)
    private int id;
    private int userId;
    private String imageUrl;      // Ruta local de la imagen (URI o path del dispositivo)
    private String notes;
    private String status;        // "Pendiente", "Aprobada", "Rechazada"
    private String uploadDate;
    private boolean consentAccepted; // El usuario aceptó los términos legales de la fórmula

    public Prescription(int userId, String imageUrl, String notes, String status, String uploadDate, boolean consentAccepted) {
        this.userId = userId;
        this.imageUrl = imageUrl;
        this.notes = notes;
        this.status = status;
        this.uploadDate = uploadDate;
        this.consentAccepted = consentAccepted;
    }

    @androidx.room.Ignore
    public Prescription(int userId, String imageUrl, String notes, String status, String uploadDate) {
        this(userId, imageUrl, notes, status, uploadDate, true);
    }

    // Getters and Setters
    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    public int getUserId() { return userId; }
    public void setUserId(int userId) { this.userId = userId; }

    public String getImageUrl() { return imageUrl; }
    public void setImageUrl(String imageUrl) { this.imageUrl = imageUrl; }

    public String getNotes() { return notes; }
    public void setNotes(String notes) { this.notes = notes; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getUploadDate() { return uploadDate; }
    public void setUploadDate(String uploadDate) { this.uploadDate = uploadDate; }

    public boolean isConsentAccepted() { return consentAccepted; }
    public void setConsentAccepted(boolean consentAccepted) { this.consentAccepted = consentAccepted; }
}
