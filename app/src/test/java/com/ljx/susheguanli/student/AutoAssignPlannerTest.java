package com.ljx.susheguanli.student;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import com.ljx.susheguanli.data.entity.Dorm;
import com.ljx.susheguanli.data.entity.Gender;
import com.ljx.susheguanli.data.entity.Student;

import org.junit.Test;

import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class AutoAssignPlannerTest {

    private static Dorm dorm(long id, String building, String roomNo, String gender, int capacity) {
        Dorm d = new Dorm();
        d.id = id;
        d.building = building;
        d.roomNo = roomNo;
        d.floor = 1;
        d.gender = gender;
        d.capacity = capacity;
        return d;
    }

    private static Student student(long id, String no, String name, String gender, String className) {
        Student s = new Student();
        s.id = id;
        s.studentNo = no;
        s.name = name;
        s.gender = gender;
        s.className = className;
        return s;
    }

    private static Student housed(long id, String no, String name, String gender, String className, long dormId, int bedNo) {
        Student s = student(id, no, name, gender, className);
        s.dormId = dormId;
        s.bedNo = bedNo;
        s.checkInDate = "2026-09-01";
        return s;
    }

    @Test
    public void groupsSameClassTogether_andMatchesGender() {
        List<Dorm> dorms = Arrays.asList(
                dorm(1, "1号楼", "101", Gender.MALE, 2),
                dorm(2, "1号楼", "102", Gender.MALE, 2),
                dorm(3, "2号楼", "201", Gender.FEMALE, 2)
        );
        List<Student> students = Arrays.asList(
                student(1, "2026001", "男A1", Gender.MALE, "计科1班"),
                student(2, "2026002", "男B1", Gender.MALE, "计科2班"),
                student(3, "2026003", "男A2", Gender.MALE, "计科1班"),
                student(4, "2026004", "男B2", Gender.MALE, "计科2班"),
                student(5, "2026005", "女A1", Gender.FEMALE, "计科1班")
        );

        AutoAssignPlanner.Plan plan = AutoAssignPlanner.plan(dorms, students);
        assertEquals(5, plan.totalUnassigned());
        assertEquals(5, plan.assignedCount());
        assertEquals(0, plan.shortageCount());

        Map<Long, AutoAssignPlanner.Assignment> byId = new HashMap<>();
        for (AutoAssignPlanner.Assignment a : plan.assignments) {
            byId.put(a.studentId, a);
        }
        // 男A1/男A2 同寝，男B1/男B2 同寝，且都在男寝
        assertEquals(byId.get(1L).dormId, byId.get(3L).dormId);
        assertEquals(byId.get(2L).dormId, byId.get(4L).dormId);
        assertTrue(byId.get(1L).dormId != byId.get(2L).dormId);
        assertEquals(3L, byId.get(5L).dormId);
        assertEquals(1, byId.get(5L).bedNo);
    }

    @Test
    public void joinsExistingClassmates_andSkipsOccupiedBeds() {
        List<Dorm> dorms = Arrays.asList(
                dorm(1, "1号楼", "101", Gender.MALE, 3),
                dorm(2, "1号楼", "102", Gender.MALE, 3)
        );
        List<Student> students = Arrays.asList(
                housed(10, "2026000", "已住2班", Gender.MALE, "计科2班", 2, 1),
                student(11, "2026001", "新2班", Gender.MALE, "计科2班"),
                student(12, "2026002", "新1班", Gender.MALE, "计科1班")
        );

        AutoAssignPlanner.Plan plan = AutoAssignPlanner.plan(dorms, students);
        assertEquals(2, plan.assignedCount());
        Map<Long, AutoAssignPlanner.Assignment> byId = new HashMap<>();
        for (AutoAssignPlanner.Assignment a : plan.assignments) {
            byId.put(a.studentId, a);
        }
        // 新2班应优先进入已有2班同学的102，并跳过已占的1号床
        assertEquals(2L, byId.get(11L).dormId);
        assertEquals(2, byId.get(11L).bedNo);
        // 新1班应进入空宿舍101的1号床
        assertEquals(1L, byId.get(12L).dormId);
        assertEquals(1, byId.get(12L).bedNo);
    }

    @Test
    public void reportsShortageWhenBedsInsufficient() {
        List<Dorm> dorms = Collections.singletonList(
                dorm(1, "1号楼", "101", Gender.MALE, 1)
        );
        List<Student> students = Arrays.asList(
                student(1, "2026001", "男1", Gender.MALE, "计科1班"),
                student(2, "2026002", "男2", Gender.MALE, "计科1班"),
                student(3, "2026003", "女1", Gender.FEMALE, null)
        );

        AutoAssignPlanner.Plan plan = AutoAssignPlanner.plan(dorms, students);
        assertEquals(3, plan.totalUnassigned());
        assertEquals(1, plan.assignedCount());
        assertEquals(2, plan.maleUnassigned);
        assertEquals(1, plan.maleAssigned);
        assertEquals(1, plan.maleShortage);
        assertEquals(1, plan.femaleUnassigned);
        assertEquals(0, plan.femaleAssigned);
        assertEquals(1, plan.femaleShortage);
        assertEquals(2, plan.shortageCount());
    }

    @Test
    public void blankClassNamesStillGetAssigned() {
        List<Dorm> dorms = Collections.singletonList(
                dorm(1, "1号楼", "101", Gender.MALE, 2)
        );
        List<Student> students = Arrays.asList(
                student(1, "2026001", "甲", Gender.MALE, null),
                student(2, "2026002", "乙", Gender.MALE, "  ")
        );

        AutoAssignPlanner.Plan plan = AutoAssignPlanner.plan(dorms, students);
        assertEquals(2, plan.assignedCount());
        assertEquals(0, plan.shortageCount());
    }

    @Test
    public void skipsMaintenanceDormsAndArchivedStudents() {
        Dorm m = dorm(1, "1号楼", "101", Gender.MALE, 4);
        m.status = Dorm.STATUS_MAINTENANCE;
        Dorm ok = dorm(2, "1号楼", "102", Gender.MALE, 2);

        Student active = student(1, "2026001", "在校", Gender.MALE, "计科1班");
        Student archived = student(2, "2026002", "毕业", Gender.MALE, "计科1班");
        archived.status = Student.STATUS_GRADUATED;

        AutoAssignPlanner.Plan plan = AutoAssignPlanner.plan(Arrays.asList(m, ok), Arrays.asList(active, archived));
        assertEquals(1, plan.totalUnassigned());
        assertEquals(1, plan.assignedCount());
        assertEquals(2L, plan.assignments.get(0).dormId);
    }
}
