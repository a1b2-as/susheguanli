package com.ljx.susheguanli.dorm;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.ljx.susheguanli.common.AppExecutors;
import com.ljx.susheguanli.common.Event;
import com.ljx.susheguanli.data.entity.Dorm;

import java.util.List;

/**
 * 批量生成宿舍。
 */
public class DormBatchViewModel extends AndroidViewModel {

    public static final class Outcome {
        public final boolean valid;
        public final DormBatchPlanner.Field field;
        public final int messageRes;
        public final int added;
        public final int skipped;

        static Outcome error(DormBatchPlanner.Field field, int messageRes) {
            return new Outcome(false, field, messageRes, 0, 0);
        }

        static Outcome done(int added, int skipped) {
            return new Outcome(true, null, 0, added, skipped);
        }

        private Outcome(boolean valid, DormBatchPlanner.Field field, int messageRes, int added, int skipped) {
            this.valid = valid;
            this.field = field;
            this.messageRes = messageRes;
            this.added = added;
            this.skipped = skipped;
        }
    }

    private final DormRepository repository;
    private final MutableLiveData<Boolean> saving = new MutableLiveData<>(false);
    private final MutableLiveData<Event<Outcome>> outcome = new MutableLiveData<>();

    public DormBatchViewModel(@NonNull Application application) {
        super(application);
        repository = new DormRepository(application);
    }

    public LiveData<List<String>> buildings() {
        return repository.observeBuildings();
    }

    public LiveData<Boolean> saving() {
        return saving;
    }

    public LiveData<Event<Outcome>> outcome() {
        return outcome;
    }

    public void generate(DormBatchPlanner.Form form) {
        DormBatchPlanner.Error error = DormBatchPlanner.validate(form);
        if (error != null) {
            outcome.setValue(new Event<>(Outcome.error(error.field, error.messageRes)));
            return;
        }
        List<Dorm> dorms = DormBatchPlanner.build(form);
        saving.setValue(true);
        AppExecutors.io().execute(() -> {
            DormRepository.BatchResult result = repository.addBatch(dorms);
            outcome.postValue(new Event<>(Outcome.done(result.added, result.skipped)));
            saving.postValue(false);
        });
    }
}
