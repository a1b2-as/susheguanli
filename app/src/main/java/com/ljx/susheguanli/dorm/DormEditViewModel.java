package com.ljx.susheguanli.dorm;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.ljx.susheguanli.R;
import com.ljx.susheguanli.common.AppExecutors;
import com.ljx.susheguanli.common.Event;
import com.ljx.susheguanli.data.entity.Dorm;

import java.util.List;

/**
 * 新增 / 编辑宿舍。dormId 为 0 表示新增。
 */
public class DormEditViewModel extends AndroidViewModel {

    /** 保存的结果：成功，或者某个输入框的错误 */
    public static final class SaveOutcome {
        public final boolean success;
        /** 出错的输入框；为 null 时错误用 Toast 提示 */
        public final DormValidator.Field field;
        public final int messageRes;

        SaveOutcome(boolean success, DormValidator.Field field, int messageRes) {
            this.success = success;
            this.field = field;
            this.messageRes = messageRes;
        }
    }

    private final DormRepository repository;
    private final MutableLiveData<Dorm> loaded = new MutableLiveData<>();
    private final MutableLiveData<Boolean> saving = new MutableLiveData<>(false);
    private final MutableLiveData<Event<SaveOutcome>> outcome = new MutableLiveData<>();
    private long dormId;
    private boolean initialized;

    public DormEditViewModel(@NonNull Application application) {
        super(application);
        repository = new DormRepository(application);
    }

    public void init(long dormId) {
        if (initialized) {
            return;
        }
        initialized = true;
        this.dormId = dormId;
        if (dormId != 0) {
            AppExecutors.io().execute(() -> loaded.postValue(repository.getDorm(dormId)));
        }
    }

    public boolean isEditing() {
        return dormId != 0;
    }

    /** 编辑时读出的原数据，用来填表单 */
    public LiveData<Dorm> loaded() {
        return loaded;
    }

    /** 楼栋输入框的候选项 */
    public LiveData<List<String>> buildings() {
        return repository.observeBuildings();
    }

    public LiveData<Boolean> saving() {
        return saving;
    }

    public LiveData<Event<SaveOutcome>> outcome() {
        return outcome;
    }

    public void save(DormValidator.Form form) {
        // 先做不需要查数据库的校验，立即提示
        DormValidator.Error error = DormValidator.validate(form, null);
        if (error != null) {
            outcome.setValue(new Event<>(new SaveOutcome(false, error.field, error.messageRes)));
            return;
        }
        saving.setValue(true);
        AppExecutors.io().execute(() -> {
            outcome.postValue(new Event<>(saveInBackground(form)));
            saving.postValue(false);
        });
    }

    private SaveOutcome saveInBackground(DormValidator.Form form) {
        Dorm dorm;
        if (dormId == 0) {
            dorm = new Dorm();
        } else {
            dorm = repository.getDorm(dormId);
            if (dorm == null) {
                return new SaveOutcome(false, null, R.string.err_dorm_missing);
            }
            DormValidator.Error error = DormValidator.validate(form, repository.currentState(dorm));
            if (error != null) {
                return new SaveOutcome(false, error.field, error.messageRes);
            }
        }
        dorm.building = form.building;
        dorm.roomNo = form.roomNo;
        dorm.floor = DormValidator.resolveFloor(form.floor, form.roomNo);
        dorm.capacity = Integer.parseInt(form.capacity.trim());
        dorm.gender = form.gender;
        dorm.status = form.status == null ? Dorm.STATUS_ACTIVE : form.status;
        dorm.note = form.note.isEmpty() ? null : form.note;

        if (repository.save(dorm) == DormRepository.SaveResult.DUPLICATE_ROOM) {
            return new SaveOutcome(false, DormValidator.Field.ROOM_NO, R.string.err_room_duplicate);
        }
        return new SaveOutcome(true, null, isEditing() ? R.string.msg_dorm_updated : R.string.msg_dorm_added);
    }
}
