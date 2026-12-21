package com.ljx.susheguanli.dorm;

import com.ljx.susheguanli.R;
import com.ljx.susheguanli.data.entity.Dorm;

/**
 * 宿舍表单的校验规则。纯 Java，不依赖 Android，方便写单元测试。
 */
public final class DormValidator {
    public static final int CAPACITY_MIN = 1;
    public static final int CAPACITY_MAX = 12;
    public static final int FLOOR_MAX = 50;

    /** 出错的输入框 */
    public enum Field { BUILDING, ROOM_NO, FLOOR, CAPACITY, GENDER }

    public static final class Error {
        public final Field field;
        public final int messageRes;

        Error(Field field, int messageRes) {
            this.field = field;
            this.messageRes = messageRes;
        }
    }

    /** 新增和编辑共同的输入 */
    public static final class Form {
        public String building = "";
        public String roomNo = "";
        /** 可以留空，留空时按房间号推算 */
        public String floor = "";
        public String capacity = "";
        public String gender;
        public String status = Dorm.STATUS_ACTIVE;
        public String note = "";
    }

    /** 编辑已有宿舍时需要的现状 */
    public static final class Current {
        /** 已入住人数 */
        public int occupied;
        /** 已被占用的最大床位号，没有人住时为 0 */
        public int maxOccupiedBed;
        /** 原来的男女寝 */
        public String gender;
    }

    private DormValidator() {
    }

    /**
     * @param current 新增时传 null
     * @return 第一个错误，全部通过返回 null
     */
    public static Error validate(Form form, Current current) {
        if (form.building.isEmpty()) {
            return new Error(Field.BUILDING, R.string.err_building_empty);
        }
        if (form.building.length() > 20) {
            return new Error(Field.BUILDING, R.string.err_building_too_long);
        }
        if (form.roomNo.isEmpty()) {
            return new Error(Field.ROOM_NO, R.string.err_room_empty);
        }
        if (!form.roomNo.matches("[A-Za-z0-9-]{1,10}")) {
            return new Error(Field.ROOM_NO, R.string.err_room_format);
        }
        Integer floor = resolveFloor(form.floor, form.roomNo);
        if (floor == null) {
            return new Error(Field.FLOOR, form.floor.isEmpty() ? R.string.err_floor_empty : R.string.err_floor_range);
        }
        Integer capacity = parseInt(form.capacity);
        if (capacity == null || capacity < CAPACITY_MIN || capacity > CAPACITY_MAX) {
            return new Error(Field.CAPACITY, R.string.err_capacity_range);
        }
        if (form.gender == null) {
            return new Error(Field.GENDER, R.string.err_gender_empty);
        }
        if (current != null) {
            if (capacity < current.maxOccupiedBed) {
                return new Error(Field.CAPACITY, R.string.err_capacity_below_occupied);
            }
            if (current.occupied > 0 && !form.gender.equals(current.gender)) {
                return new Error(Field.GENDER, R.string.err_gender_locked);
            }
        }
        return null;
    }

    /**
     * 楼层：填了就用填的（1～50），没填就从纯数字房间号推算，例如 "305" → 3，"1203" → 12。
     *
     * @return 无法确定或超出范围时返回 null
     */
    public static Integer resolveFloor(String floorText, String roomNo) {
        Integer floor = floorText.isEmpty() ? deriveFloor(roomNo) : parseInt(floorText);
        if (floor == null || floor < 1 || floor > FLOOR_MAX) {
            return null;
        }
        return floor;
    }

    static Integer deriveFloor(String roomNo) {
        if (roomNo.length() < 3 || !roomNo.matches("\\d+")) {
            return null;
        }
        return parseInt(roomNo.substring(0, roomNo.length() - 2));
    }

    static Integer parseInt(String text) {
        try {
            return Integer.parseInt(text.trim());
        } catch (NumberFormatException e) {
            return null;
        }
    }
}
