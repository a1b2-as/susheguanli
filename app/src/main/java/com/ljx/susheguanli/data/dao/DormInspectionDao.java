package com.ljx.susheguanli.data.dao;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Delete;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;

import com.ljx.susheguanli.data.entity.DormInspection;

import java.util.List;

@Dao
public interface DormInspectionDao {
    @Insert
    long insert(DormInspection inspection);

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void insertAllRaw(List<DormInspection> inspections);

    @Delete
    int delete(DormInspection inspection);

    @Query("DELETE FROM dorm_inspections")
    void deleteAll();

    @Query("SELECT * FROM dorm_inspections ORDER BY checkedAt DESC, id DESC")
    List<DormInspection> getAll();

    @Query("SELECT COUNT(*) FROM dorm_inspections")
    LiveData<Integer> observeCount();

    @Query("SELECT * FROM dorm_inspections "
            + "WHERE (:type IS NULL OR type = :type) "
            + "AND (dormName LIKE '%' || :keyword || '%' OR IFNULL(studentName, '') LIKE '%' || :keyword || '%' "
            + "OR IFNULL(studentNo, '') LIKE '%' || :keyword || '%' OR IFNULL(note, '') LIKE '%' || :keyword || '%' "
            + "OR inspector LIKE '%' || :keyword || '%') "
            + "ORDER BY checkedAt DESC, id DESC")
    LiveData<List<DormInspection>> observeList(String type, String keyword);
}
