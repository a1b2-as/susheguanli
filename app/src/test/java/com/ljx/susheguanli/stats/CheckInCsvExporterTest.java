package com.ljx.susheguanli.stats;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import com.ljx.susheguanli.data.entity.Student;
import com.ljx.susheguanli.data.entity.StudentWithDorm;

import org.junit.Test;

import java.time.LocalDate;
import java.util.Arrays;
import java.util.Collections;

public class CheckInCsvExporterTest {

    private static StudentWithDorm row(String building, String roomNo, Integer bedNo,
                                       String studentNo, String name, String className, String date) {
        StudentWithDorm item = new StudentWithDorm();
        item.building = building;
        item.roomNo = roomNo;
        Student s = new Student();
        s.studentNo = studentNo;
        s.name = name;
        s.className = className;
        s.bedNo = bedNo;
        s.checkInDate = date;
        item.student = s;
        return item;
    }

    @Test
    public void format_includesBomHeaderAndRows() {
        String csv = CheckInCsvExporter.format(Arrays.asList(
                row("1号楼", "101", 1, "20260001", "张三", "计科1班", "2026-09-01"),
                row("2号楼", "202", 3, "20260002", "李\"四", "计科,2班", null)
        ));

        assertTrue(csv.startsWith(CheckInCsvExporter.BOM));
        String expected = "\uFEFF楼栋,房间,床位,学号,姓名,班级,入住日期\r\n"
                + "1号楼,101,1,20260001,张三,计科1班,2026-09-01\r\n"
                + "2号楼,202,3,20260002,\"李\"\"四\",\"计科,2班\",\r\n";
        assertEquals(expected, csv);
    }

    @Test
    public void format_emptyListStillHasHeader() {
        String csv = CheckInCsvExporter.format(Collections.emptyList());
        assertEquals("\uFEFF楼栋,房间,床位,学号,姓名,班级,入住日期\r\n", csv);
    }

    @Test
    public void defaultFileName_usesDate() {
        assertEquals("入住名单_2026-12-21.csv",
                CheckInCsvExporter.defaultFileName(LocalDate.of(2026, 12, 21)));
    }
}
