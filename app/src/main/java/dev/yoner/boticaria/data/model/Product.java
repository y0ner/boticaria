package dev.yoner.boticaria.data.model;

import androidx.room.Entity;
import androidx.room.Ignore;
import androidx.room.PrimaryKey;

/** Producto del catálogo local con precio en pesos enteros e identificador fijo. */
@Entity(tableName = "products")
public class Product {
    public static final String CATEGORY_MEDICINES = "medicines";
    public static final String CATEGORY_PERSONAL_CARE = "personal_care";
    public static final String CATEGORY_BABY = "baby";
    public static final String CATEGORY_WELLNESS = "wellness";

    @PrimaryKey
    private long id;
    private String name;
    private String presentation;
    private String activeIngredient;
    private String description;
    private long price;
    private String category;
    private String imageName;
    private boolean requiresPrescription;

    public Product() {
    }

    @Ignore
    public Product(
            long id,
            String name,
            String presentation,
            String activeIngredient,
            String description,
            long price,
            String category,
            String imageName,
            boolean requiresPrescription
    ) {
        this.id = id;
        this.name = name;
        this.presentation = presentation;
        this.activeIngredient = activeIngredient;
        this.description = description;
        this.price = price;
        this.category = category;
        this.imageName = imageName;
        this.requiresPrescription = requiresPrescription;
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

    public String getPresentation() {
        return presentation;
    }

    public void setPresentation(String presentation) {
        this.presentation = presentation;
    }

    public String getActiveIngredient() {
        return activeIngredient;
    }

    public void setActiveIngredient(String activeIngredient) {
        this.activeIngredient = activeIngredient;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public long getPrice() {
        return price;
    }

    public void setPrice(long price) {
        this.price = price;
    }

    public String getCategory() {
        return category;
    }

    public void setCategory(String category) {
        this.category = category;
    }

    public String getImageName() {
        return imageName;
    }

    public void setImageName(String imageName) {
        this.imageName = imageName;
    }

    public boolean isRequiresPrescription() {
        return requiresPrescription;
    }

    public void setRequiresPrescription(boolean requiresPrescription) {
        this.requiresPrescription = requiresPrescription;
    }
}
