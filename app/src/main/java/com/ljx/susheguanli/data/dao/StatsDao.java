package com.ljx.susheguanli.data.dao;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Query;

import com.ljx.susheguanli.data.entity.BedStats;
import com.ljx.susheguanli.data.entity.GenderCount;

import java.util.List;

/**
 * 统计页用的汇总查询。都返回 LiveData，宿舍或学生有变化时自动刷新。
 */
@Dao
public interface StatsDao {

    /** 按楼栋汇总床位和入住 */
    @Query("SELECT d.building AS `key`, COUNT(*) AS dormCount, SUM(d.capacity) AS beds, "
            + "SUM((SELECT COUNT(*) FROM students s WHERE s.dormId = d.id)) AS occupied "
            + "FROM dorms d GROUP BY d.building ORDER BY d.building")
    LiveData<List<BedStats>> byBuilding();

    /** 按男寝 / 女寝汇总床位和入住 */
    @Query("SELECT d.gender AS `key`, COUNT(*) AS dormCount, SUM(d.capacity) AS beds, "
            + "SUM((SELECT COUNT(*) FROM students s WHERE s.dormId = d.id)) AS occupied "
            + "FROM dorms d GROUP BY d.gender ORDER BY d.gender")
    LiveData<List<BedStats>> byDormGender();

    /** 还没分配宿舍的在校学生，按性别分 */
    @Query("SELECT gender, COUNT(*) AS count FROM students WHERE status = 'ACTIVE' AND dormId IS NULL GROUP BY gender")
    LiveData<List<GenderCount>> unassignedByGender();

    @Query("SELECT COUNT(*) FROM students WHERE status = 'ACTIVE'")
    LiveData<Integer> studentCount();
}
