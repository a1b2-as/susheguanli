package com.ljx.susheguanli.data.dao;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;
import androidx.room.Update;

import com.ljx.susheguanli.data.entity.User;

import java.util.List;

@Dao
public interface UserDao {
    /** 用户名已存在时抛出 SQLiteConstraintException */
    @Insert(onConflict = OnConflictStrategy.ABORT)
    long insert(User user);

    @Update
    int update(User user);

    @Query("SELECT * FROM users WHERE id = :id LIMIT 1")
    User findById(long id);

    @Query("SELECT * FROM users WHERE username = :username LIMIT 1")
    User findByUsername(String username);

    @Query("SELECT * FROM users ORDER BY role, username")
    LiveData<List<User>> observeAll();

    @Query("SELECT * FROM users ORDER BY role, username")
    List<User> getAll();

    @Query("SELECT COUNT(*) FROM users")
    int count();

    @Query("SELECT COUNT(*) FROM users WHERE role = 'ADMIN' AND enabled = 1")
    int countActiveAdmins();
}
