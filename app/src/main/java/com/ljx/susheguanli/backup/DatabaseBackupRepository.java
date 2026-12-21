package com.ljx.susheguanli.backup;

import androidx.annotation.WorkerThread;
import androidx.lifecycle.LiveData;

import com.ljx.susheguanli.data.AppDatabase;
import com.ljx.susheguanli.data.dao.DormDao;
import com.ljx.susheguanli.data.dao.DormInspectionDao;
import com.ljx.susheguanli.data.dao.RepairTicketDao;
import com.ljx.susheguanli.data.dao.StayRecordDao;
import com.ljx.susheguanli.data.dao.StudentDao;
import com.ljx.susheguanli.data.entity.Dorm;
import com.ljx.susheguanli.data.entity.DormInspection;
import com.ljx.susheguanli.data.entity.Gender;
import com.ljx.susheguanli.data.entity.RepairTicket;
import com.ljx.susheguanli.data.entity.StayRecord;
import com.ljx.susheguanli.data.entity.Student;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/**
 * 整库 JSON 备份与事务恢复（覆盖宿舍、全部学生含已归档、变动记录、报修工单、检查违纪记录，保留管理员账号）。
 */
public class DatabaseBackupRepository {
    public static final int FORMAT_VERSION = 1;
    public static final int DB_VERSION = 6;
    private static final DateTimeFormatter EXPORT_TIME = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    public static final class Snapshot {
        public final int formatVersion;
        public final int dbVersion;
        public final String exportedAt;
        public final List<Dorm> dorms;
        public final List<Student> students;
        public final List<StayRecord> stayRecords;
        public final List<RepairTicket> repairTickets;
        public final List<DormInspection> inspections;

        public Snapshot(int formatVersion, int dbVersion, String exportedAt,
                        List<Dorm> dorms, List<Student> students, List<StayRecord> stayRecords,
                        List<RepairTicket> repairTickets, List<DormInspection> inspections) {
            this.formatVersion = formatVersion;
            this.dbVersion = dbVersion;
            this.exportedAt = exportedAt;
            this.dorms = dorms;
            this.students = students;
            this.stayRecords = stayRecords;
            this.repairTickets = repairTickets;
            this.inspections = inspections;
        }
    }

    public static final class ExportResult {
        public final String json;
        public final int dormCount;
        public final int studentCount;
        public final int recordCount;
        public final int repairCount;
        public final int inspectionCount;

        ExportResult(String json, int dormCount, int studentCount, int recordCount,
                     int repairCount, int inspectionCount) {
            this.json = json;
            this.dormCount = dormCount;
            this.studentCount = studentCount;
            this.recordCount = recordCount;
            this.repairCount = repairCount;
            this.inspectionCount = inspectionCount;
        }
    }

    private final AppDatabase db;
    private final DormDao dormDao;
    private final StudentDao studentDao;
    private final StayRecordDao stayRecordDao;
    private final RepairTicketDao repairTicketDao;
    private final DormInspectionDao inspectionDao;

    public DatabaseBackupRepository(AppDatabase db) {
        this.db = db;
        this.dormDao = db.dormDao();
        this.studentDao = db.studentDao();
        this.stayRecordDao = db.stayRecordDao();
        this.repairTicketDao = db.repairTicketDao();
        this.inspectionDao = db.dormInspectionDao();
    }

    public static String defaultFileName() {
        return "宿舍管理备份_" + LocalDate.now() + ".json";
    }

    public LiveData<Integer> observeDormCount() {
        return dormDao.observeCount();
    }

    public LiveData<Integer> observeStudentCount() {
        return studentDao.observeCount();
    }

    public LiveData<Integer> observeRecordCount() {
        return stayRecordDao.observeCount();
    }

    public LiveData<Integer> observeRepairCount() {
        return repairTicketDao.observeCount();
    }

    public LiveData<Integer> observeInspectionCount() {
        return inspectionDao.observeCount();
    }

