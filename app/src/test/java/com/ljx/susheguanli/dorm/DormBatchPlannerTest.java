package com.ljx.susheguanli.dorm;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;

import com.ljx.susheguanli.R;
import com.ljx.susheguanli.data.entity.Dorm;
import com.ljx.susheguanli.data.entity.Gender;

import org.junit.Test;

import java.util.List;

public class DormBatchPlannerTest {

    private static DormBatchPlanner.Form valid() {
        DormBatchPlanner.Form f = new DormBatchPlanner.Form();
        f.building = "1号楼";
        f.startFloor = "1";
        f.endFloor = "3";
        f.roomsPerFloor = "4";
        f.capacity = "6";
        f.gender = Gender.MALE;
        f.note = "新生楼";
        return f;
    }

    private static void assertError(DormBatchPlanner.Field field, int message, DormBatchPlanner.Error error) {
        assertNotNull(error);
        assertEquals(field, error.field);
        assertEquals(message, error.messageRes);
    }

    @Test
    public void validForm_buildsExpectedDorms() {
        DormBatchPlanner.Form f = valid();
        assertNull(DormBatchPlanner.validate(f));

        List<Dorm> dorms = DormBatchPlanner.build(f);
        assertEquals(12, dorms.size());

        Dorm first = dorms.get(0);
        assertEquals("1号楼", first.building);
        assertEquals("101", first.roomNo);
        assertEquals(1, first.floor);
        assertEquals(6, first.capacity);
        assertEquals(Gender.MALE, first.gender);
        assertEquals("新生楼", first.note);

        Dorm last = dorms.get(11);
        assertEquals("304", last.roomNo);
        assertEquals(3, last.floor);
    }

    @Test
    public void blankNote_becomesNull() {
        DormBatchPlanner.Form f = valid();
        f.note = "";
        List<Dorm> dorms = DormBatchPlanner.build(f);
        assertNull(dorms.get(0).note);
    }

    @Test
    public void buildingErrors() {
        DormBatchPlanner.Form f = valid();
        f.building = "";
        assertError(DormBatchPlanner.Field.BUILDING, R.string.err_building_empty, DormBatchPlanner.validate(f));

        f.building = "123456789012345678901";
        assertError(DormBatchPlanner.Field.BUILDING, R.string.err_building_too_long, DormBatchPlanner.validate(f));
    }

    @Test
    public void floorErrors() {
        DormBatchPlanner.Form f = valid();
        f.startFloor = "0";
        assertError(DormBatchPlanner.Field.START_FLOOR, R.string.err_floor_range, DormBatchPlanner.validate(f));

        f = valid();
        f.endFloor = "51";
        assertError(DormBatchPlanner.Field.END_FLOOR, R.string.err_floor_range, DormBatchPlanner.validate(f));

        f = valid();
        f.startFloor = "4";
        f.endFloor = "2";
        assertError(DormBatchPlanner.Field.END_FLOOR, R.string.err_batch_floor_order, DormBatchPlanner.validate(f));
    }

    @Test
    public void roomsAndTotalLimitErrors() {
        DormBatchPlanner.Form f = valid();
        f.roomsPerFloor = "0";
        assertError(DormBatchPlanner.Field.ROOMS_PER_FLOOR, R.string.err_batch_rooms_range, DormBatchPlanner.validate(f));

        f = valid();
        f.roomsPerFloor = "100";
        assertError(DormBatchPlanner.Field.ROOMS_PER_FLOOR, R.string.err_batch_rooms_range, DormBatchPlanner.validate(f));

        f = valid();
        f.startFloor = "1";
        f.endFloor = "20";
        f.roomsPerFloor = "30";
        assertError(DormBatchPlanner.Field.ROOMS_PER_FLOOR, R.string.err_batch_too_many, DormBatchPlanner.validate(f));
    }

    @Test
    public void capacityAndGenderErrors() {
        DormBatchPlanner.Form f = valid();
        f.capacity = "13";
        assertError(DormBatchPlanner.Field.CAPACITY, R.string.err_capacity_range, DormBatchPlanner.validate(f));

        f = valid();
        f.gender = null;
        assertError(DormBatchPlanner.Field.GENDER, R.string.err_gender_empty, DormBatchPlanner.validate(f));
    }

    @Test
    public void preview_returnsSummaryOrNull() {
        DormBatchPlanner.Preview p = DormBatchPlanner.preview("2", "12", "10", "4");
        assertNotNull(p);
        assertEquals(110, p.count);
        assertEquals(440, p.totalBeds);
        assertEquals("201", p.firstRoom);
        assertEquals("1210", p.lastRoom);

        assertNull(DormBatchPlanner.preview("5", "2", "6", "4"));
        assertNull(DormBatchPlanner.preview("1", "30", "20", "4"));
        assertNull(DormBatchPlanner.preview("", "5", "6", "4"));
    }
}
