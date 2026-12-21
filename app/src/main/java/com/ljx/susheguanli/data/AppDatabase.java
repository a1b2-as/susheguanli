package com.ljx.susheguanli.data;

import android.content.Context;

import androidx.annotation.NonNull;
import androidx.room.Database;
import androidx.room.Room;
import androidx.room.RoomDatabase;
import androidx.room.migration.Migration;
import androidx.sqlite.db.SupportSQLiteDatabase;

import com.ljx.susheguanli.data.dao.DormDao;
import com.ljx.susheguanli.data.dao.DormInspectionDao;
import com.ljx.susheguanli.data.dao.RepairTicketDao;
import com.ljx.susheguanli.data.dao.StatsDao;
import com.ljx.susheguanli.data.dao.StayRecordDao;
import com.ljx.susheguanli.data.dao.StudentDao;
import com.ljx.susheguanli.data.dao.UserDao;
import com.ljx.susheguanli.data.entity.Dorm;
import com.ljx.susheguanli.data.entity.DormInspection;
import com.ljx.susheguanli.data.entity.RepairTicket;
import com.ljx.susheguanli.data.entity.StayRecord;
import com.ljx.susheguanli.data.entity.Student;
import com.ljx.susheguanli.data.entity.User;

@Database(entities = {User.class, Dorm.class, Student.class, StayRecord.class,
        RepairTicket.class, DormInspection.class}, version = 6)
public abstract class AppDatabase extends RoomDatabase {
    private static final String DB_NAME = "susheguanli.db";
    private static volatile AppDatabase instance;

    /** 版本 1 → 2：新增住宿变动流水表 */
    public static final Migration MIGRATION_1_2 = new Migration(1, 2) {
        @Override
        public void migrate(@NonNull SupportSQLiteDatabase db) {
            db.execSQL("CREATE TABLE IF NOT EXISTS `stay_records` ("
                    + "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, "
                    + "`studentId` INTEGER NOT NULL, "
                    + "`studentNo` TEXT NOT NULL, "
                    + "`studentName` TEXT NOT NULL, "
                    + "`action` TEXT NOT NULL, "
                    + "`fromDorm` TEXT, "
                    + "`fromBedNo` INTEGER, "
                    + "`toDorm` TEXT, "
                    + "`toBedNo` INTEGER, "
                    + "`operator` TEXT NOT NULL, "
                    + "`timestamp` INTEGER NOT NULL, "
                    + "`note` TEXT)");
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_stay_records_studentId` ON `stay_records` (`studentId`)");
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_stay_records_timestamp` ON `stay_records` (`timestamp`)");
        }
    };

    /** 版本 2 → 3：宿舍增加房态字段；学生增加学院、年级、辅导员和学籍状态（支持毕业归档） */
    public static final Migration MIGRATION_2_3 = new Migration(2, 3) {
        @Override
        public void migrate(@NonNull SupportSQLiteDatabase db) {
            db.execSQL("ALTER TABLE `dorms` ADD COLUMN `status` TEXT NOT NULL DEFAULT 'ACTIVE'");
            db.execSQL("ALTER TABLE `students` ADD COLUMN `college` TEXT");
            db.execSQL("ALTER TABLE `students` ADD COLUMN `grade` TEXT");
            db.execSQL("ALTER TABLE `students` ADD COLUMN `counselor` TEXT");
            db.execSQL("ALTER TABLE `students` ADD COLUMN `status` TEXT NOT NULL DEFAULT 'ACTIVE'");
        }
    };

    /** 版本 3 → 4：账号增加角色、负责楼栋和启用状态 */
    public static final Migration MIGRATION_3_4 = new Migration(3, 4) {
        @Override
        public void migrate(@NonNull SupportSQLiteDatabase db) {
            db.execSQL("ALTER TABLE `users` ADD COLUMN `role` TEXT NOT NULL DEFAULT 'ADMIN'");
            db.execSQL("ALTER TABLE `users` ADD COLUMN `managedBuilding` TEXT");
            db.execSQL("ALTER TABLE `users` ADD COLUMN `enabled` INTEGER NOT NULL DEFAULT 1");
        }
    };

    /** 版本 4 → 5：新增报修工单表 */
    public static final Migration MIGRATION_4_5 = new Migration(4, 5) {
        @Override
        public void migrate(@NonNull SupportSQLiteDatabase db) {
            db.execSQL("CREATE TABLE IF NOT EXISTS `repair_tickets` ("
                    + "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, "
                    + "`dormId` INTEGER NOT NULL, "
                    + "`building` TEXT NOT NULL, "
                    + "`dormName` TEXT NOT NULL, "
                    + "`category` TEXT NOT NULL, "
                    + "`priority` TEXT NOT NULL, "
                    + "`description` TEXT NOT NULL, "
                    + "`reporter` TEXT, "
                    + "`phone` TEXT, "
                    + "`status` TEXT NOT NULL, "
                    + "`handler` TEXT, "
                    + "`handleNote` TEXT, "
                    + "`createdAt` INTEGER NOT NULL, "
                    + "`finishedAt` INTEGER)");
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_repair_tickets_dormId` ON `repair_tickets` (`dormId`)");
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_repair_tickets_status` ON `repair_tickets` (`status`)");
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_repair_tickets_createdAt` ON `repair_tickets` (`createdAt`)");
        }
    };

    /** 版本 5 → 6：新增卫生检查与晚归/违纪记录表 */
    public static final Migration MIGRATION_5_6 = new Migration(5, 6) {
        @Override
        public void migrate(@NonNull SupportSQLiteDatabase db) {
            db.execSQL("CREATE TABLE IF NOT EXISTS `dorm_inspections` ("
                    + "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, "
                    + "`dormId` INTEGER NOT NULL, "
                    + "`building` TEXT NOT NULL, "
                    + "`dormName` TEXT NOT NULL, "
                    + "`type` TEXT NOT NULL, "
                    + "`score` INTEGER, "
                    + "`studentNo` TEXT, "
                    + "`studentName` TEXT, "
                    + "`note` TEXT, "
                    + "`inspector` TEXT NOT NULL, "
                    + "`checkedAt` INTEGER NOT NULL)");
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_dorm_inspections_dormId` ON `dorm_inspections` (`dormId`)");
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_dorm_inspections_type` ON `dorm_inspections` (`type`)");
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_dorm_inspections_checkedAt` ON `dorm_inspections` (`checkedAt`)");
        }
    };

    public abstract UserDao userDao();

    public abstract DormDao dormDao();

    public abstract StudentDao studentDao();

    public abstract StatsDao statsDao();

    public abstract StayRecordDao stayRecordDao();

    public abstract RepairTicketDao repairTicketDao();

    public abstract DormInspectionDao dormInspectionDao();

    public static AppDatabase get(Context context) {
        if (instance == null) {
            synchronized (AppDatabase.class) {
                if (instance == null) {
                    instance = Room.databaseBuilder(context.getApplicationContext(), AppDatabase.class, DB_NAME)
                            .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5, MIGRATION_5_6)
                            .build();
                }
            }
        }
        return instance;
    }
}
