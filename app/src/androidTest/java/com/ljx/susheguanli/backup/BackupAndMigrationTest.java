package com.ljx.susheguanli.backup;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

import android.content.Context;
import android.database.sqlite.SQLiteDatabase;

import androidx.room.Room;
import androidx.test.core.app.ApplicationProvider;
import androidx.test.ext.junit.runners.AndroidJUnit4;

import com.ljx.susheguanli.auth.AuthRepository;
import com.ljx.susheguanli.data.AppDatabase;
import com.ljx.susheguanli.data.entity.Dorm;
import com.ljx.susheguanli.data.entity.DormInspection;
import com.ljx.susheguanli.data.entity.Gender;
import com.ljx.susheguanli.data.entity.RepairTicket;
import com.ljx.susheguanli.data.entity.StayRecord;
import com.ljx.susheguanli.data.entity.Student;
import com.ljx.susheguanli.data.entity.User;
import com.ljx.susheguanli.student.StudentRepository;

import org.junit.Test;
import org.junit.runner.RunWith;

import java.io.File;

@RunWith(AndroidJUnit4.class)
public class BackupAndMigrationTest {

    @Test
    public void exportThenRestore_roundTripsAllTablesAndPreservesUsers() throws Exception {
        Context context = ApplicationProvider.getApplicationContext();
        AppDatabase db = Room.inMemoryDatabaseBuilder(context, AppDatabase.class)
                .allowMainThreadQueries().build();
        try {
            User admin = new User();
            admin.username = "admin";
            admin.passwordHash = "hash";
            admin.salt = "salt";
            db.userDao().insert(admin);

            Dorm d1 = new Dorm();
            d1.building = "1号楼";
            d1.roomNo = "101";
            d1.floor = 1;
            d1.capacity = 4;
            d1.gender = Gender.MALE;
            d1.status = Dorm.STATUS_ACTIVE;
            d1.id = db.dormDao().insert(d1);

            Dorm d2 = new Dorm();
            d2.building = "1号楼";
            d2.roomNo = "102";
            d2.floor = 1;
            d2.capacity = 4;
            d2.gender = Gender.MALE;
            d2.status = Dorm.STATUS_MAINTENANCE;
            d2.note = "空调检修";
            d2.id = db.dormDao().insert(d2);

            StudentRepository studentRepo = new StudentRepository(db, "admin");
            Student active = new Student();
            active.studentNo = "20260001";
            active.name = "张三";
            active.gender = Gender.MALE;
            active.college = "计算机学院";
            active.grade = "2026级";
            active.className = "计科1班";
            active.counselor = "李老师";
            studentRepo.save(active);
            studentRepo.assign(active.id, d1.id, 2);

            Student archived = new Student();
            archived.studentNo = "20220001";
            archived.name = "毕业甲";
            archived.gender = Gender.MALE;
            studentRepo.save(archived);
            studentRepo.archive(archived.id, Student.STATUS_GRADUATED);

            RepairTicket ticket = new RepairTicket();
            ticket.dormId = d1.id;
            ticket.building = d1.building;
            ticket.dormName = d1.displayName();
            ticket.category = RepairTicket.CAT_PLUMBING;
            ticket.priority = RepairTicket.PRIORITY_URGENT;
            ticket.description = "水龙头漏水";
            ticket.status = RepairTicket.STATUS_PENDING;
            ticket.createdAt = 1700000000000L;
            db.repairTicketDao().insert(ticket);

            DormInspection insp = new DormInspection();
            insp.dormId = d1.id;
            insp.building = d1.building;
            insp.dormName = d1.displayName();
            insp.type = DormInspection.TYPE_HYGIENE;
            insp.score = 92;
            insp.note = "卫生良好";
            insp.inspector = "admin";
            insp.checkedAt = 1700000001000L;
            db.dormInspectionDao().insert(insp);

            DatabaseBackupRepository backupRepo = new DatabaseBackupRepository(db);
            DatabaseBackupRepository.ExportResult exported = backupRepo.exportBackup();
            assertEquals(2, exported.dormCount);
            assertEquals(2, exported.studentCount);
            assertEquals(2, exported.recordCount);
            assertEquals(1, exported.repairCount);
            assertEquals(1, exported.inspectionCount);

            // 清空业务表并模拟灾难恢复
            db.dormInspectionDao().deleteAll();
            db.repairTicketDao().deleteAll();
            db.stayRecordDao().deleteAll();
            db.studentDao().deleteAll();
            db.dormDao().deleteAll();
            assertEquals(0, db.dormDao().getAll().size());

            DatabaseBackupRepository.Snapshot snap = DatabaseBackupRepository.parse(exported.json);
            backupRepo.restoreBackup(snap);

            assertEquals(2, db.dormDao().getAll().size());
            assertEquals(1, db.repairTicketDao().getAll().size());
            assertEquals("水龙头漏水", db.repairTicketDao().getAll().get(0).description);
            assertEquals(1, db.dormInspectionDao().getAll().size());
            assertEquals(Integer.valueOf(92), db.dormInspectionDao().getAll().get(0).score);
            assertEquals(Dorm.STATUS_MAINTENANCE, db.dormDao().getById(d2.id).status);
            assertEquals("空调检修", db.dormDao().getById(d2.id).note);

            Student restoredActive = db.studentDao().getById(active.id);
            assertEquals("计算机学院", restoredActive.college);
            assertEquals("2026级", restoredActive.grade);
            assertEquals("李老师", restoredActive.counselor);
            assertEquals(Long.valueOf(d1.id), restoredActive.dormId);
            assertEquals(Integer.valueOf(2), restoredActive.bedNo);

            Student restoredArchived = db.studentDao().getById(archived.id);
            assertEquals(Student.STATUS_GRADUATED, restoredArchived.status);
            assertNull(restoredArchived.dormId);

            assertEquals(2, db.stayRecordDao().getAll().size());
            // 管理员账号未被覆盖或删除
            assertEquals(1, db.userDao().count());
        } finally {
            db.close();
        }
    }

