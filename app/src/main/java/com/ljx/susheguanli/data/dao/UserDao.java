package com.ljx.susheguanli.data.dao;

import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;

import com.ljx.susheguanli.data.entity.User;

@Dao
public interface UserDao {
    /** 用户名已存在时抛出 SQLiteConstraintException */
    @Insert(onConflict = OnConflictStrategy.ABORT)
    long insert(User user);

    @Query("SELECT * FROM users WHERE username = :username LIMIT 1")
    User findByUsername(String username);

    @Query("SELECT COUNT(*) FROM users")
    int count();
}
