package com.ljx.susheguanli.student;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

import com.ljx.susheguanli.R;
import com.ljx.susheguanli.data.entity.Gender;

import org.junit.Test;

public class StudentValidatorTest {

    private static StudentValidator.Form valid() {
        StudentValidator.Form f = new StudentValidator.Form();
        f.studentNo = "2023001";
        f.name = "张三";
        f.gender = Gender.MALE;
        return f;
    }

    private static void assertError(StudentValidator.Field field, int msg, StudentValidator.Error e) {
        assertEquals(field, e.field);
        assertEquals(msg, e.messageRes);
    }

    @Test
    public void validForm_passes_optionalFieldsMayBeEmpty() {
        assertNull(StudentValidator.validate(valid()));
        StudentValidator.Form f = valid();
        f.className = "计算机2301";
        f.phone = "13800000000";
        assertNull(StudentValidator.validate(f));
    }

    @Test
    public void studentNo() {
        StudentValidator.Form f = valid();
        f.studentNo = "";
        assertError(StudentValidator.Field.STUDENT_NO, R.string.err_student_no_empty, StudentValidator.validate(f));
        for (String bad : new String[]{"123", "2023 001", "学号2023", "123456789012345678901"}) {
            f.studentNo = bad;
            assertError(StudentValidator.Field.STUDENT_NO, R.string.err_student_no_format, StudentValidator.validate(f));
        }
        f.studentNo = "S2023a";
        assertNull(StudentValidator.validate(f));
    }

    @Test
    public void nameAndGender() {
        StudentValidator.Form f = valid();
        f.name = "";
        assertError(StudentValidator.Field.NAME, R.string.err_name_empty, StudentValidator.validate(f));
        f.name = "一二三四五六七八九十一二三四五六七八九十一";
        assertError(StudentValidator.Field.NAME, R.string.err_name_too_long, StudentValidator.validate(f));

        f = valid();
        f.gender = null;
        assertError(StudentValidator.Field.GENDER, R.string.err_student_gender_empty, StudentValidator.validate(f));
    }

    @Test
    public void phone() {
        StudentValidator.Form f = valid();
        for (String bad : new String[]{"1380000000", "23800000000", "138-0000-0000", "138000000001"}) {
            f.phone = bad;
            assertError(StudentValidator.Field.PHONE, R.string.err_phone_format, StudentValidator.validate(f));
        }
    }
}
