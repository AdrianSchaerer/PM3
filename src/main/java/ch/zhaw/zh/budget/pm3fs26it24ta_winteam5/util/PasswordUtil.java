package ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.util;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.UUID;

/**
 * Utility class for password hashing and verification.
 *
 * <p>Uses SHA-256 hashing with per-user random salts for secure password storage.
 * Passwords are never stored in plain text.</p>
 *
 * <p><strong>Security Note:</strong> For production systems, consider using
 * bcrypt or Argon2 instead of SHA-256, as they provide better protection
 * against brute-force attacks.</p>
 *
 * <p>This class cannot be instantiated because all methods are static.</p>
 *
 * @author Team 5
 * @version 1.0
 * @since 20.04.2026
 */
public final class PasswordUtil {

    private PasswordUtil() {
        // Utility class – prevent instantiation
    }

    /**
     * Generates a random salt for password hashing.
     *
     * <p>Uses UUID to generate a unique salt for each user.
     * The salt is stored alongside the password hash in the database.</p>
     *
     * @return a random salt string (never {@code null})
     */
    public static String generateSalt() {
        return UUID.randomUUID().toString();
    }

    /**
     * Hashes a password with the given salt using SHA-256.
     *
     * <p>The password and salt are concatenated before hashing
     * to ensure each user has a unique hash even for identical passwords.</p>
     *
     * @param password the plain-text password (must not be {@code null})
     * @param salt     the salt to combine with the password (must not be {@code null})
     * @return the hexadecimal SHA-256 hash (64 characters)
     * @throws IllegalArgumentException if password or salt is {@code null}
     */
    public static String hashPassword(String password, String salt) {
        if (password == null || salt == null) {
            throw new IllegalArgumentException("Password and salt must not be null.");
        }

        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            String combined = password + salt;
            byte[] hashBytes = digest.digest(combined.getBytes(StandardCharsets.UTF_8));
            return bytesToHex(hashBytes);
        } catch (NoSuchAlgorithmException e) {
            // SHA-256 is always available in standard Java installations
            throw new RuntimeException("SHA-256 algorithm not available.", e);
        }
    }

    /**
     * Verifies a password against a stored hash and salt.
     *
     * <p>Hashes the provided password with the stored salt and compares
     * the result with the stored hash.</p>
     *
     * @param password      the plain-text password to verify
     * @param salt          the salt used when creating the stored hash
     * @param expectedHash  the expected password hash
     * @return {@code true} if the password matches, {@code false} otherwise
     */
    public static boolean verifyPassword(String password, String salt, String expectedHash) {
        if (password == null || salt == null || expectedHash == null) {
            return false;
        }

        String actualHash = hashPassword(password, salt);
        return actualHash.equals(expectedHash);
    }

    /**
     * Converts a byte array to a hexadecimal string.
     *
     * @param bytes the byte array to convert
     * @return hexadecimal string representation (lowercase)
     */
    private static String bytesToHex(byte[] bytes) {
        StringBuilder hexString = new StringBuilder();
        for (byte b : bytes) {
            String hex = Integer.toHexString(0xff & b);
            if (hex.length() == 1) {
                hexString.append('0');
            }
            hexString.append(hex);
        }
        return hexString.toString();
    }
}
