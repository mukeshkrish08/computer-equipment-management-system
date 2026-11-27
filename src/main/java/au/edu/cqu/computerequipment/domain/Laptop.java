package au.edu.cqu.computerequipment.domain;

import jakarta.persistence.Column;
import jakarta.persistence.DiscriminatorValue;
import jakarta.persistence.Entity;
import jakarta.persistence.NamedQueries;
import jakarta.persistence.NamedQuery;
import jakarta.persistence.Table;

/**
 * Laptop entity extending Product. Stored in the LAPTOP table
 * with a foreign key join to PRODUCT (JOINED inheritance).
 */
@Entity
@Table(name = "LAPTOP")
@DiscriminatorValue("Laptop")
@NamedQueries({
    @NamedQuery(name = "Laptop.findAll",
                query = "SELECT l FROM Laptop l"),
    @NamedQuery(name = "Laptop.findByModel",
                query = "SELECT l FROM Laptop l "
                    + "WHERE LOWER(l.model) "
                    + "LIKE LOWER(:model)")
})
public class Laptop extends Product {

    private static final long serialVersionUID = 1L;

    @Column(name = "NETWORK_INTERFACE")
    private String networkInterface;

    @Column(name = "HARD_DRIVE")
    private String hardDrive;

    @Column(name = "PORTS")
    private String ports;

    @Column(name = "OPTICAL_DRIVE")
    private String opticalDrive;

    public Laptop() { }

    // ── Getters and Setters ──

    public String getNetworkInterface() {
        return this.networkInterface;
    }
    public void setNetworkInterface(String networkInterface) {
        this.networkInterface = networkInterface;
    }

    public String getHardDrive() {
        return this.hardDrive;
    }
    public void setHardDrive(String hardDrive) {
        this.hardDrive = hardDrive;
    }

    public String getPorts() {
        return this.ports;
    }
    public void setPorts(String ports) {
        this.ports = ports;
    }

    public String getOpticalDrive() {
        return this.opticalDrive;
    }
    public void setOpticalDrive(String opticalDrive) {
        this.opticalDrive = opticalDrive;
    }

    @Override
    public String toString() {
        return "Laptop: " + this.brand + " " + this.model;
    }
}
