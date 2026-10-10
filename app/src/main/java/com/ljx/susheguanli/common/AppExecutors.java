package com.ljx.susheguanli.common;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * 数据库读写和密码哈希都比较慢，统一放到后台线程执行，避免卡住界面。
 */
public final class AppExecutors {
    private static final ExecutorService IO = Executors.newFixedThreadPool(2);

    private AppExecutors() {
    }

    public static ExecutorService io() {
        return IO;
    }
}
