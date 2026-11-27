package au.edu.cqu.computerequipment.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.NamedQueries;
import jakarta.persistence.NamedQuery;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import jakarta.persistence.Temporal;
import jakarta.persistence.TemporalType;
import java.io.Serializable;
import java.util.Date;
import java.util.Objects;

/**
 * CustomerOrder entity representing a purchase transaction.
 * Links one Customer to one Product. Named CustomerOrder to
 * avoid conflict with the SQL reserved word ORDER.
 *
 * The order date is automatically set via a JPA lifecycle callback
 * when the order is first persisted.
 */
@Entity
@Table(name = "CUSTOMER_ORDER")
@NamedQueries({
    @NamedQuery(name = "CustomerOrder.findAll",
                query = "SELECT o FROM CustomerOrder o"),
    @NamedQuery(name = "CustomerOrder.findById",
                query = "SELECT o FROM CustomerOrder o WHERE o.id = :id"),
    @NamedQuery(name = "CustomerOrder.findByCustomer",
                query = "SELECT o FROM CustomerOrder o "
                    + "WHERE o.customer = :customer")
})
public class CustomerOrder implements Serializable {

    private static final long serialVersionUID = 1L;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne
    @JoinColumn(name = "CUSTOMER_ID", nullable = false)
    private Customer customer;

    @ManyToOne
    @JoinColumn(name = "PRODUCT_ID", nullable = false)
    private Product product;

    @Column(name = "ORDER_DATE")
    @Temporal(TemporalType.TIMESTAMP)
    private Date orderDate;

    @Column(name = "QUANTITY", nullable = false)
    private Integer quantity;

    // ── Constructor ──

    public CustomerOrder() {
    }

    /**
     * Automatically sets the order date and default quantity
     * when the entity is first persisted.
 */
    @PrePersist
    private void onCreate() {
        if (this.orderDate == null) {
            this.orderDate = new Date();
        }
        if (this.quantity == null) {
            this.quantity = 1;
        }
    }

    // ── Getters and Setters ──

    public Long getId() {
        return this.id;
    }
    public void setId(Long id) {
        this.id = id;
    }

    public Customer getCustomer() {
        return this.customer;
    }
    public void setCustomer(Customer customer) {
        this.customer = customer;
    }

    public Product getProduct() {
        return this.product;
    }
    public void setProduct(Product product) {
        this.product = product;
    }

    public Date getOrderDate() {
        return this.orderDate;
    }
    public void setOrderDate(Date orderDate) {
        this.orderDate = orderDate;
    }

    public Integer getQuantity() {
        return this.quantity;
    }
    public void setQuantity(Integer quantity) {
        this.quantity = quantity;
    }

    /**
     * Calculates the total price as unit price times quantity.
     * Not persisted; computed from the linked product's price.
 */
    public Double getTotalPrice() {
        if (this.product == null
                || this.product.getPrice() == null
                || this.quantity == null) {
            return 0.0;
        }
        return this.product.getPrice() * this.quantity;
    }

    @Override
    public int hashCode() { return Objects.hashCode(this.id); }

    @Override
    public boolean equals(Object obj) {
        if (this == obj) return true;
        if (obj == null || getClass() != obj.getClass()) return false;
        return Objects.equals(this.id, ((CustomerOrder) obj).id);
    }

    @Override
    public String toString() {
        return "Order #" + this.id;
    }
}
