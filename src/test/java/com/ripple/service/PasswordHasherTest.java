package com.ripple.service;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests that passwords are salted, hashed and checked correctly. */
class PasswordHasherTest {

    /** Few iterations, so the tests stay fast. */
    private final PasswordHasher hasher = new PasswordHasher(1_000);

    @Test
    void onlyTheRightPasswordMatches() {
        String stored = hasher.hash("secret-pass".toCharArray());

        assertTrue(hasher.verify("secret-pass".toCharArray(), stored));
        assertFalse(hasher.verify("Secret-pass".toCharArray(), stored));
        assertFalse(hasher.verify("".toCharArray(), stored));
    }

    @Test
    void theSamePasswordGetsADifferentHashEachTime() {
        String first = hasher.hash("secret-pass".toCharArray());
        String second = hasher.hash("secret-pass".toCharArray());

        assertNotEquals(first, second); // the salt is random
        assertTrue(hasher.verify("secret-pass".toCharArray(), first));
        assertTrue(hasher.verify("secret-pass".toCharArray(), second));
    }

    @Test
    void theStoredTextNeverContainsThePassword() {
        String stored = hasher.hash("secret-pass".toCharArray());

        assertTrue(stored.startsWith("pbkdf2$1000$"), stored);
        assertFalse(stored.contains("secret-pass"));
    }

    @Test
    void aHashMadeWithOtherIterationsStillMatches() {
        String older = new PasswordHasher(500).hash("secret-pass".toCharArray());

        assertTrue(hasher.verify("secret-pass".toCharArray(), older));
    }

    @Test
    void aBrokenStoredTextNeverMatches() {
        for (String broken : new String[]{"", "broken", "pbkdf2$1000$abc", "pbkdf2$x$YWJj$YWJj",
                "pbkdf2$0$YWJj$YWJj", "pbkdf2$1000$***$YWJj", "pbkdf2$1000$$YWJj", "md5$1000$YWJj$YWJj"}) {
            assertFalse(hasher.verify("secret-pass".toCharArray(), broken), broken);
        }
    }
}
