package com.ljx.susheguanli.auth;

import android.database.sqlite.SQLiteConstraintException;

import androidx.annotation.WorkerThread;
import androidx.lifecycle.LiveData;

import com.ljx.susheguanli.data.dao.UserDao;
import com.ljx.susheguanli.data.entity.User;

import java.util.List;

/**
 * 账号的注册、登录、修改密码与角色权限管理。方法都会访问数据库并计算哈希，必须在后台线程调用。
 */
public class AuthRepository {
    public enum LoginStatus { OK, INVALID_CREDENTIALS, DISABLED }

    public enum PasswordResult { OK, WRONG_OLD, NOT_FOUND }

    public enum AccountUpdateResult { OK, NOT_FOUND, LAST_ADMIN }

    public static final class LoginResult {
        public final LoginStatus status;
        public final User user;

        LoginResult(LoginStatus status, User user) {
            this.status = status;
            this.user = user;
        }
    }

    private final UserDao userDao;

    public AuthRepository(UserDao userDao) {
        this.userDao = userDao;
    }

    public LiveData<List<User>> observeAllUsers() {
        return userDao.observeAll();
    }

    /**
     * 注册新账号：系统首个账号自动成为总管理员，后续注册账号默认为楼栋宿管。
     * @return 注册成功返回 true，用户名已存在返回 false
     */
    @WorkerThread
    public boolean register(String username, String password) {
        if (userDao.findByUsername(username) != null) {
            return false;
        }
        User user = new User();
        user.username = username;
        user.salt = PasswordHasher.newSalt();
        user.passwordHash = PasswordHasher.hash(password, user.salt);
        user.role = userDao.count() == 0 ? User.ROLE_ADMIN : User.ROLE_MANAGER;
        user.enabled = true;
        user.createdAt = System.currentTimeMillis();
        try {
            userDao.insert(user);
            return true;
        } catch (SQLiteConstraintException e) {
            // 两次注册几乎同时提交时，由唯一索引兜底
            return false;
        }
    }

    /** @return 用户名和密码都正确且账号启用时返回该用户，否则返回 null */
    @WorkerThread
    public User login(String username, String password) {
        LoginResult r = loginWithStatus(username, password);
        return r.status == LoginStatus.OK ? r.user : null;
    }

    @WorkerThread
    public LoginResult loginWithStatus(String username, String password) {
        User user = userDao.findByUsername(username);
        if (user == null || !PasswordHasher.verify(password, user.salt, user.passwordHash)) {
            return new LoginResult(LoginStatus.INVALID_CREDENTIALS, null);
        }
        if (!user.enabled) {
            return new LoginResult(LoginStatus.DISABLED, null);
        }
        return new LoginResult(LoginStatus.OK, user);
    }

    @WorkerThread
    public PasswordResult changePassword(long userId, String oldPassword, String newPassword) {
        User user = userDao.findById(userId);
        if (user == null) {
            return PasswordResult.NOT_FOUND;
        }
        if (!PasswordHasher.verify(oldPassword, user.salt, user.passwordHash)) {
            return PasswordResult.WRONG_OLD;
        }
        user.salt = PasswordHasher.newSalt();
        user.passwordHash = PasswordHasher.hash(newPassword, user.salt);
        userDao.update(user);
        return PasswordResult.OK;
    }

    @WorkerThread
    public AccountUpdateResult updateAccount(long targetUserId, String role, String managedBuilding, boolean enabled) {
        User user = userDao.findById(targetUserId);
        if (user == null) {
            return AccountUpdateResult.NOT_FOUND;
        }
        boolean wasActiveAdmin = user.isAdmin() && user.enabled;
        boolean willBeActiveAdmin = User.ROLE_ADMIN.equals(role) && enabled;
        if (wasActiveAdmin && !willBeActiveAdmin && userDao.countActiveAdmins() <= 1) {
            return AccountUpdateResult.LAST_ADMIN;
        }
        user.role = User.ROLE_ADMIN.equals(role) ? User.ROLE_ADMIN : User.ROLE_MANAGER;
        user.managedBuilding = user.isAdmin() || managedBuilding == null || managedBuilding.trim().isEmpty()
                ? null : managedBuilding.trim();
        user.enabled = enabled;
        userDao.update(user);
        return AccountUpdateResult.OK;
    }
}
