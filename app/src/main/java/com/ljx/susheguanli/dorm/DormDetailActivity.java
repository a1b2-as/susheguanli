package com.ljx.susheguanli.dorm;

import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.appbar.MaterialToolbar;
import com.ljx.susheguanli.R;
import com.ljx.susheguanli.auth.SessionManager;
import com.ljx.susheguanli.data.entity.Dorm;
import com.ljx.susheguanli.data.entity.DormWithOccupancy;
import com.ljx.susheguanli.data.entity.Gender;
import com.ljx.susheguanli.data.entity.Student;
import com.ljx.susheguanli.student.BedAssignment;
import com.ljx.susheguanli.student.StudentDetailActivity;

/**
 * 宿舍详情：基本信息和床位入住情况；点空床安排学生，点有人的床位看学生；右上角编辑、删除。
 */
public class DormDetailActivity extends AppCompatActivity {
    public static final String EXTRA_DORM_ID = "dormId";

    private DormDetailViewModel viewModel;
    private SessionManager session;
    private MaterialToolbar toolbar;
    private DormWithOccupancy current;
    private boolean deleting;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_dorm_detail);
        long dormId = getIntent().getLongExtra(EXTRA_DORM_ID, 0);
        session = new SessionManager(this);

        toolbar = findViewById(R.id.toolbar);
        toolbar.setNavigationOnClickListener(v -> finish());
        toolbar.inflateMenu(R.menu.menu_edit_delete);
        toolbar.setOnMenuItemClickListener(item -> {
            if (!checkBuildingPermission()) {
                return true;
            }
            if (item.getItemId() == R.id.action_edit) {
                startActivity(new Intent(this, DormEditActivity.class).putExtra(DormEditActivity.EXTRA_DORM_ID, dormId));
                return true;
            } else if (item.getItemId() == R.id.action_delete) {
                confirmDelete();
                return true;
            }
            return false;
        });

        RecyclerView bedList = findViewById(R.id.beds);
        BedAdapter bedAdapter = new BedAdapter(this::onBedClick);
        bedList.setLayoutManager(new LinearLayoutManager(this));
        bedList.setAdapter(bedAdapter);

        viewModel = new ViewModelProvider(this).get(DormDetailViewModel.class);
        viewModel.init(dormId);
        viewModel.dorm().observe(this, dorm -> {
            if (dorm == null) {
                // 宿舍已被删除（例如在别的页面删掉了）
                if (!deleting) {
                    finish();
                }
                return;
            }
            current = dorm;
            showDorm(dorm);
        });
        viewModel.beds().observe(this, bedAdapter::submitList);
        viewModel.deleteResult().observe(this, event -> {
            DormRepository.DeleteResult result = event.getContentIfNotHandled();
            if (result == null) {
                return;
            }
            if (result == DormRepository.DeleteResult.OK) {
                Toast.makeText(this, R.string.msg_dorm_deleted, Toast.LENGTH_SHORT).show();
                finish();
            } else {
                deleting = false;
                showCannotDelete();
            }
        });
        viewModel.candidates().observe(this, event -> {
            DormDetailViewModel.Candidates c = event.getContentIfNotHandled();
            if (c != null) {
                showCandidates(c);
            }
        });
        viewModel.assignResult().observe(this, event -> {
            BedAssignment.Result result = event.getContentIfNotHandled();
            if (result != null) {
                Toast.makeText(this, result.messageRes, Toast.LENGTH_SHORT).show();
            }
        });
    }

    private boolean checkBuildingPermission() {
        if (current == null || session.canManageBuilding(current.dorm.building)) {
            return true;
        }
        Toast.makeText(this, R.string.err_no_building_permission, Toast.LENGTH_SHORT).show();
        return false;
    }

    private void onBedClick(Bed bed) {
        if (bed.isEmpty()) {
            if (!checkBuildingPermission()) {
                return;
            }
            if (current != null && !current.dorm.isAvailableForAssign()) {
                Toast.makeText(this, R.string.err_assign_dorm_unavailable, Toast.LENGTH_SHORT).show();
                return;
            }
            viewModel.loadCandidates(bed.number);
        } else {
            startActivity(new Intent(this, StudentDetailActivity.class)
                    .putExtra(StudentDetailActivity.EXTRA_STUDENT_ID, bed.student.id));
        }
    }

    /** 给空床挑一个还没分配宿舍、性别相符的学生 */
    private void showCandidates(DormDetailViewModel.Candidates c) {
        if (current == null) {
            return;
        }
        String title = getString(R.string.bed_pick_student, current.dorm.displayName(), c.bedNo);
        if (c.students.isEmpty()) {
            String who = getString(Gender.FEMALE.equals(current.dorm.gender) ? R.string.gender_female : R.string.gender_male);
            new AlertDialog.Builder(this)
                    .setTitle(title)
                    .setMessage(getString(R.string.bed_no_candidates, who))
                    .setPositiveButton(R.string.ok, null)
                    .show();
            return;
        }
        String[] labels = new String[c.students.size()];
        for (int i = 0; i < labels.length; i++) {
            Student s = c.students.get(i);
            labels[i] = getString(R.string.bed_resident, s.name, s.studentNo);
        }
        new AlertDialog.Builder(this)
                .setTitle(title)
                .setItems(labels, (d, which) -> viewModel.assign(c.students.get(which).id, c.bedNo))
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

    private void showDorm(DormWithOccupancy item) {
        Dorm dorm = item.dorm;
        toolbar.setTitle(dorm.displayName());
        ((TextView) findViewById(R.id.building)).setText(dorm.building);
        ((TextView) findViewById(R.id.room)).setText(getString(R.string.dorm_room_with_floor, dorm.roomNo, dorm.floor));
        ((TextView) findViewById(R.id.type)).setText(getString(R.string.dorm_type,
                getString(Gender.FEMALE.equals(dorm.gender) ? R.string.dorm_female : R.string.dorm_male), dorm.capacity));
        TextView statusView = findViewById(R.id.dorm_status);
        statusView.setText(Dorm.statusLabel(dorm.status));
        statusView.setTextColor(getColor(dorm.isAvailableForAssign() ? R.color.status_vacant
                : Dorm.STATUS_DISABLED.equals(dorm.status) ? R.color.status_full : R.color.colorAccent));
        ((TextView) findViewById(R.id.occupancy)).setText(item.isFull()
                ? getString(R.string.dorm_occupancy_full, item.occupied)
                : getString(R.string.dorm_occupancy_detail, item.occupied, item.vacancies()));
        boolean hasNote = !TextUtils.isEmpty(dorm.note);
        findViewById(R.id.note_row).setVisibility(hasNote ? View.VISIBLE : View.GONE);
        ((TextView) findViewById(R.id.note)).setText(dorm.note);
    }

    private void confirmDelete() {
        if (current == null) {
            return;
        }
        if (current.occupied > 0) {
            showCannotDelete();
            return;
        }
        new AlertDialog.Builder(this)
                .setTitle(R.string.dorm_delete_title)
                .setMessage(getString(R.string.dorm_delete_message, current.dorm.displayName()))
                .setNegativeButton(R.string.cancel, null)
                .setPositiveButton(R.string.delete, (d, w) -> {
                    deleting = true;
                    viewModel.delete();
                })
                .show();
    }

    private void showCannotDelete() {
        new AlertDialog.Builder(this)
                .setTitle(R.string.dorm_delete_title)
                .setMessage(R.string.err_dorm_not_empty)
                .setPositiveButton(R.string.ok, null)
                .show();
    }
}
