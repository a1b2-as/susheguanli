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

import java.util.List;

/**
 * 学生列表：按入住状态筛选和关键字搜索。
 */
public class StudentListViewModel extends AndroidViewModel {
    private final StudentRepository repository;
    private final MediatorLiveData<List<StudentWithDorm>> students = new MediatorLiveData<>();
    private final MutableLiveData<Event<AutoAssignPlanner.Plan>> autoAssignPlan = new MutableLiveData<>();
    private final MutableLiveData<Event<StudentRepository.AutoAssignResult>> autoAssignResult = new MutableLiveData<>();
    private LiveData<List<StudentWithDorm>> currentQuery;
    private int status = StudentDao.STATUS_ALL;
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

    public void requestAutoAssignPreview() {
        AppExecutors.io().execute(() -> autoAssignPlan.postValue(new Event<>(repository.previewAutoAssign())));
    }

    public void confirmAutoAssign() {
        AppExecutors.io().execute(() -> autoAssignResult.postValue(new Event<>(repository.applyAutoAssign())));
    }

    public int status() {
        return status;
    }

    public boolean isFiltering() {
        return status != StudentDao.STATUS_ALL || !keyword.isEmpty();
    }

    public void setStatus(int status) {
        if (status != this.status) {
            this.status = status;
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
        currentQuery = repository.observeList(status, keyword);
        students.addSource(currentQuery, students::setValue);
    }
}
