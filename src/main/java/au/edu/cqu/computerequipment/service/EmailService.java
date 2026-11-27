package au.edu.cqu.computerequipment.service;

import jakarta.ejb.Stateless;
import jakarta.mail.Message;
import jakarta.mail.MessagingException;
import jakarta.mail.Session;
import jakarta.mail.Transport;
import jakarta.mail.internet.InternetAddress;
import jakarta.mail.internet.MimeMessage;
import java.util.Date;
import java.util.Properties;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Stateless EJB that sends verification and recovery emails over SMTP.
 * Configured for a local test mail server on port 2525.
 */
@Stateless
public class EmailService {

    private static final Logger LOG = Logger.getLogger(
            EmailService.class.getName());

    private static final String SMTP_HOST = "localhost";
    private static final int SMTP_PORT = 2525;
    private static final String FROM_ADDRESS =
            "noreply@computerequipment.local";

    /**
     * Sends a verification code email for new account registration.
     *
     * @param toAddress the recipient email address
     * @param code the verification code to include in the message
 */
    public void sendVerificationEmail(String toAddress, String code) {
        String subject = "Your Verification Code";
        String body = "Welcome to Computer Equipment Store.\n\n"
                + "Your verification code is: " + code + "\n\n"
                + "Enter this code to complete your registration.";

        sendEmail(toAddress, subject, body);
    }

    /**
     * Sends a recovery code email for account password reset.
     *
     * @param toAddress the recipient email address
     * @param code the recovery code to include in the message
 */
    public void sendRecoveryEmail(String toAddress, String code) {
        String subject = "Your Account Recovery Code";
        String body = "A password reset was requested for your account.\n\n"
                + "Your recovery code is: " + code + "\n\n"
                + "Enter this code to set a new password.\n"
                + "If you did not request this, you can ignore this email.";

        sendEmail(toAddress, subject, body);
    }

    // -- Private helper --

    /**
     * Sends a plain-text email via SMTP.
     *
     * @param toAddress recipient
     * @param subject email subject line
     * @param body email body text
 */
    private void sendEmail(String toAddress, String subject, String body) {
        try {
            Properties props = new Properties();
            props.put("mail.smtp.host", SMTP_HOST);
            props.put("mail.smtp.port", SMTP_PORT);

            Session mailSession = Session.getDefaultInstance(props);

            MimeMessage message = new MimeMessage(mailSession);
            message.setFrom(new InternetAddress(FROM_ADDRESS));
            message.setRecipients(Message.RecipientType.TO,
                    new InternetAddress[]{new InternetAddress(toAddress)});
            message.setSubject(subject);
            message.setSentDate(new Date());
            message.setText(body);

            Transport.send(message);
            LOG.log(Level.INFO,
                    "Email sent to {0}: {1}",
                    new Object[]{toAddress, subject});

        } catch (MessagingException e) {
            LOG.log(Level.SEVERE, "Failed to send email to " + toAddress, e);
            throw new RuntimeException(
                    "Unable to send email. "
                    + "Please ensure the mail "
                    + "server is running.", e);
        }
    }
}
