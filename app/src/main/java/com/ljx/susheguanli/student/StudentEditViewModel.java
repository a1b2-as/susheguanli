package com.ljx.susheguanli.student;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.ljx.susheguanli.R;
import com.ljx.susheguanli.common.AppExecutors;
import com.ljx.susheguanli.common.Event;
import com.ljx.susheguanli.data.entity.Student;

/**
 * 新增 / 编辑学生的基本信息。studentId 为 0 表示新增。
 */
public class StudentEditViewModel extends AndroidViewModel {

    public static final class SaveOutcome {
        public final boolean success;
        /** 出错的输入框；为 null 时用 Toast 提示 */
        public final StudentValidator.Field field;
        public final int messageRes;
        /** 新增成功时是新学生的 id */
        public final long studentId;

        SaveOutcome(boolean success, StudentValidator.Field field, int messageRes, long studentId) {
            this.success = success;
            this.field = field;
            this.messageRes = messageRes;
            this.studentId = studentId;
        }
    }

    private final StudentRepository repository;
    private final MutableLiveData<Student> loaded = new MutableLiveData<>();
    private final MutableLiveData<Boolean> saving = new MutableLiveData<>(false);
    private final MutableLiveData<Event<SaveOutcome>> outcome = new MutableLiveData<>();
    private long studentId;
    private boolean initialized;

    public StudentEditViewModel(@NonNull Application application) {
        super(application);
        repository = new StudentRepository(application);
    }

    public void init(long studentId) {
        if (initialized) {
            return;
        }
        initialized = true;
        this.studentId = studentId;
        if (studentId != 0) {
            AppExecutors.io().execute(() -> loaded.postValue(repository.getStudent(studentId)));
        }
    }

    public boolean isEditing() {
        return studentId != 0;
    }

    public LiveData<Student> loaded() {
        return loaded;
    }

    public LiveData<Boolean> saving() {
        return saving;
    }

    public LiveData<Event<SaveOutcome>> outcome() {
        return outcome;
    }

    public void save(StudentValidator.Form form) {
        StudentValidator.Error error = StudentValidator.validate(form);
        if (error != null) {
            outcome.setValue(new Event<>(new SaveOutcome(false, error.field, error.messageRes, 0)));
            return;
        }
        Student student = new Student();
        student.id = studentId;
        student.studentNo = form.studentNo;
        student.name = form.name;
        student.gender = form.gender;
        student.college = form.college.isEmpty() ? null : form.college;
        student.grade = form.grade.isEmpty() ? null : form.grade;
        student.className = form.className.isEmpty() ? null : form.className;
        student.counselor = form.counselor.isEmpty() ? null : form.counselor;
        student.phone = form.phone.isEmpty() ? null : form.phone;

        saving.setValue(true);
        AppExecutors.io().execute(() -> {
            StudentRepository.SaveResult result = repository.save(student);
            SaveOutcome o;
            switch (result) {
                case OK:
                    o = new SaveOutcome(true, null,
                            isEditing() ? R.string.msg_student_updated : R.string.msg_student_added, student.id);
                    break;
                case DUPLICATE_NO:
                    o = new SaveOutcome(false, StudentValidator.Field.STUDENT_NO, R.string.err_student_no_duplicate, 0);
                    break;
                case GENDER_LOCKED:
                    o = new SaveOutcome(false, StudentValidator.Field.GENDER, R.string.err_student_gender_locked, 0);
                    break;
                default:
                    o = new SaveOutcome(false, null, R.string.err_student_missing, 0);
                    break;
            }
            outcome.postValue(new Event<>(o));
            saving.postValue(false);
        });
    }
}
