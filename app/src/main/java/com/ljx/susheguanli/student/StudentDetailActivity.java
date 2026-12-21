package com.ljx.susheguanli.student;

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
import com.google.android.material.button.MaterialButton;
import com.ljx.susheguanli.R;
import com.ljx.susheguanli.data.entity.Gender;
import com.ljx.susheguanli.data.entity.Student;
import com.ljx.susheguanli.data.entity.StudentWithDorm;
import com.ljx.susheguanli.dorm.DormDetailActivity;
import com.ljx.susheguanli.record.StayRecordAdapter;

import java.util.List;

/**
 * 学生详情：基本信息、所在宿舍；分配宿舍 / 调宿、退宿；右上角编辑、删除。
 */
public class StudentDetailActivity extends AppCompatActivity {
    public static final String EXTRA_STUDENT_ID = "studentId";

    private StudentDetailViewModel viewModel;
    private MaterialToolbar toolbar;
    private StudentWithDorm current;
    private long studentId;
    private boolean deleting;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_student_detail);
        studentId = getIntent().getLongExtra(EXTRA_STUDENT_ID, 0);

        toolbar = findViewById(R.id.toolbar);
        toolbar.setNavigationOnClickListener(v -> finish());
        toolbar.inflateMenu(R.menu.menu_edit_delete);
        toolbar.setOnMenuItemClickListener(item -> {
            if (item.getItemId() == R.id.action_edit) {
                startActivity(new Intent(this, StudentEditActivity.class)
                        .putExtra(StudentEditActivity.EXTRA_STUDENT_ID, studentId));
                return true;
            } else if (item.getItemId() == R.id.action_delete) {
                confirmDelete();
                return true;
            }
            return false;
        });

        findViewById(R.id.btn_assign).setOnClickListener(v -> startActivity(
                new Intent(this, AssignBedActivity.class).putExtra(AssignBedActivity.EXTRA_STUDENT_ID, studentId)));
        findViewById(R.id.btn_swap).setOnClickListener(v -> {
            if (current != null && current.student.isCheckedIn()) {
                viewModel.loadSwapCandidates(current.student.gender);
            }
        });
        findViewById(R.id.btn_check_out).setOnClickListener(v -> confirmCheckOut());
        findViewById(R.id.btn_archive).setOnClickListener(v -> pickArchiveStatus());
        findViewById(R.id.btn_restore).setOnClickListener(v -> viewModel.restore());
        findViewById(R.id.dorm_card).setOnClickListener(v -> {
            if (current != null && current.student.isCheckedIn()) {
                startActivity(new Intent(this, DormDetailActivity.class)
                        .putExtra(DormDetailActivity.EXTRA_DORM_ID, current.student.dormId));
            }
        });

        RecyclerView recordList = findViewById(R.id.record_list);
        TextView recordEmpty = findViewById(R.id.record_empty);
        StayRecordAdapter recordAdapter = new StayRecordAdapter(false);
        recordList.setLayoutManager(new LinearLayoutManager(this));
        recordList.setAdapter(recordAdapter);

        viewModel = new ViewModelProvider(this).get(StudentDetailViewModel.class);
        viewModel.init(studentId);
        viewModel.stayRecords().observe(this, records -> {
            recordAdapter.submitList(records);
            recordEmpty.setVisibility(records.isEmpty() ? View.VISIBLE : View.GONE);
        });
        viewModel.student().observe(this, s -> {
            if (s == null) {
                if (!deleting) {
                    finish();
                }
                return;
            }
            current = s;
            show(s);
        });
        viewModel.message().observe(this, event -> {
            Integer msg = event.getContentIfNotHandled();
            if (msg != null) {
                Toast.makeText(this, msg, Toast.LENGTH_SHORT).show();
            }
        });
        viewModel.deleted().observe(this, event -> {
            if (event.getContentIfNotHandled() != null) {
                Toast.makeText(this, R.string.msg_student_deleted, Toast.LENGTH_SHORT).show();
                finish();
            }
        });
        viewModel.swapCandidates().observe(this, event -> {
            List<StudentWithDorm> candidates = event.getContentIfNotHandled();
            if (candidates != null) {
                showSwapPicker(candidates);
            }
        });
    }

    private void show(StudentWithDorm item) {
        Student s = item.student;
        toolbar.setTitle(s.name);
        ((TextView) findViewById(R.id.student_no)).setText(s.studentNo);
        ((TextView) findViewById(R.id.gender)).setText(Gender.label(s.gender));
        TextView statusView = findViewById(R.id.student_status);
        statusView.setText(Student.statusLabel(s.status));
        statusView.setTextColor(getColor(s.isArchived() ? R.color.colorAccent : R.color.status_vacant));
        showOptional(R.id.college_row, R.id.college, s.college);
        showOptional(R.id.grade_row, R.id.grade, s.grade);
        showOptional(R.id.class_row, R.id.class_name, s.className);
        showOptional(R.id.counselor_row, R.id.counselor, s.counselor);
        showOptional(R.id.phone_row, R.id.phone, s.phone);

        TextView dorm = findViewById(R.id.dorm);
        TextView checkIn = findViewById(R.id.check_in);
        MaterialButton assign = findViewById(R.id.btn_assign);
        boolean archived = s.isArchived();
        if (s.isCheckedIn()) {
            dorm.setText(getString(R.string.student_dorm_bed, item.dormName(), s.bedNo));
            checkIn.setText(getString(R.string.student_check_in_date, s.checkInDate));
            checkIn.setVisibility(View.VISIBLE);
            assign.setText(R.string.action_move);
        } else {
            dorm.setText(archived ? Student.statusLabel(s.status) : getString(R.string.student_unassigned));
            checkIn.setVisibility(View.GONE);
            assign.setText(R.string.action_assign);
        }
        assign.setVisibility(archived ? View.GONE : View.VISIBLE);
        findViewById(R.id.btn_swap).setVisibility(!archived && s.isCheckedIn() ? View.VISIBLE : View.GONE);
        findViewById(R.id.btn_check_out).setVisibility(!archived && s.isCheckedIn() ? View.VISIBLE : View.GONE);
        findViewById(R.id.btn_archive).setVisibility(archived ? View.GONE : View.VISIBLE);
        findViewById(R.id.btn_restore).setVisibility(archived ? View.VISIBLE : View.GONE);
    }

    private void pickArchiveStatus() {
        if (current == null || current.student.isArchived()) {
            return;
        }
        String[] labels = {
                getString(R.string.student_status_graduated),
                getString(R.string.student_status_suspended),
                getString(R.string.student_status_withdrawn)
        };
        String[] statuses = {
                Student.STATUS_GRADUATED,
                Student.STATUS_SUSPENDED,
                Student.STATUS_WITHDRAWN
        };
        new AlertDialog.Builder(this)
                .setTitle(R.string.action_archive_student)
                .setItems(labels, (d, which) -> viewModel.archive(statuses[which]))
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

    private void showSwapPicker(List<StudentWithDorm> candidates) {
        if (current == null || !current.student.isCheckedIn()) {
            return;
        }
        if (candidates.isEmpty()) {
            Toast.makeText(this, R.string.swap_bed_no_candidates, Toast.LENGTH_SHORT).show();
            return;
        }
        String[] labels = new String[candidates.size()];
        for (int i = 0; i < candidates.size(); i++) {
            StudentWithDorm c = candidates.get(i);
            labels[i] = getString(R.string.swap_bed_item, c.student.name, c.dormName(), c.student.bedNo);
        }
        new AlertDialog.Builder(this)
                .setTitle(R.string.swap_bed_title)
                .setItems(labels, (d, which) -> confirmSwap(candidates.get(which)))
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

    private void confirmSwap(StudentWithDorm other) {
        if (current == null) {
            return;
        }
        new AlertDialog.Builder(this)
                .setTitle(R.string.swap_bed_confirm_title)
                .setMessage(getString(R.string.swap_bed_confirm_message,
                        current.student.name, current.dormName(), current.student.bedNo,
                        other.student.name, other.dormName(), other.student.bedNo))
                .setNegativeButton(R.string.cancel, null)
                .setPositiveButton(R.string.action_swap_bed, (d, w) -> viewModel.swapWith(other.student.id))
                .show();
    }

    private void showOptional(int rowId, int valueId, String value) {
        boolean has = !TextUtils.isEmpty(value);
        findViewById(rowId).setVisibility(has ? View.VISIBLE : View.GONE);
        ((TextView) findViewById(valueId)).setText(value);
    }

    private void confirmCheckOut() {
        if (current == null) {
            return;
        }
        new AlertDialog.Builder(this)
                .setTitle(R.string.action_check_out)
                .setMessage(getString(R.string.check_out_message, current.student.name, current.dormName()))
                .setNegativeButton(R.string.cancel, null)
                .setPositiveButton(R.string.action_check_out, (d, w) -> viewModel.checkOut())
                .show();
    }

    private void confirmDelete() {
        if (current == null) {
            return;
        }
        new AlertDialog.Builder(this)
                .setTitle(R.string.student_delete_title)
                .setMessage(getString(R.string.student_delete_message, current.student.name))
                .setNegativeButton(R.string.cancel, null)
                .setPositiveButton(R.string.delete, (d, w) -> {
                    deleting = true;
                    viewModel.delete();
                })
                .show();
    }
}
