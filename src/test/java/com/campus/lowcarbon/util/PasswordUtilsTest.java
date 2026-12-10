package com.campus.lowcarbon.util;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PasswordUtilsTest {

    @Test
    void hashAndVerifyShouldSucceed() {
        String salt = PasswordUtils.generateSalt();
        String hash = PasswordUtils.hash("secret123", salt);
        assertTrue(PasswordUtils.verify("secret123", salt, hash));
    }

    @Test
    void verifyWithWrongPasswordShouldFail() {
        String salt = PasswordUtils.generateSalt();
        String hash = PasswordUtils.hash("secret123", salt);
        assertFalse(PasswordUtils.verify("wrongpass", salt, hash));
    }

    @Test
    void samePasswordWithDifferentSaltShouldProduceDifferentHash() {
        String salt1 = PasswordUtils.generateSalt();
        String salt2 = PasswordUtils.generateSalt();
        String hash1 = PasswordUtils.hash("secret123", salt1);
        String hash2 = PasswordUtils.hash("secret123", salt2);
        assertNotEquals(hash1, hash2);
    }

    @Test
    void generatedSaltShouldBeRandomAndNonEmpty() {
        String salt1 = PasswordUtils.generateSalt();
        String salt2 = PasswordUtils.generateSalt();
        assertFalse(salt1.isEmpty());
        assertNotEquals(salt1, salt2);
    }

    @Test
    void hashLengthShouldBeFixed() {
        String salt = PasswordUtils.generateSalt();
        String hash = PasswordUtils.hash("secret123", salt);
        assertEquals(44, hash.length());
    }
}
