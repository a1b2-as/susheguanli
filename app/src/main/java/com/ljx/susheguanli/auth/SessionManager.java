package com.ljx.susheguanli.auth;

import android.content.Context;
import android.content.SharedPreferences;

/**
 * 当前登录状态。只保存用户 id 和用户名，不保存密码。
 */
public class SessionManager {
    private static final String PREFS = "session";
    private static final String KEY_USER_ID = "userId";
    private static final String KEY_USERNAME = "username";
    private static final String KEY_KEEP_LOGIN = "keepLogin";
    private static final String KEY_LAST_USERNAME = "lastUsername";

    private final SharedPreferences prefs;

    public SessionManager(Context context) {
        prefs = context.getApplicationContext().getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    public void login(long userId, String username, boolean keepLogin) {
        prefs.edit()
                .putLong(KEY_USER_ID, userId)
                .putString(KEY_USERNAME, username)
                .putBoolean(KEY_KEEP_LOGIN, keepLogin)
                .putString(KEY_LAST_USERNAME, username)
                .apply();
    }

    public void logout() {
        prefs.edit()
                .remove(KEY_USER_ID)
                .remove(KEY_USERNAME)
                .remove(KEY_KEEP_LOGIN)
                .apply();
    }

    /** 上次勾选了“保持登录”并且没有退出，下次打开 App 直接进主页 */
    public boolean shouldAutoLogin() {
        return prefs.getLong(KEY_USER_ID, 0) > 0 && prefs.getBoolean(KEY_KEEP_LOGIN, false);
    }

    public String username() {
        return prefs.getString(KEY_USERNAME, "");
    }

    /** 上次登录用的用户名，用来预填登录框 */
    public String lastUsername() {
        return prefs.getString(KEY_LAST_USERNAME, "");
    }
}
