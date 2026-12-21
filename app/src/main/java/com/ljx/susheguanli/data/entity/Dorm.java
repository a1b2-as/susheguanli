package com.ljx.susheguanli.data.entity;

import androidx.annotation.NonNull;
import androidx.room.ColumnInfo;
import androidx.room.Entity;
import androidx.room.Index;
import androidx.room.PrimaryKey;

/**
 * 宿舍（房间）。同一栋楼里房间号不能重复。
 * 床位编号为 1..capacity，住了谁由 {@link Student#dormId} / {@link Student#bedNo} 决定。
 */
@Entity(tableName = "dorms", indices = {@Index(value = {"building", "roomNo"}, unique = true)})
public class Dorm {
    public static final String STATUS_ACTIVE = "ACTIVE";
    public static final String STATUS_MAINTENANCE = "MAINTENANCE";
    public static final String STATUS_DISABLED = "DISABLED";

    @PrimaryKey(autoGenerate = true)
    public long id;

    /** 楼栋，例如 "1号楼" */
    @NonNull
    public String building = "";

    /** 房间号，例如 "101" */
    @NonNull
    public String roomNo = "";

    public int floor;

    /** 床位数 */
    public int capacity;

    /** 男生宿舍或女生宿舍，取值见 {@link Gender} */
    @NonNull
    public String gender = Gender.MALE;

    /** 房态：可入住 / 维修中 / 已停用 */
    @NonNull
    @ColumnInfo(defaultValue = "'ACTIVE'")
    public String status = STATUS_ACTIVE;

    public String note;

    /** 例如 "1号楼 101" */
    public String displayName() {
        return building + " " + roomNo;
    }

    public boolean isAvailableForAssign() {
        return STATUS_ACTIVE.equals(status);
    }

    public static String statusLabel(String status) {
        if (STATUS_MAINTENANCE.equals(status)) {
            return "维修中";
        } else if (STATUS_DISABLED.equals(status)) {
            return "已停用";
        }
        return "可入住";
    }
}
