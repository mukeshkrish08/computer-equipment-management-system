package au.edu.cqu.computerequipment.security;

import au.edu.cqu.computerequipment.web.AuthenticationView;
import jakarta.inject.Inject;
import jakarta.servlet.Filter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.FilterConfig;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.Set;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Filter that blocks unauthenticated access to protected pages.
 * Public pages and static resources are always allowed through.
 */
public class AuthenticationFilter implements Filter {

    private static final Logger LOG = Logger.getLogger(
            AuthenticationFilter.class.getName());

    @Inject
    private AuthenticationView authView;

    // Pages accessible without authentication
    private static final Set<String> PUBLIC_PAGES = Set.of(
            "index.xhtml",
            "login.xhtml",
            "email-verification.xhtml",
            "register.xhtml",
            "email-recovery.xhtml",
            "account-recovery.xhtml",
            "about.xhtml"
    );

    // Pages that require authentication
    private static final Set<String> PROTECTED_PAGES = Set.of(
            "dashboard.xhtml",
            "add-laptop.xhtml",
            "add-smartphone.xhtml",
            "products.xhtml",
            "product-detail.xhtml",
            "add-customer.xhtml",
            "customers.xhtml",
            "add-order.xhtml",
            "orders.xhtml"
    );

    @Override
    public void doFilter(ServletRequest request, ServletResponse response,
                         FilterChain chain)
            throws IOException, ServletException {

        HttpServletRequest httpRequest = (HttpServletRequest) request;
        HttpServletResponse httpResponse = (HttpServletResponse) response;

        String contextPath = httpRequest.getContextPath();
        String requestURI = httpRequest.getRequestURI();

        // Extract the page name from the URI
        String page = requestURI.substring(requestURI.lastIndexOf("/") + 1);

        // Allow static resources (CSS, JS, images) to pass through
        if (requestURI.contains("/resources/")
                || requestURI.contains("/jakarta.faces.resource/")) {
            chain.doFilter(request, response);
            return;
        }

        boolean isAuthenticated =
                (authView != null)
                && authView.isAuthenticated();
        boolean isPublicPage = PUBLIC_PAGES.contains(page);
        boolean isProtectedPage = PROTECTED_PAGES.contains(page);

        // Determine if this is an application page (ends with .xhtml)
        boolean isApplicationPage = page.endsWith(".xhtml");

        if (!isAuthenticated) {
            // Not logged in: only allow explicitly public pages
            if (isPublicPage) {
                chain.doFilter(request, response);
            } else if (isApplicationPage) {
                // Any non-public XHTML page requires authentication
                LOG.log(Level.INFO,
                        "Unauthenticated access "
                        + "to {0}, redirecting",
                        page);
                httpResponse.sendRedirect(contextPath + "/login.xhtml");
            } else {
                // Non-XHTML request (favicon, etc.): allow through
                chain.doFilter(request, response);
            }

        } else {
            // Logged in
            if (isPublicPage
                    && !"index.xhtml".equals(page)
                    && !"about.xhtml".equals(page)) {
                // Authenticated user accessing login/register/recovery pages:
                // redirect to dashboard since they are already signed in
                httpResponse.sendRedirect(contextPath + "/dashboard.xhtml");
            } else {
                // Allow: protected page, index,
                // about, or other resource
                chain.doFilter(request, response);
            }
        }
    }

    @Override
    public void init(FilterConfig filterConfig) throws ServletException {
        // No initialization needed
    }

    @Override
    public void destroy() {
        // No cleanup needed
    }
}
