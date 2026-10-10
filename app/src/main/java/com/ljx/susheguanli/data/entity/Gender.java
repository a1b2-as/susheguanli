package com.ljx.susheguanli.data.entity;

/**
 * 性别取值。数据库里存 "M" / "F"，界面上显示中文。
 */
public final class Gender {
    public static final String MALE = "M";
    public static final String FEMALE = "F";

    private Gender() {
    }

    public static String label(String gender) {
        return FEMALE.equals(gender) ? "女" : "男";
    }

    public static boolean isValid(String gender) {
        return MALE.equals(gender) || FEMALE.equals(gender);
    }
}
