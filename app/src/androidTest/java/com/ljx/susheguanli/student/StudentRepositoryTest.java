package com.ljx.susheguanli.student;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import androidx.arch.core.executor.testing.InstantTaskExecutorRule;
import androidx.lifecycle.LiveData;
import androidx.room.Room;
import androidx.test.core.app.ApplicationProvider;
import androidx.test.ext.junit.runners.AndroidJUnit4;

import com.ljx.susheguanli.data.AppDatabase;
import com.ljx.susheguanli.data.dao.StudentDao;
import com.ljx.susheguanli.data.entity.Dorm;
import com.ljx.susheguanli.data.entity.DormWithOccupancy;
import com.ljx.susheguanli.data.entity.Gender;
import com.ljx.susheguanli.data.entity.Student;
import com.ljx.susheguanli.data.entity.StudentWithDorm;

import org.junit.After;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

import java.util.Arrays;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

@RunWith(AndroidJUnit4.class)
public class StudentRepositoryTest {
    @Rule
    public InstantTaskExecutorRule instantTaskExecutorRule = new InstantTaskExecutorRule();

    private AppDatabase db;
    private StudentRepository repo;
    private long maleDorm;
    private long femaleDorm;

    @Before
    public void setUp() {
        db = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), AppDatabase.class)
                .allowMainThreadQueries().build();
        repo = new StudentRepository(db);
        maleDorm = db.dormDao().insert(dorm("1号楼", "101", Gender.MALE, 2));
        femaleDorm = db.dormDao().insert(dorm("2号楼", "201", Gender.FEMALE, 4));
    }

    @After
    public void tearDown() {
        db.close();
    }

    private static Dorm dorm(String building, String roomNo, String gender, int capacity) {
        Dorm d = new Dorm();
        d.building = building;
        d.roomNo = roomNo;
        d.floor = 1;
        d.capacity = capacity;
        d.gender = gender;
        return d;
    }

    private long newStudent(String no, String name, String gender) {
        Student s = new Student();
        s.studentNo = no;
        s.name = name;
        s.gender = gender;
        assertEquals(StudentRepository.SaveResult.OK, repo.save(s));
        return s.id;
    }

    private static <T> T value(LiveData<T> liveData) {
        AtomicReference<T> ref = new AtomicReference<>();
        liveData.observeForever(ref::set);
        return ref.get();
    }

    @Test
    public void assign_setsDormBedAndDate() {
        long id = newStudent("2023001", "张三", Gender.MALE);
        assertEquals(BedAssignment.Result.OK, repo.assign(id, maleDorm, 2, "2026-09-01"));
        Student s = repo.getStudent(id);
        assertEquals(Long.valueOf(maleDorm), s.dormId);
        assertEquals(Integer.valueOf(2), s.bedNo);
        assertEquals("2026-09-01", s.checkInDate);
    }

    @Test
    public void assign_rejectsWrongGenderTakenBedAndMissing() {
        long boy = newStudent("2023001", "张三", Gender.MALE);
        long boy2 = newStudent("2023002", "李四", Gender.MALE);
        assertEquals(BedAssignment.Result.GENDER_MISMATCH, repo.assign(boy, femaleDorm, 1));
        assertEquals(BedAssignment.Result.OK, repo.assign(boy, maleDorm, 1));
        assertEquals(BedAssignment.Result.BED_TAKEN, repo.assign(boy2, maleDorm, 1));
        assertEquals(BedAssignment.Result.BED_OUT_OF_RANGE, repo.assign(boy2, maleDorm, 3));
        assertEquals(BedAssignment.Result.NOT_FOUND, repo.assign(999, maleDorm, 2));
        assertEquals(BedAssignment.Result.NOT_FOUND, repo.assign(boy2, 999, 2));
        assertNull(repo.getStudent(boy2).dormId);
    }

    @Test
    public void move_freesOldBed() {
        long boy = newStudent("2023001", "张三", Gender.MALE);
        long boy2 = newStudent("2023002", "李四", Gender.MALE);
        long otherDorm = db.dormDao().insert(dorm("1号楼", "102", Gender.MALE, 4));
        repo.assign(boy, maleDorm, 1);

        assertEquals(BedAssignment.Result.OK, repo.assign(boy, otherDorm, 3));
        assertEquals(Arrays.asList(3), repo.occupiedBeds(otherDorm));
        assertTrue(repo.occupiedBeds(maleDorm).isEmpty());
        // 原来的床空出来，别人可以住
        assertEquals(BedAssignment.Result.OK, repo.assign(boy2, maleDorm, 1));
        // 同一间宿舍里换床
        assertEquals(BedAssignment.Result.OK, repo.assign(boy2, maleDorm, 2));
        assertEquals(BedAssignment.Result.SAME_BED, repo.assign(boy2, maleDorm, 2));
    }

    @Test
    public void checkOut_clearsAssignment() {
        long boy = newStudent("2023001", "张三", Gender.MALE);
        assertFalse(repo.checkOut(boy));
        repo.assign(boy, maleDorm, 1);
        assertTrue(repo.checkOut(boy));
        Student s = repo.getStudent(boy);
        assertNull(s.dormId);
        assertNull(s.bedNo);
        assertNull(s.checkInDate);
        assertTrue(repo.occupiedBeds(maleDorm).isEmpty());
    }

    @Test
    public void save_duplicateNo_andGenderLockedWhileCheckedIn() {
        long boy = newStudent("2023001", "张三", Gender.MALE);
        Student dup = new Student();
        dup.studentNo = "2023001";
        dup.name = "重复";
        assertEquals(StudentRepository.SaveResult.DUPLICATE_NO, repo.save(dup));

        repo.assign(boy, maleDorm, 1);
        Student edit = new Student();
        edit.id = boy;
        edit.studentNo = "2023001";
        edit.name = "张三丰";
        edit.gender = Gender.FEMALE;
        assertEquals(StudentRepository.SaveResult.GENDER_LOCKED, repo.save(edit));

        edit.gender = Gender.MALE;
        assertEquals(StudentRepository.SaveResult.OK, repo.save(edit));
        Student s = repo.getStudent(boy);
        assertEquals("张三丰", s.name);
        // 编辑基本信息不会动宿舍
        assertEquals(Long.valueOf(maleDorm), s.dormId);
        assertEquals(Integer.valueOf(1), s.bedNo);
    }

    @Test
    public void list_filtersByStatusAndKeyword_withDormName() {
        long a = newStudent("2023001", "张三", Gender.MALE);
        newStudent("2023002", "李四", Gender.MALE);
        newStudent("2023101", "王芳", Gender.FEMALE);
        repo.assign(a, maleDorm, 1);

        List<StudentWithDorm> all = value(repo.observeList(StudentDao.STATUS_ALL, null, ""));
        assertEquals(3, all.size());
        assertEquals("1号楼 101", all.get(0).dormName());
        assertNull(all.get(1).dormName());

        assertEquals(1, value(repo.observeList(StudentDao.STATUS_CHECKED_IN, null, "")).size());
        assertEquals(2, value(repo.observeList(StudentDao.STATUS_UNASSIGNED, null, "")).size());
        assertEquals(1, value(repo.observeList(StudentDao.STATUS_ALL, null, "王")).size());
        assertEquals(2, value(repo.observeList(StudentDao.STATUS_ALL, null, "20230")).size());
        assertEquals(0, value(repo.observeList(StudentDao.STATUS_CHECKED_IN, null, "李")).size());
        assertEquals(2, value(repo.observeList(StudentDao.STATUS_ALL, Gender.MALE, "")).size());
        assertEquals(1, value(repo.observeList(StudentDao.STATUS_ALL, Gender.FEMALE, "")).size());
        assertEquals(1, value(repo.observeList(StudentDao.STATUS_UNASSIGNED, Gender.FEMALE, "")).size());
        assertEquals(1, repo.checkedInForExport().size());

        assertEquals(1, repo.unassigned(Gender.MALE).size());
        assertEquals(1, repo.unassigned(Gender.FEMALE).size());
    }

    @Test
    public void availableDorms_matchGender_andHideFullOnes() {
        assertEquals(1, value(repo.observeAvailableDorms(Gender.MALE)).size());
        long a = newStudent("2023001", "张三", Gender.MALE);
        long b = newStudent("2023002", "李四", Gender.MALE);
        repo.assign(a, maleDorm, 1);
        List<DormWithOccupancy> stillOne = value(repo.observeAvailableDorms(Gender.MALE));
        assertEquals(1, stillOne.size());
        assertEquals(1, stillOne.get(0).occupied);
        repo.assign(b, maleDorm, 2);
        assertTrue(value(repo.observeAvailableDorms(Gender.MALE)).isEmpty());
        assertEquals(1, value(repo.observeAvailableDorms(Gender.FEMALE)).size());
    }

    @Test
    public void importBatch_insertsNewAndSkipsDuplicates() {
        newStudent("20260101", "已存在", Gender.MALE);
        StudentImportParser.ParseResult parsed = StudentImportParser.parse(
                "20260101,张三,男,计科1班,13800138001\n"
                + "20260102,李四,男,计科1班,13800138002\n"
                + "20260103,王芳,女,计科2班,13800138003");
        StudentRepository.ImportResult result = repo.importBatch(parsed.validRows);
        assertEquals(2, result.added);
        assertEquals(1, result.skipped.size());
        assertEquals("20260101", result.skipped.get(0).detail);
        assertEquals(3, value(repo.observeList(StudentDao.STATUS_ALL, null, "")).size());
    }

    @Test
    public void autoAssign_groupsSameClassAndSkipsOccupiedBeds() {
        long maleDorm2 = db.dormDao().insert(dorm("1号楼", "102", Gender.MALE, 2));
        Student a = new Student();
        a.studentNo = "20260001";
        a.name = "甲";
        a.gender = Gender.MALE;
        a.className = "计科1班";
        repo.save(a);
        repo.assign(a.id, maleDorm, 1, "2026-09-01");

        Student b = new Student();
        b.studentNo = "20260002";
        b.name = "乙";
        b.gender = Gender.MALE;
        b.className = "计科1班";
        repo.save(b);

        Student c = new Student();
        c.studentNo = "20260003";
        c.name = "丙";
        c.gender = Gender.MALE;
        c.className = "计科2班";
        repo.save(c);

        Student d = new Student();
        d.studentNo = "20260004";
        d.name = "丁";
        d.gender = Gender.MALE;
        d.className = "计科2班";
        repo.save(d);

        AutoAssignPlanner.Plan preview = repo.previewAutoAssign();
        assertEquals(3, preview.assignedCount());
        assertEquals(0, preview.shortageCount());

        StudentRepository.AutoAssignResult applied = repo.applyAutoAssign("2026-12-21");
        assertEquals(3, applied.assigned);
        assertEquals(0, applied.shortageCount());

        // 乙应与甲同住 maleDorm 的 2 号床；丙、丁同住 maleDorm2
        assertEquals(Long.valueOf(maleDorm), repo.getStudent(b.id).dormId);
        assertEquals(Integer.valueOf(2), repo.getStudent(b.id).bedNo);
        assertEquals(Long.valueOf(maleDorm2), repo.getStudent(c.id).dormId);
        assertEquals(Long.valueOf(maleDorm2), repo.getStudent(d.id).dormId);
        assertEquals("2026-12-21", repo.getStudent(b.id).checkInDate);
    }

    @Test
    public void swapBeds_swapsAtomicallyAndChecksConstraints() {
        long maleDorm2 = db.dormDao().insert(dorm("1号楼", "102", Gender.MALE, 2));
        long boy1 = newStudent("20260001", "张三", Gender.MALE);
        long boy2 = newStudent("20260002", "李四", Gender.MALE);
        long boyUnassigned = newStudent("20260003", "王五", Gender.MALE);
        long girl = newStudent("20260004", "赵芳", Gender.FEMALE);

        repo.assign(boy1, maleDorm, 1, "2026-09-01");
        repo.assign(boy2, maleDorm2, 2, "2026-09-02");
        repo.assign(girl, femaleDorm, 1, "2026-09-03");

        assertEquals(StudentRepository.SwapResult.SAME_STUDENT, repo.swapBeds(boy1, boy1));
        assertEquals(StudentRepository.SwapResult.NOT_CHECKED_IN, repo.swapBeds(boy1, boyUnassigned));
        assertEquals(StudentRepository.SwapResult.GENDER_MISMATCH, repo.swapBeds(boy1, girl));
        assertEquals(1, repo.swapCandidates(Gender.MALE, boy1).size());

        assertEquals(StudentRepository.SwapResult.OK, repo.swapBeds(boy1, boy2));
        assertEquals(Long.valueOf(maleDorm2), repo.getStudent(boy1).dormId);
        assertEquals(Integer.valueOf(2), repo.getStudent(boy1).bedNo);
        assertEquals(Long.valueOf(maleDorm), repo.getStudent(boy2).dormId);
        assertEquals(Integer.valueOf(1), repo.getStudent(boy2).bedNo);
    }

    @Test
    public void batchCheckOutAndDelete() {
        long a = newStudent("20260001", "甲", Gender.MALE);
        long b = newStudent("20260002", "乙", Gender.MALE);
        long c = newStudent("20260003", "丙", Gender.MALE);
        repo.assign(a, maleDorm, 1);

        assertEquals(1, repo.checkOutBatch(Arrays.asList(a, b)));
        assertNull(repo.getStudent(a).dormId);
        assertEquals(0, repo.checkOutBatch(Arrays.asList(a, b)));

        assertEquals(2, repo.deleteBatch(Arrays.asList(a, b)));
        assertEquals(1, value(repo.observeList(StudentDao.STATUS_ALL, null, "")).size());
        assertEquals("丙", repo.getStudent(c).name);
    }

    @Test
    public void stayRecords_auditEveryMovement() {
        long a = newStudent("20260001", "甲", Gender.MALE);
        long b = newStudent("20260002", "乙", Gender.MALE);
        long maleDorm2 = db.dormDao().insert(dorm("1号楼", "102", Gender.MALE, 2));

        repo.assign(a, maleDorm, 1, "2026-09-01");
        repo.assign(b, maleDorm2, 1, "2026-09-01");
        repo.swapBeds(a, b);
        repo.checkOut(a);
        repo.delete(b);

        // 甲：入住 + 互换 + 退宿 = 3 条；乙：入住 + 互换 + 删除 = 3 条
        assertEquals(6, db.stayRecordDao().getAll().size());
        assertEquals(3, value(repo.observeStayRecords(a)).size());
        assertEquals(3, value(repo.observeStayRecords(b)).size());
    }

    @Test
    public void archiveAndMaintenanceRoom_rulesEnforced() {
        long a = newStudent("20260001", "甲", Gender.MALE);
        repo.assign(a, maleDorm, 1, "2026-09-01");

        // 归档自动退宿、从在校列表移入已归档列表、可恢复
        assertTrue(repo.archive(a, Student.STATUS_GRADUATED));
        Student archived = repo.getStudent(a);
        assertTrue(archived.isArchived());
        assertNull(archived.dormId);
        assertEquals(0, value(repo.observeList(StudentDao.STATUS_ALL, null, "")).size());
        assertEquals(1, value(repo.observeList(StudentDao.STATUS_ARCHIVED, null, "")).size());
        assertTrue(repo.restore(a));
        assertEquals(1, value(repo.observeList(StudentDao.STATUS_ALL, null, "")).size());

        // 维修中宿舍禁止分配床位
        Dorm d = db.dormDao().getById(maleDorm);
        d.status = Dorm.STATUS_MAINTENANCE;
        db.dormDao().update(d);
        assertEquals(BedAssignment.Result.DORM_UNAVAILABLE, repo.assign(a, maleDorm, 1));
        assertTrue(value(repo.observeAvailableDorms(Gender.MALE)).isEmpty());
    }

    @Test
    public void importBatch_overwriteUpdatesExistingWithoutLosingBed() {
        long a = newStudent("20260101", "旧姓名", Gender.MALE);
        repo.assign(a, maleDorm, 1, "2026-09-01");

        StudentImportParser.ParseResult parsed = StudentImportParser.parse(
                "20260101,新姓名,男,计科 2601,13800138099\n"
                + "20260102,新生乙,女,软件2602,13900139000");
        StudentRepository.ImportResult r = repo.importBatch(parsed.validRows, true);
        assertEquals(1, r.added);
        assertEquals(1, r.updated);
        assertTrue(r.skipped.isEmpty());

        Student updated = repo.getStudent(a);
        assertEquals("新姓名", updated.name);
        assertEquals("计科2601", updated.className);
        assertEquals("13800138099", updated.phone);
        assertEquals(Long.valueOf(maleDorm), updated.dormId);
        assertEquals(Integer.valueOf(1), updated.bedNo);
    }
}
