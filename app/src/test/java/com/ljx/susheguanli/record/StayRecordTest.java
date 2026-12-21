package com.ljx.susheguanli.record;

import static org.junit.Assert.assertEquals;

import com.ljx.susheguanli.data.entity.StayRecord;
import com.ljx.susheguanli.data.entity.Student;

import org.junit.Test;

public class StayRecordTest {

    @Test
    public void movementText_formatsEachAction() {
        Student s = new Student();
        s.id = 1;
        s.studentNo = "20260001";
        s.name = "张三";

        StayRecord checkIn = StayRecord.of(s, StayRecord.ACTION_CHECK_IN, null, null, "1号楼 101", 1, "admin", null);
        assertEquals("入住", StayRecord.actionLabel(checkIn.action));
        assertEquals("→ 1号楼 101 · 1号床", checkIn.movementText());

        StayRecord move = StayRecord.of(s, StayRecord.ACTION_MOVE, "1号楼 101", 1, "1号楼 102", 3, "admin", null);
        assertEquals("调宿", StayRecord.actionLabel(move.action));
        assertEquals("1号楼 101 · 1号床 → 1号楼 102 · 3号床", move.movementText());

        StayRecord checkOut = StayRecord.of(s, StayRecord.ACTION_CHECK_OUT, "1号楼 102", 3, null, null, "admin", null);
        assertEquals("退宿", StayRecord.actionLabel(checkOut.action));
        assertEquals("1号楼 102 · 3号床 → 退宿", checkOut.movementText());

        StayRecord deleteUnassigned = StayRecord.of(s, StayRecord.ACTION_DELETE, null, null, null, null, "admin", null);
        assertEquals("删除", StayRecord.actionLabel(deleteUnassigned.action));
        assertEquals("未分配", deleteUnassigned.movementText());
    }
}
