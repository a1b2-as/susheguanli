package com.ljx.susheguanli.student;

import com.ljx.susheguanli.R;
import com.ljx.susheguanli.data.entity.Gender;
import com.ljx.susheguanli.data.entity.Student;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * 解析并校验批量导入学生的 CSV / 多行文本。纯 Java，方便写单元测试。
 * 每行格式：学号,姓名,性别,班级,手机号（班级、手机号可选，支持中英文逗号及双引号字段）。
 */
public final class StudentImportParser {

    /** 答辩演示用的示例数据 */
    public static final String SAMPLE_TEXT =
            "20260101,张三,男,计科2601,13800138001\n"
            + "20260102,李四,男,计科2601,13800138002\n"
            + "20260103,王五,男,计科2602,13800138003\n"
            + "20260104,赵敏,女,计科2601,13800138004\n"
            + "20260105,孙悦,女,计科2601,13800138005\n"
            + "20260106,周琳,女,计科2602,13800138006";

    public static final class Row {
        public final int lineNumber;
        public final Student student;

        Row(int lineNumber, Student student) {
            this.lineNumber = lineNumber;
            this.student = student;
        }
    }

    public static final class Issue {
        public final int lineNumber;
        public final String detail;
        public final int messageRes;

        Issue(int lineNumber, String detail, int messageRes) {
            this.lineNumber = lineNumber;
            this.detail = detail;
            this.messageRes = messageRes;
        }
    }

    public static final class ParseResult {
        public final List<Row> validRows;
        public final List<Issue> skipped;
        public final List<Issue> errors;

        ParseResult(List<Row> validRows, List<Issue> skipped, List<Issue> errors) {
            this.validRows = validRows;
            this.skipped = skipped;
            this.errors = errors;
        }
    }

    private StudentImportParser() {
    }

    public static ParseResult parse(String input) {
        List<Row> valid = new ArrayList<>();
        List<Issue> skipped = new ArrayList<>();
        List<Issue> errors = new ArrayList<>();
        if (input == null || input.trim().isEmpty()) {
            return new ParseResult(valid, skipped, errors);
        }

        String text = input;
        if (text.startsWith("\uFEFF")) {
            text = text.substring(1);
        }
        String[] lines = text.split("\\r\\n|\\n|\\r", -1);
        Set<String> seenStudentNos = new HashSet<>();
        boolean checkedHeader = false;

        for (int i = 0; i < lines.length; i++) {
            int lineNumber = i + 1;
            String raw = lines[i].trim();
            if (raw.isEmpty()) {
                continue;
            }
            List<String> cols = splitLine(raw);
            if (!checkedHeader) {
                checkedHeader = true;
                if (isHeader(cols)) {
                    continue;
                }
            }
            if (cols.size() < 3) {
                errors.add(new Issue(lineNumber, raw, R.string.err_import_columns));
                continue;
            }

            String studentNo = col(cols, 0);
            String name = col(cols, 1);
            String genderText = col(cols, 2);
            String className = normalizeClass(col(cols, 3));
            String phone = col(cols, 4);

            String gender = parseGender(genderText);
            if (gender == null) {
                errors.add(new Issue(lineNumber, raw, R.string.err_import_gender));
                continue;
            }

            StudentValidator.Form form = new StudentValidator.Form();
            form.studentNo = studentNo;
            form.name = name;
            form.gender = gender;
            form.className = className;
            form.phone = phone;
            StudentValidator.Error err = StudentValidator.validate(form);
            if (err != null) {
                errors.add(new Issue(lineNumber, raw, err.messageRes));
                continue;
            }

            if (!seenStudentNos.add(studentNo)) {
                skipped.add(new Issue(lineNumber, studentNo, R.string.msg_import_dup_in_batch));
                continue;
            }

            Student student = new Student();
            student.studentNo = studentNo;
            student.name = name;
            student.gender = gender;
            student.className = className.isEmpty() ? null : className;
            student.phone = phone.isEmpty() ? null : phone;
            valid.add(new Row(lineNumber, student));
        }

        return new ParseResult(valid, skipped, errors);
    }

    private static boolean isHeader(List<String> cols) {
        if (cols.isEmpty()) {
            return false;
        }
        String first = cols.get(0).trim().toLowerCase(Locale.US);
        return first.equals("学号") || first.equals("studentno") || first.equals("student_no");
    }

    private static String parseGender(String raw) {
        String s = raw.trim().toLowerCase(Locale.US);
        if (s.equals("男") || s.equals("m") || s.equals("male")) {
            return Gender.MALE;
        }
        if (s.equals("女") || s.equals("f") || s.equals("female")) {
            return Gender.FEMALE;
        }
        return null;
    }

    private static String col(List<String> cols, int index) {
        return index < cols.size() ? cols.get(index).trim() : "";
    }

    /** 统一去除班级名称中的多余空格，避免“计科 2601”和“计科2601”被识别为不同班级 */
    public static String normalizeClass(String raw) {
        if (raw == null) {
            return "";
        }
        return raw.replaceAll("\\s+", "");
    }

    /** 拆分单行 CSV，兼容英文逗号、中文逗号以及双引号包裹的字段 */
    static List<String> splitLine(String line) {
        List<String> result = new ArrayList<>();
        StringBuilder current = new StringBuilder();
        boolean inQuotes = false;
        for (int i = 0; i < line.length(); i++) {
            char c = line.charAt(i);
            if (inQuotes) {
                if (c == '"') {
                    if (i + 1 < line.length() && line.charAt(i + 1) == '"') {
                        current.append('"');
                        i++;
                    } else {
                        inQuotes = false;
                    }
                } else {
                    current.append(c);
                }
            } else if (c == '"' && current.length() == 0) {
                inQuotes = true;
            } else if (c == ',' || c == '，') {
                result.add(current.toString().trim());
                current.setLength(0);
            } else {
                current.append(c);
            }
        }
        result.add(current.toString().trim());
        return result;
    }
}
