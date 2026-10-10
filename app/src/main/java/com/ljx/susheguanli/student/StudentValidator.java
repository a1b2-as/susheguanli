package com.ljx.susheguanli.student;

import com.ljx.susheguanli.R;

/**
 * 学生表单的校验规则。纯 Java，方便写单元测试。
 */
public final class StudentValidator {

    public enum Field { STUDENT_NO, NAME, GENDER, CLASS_NAME, PHONE }

    public static final class Error {
        public final Field field;
        public final int messageRes;

        Error(Field field, int messageRes) {
            this.field = field;
            this.messageRes = messageRes;
        }
    }

    public static final class Form {
        public String studentNo = "";
        public String name = "";
        public String gender;
        public String className = "";
        public String phone = "";
    }

    private StudentValidator() {
    }

    /** @return 第一个错误，全部通过返回 null */
    public static Error validate(Form form) {
        if (form.studentNo.isEmpty()) {
            return new Error(Field.STUDENT_NO, R.string.err_student_no_empty);
        }
        if (!form.studentNo.matches("[A-Za-z0-9]{4,20}")) {
            return new Error(Field.STUDENT_NO, R.string.err_student_no_format);
        }
        if (form.name.isEmpty()) {
            return new Error(Field.NAME, R.string.err_name_empty);
        }
        if (form.name.length() > 20) {
            return new Error(Field.NAME, R.string.err_name_too_long);
        }
        if (form.gender == null) {
            return new Error(Field.GENDER, R.string.err_student_gender_empty);
        }
        if (form.className.length() > 30) {
            return new Error(Field.CLASS_NAME, R.string.err_class_too_long);
        }
        if (!form.phone.isEmpty() && !form.phone.matches("1\\d{10}")) {
            return new Error(Field.PHONE, R.string.err_phone_format);
        }
        return null;
    }
}
