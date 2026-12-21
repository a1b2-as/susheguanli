package com.ljx.susheguanli.dorm;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertNull;

import androidx.room.Room;
import androidx.test.core.app.ApplicationProvider;
import androidx.test.ext.junit.runners.AndroidJUnit4;

import com.ljx.susheguanli.data.AppDatabase;
import com.ljx.susheguanli.data.entity.Dorm;
import com.ljx.susheguanli.data.entity.Gender;
import com.ljx.susheguanli.data.entity.Student;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;

@RunWith(AndroidJUnit4.class)
public class DormRepositoryTest {
    private AppDatabase db;
    private DormRepository repo;

    @Before
    public void setUp() {
        db = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), AppDatabase.class)
                .allowMainThreadQueries().build();
        repo = new DormRepository(db);
    }

    @After
    public void tearDown() {
        db.close();
    }

    private static Dorm dorm(String building, String roomNo) {
        Dorm d = new Dorm();
        d.building = building;
        d.roomNo = roomNo;
        d.floor = 1;
        d.capacity = 4;
        d.gender = Gender.MALE;
        return d;
    }

    private long addStudent(long dormId, int bed) {
        Student s = new Student();
        s.studentNo = "S" + dormId + "-" + bed;
        s.name = "学生";
        s.dormId = dormId;
        s.bedNo = bed;
        return db.studentDao().insert(s);
    }

    @Test
    public void save_insertsThenUpdates_andReportsDuplicateRoom() {
        Dorm a = dorm("1号楼", "101");
        assertEquals(DormRepository.SaveResult.OK, repo.save(a));
        assertNotEquals(0, a.id);

        a.capacity = 6;
        assertEquals(DormRepository.SaveResult.OK, repo.save(a));
        assertEquals(6, repo.getDorm(a.id).capacity);

        assertEquals(DormRepository.SaveResult.DUPLICATE_ROOM, repo.save(dorm("1号楼", "101")));

        // 改成和别的宿舍重名也要被拦住
        Dorm b = dorm("1号楼", "102");
        repo.save(b);
        b.roomNo = "101";
        assertEquals(DormRepository.SaveResult.DUPLICATE_ROOM, repo.save(b));
        assertEquals("102", repo.getDorm(b.id).roomNo);
    }

    @Test
    public void delete_refusesWhileOccupied() {
        Dorm a = dorm("1号楼", "101");
        repo.save(a);
        long studentId = addStudent(a.id, 2);
        assertEquals(DormRepository.DeleteResult.NOT_EMPTY, repo.delete(a.id));
        assertEquals(a.capacity, repo.getDorm(a.id).capacity);

        db.studentDao().delete(db.studentDao().getById(studentId));
        assertEquals(DormRepository.DeleteResult.OK, repo.delete(a.id));
        assertNull(repo.getDorm(a.id));
    }

    @Test
    public void currentState_reportsOccupancyAndHighestBed() {
        Dorm a = dorm("1号楼", "101");
        repo.save(a);
        DormValidator.Current empty = repo.currentState(a);
        assertEquals(0, empty.occupied);
        assertEquals(0, empty.maxOccupiedBed);

        addStudent(a.id, 1);
        addStudent(a.id, 3);
        DormValidator.Current c = repo.currentState(a);
        assertEquals(2, c.occupied);
        assertEquals(3, c.maxOccupiedBed);
        assertEquals(Gender.MALE, c.gender);
    }

    @Test
    public void addBatch_insertsNewAndSkipsDuplicates() {
        repo.save(dorm("1号楼", "101"));

        DormBatchPlanner.Form f = new DormBatchPlanner.Form();
        f.building = "1号楼";
        f.startFloor = "1";
        f.endFloor = "1";
        f.roomsPerFloor = "3";
        f.capacity = "4";
        f.gender = Gender.MALE;

        DormRepository.BatchResult result = repo.addBatch(DormBatchPlanner.build(f));
        assertEquals(2, result.added);
        assertEquals(1, result.skipped);
    }
}
