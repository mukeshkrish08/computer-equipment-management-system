package au.edu.cqu.computerequipment.util;

import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.security.spec.InvalidKeySpecException;
import java.util.logging.Level;
import java.util.logging.Logger;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

/**
 * Hashes and verifies passwords using PBKDF2 with a random salt.
 * Uses only standard JDK classes, no external libraries required.
 */
public final class PasswordHasher {

    private static final Logger LOG = Logger.getLogger(
            PasswordHasher.class.getName());

    private static final String ALGORITHM = "PBKDF2WithHmacSHA512";
    private static final int ITERATIONS = 210_000;
    private static final int KEY_LENGTH = 512;  // bits
    private static final int SALT_LENGTH = 16;  // bytes
    private static final String SEPARATOR = "$";

    // Prevent instantiation
    private PasswordHasher() {
    }

    /**
     * Hashes a plain-text password with a random salt.
     *
     * @param plaintext the password to hash
     * @return the stored representation in "salt$hash" format
 */
    public static String hashPassword(String plaintext) {
        try {
            byte[] salt = generateSalt();
            byte[] hash = pbkdf2(plaintext.toCharArray(), salt);
            return bytesToHex(salt) + SEPARATOR + bytesToHex(hash);
        } catch (NoSuchAlgorithmException | InvalidKeySpecException e) {
            LOG.log(Level.SEVERE, "Password hashing failed", e);
            throw new RuntimeException("Password hashing failed", e);
        }
    }

    /**
     * Verifies a plain-text password against a stored hash.
     *
     * @param plaintext   the password to verify
     * @param storedHash  the stored "salt$hash" value
     * @return true if the password matches
 */
    public static boolean verifyPassword(String plaintext, String storedHash) {
        try {
            String[] parts = storedHash.split("\\" + SEPARATOR);
            if (parts.length != 2) {
                return false;
            }
            byte[] salt = hexToBytes(parts[0]);
            byte[] expectedHash = hexToBytes(parts[1]);
            byte[] actualHash = pbkdf2(plaintext.toCharArray(), salt);

            // Constant-time comparison to prevent timing attacks
            return constantTimeEquals(expectedHash, actualHash);
        } catch (NoSuchAlgorithmException | InvalidKeySpecException e) {
            LOG.log(Level.SEVERE, "Password verification failed", e);
            return false;
        }
    }

    // ── Private helpers ──

    private static byte[] generateSalt() {
        byte[] salt = new byte[SALT_LENGTH];
        new SecureRandom().nextBytes(salt);
        return salt;
    }

    private static byte[] pbkdf2(char[] password, byte[] salt)
            throws NoSuchAlgorithmException, InvalidKeySpecException {
        PBEKeySpec spec = new PBEKeySpec(
                password, salt,
                ITERATIONS, KEY_LENGTH);
        SecretKeyFactory factory = SecretKeyFactory.getInstance(ALGORITHM);
        return factory.generateSecret(spec).getEncoded();
    }

    private static boolean constantTimeEquals(byte[] a, byte[] b) {
        if (a.length != b.length) return false;
        int result = 0;
        for (int i = 0; i < a.length; i++) {
            result |= a[i] ^ b[i];
        }
        return result == 0;
    }

    private static String bytesToHex(byte[] bytes) {
        StringBuilder sb = new StringBuilder(bytes.length * 2);
        for (byte b : bytes) {
            sb.append(String.format("%02x", b & 0xff));
        }
        return sb.toString();
    }

    private static byte[] hexToBytes(String hex) {
        int len = hex.length();
        byte[] bytes = new byte[len / 2];
        for (int i = 0; i < len; i += 2) {
            bytes[i / 2] = (byte) ((Character.digit(hex.charAt(i), 16) << 4)
                                  + Character.digit(hex.charAt(i + 1), 16));
        }
        return bytes;
    }
}
