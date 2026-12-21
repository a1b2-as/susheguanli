package com.ljx.susheguanli.record;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MediatorLiveData;

import com.ljx.susheguanli.data.AppDatabase;
import com.ljx.susheguanli.data.dao.StayRecordDao;
import com.ljx.susheguanli.data.entity.StayRecord;

import java.util.List;

/**
 * 住宿变动记录列表：按动作类型与关键字筛选。
 */
public class StayRecordListViewModel extends AndroidViewModel {
    private final StayRecordDao dao;
    private final MediatorLiveData<List<StayRecord>> records = new MediatorLiveData<>();
    private LiveData<List<StayRecord>> currentQuery;
    private String action;
    private String keyword = "";

    public StayRecordListViewModel(@NonNull Application application) {
        super(application);
        dao = AppDatabase.get(application).stayRecordDao();
        reload();
    }

    public LiveData<List<StayRecord>> records() {
        return records;
    }

    public String action() {
        return action;
    }

    public boolean isFiltering() {
        return action != null || !keyword.isEmpty();
    }

    public void setAction(String action) {
        if (action == null ? this.action != null : !action.equals(this.action)) {
            this.action = action;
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

    private void reload() {
        if (currentQuery != null) {
            records.removeSource(currentQuery);
        }
        currentQuery = dao.observeAll(action, keyword);
        records.addSource(currentQuery, records::setValue);
    }
}
