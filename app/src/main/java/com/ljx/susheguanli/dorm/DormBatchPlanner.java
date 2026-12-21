package com.ljx.susheguanli.dorm;

import com.ljx.susheguanli.R;
import com.ljx.susheguanli.data.entity.Dorm;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * 批量生成宿舍的校验和生成规则。纯 Java，不依赖 Android，方便写单元测试。
 */
public final class DormBatchPlanner {
    public static final int ROOMS_PER_FLOOR_MAX = 99;
    public static final int MAX_BATCH_COUNT = 500;

    /** 出错的输入框 */
    public enum Field { BUILDING, START_FLOOR, END_FLOOR, ROOMS_PER_FLOOR, CAPACITY, GENDER }

    public static final class Error {
        public final Field field;
        public final int messageRes;

        Error(Field field, int messageRes) {
            this.field = field;
            this.messageRes = messageRes;
        }
    }

    public static final class Form {
        public String building = "";
        public String startFloor = "";
        public String endFloor = "";
        public String roomsPerFloor = "";
        public String capacity = "";
        public String gender;
        public String note = "";
    }

    /** 预览摘要：共多少间、多少床位、首尾房间号 */
    public static final class Preview {
        public final int count;
        public final int totalBeds;
        public final String firstRoom;
        public final String lastRoom;

        Preview(int count, int totalBeds, String firstRoom, String lastRoom) {
            this.count = count;
            this.totalBeds = totalBeds;
            this.firstRoom = firstRoom;
            this.lastRoom = lastRoom;
        }
    }

    private DormBatchPlanner() {
    }

    /**
     * @return 第一个错误，全部通过返回 null
     */
    public static Error validate(Form form) {
        if (form.building.isEmpty()) {
            return new Error(Field.BUILDING, R.string.err_building_empty);
        }
        if (form.building.length() > 20) {
            return new Error(Field.BUILDING, R.string.err_building_too_long);
        }
        Integer start = DormValidator.parseInt(form.startFloor);
        if (start == null || start < 1 || start > DormValidator.FLOOR_MAX) {
            return new Error(Field.START_FLOOR, R.string.err_floor_range);
        }
        Integer end = DormValidator.parseInt(form.endFloor);
        if (end == null || end < 1 || end > DormValidator.FLOOR_MAX) {
            return new Error(Field.END_FLOOR, R.string.err_floor_range);
        }
        if (start > end) {
            return new Error(Field.END_FLOOR, R.string.err_batch_floor_order);
        }
        Integer rooms = DormValidator.parseInt(form.roomsPerFloor);
        if (rooms == null || rooms < 1 || rooms > ROOMS_PER_FLOOR_MAX) {
            return new Error(Field.ROOMS_PER_FLOOR, R.string.err_batch_rooms_range);
        }
        if ((end - start + 1) * rooms > MAX_BATCH_COUNT) {
            return new Error(Field.ROOMS_PER_FLOOR, R.string.err_batch_too_many);
        }
        Integer capacity = DormValidator.parseInt(form.capacity);
        if (capacity == null || capacity < DormValidator.CAPACITY_MIN || capacity > DormValidator.CAPACITY_MAX) {
            return new Error(Field.CAPACITY, R.string.err_capacity_range);
        }
        if (form.gender == null) {
            return new Error(Field.GENDER, R.string.err_gender_empty);
        }
        return null;
    }

    /** 根据当前输入计算预览信息；范围不合法或超出上限时返回 null */
    public static Preview preview(String startFloorText, String endFloorText, String roomsText, String capacityText) {
        Integer start = DormValidator.parseInt(startFloorText);
        Integer end = DormValidator.parseInt(endFloorText);
        Integer rooms = DormValidator.parseInt(roomsText);
        Integer capacity = DormValidator.parseInt(capacityText);
        if (start == null || end == null || rooms == null || capacity == null) {
            return null;
        }
        if (start < 1 || end > DormValidator.FLOOR_MAX || start > end) {
            return null;
        }
        if (rooms < 1 || rooms > ROOMS_PER_FLOOR_MAX) {
            return null;
        }
        if (capacity < DormValidator.CAPACITY_MIN || capacity > DormValidator.CAPACITY_MAX) {
            return null;
        }
        int count = (end - start + 1) * rooms;
        if (count > MAX_BATCH_COUNT) {
            return null;
        }
        return new Preview(count, count * capacity, formatRoomNo(start, 1), formatRoomNo(end, rooms));
    }

    /** 按校验通过的表单生成宿舍列表 */
    public static List<Dorm> build(Form form) {
        if (validate(form) != null) {
            throw new IllegalArgumentException("批量生成表单未通过校验");
        }
        int start = Integer.parseInt(form.startFloor.trim());
        int end = Integer.parseInt(form.endFloor.trim());
        int rooms = Integer.parseInt(form.roomsPerFloor.trim());
        int capacity = Integer.parseInt(form.capacity.trim());
        String note = form.note.isEmpty() ? null : form.note;

        List<Dorm> result = new ArrayList<>((end - start + 1) * rooms);
        for (int floor = start; floor <= end; floor++) {
            for (int seq = 1; seq <= rooms; seq++) {
                Dorm d = new Dorm();
                d.building = form.building;
                d.roomNo = formatRoomNo(floor, seq);
                d.floor = floor;
                d.capacity = capacity;
                d.gender = form.gender;
                d.note = note;
                result.add(d);
            }
        }
        return result;
    }

    static String formatRoomNo(int floor, int seq) {
        return String.format(Locale.US, "%d%02d", floor, seq);
    }
}
