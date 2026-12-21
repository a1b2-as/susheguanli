package com.ljx.susheguanli.dorm;

import android.os.Bundle;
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
import com.ljx.susheguanli.data.entity.Dorm;
import com.ljx.susheguanli.data.entity.Gender;

/**
 * 新增或编辑宿舍。传入 EXTRA_DORM_ID 为编辑，不传为新增。
 */
public class DormEditActivity extends AppCompatActivity {
    public static final String EXTRA_DORM_ID = "dormId";

    private DormEditViewModel viewModel;
    private TextInputLayout buildingLayout;
    private TextInputLayout roomLayout;
    private TextInputLayout floorLayout;
    private TextInputLayout capacityLayout;
    private MaterialAutoCompleteTextView building;
    private EditText roomNo;
    private EditText floor;
    private EditText capacity;
    private EditText note;
    private RadioGroup gender;
    private RadioGroup dormStatus;
    private TextView genderError;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_dorm_edit);

        buildingLayout = findViewById(R.id.building_layout);
        roomLayout = findViewById(R.id.room_layout);
        floorLayout = findViewById(R.id.floor_layout);
        capacityLayout = findViewById(R.id.capacity_layout);
        building = findViewById(R.id.building);
        roomNo = findViewById(R.id.room_no);
        floor = findViewById(R.id.floor);
        capacity = findViewById(R.id.capacity);
        note = findViewById(R.id.note);
        gender = findViewById(R.id.gender);
        dormStatus = findViewById(R.id.dorm_status);
        genderError = findViewById(R.id.gender_error);
        MaterialButton save = findViewById(R.id.save);

        viewModel = new ViewModelProvider(this).get(DormEditViewModel.class);
        viewModel.init(getIntent().getLongExtra(EXTRA_DORM_ID, 0));

        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        toolbar.setTitle(viewModel.isEditing() ? R.string.dorm_edit : R.string.dorm_add);
        toolbar.setNavigationOnClickListener(v -> finish());

        if (savedInstanceState == null && !viewModel.isEditing()) {
            capacity.setText("4");
            gender.check(R.id.gender_male);
            dormStatus.check(R.id.status_active);
        }

        viewModel.buildings().observe(this, list -> building.setAdapter(
                new ArrayAdapter<>(this, android.R.layout.simple_dropdown_item_1line, list)));
        viewModel.loaded().observe(this, dorm -> {
            if (dorm == null) {
                Toast.makeText(this, R.string.err_dorm_missing, Toast.LENGTH_SHORT).show();
                finish();
            } else if (savedInstanceState == null) {
                fill(dorm);
            }
        });
        viewModel.saving().observe(this, saving -> save.setEnabled(!saving));
        viewModel.outcome().observe(this, event -> {
            DormEditViewModel.SaveOutcome outcome = event.getContentIfNotHandled();
            if (outcome == null) {
                return;
            }
            if (outcome.success) {
                Toast.makeText(this, outcome.messageRes, Toast.LENGTH_SHORT).show();
                finish();
            } else {
                showError(outcome.field, outcome.messageRes);
            }
        });

        save.setOnClickListener(v -> {
            clearErrors();
            viewModel.save(readForm());
        });
    }

    private void fill(Dorm dorm) {
        building.setText(dorm.building, false);
        roomNo.setText(dorm.roomNo);
        floor.setText(String.valueOf(dorm.floor));
        capacity.setText(String.valueOf(dorm.capacity));
        gender.check(Gender.FEMALE.equals(dorm.gender) ? R.id.gender_female : R.id.gender_male);
        if (Dorm.STATUS_MAINTENANCE.equals(dorm.status)) {
            dormStatus.check(R.id.status_maintenance);
        } else if (Dorm.STATUS_DISABLED.equals(dorm.status)) {
            dormStatus.check(R.id.status_disabled);
        } else {
            dormStatus.check(R.id.status_active);
        }
        note.setText(dorm.note);
    }

    private DormValidator.Form readForm() {
        DormValidator.Form form = new DormValidator.Form();
        form.building = building.getText().toString().trim();
        form.roomNo = roomNo.getText().toString().trim();
        form.floor = floor.getText().toString().trim();
        form.capacity = capacity.getText().toString().trim();
        int checked = gender.getCheckedRadioButtonId();
        form.gender = checked == R.id.gender_female ? Gender.FEMALE
                : checked == R.id.gender_male ? Gender.MALE : null;
        int statusId = dormStatus.getCheckedRadioButtonId();
        form.status = statusId == R.id.status_maintenance ? Dorm.STATUS_MAINTENANCE
                : statusId == R.id.status_disabled ? Dorm.STATUS_DISABLED : Dorm.STATUS_ACTIVE;
        form.note = note.getText().toString().trim();
        return form;
    }

    private void clearErrors() {
        buildingLayout.setError(null);
        roomLayout.setError(null);
        floorLayout.setError(null);
        capacityLayout.setError(null);
        genderError.setVisibility(View.GONE);
    }

    private void showError(DormValidator.Field field, int messageRes) {
        if (field == null) {
            Toast.makeText(this, messageRes, Toast.LENGTH_SHORT).show();
            return;
        }
        switch (field) {
            case BUILDING:
                buildingLayout.setError(getString(messageRes));
                building.requestFocus();
                break;
            case ROOM_NO:
                roomLayout.setError(getString(messageRes));
                roomNo.requestFocus();
                break;
            case FLOOR:
                floorLayout.setError(getString(messageRes));
                floor.requestFocus();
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
