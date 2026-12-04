package dev.yoner.boticaria.data.model;

import androidx.room.Entity;
import androidx.room.Ignore;
import androidx.room.PrimaryKey;

/** Domiciliario ficticio disponible para asignar a pedidos locales. */
@Entity(tableName = "drivers")
public class DeliveryDriver {
    public static final String VEHICLE_MOTORCYCLE = "motorcycle";
    public static final String VEHICLE_BICYCLE = "bicycle";

    @PrimaryKey
    private long id;
    private String name;
    private String phone;
    private double rating;
    private String vehicle;
    private String plate;
    private String avatarName;
    private boolean available;

    public DeliveryDriver() {
    }

    @Ignore
    public DeliveryDriver(
            long id,
            String name,
            String phone,
            double rating,
            String vehicle,
            String plate,
            String avatarName,
            boolean available
    ) {
        this.id = id;
        this.name = name;
        this.phone = phone;
        this.rating = rating;
        this.vehicle = vehicle;
        this.plate = plate;
        this.avatarName = avatarName;
        this.available = available;
    }

    public long getId() {
        return id;
    }

    public void setId(long id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getPhone() {
        return phone;
    }

    public void setPhone(String phone) {
        this.phone = phone;
    }

    public double getRating() {
        return rating;
    }

    public void setRating(double rating) {
        this.rating = rating;
    }

    public String getVehicle() {
        return vehicle;
    }

    public void setVehicle(String vehicle) {
        this.vehicle = vehicle;
    }

    public String getPlate() {
        return plate;
    }

    public void setPlate(String plate) {
        this.plate = plate;
    }

    public String getAvatarName() {
        return avatarName;
    }

    public void setAvatarName(String avatarName) {
        this.avatarName = avatarName;
    }

    public boolean isAvailable() {
        return available;
    }

    public void setAvailable(boolean available) {
        this.available = available;
    }
}
