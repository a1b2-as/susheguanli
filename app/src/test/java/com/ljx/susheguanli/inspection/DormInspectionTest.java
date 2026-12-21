package com.ljx.susheguanli.inspection;

import static org.junit.Assert.assertEquals;

import com.ljx.susheguanli.data.entity.DormInspection;

import org.junit.Test;

public class DormInspectionTest {

    @Test
    public void labels_matchScoresAndTypes() {
        assertEquals("卫生检查", DormInspection.typeLabel(DormInspection.TYPE_HYGIENE));
        assertEquals("晚归", DormInspection.typeLabel(DormInspection.TYPE_LATE));
        assertEquals("违纪", DormInspection.typeLabel(DormInspection.TYPE_VIOLATION));

        assertEquals("优", DormInspection.gradeLabel(95));
        assertEquals("良", DormInspection.gradeLabel(82));
        assertEquals("合格", DormInspection.gradeLabel(60));
        assertEquals("不合格", DormInspection.gradeLabel(55));
    }
}