    /** 在同一事务内导出一致的数据库快照 */
    @WorkerThread
    public ExportResult exportBackup() throws JSONException {
        Snapshot snap = db.runInTransaction(() -> new Snapshot(
                FORMAT_VERSION,
                DB_VERSION,
                LocalDateTime.now().format(EXPORT_TIME),
                dormDao.getAll(),
                studentDao.getAllIncludingArchived(),
                stayRecordDao.getAll(),
                repairTicketDao.getAll(),
                inspectionDao.getAll()
        ));
        return new ExportResult(
                serialize(snap),
                snap.dorms.size(),
                snap.students.size(),
                snap.stayRecords.size(),
                snap.repairTickets.size(),
                snap.inspections.size());
    }

    /** 在同一事务内清空业务表并按外键顺序恢复，任何异常自动回滚 */
    @WorkerThread
    public void restoreBackup(Snapshot snapshot) {
        db.runInTransaction(() -> {
            inspectionDao.deleteAll();
            repairTicketDao.deleteAll();
            stayRecordDao.deleteAll();
            studentDao.deleteAll();
            dormDao.deleteAll();
            if (!snapshot.dorms.isEmpty()) {
                dormDao.insertAllRaw(snapshot.dorms);
            }
            if (!snapshot.students.isEmpty()) {
                studentDao.insertAllRaw(snapshot.students);
            }
            if (!snapshot.stayRecords.isEmpty()) {
                stayRecordDao.insertAllRaw(snapshot.stayRecords);
            }
            if (!snapshot.repairTickets.isEmpty()) {
                repairTicketDao.insertAllRaw(snapshot.repairTickets);
            }
            if (!snapshot.inspections.isEmpty()) {
                inspectionDao.insertAllRaw(snapshot.inspections);
            }
        });
    }

    public static String serialize(Snapshot snap) throws JSONException {
        JSONObject root = new JSONObject();
        root.put("formatVersion", snap.formatVersion);
        root.put("dbVersion", snap.dbVersion);
        root.put("exportedAt", snap.exportedAt);

        JSONArray dorms = new JSONArray();
        for (Dorm d : snap.dorms) {
            JSONObject o = new JSONObject();
            o.put("id", d.id);
            o.put("building", d.building);
            o.put("roomNo", d.roomNo);
            o.put("floor", d.floor);
            o.put("capacity", d.capacity);
            o.put("gender", d.gender);
            o.put("status", d.status);
            o.put("note", d.note == null ? JSONObject.NULL : d.note);
            dorms.put(o);
        }
        root.put("dorms", dorms);

        JSONArray students = new JSONArray();
        for (Student s : snap.students) {
            JSONObject o = new JSONObject();
            o.put("id", s.id);
            o.put("studentNo", s.studentNo);
            o.put("name", s.name);
            o.put("gender", s.gender);
            o.put("college", s.college == null ? JSONObject.NULL : s.college);
            o.put("grade", s.grade == null ? JSONObject.NULL : s.grade);
            o.put("className", s.className == null ? JSONObject.NULL : s.className);
            o.put("counselor", s.counselor == null ? JSONObject.NULL : s.counselor);
            o.put("phone", s.phone == null ? JSONObject.NULL : s.phone);
            o.put("status", s.status);
            o.put("dormId", s.dormId == null ? JSONObject.NULL : s.dormId);
            o.put("bedNo", s.bedNo == null ? JSONObject.NULL : s.bedNo);
            o.put("checkInDate", s.checkInDate == null ? JSONObject.NULL : s.checkInDate);
            students.put(o);
        }
        root.put("students", students);

        JSONArray records = new JSONArray();
        for (StayRecord r : snap.stayRecords) {
            JSONObject o = new JSONObject();
            o.put("id", r.id);
            o.put("studentId", r.studentId);
            o.put("studentNo", r.studentNo);
            o.put("studentName", r.studentName);
            o.put("action", r.action);
            o.put("fromDorm", r.fromDorm == null ? JSONObject.NULL : r.fromDorm);
            o.put("fromBedNo", r.fromBedNo == null ? JSONObject.NULL : r.fromBedNo);
            o.put("toDorm", r.toDorm == null ? JSONObject.NULL : r.toDorm);
            o.put("toBedNo", r.toBedNo == null ? JSONObject.NULL : r.toBedNo);
            o.put("operator", r.operator);
            o.put("timestamp", r.timestamp);
            o.put("note", r.note == null ? JSONObject.NULL : r.note);
            records.put(o);
        }
        root.put("stayRecords", records);

        JSONArray repairs = new JSONArray();
        for (RepairTicket t : snap.repairTickets) {
            JSONObject o = new JSONObject();
            o.put("id", t.id);
            o.put("dormId", t.dormId);
            o.put("building", t.building);
            o.put("dormName", t.dormName);
            o.put("category", t.category);
            o.put("priority", t.priority);
            o.put("description", t.description);
            o.put("reporter", t.reporter == null ? JSONObject.NULL : t.reporter);
            o.put("phone", t.phone == null ? JSONObject.NULL : t.phone);
            o.put("status", t.status);
            o.put("handler", t.handler == null ? JSONObject.NULL : t.handler);
            o.put("handleNote", t.handleNote == null ? JSONObject.NULL : t.handleNote);
            o.put("createdAt", t.createdAt);
            o.put("finishedAt", t.finishedAt == null ? JSONObject.NULL : t.finishedAt);
            repairs.put(o);
        }
        root.put("repairTickets", repairs);

        JSONArray inspections = new JSONArray();
        for (DormInspection i : snap.inspections) {
            JSONObject o = new JSONObject();
            o.put("id", i.id);
            o.put("dormId", i.dormId);
            o.put("building", i.building);
            o.put("dormName", i.dormName);
            o.put("type", i.type);
            o.put("score", i.score == null ? JSONObject.NULL : i.score);
            o.put("studentNo", i.studentNo == null ? JSONObject.NULL : i.studentNo);
            o.put("studentName", i.studentName == null ? JSONObject.NULL : i.studentName);
            o.put("note", i.note == null ? JSONObject.NULL : i.note);
            o.put("inspector", i.inspector);
            o.put("checkedAt", i.checkedAt);
            inspections.put(o);
        }
        root.put("inspections", inspections);

        return root.toString(2);
    }

