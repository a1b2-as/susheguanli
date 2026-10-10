package com.ljx.susheguanli.student;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.ljx.susheguanli.R;
import com.ljx.susheguanli.common.AppExecutors;
import com.ljx.susheguanli.common.Event;
import com.ljx.susheguanli.data.entity.StudentWithDorm;

/**
 * 学生详情：显示信息，办理退宿，删除学生。
 */
public class StudentDetailViewModel extends AndroidViewModel {
    private final StudentRepository repository;
    /** 操作完成后的提示（字符串资源 id） */
    private final MutableLiveData<Event<Integer>> message = new MutableLiveData<>();
    private final MutableLiveData<Event<Boolean>> deleted = new MutableLiveData<>();
    private LiveData<StudentWithDorm> student;
    private long studentId;

    public StudentDetailViewModel(@NonNull Application application) {
        super(application);
        repository = new StudentRepository(application);
    }

    public void init(long studentId) {
        if (student == null) {
            this.studentId = studentId;
            student = repository.observeStudent(studentId);
        }
    }

    /** 学生被删除后值为 null */
    public LiveData<StudentWithDorm> student() {
        return student;
    }

    public LiveData<Event<Integer>> message() {
        return message;
    }

    public LiveData<Event<Boolean>> deleted() {
        return deleted;
    }

    public void checkOut() {
        AppExecutors.io().execute(() -> {
            if (repository.checkOut(studentId)) {
                message.postValue(new Event<>(R.string.msg_checked_out));
            }
        });
    }

    public void delete() {
        AppExecutors.io().execute(() -> {
            repository.delete(studentId);
            deleted.postValue(new Event<>(true));
        });
    }
}
