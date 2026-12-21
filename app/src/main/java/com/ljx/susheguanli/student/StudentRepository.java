package com.ljx.susheguanli.student;

import android.content.Context;
import android.database.sqlite.SQLiteConstraintException;

import androidx.annotation.WorkerThread;
import androidx.lifecycle.LiveData;

import com.ljx.susheguanli.R;
import com.ljx.susheguanli.auth.SessionManager;
import com.ljx.susheguanli.data.AppDatabase;
import com.ljx.susheguanli.data.dao.DormDao;
import com.ljx.susheguanli.data.dao.StayRecordDao;
import com.ljx.susheguanli.data.dao.StudentDao;
import com.ljx.susheguanli.data.entity.Dorm;
import com.ljx.susheguanli.data.entity.DormWithOccupancy;
import com.ljx.susheguanli.data.entity.StayRecord;
import com.ljx.susheguanli.data.entity.Student;
import com.ljx.susheguanli.data.entity.StudentWithDorm;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * 学生数据的读写，以及入住、调宿、退宿。带 @WorkerThread 的方法必须在后台线程调用。
 */
public class StudentRepository {
    public enum SaveResult { OK, DUPLICATE_NO, GENDER_LOCKED, NOT_FOUND }

    public enum SwapResult { OK, NOT_FOUND, NOT_CHECKED_IN, GENDER_MISMATCH, SAME_STUDENT }

    public static final class ImportResult {
        public final int added;
        public final int updated;
        public final List<StudentImportParser.Issue> skipped;

        ImportResult(int added, int updated, List<StudentImportParser.Issue> skipped) {
            this.added = added;
            this.updated = updated;
            this.skipped = skipped;
        }
    }

    public static final class AutoAssignResult {
        public final int assigned;
        public final int maleShortage;
        public final int femaleShortage;

        AutoAssignResult(int assigned, int maleShortage, int femaleShortage) {
            this.assigned = assigned;
            this.maleShortage = maleShortage;
            this.femaleShortage = femaleShortage;
        }

        public int shortageCount() {
            return maleShortage + femaleShortage;
        }
    }

    private final AppDatabase db;
    private final StudentDao studentDao;
    private final DormDao dormDao;
    private final StayRecordDao stayRecordDao;
    private final String operator;

    public StudentRepository(Context context) {
        this(AppDatabase.get(context), new SessionManager(context).username());
    }

    /** 测试时传入内存数据库 */
    public StudentRepository(AppDatabase db) {
        this(db, "test");
    }

    public StudentRepository(AppDatabase db, String operator) {
        this.db = db;
        studentDao = db.studentDao();
        dormDao = db.dormDao();
        stayRecordDao = db.stayRecordDao();
        this.operator = operator == null ? "" : operator;
    }

    public LiveData<List<StayRecord>> observeStayRecords(long studentId) {
        return stayRecordDao.observeByStudent(studentId);
    }

    private String dormNameOf(Long dormId) {
        if (dormId == null) {
            return null;
        }
        Dorm dorm = dormDao.getById(dormId);
        return dorm == null ? null : dorm.displayName();
    }

    public LiveData<List<StudentWithDorm>> observeList(int status, String gender, String keyword) {
        return studentDao.observeList(status, gender, keyword);
    }

    @WorkerThread
    public List<StudentWithDorm> checkedInForExport() {
        return studentDao.checkedInForExport();
    }

    public LiveData<StudentWithDorm> observeStudent(long id) {
        return studentDao.observeById(id);
    }

    public LiveData<List<DormWithOccupancy>> observeAvailableDorms(String gender) {
        return dormDao.observeAvailable(gender);
    }

    @WorkerThread
    public Student getStudent(long id) {
        return studentDao.getById(id);
    }

    @WorkerThread
    public Dorm getDorm(long id) {
        return dormDao.getById(id);
    }

    @WorkerThread
    public List<Integer> occupiedBeds(long dormId) {
        return studentDao.occupiedBeds(dormId);
    }

    @WorkerThread
    public List<Student> unassigned(String gender) {
        return studentDao.unassigned(gender);
    }

