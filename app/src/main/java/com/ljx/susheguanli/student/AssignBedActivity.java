package com.ljx.susheguanli.student;

import android.os.Bundle;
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
import com.ljx.susheguanli.data.entity.Gender;
import com.ljx.susheguanli.data.entity.Student;
import com.ljx.susheguanli.dorm.DormAdapter;

/**
 * 给学生选宿舍和床位：列出性别相符、还有空床的宿舍，点一间后再选床位号。
 * 学生已入住时就是调宿。
 */
public class AssignBedActivity extends AppCompatActivity {
    public static final String EXTRA_STUDENT_ID = "studentId";

    private AssignBedViewModel viewModel;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_assign_bed);
        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        toolbar.setNavigationOnClickListener(v -> finish());
        TextView hint = findViewById(R.id.hint);
        TextView empty = findViewById(R.id.empty);
        RecyclerView list = findViewById(R.id.list);

        viewModel = new ViewModelProvider(this).get(AssignBedViewModel.class);
        viewModel.init(getIntent().getLongExtra(EXTRA_STUDENT_ID, 0));

        DormAdapter adapter = new DormAdapter(viewModel::pickDorm);
        list.setLayoutManager(new LinearLayoutManager(this));
        list.setAdapter(adapter);

        viewModel.student().observe(this, s -> {
            if (s == null) {
                Toast.makeText(this, R.string.err_student_missing, Toast.LENGTH_SHORT).show();
                finish();
                return;
            }
            toolbar.setTitle(s.isCheckedIn() ? R.string.action_move : R.string.action_assign);
            String dormType = getString(Gender.FEMALE.equals(s.gender) ? R.string.dorm_female : R.string.dorm_male);
            hint.setText(getString(R.string.assign_hint, s.name, Gender.label(s.gender), dormType));
        });
        viewModel.dorms().observe(this, dorms -> {
            adapter.submitList(dorms);
            empty.setVisibility(dorms.isEmpty() ? View.VISIBLE : View.GONE);
        });
        viewModel.bedChoice().observe(this, event -> {
            AssignBedViewModel.BedChoice choice = event.getContentIfNotHandled();
            if (choice != null) {
                showBedDialog(choice);
            }
        });
        viewModel.result().observe(this, event -> {
            BedAssignment.Result result = event.getContentIfNotHandled();
            if (result == null) {
                return;
            }
            Toast.makeText(this, result.messageRes, Toast.LENGTH_SHORT).show();
            if (result == BedAssignment.Result.OK) {
                finish();
            }
        });
    }

    private void showBedDialog(AssignBedViewModel.BedChoice choice) {
        if (choice.emptyBeds.isEmpty()) {
            // 列表刷新前床位刚好被别人占了
            Toast.makeText(this, R.string.err_assign_bed_taken, Toast.LENGTH_SHORT).show();
            return;
        }
        String[] labels = new String[choice.emptyBeds.size()];
        for (int i = 0; i < labels.length; i++) {
            labels[i] = getString(R.string.bed_number, choice.emptyBeds.get(i));
        }
        new AlertDialog.Builder(this)
                .setTitle(getString(R.string.assign_pick_bed, choice.dorm.dorm.displayName()))
                .setItems(labels, (d, which) -> viewModel.assign(choice.dorm.dorm.id, choice.emptyBeds.get(which)))
                .setNegativeButton(R.string.cancel, null)
                .show();
    }
}
