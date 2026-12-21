package com.ljx.susheguanli.inspection;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MediatorLiveData;
import androidx.lifecycle.MutableLiveData;

import com.ljx.susheguanli.R;
import com.ljx.susheguanli.auth.SessionManager;
import com.ljx.susheguanli.common.AppExecutors;
import com.ljx.susheguanli.common.Event;
import com.ljx.susheguanli.data.AppDatabase;
import com.ljx.susheguanli.data.dao.DormDao;
import com.ljx.susheguanli.data.dao.DormInspectionDao;
import com.ljx.susheguanli.data.entity.Dorm;
import com.ljx.susheguanli.data.entity.DormInspection;

import java.util.List;

/**
 * 卫生检查与晚归/违纪记录列表与新增/删除。
 */
public class InspectionListViewModel extends AndroidViewModel {
    private final DormInspectionDao inspectionDao;
    private final DormDao dormDao;
    private final SessionManager session;
    private final MediatorLiveData<List<DormInspection>> records = new MediatorLiveData<>();
    private final MutableLiveData<Event<List<Dorm>>> dormsForCreate = new MutableLiveData<>();
    private final MutableLiveData<Event<Integer>> message = new MutableLiveData<>();
    private LiveData<List<DormInspection>> currentQuery;
    private String type;
    private String keyword = "";

    public InspectionListViewModel(@NonNull Application application) {
        super(application);
        AppDatabase db = AppDatabase.get(application);
        inspectionDao = db.dormInspectionDao();
        dormDao = db.dormDao();
        session = new SessionManager(application);
        reload();
    }

    public SessionManager session() {
        return session;
    }

    public LiveData<List<DormInspection>> records() {
        return records;
    }

    public LiveData<Event<List<Dorm>>> dormsForCreate() {
        return dormsForCreate;
    }

    public LiveData<Event<Integer>> message() {
        return message;
    }

    public String type() {
        return type;
    }

    public boolean isFiltering() {
        return type != null || !keyword.isEmpty();
    }

    public void setType(String type) {
        if (type == null ? this.type != null : !type.equals(this.type)) {
            this.type = type;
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

    public void loadDormsForCreate() {
        AppExecutors.io().execute(() -> dormsForCreate.postValue(new Event<>(dormDao.getAll())));
    }

    public void addRecord(Dorm dorm, String type, String scoreText,
                          String studentNo, String studentName, String note) {
        if (dorm == null) {
            return;
        }
        if (!session.canManageBuilding(dorm.building)) {
            message.setValue(new Event<>(R.string.err_no_building_permission));
            return;
        }
        Integer score = null;
        if (DormInspection.TYPE_HYGIENE.equals(type)) {
            try {
                score = Integer.parseInt(scoreText.trim());
            } catch (NumberFormatException e) {
                message.setValue(new Event<>(R.string.err_inspection_score));
                return;
            }
            if (score < 0 || score > 100) {
                message.setValue(new Event<>(R.string.err_inspection_score));
                return;
            }
        }
        final Integer finalScore = score;
        AppExecutors.io().execute(() -> {
            DormInspection item = new DormInspection();
            item.dormId = dorm.id;
            item.building = dorm.building;
            item.dormName = dorm.displayName();
            item.type = type;
            item.score = finalScore;
            item.studentNo = blankToNull(studentNo);
            item.studentName = blankToNull(studentName);
            item.note = blankToNull(note);
            item.inspector = session.username();
            item.checkedAt = System.currentTimeMillis();
            inspectionDao.insert(item);
            message.postValue(new Event<>(R.string.msg_inspection_added));
        });
    }

    public void deleteRecord(DormInspection item) {
        AppExecutors.io().execute(() -> {
            if (!session.canManageBuilding(item.building)) {
                message.postValue(new Event<>(R.string.err_no_building_permission));
                return;
            }
            inspectionDao.delete(item);
            message.postValue(new Event<>(R.string.msg_inspection_deleted));
        });
    }

    private static String blankToNull(String s) {
        if (s == null) {
            return null;
        }
        String t = s.trim();
        return t.isEmpty() ? null : t;
    }

    private void reload() {
        if (currentQuery != null) {
            records.removeSource(currentQuery);
        }
        currentQuery = inspectionDao.observeList(type, keyword);
        records.addSource(currentQuery, records::setValue);
    }
}
