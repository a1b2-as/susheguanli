package com.ljx.susheguanli.data.entity;

import androidx.annotation.NonNull;
import androidx.room.Entity;
import androidx.room.Index;
import androidx.room.PrimaryKey;

/**
 * 宿舍（房间）。同一栋楼里房间号不能重复。
 * 床位编号为 1..capacity，住了谁由 {@link Student#dormId} / {@link Student#bedNo} 决定。
 */
@Entity(tableName = "dorms", indices = {@Index(value = {"building", "roomNo"}, unique = true)})
public class Dorm {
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

    public String note;

    /** 例如 "1号楼 101" */
    public String displayName() {
        return building + " " + roomNo;
    }
}
