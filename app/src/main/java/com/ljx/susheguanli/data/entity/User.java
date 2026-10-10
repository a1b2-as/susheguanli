package com.ljx.susheguanli.data.entity;

import androidx.annotation.NonNull;
import androidx.room.Entity;
import androidx.room.Index;
import androidx.room.PrimaryKey;

/**
 * 管理员账号。密码只保存 PBKDF2 哈希和盐，不保存明文。
 */
@Entity(tableName = "users", indices = {@Index(value = "username", unique = true)})
public class User {
    @PrimaryKey(autoGenerate = true)
    public long id;

    @NonNull
    public String username = "";

    @NonNull
    public String passwordHash = "";

    @NonNull
    public String salt = "";

    public long createdAt;
}
