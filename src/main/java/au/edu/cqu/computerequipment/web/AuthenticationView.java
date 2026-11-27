package au.edu.cqu.computerequipment.web;

import au.edu.cqu.computerequipment.domain.UserAccount;
import au.edu.cqu.computerequipment.service.AuthenticationService;
import au.edu.cqu.computerequipment.service.EmailService;
import au.edu.cqu.computerequipment.util.VerificationCodeGenerator;
import jakarta.ejb.EJB;
import jakarta.enterprise.context.SessionScoped;
import jakarta.faces.application.FacesMessage;
import jakarta.faces.context.FacesContext;
import jakarta.inject.Named;
import java.io.Serializable;
import java.util.Locale;
import java.time.Duration;
import java.time.Instant;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Session-scoped backing bean for login, registration, and recovery.
 * Holds the logged-in user and the temporary verification codes.
 */
@Named("authView")
@SessionScoped
public class AuthenticationView implements Serializable {

    private static final long serialVersionUID = 1L;
    private static final Logger LOG =
            Logger.getLogger(
                    AuthenticationView.class.getName());
    private static final int CODE_EXPIRY_MINUTES = 10;
    private static final int RECOVERY_EXPIRY_MINUTES = 30;
    private static final int MIN_PASSWORD_LENGTH = 8;

    // -- EJB dependencies --

    @EJB
    private AuthenticationService authService;

    @EJB
    private EmailService emailService;

    // -- Login form fields --

    private String username;
    private String password;

    // -- Registration form fields --

    private String regUsername;
    private String regPassword;
    private String regPasswordConfirm;
    private String regFirstName;
    private String regLastName;
    private String regEmail;
    private String regVerificationCode;

    // -- Recovery form fields --

    private String recoveryEmail;
    private String recoveryCode;
    private String newPassword;
    private String newPasswordConfirm;

    // -- Session state (not bound to forms) --

    private boolean authenticated = false;
    private UserAccount authenticatedUser;
    private String generatedVerificationCode;
    private Instant verificationCodeExpiry;
    private String generatedRecoveryCode;
    private Instant recoveryCodeExpiry;
    private UserAccount recoveryAccount;

    // =====================================================================
    // LOGIN
    // =====================================================================

    /**
     * Authenticates the user. The EJB performs credential verification
     * including password hash comparison. This bean only receives the
     * result and manages session state.
     *
     * @return navigation outcome: dashboard on success, null on failure
 */
    public String login() {
        UserAccount account = authService.authenticate(username, password);

        if (account == null) {
            addError("Invalid username or password.");
            return null;
        }

        authenticated = true;
        authenticatedUser = account;
        clearLoginFields();
        LOG.log(Level.INFO, "User logged in: {0}", account.getUsername());
        return "dashboard.xhtml?faces-redirect=true";
    }

    /**
     * Signs the user out by invalidating the session.
     *
     * @return navigation to login page
 */
    public String logout() {
        FacesContext.getCurrentInstance()
                .getExternalContext().invalidateSession();
        LOG.log(Level.INFO, "User logged out");
        return "login.xhtml?faces-redirect=true";
    }

    // =====================================================================
    // REGISTRATION
    // =====================================================================

    /**
     * First step of registration: validates the email is not already
     * registered, generates a verification code, and sends it via email.
     * The code is stored in this session-scoped bean, not in the database.
     *
     * @return navigation to the registration form, or null on error
 */
    public String initiateRegistration() {
        if (authService.isEmailRegistered(regEmail)) {
            addError("An account with this email address already exists.");
            return null;
        }

        generatedVerificationCode = VerificationCodeGenerator.generateCode();
        verificationCodeExpiry = Instant.now()
                .plus(Duration.ofMinutes(
                        CODE_EXPIRY_MINUTES));

        try {
            emailService.sendVerificationEmail(
                    regEmail,
                    generatedVerificationCode);
        } catch (RuntimeException e) {
            LOG.log(Level.SEVERE,
                    "Email sending failed during "
                    + "registration", e);
            addError("Unable to send verification "
                    + "email. Please ensure the mail "
                    + "server is running.");
            return null;
        }

        addInfo("A verification code has been sent to " + regEmail);
        keepMessages();
        return "register.xhtml?faces-redirect=true";
    }

