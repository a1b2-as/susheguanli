package com.ljx.susheguanli.data.entity;

import androidx.annotation.NonNull;
import androidx.room.Entity;
import androidx.room.Index;
import androidx.room.PrimaryKey;

/**
 * 卫生检查与晚归/违纪记录。
 */
@Entity(tableName = "dorm_inspections",
        indices = {
                @Index(value = "dormId"),
                @Index(value = "type"),
                @Index(value = "checkedAt")
        })
public class DormInspection {
    public static final String TYPE_HYGIENE = "HYGIENE";
    public static final String TYPE_LATE = "LATE";
    public static final String TYPE_VIOLATION = "VIOLATION";

    @PrimaryKey(autoGenerate = true)
    public long id;

    public long dormId;

    @NonNull
    public String building = "";

    @NonNull
    public String dormName = "";

    @NonNull
    public String type = TYPE_HYGIENE;

    /** 卫生检查评分（0～100）；晚归/违纪为 null */
    public Integer score;

    /** 晚归/违纪关联学生快照（选填） */
    public String studentNo;
    public String studentName;

    public String note;

    @NonNull
    public String inspector = "";

    public long checkedAt;

    public static String typeLabel(String type) {
        if (TYPE_LATE.equals(type)) {
            return "晚归";
        } else if (TYPE_VIOLATION.equals(type)) {
            return "违纪";
        }
        return "卫生检查";
    }

    public static String gradeLabel(int score) {
        if (score >= 90) {
            return "优";
        } else if (score >= 80) {
            return "良";
        } else if (score >= 60) {
            return "合格";
        }
        return "不合格";
    }
}
