package au.edu.cqu.computerequipment.web;

import au.edu.cqu.computerequipment.domain.Customer;
import au.edu.cqu.computerequipment.domain.CustomerOrder;
import au.edu.cqu.computerequipment.domain.Laptop;
import au.edu.cqu.computerequipment.domain.Product;
import au.edu.cqu.computerequipment.domain.Smartphone;
import au.edu.cqu.computerequipment.service.CustomerOrderService;
import au.edu.cqu.computerequipment.service.CustomerService;
import au.edu.cqu.computerequipment.service.ProductService;
import jakarta.annotation.PostConstruct;
import jakarta.ejb.EJB;
import jakarta.enterprise.context.RequestScoped;
import jakarta.faces.application.FacesMessage;
import jakarta.faces.context.FacesContext;
import jakarta.inject.Named;
import java.util.List;
import java.util.Map;

/**
 * Backing bean for the order pages. Handles order creation with quantity,
 * listing, deletion, and search. Stock changes happen inside the EJB.
 */
@Named("orderView")
@RequestScoped
public class CustomerOrderView {

    @EJB
    private CustomerOrderService orderService;

    @EJB
    private CustomerService customerService;

    @EJB
    private ProductService productService;

    // Dropdown-bound values from the order creation form
    private Long selectedCustomerId;
    private Long selectedProductId;
    private Integer quantity;

    // Dropdown option lists
    private List<Customer> customerOptions;
    private List<Product> productOptions;

    // Order listing data
    private List<CustomerOrder> orderList;

    // Order search
    private Long searchOrderId;
    private CustomerOrder searchResult;
    private boolean searchPerformed;

    @PostConstruct
    public void init() {
        customerOptions = customerService.findAllCustomers();
        productOptions = productService.findAllProducts();
        orderList = orderService.findAllOrders();

        // If an order search id was submitted, run the search
        Map<String, String> params = FacesContext.getCurrentInstance()
                .getExternalContext().getRequestParameterMap();
        String orderIdParam = params.get("searchOrderId");
        if (orderIdParam != null && !orderIdParam.trim().isEmpty()) {
            try {
                searchResult =
                        orderService.findOrderById(
                                Long.parseLong(
                                        orderIdParam.trim()));
                searchPerformed = true;
            } catch (NumberFormatException e) {
                searchPerformed = true;
            }
        }
    }

    /**
     * Creates an order for the selected customer, product, and quantity.
     * The EJB reduces stock and saves the order in one transaction.
     *
     * @return navigation to the orders page, or null on error
 */
    public String createOrder() {
        if (selectedCustomerId == null) {
            addError("Please select a customer.");
            return null;
        }
        if (selectedProductId == null) {
            addError("Please select a product.");
            return null;
        }
        if (quantity == null || quantity <= 0) {
            addError("Please enter a quantity greater than zero.");
            return null;
        }

        CustomerOrder order =
                orderService.createOrder(
                        selectedCustomerId,
                        selectedProductId,
                        quantity);

        if (order == null) {
            addError("Order could not be created. "
                    + "Check the quantity and "
                    + "available stock.");
            return null;
        }

        addInfo("Order created successfully.");
        keepMessages();
        return "orders.xhtml?faces-redirect=true";
    }

    /**
     * Deletes an order. The EJB restores the stock quantity.
     *
     * @param orderId the ID of the order to delete
     * @return navigation back to the orders page
 */
    public String deleteOrder(Long orderId) {
        boolean deleted = orderService.deleteOrder(orderId);
        if (deleted) {
            addInfo("Order deleted successfully.");
        } else {
            addError("Order could not be deleted.");
        }
        keepMessages();
        return "orders.xhtml?faces-redirect=true";
    }

    /**
     * Returns a display label for a product in the dropdown.
     *
     * @param product the product to label
     * @return formatted label such as "Dell XPS 15 (Laptop)"
 */
    public String getProductLabel(Product product) {
        String type = "Product";
        if (product instanceof Laptop) type = "Laptop";
        if (product instanceof Smartphone) type = "Smartphone";
        return product.getBrand() + " "
                + product.getModel()
                + " (" + type + ")";
    }

    /**
     * Returns the product type label for display in the order table.
 */
    public String getOrderProductType(CustomerOrder order) {
        Product p = order.getProduct();
        if (p instanceof Laptop) return "Laptop";
        if (p instanceof Smartphone) return "Smartphone";
        return "Product";
    }

    // -- Accessors --

    public Long getSelectedCustomerId() {
        return this.selectedCustomerId;
    }
    public void setSelectedCustomerId(Long selectedCustomerId) {
        this.selectedCustomerId = selectedCustomerId;
    }

    public Long getSelectedProductId() {
        return this.selectedProductId;
    }
    public void setSelectedProductId(Long selectedProductId) {
        this.selectedProductId = selectedProductId;
    }

    public Integer getQuantity() {
        return this.quantity;
    }
    public void setQuantity(Integer quantity) {
        this.quantity = quantity;
    }

    public List<Customer> getCustomerOptions() {
        return this.customerOptions;
    }
    public List<Product> getProductOptions() {
        return this.productOptions;
    }
    public List<CustomerOrder> getOrderList() {
        return this.orderList;
    }

    public Long getSearchOrderId() {
        return this.searchOrderId;
    }
    public void setSearchOrderId(Long searchOrderId) {
        this.searchOrderId = searchOrderId;
    }

    public CustomerOrder getSearchResult() {
        return this.searchResult;
    }
    public boolean isSearchPerformed() { return searchPerformed; }

    private void addError(String message) {
        FacesContext.getCurrentInstance().addMessage(null,
                new FacesMessage(FacesMessage.SEVERITY_ERROR, message, null));
    }

    private void addInfo(String message) {
        FacesContext.getCurrentInstance().addMessage(null,
                new FacesMessage(FacesMessage.SEVERITY_INFO, message, null));
    }

    private void keepMessages() {
        FacesContext.getCurrentInstance()
                .getExternalContext().getFlash()
                .setKeepMessages(true);
    }
}
