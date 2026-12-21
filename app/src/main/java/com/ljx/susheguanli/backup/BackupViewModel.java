package com.ljx.susheguanli.backup;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.ljx.susheguanli.common.AppExecutors;
import com.ljx.susheguanli.common.Event;
import com.ljx.susheguanli.data.AppDatabase;

/**
 * 整库备份与恢复。
 */
public class BackupViewModel extends AndroidViewModel {
    private final DatabaseBackupRepository repository;
    private final MutableLiveData<Boolean> busy = new MutableLiveData<>(false);
    private final MutableLiveData<Event<DatabaseBackupRepository.ExportResult>> exportReady = new MutableLiveData<>();
    private final MutableLiveData<Event<String>> error = new MutableLiveData<>();
    private final MutableLiveData<Event<DatabaseBackupRepository.Snapshot>> restoreDone = new MutableLiveData<>();

    public BackupViewModel(@NonNull Application application) {
        super(application);
        repository = new DatabaseBackupRepository(AppDatabase.get(application));
    }

    public LiveData<Integer> dormCount() {
        return repository.observeDormCount();
    }

    public LiveData<Integer> studentCount() {
        return repository.observeStudentCount();
    }

    public LiveData<Integer> recordCount() {
        return repository.observeRecordCount();
    }

    public LiveData<Integer> repairCount() {
        return repository.observeRepairCount();
    }

    public LiveData<Integer> inspectionCount() {
        return repository.observeInspectionCount();
    }

    public LiveData<Boolean> busy() {
        return busy;
    }

    public LiveData<Event<DatabaseBackupRepository.ExportResult>> exportReady() {
        return exportReady;
    }

    public LiveData<Event<String>> error() {
        return error;
    }

    public LiveData<Event<DatabaseBackupRepository.Snapshot>> restoreDone() {
        return restoreDone;
    }

    public void prepareExport() {
        busy.setValue(true);
        AppExecutors.io().execute(() -> {
            try {
                exportReady.postValue(new Event<>(repository.exportBackup()));
            } catch (Exception e) {
                error.postValue(new Event<>("生成备份失败：" + e.getMessage()));
            } finally {
                busy.postValue(false);
            }
        });
    }

    public void restore(DatabaseBackupRepository.Snapshot snapshot) {
        busy.setValue(true);
        AppExecutors.io().execute(() -> {
            try {
                repository.restoreBackup(snapshot);
                restoreDone.postValue(new Event<>(snapshot));
            } catch (Exception e) {
                error.postValue(new Event<>("恢复失败，数据未改动：" + e.getMessage()));
            } finally {
                busy.postValue(false);
            }
        });
    }
}