    /**
     * 新增（id 为 0）或更新学生的基本信息。不会改动宿舍和床位。
     * 已入住的学生不能改性别，否则会和宿舍的男女寝不一致。
     */
    @WorkerThread
    public SaveResult save(Student input) {
        try {
            if (input.id == 0) {
                input.id = studentDao.insert(input);
                return SaveResult.OK;
            }
            Student existing = studentDao.getById(input.id);
            if (existing == null) {
                return SaveResult.NOT_FOUND;
            }
            if (existing.isCheckedIn() && !existing.gender.equals(input.gender)) {
                return SaveResult.GENDER_LOCKED;
            }
            existing.studentNo = input.studentNo;
            existing.name = input.name;
            existing.gender = input.gender;
            existing.college = input.college;
            existing.grade = input.grade;
            existing.className = input.className;
            existing.counselor = input.counselor;
            existing.phone = input.phone;
            studentDao.update(existing);
            return SaveResult.OK;
        } catch (SQLiteConstraintException e) {
            return SaveResult.DUPLICATE_NO;
        }
    }

    /** 入住或调宿到指定宿舍的指定床位，入住日期记为今天 */
    @WorkerThread
    public BedAssignment.Result assign(long studentId, long dormId, int bedNo) {
        return assign(studentId, dormId, bedNo, LocalDate.now().toString());
    }

    @WorkerThread
    BedAssignment.Result assign(long studentId, long dormId, int bedNo, String date) {
        // 检查和写入放在同一个事务里，避免两个人同时抢到同一张床
        return db.runInTransaction(() -> {
            Student student = studentDao.getById(studentId);
            Dorm dorm = dormDao.getById(dormId);
            BedAssignment.Result result = BedAssignment.check(student, dorm, bedNo,
                    dorm == null ? Collections.emptyList() : studentDao.occupiedBeds(dormId));
            if (result != BedAssignment.Result.OK) {
                return result;
            }
            boolean wasCheckedIn = student.isCheckedIn();
            String fromDorm = dormNameOf(student.dormId);
            Integer fromBed = student.bedNo;
            student.dormId = dormId;
            student.bedNo = bedNo;
            student.checkInDate = date;
            try {
                studentDao.update(student);
            } catch (SQLiteConstraintException e) {
                return BedAssignment.Result.BED_TAKEN;
            }
            stayRecordDao.insert(StayRecord.of(
                    student,
                    wasCheckedIn ? StayRecord.ACTION_MOVE : StayRecord.ACTION_CHECK_IN,
                    fromDorm, fromBed,
                    dorm.displayName(), bedNo,
                    operator, null));
            return BedAssignment.Result.OK;
        });
    }

    /** 退宿：清空宿舍、床位和入住日期，并记录退宿流水 */
    @WorkerThread
    public boolean checkOut(long studentId) {
        return db.runInTransaction(() -> {
            Student student = studentDao.getById(studentId);
            if (student == null || !student.isCheckedIn()) {
                return false;
            }
            String fromDorm = dormNameOf(student.dormId);
            Integer fromBed = student.bedNo;
            student.dormId = null;
            student.bedNo = null;
            student.checkInDate = null;
            studentDao.update(student);
            stayRecordDao.insert(StayRecord.of(
                    student, StayRecord.ACTION_CHECK_OUT,
                    fromDorm, fromBed, null, null, operator, null));
            return true;
        });
    }

    /** 批量导入学生，单个事务内写入；可选跳过或覆盖更新已存在学号 */
    @WorkerThread
    public ImportResult importBatch(List<StudentImportParser.Row> rows) {
        return importBatch(rows, false);
    }

