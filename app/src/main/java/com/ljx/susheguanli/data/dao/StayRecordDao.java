package com.ljx.susheguanli.data.dao;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.Query;

import com.ljx.susheguanli.data.entity.StayRecord;

import java.util.List;

@Dao
public interface StayRecordDao {
    @Insert
    long insert(StayRecord record);

    @Query("SELECT * FROM stay_records WHERE studentId = :studentId ORDER BY timestamp DESC, id DESC")
    LiveData<List<StayRecord>> observeByStudent(long studentId);

    @Query("SELECT * FROM stay_records "
            + "WHERE (:action IS NULL OR action = :action) "
            + "AND (studentName LIKE '%' || :keyword || '%' OR studentNo LIKE '%' || :keyword || '%' "
            + "OR IFNULL(fromDorm, '') LIKE '%' || :keyword || '%' OR IFNULL(toDorm, '') LIKE '%' || :keyword || '%' "
            + "OR operator LIKE '%' || :keyword || '%') "
            + "ORDER BY timestamp DESC, id DESC")
    LiveData<List<StayRecord>> observeAll(String action, String keyword);

    @Query("SELECT * FROM stay_records ORDER BY timestamp DESC, id DESC")
    List<StayRecord> getAll();
}