    /**
     * Second step of registration: validates the verification code,
     * checks passwords match, and delegates account creation to the EJB.
     * The EJB handles password hashing and persistence.
     *
     * @return navigation to welcome page on success, null on error
 */
    public String completeRegistration() {
        String enteredCode = (regVerificationCode != null)
                ? regVerificationCode.trim().toUpperCase(Locale.ROOT) : "";

        if (generatedVerificationCode == null
                || verificationCodeExpiry == null
                || Instant.now().isAfter(verificationCodeExpiry)
                || !generatedVerificationCode.equals(enteredCode)) {
            addError("Verification code is incorrect or has expired.");
            return null;
        }

        if (regPassword == null || regPassword.length() < MIN_PASSWORD_LENGTH) {
            addError("Password must be at least "
                    + MIN_PASSWORD_LENGTH
                    + " characters.");
            return null;
        }

        if (!regPassword.equals(regPasswordConfirm)) {
            addError("Passwords do not match.");
            return null;
        }

        if (authService.isUsernameRegistered(regUsername)) {
            addError("This username is already taken.");
            return null;
        }

        UserAccount account = authService.registerUser(
                regUsername, regEmail, regFirstName, regLastName, regPassword);

        if (account == null) {
            addError("Registration could not be completed. Please try again.");
            return null;
        }

        clearRegistrationFields();
        addInfo("Account created successfully. You can now sign in.");
        LOG.log(Level.INFO, "User registered: {0}", account.getUsername());
        keepMessages();
        return "index.xhtml?faces-redirect=true";
    }

    // =====================================================================
    // ACCOUNT RECOVERY
    // =====================================================================

    /**
     * First recovery step: finds the account by email and emails a code.
     * Shows a generic message either way to prevent account enumeration.
     *
     * @return navigation to password reset form, or null on error
 */
    public String initiateRecovery() {
        recoveryAccount = authService.findByEmail(recoveryEmail);

        if (recoveryAccount == null) {
            // Generic message to prevent account enumeration
            addInfo("If an account with this email "
                    + "exists, a recovery code "
                    + "has been sent.");
            return null;
        }

        generatedRecoveryCode = VerificationCodeGenerator.generateCode();
        recoveryCodeExpiry = Instant.now()
                .plus(Duration.ofMinutes(
                        RECOVERY_EXPIRY_MINUTES));

        try {
            emailService.sendRecoveryEmail(
                    recoveryEmail,
                    generatedRecoveryCode);
        } catch (RuntimeException e) {
            LOG.log(Level.SEVERE, "Email sending failed during recovery", e);
            addError("Unable to send recovery "
                    + "email. Please ensure the mail "
                    + "server is running.");
            return null;
        }

        addInfo("A recovery code has been sent to your email address.");
        keepMessages();
        return "account-recovery.xhtml?faces-redirect=true";
    }

    /**
     * Second step of recovery: validates the recovery code, checks
     * passwords match, and delegates the password reset to the EJB.
     *
     * @return navigation to welcome page on success, null on error
 */
    public String completeRecovery() {
        String enteredCode = (recoveryCode != null)
                ? recoveryCode.trim().toUpperCase(Locale.ROOT) : "";

        LOG.log(Level.INFO,
                "Recovery validation: "
                + "generatedPresent={0}, "
                + "enteredLength={1}, "
                + "expiryPresent={2}, "
                + "expired={3}",
                new Object[]{
                    generatedRecoveryCode != null,
                    enteredCode.length(),
                    recoveryCodeExpiry != null,
                    recoveryCodeExpiry != null
                    && Instant.now().isAfter(
                            recoveryCodeExpiry)
                });

        if (generatedRecoveryCode == null
                || recoveryCodeExpiry == null
                || Instant.now().isAfter(recoveryCodeExpiry)
                || !generatedRecoveryCode.equals(enteredCode)) {
            addError("Recovery code is incorrect or has expired.");
            return null;
        }

        if (newPassword == null || newPassword.length() < MIN_PASSWORD_LENGTH) {
            addError("Password must be at least "
                    + MIN_PASSWORD_LENGTH
                    + " characters.");
            return null;
        }

        if (!newPassword.equals(newPasswordConfirm)) {
            addError("Passwords do not match.");
            return null;
        }

        if (recoveryAccount == null) {
            addError("Recovery session has expired. Please start again.");
            return null;
        }

        boolean reset = authService.resetPassword(
                recoveryAccount.getId(), newPassword);
        if (!reset) {
            addError("Unable to reset password. "
                    + "Please start the recovery "
                    + "process again.");
            return null;
        }

        String recoveredUsername = recoveryAccount.getUsername();
        clearRecoveryFields();
        addInfo("Password has been reset. "
                + "You can now sign in with "
                + "your new password.");
        LOG.log(Level.INFO, "Password reset for user: {0}", recoveredUsername);
        keepMessages();
        return "index.xhtml?faces-redirect=true";
    }

