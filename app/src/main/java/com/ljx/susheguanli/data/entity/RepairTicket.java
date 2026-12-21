package com.ljx.susheguanli.data.entity;

import androidx.annotation.NonNull;
import androidx.room.Entity;
import androidx.room.Index;
import androidx.room.PrimaryKey;

/**
 * 报修工单。状态流转：待受理 → 处理中 → 已完工 → 已关闭。
 * 不设强制外键，保留 dormName 快照，方便历史工单长期查询。
 */
@Entity(tableName = "repair_tickets",
        indices = {
                @Index(value = "dormId"),
                @Index(value = "status"),
                @Index(value = "createdAt")
        })
public class RepairTicket {
    public static final String STATUS_PENDING = "PENDING";
    public static final String STATUS_IN_PROGRESS = "IN_PROGRESS";
    public static final String STATUS_COMPLETED = "COMPLETED";
    public static final String STATUS_CLOSED = "CLOSED";

    public static final String CAT_PLUMBING = "水电";
    public static final String CAT_FURNITURE = "家具";
    public static final String CAT_DOOR_WINDOW = "门窗";
    public static final String CAT_NETWORK = "网络";
    public static final String CAT_OTHER = "其他";

    public static final String PRIORITY_NORMAL = "NORMAL";
    public static final String PRIORITY_URGENT = "URGENT";

    @PrimaryKey(autoGenerate = true)
    public long id;

    public long dormId;

    @NonNull
    public String building = "";

    @NonNull
    public String dormName = "";

    @NonNull
    public String category = CAT_OTHER;

    @NonNull
    public String priority = PRIORITY_NORMAL;

    @NonNull
    public String description = "";

    public String reporter;
    public String phone;

    @NonNull
    public String status = STATUS_PENDING;

    public String handler;
    public String handleNote;

    public long createdAt;
    public Long finishedAt;

    public static String statusLabel(String status) {
        if (STATUS_IN_PROGRESS.equals(status)) {
            return "处理中";
        } else if (STATUS_COMPLETED.equals(status)) {
            return "已完工";
        } else if (STATUS_CLOSED.equals(status)) {
            return "已关闭";
        }
        return "待受理";
    }

    public static String priorityLabel(String priority) {
        return PRIORITY_URGENT.equals(priority) ? "紧急" : "普通";
    }

    public static boolean canTransition(String from, String to) {
        if (from == null || to == null || from.equals(to)) {
            return false;
        }
        if (STATUS_PENDING.equals(from)) {
            return STATUS_IN_PROGRESS.equals(to) || STATUS_CLOSED.equals(to);
        }
        if (STATUS_IN_PROGRESS.equals(from)) {
            return STATUS_COMPLETED.equals(to) || STATUS_PENDING.equals(to) || STATUS_CLOSED.equals(to);
        }
        if (STATUS_COMPLETED.equals(from)) {
            return STATUS_CLOSED.equals(to) || STATUS_IN_PROGRESS.equals(to);
        }
        return false;
    }
}
