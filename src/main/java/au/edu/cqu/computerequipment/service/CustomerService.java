package au.edu.cqu.computerequipment.service;

import au.edu.cqu.computerequipment.domain.Customer;
import jakarta.ejb.Stateless;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.persistence.TypedQuery;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Stateless EJB providing business operations for Customer entities.
 * All retrieval operations use JPQL named queries. Each public method
 * executes within a single container-managed transaction.
 */
@Stateless
public class CustomerService {

    private static final Logger LOG = Logger.getLogger(
            CustomerService.class.getName());

    @PersistenceContext(unitName = "computerEquipmentPU")
    private EntityManager em;

    /**
     * Persists a new customer.
     *
     * @param customer the customer entity with fields set by the caller
     * @return the persisted customer with its generated ID
 */
    public Customer createCustomer(Customer customer) {
        em.persist(customer);
        LOG.log(Level.INFO, "Customer created: {0} {1}",
                new Object[]{customer.getFirstName(), customer.getLastName()});
        return customer;
    }

    /**
     * Retrieves all customers using JPQL.
     *
     * @return list of all customers, empty list if none exist
 */
    public List<Customer> findAllCustomers() {
        TypedQuery<Customer> query = em.createNamedQuery(
                        "Customer.findAll",
                        Customer.class);
        return query.getResultList();
    }

    /**
     * Retrieves a single customer by ID using JPQL.
     *
     * @param id the customer ID
     * @return the customer, or null if not found
 */
    public Customer findCustomerById(Long id) {
        TypedQuery<Customer> query = em.createNamedQuery(
                        "Customer.findById",
                        Customer.class);
        query.setParameter("id", id);
        return query.getResultStream().findFirst().orElse(null);
    }

    /**
     * Searches customers by first or last name using a JPQL LIKE match.
     *
     * @param name the name text to search for
     * @return matching customers, empty list if none match
 */
    public List<Customer> searchCustomers(String name) {
        TypedQuery<Customer> query = em.createNamedQuery(
                        "Customer.findByName",
                        Customer.class);
        query.setParameter("name", "%" + name + "%");
        return query.getResultList();
    }
}
