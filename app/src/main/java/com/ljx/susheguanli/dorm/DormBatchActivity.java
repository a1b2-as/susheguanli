package com.ljx.susheguanli.dorm;

import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.RadioGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;

import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.MaterialAutoCompleteTextView;
import com.google.android.material.textfield.TextInputLayout;
import com.ljx.susheguanli.R;
import com.ljx.susheguanli.data.entity.Gender;

/**
 * 批量生成宿舍：按楼栋、楼层范围、每层房间数一键生成，并实时预览。
 */
public class DormBatchActivity extends AppCompatActivity {
    private DormBatchViewModel viewModel;
    private TextInputLayout buildingLayout;
    private TextInputLayout startFloorLayout;
    private TextInputLayout endFloorLayout;
    private TextInputLayout roomsPerFloorLayout;
    private TextInputLayout capacityLayout;
    private MaterialAutoCompleteTextView building;
    private EditText startFloor;
    private EditText endFloor;
    private EditText roomsPerFloor;
    private EditText capacity;
    private EditText note;
    private RadioGroup gender;
    private TextView genderError;
    private TextView preview;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_dorm_batch);

        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        toolbar.setNavigationOnClickListener(v -> finish());

        buildingLayout = findViewById(R.id.building_layout);
        startFloorLayout = findViewById(R.id.start_floor_layout);
        endFloorLayout = findViewById(R.id.end_floor_layout);
        roomsPerFloorLayout = findViewById(R.id.rooms_per_floor_layout);
        capacityLayout = findViewById(R.id.capacity_layout);
        building = findViewById(R.id.building);
        startFloor = findViewById(R.id.start_floor);
        endFloor = findViewById(R.id.end_floor);
        roomsPerFloor = findViewById(R.id.rooms_per_floor);
        capacity = findViewById(R.id.capacity);
        note = findViewById(R.id.note);
        gender = findViewById(R.id.gender);
        genderError = findViewById(R.id.gender_error);
        preview = findViewById(R.id.preview);
        MaterialButton generate = findViewById(R.id.generate);

        if (savedInstanceState == null) {
            startFloor.setText("1");
            endFloor.setText("5");
            roomsPerFloor.setText("6");
            capacity.setText("4");
            gender.check(R.id.gender_male);
        }

        TextWatcher previewWatcher = new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
            }

            @Override
            public void afterTextChanged(Editable s) {
                updatePreview();
            }
        };
        startFloor.addTextChangedListener(previewWatcher);
        endFloor.addTextChangedListener(previewWatcher);
        roomsPerFloor.addTextChangedListener(previewWatcher);
        capacity.addTextChangedListener(previewWatcher);
        updatePreview();

        viewModel = new ViewModelProvider(this).get(DormBatchViewModel.class);
        viewModel.buildings().observe(this, list -> building.setAdapter(
                new ArrayAdapter<>(this, android.R.layout.simple_dropdown_item_1line, list)));
        viewModel.saving().observe(this, saving -> generate.setEnabled(!saving));
        viewModel.outcome().observe(this, event -> {
            DormBatchViewModel.Outcome outcome = event.getContentIfNotHandled();
            if (outcome == null) {
                return;
            }
            if (!outcome.valid) {
                showError(outcome.field, outcome.messageRes);
                return;
            }
            if (outcome.added == 0) {
                Toast.makeText(this, getString(R.string.msg_dorm_batch_all_skipped, outcome.skipped),
                        Toast.LENGTH_LONG).show();
                return;
            }
            String message = outcome.skipped == 0
                    ? getString(R.string.msg_dorm_batch_added, outcome.added)
                    : getString(R.string.msg_dorm_batch_partial, outcome.added, outcome.skipped);
            Toast.makeText(this, message, Toast.LENGTH_LONG).show();
            finish();
        });

        generate.setOnClickListener(v -> {
            clearErrors();
            viewModel.generate(readForm());
        });
    }

    private void updatePreview() {
        DormBatchPlanner.Preview info = DormBatchPlanner.preview(
                startFloor.getText().toString(),
                endFloor.getText().toString(),
                roomsPerFloor.getText().toString(),
                capacity.getText().toString());
        if (info == null) {
            preview.setText(R.string.dorm_batch_preview_invalid);
        } else {
            preview.setText(getString(R.string.dorm_batch_preview,
                    info.count, info.firstRoom, info.lastRoom, info.totalBeds));
        }
    }

    private DormBatchPlanner.Form readForm() {
        DormBatchPlanner.Form form = new DormBatchPlanner.Form();
        form.building = building.getText().toString().trim();
        form.startFloor = startFloor.getText().toString().trim();
        form.endFloor = endFloor.getText().toString().trim();
        form.roomsPerFloor = roomsPerFloor.getText().toString().trim();
        form.capacity = capacity.getText().toString().trim();
        int checked = gender.getCheckedRadioButtonId();
        form.gender = checked == R.id.gender_female ? Gender.FEMALE
                : checked == R.id.gender_male ? Gender.MALE : null;
        form.note = note.getText().toString().trim();
        return form;
    }

    private void clearErrors() {
        buildingLayout.setError(null);
        startFloorLayout.setError(null);
        endFloorLayout.setError(null);
        roomsPerFloorLayout.setError(null);
        capacityLayout.setError(null);
        genderError.setVisibility(View.GONE);
    }

    private void showError(DormBatchPlanner.Field field, int messageRes) {
        switch (field) {
            case BUILDING:
                buildingLayout.setError(getString(messageRes));
                building.requestFocus();
                break;
            case START_FLOOR:
                startFloorLayout.setError(getString(messageRes));
                startFloor.requestFocus();
                break;
            case END_FLOOR:
                endFloorLayout.setError(getString(messageRes));
                endFloor.requestFocus();
                break;
            case ROOMS_PER_FLOOR:
                roomsPerFloorLayout.setError(getString(messageRes));
                roomsPerFloor.requestFocus();
                break;
            case CAPACITY:
                capacityLayout.setError(getString(messageRes));
                capacity.requestFocus();
                break;
            case GENDER:
                genderError.setText(messageRes);
                genderError.setVisibility(View.VISIBLE);
                break;
        }
    }
}
