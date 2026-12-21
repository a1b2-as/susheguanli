package com.ljx.susheguanli.stats;

import com.ljx.susheguanli.data.entity.Gender;
import com.ljx.susheguanli.data.entity.RepairTicket;
import com.ljx.susheguanli.data.entity.StayRecord;
import com.ljx.susheguanli.data.entity.Student;
import com.ljx.susheguanli.data.entity.StudentWithDorm;

import java.text.SimpleDateFormat;
import java.time.LocalDate;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/**
 * 导出业务数据为 CSV（带 UTF-8 BOM，Excel 打开中文不乱码）。纯 Java，方便写单元测试。
 */
public final class CheckInCsvExporter {
    public static final String BOM = "\uFEFF";
    public static final String HEADER = "楼栋,房间,床位,学号,姓名,班级,入住日期";
    public static final String HEADER_ALL_STUDENTS = "学号,姓名,性别,学院,年级,班级,辅导员,手机号,状态,楼栋,房间,床位,入住日期";
    public static final String HEADER_RECORDS = "时间,学号,姓名,操作类型,原宿舍/床位,新宿舍/床位,操作人,备注";
    public static final String HEADER_REPAIRS = "创建时间,宿舍,类别,紧急程度,状态,问题描述,报修人,电话,处理人,处理备注";

    private CheckInCsvExporter() {
    }

    public static String defaultFileName() {
        return defaultFileName(LocalDate.now());
    }

    public static String defaultFileName(String prefix) {
        return prefix + "_" + LocalDate.now() + ".csv";
    }

    static String defaultFileName(LocalDate date) {
        return "入住名单_" + date.toString() + ".csv";
    }

    public static String format(List<StudentWithDorm> rows) {
        StringBuilder sb = new StringBuilder();
        sb.append(BOM).append(HEADER).append("\r\n");
        for (StudentWithDorm item : rows) {
            sb.append(escape(item.building)).append(',')
                    .append(escape(item.roomNo)).append(',')
                    .append(item.student.bedNo == null ? "" : item.student.bedNo).append(',')
                    .append(escape(item.student.studentNo)).append(',')
                    .append(escape(item.student.name)).append(',')
                    .append(escape(item.student.className)).append(',')
                    .append(escape(item.student.checkInDate))
                    .append("\r\n");
        }
        return sb.toString();
    }

    public static String formatAllStudents(List<StudentWithDorm> rows) {
        StringBuilder sb = new StringBuilder();
        sb.append(BOM).append(HEADER_ALL_STUDENTS).append("\r\n");
        for (StudentWithDorm item : rows) {
            Student s = item.student;
            sb.append(escape(s.studentNo)).append(',')
                    .append(escape(s.name)).append(',')
                    .append(escape(Gender.label(s.gender))).append(',')
                    .append(escape(s.college)).append(',')
                    .append(escape(s.grade)).append(',')
                    .append(escape(s.className)).append(',')
                    .append(escape(s.counselor)).append(',')
                    .append(escape(s.phone)).append(',')
                    .append(escape(Student.statusLabel(s.status))).append(',')
                    .append(escape(item.building)).append(',')
                    .append(escape(item.roomNo)).append(',')
                    .append(s.bedNo == null ? "" : s.bedNo).append(',')
                    .append(escape(s.checkInDate))
                    .append("\r\n");
        }
        return sb.toString();
    }

    public static String formatRecords(List<StayRecord> rows) {
        SimpleDateFormat fmt = new SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US);
        StringBuilder sb = new StringBuilder();
        sb.append(BOM).append(HEADER_RECORDS).append("\r\n");
        for (StayRecord r : rows) {
            sb.append(escape(fmt.format(new Date(r.timestamp)))).append(',')
                    .append(escape(r.studentNo)).append(',')
                    .append(escape(r.studentName)).append(',')
                    .append(escape(StayRecord.actionLabel(r.action))).append(',')
                    .append(escape(r.fromDorm == null ? "" : StayRecord.formatBed(r.fromDorm, r.fromBedNo))).append(',')
                    .append(escape(r.toDorm == null ? "" : StayRecord.formatBed(r.toDorm, r.toBedNo))).append(',')
                    .append(escape(r.operator)).append(',')
                    .append(escape(r.note))
                    .append("\r\n");
        }
        return sb.toString();
    }

    public static String formatRepairs(List<RepairTicket> rows) {
        SimpleDateFormat fmt = new SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US);
        StringBuilder sb = new StringBuilder();
        sb.append(BOM).append(HEADER_REPAIRS).append("\r\n");
        for (RepairTicket t : rows) {
            sb.append(escape(fmt.format(new Date(t.createdAt)))).append(',')
                    .append(escape(t.dormName)).append(',')
                    .append(escape(t.category)).append(',')
                    .append(escape(RepairTicket.priorityLabel(t.priority))).append(',')
                    .append(escape(RepairTicket.statusLabel(t.status))).append(',')
                    .append(escape(t.description)).append(',')
                    .append(escape(t.reporter)).append(',')
                    .append(escape(t.phone)).append(',')
                    .append(escape(t.handler)).append(',')
                    .append(escape(t.handleNote))
                    .append("\r\n");
        }
        return sb.toString();
    }

    static String escape(String value) {
        if (value == null || value.isEmpty()) {
            return "";
        }
        if (value.indexOf(',') >= 0 || value.indexOf('"') >= 0
                || value.indexOf('\n') >= 0 || value.indexOf('\r') >= 0) {
            return "\"" + value.replace("\"", "\"\"") + "\"";
        }
        return value;
    }
}
