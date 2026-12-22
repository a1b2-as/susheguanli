package com.ljx.susheguanli.student;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.text.TextUtils;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.OnBackPressedCallback;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import com.google.android.material.textfield.TextInputEditText;
import com.ljx.susheguanli.R;
import com.ljx.susheguanli.common.AppExecutors;
import com.ljx.susheguanli.data.dao.StudentDao;
import com.ljx.susheguanli.data.entity.Gender;
import com.ljx.susheguanli.data.entity.Student;
import com.ljx.susheguanli.data.entity.StudentWithDorm;
import com.ljx.susheguanli.stats.CheckInCsvExporter;

import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/**
 * 学生列表：搜索姓名 / 学号 / 班级，按“已入住 / 未分配”筛选；点一项进详情，右下角新增。
 */
public class StudentListActivity extends AppCompatActivity {
    private StudentListViewModel viewModel;
    private MaterialToolbar toolbar;
    private StudentAdapter adapter;
    private View batchBar;
    private View fabAdd;
    private TextView summary;
    private TextView empty;
    private StudentListViewModel.ExportPayload pendingExport;

    private final ActivityResultLauncher<String> exportCsvLauncher =
            registerForActivityResult(new ActivityResultContracts.CreateDocument("text/csv"), uri -> {
                StudentListViewModel.ExportPayload payload = pendingExport;
                pendingExport = null;
                if (uri != null && payload != null) {
                    writeCsv(uri, payload);
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_student_list);
        toolbar = findViewById(R.id.toolbar);
        toolbar.setNavigationOnClickListener(v -> {
            if (adapter != null && adapter.isSelectionMode()) {
                exitSelectionMode();
            } else {
                finish();
            }
        });
        toolbar.inflateMenu(R.menu.menu_student_list);
        toolbar.setOnMenuItemClickListener(item -> {
            if (item.getItemId() == R.id.action_auto_assign) {
                viewModel.requestAutoAssignPreview();
                return true;
            } else if (item.getItemId() == R.id.action_multi_select) {
                enterSelectionMode();
                return true;
            } else if (item.getItemId() == R.id.action_export_csv) {
                viewModel.requestExportCsv();
                return true;
            }
            return false;
        });

        batchBar = findViewById(R.id.batch_bar);
        fabAdd = findViewById(R.id.fab_add);
        summary = findViewById(R.id.summary);
        empty = findViewById(R.id.empty);
        TextInputEditText search = findViewById(R.id.search);
        ChipGroup chips = findViewById(R.id.status_chips);
        ChipGroup genderChips = findViewById(R.id.gender_chips);
        RecyclerView list = findViewById(R.id.list);

        adapter = new StudentAdapter(
                item -> startActivity(new Intent(this, StudentDetailActivity.class)
                        .putExtra(StudentDetailActivity.EXTRA_STUDENT_ID, item.student.id)),
                item -> {
                    if (!adapter.isSelectionMode()) {
                        enterSelectionMode();
                    }
                    adapter.toggleSelection(item.student.id);
                },
                this::updateSelectionUi);
        list.setLayoutManager(new LinearLayoutManager(this));
        list.setAdapter(adapter);

        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                if (adapter.isSelectionMode()) {
                    exitSelectionMode();
                } else {
                    setEnabled(false);
                    getOnBackPressedDispatcher().onBackPressed();
                }
            }
        });

        viewModel = new ViewModelProvider(this).get(StudentListViewModel.class);
        viewModel.students().observe(this, students -> {
            adapter.submitList(students);
            adapter.retainVisible(students);
            showSummary(students);
        });
        viewModel.batchOutcome().observe(this, event -> {
            StudentListViewModel.BatchOutcome outcome = event.getContentIfNotHandled();
            if (outcome != null) {
                String msg;
                if (outcome.type == StudentListViewModel.BatchOutcome.TYPE_DELETE) {
                    msg = getString(R.string.msg_batch_deleted, outcome.count);
                } else if (outcome.type == StudentListViewModel.BatchOutcome.TYPE_ARCHIVE) {
                    msg = getString(R.string.msg_batch_archived, outcome.count);
                } else {
                    msg = outcome.count == 0
                            ? getString(R.string.msg_batch_checked_out_none)
                            : getString(R.string.msg_batch_checked_out, outcome.count);
                }
                Toast.makeText(this, msg, Toast.LENGTH_SHORT).show();
                exitSelectionMode();
            }
        });
        viewModel.exportPayload().observe(this, event -> {
            StudentListViewModel.ExportPayload payload = event.getContentIfNotHandled();
            if (payload == null) {
                return;
            }
            if (payload.count == 0) {
                Toast.makeText(this, R.string.msg_export_empty, Toast.LENGTH_SHORT).show();
                return;
            }
            pendingExport = payload;
            exportCsvLauncher.launch(CheckInCsvExporter.defaultFileName());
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
        addChip(chips, R.string.filter_archived, StudentDao.STATUS_ARCHIVED);
        chips.setOnCheckedStateChangeListener((group, checkedIds) -> {
            if (!checkedIds.isEmpty()) {
                Chip chip = group.findViewById(checkedIds.get(0));
                viewModel.setStatus((Integer) chip.getTag());
            }
        });

        addGenderChip(genderChips, R.string.filter_all, null);
        addGenderChip(genderChips, R.string.gender_male, Gender.MALE);
        addGenderChip(genderChips, R.string.gender_female, Gender.FEMALE);
        genderChips.setOnCheckedStateChangeListener((group, checkedIds) -> {
            if (!checkedIds.isEmpty()) {
                Chip chip = group.findViewById(checkedIds.get(0));
                viewModel.setGender((String) chip.getTag());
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

        fabAdd.setOnClickListener(v -> showAddOptions());
        findViewById(R.id.btn_batch_select_all).setOnClickListener(v -> adapter.selectAllCurrent());
        findViewById(R.id.btn_batch_check_out).setOnClickListener(v -> confirmBatchCheckOut());
        findViewById(R.id.btn_batch_archive).setOnClickListener(v -> confirmBatchArchive());
        findViewById(R.id.btn_batch_delete).setOnClickListener(v -> confirmBatchDelete());
    }

    private void showAddOptions() {
        BottomSheetDialog dialog = new BottomSheetDialog(this);
        View sheet = getLayoutInflater().inflate(R.layout.dialog_add_options, null);
        ((TextView) sheet.findViewById(R.id.sheet_title)).setText(R.string.student_add_sheet_title);
        ((TextView) sheet.findViewById(R.id.option_single_title)).setText(R.string.student_add_single);
        ((TextView) sheet.findViewById(R.id.option_single_desc)).setText(R.string.student_add_single_desc);
        ((TextView) sheet.findViewById(R.id.option_batch_title)).setText(R.string.student_import_title);
        ((TextView) sheet.findViewById(R.id.option_batch_desc)).setText(R.string.student_import_desc);

        sheet.findViewById(R.id.option_single).setOnClickListener(v -> {
            dialog.dismiss();
            startActivity(new Intent(this, StudentEditActivity.class));
        });
        sheet.findViewById(R.id.option_batch).setOnClickListener(v -> {
            dialog.dismiss();
            startActivity(new Intent(this, StudentImportActivity.class));
        });
        dialog.setContentView(sheet);
        dialog.show();
    }

    private void enterSelectionMode() {
        adapter.setSelectionMode(true);
        batchBar.setVisibility(View.VISIBLE);
        fabAdd.setVisibility(View.GONE);
        toolbar.getMenu().setGroupVisible(0, false);
        updateSelectionUi(adapter.selectedIds().size());
    }

    private void exitSelectionMode() {
        adapter.setSelectionMode(false);
        batchBar.setVisibility(View.GONE);
        fabAdd.setVisibility(View.VISIBLE);
        toolbar.getMenu().setGroupVisible(0, true);
        toolbar.setTitle(R.string.student_list_title);
    }

    private void updateSelectionUi(int count) {
        if (adapter.isSelectionMode()) {
            toolbar.setTitle(getString(R.string.multi_select_title, count));
        }
    }

    private void confirmBatchCheckOut() {
        List<Long> ids = adapter.selectedIds();
        if (ids.isEmpty()) {
            Toast.makeText(this, R.string.msg_select_students_first, Toast.LENGTH_SHORT).show();
            return;
        }
        new AlertDialog.Builder(this)
                .setTitle(R.string.action_batch_check_out)
                .setMessage(getString(R.string.batch_check_out_message, ids.size()))
                .setNegativeButton(R.string.cancel, null)
                .setPositiveButton(R.string.action_batch_check_out, (d, w) -> viewModel.checkOutBatch(ids))
                .show();
    }

    private void confirmBatchArchive() {
        List<Long> ids = adapter.selectedIds();
        if (ids.isEmpty()) {
            Toast.makeText(this, R.string.msg_select_students_first, Toast.LENGTH_SHORT).show();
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
                .setTitle(getString(R.string.batch_archive_title, ids.size()))
                .setItems(labels, (d, which) -> viewModel.archiveBatch(ids, statuses[which]))
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

    private void confirmBatchDelete() {
        List<Long> ids = adapter.selectedIds();
        if (ids.isEmpty()) {
            Toast.makeText(this, R.string.msg_select_students_first, Toast.LENGTH_SHORT).show();
            return;
        }
        new AlertDialog.Builder(this)
                .setTitle(R.string.action_batch_delete)
                .setMessage(getString(R.string.batch_delete_message, ids.size()))
                .setNegativeButton(R.string.cancel, null)
                .setPositiveButton(R.string.action_batch_delete, (d, w) -> viewModel.deleteBatch(ids))
                .show();
    }

    private void addChip(ChipGroup group, int textRes, int status) {
        Chip chip = (Chip) getLayoutInflater().inflate(R.layout.chip_filter, group, false);
        chip.setId(View.generateViewId());
        chip.setText(textRes);
        chip.setTag(status);
        chip.setChecked(status == viewModel.status());
        group.addView(chip);
    }

    private void addGenderChip(ChipGroup group, int textRes, String gender) {
        Chip chip = (Chip) getLayoutInflater().inflate(R.layout.chip_filter, group, false);
        chip.setId(View.generateViewId());
        chip.setText(textRes);
        chip.setTag(gender);
        String current = viewModel.gender();
        chip.setChecked(gender == null ? current == null : gender.equals(current));
        group.addView(chip);
    }

    private void writeCsv(Uri uri, StudentListViewModel.ExportPayload payload) {
        AppExecutors.io().execute(() -> {
            try (OutputStream os = getContentResolver().openOutputStream(uri)) {
                if (os == null) {
                    runOnUiThread(() -> Toast.makeText(this, R.string.err_export_failed, Toast.LENGTH_SHORT).show());
                    return;
                }
                os.write(payload.csv.getBytes(StandardCharsets.UTF_8));
                os.flush();
                runOnUiThread(() -> Toast.makeText(this,
                        getString(R.string.msg_export_ok, payload.count), Toast.LENGTH_LONG).show());
            } catch (Exception e) {
                runOnUiThread(() -> Toast.makeText(this, R.string.err_export_failed, Toast.LENGTH_SHORT).show());
            }
        });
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
