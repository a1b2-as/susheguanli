package com.ljx.susheguanli.auth;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class PasswordHasherTest {

    @Test
    public void verify_acceptsCorrectPasswordOnly() {
        String salt = PasswordHasher.newSalt();
        String hash = PasswordHasher.hash("secret123", salt);
        assertTrue(PasswordHasher.verify("secret123", salt, hash));
        assertFalse(PasswordHasher.verify("secret124", salt, hash));
        assertFalse(PasswordHasher.verify("", salt, hash));
    }

    @Test
    public void samePassword_differentSalt_givesDifferentHash() {
        String a = PasswordHasher.hash("secret123", PasswordHasher.newSalt());
        String b = PasswordHasher.hash("secret123", PasswordHasher.newSalt());
        assertNotEquals(a, b);
    }

    @Test
    public void hash_isDeterministicFor256BitOutput() {
        String salt = "00112233445566778899aabbccddeeff";
        String hash = PasswordHasher.hash("secret123", salt);
        assertEquals(hash, PasswordHasher.hash("secret123", salt));
        assertEquals(64, hash.length());
    }

    @Test
    public void hexRoundTrip() {
        byte[] bytes = {0, 1, 15, 16, (byte) 0x7f, (byte) 0x80, (byte) 0xff};
        assertEquals("00010f107f80ff", PasswordHasher.toHex(bytes));
        assertEquals("00010f107f80ff", PasswordHasher.toHex(PasswordHasher.fromHex("00010f107f80ff")));
    }

    @Test
    public void newSalt_isRandom16Bytes() {
        String a = PasswordHasher.newSalt();
        assertEquals(32, a.length());
        assertNotEquals(a, PasswordHasher.newSalt());
    }
}
