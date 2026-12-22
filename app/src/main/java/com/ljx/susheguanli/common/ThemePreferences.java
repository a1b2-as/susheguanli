package com.ljx.susheguanli.common;

import android.content.Context;

import androidx.appcompat.app.AppCompatDelegate;

/**
 * 主题外观偏好：跟随系统 / 浅色 / 深色。
 */
public final class ThemePreferences {
    private static final String PREFS = "theme_prefs";
    private static final String KEY_MODE = "night_mode";

    public static final int MODE_SYSTEM = AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM;
    public static final int MODE_LIGHT = AppCompatDelegate.MODE_NIGHT_NO;
    public static final int MODE_DARK = AppCompatDelegate.MODE_NIGHT_YES;

    private ThemePreferences() {
    }

    public static int getMode(Context context) {
        return context.getApplicationContext()
                .getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .getInt(KEY_MODE, MODE_SYSTEM);
    }

    public static void setMode(Context context, int mode) {
        context.getApplicationContext()
                .getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .edit()
                .putInt(KEY_MODE, mode)
                .apply();
        AppCompatDelegate.setDefaultNightMode(mode);
    }

    public static void apply(Context context) {
        AppCompatDelegate.setDefaultNightMode(getMode(context));
    }
}
