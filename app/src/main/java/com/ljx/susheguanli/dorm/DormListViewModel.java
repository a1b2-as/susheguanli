package com.ljx.susheguanli.dorm;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MediatorLiveData;

import com.ljx.susheguanli.data.entity.DormWithOccupancy;

import java.util.List;

/**
 * 宿舍列表：按楼栋筛选和关键字搜索。筛选条件一变就换一个数据库查询，列表自动刷新。
 */
public class DormListViewModel extends AndroidViewModel {
    private final DormRepository repository;
    private final MediatorLiveData<List<DormWithOccupancy>> dorms = new MediatorLiveData<>();
    private LiveData<List<DormWithOccupancy>> currentQuery;

    /** null 表示全部楼栋 */
    private String building;
    /** null 表示全部性别 */
    private String gender;
    private boolean onlyVacant;
    private String keyword = "";

    public DormListViewModel(@NonNull Application application) {
        super(application);
        repository = new DormRepository(application);
        reload();
    }

    public LiveData<List<DormWithOccupancy>> dorms() {
        return dorms;
    }

    public LiveData<List<String>> buildings() {
        return repository.observeBuildings();
    }

    public String building() {
        return building;
    }

    public String gender() {
        return gender;
    }

    public boolean onlyVacant() {
        return onlyVacant;
    }

    public boolean isFiltering() {
        return building != null || gender != null || onlyVacant || !keyword.isEmpty();
    }

    public void setBuilding(String building) {
        if (building == null ? this.building != null : !building.equals(this.building)) {
            this.building = building;
            reload();
        }
    }

    public void setGender(String gender) {
        if (gender == null ? this.gender != null : !gender.equals(this.gender)) {
            this.gender = gender;
            reload();
        }
    }

    public void setOnlyVacant(boolean onlyVacant) {
        if (this.onlyVacant != onlyVacant) {
            this.onlyVacant = onlyVacant;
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
            dorms.removeSource(currentQuery);
        }
        currentQuery = repository.observeDorms(building, gender, onlyVacant, keyword);
        dorms.addSource(currentQuery, dorms::setValue);
    }
}
