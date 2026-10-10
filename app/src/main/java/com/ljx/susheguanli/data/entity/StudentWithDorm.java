package com.ljx.susheguanli.data.entity;

import androidx.room.Embedded;

/**
 * 学生加上所在宿舍的楼栋和房间号（未分配时两者为 null），用于列表和详情展示。
 */
public class StudentWithDorm {
    @Embedded
    public Student student;

    public String building;

    public String roomNo;

    /** 例如 "1号楼 101"，未分配时返回 null */
    public String dormName() {
        return building == null ? null : building + " " + roomNo;
    }
}
