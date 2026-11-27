package au.edu.cqu.computerequipment.service;

import au.edu.cqu.computerequipment.domain.UserAccount;
import au.edu.cqu.computerequipment.util.PasswordHasher;
import jakarta.ejb.Stateless;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.persistence.TypedQuery;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Stateless EJB for authentication: login, registration, and password reset.
 * All password hashing and validation happens here, not in the backing bean.
 */
@Stateless
public class AuthenticationService {

    private static final Logger LOG =
            Logger.getLogger(
                    AuthenticationService.class.getName());
    private static final int MIN_PASSWORD_LENGTH = 8;

    @PersistenceContext(unitName = "computerEquipmentPU")
    private EntityManager em;

    /**
     * Checks the username and password against the stored account.
     * Returns the account on success, or null if login fails.
     *
     * @param username the username entered by the user
     * @param password the plain-text password entered by the user
     * @return the authenticated UserAccount, or null if authentication fails
 */
    public UserAccount authenticate(String username, String password) {
        UserAccount account = findByUsername(username);

        if (account == null) {
            LOG.log(Level.INFO, "Authentication failed: username not found");
            return null;
        }

        if (!PasswordHasher.verifyPassword(
                password, account.getPasswordHash())) {
            LOG.log(Level.INFO,
                    "Authentication failed: "
                    + "incorrect password for user {0}",
                    username);
            return null;
        }

        LOG.log(Level.INFO, "Authentication successful for user {0}", username);
        return account;
    }

    /**
     * Creates a new user account after checking the username and email
     * are not already taken. Hashes the password before saving.
     * Returns null if the username or email already exists.
     *
     * @param username the desired username
     * @param email the user's email address
     * @param firstName the user's first name
     * @param lastName the user's last name
     * @param password the plain-text password (will be hashed before storage)
     * @return the persisted UserAccount, or null if validation fails
 */
    public UserAccount registerUser(String username, String email,
                                     String firstName, String lastName,
                                     String password) {
        // Normalize email to prevent case-sensitivity issues
        email = email.trim().toLowerCase();
        username = username.trim();

        // Defence-in-depth uniqueness checks
        if (isUsernameRegistered(username)) {
            LOG.log(Level.WARNING,
                    "Registration failed: "
                    + "username already taken: {0}",
                    username);
            return null;
        }
        if (isEmailRegistered(email)) {
            LOG.log(Level.WARNING,
                    "Registration failed: "
                    + "email already registered: {0}",
                    email);
            return null;
        }

        // Business rule: minimum password length
        if (password == null || password.length() < MIN_PASSWORD_LENGTH) {
            LOG.log(Level.WARNING, "Registration failed: password too short");
            return null;
        }

        // Hash the password
        String passwordHash = PasswordHasher.hashPassword(password);

        // Build and persist the account
        UserAccount account = new UserAccount();
        account.setUsername(username);
        account.setPasswordHash(passwordHash);
        account.setEmail(email);
        account.setFirstName(firstName);
        account.setLastName(lastName);
        // registeredDate is set by @PrePersist

        em.persist(account);
        LOG.log(Level.INFO, "User registered: {0}", username);
        return account;
    }

    /**
     * Retrieves a user account by email address using JPQL.
     * Used by the backing bean to initiate account recovery.
     *
     * @param email the registered email address
     * @return the matching UserAccount, or null if not found
 */
    public UserAccount findByEmail(String email) {
        TypedQuery<UserAccount> query =
                em.createNamedQuery(
                        "UserAccount.findByEmail",
                        UserAccount.class);
        query.setParameter("email", email.trim().toLowerCase());
        return query.getResultStream().findFirst().orElse(null);
    }

    /**
     * Checks whether a username is already registered.
     *
     * @param username the username to check
     * @return true if an account with this username exists
 */
    public boolean isUsernameRegistered(String username) {
        return findByUsername(username) != null;
    }

    /**
     * Checks whether an email address is already registered.
     *
     * @param email the email to check
     * @return true if an account with this email exists
 */
    public boolean isEmailRegistered(String email) {
        return findByEmail(email) != null;
    }

    /**
     * Sets a new password for the account with the given ID.
     * Returns true on success, false if the account is not found.
     *
     * @param userId the ID of the account to update
     * @param newPassword the new plain-text password (will be hashed)
     * @return true if reset, false if account not found
 */
    public boolean resetPassword(Long userId, String newPassword) {
        // Business rule: minimum password length
        if (newPassword == null || newPassword.length() < MIN_PASSWORD_LENGTH) {
            LOG.log(Level.WARNING,
                    "Password reset failed: "
                    + "new password too short");
            return false;
        }

        UserAccount account = em.find(UserAccount.class, userId);

        if (account == null) {
            LOG.log(Level.WARNING,
                    "Password reset failed: "
                    + "account not found with ID {0}",
                    userId);
            return false;
        }

        String newHash = PasswordHasher.hashPassword(newPassword);
        account.setPasswordHash(newHash);
        // Managed entity: change auto-flushed at transaction commit

        LOG.log(Level.INFO,
                "Password reset for user {0}",
                account.getUsername());
        return true;
    }

    // -- Private helper --

    /**
     * Internal lookup by username. Not exposed publicly because only
     * the authenticate method needs direct username-based retrieval.
 */
    private UserAccount findByUsername(String username) {
        TypedQuery<UserAccount> query =
                em.createNamedQuery(
                        "UserAccount.findByUsername",
                        UserAccount.class);
        query.setParameter("username", username);
        return query.getResultStream().findFirst().orElse(null);
    }
}
