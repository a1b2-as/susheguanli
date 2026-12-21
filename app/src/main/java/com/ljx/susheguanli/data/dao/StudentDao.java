package com.ljx.susheguanli.data.dao;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Delete;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;
import androidx.room.Update;

import com.ljx.susheguanli.data.entity.Student;
import com.ljx.susheguanli.data.entity.StudentWithDorm;

import java.util.List;

@Dao
public interface StudentDao {
    /** 列表筛选：全部 */
    int STATUS_ALL = 0;
    /** 列表筛选：已入住 */
    int STATUS_CHECKED_IN = 1;
    /** 列表筛选：未分配宿舍 */
    int STATUS_UNASSIGNED = 2;
    /** 列表筛选：已归档（毕业/休学/退学） */
    int STATUS_ARCHIVED = 3;

    /** 学号重复，或床位已被占用时抛出 SQLiteConstraintException */
    @Insert(onConflict = OnConflictStrategy.ABORT)
    long insert(Student student);

    /** 批量导入时用：学号已存在则返回 -1，不中断事务 */
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    long insertIgnore(Student student);

    /** 备份恢复用：保留原 id 批量写入 */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void insertAllRaw(List<Student> students);

    @Query("DELETE FROM students")
    void deleteAll();

    @Query("SELECT COUNT(*) FROM students")
    LiveData<Integer> observeCount();

    /** 学号重复，或床位已被占用时抛出 SQLiteConstraintException */
    @Update
    int update(Student student);

    @Delete
    int delete(Student student);

    @Query("SELECT * FROM students WHERE id = :id")
    Student getById(long id);

    @Query("SELECT * FROM students WHERE studentNo = :studentNo LIMIT 1")
    Student findByStudentNo(String studentNo);

    @Query("SELECT s.*, d.building AS building, d.roomNo AS roomNo "
            + "FROM students s LEFT JOIN dorms d ON s.dormId = d.id "
            + "ORDER BY s.status, s.studentNo")
    List<StudentWithDorm> allForExport();

    @Query("SELECT * FROM students WHERE id IN (:ids)")
    List<Student> getByIds(List<Long> ids);

    @Query("SELECT * FROM students WHERE status = 'ACTIVE' ORDER BY studentNo")
    List<Student> getAll();

    /** 备份用：包含在校和已归档的全部学生 */
    @Query("SELECT * FROM students ORDER BY id")
    List<Student> getAllIncludingArchived();

    @Query("SELECT * FROM students WHERE dormId = :dormId ORDER BY bedNo")
    LiveData<List<Student>> observeByDorm(long dormId);

    @Query("SELECT COUNT(*) FROM students WHERE dormId = :dormId")
    int countByDorm(long dormId);

    /** 某宿舍已被占用的床位号 */
    @Query("SELECT bedNo FROM students WHERE dormId = :dormId AND bedNo IS NOT NULL ORDER BY bedNo")
    List<Integer> occupiedBeds(long dormId);

    /**
     * 学生列表。
     *
     * @param status  STATUS_ALL / STATUS_CHECKED_IN / STATUS_UNASSIGNED
     * @param gender  按性别筛选，传 null 表示全部
     * @param keyword 按姓名、学号、班级模糊搜索，传 "" 表示不过滤
     */
    @Query("SELECT s.*, d.building AS building, d.roomNo AS roomNo "
            + "FROM students s LEFT JOIN dorms d ON s.dormId = d.id "
            + "WHERE ((:status = 3 AND s.status != 'ACTIVE') "
            + "OR (:status != 3 AND s.status = 'ACTIVE' "
            + "AND (:status = 0 OR (:status = 1 AND s.dormId IS NOT NULL) OR (:status = 2 AND s.dormId IS NULL)))) "
            + "AND (:gender IS NULL OR s.gender = :gender) "
            + "AND (s.name LIKE '%' || :keyword || '%' OR s.studentNo LIKE '%' || :keyword || '%' "
            + "OR IFNULL(s.className, '') LIKE '%' || :keyword || '%' "
            + "OR IFNULL(s.college, '') LIKE '%' || :keyword || '%') "
            + "ORDER BY s.studentNo")
    LiveData<List<StudentWithDorm>> observeList(int status, String gender, String keyword);

    @Query("SELECT s.*, d.building AS building, d.roomNo AS roomNo "
            + "FROM students s LEFT JOIN dorms d ON s.dormId = d.id WHERE s.id = :id")
    LiveData<StudentWithDorm> observeById(long id);

    /** 还没分配宿舍的某性别在校学生，给空床安排人时用 */
    @Query("SELECT * FROM students WHERE status = 'ACTIVE' AND dormId IS NULL AND gender = :gender ORDER BY studentNo")
    List<Student> unassigned(String gender);

    /** 已入住的同性别其他在校学生，用于互换床位 */
    @Query("SELECT s.*, d.building AS building, d.roomNo AS roomNo "
            + "FROM students s JOIN dorms d ON s.dormId = d.id "
            + "WHERE s.status = 'ACTIVE' AND s.gender = :gender AND s.id != :excludeId "
            + "ORDER BY d.building, d.roomNo, s.bedNo")
    List<StudentWithDorm> checkedInOthers(String gender, long excludeId);

    /** 批量退宿，返回实际退宿人数 */
    @Query("UPDATE students SET dormId = NULL, bedNo = NULL, checkInDate = NULL "
            + "WHERE id IN (:ids) AND dormId IS NOT NULL")
    int checkOutByIds(List<Long> ids);

    /** 导出 CSV 用的全部已入住名单，按楼栋、房间、床位排序 */
    @Query("SELECT s.*, d.building AS building, d.roomNo AS roomNo "
            + "FROM students s JOIN dorms d ON s.dormId = d.id "
            + "ORDER BY d.building, d.roomNo, s.bedNo")
    List<StudentWithDorm> checkedInForExport();

    /** 批量删除学生，返回实际删除人数 */
    @Query("DELETE FROM students WHERE id IN (:ids)")
    int deleteByIds(List<Long> ids);
}
