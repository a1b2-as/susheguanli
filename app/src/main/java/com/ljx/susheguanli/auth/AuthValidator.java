package com.ljx.susheguanli.auth;

import com.ljx.susheguanli.R;

/**
 * 注册时的输入校验。返回错误提示的字符串资源 id，0 表示通过。
 */
public final class AuthValidator {
    static final int PASSWORD_MIN = 6;
    static final int PASSWORD_MAX = 20;

    private AuthValidator() {
    }

    public static int checkUsername(String username) {
        if (username == null || username.isEmpty()) {
            return R.string.err_username_empty;
        }
        if (!username.matches("[A-Za-z0-9_]{3,20}")) {
            return R.string.err_username_format;
        }
        return 0;
    }

    public static int checkNewPassword(String password, String confirm) {
        if (password == null || password.isEmpty()) {
            return R.string.err_password_empty;
        }
        if (password.length() < PASSWORD_MIN || password.length() > PASSWORD_MAX) {
            return R.string.err_password_length;
        }
        if (!password.equals(confirm)) {
            return R.string.err_password_mismatch;
        }
        return 0;
    }
}
