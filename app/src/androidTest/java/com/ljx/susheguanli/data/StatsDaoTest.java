package com.ljx.susheguanli.data;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import androidx.arch.core.executor.testing.InstantTaskExecutorRule;
import androidx.lifecycle.LiveData;
import androidx.room.Room;
import androidx.test.core.app.ApplicationProvider;
import androidx.test.ext.junit.runners.AndroidJUnit4;

import com.ljx.susheguanli.data.dao.StatsDao;
import com.ljx.susheguanli.data.entity.BedStats;
import com.ljx.susheguanli.data.entity.Dorm;
import com.ljx.susheguanli.data.entity.Gender;
import com.ljx.susheguanli.data.entity.GenderCount;
import com.ljx.susheguanli.data.entity.Student;

import org.junit.After;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

@RunWith(AndroidJUnit4.class)
public class StatsDaoTest {
    @Rule
    public InstantTaskExecutorRule instantTaskExecutorRule = new InstantTaskExecutorRule();

    private AppDatabase db;
    private StatsDao stats;

    @Before
    public void setUp() {
        db = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), AppDatabase.class)
                .allowMainThreadQueries().build();
        stats = db.statsDao();
    }

    @After
    public void tearDown() {
        db.close();
    }

    private long dorm(String building, String roomNo, String gender, int capacity) {
        Dorm d = new Dorm();
        d.building = building;
        d.roomNo = roomNo;
        d.floor = 1;
        d.capacity = capacity;
        d.gender = gender;
        return db.dormDao().insert(d);
    }

    private void student(String no, String gender, Long dormId, Integer bed) {
        Student s = new Student();
        s.studentNo = no;
        s.name = no;
        s.gender = gender;
        s.dormId = dormId;
        s.bedNo = bed;
        db.studentDao().insert(s);
    }

    private static <T> T value(LiveData<T> liveData) {
        AtomicReference<T> ref = new AtomicReference<>();
        liveData.observeForever(ref::set);
        return ref.get();
    }

    @Test
    public void emptyDatabase() {
        assertTrue(value(stats.byBuilding()).isEmpty());
        assertTrue(value(stats.byDormGender()).isEmpty());
        assertTrue(value(stats.unassignedByGender()).isEmpty());
        assertEquals(Integer.valueOf(0), value(stats.studentCount()));
    }

    @Test
    public void aggregatesByBuildingGenderAndUnassigned() {
        long a = dorm("1号楼", "101", Gender.MALE, 4);
        long b = dorm("1号楼", "102", Gender.FEMALE, 6);
        long c = dorm("2号楼", "201", Gender.MALE, 2);
        student("1", Gender.MALE, a, 1);
        student("2", Gender.MALE, a, 2);
        student("3", Gender.FEMALE, b, 1);
        student("4", Gender.MALE, c, 1);
        student("5", Gender.MALE, null, null);
        student("6", Gender.FEMALE, null, null);
        student("7", Gender.FEMALE, null, null);

        List<BedStats> buildings = value(stats.byBuilding());
        assertEquals(2, buildings.size());
        BedStats b1 = buildings.get(0);
        assertEquals("1号楼", b1.key);
        assertEquals(2, b1.dormCount);
        assertEquals(10, b1.beds);
        assertEquals(3, b1.occupied);
        BedStats b2 = buildings.get(1);
        assertEquals("2号楼", b2.key);
        assertEquals(2, b2.beds);
        assertEquals(1, b2.occupied);

        List<BedStats> genders = value(stats.byDormGender());
        assertEquals(2, genders.size());
        // ORDER BY gender："F" 在 "M" 前面
        assertEquals(Gender.FEMALE, genders.get(0).key);
        assertEquals(6, genders.get(0).beds);
        assertEquals(1, genders.get(0).occupied);
        assertEquals(Gender.MALE, genders.get(1).key);
        assertEquals(2, genders.get(1).dormCount);
        assertEquals(6, genders.get(1).beds);
        assertEquals(3, genders.get(1).occupied);

        List<GenderCount> waiting = value(stats.unassignedByGender());
        int male = 0;
        int female = 0;
        for (GenderCount g : waiting) {
            if (Gender.MALE.equals(g.gender)) {
                male = g.count;
            } else {
                female = g.count;
            }
        }
        assertEquals(1, male);
        assertEquals(2, female);
        assertEquals(Integer.valueOf(7), value(stats.studentCount()));
    }
}
