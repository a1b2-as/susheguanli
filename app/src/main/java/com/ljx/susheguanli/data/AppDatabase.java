package com.ljx.susheguanli.data;

import android.content.Context;

import androidx.room.Database;
import androidx.room.Room;
import androidx.room.RoomDatabase;

import com.ljx.susheguanli.data.dao.DormDao;
import com.ljx.susheguanli.data.dao.StatsDao;
import com.ljx.susheguanli.data.dao.StudentDao;
import com.ljx.susheguanli.data.dao.UserDao;
import com.ljx.susheguanli.data.entity.Dorm;
import com.ljx.susheguanli.data.entity.Student;
import com.ljx.susheguanli.data.entity.User;

@Database(entities = {User.class, Dorm.class, Student.class}, version = 1)
public abstract class AppDatabase extends RoomDatabase {
    private static final String DB_NAME = "susheguanli.db";
    private static volatile AppDatabase instance;

    public abstract UserDao userDao();

    public abstract DormDao dormDao();

    public abstract StudentDao studentDao();

    public abstract StatsDao statsDao();

    public static AppDatabase get(Context context) {
        if (instance == null) {
            synchronized (AppDatabase.class) {
                if (instance == null) {
                    instance = Room.databaseBuilder(context.getApplicationContext(), AppDatabase.class, DB_NAME)
                            .build();
                }
            }
        }
        return instance;
    }
}
