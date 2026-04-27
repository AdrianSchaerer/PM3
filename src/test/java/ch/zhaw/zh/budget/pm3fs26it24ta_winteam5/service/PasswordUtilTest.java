package ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.Test;

import ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.util.PasswordUtil;

class PasswordUtilTest {

    @Test
    void generateSalt_returnsNonBlankValue() {
        String salt = PasswordUtil.generateSalt();

        assertNotNull(salt);
        assertFalse(salt.isBlank());
    }

    @Test
    void generateSalt_returnsDifferentValues() {
        String salt1 = PasswordUtil.generateSalt();
        String salt2 = PasswordUtil.generateSalt();

        assertNotEquals(salt1, salt2);
    }

    @Test
    void hashPassword_samePasswordAndSalt_returnsSameHash() {
        String hash1 = PasswordUtil.hashPassword("secret123", "salt");
        String hash2 = PasswordUtil.hashPassword("secret123", "salt");

        assertEquals(hash1, hash2);
        assertEquals(64, hash1.length());
    }

    @Test
    void hashPassword_differentSalt_returnsDifferentHash() {
        String hash1 = PasswordUtil.hashPassword("secret123", "salt1");
        String hash2 = PasswordUtil.hashPassword("secret123", "salt2");

        assertNotEquals(hash1, hash2);
    }

    @Test
    void hashPassword_nullPassword_throwsIllegalArgumentException() {
        assertThrows(IllegalArgumentException.class,
                () -> PasswordUtil.hashPassword(null, "salt"));
    }

    @Test
    void hashPassword_nullSalt_throwsIllegalArgumentException() {
        assertThrows(IllegalArgumentException.class,
                () -> PasswordUtil.hashPassword("secret123", null));
    }

    @Test
    void verifyPassword_correctPassword_returnsTrue() {
        String salt = "salt";
        String hash = PasswordUtil.hashPassword("secret123", salt);

        assertTrue(PasswordUtil.verifyPassword("secret123", salt, hash));
    }

    @Test
    void verifyPassword_wrongPassword_returnsFalse() {
        String salt = "salt";
        String hash = PasswordUtil.hashPassword("secret123", salt);

        assertFalse(PasswordUtil.verifyPassword("wrong", salt, hash));
    }

    @Test
    void verifyPassword_nullValues_returnFalse() {
        assertFalse(PasswordUtil.verifyPassword(null, "salt", "hash"));
        assertFalse(PasswordUtil.verifyPassword("secret123", null, "hash"));
        assertFalse(PasswordUtil.verifyPassword("secret123", "salt", null));
    }
}