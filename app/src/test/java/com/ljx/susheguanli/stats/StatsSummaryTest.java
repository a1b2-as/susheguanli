package com.ljx.susheguanli.stats;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import com.ljx.susheguanli.data.entity.BedStats;
import com.ljx.susheguanli.data.entity.Gender;
import com.ljx.susheguanli.data.entity.GenderCount;

import org.junit.Test;

import java.util.Arrays;
import java.util.Collections;

public class StatsSummaryTest {

    private static BedStats stats(String key, int dorms, int beds, int occupied) {
        BedStats s = new BedStats();
        s.key = key;
        s.dormCount = dorms;
        s.beds = beds;
        s.occupied = occupied;
        return s;
    }

    private static GenderCount count(String gender, int n) {
        GenderCount c = new GenderCount();
        c.gender = gender;
        c.count = n;
        return c;
    }

    @Test
    public void occupancyPercent_roundsAndHandlesZeroBeds() {
        assertEquals(0, stats("x", 0, 0, 0).occupancyPercent());
        assertEquals(67, stats("x", 1, 3, 2).occupancyPercent());
        assertEquals(33, stats("x", 1, 3, 1).occupancyPercent());
        assertEquals(100, stats("x", 1, 4, 4).occupancyPercent());
        assertEquals(0, stats("x", 1, 4, 5).vacant());
    }

    @Test
    public void totalsAreSummedOverBuildings() {
        StatsSummary s = new StatsSummary(
                Arrays.asList(stats("1号楼", 2, 10, 7), stats("2号楼", 1, 4, 1)),
                Arrays.asList(stats(Gender.MALE, 2, 8, 6), stats(Gender.FEMALE, 1, 6, 2)),
                Collections.emptyList(), 8);
        assertTrue(s.hasDorms());
        assertEquals(3, s.total.dormCount);
        assertEquals(14, s.total.beds);
        assertEquals(8, s.total.occupied);
        assertEquals(6, s.total.vacant());
        assertEquals(57, s.total.occupancyPercent());
        assertEquals(8, s.male.beds);
        assertEquals(6, s.female.beds);
        assertEquals(0, s.unassigned());
    }

    @Test
    public void shortage_whenMoreWaitingStudentsThanBeds() {
        StatsSummary s = new StatsSummary(
                Collections.singletonList(stats("1号楼", 2, 8, 6)),
                Collections.singletonList(stats(Gender.MALE, 2, 8, 6)),
                Arrays.asList(count(Gender.MALE, 5), count(Gender.FEMALE, 3)), 14);
        assertEquals(5, s.unassignedMale);
        assertEquals(3, s.unassignedFemale);
        assertEquals(8, s.unassigned());
        // 男寝空 2 床，5 人等着：差 3
        assertEquals(3, s.maleShortage());
        // 没有女寝：3 人全差
        assertNull(s.female);
        assertEquals(3, s.femaleShortage());
    }

    @Test
    public void noShortage_whenEnoughBeds() {
        StatsSummary s = new StatsSummary(
                Collections.singletonList(stats("1号楼", 1, 4, 1)),
                Collections.singletonList(stats(Gender.MALE, 1, 4, 1)),
                Collections.singletonList(count(Gender.MALE, 3)), 4);
        assertEquals(0, s.maleShortage());
    }

    @Test
    public void emptyDatabase() {
        StatsSummary s = new StatsSummary(Collections.emptyList(), Collections.emptyList(),
                Collections.emptyList(), 0);
        assertFalse(s.hasDorms());
        assertEquals(0, s.total.beds);
        assertEquals(0, s.total.occupancyPercent());
        assertNull(s.male);
        assertEquals(0, s.maleShortage());
    }
}