    @Test
    public void parse_rejectsCorruptAndUnsupportedFiles() {
        assertThrows(IllegalArgumentException.class, () -> DatabaseBackupRepository.parse(""));
        assertThrows(IllegalArgumentException.class, () -> DatabaseBackupRepository.parse("{bad json"));
        assertThrows(IllegalArgumentException.class, () ->
                DatabaseBackupRepository.parse("{\"formatVersion\":99,\"dorms\":[],\"students\":[],\"stayRecords\":[]}"));
    }

    @Test
    public void migrations_1_to_3_preserveExistingDataAndSetDefaults() {
        Context context = ApplicationProvider.getApplicationContext();
        String dbName = "migration_test.db";
        File dbFile = context.getDatabasePath(dbName);
        if (dbFile.exists()) {
            dbFile.delete();
        }

        // 先按 v1 表结构创建旧数据库并插入数据
        SQLiteDatabase raw = SQLiteDatabase.openOrCreateDatabase(dbFile, null);
        raw.execSQL("CREATE TABLE IF NOT EXISTS `users` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `username` TEXT NOT NULL, `passwordHash` TEXT NOT NULL, `salt` TEXT NOT NULL, `createdAt` INTEGER NOT NULL)");
        raw.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_users_username` ON `users` (`username`)");
        raw.execSQL("CREATE TABLE IF NOT EXISTS `dorms` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `building` TEXT NOT NULL, `roomNo` TEXT NOT NULL, `floor` INTEGER NOT NULL, `capacity` INTEGER NOT NULL, `gender` TEXT NOT NULL, `note` TEXT)");
        raw.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_dorms_building_roomNo` ON `dorms` (`building`, `roomNo`)");
        raw.execSQL("CREATE TABLE IF NOT EXISTS `students` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `studentNo` TEXT NOT NULL, `name` TEXT NOT NULL, `gender` TEXT NOT NULL, `className` TEXT, `phone` TEXT, `dormId` INTEGER, `bedNo` INTEGER, `checkInDate` TEXT, FOREIGN KEY(`dormId`) REFERENCES `dorms`(`id`) ON UPDATE NO ACTION ON DELETE RESTRICT )");
        raw.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_students_studentNo` ON `students` (`studentNo`)");
        raw.execSQL("CREATE INDEX IF NOT EXISTS `index_students_dormId` ON `students` (`dormId`)");
        raw.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_students_dormId_bedNo` ON `students` (`dormId`, `bedNo`)");
        raw.execSQL("INSERT INTO `dorms` (`id`, `building`, `roomNo`, `floor`, `capacity`, `gender`, `note`) VALUES (1, '1号楼', '101', 1, 4, 'M', '旧宿舍')");
        raw.execSQL("INSERT INTO `students` (`id`, `studentNo`, `name`, `gender`, `dormId`, `bedNo`) VALUES (1, '20250001', '老生', 'M', 1, 1)");
        raw.setVersion(1);
        raw.close();

        // 通过 Room 以 v6 打开并执行 MIGRATION_1_2 → MIGRATION_2_3 → MIGRATION_3_4 → MIGRATION_4_5 → MIGRATION_5_6
        AppDatabase migrated = Room.databaseBuilder(context, AppDatabase.class, dbName)
                .addMigrations(
                        AppDatabase.MIGRATION_1_2,
                        AppDatabase.MIGRATION_2_3,
                        AppDatabase.MIGRATION_3_4,
                        AppDatabase.MIGRATION_4_5,
                        AppDatabase.MIGRATION_5_6)
                .allowMainThreadQueries()
                .build();
        try {
            Dorm d = migrated.dormDao().getById(1);
            assertEquals("1号楼", d.building);
            assertEquals(Dorm.STATUS_ACTIVE, d.status);
            assertEquals("旧宿舍", d.note);

            Student s = migrated.studentDao().getById(1);
            assertEquals("老生", s.name);
            assertEquals(Student.STATUS_ACTIVE, s.status);
            assertNull(s.college);
            assertNull(s.grade);
            assertNull(s.counselor);

            // 验证 stay_records 表可正常写入和读取
            StayRecord r = StayRecord.of(s, StayRecord.ACTION_CHECK_IN, null, null, "1号楼 101", 1, "admin", null);
            assertTrue(migrated.stayRecordDao().insert(r) > 0);
            assertEquals(1, migrated.stayRecordDao().getAll().size());

            // 验证 v3→v4 用户角色迁移默认值和首个注册为管理员、第二个为楼栋宿管
            AuthRepository auth = new AuthRepository(migrated.userDao());
            assertTrue(auth.register("root", "secret123"));
            assertTrue(auth.register("mgr1", "secret123"));
            User root = migrated.userDao().findByUsername("root");
            User mgr1 = migrated.userDao().findByUsername("mgr1");
            assertEquals(User.ROLE_ADMIN, root.role);
            assertEquals(User.ROLE_MANAGER, mgr1.role);
            assertEquals(AuthRepository.AccountUpdateResult.LAST_ADMIN,
                    auth.updateAccount(root.id, User.ROLE_MANAGER, "1号楼", true));
            assertEquals(AuthRepository.AccountUpdateResult.OK,
                    auth.updateAccount(mgr1.id, User.ROLE_MANAGER, "1号楼", false));
            assertEquals(AuthRepository.LoginStatus.DISABLED,
                    auth.loginWithStatus("mgr1", "secret123").status);
            assertEquals(AuthRepository.PasswordResult.WRONG_OLD,
                    auth.changePassword(root.id, "wrong", "newpass1"));
            assertEquals(AuthRepository.PasswordResult.OK,
                    auth.changePassword(root.id, "secret123", "newpass1"));
            assertEquals(AuthRepository.LoginStatus.OK,
                    auth.loginWithStatus("root", "newpass1").status);

            // 验证 v4→v5 repair_tickets 表与 v5→v6 dorm_inspections 表可正常写入
            RepairTicket t = new RepairTicket();
            t.dormId = d.id;
            t.building = d.building;
            t.dormName = d.displayName();
            t.category = RepairTicket.CAT_NETWORK;
            t.description = "网口故障";
            t.createdAt = System.currentTimeMillis();
            assertTrue(migrated.repairTicketDao().insert(t) > 0);
            assertEquals(1, migrated.repairTicketDao().getAll().size());

            DormInspection insp = new DormInspection();
            insp.dormId = d.id;
            insp.building = d.building;
            insp.dormName = d.displayName();
            insp.type = DormInspection.TYPE_LATE;
            insp.inspector = "root";
            insp.checkedAt = System.currentTimeMillis();
            assertTrue(migrated.dormInspectionDao().insert(insp) > 0);
            assertEquals(1, migrated.dormInspectionDao().getAll().size());
        } finally {
            migrated.close();
            dbFile.delete();
        }
    }
}
