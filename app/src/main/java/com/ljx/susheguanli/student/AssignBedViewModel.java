package com.ljx.susheguanli.student;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MediatorLiveData;
import androidx.lifecycle.MutableLiveData;

import com.ljx.susheguanli.common.AppExecutors;
import com.ljx.susheguanli.common.Event;
import com.ljx.susheguanli.data.entity.DormWithOccupancy;
import com.ljx.susheguanli.data.entity.Student;

import java.util.List;

/**
 * 为学生选择宿舍和床位（入住或调宿）。
 */
public class AssignBedViewModel extends AndroidViewModel {

    /** 某间宿舍的空床，供页面弹出选择框 */
    public static final class BedChoice {
        public final DormWithOccupancy dorm;
        public final List<Integer> emptyBeds;

        BedChoice(DormWithOccupancy dorm, List<Integer> emptyBeds) {
            this.dorm = dorm;
            this.emptyBeds = emptyBeds;
        }
    }

    private final StudentRepository repository;
    private final MutableLiveData<Student> student = new MutableLiveData<>();
    private final MediatorLiveData<List<DormWithOccupancy>> dorms = new MediatorLiveData<>();
    private final MutableLiveData<Event<BedChoice>> bedChoice = new MutableLiveData<>();
    private final MutableLiveData<Event<BedAssignment.Result>> result = new MutableLiveData<>();
    private long studentId;
    private boolean initialized;

    public AssignBedViewModel(@NonNull Application application) {
        super(application);
        repository = new StudentRepository(application);
    }

    public void init(long studentId) {
        if (initialized) {
            return;
        }
        initialized = true;
        this.studentId = studentId;
        AppExecutors.io().execute(() -> {
            Student s = repository.getStudent(studentId);
            student.postValue(s);
        });
        // 学生读出来后，再按性别列出有空床的宿舍
        dorms.addSource(student, s -> {
            if (s != null) {
                dorms.addSource(repository.observeAvailableDorms(s.gender), dorms::setValue);
            }
        });
    }

    /** 读不到（已被删除）时为 null */
    public LiveData<Student> student() {
        return student;
    }

    public LiveData<List<DormWithOccupancy>> dorms() {
        return dorms;
    }

    public LiveData<Event<BedChoice>> bedChoice() {
        return bedChoice;
    }

    public LiveData<Event<BedAssignment.Result>> result() {
        return result;
    }

    /** 点了某间宿舍：查出空床号，交给页面让用户选 */
    public void pickDorm(DormWithOccupancy dorm) {
        AppExecutors.io().execute(() -> {
            List<Integer> empty = BedAssignment.emptyBeds(dorm.dorm.capacity, repository.occupiedBeds(dorm.dorm.id));
            bedChoice.postValue(new Event<>(new BedChoice(dorm, empty)));
        });
    }

    public void assign(long dormId, int bedNo) {
        AppExecutors.io().execute(() ->
                result.postValue(new Event<>(repository.assign(studentId, dormId, bedNo))));
    }
}
