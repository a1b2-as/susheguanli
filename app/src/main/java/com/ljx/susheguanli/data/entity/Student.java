package com.ljx.susheguanli.data.entity;

import androidx.annotation.NonNull;
import androidx.room.ColumnInfo;
import androidx.room.Entity;
import androidx.room.ForeignKey;
import androidx.room.Index;
import androidx.room.PrimaryKey;

/**
 * 学生。dormId 和 bedNo 为空表示还没分配宿舍。
 * 同一间宿舍的同一个床位只能住一个人；宿舍里还有人时不能删除宿舍。
 */
@Entity(tableName = "students",
        foreignKeys = @ForeignKey(entity = Dorm.class, parentColumns = "id", childColumns = "dormId",
                onDelete = ForeignKey.RESTRICT),
        indices = {
                @Index(value = "studentNo", unique = true),
                @Index(value = "dormId"),
                @Index(value = {"dormId", "bedNo"}, unique = true)
        })
public class Student {
    public static final String STATUS_ACTIVE = "ACTIVE";
    public static final String STATUS_GRADUATED = "GRADUATED";
    public static final String STATUS_SUSPENDED = "SUSPENDED";
    public static final String STATUS_WITHDRAWN = "WITHDRAWN";

    @PrimaryKey(autoGenerate = true)
    public long id;

    /** 学号 */
    @NonNull
    public String studentNo = "";

    @NonNull
    public String name = "";

    @NonNull
    public String gender = Gender.MALE;

    /** 学院 */
    public String college;

    /** 年级，例如 "2026级" */
    public String grade;

    /** 班级或专业 */
    public String className;

    /** 辅导员 */
    public String counselor;

    public String phone;

    /** 学籍状态：在校 / 已毕业 / 休学 / 退学 */
    @NonNull
    @ColumnInfo(defaultValue = "'ACTIVE'")
    public String status = STATUS_ACTIVE;

    public Long dormId;

    /** 床位号，1..宿舍的 capacity */
    public Integer bedNo;

    /** 入住日期，格式 yyyy-MM-dd */
    public String checkInDate;

    public boolean isCheckedIn() {
        return dormId != null;
    }

    public boolean isArchived() {
        return !STATUS_ACTIVE.equals(status);
    }

    public static String statusLabel(String status) {
        if (STATUS_GRADUATED.equals(status)) {
            return "已毕业";
        } else if (STATUS_SUSPENDED.equals(status)) {
            return "休学";
        } else if (STATUS_WITHDRAWN.equals(status)) {
            return "退学";
        }
        return "在校";
    }
}
