package com.ljx.susheguanli.data;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertThrows;

import android.content.Context;
import android.database.sqlite.SQLiteConstraintException;

import androidx.arch.core.executor.testing.InstantTaskExecutorRule;
import androidx.lifecycle.LiveData;
import androidx.room.Room;
import androidx.test.core.app.ApplicationProvider;
import androidx.test.ext.junit.runners.AndroidJUnit4;

import com.ljx.susheguanli.auth.AuthRepository;
import com.ljx.susheguanli.data.dao.DormDao;
import com.ljx.susheguanli.data.dao.StudentDao;
import com.ljx.susheguanli.data.entity.Dorm;
import com.ljx.susheguanli.data.entity.DormWithOccupancy;
import com.ljx.susheguanli.data.entity.Gender;
import com.ljx.susheguanli.data.entity.Student;

import org.junit.After;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

import java.util.Arrays;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

/**
 * 在内存数据库上验证表结构里的约束：唯一索引、外键、入住人数统计、账号登录。
 */
@RunWith(AndroidJUnit4.class)
public class DatabaseTest {
    @Rule
    public InstantTaskExecutorRule instantTaskExecutorRule = new InstantTaskExecutorRule();

    private AppDatabase db;
    private DormDao dormDao;
    private StudentDao studentDao;

    @Before
    public void setUp() {
        Context context = ApplicationProvider.getApplicationContext();
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase.class).allowMainThreadQueries().build();
        dormDao = db.dormDao();
        studentDao = db.studentDao();
    }

    @After
    public void tearDown() {
        db.close();
    }

    private static Dorm dorm(String building, String roomNo, int capacity) {
        Dorm d = new Dorm();
        d.building = building;
        d.roomNo = roomNo;
        d.floor = Integer.parseInt(roomNo.substring(0, 1));
        d.capacity = capacity;
        d.gender = Gender.MALE;
        return d;
    }

    private static Student student(String no, Long dormId, Integer bed) {
        Student s = new Student();
        s.studentNo = no;
        s.name = "学生" + no;
        s.dormId = dormId;
        s.bedNo = bed;
        return s;
    }

    private static <T> T value(LiveData<T> liveData) {
        AtomicReference<T> ref = new AtomicReference<>();
        liveData.observeForever(ref::set);
        return ref.get();
    }

    @Test
    public void sameRoomInSameBuilding_isRejected_butOtherBuildingIsFine() {
        dormDao.insert(dorm("1号楼", "101", 4));
        assertThrows(SQLiteConstraintException.class, () -> dormDao.insert(dorm("1号楼", "101", 6)));
        dormDao.insert(dorm("2号楼", "101", 4));
    }

    @Test
    public void bedCanOnlyHoldOneStudent() {
        long dormId = dormDao.insert(dorm("1号楼", "101", 4));
        studentDao.insert(student("2023001", dormId, 1));
        assertThrows(SQLiteConstraintException.class, () -> studentDao.insert(student("2023002", dormId, 1)));
        studentDao.insert(student("2023002", dormId, 2));
        assertEquals(Arrays.asList(1, 2), studentDao.occupiedBeds(dormId));
    }

    @Test
    public void studentNoIsUnique_andUnassignedStudentsAreAllowed() {
        studentDao.insert(student("2023001", null, null));
        studentDao.insert(student("2023002", null, null));
        assertThrows(SQLiteConstraintException.class, () -> studentDao.insert(student("2023001", null, null)));
    }

    @Test
    public void studentCannotPointToMissingDorm() {
        assertThrows(SQLiteConstraintException.class, () -> studentDao.insert(student("2023001", 999L, 1)));
    }

    @Test
    public void dormWithResidents_cannotBeDeleted() {
        long dormId = dormDao.insert(dorm("1号楼", "101", 4));
        long studentId = studentDao.insert(student("2023001", dormId, 1));
        Dorm d = dormDao.getById(dormId);
        assertThrows(SQLiteConstraintException.class, () -> dormDao.delete(d));

        Student s = studentDao.getById(studentId);
        s.dormId = null;
        s.bedNo = null;
        studentDao.update(s);
        assertEquals(1, dormDao.delete(d));
    }

    @Test
    public void listShowsOccupancy_andFiltersByBuildingAndKeyword() {
        long a = dormDao.insert(dorm("1号楼", "101", 4));
        dormDao.insert(dorm("1号楼", "202", 4));
        dormDao.insert(dorm("2号楼", "101", 6));
        studentDao.insert(student("2023001", a, 1));
        studentDao.insert(student("2023002", a, 3));

        List<DormWithOccupancy> all = value(dormDao.observeAll(null, null, false, ""));
        assertEquals(3, all.size());
        DormWithOccupancy first = all.get(0);
        assertEquals("101", first.dorm.roomNo);
        assertEquals(2, first.occupied);
        assertEquals(2, first.vacancies());

        assertEquals(2, value(dormDao.observeAll("1号楼", null, false, "")).size());
        assertEquals(2, value(dormDao.observeAll(null, null, false, "101")).size());
        assertEquals(1, value(dormDao.observeAll("2号楼", null, false, "101")).size());
        assertEquals(Arrays.asList("1号楼", "2号楼"), value(dormDao.observeBuildings()));

        // 验证男女寝和“仅看空床”筛选
        Dorm female = dorm("2号楼", "201", 1);
        female.gender = Gender.FEMALE;
        long femaleId = dormDao.insert(female);
        studentDao.insert(student("2023101", femaleId, 1));

        assertEquals(3, value(dormDao.observeAll(null, Gender.MALE, false, "")).size());
        assertEquals(1, value(dormDao.observeAll(null, Gender.FEMALE, false, "")).size());
        assertEquals(0, value(dormDao.observeAll(null, Gender.FEMALE, true, "")).size());
        assertEquals(3, value(dormDao.observeAll(null, null, true, "")).size());
    }

    @Test
    public void register_thenLogin() {
        AuthRepository repo = new AuthRepository(db.userDao());
        assertEquals(true, repo.register("admin", "secret123"));
        assertEquals(false, repo.register("admin", "another1"));
        assertNotNull(repo.login("admin", "secret123"));
        assertNull(repo.login("admin", "wrong-pass"));
        assertNull(repo.login("nobody", "secret123"));
        assertEquals(1, db.userDao().count());
    }
}
