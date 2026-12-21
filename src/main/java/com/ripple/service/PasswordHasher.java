package com.ripple.service;

import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;

/**
 * Turns passwords into salted PBKDF2 hashes and checks them.
 * The saved text is {@code pbkdf2$iterations$salt$hash}, so everything needed to check a password
 * later, except the password itself, is in one column.
 */
public class PasswordHasher {

    private static final String ALGORITHM = "PBKDF2WithHmacSHA256";
    private static final String PREFIX = "pbkdf2";
    /** High on purpose: one login stays quick, but guessing millions of passwords is slow. */
    private static final int DEFAULT_ITERATIONS = 600_000;
    private static final int SALT_BYTES = 16;
    private static final int HASH_BITS = 256;

    private final SecureRandom random = new SecureRandom();
    private final int iterations;

    /** Creates a hasher with the normal strength. */
    public PasswordHasher() {
        this(DEFAULT_ITERATIONS);
    }

    /** Creates a hasher with its own number of iterations. Tests use a small one to stay fast. */
    public PasswordHasher(int iterations) {
        this.iterations = iterations;
    }

    /** Hashes a password with a new random salt. */
    public String hash(char[] password) {
        // the salt makes two users with the same password get different hashes
        byte[] salt = new byte[SALT_BYTES];
        random.nextBytes(salt);
        Base64.Encoder encoder = Base64.getEncoder();
        return PREFIX + "$" + iterations + "$" + encoder.encodeToString(salt) + "$"
                + encoder.encodeToString(pbkdf2(password, salt, iterations));
    }

    /** True if the password matches the saved text. False if that text is damaged. */
    public boolean verify(char[] password, String stored) {
        String[] parts = stored.split("\\$");
        if (parts.length != 4 || !parts[0].equals(PREFIX)) {
            return false;
        }
        try {
            // a hash can't be reversed, so hash the typed password the same way and compare
            byte[] salt = Base64.getDecoder().decode(parts[2]);
            byte[] expected = Base64.getDecoder().decode(parts[3]);
            byte[] actual = pbkdf2(password, salt, Integer.parseInt(parts[1]));
            // takes the same time wherever the first difference is, unlike Arrays.equals
            return MessageDigest.isEqual(expected, actual);
        } catch (IllegalArgumentException e) {
            return false; // the numbers or the Base64 text are not valid
        }
    }

    private static byte[] pbkdf2(char[] password, byte[] salt, int iterations) {
        PBEKeySpec spec = new PBEKeySpec(password, salt, iterations, HASH_BITS);
        try {
            return SecretKeyFactory.getInstance(ALGORITHM).generateSecret(spec).getEncoded();
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("Could not hash the password: " + e.getMessage(), e);
        } finally {
            spec.clearPassword();
        }
    }
}