    @WorkerThread
    public ImportResult importBatch(List<StudentImportParser.Row> rows, boolean overwrite) {
        return db.runInTransaction(() -> {
            int added = 0;
            int updated = 0;
            List<StudentImportParser.Issue> skipped = new ArrayList<>();
            for (StudentImportParser.Row row : rows) {
                long id = studentDao.insertIgnore(row.student);
                if (id > 0) {
                    added++;
                } else if (!overwrite) {
                    skipped.add(new StudentImportParser.Issue(
                            row.lineNumber, row.student.studentNo, R.string.msg_import_dup_exists));
                } else {
                    Student existing = studentDao.findByStudentNo(row.student.studentNo);
                    if (existing == null) {
                        skipped.add(new StudentImportParser.Issue(
                                row.lineNumber, row.student.studentNo, R.string.msg_import_dup_exists));
                        continue;
                    }
                    if (existing.isCheckedIn() && !existing.gender.equals(row.student.gender)) {
                        skipped.add(new StudentImportParser.Issue(
                                row.lineNumber, row.student.studentNo, R.string.err_student_gender_locked));
                        continue;
                    }
                    existing.name = row.student.name;
                    existing.gender = row.student.gender;
                    existing.className = row.student.className;
                    existing.phone = row.student.phone;
                    studentDao.update(existing);
                    updated++;
                }
            }
            return new ImportResult(added, updated, skipped);
        });
    }

    /** 预览一键自动分配方案，不修改数据库 */
    @WorkerThread
    public AutoAssignPlanner.Plan previewAutoAssign() {
        return AutoAssignPlanner.plan(dormDao.getAll(), studentDao.getAll());
    }

    /** 事务内重新计算并执行自动分配，避免预览与确认之间数据变化产生冲突 */
    @WorkerThread
    public AutoAssignResult applyAutoAssign() {
        return applyAutoAssign(LocalDate.now().toString());
    }

    @WorkerThread
    AutoAssignResult applyAutoAssign(String date) {
        return db.runInTransaction(() -> {
            AutoAssignPlanner.Plan plan = AutoAssignPlanner.plan(dormDao.getAll(), studentDao.getAll());
            int count = 0;
            for (AutoAssignPlanner.Assignment a : plan.assignments) {
                Student student = studentDao.getById(a.studentId);
                if (student == null || student.isCheckedIn()) {
                    continue;
                }
                student.dormId = a.dormId;
                student.bedNo = a.bedNo;
                student.checkInDate = date;
                studentDao.update(student);
                stayRecordDao.insert(StayRecord.of(
                        student, StayRecord.ACTION_AUTO_ASSIGN,
                        null, null, a.dormName, a.bedNo, operator, null));
                count++;
            }
            return new AutoAssignResult(count, plan.maleShortage, plan.femaleShortage);
        });
    }

    /** 批量退宿，单个事务内执行并写入变动流水 */
    @WorkerThread
    public int checkOutBatch(List<Long> ids) {
        if (ids == null || ids.isEmpty()) {
            return 0;
        }
        return db.runInTransaction(() -> {
            List<Student> targets = studentDao.getByIds(ids);
            int count = studentDao.checkOutByIds(ids);
            for (Student s : targets) {
                if (s.isCheckedIn()) {
                    stayRecordDao.insert(StayRecord.of(
                            s, StayRecord.ACTION_CHECK_OUT,
                            dormNameOf(s.dormId), s.bedNo, null, null, operator, "批量退宿"));
                }
            }
            return count;
        });
    }

    /** 批量删除，单个事务内执行并写入变动流水 */
    @WorkerThread
    public int deleteBatch(List<Long> ids) {
        if (ids == null || ids.isEmpty()) {
            return 0;
        }
        return db.runInTransaction(() -> {
            List<Student> targets = studentDao.getByIds(ids);
            for (Student s : targets) {
                stayRecordDao.insert(StayRecord.of(
                        s, StayRecord.ACTION_DELETE,
                        dormNameOf(s.dormId), s.bedNo, null, null, operator, "批量删除"));
            }
            return studentDao.deleteByIds(ids);
        });
    }

    @WorkerThread
    public List<StudentWithDorm> swapCandidates(String gender, long excludeId) {
        return studentDao.checkedInOthers(gender, excludeId);
    }

