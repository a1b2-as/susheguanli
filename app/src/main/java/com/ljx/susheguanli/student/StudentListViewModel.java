package com.ljx.susheguanli.student;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MediatorLiveData;
import androidx.lifecycle.MutableLiveData;

import com.ljx.susheguanli.common.AppExecutors;
import com.ljx.susheguanli.common.Event;
import com.ljx.susheguanli.data.dao.StudentDao;
import com.ljx.susheguanli.data.entity.StudentWithDorm;
import com.ljx.susheguanli.stats.CheckInCsvExporter;

import java.util.List;

/**
 * 学生列表：按入住状态筛选和关键字搜索。
 */
public class StudentListViewModel extends AndroidViewModel {
    private final StudentRepository repository;
    private final MediatorLiveData<List<StudentWithDorm>> students = new MediatorLiveData<>();
    private final MutableLiveData<Event<AutoAssignPlanner.Plan>> autoAssignPlan = new MutableLiveData<>();
    private final MutableLiveData<Event<StudentRepository.AutoAssignResult>> autoAssignResult = new MutableLiveData<>();
    private final MutableLiveData<Event<BatchOutcome>> batchOutcome = new MutableLiveData<>();
    private final MutableLiveData<Event<ExportPayload>> exportPayload = new MutableLiveData<>();
    private LiveData<List<StudentWithDorm>> currentQuery;

    public static final class BatchOutcome {
        public static final int TYPE_CHECK_OUT = 0;
        public static final int TYPE_ARCHIVE = 1;
        public static final int TYPE_DELETE = 2;

        public final int type;
        public final int count;

        BatchOutcome(int type, int count) {
            this.type = type;
            this.count = count;
        }
    }

    public static final class ExportPayload {
        public final int count;
        public final String csv;

        ExportPayload(int count, String csv) {
            this.count = count;
            this.csv = csv;
        }
    }

    private int status = StudentDao.STATUS_ALL;
    /** null 表示全部性别 */
    private String gender;
    private String keyword = "";

    public StudentListViewModel(@NonNull Application application) {
        super(application);
        repository = new StudentRepository(application);
        reload();
    }

    public LiveData<List<StudentWithDorm>> students() {
        return students;
    }

    public LiveData<Event<AutoAssignPlanner.Plan>> autoAssignPlan() {
        return autoAssignPlan;
    }

    public LiveData<Event<StudentRepository.AutoAssignResult>> autoAssignResult() {
        return autoAssignResult;
    }

    public LiveData<Event<BatchOutcome>> batchOutcome() {
        return batchOutcome;
    }

    public LiveData<Event<ExportPayload>> exportPayload() {
        return exportPayload;
    }

    public void requestExportCsv() {
        AppExecutors.io().execute(() -> {
            List<StudentWithDorm> rows = repository.checkedInForExport();
            exportPayload.postValue(new Event<>(new ExportPayload(rows.size(), CheckInCsvExporter.format(rows))));
        });
    }

    public void checkOutBatch(List<Long> ids) {
        AppExecutors.io().execute(() -> {
            int count = repository.checkOutBatch(ids);
            batchOutcome.postValue(new Event<>(new BatchOutcome(BatchOutcome.TYPE_CHECK_OUT, count)));
        });
    }

    public void archiveBatch(List<Long> ids, String status) {
        AppExecutors.io().execute(() -> {
            int count = repository.archiveBatch(ids, status);
            batchOutcome.postValue(new Event<>(new BatchOutcome(BatchOutcome.TYPE_ARCHIVE, count)));
        });
    }

    public void deleteBatch(List<Long> ids) {
        AppExecutors.io().execute(() -> {
            int count = repository.deleteBatch(ids);
            batchOutcome.postValue(new Event<>(new BatchOutcome(BatchOutcome.TYPE_DELETE, count)));
        });
    }

    public void requestAutoAssignPreview() {
        AppExecutors.io().execute(() -> autoAssignPlan.postValue(new Event<>(repository.previewAutoAssign())));
    }

    public void confirmAutoAssign() {
        AppExecutors.io().execute(() -> autoAssignResult.postValue(new Event<>(repository.applyAutoAssign())));
    }

    public int status() {
        return status;
    }

    public String gender() {
        return gender;
    }

    public boolean isFiltering() {
        return status != StudentDao.STATUS_ALL || gender != null || !keyword.isEmpty();
    }

    public void setStatus(int status) {
        if (status != this.status) {
            this.status = status;
            reload();
        }
    }

    public void setGender(String gender) {
        if (gender == null ? this.gender != null : !gender.equals(this.gender)) {
            this.gender = gender;
            reload();
        }
    }

    public void setKeyword(String keyword) {
        String k = keyword == null ? "" : keyword.trim();
        if (!k.equals(this.keyword)) {
            this.keyword = k;
            reload();
        }
    }

    private void reload() {
        if (currentQuery != null) {
            students.removeSource(currentQuery);
        }
        currentQuery = repository.observeList(status, gender, keyword);
        students.addSource(currentQuery, students::setValue);
    }
}
