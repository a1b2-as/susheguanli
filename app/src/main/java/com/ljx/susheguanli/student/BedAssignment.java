package com.ljx.susheguanli.student;

import com.ljx.susheguanli.R;
import com.ljx.susheguanli.data.entity.Dorm;
import com.ljx.susheguanli.data.entity.Student;

import java.util.ArrayList;
import java.util.List;

/**
 * 给学生分配床位（入住、调宿）的规则。纯 Java，方便写单元测试。
 */
public final class BedAssignment {

    public enum Result {
        OK(R.string.msg_assigned),
        NOT_FOUND(R.string.err_assign_not_found),
        GENDER_MISMATCH(R.string.err_assign_gender),
        DORM_UNAVAILABLE(R.string.err_assign_dorm_unavailable),
        BED_OUT_OF_RANGE(R.string.err_assign_bed_range),
        BED_TAKEN(R.string.err_assign_bed_taken),
        SAME_BED(R.string.err_assign_same_bed);

        public final int messageRes;

        Result(int messageRes) {
            this.messageRes = messageRes;
        }
    }

    private BedAssignment() {
    }

    /**
     * @param occupiedBeds 目标宿舍已被占用的床位号（可能包含学生自己当前的床位）
     */
    public static Result check(Student student, Dorm dorm, int bedNo, List<Integer> occupiedBeds) {
        if (student == null || dorm == null) {
            return Result.NOT_FOUND;
        }
        if (!student.gender.equals(dorm.gender)) {
            return Result.GENDER_MISMATCH;
        }
        if (!dorm.isAvailableForAssign()) {
            return Result.DORM_UNAVAILABLE;
        }
        if (bedNo < 1 || bedNo > dorm.capacity) {
            return Result.BED_OUT_OF_RANGE;
        }
        if (student.dormId != null && student.dormId == dorm.id
                && student.bedNo != null && student.bedNo == bedNo) {
            return Result.SAME_BED;
        }
        if (occupiedBeds.contains(bedNo)) {
            return Result.BED_TAKEN;
        }
        return Result.OK;
    }

    /** 宿舍里还空着的床位号 */
    public static List<Integer> emptyBeds(int capacity, List<Integer> occupiedBeds) {
        List<Integer> empty = new ArrayList<>();
        for (int i = 1; i <= capacity; i++) {
            if (!occupiedBeds.contains(i)) {
                empty.add(i);
            }
        }
        return empty;
    }
}
