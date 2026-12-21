package com.ljx.susheguanli.inspection;

import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.RadioGroup;
import android.widget.Spinner;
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
import com.ljx.susheguanli.data.entity.Dorm;
import com.ljx.susheguanli.data.entity.DormInspection;

import java.util.List;

/**
 * 卫生检查与晚归/违纪记录页。
 */
public class InspectionListActivity extends AppCompatActivity {
    private InspectionListViewModel viewModel;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_inspection_list);

        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        toolbar.setNavigationOnClickListener(v -> finish());

        TextView summary = findViewById(R.id.summary);
        TextView empty = findViewById(R.id.empty);
        TextInputEditText search = findViewById(R.id.search);
        ChipGroup chips = findViewById(R.id.type_chips);
        RecyclerView list = findViewById(R.id.list);

        InspectionAdapter adapter = new InspectionAdapter(this::confirmDelete);
        list.setLayoutManager(new LinearLayoutManager(this));
        list.setAdapter(adapter);

        viewModel = new ViewModelProvider(this).get(InspectionListViewModel.class);
        viewModel.records().observe(this, records -> {
            adapter.submitList(records);
            int scoreSum = 0;
            int scoreCount = 0;
            for (DormInspection r : records) {
                if (DormInspection.TYPE_HYGIENE.equals(r.type) && r.score != null) {
                    scoreSum += r.score;
                    scoreCount++;
                }
            }
            summary.setText(scoreCount > 0
                    ? getString(R.string.inspection_summary_avg, records.size(), scoreSum / scoreCount)
                    : getString(R.string.inspection_summary, records.size()));
            empty.setVisibility(records.isEmpty() ? View.VISIBLE : View.GONE);
            empty.setText(viewModel.isFiltering() ? R.string.inspection_empty_filtered : R.string.inspection_empty);
        });
        viewModel.message().observe(this, event -> {
            Integer msg = event.getContentIfNotHandled();
            if (msg != null) {
                Toast.makeText(this, msg, Toast.LENGTH_SHORT).show();
            }
        });
        viewModel.dormsForCreate().observe(this, event -> {
            List<Dorm> dorms = event.getContentIfNotHandled();
            if (dorms != null) {
                showCreateDialog(dorms);
            }
        });

        addChip(chips, R.string.filter_all, null);
        addChip(chips, R.string.inspection_type_hygiene, DormInspection.TYPE_HYGIENE);
        addChip(chips, R.string.inspection_type_late, DormInspection.TYPE_LATE);
        addChip(chips, R.string.inspection_type_violation, DormInspection.TYPE_VIOLATION);
        chips.setOnCheckedStateChangeListener((group, checkedIds) -> {
            if (!checkedIds.isEmpty()) {
                Chip chip = group.findViewById(checkedIds.get(0));
                viewModel.setType((String) chip.getTag());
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

        findViewById(R.id.fab_add).setOnClickListener(v -> viewModel.loadDormsForCreate());
    }

    private void addChip(ChipGroup group, int textRes, String type) {
        Chip chip = (Chip) getLayoutInflater().inflate(R.layout.chip_filter, group, false);
        chip.setId(View.generateViewId());
        chip.setText(textRes);
        chip.setTag(type);
        String current = viewModel.type();
        chip.setChecked(type == null ? current == null : type.equals(current));
        group.addView(chip);
    }

    private void showCreateDialog(List<Dorm> dorms) {
        if (dorms.isEmpty()) {
            Toast.makeText(this, R.string.err_repair_no_dorms, Toast.LENGTH_SHORT).show();
            return;
        }
        View view = getLayoutInflater().inflate(R.layout.dialog_create_inspection, null);
        Spinner spDorm = view.findViewById(R.id.spinner_dorm);
        RadioGroup rgType = view.findViewById(R.id.type_group);
        View scoreLayout = view.findViewById(R.id.score_layout);
        View studentSection = view.findViewById(R.id.student_section);
        EditText etScore = view.findViewById(R.id.score);
        EditText etStudentNo = view.findViewById(R.id.student_no);
        EditText etStudentName = view.findViewById(R.id.student_name);
        EditText etNote = view.findViewById(R.id.note);

        String[] names = new String[dorms.size()];
        for (int i = 0; i < dorms.size(); i++) {
            names[i] = dorms.get(i).displayName();
        }
        spDorm.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, names));
        etScore.setText("90");
        rgType.check(R.id.type_hygiene);
        rgType.setOnCheckedChangeListener((g, checkedId) -> {
            boolean hygiene = checkedId == R.id.type_hygiene;
            scoreLayout.setVisibility(hygiene ? View.VISIBLE : View.GONE);
            studentSection.setVisibility(hygiene ? View.GONE : View.VISIBLE);
        });

        new AlertDialog.Builder(this)
                .setTitle(R.string.inspection_add_title)
                .setView(view)
                .setNegativeButton(R.string.cancel, null)
                .setPositiveButton(R.string.save, (d, w) -> {
                    int id = rgType.getCheckedRadioButtonId();
                    String type = id == R.id.type_late ? DormInspection.TYPE_LATE
                            : id == R.id.type_violation ? DormInspection.TYPE_VIOLATION
                            : DormInspection.TYPE_HYGIENE;
                    viewModel.addRecord(
                            dorms.get(spDorm.getSelectedItemPosition()),
                            type,
                            etScore.getText().toString(),
                            etStudentNo.getText().toString(),
                            etStudentName.getText().toString(),
                            etNote.getText().toString());
                })
                .show();
    }

    private void confirmDelete(DormInspection item) {
        if (!viewModel.session().canManageBuilding(item.building)) {
            Toast.makeText(this, R.string.err_no_building_permission, Toast.LENGTH_SHORT).show();
            return;
        }
        new AlertDialog.Builder(this)
                .setTitle(R.string.delete)
                .setMessage(getString(R.string.inspection_delete_message, item.dormName, DormInspection.typeLabel(item.type)))
                .setNegativeButton(R.string.cancel, null)
                .setPositiveButton(R.string.delete, (d, w) -> viewModel.deleteRecord(item))
                .show();
    }
}
