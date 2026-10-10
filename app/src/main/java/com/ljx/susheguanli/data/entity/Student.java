package com.ljx.susheguanli.data.entity;

import androidx.annotation.NonNull;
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
    @PrimaryKey(autoGenerate = true)
    public long id;

    /** 学号 */
    @NonNull
    public String studentNo = "";

    @NonNull
    public String name = "";

    @NonNull
    public String gender = Gender.MALE;

    /** 班级或专业 */
    public String className;

    public String phone;

    public Long dormId;

    /** 床位号，1..宿舍的 capacity */
    public Integer bedNo;

    /** 入住日期，格式 yyyy-MM-dd */
    public String checkInDate;

    public boolean isCheckedIn() {
        return dormId != null;
    }
}
