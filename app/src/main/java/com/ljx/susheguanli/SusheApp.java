package com.ljx.susheguanli;

import android.app.Application;

import com.ljx.susheguanli.common.AppExecutors;
import com.ljx.susheguanli.common.ThemePreferences;

public class SusheApp extends Application {
    /** 2.0 之前版本用的数据库，表结构和现在不兼容，数据不再使用 */
    private static final String LEGACY_DB = "dormitory.db";

    @Override
    public void onCreate() {
        super.onCreate();
        ThemePreferences.apply(this);
        AppExecutors.io().execute(() -> deleteDatabase(LEGACY_DB));
    }
}
