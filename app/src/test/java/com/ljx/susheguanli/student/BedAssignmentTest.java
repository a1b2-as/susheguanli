package com.ljx.susheguanli.student;

import static org.junit.Assert.assertEquals;

import com.ljx.susheguanli.data.entity.Dorm;
import com.ljx.susheguanli.data.entity.Gender;
import com.ljx.susheguanli.data.entity.Student;

import org.junit.Test;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

public class BedAssignmentTest {

    private static Dorm dorm(long id, String gender, int capacity) {
        Dorm d = new Dorm();
        d.id = id;
        d.gender = gender;
        d.capacity = capacity;
        return d;
    }

    private static Student student(String gender, Long dormId, Integer bed) {
        Student s = new Student();
        s.gender = gender;
        s.dormId = dormId;
        s.bedNo = bed;
        return s;
    }

    private static final List<Integer> NONE = Collections.emptyList();

    @Test
    public void ok_whenGenderMatchesAndBedFree() {
        assertEquals(BedAssignment.Result.OK,
                BedAssignment.check(student(Gender.MALE, null, null), dorm(1, Gender.MALE, 4), 2, Arrays.asList(1, 3)));
    }

    @Test
    public void missingStudentOrDorm() {
        assertEquals(BedAssignment.Result.NOT_FOUND, BedAssignment.check(null, dorm(1, Gender.MALE, 4), 1, NONE));
        assertEquals(BedAssignment.Result.NOT_FOUND, BedAssignment.check(student(Gender.MALE, null, null), null, 1, NONE));
    }

    @Test
    public void genderMismatch() {
        assertEquals(BedAssignment.Result.GENDER_MISMATCH,
                BedAssignment.check(student(Gender.FEMALE, null, null), dorm(1, Gender.MALE, 4), 1, NONE));
    }

    @Test
    public void unavailableDorm_isRejected() {
        Dorm maintenance = dorm(1, Gender.MALE, 4);
        maintenance.status = Dorm.STATUS_MAINTENANCE;
        assertEquals(BedAssignment.Result.DORM_UNAVAILABLE,
                BedAssignment.check(student(Gender.MALE, null, null), maintenance, 1, NONE));
        maintenance.status = Dorm.STATUS_DISABLED;
        assertEquals(BedAssignment.Result.DORM_UNAVAILABLE,
                BedAssignment.check(student(Gender.MALE, null, null), maintenance, 1, NONE));
    }

    @Test
    public void bedOutOfRange() {
        Student s = student(Gender.MALE, null, null);
        assertEquals(BedAssignment.Result.BED_OUT_OF_RANGE, BedAssignment.check(s, dorm(1, Gender.MALE, 4), 0, NONE));
        assertEquals(BedAssignment.Result.BED_OUT_OF_RANGE, BedAssignment.check(s, dorm(1, Gender.MALE, 4), 5, NONE));
    }

    @Test
    public void bedTaken() {
        assertEquals(BedAssignment.Result.BED_TAKEN,
                BedAssignment.check(student(Gender.MALE, null, null), dorm(1, Gender.MALE, 4), 3, Arrays.asList(3)));
    }

    @Test
    public void moving_toOwnBedIsRejected_butAnotherBedInSameDormIsFine() {
        Student s = student(Gender.MALE, 1L, 2);
        assertEquals(BedAssignment.Result.SAME_BED,
                BedAssignment.check(s, dorm(1, Gender.MALE, 4), 2, Arrays.asList(2)));
        assertEquals(BedAssignment.Result.OK,
                BedAssignment.check(s, dorm(1, Gender.MALE, 4), 4, Arrays.asList(2)));
        // 另一间宿舍的同号床位不算“同一张床”
        assertEquals(BedAssignment.Result.OK,
                BedAssignment.check(s, dorm(2, Gender.MALE, 4), 2, NONE));
    }

    @Test
    public void emptyBeds() {
        assertEquals(Arrays.asList(2, 4), BedAssignment.emptyBeds(4, Arrays.asList(1, 3)));
        assertEquals(Collections.emptyList(), BedAssignment.emptyBeds(2, Arrays.asList(1, 2)));
        assertEquals(Arrays.asList(1, 2, 3), BedAssignment.emptyBeds(3, NONE));
    }
}
