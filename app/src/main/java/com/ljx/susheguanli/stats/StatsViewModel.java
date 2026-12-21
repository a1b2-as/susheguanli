package com.ljx.susheguanli.stats;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MediatorLiveData;
import androidx.lifecycle.MutableLiveData;

import com.ljx.susheguanli.common.AppExecutors;
import com.ljx.susheguanli.common.Event;
import com.ljx.susheguanli.data.AppDatabase;
import com.ljx.susheguanli.data.dao.StatsDao;
import com.ljx.susheguanli.data.dao.StudentDao;
import com.ljx.susheguanli.data.entity.BedStats;
import com.ljx.susheguanli.data.entity.GenderCount;
import com.ljx.susheguanli.data.entity.StudentWithDorm;

import java.util.List;

/**
 * 把几个统计查询合并成一个 {@link StatsSummary}。任何一个查询结果变化，都会重新合并一次。
 */
public class StatsViewModel extends AndroidViewModel {
    public static final class ExportPayload {
        public final int count;
        public final String csv;

        ExportPayload(int count, String csv) {
            this.count = count;
            this.csv = csv;
        }
    }

    private final StudentDao studentDao;
    private final LiveData<Integer> openRepairCount;
    private final MediatorLiveData<StatsSummary> summary = new MediatorLiveData<>();
    private final MutableLiveData<Event<ExportPayload>> exportPayload = new MutableLiveData<>();
    private List<BedStats> byBuilding;
    private List<BedStats> byGender;
    private List<GenderCount> unassigned;
    private Integer students;

    public StatsViewModel(@NonNull Application application) {
        super(application);
        AppDatabase db = AppDatabase.get(application);
        StatsDao dao = db.statsDao();
        studentDao = db.studentDao();
        openRepairCount = db.repairTicketDao().observeOpenCount();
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

    public LiveData<Integer> openRepairCount() {
        return openRepairCount;
    }

    public LiveData<Event<ExportPayload>> exportPayload() {
        return exportPayload;
    }

    public void requestExportCsv() {
        AppExecutors.io().execute(() -> {
            List<StudentWithDorm> rows = studentDao.checkedInForExport();
            exportPayload.postValue(new Event<>(new ExportPayload(rows.size(), CheckInCsvExporter.format(rows))));
        });
    }

    /** 四个查询都有结果后才输出，避免页面先闪一下不完整的数字 */
    private void combine() {
        if (byBuilding != null && byGender != null && unassigned != null && students != null) {
            summary.setValue(new StatsSummary(byBuilding, byGender, unassigned, students));
        }
    }
}
