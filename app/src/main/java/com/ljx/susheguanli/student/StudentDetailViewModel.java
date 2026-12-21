package com.ljx.susheguanli.student;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.ljx.susheguanli.R;
import com.ljx.susheguanli.common.AppExecutors;
import com.ljx.susheguanli.common.Event;
import com.ljx.susheguanli.data.entity.StayRecord;
import com.ljx.susheguanli.data.entity.StudentWithDorm;

import java.util.List;

/**
 * 学生详情：显示信息，互换床位，办理退宿，删除学生。
 */
public class StudentDetailViewModel extends AndroidViewModel {
    private final StudentRepository repository;
    /** 操作完成后的提示（字符串资源 id） */
    private final MutableLiveData<Event<Integer>> message = new MutableLiveData<>();
    private final MutableLiveData<Event<Boolean>> deleted = new MutableLiveData<>();
    private final MutableLiveData<Event<List<StudentWithDorm>>> swapCandidates = new MutableLiveData<>();
    private LiveData<StudentWithDorm> student;
    private LiveData<List<StayRecord>> stayRecords;
    private long studentId;

    public StudentDetailViewModel(@NonNull Application application) {
        super(application);
        repository = new StudentRepository(application);
    }

    public void init(long studentId) {
        if (student == null) {
            this.studentId = studentId;
            student = repository.observeStudent(studentId);
            stayRecords = repository.observeStayRecords(studentId);
        }
    }

    /** 学生被删除后值为 null */
    public LiveData<StudentWithDorm> student() {
        return student;
    }

    public LiveData<List<StayRecord>> stayRecords() {
        return stayRecords;
    }

    public LiveData<Event<Integer>> message() {
        return message;
    }

    public LiveData<Event<Boolean>> deleted() {
        return deleted;
    }

    public LiveData<Event<List<StudentWithDorm>>> swapCandidates() {
        return swapCandidates;
    }

    public void loadSwapCandidates(String gender) {
        AppExecutors.io().execute(() -> swapCandidates.postValue(
                new Event<>(repository.swapCandidates(gender, studentId))));
    }

    public void swapWith(long otherStudentId) {
        AppExecutors.io().execute(() -> {
            StudentRepository.SwapResult result = repository.swapBeds(studentId, otherStudentId);
            message.postValue(new Event<>(result == StudentRepository.SwapResult.OK
                    ? R.string.msg_swap_bed_ok
                    : R.string.err_swap_bed_failed));
        });
    }

    public void checkOut() {
        AppExecutors.io().execute(() -> {
            if (repository.checkOut(studentId)) {
                message.postValue(new Event<>(R.string.msg_checked_out));
            }
        });
    }

    public void archive(String newStatus) {
        AppExecutors.io().execute(() -> {
            if (repository.archive(studentId, newStatus)) {
                message.postValue(new Event<>(R.string.msg_student_archived));
            }
        });
    }

    public void restore() {
        AppExecutors.io().execute(() -> {
            if (repository.restore(studentId)) {
                message.postValue(new Event<>(R.string.msg_student_restored));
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
