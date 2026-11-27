package au.edu.cqu.computerequipment.web;

import au.edu.cqu.computerequipment.domain.Customer;
import au.edu.cqu.computerequipment.domain.CustomerOrder;
import au.edu.cqu.computerequipment.service.CustomerOrderService;
import au.edu.cqu.computerequipment.service.CustomerService;
import jakarta.annotation.PostConstruct;
import jakarta.ejb.EJB;
import jakarta.enterprise.context.RequestScoped;
import jakarta.faces.application.FacesMessage;
import jakarta.faces.context.FacesContext;
import jakarta.inject.Named;
import java.util.List;
import java.util.Map;

/**
 * Backing bean for the customer pages. Handles creation, listing,
 * search, and the customer detail view with order history.
 */
@Named("customerView")
@RequestScoped
public class CustomerView {

    @EJB
    private CustomerService customerService;

    @EJB
    private CustomerOrderService orderService;

    // Form-bound entity for creation page
    private Customer customer = new Customer();

    // Listing data
    private List<Customer> customerList;

    // Search
    private String searchTerm;
    private List<Customer> searchResults;
    private boolean searchPerformed;

    // Detail view
    private Customer selectedCustomer;
    private List<CustomerOrder> customerOrders;

    @PostConstruct
    public void init() {
        customerList = customerService.findAllCustomers();

        Map<String, String> params = FacesContext.getCurrentInstance()
                .getExternalContext().getRequestParameterMap();

        // Customer detail view by id
        String customerIdParam = params.get("customerId");
        if (customerIdParam != null) {
            try {
                Long customerId = Long.parseLong(customerIdParam);
                selectedCustomer = customerService.findCustomerById(customerId);
                customerOrders = orderService.findOrdersByCustomer(customerId);
            } catch (NumberFormatException e) {
                // selectedCustomer stays null
            }
        }

        // Customer search by name
        String search = params.get("search");
        if (search != null && !search.trim().isEmpty()) {
            searchResults = customerService.searchCustomers(search.trim());
            searchPerformed = true;
        }
    }

    /**
     * Persists a new customer via the EJB service.
     *
     * @return navigation to the customers listing page
 */
    public String addCustomer() {
        customerService.createCustomer(customer);
        FacesContext.getCurrentInstance().addMessage(null,
                new FacesMessage(FacesMessage.SEVERITY_INFO,
                        "Customer added successfully.", null));
        FacesContext.getCurrentInstance()
                .getExternalContext().getFlash()
                .setKeepMessages(true);
        return "customers.xhtml?faces-redirect=true";
    }

    /**
     * Returns the number of orders for a customer, used in the list.
     *
     * @param c the customer
     * @return the order count
 */
    public int getOrderCount(Customer c) {
        return orderService.findOrdersByCustomer(c.getId()).size();
    }

    // -- Accessors --

    public Customer getCustomer() {
        return this.customer;
    }
    public void setCustomer(Customer customer) {
        this.customer = customer;
    }

    public List<Customer> getCustomerList() {
        return this.customerList;
    }

    public String getSearchTerm() {
        return this.searchTerm;
    }
    public void setSearchTerm(String searchTerm) {
        this.searchTerm = searchTerm;
    }

    public List<Customer> getSearchResults() {
        return this.searchResults;
    }
    public boolean isSearchPerformed() { return searchPerformed; }

    public Customer getSelectedCustomer() {
        return this.selectedCustomer;
    }
    public List<CustomerOrder> getCustomerOrders() {
        return this.customerOrders;
    }
}
