package com.ljx.susheguanli.data.entity;

import androidx.room.Embedded;

/**
 * 宿舍加上已入住人数，用于列表展示。
 */
public class DormWithOccupancy {
    @Embedded
    public Dorm dorm;

    public int occupied;

    public int vacancies() {
        return Math.max(0, dorm.capacity - occupied);
    }

    public boolean isFull() {
        return occupied >= dorm.capacity;
    }
}
