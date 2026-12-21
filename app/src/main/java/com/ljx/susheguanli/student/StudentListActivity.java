package com.ljx.susheguanli.student;

import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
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
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import com.google.android.material.textfield.TextInputEditText;
import com.ljx.susheguanli.R;
import com.ljx.susheguanli.data.dao.StudentDao;
import com.ljx.susheguanli.data.entity.Gender;
import com.ljx.susheguanli.data.entity.StudentWithDorm;

import java.util.ArrayList;
import java.util.List;

/**
 * 学生列表：搜索姓名 / 学号 / 班级，按“已入住 / 未分配”筛选；点一项进详情，右下角新增。
 */
public class StudentListActivity extends AppCompatActivity {
    private StudentListViewModel viewModel;
    private TextView summary;
    private TextView empty;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_student_list);
        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        toolbar.setNavigationOnClickListener(v -> finish());
        toolbar.inflateMenu(R.menu.menu_student_list);
        toolbar.setOnMenuItemClickListener(item -> {
            if (item.getItemId() == R.id.action_import) {
                startActivity(new Intent(this, StudentImportActivity.class));
                return true;
            } else if (item.getItemId() == R.id.action_auto_assign) {
                viewModel.requestAutoAssignPreview();
                return true;
            }
            return false;
        });

        summary = findViewById(R.id.summary);
        empty = findViewById(R.id.empty);
        TextInputEditText search = findViewById(R.id.search);
        ChipGroup chips = findViewById(R.id.status_chips);
        RecyclerView list = findViewById(R.id.list);

        StudentAdapter adapter = new StudentAdapter(item -> startActivity(
                new Intent(this, StudentDetailActivity.class)
                        .putExtra(StudentDetailActivity.EXTRA_STUDENT_ID, item.student.id)));
        list.setLayoutManager(new LinearLayoutManager(this));
        list.setAdapter(adapter);

        viewModel = new ViewModelProvider(this).get(StudentListViewModel.class);
        viewModel.students().observe(this, students -> {
            adapter.submitList(students);
            showSummary(students);
        });
        viewModel.autoAssignPlan().observe(this, event -> {
            AutoAssignPlanner.Plan plan = event.getContentIfNotHandled();
            if (plan != null) {
                showAutoAssignPreview(plan);
            }
        });
        viewModel.autoAssignResult().observe(this, event -> {
            StudentRepository.AutoAssignResult result = event.getContentIfNotHandled();
            if (result != null) {
                String msg = result.shortageCount() == 0
                        ? getString(R.string.msg_auto_assign_done, result.assigned)
                        : getString(R.string.msg_auto_assign_partial, result.assigned, result.shortageCount());
                Toast.makeText(this, msg, Toast.LENGTH_LONG).show();
            }
        });

        addChip(chips, R.string.filter_all, StudentDao.STATUS_ALL);
        addChip(chips, R.string.filter_checked_in, StudentDao.STATUS_CHECKED_IN);
        addChip(chips, R.string.filter_unassigned, StudentDao.STATUS_UNASSIGNED);
        chips.setOnCheckedStateChangeListener((group, checkedIds) -> {
            if (!checkedIds.isEmpty()) {
                Chip chip = group.findViewById(checkedIds.get(0));
                viewModel.setStatus((Integer) chip.getTag());
            }
        });

        search.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
            }

            @Override
            public void afterTextChanged(Editable s) {
                viewModel.setKeyword(s.toString());
            }
        });

        findViewById(R.id.fab_add).setOnClickListener(v ->
                startActivity(new Intent(this, StudentEditActivity.class)));
    }

    private void addChip(ChipGroup group, int textRes, int status) {
        Chip chip = (Chip) getLayoutInflater().inflate(R.layout.chip_filter, group, false);
        chip.setId(View.generateViewId());
        chip.setText(textRes);
        chip.setTag(status);
        chip.setChecked(status == viewModel.status());
        group.addView(chip);
    }

    private void showAutoAssignPreview(AutoAssignPlanner.Plan plan) {
        if (plan.totalUnassigned() == 0) {
            Toast.makeText(this, R.string.msg_auto_assign_none, Toast.LENGTH_SHORT).show();
            return;
        }
        StringBuilder sb = new StringBuilder();
        sb.append(getString(R.string.auto_assign_summary,
                plan.totalUnassigned(), plan.assignedCount(), plan.maleAssigned, plan.femaleAssigned));

        List<String> shortages = new ArrayList<>();
        if (plan.maleShortage > 0) {
            shortages.add(getString(R.string.auto_assign_shortage_part, getString(R.string.gender_male), plan.maleShortage));
        }
        if (plan.femaleShortage > 0) {
            shortages.add(getString(R.string.auto_assign_shortage_part, getString(R.string.gender_female), plan.femaleShortage));
        }
        if (!shortages.isEmpty()) {
            sb.append("\n").append(getString(R.string.auto_assign_shortage, String.join("，", shortages)));
        }

        if (!plan.assignments.isEmpty()) {
            sb.append("\n\n").append(getString(R.string.auto_assign_preview_list_title)).append("\n");
            int limit = Math.min(plan.assignments.size(), 15);
            for (int i = 0; i < limit; i++) {
                AutoAssignPlanner.Assignment a = plan.assignments.get(i);
                String label = TextUtils.isEmpty(a.className)
                        ? a.studentName + "（" + Gender.label(a.gender) + "）"
                        : a.studentName + "（" + a.className + "）";
                sb.append(getString(R.string.auto_assign_preview_line, label, a.dormName, a.bedNo)).append("\n");
            }
            if (plan.assignments.size() > limit) {
                sb.append(getString(R.string.import_issue_more, plan.assignments.size()));
            } else {
                sb.setLength(sb.length() - 1);
            }
        }

        AlertDialog.Builder dialog = new AlertDialog.Builder(this)
                .setTitle(R.string.auto_assign_title)
                .setMessage(sb.toString());
        if (plan.assignedCount() == 0) {
            dialog.setPositiveButton(R.string.ok, null);
        } else {
            dialog.setNegativeButton(R.string.cancel, null)
                    .setPositiveButton(R.string.auto_assign_confirm, (d, w) -> viewModel.confirmAutoAssign());
        }
        dialog.show();
    }

    private void showSummary(List<StudentWithDorm> students) {
        int unassigned = 0;
        for (StudentWithDorm s : students) {
            if (!s.student.isCheckedIn()) {
                unassigned++;
            }
        }
        summary.setText(getString(R.string.student_summary, students.size(), unassigned));
        empty.setVisibility(students.isEmpty() ? View.VISIBLE : View.GONE);
        empty.setText(viewModel.isFiltering() ? R.string.student_empty_filtered : R.string.student_empty);
    }
}
