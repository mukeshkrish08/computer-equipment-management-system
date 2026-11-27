package au.edu.cqu.computerequipment.domain;

import jakarta.persistence.Column;
import jakarta.persistence.DiscriminatorColumn;
import jakarta.persistence.DiscriminatorType;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Inheritance;
import jakarta.persistence.InheritanceType;
import jakarta.persistence.NamedQueries;
import jakarta.persistence.NamedQuery;
import jakarta.persistence.Table;
import java.io.Serializable;
import java.util.Objects;

/**
 * Abstract root entity for the product hierarchy.
 * Uses the JOINED inheritance strategy: each subclass (Laptop, Smartphone)
 * is stored in its own table with a foreign key back to PRODUCT.
 */
@Entity
@Table(name = "PRODUCT")
@Inheritance(strategy = InheritanceType.JOINED)
@DiscriminatorColumn(name = "DTYPE",
        discriminatorType = DiscriminatorType.STRING)
@NamedQueries({
    @NamedQuery(name = "Product.findAll",
                query = "SELECT p FROM Product p"),
    @NamedQuery(name = "Product.findById",
                query = "SELECT p FROM Product p WHERE p.id = :id")
})
public abstract class Product implements Serializable {

    private static final long serialVersionUID = 1L;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    protected Long id;

    @Column(nullable = false)
    protected String brand;

    @Column(nullable = false)
    protected String model;

    @Column(name = "DISPLAY_SIZE")
    protected String displaySize;

    protected String weight;

    @Column(name = "OPERATING_SYSTEM")
    protected String operatingSystem;

    protected String camera;

    protected String wifi;

    protected Double price;

    @Column(length = 500)
    protected String description;

    @Column(name = "STOCK_QUANTITY", nullable = false)
    protected Integer stockQuantity = 0;

    // ── Constructors ──

    public Product() {
    }

    public Product(String brand, String model, String displaySize,
                   String weight, String operatingSystem, String camera,
                   String wifi, Double price) {
        this.brand = brand;
        this.model = model;
        this.displaySize = displaySize;
        this.weight = weight;
        this.operatingSystem = operatingSystem;
        this.camera = camera;
        this.wifi = wifi;
        this.price = price;
    }

    // ── Getters and Setters ──

    public Long getId() {
        return this.id;
    }
    public void setId(Long id) {
        this.id = id;
    }

    public String getBrand() {
        return this.brand;
    }
    public void setBrand(String brand) {
        this.brand = brand;
    }

    public String getModel() {
        return this.model;
    }
    public void setModel(String model) {
        this.model = model;
    }

    public String getDisplaySize() {
        return this.displaySize;
    }
    public void setDisplaySize(String displaySize) {
        this.displaySize = displaySize;
    }

    public String getWeight() {
        return this.weight;
    }
    public void setWeight(String weight) {
        this.weight = weight;
    }

    public String getOperatingSystem() {
        return this.operatingSystem;
    }
    public void setOperatingSystem(String operatingSystem) {
        this.operatingSystem = operatingSystem;
    }

    public String getCamera() {
        return this.camera;
    }
    public void setCamera(String camera) {
        this.camera = camera;
    }

    public String getWifi() {
        return this.wifi;
    }
    public void setWifi(String wifi) {
        this.wifi = wifi;
    }

    public Double getPrice() {
        return this.price;
    }
    public void setPrice(Double price) {
        this.price = price;
    }

    public String getDescription() {
        return this.description;
    }
    public void setDescription(String description) {
        this.description = description;
    }

    public Integer getStockQuantity() {
        return this.stockQuantity;
    }
    public void setStockQuantity(Integer stockQuantity) {
        this.stockQuantity = stockQuantity;
    }

    // ── Object overrides ──

    @Override
    public int hashCode() { return Objects.hashCode(this.id); }

    @Override
    public boolean equals(Object obj) {
        if (this == obj) return true;
        if (obj == null || !(obj instanceof Product)) return false;
        return Objects.equals(this.id, ((Product) obj).id);
    }

    @Override
    public String toString() { return this.brand + " " + this.model; }
}
