package com.ljx.susheguanli.dorm;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

import com.ljx.susheguanli.data.entity.Student;

import org.junit.Test;

import java.util.Arrays;
import java.util.List;

public class BedTest {

    private static Student onBed(Integer bed) {
        Student s = new Student();
        s.bedNo = bed;
        return s;
    }

    @Test
    public void studentsLandOnTheirBeds_restAreEmpty() {
        Student a = onBed(1);
        Student c = onBed(3);
        List<Bed> beds = Bed.layout(4, Arrays.asList(c, a));
        assertEquals(4, beds.size());
        for (int i = 0; i < 4; i++) {
            assertEquals(i + 1, beds.get(i).number);
        }
        assertSame(a, beds.get(0).student);
        assertTrue(beds.get(1).isEmpty());
        assertSame(c, beds.get(2).student);
        assertTrue(beds.get(3).isEmpty());
    }

    @Test
    public void noStudents_allEmpty() {
        List<Bed> beds = Bed.layout(2, null);
        assertEquals(2, beds.size());
        assertTrue(beds.get(0).isEmpty());
        assertTrue(beds.get(1).isEmpty());
    }

    @Test
    public void outOfRangeOrMissingBedNo_isIgnored() {
        List<Bed> beds = Bed.layout(2, Arrays.asList(onBed(5), onBed(null), onBed(0)));
        assertTrue(beds.get(0).isEmpty());
        assertTrue(beds.get(1).isEmpty());
    }
}
