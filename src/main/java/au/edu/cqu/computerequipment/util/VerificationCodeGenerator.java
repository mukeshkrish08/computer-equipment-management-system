package au.edu.cqu.computerequipment.util;

import java.security.SecureRandom;

/**
 * Generates cryptographically secure verification and recovery codes.
 *
 * Uses SecureRandom (OS entropy source) instead of java.util.Random
 * to produce unpredictable codes. The 8-character uppercase
 * alphanumeric format gives 36^8 ≈ 2.8 trillion combinations,
 * which is more than sufficient for email verification codes.
 */
public final class VerificationCodeGenerator {

    private static final String CHARACTERS =
            "ABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789";
    private static final int CODE_LENGTH = 8;
    private static final SecureRandom SECURE_RANDOM = new SecureRandom();

    // Prevent instantiation
    private VerificationCodeGenerator() {
    }

    /**
     * Generates an 8-character alphanumeric verification code.
     *
     * @return a code such as "A7K3M9X2"
 */
    public static String generateCode() {
        StringBuilder code = new StringBuilder(CODE_LENGTH);
        for (int i = 0; i < CODE_LENGTH; i++) {
            int index = SECURE_RANDOM.nextInt(CHARACTERS.length());
            code.append(CHARACTERS.charAt(index));
        }
        return code.toString();
    }
}
