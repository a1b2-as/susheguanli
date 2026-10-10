package com.ljx.susheguanli.dorm;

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
import com.ljx.susheguanli.student.BedAssignment;
import com.ljx.susheguanli.student.StudentRepository;

import java.util.List;

/**
 * 宿舍详情：宿舍信息 + 每个床位住了谁；给空床安排学生；删除宿舍。
 */
public class DormDetailViewModel extends AndroidViewModel {

    /** 给某个空床挑人时的候选学生（性别相符、还没分配宿舍） */
    public static final class Candidates {
        public final int bedNo;
        public final List<Student> students;

        Candidates(int bedNo, List<Student> students) {
            this.bedNo = bedNo;
            this.students = students;
        }
    }

    private final DormRepository repository;
    private final StudentRepository studentRepository;
    private final MediatorLiveData<List<Bed>> beds = new MediatorLiveData<>();
    private final MutableLiveData<Event<DormRepository.DeleteResult>> deleteResult = new MutableLiveData<>();
    private final MutableLiveData<Event<Candidates>> candidates = new MutableLiveData<>();
    private final MutableLiveData<Event<BedAssignment.Result>> assignResult = new MutableLiveData<>();
    private LiveData<DormWithOccupancy> dorm;
    private DormWithOccupancy lastDorm;
    private List<Student> lastResidents;
    private long dormId;

    public DormDetailViewModel(@NonNull Application application) {
        super(application);
        repository = new DormRepository(application);
        studentRepository = new StudentRepository(application);
    }

    /** 页面创建时调用一次 */
    public void init(long dormId) {
        if (dorm != null) {
            return;
        }
        this.dormId = dormId;
        dorm = repository.observeDorm(dormId);
        beds.addSource(dorm, d -> {
            lastDorm = d;
            rebuildBeds();
        });
        beds.addSource(repository.observeResidents(dormId), students -> {
            lastResidents = students;
            rebuildBeds();
        });
    }

    /** 宿舍被删除后值为 null */
    public LiveData<DormWithOccupancy> dorm() {
        return dorm;
    }

    public LiveData<List<Bed>> beds() {
        return beds;
    }

    public LiveData<Event<DormRepository.DeleteResult>> deleteResult() {
        return deleteResult;
    }

    public LiveData<Event<Candidates>> candidates() {
        return candidates;
    }

    public LiveData<Event<BedAssignment.Result>> assignResult() {
        return assignResult;
    }

    public void delete() {
        AppExecutors.io().execute(() ->
                deleteResult.postValue(new Event<>(repository.delete(dormId))));
    }

    /** 点了空床：查出可以安排进来的学生 */
    public void loadCandidates(int bedNo) {
        if (lastDorm == null) {
            return;
        }
        String gender = lastDorm.dorm.gender;
        AppExecutors.io().execute(() ->
                candidates.postValue(new Event<>(new Candidates(bedNo, studentRepository.unassigned(gender)))));
    }

    public void assign(long studentId, int bedNo) {
        AppExecutors.io().execute(() ->
                assignResult.postValue(new Event<>(studentRepository.assign(studentId, dormId, bedNo))));
    }

    private void rebuildBeds() {
        if (lastDorm != null) {
            beds.setValue(Bed.layout(lastDorm.dorm.capacity, lastResidents));
        }
    }
}