    // =====================================================================
    // ACCESSORS
    // =====================================================================

    public boolean isAuthenticated() {
        return authenticated;
    }

    public UserAccount getAuthenticatedUser() {
        return authenticatedUser;
    }

    public UserAccount getRecoveryAccount() {
        return recoveryAccount;
    }

    // Login fields
    public String getUsername() {
        return this.username;
    }
    public void setUsername(String username) {
        this.username = username;
    }
    public String getPassword() {
        return this.password;
    }
    public void setPassword(String password) {
        this.password = password;
    }

    // Registration fields
    public String getRegUsername() {
        return this.regUsername;
    }
    public void setRegUsername(String regUsername) {
        this.regUsername = regUsername;
    }
    public String getRegPassword() {
        return this.regPassword;
    }
    public void setRegPassword(String regPassword) {
        this.regPassword = regPassword;
    }
    public String getRegPasswordConfirm() {
        return this.regPasswordConfirm;
    }
    public void setRegPasswordConfirm(String regPasswordConfirm) {
        this.regPasswordConfirm = regPasswordConfirm;
    }
    public String getRegFirstName() {
        return this.regFirstName;
    }
    public void setRegFirstName(String regFirstName) {
        this.regFirstName = regFirstName;
    }
    public String getRegLastName() {
        return this.regLastName;
    }
    public void setRegLastName(String regLastName) {
        this.regLastName = regLastName;
    }
    public String getRegEmail() {
        return this.regEmail;
    }
    public void setRegEmail(String regEmail) {
        this.regEmail = regEmail;
    }
    public String getRegVerificationCode() {
        return this.regVerificationCode;
    }
    public void setRegVerificationCode(String regVerificationCode) {
        this.regVerificationCode = regVerificationCode;
    }

    // Recovery fields
    public String getRecoveryEmail() {
        return this.recoveryEmail;
    }
    public void setRecoveryEmail(String recoveryEmail) {
        this.recoveryEmail = recoveryEmail;
    }
    public String getRecoveryCode() {
        return this.recoveryCode;
    }
    public void setRecoveryCode(String recoveryCode) {
        this.recoveryCode = recoveryCode;
    }
    public String getNewPassword() {
        return this.newPassword;
    }
    public void setNewPassword(String newPassword) {
        this.newPassword = newPassword;
    }
    public String getNewPasswordConfirm() {
        return this.newPasswordConfirm;
    }
    public void setNewPasswordConfirm(String newPasswordConfirm) {
        this.newPasswordConfirm = newPasswordConfirm;
    }

    // =====================================================================
    // PRIVATE HELPERS
    // =====================================================================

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

    private void clearLoginFields() {
        username = null;
        password = null;
    }

    private void clearRegistrationFields() {
        regUsername = null;
        regPassword = null;
        regPasswordConfirm = null;
        regFirstName = null;
        regLastName = null;
        regEmail = null;
        regVerificationCode = null;
        generatedVerificationCode = null;
        verificationCodeExpiry = null;
    }

    private void clearRecoveryFields() {
        recoveryEmail = null;
        recoveryCode = null;
        newPassword = null;
        newPasswordConfirm = null;
        generatedRecoveryCode = null;
        recoveryCodeExpiry = null;
        recoveryAccount = null;
    }
}
