package com.ljx.susheguanli.stats;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MediatorLiveData;

import com.ljx.susheguanli.data.AppDatabase;
import com.ljx.susheguanli.data.dao.StatsDao;
import com.ljx.susheguanli.data.entity.BedStats;
import com.ljx.susheguanli.data.entity.GenderCount;

import java.util.List;

/**
 * 把几个统计查询合并成一个 {@link StatsSummary}。任何一个查询结果变化，都会重新合并一次。
 */
public class StatsViewModel extends AndroidViewModel {
    private final MediatorLiveData<StatsSummary> summary = new MediatorLiveData<>();
    private List<BedStats> byBuilding;
    private List<BedStats> byGender;
    private List<GenderCount> unassigned;
    private Integer students;

    public StatsViewModel(@NonNull Application application) {
        super(application);
        StatsDao dao = AppDatabase.get(application).statsDao();
        summary.addSource(dao.byBuilding(), v -> {
            byBuilding = v;
            combine();
        });
        summary.addSource(dao.byDormGender(), v -> {
            byGender = v;
            combine();
        });
        summary.addSource(dao.unassignedByGender(), v -> {
            unassigned = v;
            combine();
        });
        summary.addSource(dao.studentCount(), v -> {
            students = v;
            combine();
        });
    }

    public LiveData<StatsSummary> summary() {
        return summary;
    }

    /** 四个查询都有结果后才输出，避免页面先闪一下不完整的数字 */
    private void combine() {
        if (byBuilding != null && byGender != null && unassigned != null && students != null) {
            summary.setValue(new StatsSummary(byBuilding, byGender, unassigned, students));
        }
    }
}
