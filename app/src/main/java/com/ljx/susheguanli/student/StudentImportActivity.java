package com.ljx.susheguanli.student;

import android.net.Uri;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;

import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.button.MaterialButton;
import com.ljx.susheguanli.R;
import com.ljx.susheguanli.common.AppExecutors;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.util.List;

/**
 * 批量导入学生：支持 SAF 选择 CSV 文件（无需存储权限）和直接粘贴多行文本。
 */
public class StudentImportActivity extends AppCompatActivity {
    private static final int MAX_PREVIEW_ISSUES = 20;

    private StudentImportViewModel viewModel;
    private EditText input;
    private TextView preview;
    private MaterialButton btnImport;
    private MaterialButton btnPickCsv;
    private MaterialButton btnSample;

    private final ActivityResultLauncher<String[]> pickCsvLauncher =
            registerForActivityResult(new ActivityResultContracts.OpenDocument(), uri -> {
                if (uri != null) {
                    loadCsvFromUri(uri);
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_student_import);

        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        toolbar.setNavigationOnClickListener(v -> finish());

        input = findViewById(R.id.import_input);
        preview = findViewById(R.id.preview);
        btnImport = findViewById(R.id.btn_import);
        CheckBox cbOverwrite = findViewById(R.id.cb_overwrite);
        btnPickCsv = findViewById(R.id.btn_pick_csv);
        btnSample = findViewById(R.id.btn_sample);

        input.addTextChangedListener(new TextWatcher() {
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
        });
        updatePreview();

        btnPickCsv.setOnClickListener(v -> pickCsvLauncher.launch(new String[]{
                "text/*",
                "application/csv",
                "application/vnd.ms-excel",
                "application/octet-stream"
        }));
        btnSample.setOnClickListener(v -> {
            input.setText(StudentImportParser.SAMPLE_TEXT);
            input.setSelection(input.getText().length());
        });

        viewModel = new ViewModelProvider(this).get(StudentImportViewModel.class);
        viewModel.importing().observe(this, busy -> {
            btnImport.setEnabled(!busy);
            btnPickCsv.setEnabled(!busy);
            btnSample.setEnabled(!busy);
        });
        viewModel.report().observe(this, event -> {
            StudentImportViewModel.Report report = event.getContentIfNotHandled();
            if (report != null) {
                showReport(report);
            }
        });

        btnImport.setOnClickListener(v -> {
            String text = input.getText().toString();
            if (text.trim().isEmpty()) {
                Toast.makeText(this, R.string.err_import_empty, Toast.LENGTH_SHORT).show();
                return;
            }
            viewModel.importText(text, cbOverwrite.isChecked());
        });
    }

    private void loadCsvFromUri(Uri uri) {
        AppExecutors.io().execute(() -> {
            try (InputStream is = getContentResolver().openInputStream(uri)) {
                if (is == null) {
                    runOnUiThread(() -> Toast.makeText(this, R.string.err_import_read_failed, Toast.LENGTH_SHORT).show());
                    return;
                }
                ByteArrayOutputStream buffer = new ByteArrayOutputStream();
                byte[] chunk = new byte[4096];
                int n;
                while ((n = is.read(chunk)) != -1) {
                    buffer.write(chunk, 0, n);
                }
                byte[] bytes = buffer.toByteArray();
                String text = new String(bytes, StandardCharsets.UTF_8);
                // Windows Excel 导出的 CSV 常用 GBK 编码，若 UTF-8 解码出现替换符则回退 GB18030
                if (text.indexOf('\uFFFD') >= 0) {
                    text = new String(bytes, Charset.forName("GB18030"));
                }
                String content = text;
                runOnUiThread(() -> {
                    input.setText(content);
                    Toast.makeText(this, R.string.msg_import_loaded, Toast.LENGTH_SHORT).show();
                });
            } catch (Exception e) {
                runOnUiThread(() -> Toast.makeText(this, R.string.err_import_read_failed, Toast.LENGTH_SHORT).show());
            }
        });
    }

    private void updatePreview() {
        String text = input.getText().toString();
        if (text.trim().isEmpty()) {
            preview.setText(R.string.student_import_preview_empty);
            return;
        }
        StudentImportParser.ParseResult parsed = StudentImportParser.parse(text);
        preview.setText(getString(R.string.student_import_preview,
                parsed.validRows.size(), parsed.skipped.size(), parsed.errors.size()));
    }

    private void showReport(StudentImportViewModel.Report report) {
        StringBuilder sb = new StringBuilder();
        sb.append(getString(R.string.msg_import_summary_ext,
                report.added, report.updated, report.skipped.size(), report.errors.size()));

        appendIssues(sb, getString(R.string.import_skipped_title), report.skipped);
        appendIssues(sb, getString(R.string.import_errors_title), report.errors);

        boolean shouldFinish = report.added > 0 || report.updated > 0;
        new AlertDialog.Builder(this)
                .setTitle(R.string.student_import_result_title)
                .setMessage(sb.toString())
                .setCancelable(false)
                .setPositiveButton(R.string.ok, (d, w) -> {
                    if (shouldFinish) {
                        finish();
                    }
                })
                .show();
    }

    private void appendIssues(StringBuilder sb, String title, List<StudentImportParser.Issue> issues) {
        if (issues.isEmpty()) {
            return;
        }
        sb.append("\n\n").append(title).append("\n");
        int limit = Math.min(issues.size(), MAX_PREVIEW_ISSUES);
        for (int i = 0; i < limit; i++) {
            StudentImportParser.Issue issue = issues.get(i);
            sb.append(getString(R.string.import_issue_line,
                    issue.lineNumber, issue.detail, getString(issue.messageRes))).append("\n");
        }
        if (issues.size() > limit) {
            sb.append(getString(R.string.import_issue_more, issues.size()));
        } else {
            sb.setLength(sb.length() - 1);
        }
    }
}