    public static Snapshot parse(String json) {
        if (json == null || json.trim().isEmpty()) {
            throw new IllegalArgumentException("备份文件为空");
        }
        try {
            JSONObject root = new JSONObject(json);
            int formatVersion = root.getInt("formatVersion");
            if (formatVersion != FORMAT_VERSION) {
                throw new IllegalArgumentException("不支持的备份格式版本：" + formatVersion);
            }
            int dbVersion = root.optInt("dbVersion", DB_VERSION);
            String exportedAt = root.optString("exportedAt", "未知时间");

            JSONArray dormArr = root.getJSONArray("dorms");
            List<Dorm> dorms = new ArrayList<>(dormArr.length());
            for (int i = 0; i < dormArr.length(); i++) {
                JSONObject o = dormArr.getJSONObject(i);
                Dorm d = new Dorm();
                d.id = o.getLong("id");
                d.building = o.getString("building");
                d.roomNo = o.getString("roomNo");
                d.floor = o.getInt("floor");
                d.capacity = o.getInt("capacity");
                d.gender = o.optString("gender", Gender.MALE);
                d.status = o.optString("status", Dorm.STATUS_ACTIVE);
                d.note = optStringOrNull(o, "note");
                dorms.add(d);
            }

            JSONArray studentArr = root.getJSONArray("students");
            List<Student> students = new ArrayList<>(studentArr.length());
            for (int i = 0; i < studentArr.length(); i++) {
                JSONObject o = studentArr.getJSONObject(i);
                Student s = new Student();
                s.id = o.getLong("id");
                s.studentNo = o.getString("studentNo");
                s.name = o.getString("name");
                s.gender = o.optString("gender", Gender.MALE);
                s.college = optStringOrNull(o, "college");
                s.grade = optStringOrNull(o, "grade");
                s.className = optStringOrNull(o, "className");
                s.counselor = optStringOrNull(o, "counselor");
                s.phone = optStringOrNull(o, "phone");
                s.status = o.optString("status", Student.STATUS_ACTIVE);
                s.dormId = optLongOrNull(o, "dormId");
                s.bedNo = optIntOrNull(o, "bedNo");
                s.checkInDate = optStringOrNull(o, "checkInDate");
                students.add(s);
            }

            JSONArray recordArr = root.getJSONArray("stayRecords");
            List<StayRecord> records = new ArrayList<>(recordArr.length());
            for (int i = 0; i < recordArr.length(); i++) {
                JSONObject o = recordArr.getJSONObject(i);
                StayRecord r = new StayRecord();
                r.id = o.getLong("id");
                r.studentId = o.getLong("studentId");
                r.studentNo = o.getString("studentNo");
                r.studentName = o.getString("studentName");
                r.action = o.getString("action");
                r.fromDorm = optStringOrNull(o, "fromDorm");
                r.fromBedNo = optIntOrNull(o, "fromBedNo");
                r.toDorm = optStringOrNull(o, "toDorm");
                r.toBedNo = optIntOrNull(o, "toBedNo");
                r.operator = o.optString("operator", "");
                r.timestamp = o.getLong("timestamp");
                r.note = optStringOrNull(o, "note");
                records.add(r);
            }

            // 兼容旧版备份文件（不含 repairTickets / inspections 时按空列表处理）
            JSONArray repairArr = root.optJSONArray("repairTickets");
            List<RepairTicket> repairs = new ArrayList<>();
            if (repairArr != null) {
                for (int i = 0; i < repairArr.length(); i++) {
                    JSONObject o = repairArr.getJSONObject(i);
                    RepairTicket t = new RepairTicket();
                    t.id = o.getLong("id");
                    t.dormId = o.getLong("dormId");
                    t.building = o.getString("building");
                    t.dormName = o.getString("dormName");
                    t.category = o.getString("category");
                    t.priority = o.optString("priority", RepairTicket.PRIORITY_NORMAL);
                    t.description = o.getString("description");
                    t.reporter = optStringOrNull(o, "reporter");
                    t.phone = optStringOrNull(o, "phone");
                    t.status = o.optString("status", RepairTicket.STATUS_PENDING);
                    t.handler = optStringOrNull(o, "handler");
                    t.handleNote = optStringOrNull(o, "handleNote");
                    t.createdAt = o.getLong("createdAt");
                    t.finishedAt = optLongOrNull(o, "finishedAt");
                    repairs.add(t);
                }
            }

            JSONArray inspectionArr = root.optJSONArray("inspections");
            List<DormInspection> inspections = new ArrayList<>();
            if (inspectionArr != null) {
                for (int i = 0; i < inspectionArr.length(); i++) {
                    JSONObject o = inspectionArr.getJSONObject(i);
                    DormInspection item = new DormInspection();
                    item.id = o.getLong("id");
                    item.dormId = o.getLong("dormId");
                    item.building = o.getString("building");
                    item.dormName = o.getString("dormName");
                    item.type = o.getString("type");
                    item.score = optIntOrNull(o, "score");
                    item.studentNo = optStringOrNull(o, "studentNo");
                    item.studentName = optStringOrNull(o, "studentName");
                    item.note = optStringOrNull(o, "note");
                    item.inspector = o.optString("inspector", "");
                    item.checkedAt = o.getLong("checkedAt");
                    inspections.add(item);
                }
            }

            return new Snapshot(formatVersion, dbVersion, exportedAt, dorms, students, records, repairs, inspections);
        } catch (JSONException e) {
            throw new IllegalArgumentException("备份文件格式损坏", e);
        }
    }

    private static String optStringOrNull(JSONObject o, String key) {
        return o.isNull(key) ? null : o.optString(key, null);
    }

    private static Integer optIntOrNull(JSONObject o, String key) throws JSONException {
        return o.isNull(key) ? null : o.getInt(key);
    }

    private static Long optLongOrNull(JSONObject o, String key) throws JSONException {
        return o.isNull(key) ? null : o.getLong(key);
    }
}
