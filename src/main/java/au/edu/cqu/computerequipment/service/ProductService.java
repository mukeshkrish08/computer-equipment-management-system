package au.edu.cqu.computerequipment.service;

import au.edu.cqu.computerequipment.domain.Laptop;
import au.edu.cqu.computerequipment.domain.Product;
import au.edu.cqu.computerequipment.domain.Smartphone;
import jakarta.ejb.Stateless;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.persistence.TypedQuery;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Stateless EJB providing business operations for the Product hierarchy.
 * All retrieval operations use JPQL named queries. Each public method
 * executes within a single
 * container-managed transaction.
 */
@Stateless
public class ProductService {

    private static final Logger LOG = Logger.getLogger(
            ProductService.class.getName());

    @PersistenceContext(unitName = "computerEquipmentPU")
    private EntityManager em;

    /**
     * Persists a new laptop product.
     *
     * @param laptop the laptop entity with all fields set by the caller
     * @return the persisted laptop with its generated ID
 */
    public Laptop createLaptop(Laptop laptop) {
        em.persist(laptop);
        LOG.log(Level.INFO,
                "Laptop created: {0} {1}",
                new Object[]{
                        laptop.getBrand(),
                        laptop.getModel()});
        return laptop;
    }

    /**
     * Persists a new smartphone product.
     *
     * @param smartphone the smartphone entity with all fields set by the caller
     * @return the persisted smartphone with its generated ID
 */
    public Smartphone createSmartphone(Smartphone smartphone) {
        em.persist(smartphone);
        LOG.log(Level.INFO,
                "Smartphone created: {0} {1}",
                new Object[]{
                        smartphone.getBrand(),
                        smartphone.getModel()});
        return smartphone;
    }

    /**
     * Retrieves all laptop products using JPQL.
     *
     * @return list of all laptops, empty list if none exist
 */
    public List<Laptop> findAllLaptops() {
        TypedQuery<Laptop> query = em.createNamedQuery(
                        "Laptop.findAll",
                        Laptop.class);
        return query.getResultList();
    }

    /**
     * Retrieves all smartphone products using JPQL.
     *
     * @return list of all smartphones, empty list if none exist
 */
    public List<Smartphone> findAllSmartphones() {
        TypedQuery<Smartphone> query = em.createNamedQuery(
                        "Smartphone.findAll",
                        Smartphone.class);
        return query.getResultList();
    }

    /**
     * Retrieves all products polymorphically using JPQL.
     * Returns both laptops and smartphones. Used primarily
     * to populate the product dropdown on the order creation page.
     *
     * @return list of all products regardless of type
 */
    public List<Product> findAllProducts() {
        TypedQuery<Product> query = em.createNamedQuery(
                        "Product.findAll",
                        Product.class);
        return query.getResultList();
    }

    /**
     * Retrieves a single product by ID using JPQL.
     * Returns the concrete subclass (Laptop or Smartphone)
     * through JPA polymorphism.
     *
     * @param id the product ID
     * @return the product, or null if not found
 */
    public Product findProductById(Long id) {
        TypedQuery<Product> query = em.createNamedQuery(
                        "Product.findById",
                        Product.class);
        query.setParameter("id", id);
        return query.getResultStream().findFirst().orElse(null);
    }

    /**
     * Searches laptops by model using a JPQL LIKE match.
     *
     * @param model the model text to search for
     * @return matching laptops, empty list if none match
 */
    public List<Laptop> searchLaptopsByModel(String model) {
        TypedQuery<Laptop> query = em.createNamedQuery(
                        "Laptop.findByModel",
                        Laptop.class);
        query.setParameter("model", "%" + model + "%");
        return query.getResultList();
    }

    /**
     * Searches smartphones by model using a JPQL LIKE match.
     *
     * @param model the model text to search for
     * @return matching smartphones, empty list if none match
 */
    public List<Smartphone> searchSmartphonesByModel(String model) {
        TypedQuery<Smartphone> query = em.createNamedQuery(
                        "Smartphone.findByModel",
                        Smartphone.class);
        query.setParameter("model", "%" + model + "%");
        return query.getResultList();
    }
}
