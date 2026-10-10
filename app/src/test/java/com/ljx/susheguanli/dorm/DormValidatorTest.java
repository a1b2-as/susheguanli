package com.ljx.susheguanli.dorm;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

import com.ljx.susheguanli.R;
import com.ljx.susheguanli.data.entity.Gender;

import org.junit.Test;

public class DormValidatorTest {

    private static DormValidator.Form valid() {
        DormValidator.Form f = new DormValidator.Form();
        f.building = "1号楼";
        f.roomNo = "305";
        f.floor = "";
        f.capacity = "4";
        f.gender = Gender.MALE;
        return f;
    }

    private static void assertError(DormValidator.Field field, int message, DormValidator.Error error) {
        assertEquals(field, error.field);
        assertEquals(message, error.messageRes);
    }

    @Test
    public void validForm_passes() {
        assertNull(DormValidator.validate(valid(), null));
    }

    @Test
    public void requiredFields() {
        DormValidator.Form f = valid();
        f.building = "";
        assertError(DormValidator.Field.BUILDING, R.string.err_building_empty, DormValidator.validate(f, null));

        f = valid();
        f.roomNo = "";
        assertError(DormValidator.Field.ROOM_NO, R.string.err_room_empty, DormValidator.validate(f, null));

        f = valid();
        f.gender = null;
        assertError(DormValidator.Field.GENDER, R.string.err_gender_empty, DormValidator.validate(f, null));
    }

    @Test
    public void roomNoFormat() {
        DormValidator.Form f = valid();
        f.roomNo = "3 05";
        assertError(DormValidator.Field.ROOM_NO, R.string.err_room_format, DormValidator.validate(f, null));
        f.roomNo = "A-305";
        f.floor = "3";
        assertNull(DormValidator.validate(f, null));
    }

    @Test
    public void floorIsDerivedFromRoomNoWhenBlank() {
        assertEquals(Integer.valueOf(3), DormValidator.resolveFloor("", "305"));
        assertEquals(Integer.valueOf(12), DormValidator.resolveFloor("", "1203"));
        assertEquals(Integer.valueOf(5), DormValidator.resolveFloor("5", "305"));
        assertNull(DormValidator.resolveFloor("", "A305"));
        assertNull(DormValidator.resolveFloor("", "12"));
        assertNull(DormValidator.resolveFloor("", "005"));
        assertNull(DormValidator.resolveFloor("0", "305"));
        assertNull(DormValidator.resolveFloor("51", "305"));
    }

    @Test
    public void floorErrors() {
        DormValidator.Form f = valid();
        f.roomNo = "A1";
        assertError(DormValidator.Field.FLOOR, R.string.err_floor_empty, DormValidator.validate(f, null));
        f.floor = "99";
        assertError(DormValidator.Field.FLOOR, R.string.err_floor_range, DormValidator.validate(f, null));
    }

    @Test
    public void capacityRange() {
        DormValidator.Form f = valid();
        for (String bad : new String[]{"", "0", "13", "abc", "-1"}) {
            f.capacity = bad;
            assertError(DormValidator.Field.CAPACITY, R.string.err_capacity_range, DormValidator.validate(f, null));
        }
        f.capacity = "12";
        assertNull(DormValidator.validate(f, null));
    }

    @Test
    public void editing_cannotDropOccupiedBeds() {
        DormValidator.Current current = new DormValidator.Current();
        current.occupied = 2;
        current.maxOccupiedBed = 4;
        current.gender = Gender.MALE;

        DormValidator.Form f = valid();
        f.capacity = "3";
        assertError(DormValidator.Field.CAPACITY, R.string.err_capacity_below_occupied, DormValidator.validate(f, current));
        f.capacity = "4";
        assertNull(DormValidator.validate(f, current));
    }

    @Test
    public void editing_genderLockedOnlyWhileOccupied() {
        DormValidator.Current current = new DormValidator.Current();
        current.gender = Gender.MALE;
        DormValidator.Form f = valid();
        f.gender = Gender.FEMALE;
        assertNull(DormValidator.validate(f, current));

        current.occupied = 1;
        current.maxOccupiedBed = 1;
        assertError(DormValidator.Field.GENDER, R.string.err_gender_locked, DormValidator.validate(f, current));
    }
}
