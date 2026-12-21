package com.ljx.susheguanli.repair;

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
import com.ljx.susheguanli.data.dao.RepairTicketDao;
import com.ljx.susheguanli.data.entity.Dorm;
import com.ljx.susheguanli.data.entity.RepairTicket;

import java.util.List;

/**
 * 报修工单列表与状态流转。
 */
public class RepairListViewModel extends AndroidViewModel {
    private final RepairTicketDao repairDao;
    private final DormDao dormDao;
    private final SessionManager session;
    private final MediatorLiveData<List<RepairTicket>> tickets = new MediatorLiveData<>();
    private final MutableLiveData<Event<List<Dorm>>> dormsForCreate = new MutableLiveData<>();
    private final MutableLiveData<Event<Integer>> message = new MutableLiveData<>();
    private LiveData<List<RepairTicket>> currentQuery;
    private String status;
    private String keyword = "";

    public RepairListViewModel(@NonNull Application application) {
        super(application);
        AppDatabase db = AppDatabase.get(application);
        repairDao = db.repairTicketDao();
        dormDao = db.dormDao();
        session = new SessionManager(application);
        reload();
    }

    public SessionManager session() {
        return session;
    }

    public LiveData<List<RepairTicket>> tickets() {
        return tickets;
    }

    public LiveData<Event<List<Dorm>>> dormsForCreate() {
        return dormsForCreate;
    }

    public LiveData<Event<Integer>> message() {
        return message;
    }

    public String status() {
        return status;
    }

    public boolean isFiltering() {
        return status != null || !keyword.isEmpty();
    }

    public void setStatus(String status) {
        if (status == null ? this.status != null : !status.equals(this.status)) {
            this.status = status;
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

    public void createTicket(Dorm dorm, String category, String priority,
                             String description, String reporter, String phone) {
        if (dorm == null || description == null || description.trim().isEmpty()) {
            message.setValue(new Event<>(R.string.err_repair_desc_empty));
            return;
        }
        AppExecutors.io().execute(() -> {
            RepairTicket t = new RepairTicket();
            t.dormId = dorm.id;
            t.building = dorm.building;
            t.dormName = dorm.displayName();
            t.category = category;
            t.priority = priority;
            t.description = description.trim();
            t.reporter = reporter == null || reporter.trim().isEmpty() ? null : reporter.trim();
            t.phone = phone == null || phone.trim().isEmpty() ? null : phone.trim();
            t.status = RepairTicket.STATUS_PENDING;
            t.createdAt = System.currentTimeMillis();
            repairDao.insert(t);
            message.postValue(new Event<>(R.string.msg_repair_created));
        });
    }

    public void transitionTicket(long ticketId, String newStatus, String handleNote) {
        AppExecutors.io().execute(() -> {
            RepairTicket t = repairDao.getById(ticketId);
            if (t == null) {
                message.postValue(new Event<>(R.string.err_repair_missing));
                return;
            }
            if (!session.canManageBuilding(t.building)) {
                message.postValue(new Event<>(R.string.err_no_building_permission));
                return;
            }
            if (!RepairTicket.canTransition(t.status, newStatus)) {
                message.postValue(new Event<>(R.string.err_repair_transition));
                return;
            }
            t.status = newStatus;
            t.handler = session.username();
            if (handleNote != null && !handleNote.trim().isEmpty()) {
                t.handleNote = handleNote.trim();
            }
            if (RepairTicket.STATUS_COMPLETED.equals(newStatus) || RepairTicket.STATUS_CLOSED.equals(newStatus)) {
                t.finishedAt = System.currentTimeMillis();
            } else {
                t.finishedAt = null;
            }
            repairDao.update(t);
            message.postValue(new Event<>(R.string.msg_repair_updated));
        });
    }

    private void reload() {
        if (currentQuery != null) {
            tickets.removeSource(currentQuery);
        }
        currentQuery = repairDao.observeList(status, keyword);
        tickets.addSource(currentQuery, tickets::setValue);
    }
}
