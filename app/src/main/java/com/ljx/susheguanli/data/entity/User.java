package com.ljx.susheguanli.data.entity;

import androidx.annotation.NonNull;
import androidx.room.ColumnInfo;
import androidx.room.Entity;
import androidx.room.Index;
import androidx.room.PrimaryKey;

/**
 * 管理员账号。密码只保存 PBKDF2 哈希和盐，不保存明文。
 * 支持总管理员与楼栋宿管两种角色，以及账号启停。
 */
@Entity(tableName = "users", indices = {@Index(value = "username", unique = true)})
public class User {
    public static final String ROLE_ADMIN = "ADMIN";
    public static final String ROLE_MANAGER = "MANAGER";

    @PrimaryKey(autoGenerate = true)
    public long id;

    @NonNull
    public String username = "";

    @NonNull
    public String passwordHash = "";

    @NonNull
    public String salt = "";

    @NonNull
    @ColumnInfo(defaultValue = "'ADMIN'")
    public String role = ROLE_ADMIN;

    /** 楼栋宿管负责的楼栋（总管理员为 null） */
    public String managedBuilding;

    @ColumnInfo(defaultValue = "1")
    public boolean enabled = true;

    public long createdAt;

    public boolean isAdmin() {
        return ROLE_ADMIN.equals(role);
    }

    public boolean canManageBuilding(String building) {
        return isAdmin() || (managedBuilding != null && managedBuilding.equals(building));
    }

    public static String roleLabel(String role) {
        return ROLE_MANAGER.equals(role) ? "楼栋宿管" : "总管理员";
    }
}