    /**
     * 事务内原子互换两名同性别已入住学生的宿舍和床位。
     * 先暂空 A 的床位再写入 B，避免触发 (dormId, bedNo) 唯一索引冲突。
     */
    @WorkerThread
    public SwapResult swapBeds(long studentAId, long studentBId) {
        if (studentAId == studentBId) {
            return SwapResult.SAME_STUDENT;
        }
        return db.runInTransaction(() -> {
            Student a = studentDao.getById(studentAId);
            Student b = studentDao.getById(studentBId);
            if (a == null || b == null) {
                return SwapResult.NOT_FOUND;
            }
            if (!a.isCheckedIn() || !b.isCheckedIn()) {
                return SwapResult.NOT_CHECKED_IN;
            }
            if (!a.gender.equals(b.gender)) {
                return SwapResult.GENDER_MISMATCH;
            }
            Long aDorm = a.dormId;
            Integer aBed = a.bedNo;
            Long bDorm = b.dormId;
            Integer bBed = b.bedNo;
            String aDormName = dormNameOf(aDorm);
            String bDormName = dormNameOf(bDorm);

            a.dormId = null;
            a.bedNo = null;
            studentDao.update(a);

            b.dormId = aDorm;
            b.bedNo = aBed;
            studentDao.update(b);

            a.dormId = bDorm;
            a.bedNo = bBed;
            studentDao.update(a);

            stayRecordDao.insert(StayRecord.of(
                    a, StayRecord.ACTION_SWAP,
                    aDormName, aBed, bDormName, bBed, operator, "与 " + b.name + " 互换"));
            stayRecordDao.insert(StayRecord.of(
                    b, StayRecord.ACTION_SWAP,
                    bDormName, bBed, aDormName, aBed, operator, "与 " + a.name + " 互换"));

            return SwapResult.OK;
        });
    }

    /** 归档学生（如毕业/休学/退学）：自动退宿并保留历史记录 */
    @WorkerThread
    public boolean archive(long studentId, String newStatus) {
        return db.runInTransaction(() -> {
            Student s = studentDao.getById(studentId);
            if (s == null || s.isArchived()) {
                return false;
            }
            String fromDorm = dormNameOf(s.dormId);
            Integer fromBed = s.bedNo;
            s.status = newStatus;
            s.dormId = null;
            s.bedNo = null;
            s.checkInDate = null;
            studentDao.update(s);
            stayRecordDao.insert(StayRecord.of(
                    s, StayRecord.ACTION_ARCHIVE,
                    fromDorm, fromBed, null, null, operator, Student.statusLabel(newStatus)));
            return true;
        });
    }

    /** 批量归档学生，单个事务内自动退宿并记录归档流水 */
    @WorkerThread
    public int archiveBatch(List<Long> ids, String newStatus) {
        if (ids == null || ids.isEmpty()) {
            return 0;
        }
        return db.runInTransaction(() -> {
            List<Student> targets = studentDao.getByIds(ids);
            int count = 0;
            String label = Student.statusLabel(newStatus);
            for (Student s : targets) {
                if (s.isArchived()) {
                    continue;
                }
                String fromDorm = dormNameOf(s.dormId);
                Integer fromBed = s.bedNo;
                s.status = newStatus;
                s.dormId = null;
                s.bedNo = null;
                s.checkInDate = null;
                studentDao.update(s);
                stayRecordDao.insert(StayRecord.of(
                        s, StayRecord.ACTION_ARCHIVE,
                        fromDorm, fromBed, null, null, operator, "批量" + label));
                count++;
            }
            return count;
        });
    }

    /** 恢复归档学生为在校未分配状态 */
    @WorkerThread
    public boolean restore(long studentId) {
        return db.runInTransaction(() -> {
            Student s = studentDao.getById(studentId);
            if (s == null || !s.isArchived()) {
                return false;
            }
            s.status = Student.STATUS_ACTIVE;
            studentDao.update(s);
            stayRecordDao.insert(StayRecord.of(
                    s, StayRecord.ACTION_RESTORE,
                    null, null, null, null, operator, null));
            return true;
        });
    }

    @WorkerThread
    public void delete(long studentId) {
        db.runInTransaction(() -> {
            Student student = studentDao.getById(studentId);
            if (student != null) {
                stayRecordDao.insert(StayRecord.of(
                        student, StayRecord.ACTION_DELETE,
                        dormNameOf(student.dormId), student.bedNo, null, null, operator, null));
                studentDao.delete(student);
            }
        });
    }
}
