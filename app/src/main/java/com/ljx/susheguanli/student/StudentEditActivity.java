package com.ljx.susheguanli.student;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.EditText;
import android.widget.RadioGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;

import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputLayout;
import com.ljx.susheguanli.R;
import com.ljx.susheguanli.data.entity.Gender;
import com.ljx.susheguanli.data.entity.Student;

/**
 * 新增或编辑学生。传入 EXTRA_STUDENT_ID 为编辑；新增成功后直接打开新学生的详情，方便马上分配宿舍。
 */
public class StudentEditActivity extends AppCompatActivity {
    public static final String EXTRA_STUDENT_ID = "studentId";

    private StudentEditViewModel viewModel;
    private TextInputLayout studentNoLayout;
    private TextInputLayout nameLayout;
    private TextInputLayout collegeLayout;
    private TextInputLayout gradeLayout;
    private TextInputLayout classLayout;
    private TextInputLayout counselorLayout;
    private TextInputLayout phoneLayout;
    private EditText studentNo;
    private EditText name;
    private EditText college;
    private EditText grade;
    private EditText className;
    private EditText counselor;
    private EditText phone;
    private RadioGroup gender;
    private TextView genderError;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_student_edit);

        studentNoLayout = findViewById(R.id.student_no_layout);
        nameLayout = findViewById(R.id.name_layout);
        collegeLayout = findViewById(R.id.college_layout);
        gradeLayout = findViewById(R.id.grade_layout);
        classLayout = findViewById(R.id.class_layout);
        counselorLayout = findViewById(R.id.counselor_layout);
        phoneLayout = findViewById(R.id.phone_layout);
        studentNo = findViewById(R.id.student_no);
        name = findViewById(R.id.name);
        college = findViewById(R.id.college);
        grade = findViewById(R.id.grade);
        className = findViewById(R.id.class_name);
        counselor = findViewById(R.id.counselor);
        phone = findViewById(R.id.phone);
        gender = findViewById(R.id.gender);
        genderError = findViewById(R.id.gender_error);
        MaterialButton save = findViewById(R.id.save);

        viewModel = new ViewModelProvider(this).get(StudentEditViewModel.class);
        viewModel.init(getIntent().getLongExtra(EXTRA_STUDENT_ID, 0));

        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        toolbar.setTitle(viewModel.isEditing() ? R.string.student_edit : R.string.student_add);
        toolbar.setNavigationOnClickListener(v -> finish());

        viewModel.loaded().observe(this, s -> {
            if (s == null) {
                Toast.makeText(this, R.string.err_student_missing, Toast.LENGTH_SHORT).show();
                finish();
            } else if (savedInstanceState == null) {
                fill(s);
            }
        });
        viewModel.saving().observe(this, saving -> save.setEnabled(!saving));
        viewModel.outcome().observe(this, event -> {
            StudentEditViewModel.SaveOutcome outcome = event.getContentIfNotHandled();
            if (outcome == null) {
                return;
            }
            if (outcome.success) {
                Toast.makeText(this, outcome.messageRes, Toast.LENGTH_SHORT).show();
                if (!viewModel.isEditing()) {
                    startActivity(new Intent(this, StudentDetailActivity.class)
                            .putExtra(StudentDetailActivity.EXTRA_STUDENT_ID, outcome.studentId));
                }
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

    private void fill(Student s) {
        studentNo.setText(s.studentNo);
        name.setText(s.name);
        gender.check(Gender.FEMALE.equals(s.gender) ? R.id.gender_female : R.id.gender_male);
        college.setText(s.college);
        grade.setText(s.grade);
        className.setText(s.className);
        counselor.setText(s.counselor);
        phone.setText(s.phone);
    }

    private StudentValidator.Form readForm() {
        StudentValidator.Form form = new StudentValidator.Form();
        form.studentNo = studentNo.getText().toString().trim();
        form.name = name.getText().toString().trim();
        int checked = gender.getCheckedRadioButtonId();
        form.gender = checked == R.id.gender_female ? Gender.FEMALE
                : checked == R.id.gender_male ? Gender.MALE : null;
        form.college = college.getText().toString().trim();
        form.grade = grade.getText().toString().trim();
        form.className = className.getText().toString().trim();
        form.counselor = counselor.getText().toString().trim();
        form.phone = phone.getText().toString().trim();
        return form;
    }

    private void clearErrors() {
        studentNoLayout.setError(null);
        nameLayout.setError(null);
        collegeLayout.setError(null);
        gradeLayout.setError(null);
        classLayout.setError(null);
        counselorLayout.setError(null);
        phoneLayout.setError(null);
        genderError.setVisibility(View.GONE);
    }

    private void showError(StudentValidator.Field field, int messageRes) {
        if (field == null) {
            Toast.makeText(this, messageRes, Toast.LENGTH_SHORT).show();
            return;
        }
        switch (field) {
            case STUDENT_NO:
                studentNoLayout.setError(getString(messageRes));
                studentNo.requestFocus();
                break;
            case NAME:
                nameLayout.setError(getString(messageRes));
                name.requestFocus();
                break;
            case GENDER:
                genderError.setText(messageRes);
                genderError.setVisibility(View.VISIBLE);
                break;
            case COLLEGE:
                collegeLayout.setError(getString(messageRes));
                college.requestFocus();
                break;
            case GRADE:
                gradeLayout.setError(getString(messageRes));
                grade.requestFocus();
                break;
            case CLASS_NAME:
                classLayout.setError(getString(messageRes));
                className.requestFocus();
                break;
            case COUNSELOR:
                counselorLayout.setError(getString(messageRes));
                counselor.requestFocus();
                break;
            case PHONE:
                phoneLayout.setError(getString(messageRes));
                phone.requestFocus();
                break;
        }
    }
}
