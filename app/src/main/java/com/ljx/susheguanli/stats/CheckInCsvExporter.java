package com.ljx.susheguanli.stats;

import com.ljx.susheguanli.data.entity.StudentWithDorm;

import java.time.LocalDate;
import java.util.List;

/**
 * 导出入住名单为 CSV（带 UTF-8 BOM，Excel 打开中文不乱码）。纯 Java，方便写单元测试。
 */
public final class CheckInCsvExporter {
    public static final String BOM = "\uFEFF";
    public static final String HEADER = "楼栋,房间,床位,学号,姓名,班级,入住日期";

    private CheckInCsvExporter() {
    }

    public static String defaultFileName() {
        return defaultFileName(LocalDate.now());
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
