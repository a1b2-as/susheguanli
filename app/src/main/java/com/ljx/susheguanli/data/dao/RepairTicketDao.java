package com.ljx.susheguanli.data.dao;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;
import androidx.room.Update;

import com.ljx.susheguanli.data.entity.RepairTicket;

import java.util.List;

@Dao
public interface RepairTicketDao {
    @Insert
    long insert(RepairTicket ticket);

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void insertAllRaw(List<RepairTicket> tickets);

    @Update
    int update(RepairTicket ticket);

    @Query("DELETE FROM repair_tickets")
    void deleteAll();

    @Query("SELECT * FROM repair_tickets WHERE id = :id")
    RepairTicket getById(long id);

    @Query("SELECT * FROM repair_tickets ORDER BY createdAt DESC, id DESC")
    List<RepairTicket> getAll();

    @Query("SELECT COUNT(*) FROM repair_tickets")
    LiveData<Integer> observeCount();

    @Query("SELECT COUNT(*) FROM repair_tickets WHERE status IN ('PENDING', 'IN_PROGRESS')")
    LiveData<Integer> observeOpenCount();

    @Query("SELECT * FROM repair_tickets "
            + "WHERE (:status IS NULL OR status = :status) "
            + "AND (dormName LIKE '%' || :keyword || '%' OR category LIKE '%' || :keyword || '%' "
            + "OR description LIKE '%' || :keyword || '%' OR IFNULL(reporter, '') LIKE '%' || :keyword || '%') "
            + "ORDER BY CASE status WHEN 'PENDING' THEN 0 WHEN 'IN_PROGRESS' THEN 1 WHEN 'COMPLETED' THEN 2 ELSE 3 END, "
            + "CASE priority WHEN 'URGENT' THEN 0 ELSE 1 END, createdAt DESC, id DESC")
    LiveData<List<RepairTicket>> observeList(String status, String keyword);
}
