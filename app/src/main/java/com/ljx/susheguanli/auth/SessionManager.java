package com.ljx.susheguanli.auth;

import android.content.Context;
import android.content.SharedPreferences;

import com.ljx.susheguanli.data.entity.User;

/**
 * 当前登录状态。只保存用户 id、用户名、角色和负责楼栋，不保存密码。
 */
public class SessionManager {
    private static final String PREFS = "session";
    private static final String KEY_USER_ID = "userId";
    private static final String KEY_USERNAME = "username";
    private static final String KEY_ROLE = "role";
    private static final String KEY_MANAGED_BUILDING = "managedBuilding";
    private static final String KEY_KEEP_LOGIN = "keepLogin";
    private static final String KEY_LAST_USERNAME = "lastUsername";

    private final SharedPreferences prefs;

    public SessionManager(Context context) {
        prefs = context.getApplicationContext().getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    public void login(long userId, String username, boolean keepLogin) {
        login(userId, username, User.ROLE_ADMIN, null, keepLogin);
    }

    public void login(long userId, String username, String role, String managedBuilding, boolean keepLogin) {
        prefs.edit()
                .putLong(KEY_USER_ID, userId)
                .putString(KEY_USERNAME, username)
                .putString(KEY_ROLE, role == null ? User.ROLE_ADMIN : role)
                .putString(KEY_MANAGED_BUILDING, managedBuilding)
                .putBoolean(KEY_KEEP_LOGIN, keepLogin)
                .putString(KEY_LAST_USERNAME, username)
                .apply();
    }

    public void refreshFrom(User user) {
        prefs.edit()
                .putString(KEY_ROLE, user.role)
                .putString(KEY_MANAGED_BUILDING, user.managedBuilding)
                .apply();
    }

    public void logout() {
        prefs.edit()
                .remove(KEY_USER_ID)
                .remove(KEY_USERNAME)
                .remove(KEY_ROLE)
                .remove(KEY_MANAGED_BUILDING)
                .remove(KEY_KEEP_LOGIN)
                .apply();
    }

    /** 上次勾选了“保持登录”并且没有退出，下次打开 App 直接进主页 */
    public boolean shouldAutoLogin() {
        return prefs.getLong(KEY_USER_ID, 0) > 0 && prefs.getBoolean(KEY_KEEP_LOGIN, false);
    }

    public long userId() {
        return prefs.getLong(KEY_USER_ID, 0);
    }

    public String username() {
        return prefs.getString(KEY_USERNAME, "");
    }

    public String role() {
        return prefs.getString(KEY_ROLE, User.ROLE_ADMIN);
    }

    public String managedBuilding() {
        return prefs.getString(KEY_MANAGED_BUILDING, null);
    }

    public boolean isAdmin() {
        return User.ROLE_ADMIN.equals(role());
    }

    public boolean canManageBuilding(String building) {
        if (isAdmin()) {
            return true;
        }
        String b = managedBuilding();
        return b != null && b.equals(building);
    }

    public String roleDisplay() {
        String label = User.roleLabel(role());
        String b = managedBuilding();
        return !isAdmin() && b != null && !b.isEmpty() ? label + " · " + b : label;
    }

    /** 上次登录用的用户名，用来预填登录框 */
    public String lastUsername() {
        return prefs.getString(KEY_LAST_USERNAME, "");
    }
}
