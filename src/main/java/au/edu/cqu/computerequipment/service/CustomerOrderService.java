package au.edu.cqu.computerequipment.service;

import au.edu.cqu.computerequipment.domain.Customer;
import au.edu.cqu.computerequipment.domain.CustomerOrder;
import au.edu.cqu.computerequipment.domain.Product;
import jakarta.ejb.Stateless;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.persistence.TypedQuery;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Stateless EJB for customer orders. Creates orders and retrieves them.
 * Order creation resolves the customer and product in one transaction.
 */
@Stateless
public class CustomerOrderService {

    private static final Logger LOG =
            Logger.getLogger(
                    CustomerOrderService.class.getName());

    @PersistenceContext(unitName = "computerEquipmentPU")
    private EntityManager em;

    /**
     * Creates an order after validating stock, then decreases
     * product stock in the same EJB transaction.
     *
     * @param customerId the customer placing the order
     * @param productId the product being ordered
     * @param quantity the number of units to order
     * @return the persisted order, or null on validation failure
 */
    public CustomerOrder createOrder(
            Long customerId,
            Long productId,
            Integer quantity) {
        if (quantity == null || quantity <= 0) {
            LOG.log(Level.WARNING,
                    "Order creation failed: "
                    + "invalid quantity {0}",
                    quantity);
            return null;
        }

        // Resolve customer within this transaction
        TypedQuery<Customer> customerQuery =
                em.createNamedQuery(
                        "Customer.findById",
                        Customer.class);
        customerQuery.setParameter("id", customerId);
        Customer customer = customerQuery
                .getResultStream().findFirst()
                .orElse(null);

        if (customer == null) {
            LOG.log(Level.WARNING,
                    "Order creation failed: "
                    + "customer not found with ID {0}",
                    customerId);
            return null;
        }

        // Resolve product within this transaction
        TypedQuery<Product> productQuery =
                em.createNamedQuery(
                        "Product.findById",
                        Product.class);
        productQuery.setParameter("id", productId);
        Product product = productQuery
                .getResultStream().findFirst()
                .orElse(null);

        if (product == null) {
            LOG.log(Level.WARNING,
                    "Order creation failed: "
                    + "product not found with ID {0}",
                    productId);
            return null;
        }

        // Check stock is sufficient
        if (product.getStockQuantity() == null
                || product.getStockQuantity() < quantity) {
            LOG.log(Level.WARNING,
                    "Order creation failed: "
                    + "insufficient stock for product {0}",
                    productId);
            return null;
        }

        // Reduce stock and persist the order in the same transaction
        product.setStockQuantity(product.getStockQuantity() - quantity);

        CustomerOrder order = new CustomerOrder();
        order.setCustomer(customer);
        order.setProduct(product);
        order.setQuantity(quantity);

        em.persist(order);
        LOG.log(Level.INFO, "Order created: {0} ordered {1} x{2}",
                new Object[]{customer, product, quantity});
        return order;
    }

    /**
     * Deletes an order and restores the ordered quantity back to the
     * product stock, all in one transaction.
     *
     * @param orderId the ID of the order to delete
     * @return true if deleted, false if the order was not found
 */
    public boolean deleteOrder(Long orderId) {
        CustomerOrder order = em.find(CustomerOrder.class, orderId);
        if (order == null) {
            LOG.log(Level.WARNING,
                    "Order deletion failed: "
                    + "order not found with ID {0}",
                    orderId);
            return false;
        }

        // Restore stock before removing the order
        Product product = order.getProduct();
        if (product != null && product.getStockQuantity() != null) {
            product.setStockQuantity(
                    product.getStockQuantity()
                    + order.getQuantity());
        }

        em.remove(order);
        LOG.log(Level.INFO,
                "Order deleted and stock restored: "
                + "order {0}", orderId);
        return true;
    }

    /**
     * Finds a single order by its ID using JPQL.
     *
     * @param id the order ID
     * @return the order, or null if not found
 */
    public CustomerOrder findOrderById(Long id) {
        TypedQuery<CustomerOrder> query =
                em.createNamedQuery(
                        "CustomerOrder.findById",
                        CustomerOrder.class);
        query.setParameter("id", id);
        return query.getResultStream().findFirst().orElse(null);
    }

    /**
     * Retrieves all orders using JPQL.
     *
     * @return list of all orders, empty list if none exist
 */
    public List<CustomerOrder> findAllOrders() {
        TypedQuery<CustomerOrder> query =
                em.createNamedQuery(
                        "CustomerOrder.findAll",
                        CustomerOrder.class);
        return query.getResultList();
    }

    /**
     * Retrieves all orders for a specific customer using JPQL.
     * Used to display per-customer order history.
     *
     * @param customerId the ID of the customer
     * @return list of orders for that customer, empty list if none exist
 */
    public List<CustomerOrder> findOrdersByCustomer(Long customerId) {
        TypedQuery<Customer> customerQuery =
                em.createNamedQuery(
                        "Customer.findById",
                        Customer.class);
        customerQuery.setParameter("id", customerId);
        Customer customer = customerQuery
                .getResultStream().findFirst()
                .orElse(null);

        if (customer == null) {
            return List.of();
        }

        TypedQuery<CustomerOrder> orderQuery =
                em.createNamedQuery(
                        "CustomerOrder.findByCustomer",
                        CustomerOrder.class);
        orderQuery.setParameter("customer", customer);
        return orderQuery.getResultList();
    }
}
