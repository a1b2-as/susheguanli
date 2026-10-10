package com.ljx.susheguanli.auth;

import android.database.sqlite.SQLiteConstraintException;

import androidx.annotation.WorkerThread;

import com.ljx.susheguanli.data.dao.UserDao;
import com.ljx.susheguanli.data.entity.User;

/**
 * 账号的注册和登录。方法都会访问数据库并计算哈希，必须在后台线程调用。
 */
public class AuthRepository {
    private final UserDao userDao;

    public AuthRepository(UserDao userDao) {
        this.userDao = userDao;
    }

    /** @return 注册成功返回 true，用户名已存在返回 false */
    @WorkerThread
    public boolean register(String username, String password) {
        if (userDao.findByUsername(username) != null) {
            return false;
        }
        User user = new User();
        user.username = username;
        user.salt = PasswordHasher.newSalt();
        user.passwordHash = PasswordHasher.hash(password, user.salt);
        user.createdAt = System.currentTimeMillis();
        try {
            userDao.insert(user);
            return true;
        } catch (SQLiteConstraintException e) {
            // 两次注册几乎同时提交时，由唯一索引兜底
            return false;
        }
    }

    /** @return 用户名和密码都正确时返回该用户，否则返回 null */
    @WorkerThread
    public User login(String username, String password) {
        User user = userDao.findByUsername(username);
        if (user == null || !PasswordHasher.verify(password, user.salt, user.passwordHash)) {
            return null;
        }
        return user;
    }
}
