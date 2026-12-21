package com.ljx.susheguanli.student;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import com.ljx.susheguanli.R;
import com.ljx.susheguanli.data.entity.Gender;
import com.ljx.susheguanli.data.entity.Student;

import org.junit.Test;

public class StudentImportParserTest {

    @Test
    public void sampleText_allValid() {
        StudentImportParser.ParseResult r = StudentImportParser.parse(StudentImportParser.SAMPLE_TEXT);
        assertEquals(6, r.validRows.size());
        assertTrue(r.skipped.isEmpty());
        assertTrue(r.errors.isEmpty());
    }

    @Test
    public void parsesHeaderBomChineseCommaAndOptionalFields() {
        String text = "\uFEFF学号,姓名,性别,班级,手机号\r\n"
                + "\n"
                + "20260001,张三,男,计科1班,13800138001\r\n"
                + "20260002，李梅，女，，\n"
                + "20260003,王强,M,\"计科,2班\",\n"
                + "20260004,赵芳,female\n";

        StudentImportParser.ParseResult r = StudentImportParser.parse(text);
        assertTrue(r.errors.isEmpty());
        assertTrue(r.skipped.isEmpty());
        assertEquals(4, r.validRows.size());

        Student s1 = r.validRows.get(0).student;
        assertEquals(3, r.validRows.get(0).lineNumber);
        assertEquals("20260001", s1.studentNo);
        assertEquals("张三", s1.name);
        assertEquals(Gender.MALE, s1.gender);
        assertEquals("计科1班", s1.className);
        assertEquals("13800138001", s1.phone);

        Student s2 = r.validRows.get(1).student;
        assertEquals(Gender.FEMALE, s2.gender);
        assertNull(s2.className);
        assertNull(s2.phone);

        Student s3 = r.validRows.get(2).student;
        assertEquals("计科,2班", s3.className);
        assertNull(s3.phone);

        Student s4 = r.validRows.get(3).student;
        assertEquals(Gender.FEMALE, s4.gender);
    }

    @Test
    public void detectsDuplicatesInBatch() {
        String text = "20260001,张三,男\n"
                + "20260001,李四,男\n";

        StudentImportParser.ParseResult r = StudentImportParser.parse(text);
        assertEquals(1, r.validRows.size());
        assertEquals(1, r.skipped.size());
        assertEquals(2, r.skipped.get(0).lineNumber);
        assertEquals("20260001", r.skipped.get(0).detail);
        assertEquals(R.string.msg_import_dup_in_batch, r.skipped.get(0).messageRes);
        assertTrue(r.errors.isEmpty());
    }

    @Test
    public void reportsColumnGenderAndValidatorErrors() {
        String text = "20260001,缺性别\n"
                + "20260002,张三,未知\n"
                + "12,学号太短,男\n"
                + "20260003,手机错误,男,计科1班,12345\n"
                + "20260004,正常,女,计科1班,13900139000\n";

        StudentImportParser.ParseResult r = StudentImportParser.parse(text);
        assertEquals(1, r.validRows.size());
        assertEquals(4, r.errors.size());
        assertEquals(1, r.errors.get(0).lineNumber);
        assertEquals(R.string.err_import_columns, r.errors.get(0).messageRes);
        assertEquals(2, r.errors.get(1).lineNumber);
        assertEquals(R.string.err_import_gender, r.errors.get(1).messageRes);
        assertEquals(3, r.errors.get(2).lineNumber);
        assertEquals(R.string.err_student_no_format, r.errors.get(2).messageRes);
        assertEquals(4, r.errors.get(3).lineNumber);
        assertEquals(R.string.err_phone_format, r.errors.get(3).messageRes);
    }

    @Test
    public void emptyOrBlankInput_returnsEmptyResult() {
        StudentImportParser.ParseResult r = StudentImportParser.parse("  \n\r\n ");
        assertTrue(r.validRows.isEmpty());
        assertTrue(r.skipped.isEmpty());
        assertTrue(r.errors.isEmpty());
    }

    @Test
    public void normalizesWhitespaceInsideClassName() {
        StudentImportParser.ParseResult r = StudentImportParser.parse("20260001,张三,男,计科 2601 班,13800138001");
        assertEquals(1, r.validRows.size());
        assertEquals("计科2601班", r.validRows.get(0).student.className);
    }
}
