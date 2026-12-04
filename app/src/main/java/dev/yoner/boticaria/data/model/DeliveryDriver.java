package dev.yoner.boticaria.data.model;

import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "delivery_drivers")
public class DeliveryDriver {
    @PrimaryKey(autoGenerate = true)
    private int id;
    private String name;
    private String phone;
    private float rating;
    private String status;
    private String imageUrl;
    private int age;
    private String vehiclePlate;
    private String vehicleType;

    public DeliveryDriver(String name, String phone, float rating, String status, String imageUrl, int age, String vehiclePlate, String vehicleType) {
        this.name = name;
        this.phone = phone;
        this.rating = rating;
        this.status = status;
        this.imageUrl = imageUrl;
        this.age = age;
        this.vehiclePlate = vehiclePlate;
        this.vehicleType = vehicleType;
    }

    // Getters and Setters
    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; }

    public float getRating() { return rating; }
    public void setRating(float rating) { this.rating = rating; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getImageUrl() { return imageUrl; }
    public void setImageUrl(String imageUrl) { this.imageUrl = imageUrl; }

    public int getAge() { return age; }
    public void setAge(int age) { this.age = age; }

    public String getVehiclePlate() { return vehiclePlate; }
    public void setVehiclePlate(String vehiclePlate) { this.vehiclePlate = vehiclePlate; }

    public String getVehicleType() { return vehicleType; }
    public void setVehicleType(String vehicleType) { this.vehicleType = vehicleType; }
}

