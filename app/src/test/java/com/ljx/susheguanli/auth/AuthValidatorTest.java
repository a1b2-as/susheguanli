package com.ljx.susheguanli.auth;

import static org.junit.Assert.assertEquals;

import com.ljx.susheguanli.R;

import org.junit.Test;

public class AuthValidatorTest {

    @Test
    public void username() {
        assertEquals(R.string.err_username_empty, AuthValidator.checkUsername(""));
        assertEquals(R.string.err_username_empty, AuthValidator.checkUsername(null));
        assertEquals(R.string.err_username_format, AuthValidator.checkUsername("ab"));
        assertEquals(R.string.err_username_format, AuthValidator.checkUsername("a b c"));
        assertEquals(R.string.err_username_format, AuthValidator.checkUsername("管理员"));
        assertEquals(R.string.err_username_format, AuthValidator.checkUsername("a23456789012345678901"));
        assertEquals(0, AuthValidator.checkUsername("abc"));
        assertEquals(0, AuthValidator.checkUsername("admin_01"));
    }

    @Test
    public void password() {
        assertEquals(R.string.err_password_empty, AuthValidator.checkNewPassword("", ""));
        assertEquals(R.string.err_password_length, AuthValidator.checkNewPassword("12345", "12345"));
        assertEquals(R.string.err_password_length,
                AuthValidator.checkNewPassword("123456789012345678901", "123456789012345678901"));
        assertEquals(R.string.err_password_mismatch, AuthValidator.checkNewPassword("123456", "123457"));
        assertEquals(0, AuthValidator.checkNewPassword("123456", "123456"));
    }
}
