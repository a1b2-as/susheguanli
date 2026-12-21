package com.ljx.susheguanli.dorm;

import android.content.Context;
import android.database.sqlite.SQLiteConstraintException;

import androidx.annotation.WorkerThread;
import androidx.lifecycle.LiveData;

import com.ljx.susheguanli.data.AppDatabase;
import com.ljx.susheguanli.data.dao.DormDao;
import com.ljx.susheguanli.data.dao.StudentDao;
import com.ljx.susheguanli.data.entity.Dorm;
import com.ljx.susheguanli.data.entity.DormWithOccupancy;
import com.ljx.susheguanli.data.entity.Student;

import java.util.List;

/**
 * 宿舍数据的读写入口。带 @WorkerThread 的方法必须在后台线程调用。
 */
public class DormRepository {
    public enum SaveResult { OK, DUPLICATE_ROOM }

    public enum DeleteResult { OK, NOT_EMPTY }

    public static final class BatchResult {
        public final int added;
        public final int skipped;

        BatchResult(int added, int skipped) {
            this.added = added;
            this.skipped = skipped;
        }
    }

    private final DormDao dormDao;
    private final StudentDao studentDao;

    public DormRepository(Context context) {
        this(AppDatabase.get(context));
    }

    /** 测试时传入内存数据库 */
    public DormRepository(AppDatabase db) {
        dormDao = db.dormDao();
        studentDao = db.studentDao();
    }

    public LiveData<List<DormWithOccupancy>> observeDorms(String building, String gender, boolean onlyVacant, String keyword) {
        return dormDao.observeAll(building, gender, onlyVacant, keyword);
    }

    public LiveData<List<String>> observeBuildings() {
        return dormDao.observeBuildings();
    }

    public LiveData<DormWithOccupancy> observeDorm(long id) {
        return dormDao.observeById(id);
    }

    public LiveData<List<Student>> observeResidents(long dormId) {
        return studentDao.observeByDorm(dormId);
    }

    @WorkerThread
    public Dorm getDorm(long id) {
        return dormDao.getById(id);
    }

    /** 编辑时校验需要的现状：入住人数、最大床位号、原男女寝 */
    @WorkerThread
    public DormValidator.Current currentState(Dorm dorm) {
        DormValidator.Current current = new DormValidator.Current();
        List<Integer> beds = studentDao.occupiedBeds(dorm.id);
        current.occupied = studentDao.countByDorm(dorm.id);
        current.maxOccupiedBed = beds.isEmpty() ? 0 : beds.get(beds.size() - 1);
        current.gender = dorm.gender;
        return current;
    }

    /** id 为 0 时新增，否则更新 */
    @WorkerThread
    public SaveResult save(Dorm dorm) {
        try {
            if (dorm.id == 0) {
                dorm.id = dormDao.insert(dorm);
            } else {
                dormDao.update(dorm);
            }
            return SaveResult.OK;
        } catch (SQLiteConstraintException e) {
            return SaveResult.DUPLICATE_ROOM;
        }
    }

    /** 批量新增宿舍，已存在的房间自动跳过 */
    @WorkerThread
    public BatchResult addBatch(List<Dorm> dorms) {
        if (dorms.isEmpty()) {
            return new BatchResult(0, 0);
        }
        long[] ids = dormDao.insertAll(dorms);
        int added = 0;
        for (long id : ids) {
            if (id > 0) {
                added++;
            }
        }
        return new BatchResult(added, ids.length - added);
    }

    @WorkerThread
    public DeleteResult delete(long dormId) {
        Dorm dorm = dormDao.getById(dormId);
        if (dorm == null) {
            return DeleteResult.OK;
        }
        if (studentDao.countByDorm(dormId) > 0) {
            return DeleteResult.NOT_EMPTY;
        }
        try {
            dormDao.delete(dorm);
            return DeleteResult.OK;
        } catch (SQLiteConstraintException e) {
            // 检查之后、删除之前恰好有人入住
            return DeleteResult.NOT_EMPTY;
        }
    }
}
