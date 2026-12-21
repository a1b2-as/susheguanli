package com.ljx.susheguanli.data.entity;

import androidx.annotation.NonNull;
import androidx.room.Entity;
import androidx.room.Index;
import androidx.room.PrimaryKey;

/**
 * 住宿变动流水（审计留痕）。
 * 不设指向 students 的外键，确保学生被删除后历史记录仍可追溯。
 */
@Entity(tableName = "stay_records",
        indices = {
                @Index(value = "studentId"),
                @Index(value = "timestamp")
        })
public class StayRecord {
    public static final String ACTION_CHECK_IN = "CHECK_IN";
    public static final String ACTION_MOVE = "MOVE";
    public static final String ACTION_AUTO_ASSIGN = "AUTO_ASSIGN";
    public static final String ACTION_SWAP = "SWAP";
    public static final String ACTION_CHECK_OUT = "CHECK_OUT";
    public static final String ACTION_ARCHIVE = "ARCHIVE";
    public static final String ACTION_RESTORE = "RESTORE";
    public static final String ACTION_DELETE = "DELETE";

    @PrimaryKey(autoGenerate = true)
    public long id;

    public long studentId;

    @NonNull
    public String studentNo = "";

    @NonNull
    public String studentName = "";

    @NonNull
    public String action = ACTION_CHECK_IN;

    public String fromDorm;
    public Integer fromBedNo;
    public String toDorm;
    public Integer toBedNo;

    @NonNull
    public String operator = "";

    public long timestamp;

    public String note;

    public static StayRecord of(Student student, String action,
                                String fromDorm, Integer fromBedNo,
                                String toDorm, Integer toBedNo,
                                String operator, String note) {
        StayRecord r = new StayRecord();
        r.studentId = student.id;
        r.studentNo = student.studentNo;
        r.studentName = student.name;
        r.action = action;
        r.fromDorm = fromDorm;
        r.fromBedNo = fromBedNo;
        r.toDorm = toDorm;
        r.toBedNo = toBedNo;
        r.operator = operator == null ? "" : operator;
        r.timestamp = System.currentTimeMillis();
        r.note = note;
        return r;
    }

    public static String actionLabel(String action) {
        if (ACTION_MOVE.equals(action)) {
            return "调宿";
        } else if (ACTION_AUTO_ASSIGN.equals(action)) {
            return "自动分配";
        } else if (ACTION_SWAP.equals(action)) {
            return "互换床位";
        } else if (ACTION_CHECK_OUT.equals(action)) {
            return "退宿";
        } else if (ACTION_ARCHIVE.equals(action)) {
            return "归档";
        } else if (ACTION_RESTORE.equals(action)) {
            return "恢复在校";
        } else if (ACTION_DELETE.equals(action)) {
            return "删除";
        }
        return "入住";
    }

    public static String formatBed(String dorm, Integer bedNo) {
        if (dorm == null || dorm.isEmpty()) {
            return "未分配";
        }
        return bedNo == null ? dorm : dorm + " · " + bedNo + "号床";
    }

    /** 格式化变动路径，例如 "1号楼 101 · 1号床 → 1号楼 102 · 2号床" */
    public String movementText() {
        String from = formatBed(fromDorm, fromBedNo);
        String to = formatBed(toDorm, toBedNo);
        if (ACTION_CHECK_IN.equals(action) || ACTION_AUTO_ASSIGN.equals(action)) {
            return "→ " + to;
        }
        if (ACTION_CHECK_OUT.equals(action) || ACTION_DELETE.equals(action) || ACTION_ARCHIVE.equals(action)) {
            return fromDorm == null ? "未分配" : from + " → 退宿";
        }
        if (ACTION_RESTORE.equals(action)) {
            return "恢复为在校未分配状态";
        }
        return from + " → " + to;
    }
}
