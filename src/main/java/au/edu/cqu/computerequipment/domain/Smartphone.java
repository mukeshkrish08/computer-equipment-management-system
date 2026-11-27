package au.edu.cqu.computerequipment.domain;

import jakarta.persistence.Column;
import jakarta.persistence.DiscriminatorValue;
import jakarta.persistence.Entity;
import jakarta.persistence.NamedQueries;
import jakarta.persistence.NamedQuery;
import jakarta.persistence.Table;

/**
 * Smartphone entity extending Product. Stored in the SMARTPHONE table
 * with a foreign key join to PRODUCT (JOINED inheritance).
 */
@Entity
@Table(name = "SMARTPHONE")
@DiscriminatorValue("Smartphone")
@NamedQueries({
    @NamedQuery(name = "Smartphone.findAll",
                query = "SELECT s FROM Smartphone s"),
    @NamedQuery(name = "Smartphone.findByModel",
                query = "SELECT s FROM Smartphone s "
                    + "WHERE LOWER(s.model) "
                    + "LIKE LOWER(:model)")
})
public class Smartphone extends Product {

    private static final long serialVersionUID = 1L;

    @Column(name = "CELLULAR_CONNECTIVITY")
    private String cellularConnectivity;

    private String location;

    @Column(name = "SIM_CARD")
    private String simCard;

    public Smartphone() { }

    // ── Getters and Setters ──

    public String getCellularConnectivity() {
        return this.cellularConnectivity;
    }
    public void setCellularConnectivity(String cellularConnectivity) {
        this.cellularConnectivity = cellularConnectivity;
    }

    public String getLocation() {
        return this.location;
    }
    public void setLocation(String location) {
        this.location = location;
    }

    public String getSimCard() {
        return this.simCard;
    }
    public void setSimCard(String simCard) {
        this.simCard = simCard;
    }

    @Override
    public String toString() {
        return "Smartphone: " + this.brand + " " + this.model;
    }
}
