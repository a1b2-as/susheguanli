package com.ljx.susheguanli.student;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.ljx.susheguanli.common.AppExecutors;
import com.ljx.susheguanli.common.Event;

import java.util.ArrayList;
import java.util.List;

/**
 * 批量导入学生。
 */
public class StudentImportViewModel extends AndroidViewModel {

    public static final class Report {
        public final int added;
        public final int updated;
        public final List<StudentImportParser.Issue> skipped;
        public final List<StudentImportParser.Issue> errors;

        Report(int added, int updated, List<StudentImportParser.Issue> skipped, List<StudentImportParser.Issue> errors) {
            this.added = added;
            this.updated = updated;
            this.skipped = skipped;
            this.errors = errors;
        }
    }

    private final StudentRepository repository;
    private final MutableLiveData<Boolean> importing = new MutableLiveData<>(false);
    private final MutableLiveData<Event<Report>> report = new MutableLiveData<>();

    public StudentImportViewModel(@NonNull Application application) {
        super(application);
        repository = new StudentRepository(application);
    }

    public LiveData<Boolean> importing() {
        return importing;
    }

    public LiveData<Event<Report>> report() {
        return report;
    }

    public void importText(String text, boolean overwrite) {
        importing.setValue(true);
        AppExecutors.io().execute(() -> {
            StudentImportParser.ParseResult parsed = StudentImportParser.parse(text);
            List<StudentImportParser.Issue> allSkipped = new ArrayList<>(parsed.skipped);
            int added = 0;
            int updated = 0;
            if (!parsed.validRows.isEmpty()) {
                StudentRepository.ImportResult dbResult = repository.importBatch(parsed.validRows, overwrite);
                added = dbResult.added;
                updated = dbResult.updated;
                allSkipped.addAll(dbResult.skipped);
            }
            report.postValue(new Event<>(new Report(added, updated, allSkipped, parsed.errors)));
            importing.postValue(false);
        });
    }
}
