package au.edu.cqu.computerequipment.web;

import au.edu.cqu.computerequipment.domain.Laptop;
import au.edu.cqu.computerequipment.domain.Product;
import au.edu.cqu.computerequipment.domain.Smartphone;
import au.edu.cqu.computerequipment.service.ProductService;
import jakarta.annotation.PostConstruct;
import jakarta.ejb.EJB;
import jakarta.enterprise.context.RequestScoped;
import jakarta.faces.application.FacesMessage;
import jakarta.faces.context.FacesContext;
import jakarta.inject.Named;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Backing bean for the product pages. Handles adding laptops and
 * smartphones, the product listing with search, and the detail view.
 */
@Named("productView")
@RequestScoped
public class ProductView {

    @EJB
    private ProductService productService;

    // Form-bound entities for creation pages
    private Laptop laptop = new Laptop();
    private Smartphone smartphone = new Smartphone();

    // Listing data loaded by @PostConstruct
    private List<Laptop> laptopList;
    private List<Smartphone> smartphoneList;

    // Search term for filtering the product listing by brand or model
    private String searchTerm;

    // Dedicated model search (search-laptop and search-phone pages)
    private String modelSearch;
    private List<Laptop> laptopSearchResults;
    private List<Smartphone> smartphoneSearchResults;
    private boolean searchPerformed;

    // Detail view: loaded when product-detail.xhtml is accessed
    private Product selectedProduct;

    /**
     * Loads product lists on page initialization.
     * Also checks for a productId request parameter to load
     * a single product for the detail page.
 */
    @PostConstruct
    public void init() {
        laptopList = productService.findAllLaptops();
        smartphoneList = productService.findAllSmartphones();

        // Read request parameters for detail view and search
        Map<String, String> params = FacesContext.getCurrentInstance()
                .getExternalContext().getRequestParameterMap();

        String productIdParam = params.get("productId");
        if (productIdParam != null) {
            try {
                Long productId = Long.parseLong(productIdParam);
                selectedProduct = productService.findProductById(productId);
            } catch (NumberFormatException e) {
                // Invalid ID format: selectedProduct remains null
            }
        }

        String searchParam = params.get("search");
        if (searchParam != null) {
            searchTerm = searchParam;
        }

        // Dedicated model search for the search-laptop and search-phone pages
        String modelParam = params.get("model");
        if (modelParam != null && !modelParam.trim().isEmpty()) {
            modelSearch = modelParam.trim();
            laptopSearchResults =
                    productService
                    .searchLaptopsByModel(modelSearch);
            smartphoneSearchResults =
                    productService
                    .searchSmartphonesByModel(
                            modelSearch);
            searchPerformed = true;
        }
    }

    /**
     * Persists a new laptop via the EJB service.
     *
     * @return navigation to the products listing page
 */
    public String addLaptop() {
        productService.createLaptop(laptop);
        addInfo("Laptop added successfully.");
        keepMessages();
        return "products.xhtml?faces-redirect=true";
    }

    /**
     * Persists a new smartphone via the EJB service.
     *
     * @return navigation to the products listing page
 */
    public String addSmartphone() {
        productService.createSmartphone(smartphone);
        addInfo("Smartphone added successfully.");
        keepMessages();
        return "products.xhtml?faces-redirect=true";
    }

    /**
     * Returns the CSS-friendly product type name for display in tables.
     *
     * @param product the product to classify
     * @return "Laptop" or "Smartphone"
 */
    public String getProductType(Product product) {
        if (product instanceof Laptop) return "Laptop";
        if (product instanceof Smartphone) return "Smartphone";
        return "Product";
    }

    // -- Accessors --

    public Laptop getLaptop() {
        return this.laptop;
    }
    public void setLaptop(Laptop laptop) {
        this.laptop = laptop;
    }

    public Smartphone getSmartphone() {
        return this.smartphone;
    }
    public void setSmartphone(Smartphone smartphone) {
        this.smartphone = smartphone;
    }

    /**
     * Returns laptops matching the search term, or all laptops if
     * no search term is set. Matches on brand or model.
 */
    public List<Laptop> getLaptopList() {
        if (searchTerm == null || searchTerm.trim().isEmpty()) {
            return laptopList;
        }
        String term = searchTerm.trim().toLowerCase();
        List<Laptop> matches = new ArrayList<>();
        for (Laptop l : laptopList) {
            if (matchesSearch(l.getBrand(), l.getModel(), term)) {
                matches.add(l);
            }
        }
        return matches;
    }

    /**
     * Returns smartphones matching the search term, or all smartphones
     * if no search term is set. Matches on brand or model.
 */
    public List<Smartphone> getSmartphoneList() {
        if (searchTerm == null || searchTerm.trim().isEmpty()) {
            return smartphoneList;
        }
        String term = searchTerm.trim().toLowerCase();
        List<Smartphone> matches = new ArrayList<>();
        for (Smartphone s : smartphoneList) {
            if (matchesSearch(s.getBrand(), s.getModel(), term)) {
                matches.add(s);
            }
        }
        return matches;
    }

    // True if the brand or model contains the search term.
    private boolean matchesSearch(String brand, String model, String term) {
        return (brand != null && brand.toLowerCase().contains(term))
                || (model != null && model.toLowerCase().contains(term));
    }

    public String getSearchTerm() {
        return this.searchTerm;
    }
    public void setSearchTerm(String searchTerm) {
        this.searchTerm = searchTerm;
    }

    public String getModelSearch() {
        return this.modelSearch;
    }
    public void setModelSearch(String modelSearch) {
        this.modelSearch = modelSearch;
    }

    public List<Laptop> getLaptopSearchResults() {
        return this.laptopSearchResults;
    }
    public List<Smartphone> getSmartphoneSearchResults() {
        return this.smartphoneSearchResults;
    }
    public boolean isSearchPerformed() { return searchPerformed; }

    public Product getSelectedProduct() {
        return this.selectedProduct;
    }

    /**
     * Checks whether the selected product is a Laptop.
     * Used by product-detail.xhtml for conditional rendering.
 */
    public boolean isLaptopSelected() {
        return selectedProduct instanceof Laptop;
    }

    /**
     * Checks whether the selected product is a Smartphone.
     * Used by product-detail.xhtml for conditional rendering.
 */
    public boolean isSmartphoneSelected() {
        return selectedProduct instanceof Smartphone;
    }

    /**
     * Returns the selected product cast to Laptop for field access.
 */
    public Laptop getSelectedLaptop() {
        if (selectedProduct instanceof Laptop) {
            return (Laptop) selectedProduct;
        }
        return null;
    }

    /**
     * Returns the selected product cast to Smartphone for field access.
 */
    public Smartphone getSelectedSmartphone() {
        if (selectedProduct instanceof Smartphone) {
            return (Smartphone) selectedProduct;
        }
        return null;
    }

    private void keepMessages() {
        FacesContext.getCurrentInstance()
                .getExternalContext().getFlash()
                .setKeepMessages(true);
    }

    private void addInfo(String message) {
        FacesContext.getCurrentInstance().addMessage(null,
                new FacesMessage(FacesMessage.SEVERITY_INFO, message, null));
    }
}
