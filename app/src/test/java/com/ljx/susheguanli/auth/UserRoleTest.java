package com.ljx.susheguanli.auth;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import com.ljx.susheguanli.data.entity.User;

import org.junit.Test;

public class UserRoleTest {

    @Test
    public void adminCanManageAllBuildings() {
        User admin = new User();
        admin.role = User.ROLE_ADMIN;
        assertTrue(admin.isAdmin());
        assertTrue(admin.canManageBuilding("1号楼"));
        assertTrue(admin.canManageBuilding("西区3栋"));
        assertEquals("总管理员", User.roleLabel(admin.role));
    }

    @Test
    public void managerCanOnlyManageAssignedBuilding() {
        User manager = new User();
        manager.role = User.ROLE_MANAGER;
        manager.managedBuilding = "1号楼";
        assertFalse(manager.isAdmin());
        assertTrue(manager.canManageBuilding("1号楼"));
        assertFalse(manager.canManageBuilding("2号楼"));
        assertEquals("楼栋宿管", User.roleLabel(manager.role));

        manager.managedBuilding = null;
        assertFalse(manager.canManageBuilding("1号楼"));
    }
}
