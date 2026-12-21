package com.ljx.susheguanli.data.dao;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Delete;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;
import androidx.room.Update;

import com.ljx.susheguanli.data.entity.Dorm;
import com.ljx.susheguanli.data.entity.DormWithOccupancy;

import java.util.List;

@Dao
public interface DormDao {
    /** 同楼栋同房间号已存在时抛出 SQLiteConstraintException */
    @Insert(onConflict = OnConflictStrategy.ABORT)
    long insert(Dorm dorm);

    /** 批量新增宿舍，同楼栋同房间号已存在时自动跳过，对应位置返回 -1 */
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    long[] insertAll(List<Dorm> dorms);

    /** 备份恢复用：保留原 id 批量写入 */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void insertAllRaw(List<Dorm> dorms);

    @Query("DELETE FROM dorms")
    void deleteAll();

    @Query("SELECT COUNT(*) FROM dorms")
    LiveData<Integer> observeCount();

    @Update
    int update(Dorm dorm);

    /** 宿舍里还有学生时抛出 SQLiteConstraintException（外键 RESTRICT） */
    @Delete
    int delete(Dorm dorm);

    @Query("SELECT * FROM dorms WHERE id = :id")
    Dorm getById(long id);

    @Query("SELECT * FROM dorms ORDER BY building, roomNo")
    List<Dorm> getAll();

    /**
     * 宿舍列表及入住人数。
     *
     * @param building   只看某栋楼，传 null 表示全部
     * @param gender     只看男寝/女寝，传 null 表示全部
     * @param onlyVacant true 时只返回还有空床的宿舍
     * @param keyword    按楼栋或房间号模糊搜索，传 "" 表示不过滤
     */
    @Query("SELECT * FROM ("
            + "SELECT d.*, (SELECT COUNT(*) FROM students s WHERE s.dormId = d.id) AS occupied "
            + "FROM dorms d "
            + "WHERE (:building IS NULL OR d.building = :building) "
            + "AND (:gender IS NULL OR d.gender = :gender) "
            + "AND (d.roomNo LIKE '%' || :keyword || '%' OR d.building LIKE '%' || :keyword || '%')"
            + ") WHERE (:onlyVacant = 0 OR (status = 'ACTIVE' AND occupied < capacity)) "
            + "ORDER BY building, roomNo")
    LiveData<List<DormWithOccupancy>> observeAll(String building, String gender, boolean onlyVacant, String keyword);

    @Query("SELECT d.*, (SELECT COUNT(*) FROM students s WHERE s.dormId = d.id) AS occupied "
            + "FROM dorms d WHERE d.id = :id")
    LiveData<DormWithOccupancy> observeById(long id);

    /** 还有空床且状态为可入住的某性别宿舍，给学生选宿舍时用 */
    @Query("SELECT * FROM (SELECT d.*, (SELECT COUNT(*) FROM students s WHERE s.dormId = d.id) AS occupied "
            + "FROM dorms d WHERE d.gender = :gender AND d.status = 'ACTIVE') WHERE occupied < capacity ORDER BY building, roomNo")
    LiveData<List<DormWithOccupancy>> observeAvailable(String gender);

    @Query("SELECT DISTINCT building FROM dorms ORDER BY building")
    LiveData<List<String>> observeBuildings();
}
