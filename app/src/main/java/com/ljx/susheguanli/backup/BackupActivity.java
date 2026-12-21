package com.ljx.susheguanli.backup;

import android.net.Uri;
import android.os.Bundle;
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
import com.ljx.susheguanli.auth.SessionManager;
import com.ljx.susheguanli.common.AppExecutors;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;

/**
 * 数据备份与恢复（通过系统 SAF 文件选择器读写 JSON，无需存储权限）。
 */
public class BackupActivity extends AppCompatActivity {
    private BackupViewModel viewModel;
    private DatabaseBackupRepository.ExportResult pendingExport;
    private Integer dormCount = 0;
    private Integer studentCount = 0;
    private Integer recordCount = 0;
    private Integer repairCount = 0;
    private Integer inspectionCount = 0;

    private final ActivityResultLauncher<String> exportLauncher =
            registerForActivityResult(new ActivityResultContracts.CreateDocument("application/json"), uri -> {
                DatabaseBackupRepository.ExportResult result = pendingExport;
                pendingExport = null;
                if (uri != null && result != null) {
                    writeBackup(uri, result);
                }
            });

    private final ActivityResultLauncher<String[]> importLauncher =
            registerForActivityResult(new ActivityResultContracts.OpenDocument(), uri -> {
                if (uri != null) {
                    readAndConfirmRestore(uri);
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (!new SessionManager(this).isAdmin()) {
            Toast.makeText(this, R.string.err_admin_only, Toast.LENGTH_SHORT).show();
            finish();
            return;
        }
        setContentView(R.layout.activity_backup);

        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        toolbar.setNavigationOnClickListener(v -> finish());

        TextView summary = findViewById(R.id.current_summary);
        MaterialButton btnExport = findViewById(R.id.btn_export_backup);
        MaterialButton btnRestore = findViewById(R.id.btn_restore_backup);

        viewModel = new ViewModelProvider(this).get(BackupViewModel.class);
        Runnable updateSummary = () -> summary.setText(getString(
                R.string.backup_current_summary_ext, dormCount, studentCount, recordCount, repairCount, inspectionCount));
        viewModel.dormCount().observe(this, c -> {
            dormCount = c == null ? 0 : c;
            updateSummary.run();
        });
        viewModel.studentCount().observe(this, c -> {
            studentCount = c == null ? 0 : c;
            updateSummary.run();
        });
        viewModel.recordCount().observe(this, c -> {
            recordCount = c == null ? 0 : c;
            updateSummary.run();
        });
        viewModel.repairCount().observe(this, c -> {
            repairCount = c == null ? 0 : c;
            updateSummary.run();
        });
        viewModel.inspectionCount().observe(this, c -> {
            inspectionCount = c == null ? 0 : c;
            updateSummary.run();
        });
        viewModel.busy().observe(this, busy -> {
            btnExport.setEnabled(!busy);
            btnRestore.setEnabled(!busy);
        });
        viewModel.exportReady().observe(this, event -> {
            DatabaseBackupRepository.ExportResult result = event.getContentIfNotHandled();
            if (result != null) {
                pendingExport = result;
                exportLauncher.launch(DatabaseBackupRepository.defaultFileName());
            }
        });
        viewModel.restoreDone().observe(this, event -> {
            DatabaseBackupRepository.Snapshot snap = event.getContentIfNotHandled();
            if (snap != null) {
                Toast.makeText(this, getString(R.string.msg_backup_restored_ext,
                        snap.dorms.size(), snap.students.size(), snap.stayRecords.size(),
                        snap.repairTickets.size(), snap.inspections.size()),
                        Toast.LENGTH_LONG).show();
            }
        });
        viewModel.error().observe(this, event -> {
            String msg = event.getContentIfNotHandled();
            if (msg != null) {
                Toast.makeText(this, msg, Toast.LENGTH_LONG).show();
            }
        });

        btnExport.setOnClickListener(v -> viewModel.prepareExport());
        btnRestore.setOnClickListener(v -> importLauncher.launch(new String[]{
                "application/json",
                "text/*",
                "application/octet-stream"
        }));
    }

    private void writeBackup(Uri uri, DatabaseBackupRepository.ExportResult result) {
        AppExecutors.io().execute(() -> {
            try (OutputStream os = getContentResolver().openOutputStream(uri)) {
                if (os == null) {
                    runOnUiThread(() -> Toast.makeText(this, R.string.err_backup_write_failed, Toast.LENGTH_SHORT).show());
                    return;
                }
                os.write(result.json.getBytes(StandardCharsets.UTF_8));
                os.flush();
                runOnUiThread(() -> Toast.makeText(this,
                        getString(R.string.msg_backup_exported_ext,
                                result.dormCount, result.studentCount, result.recordCount,
                                result.repairCount, result.inspectionCount),
                        Toast.LENGTH_LONG).show());
            } catch (Exception e) {
                runOnUiThread(() -> Toast.makeText(this, R.string.err_backup_write_failed, Toast.LENGTH_SHORT).show());
            }
        });
    }

    private void readAndConfirmRestore(Uri uri) {
        AppExecutors.io().execute(() -> {
            try (InputStream is = getContentResolver().openInputStream(uri)) {
                if (is == null) {
                    runOnUiThread(() -> Toast.makeText(this, R.string.err_backup_read_failed, Toast.LENGTH_SHORT).show());
                    return;
                }
                ByteArrayOutputStream buffer = new ByteArrayOutputStream();
                byte[] chunk = new byte[4096];
                int n;
                while ((n = is.read(chunk)) != -1) {
                    buffer.write(chunk, 0, n);
                }
                DatabaseBackupRepository.Snapshot snap =
                        DatabaseBackupRepository.parse(buffer.toString("UTF-8"));
                runOnUiThread(() -> showRestoreConfirm(snap));
            } catch (Exception e) {
                runOnUiThread(() -> Toast.makeText(this,
                        getString(R.string.err_backup_invalid, e.getMessage()),
                        Toast.LENGTH_LONG).show());
            }
        });
    }

    private void showRestoreConfirm(DatabaseBackupRepository.Snapshot snap) {
        new AlertDialog.Builder(this)
                .setTitle(R.string.backup_restore_confirm_title)
                .setMessage(getString(R.string.backup_restore_confirm_message_ext,
                        snap.exportedAt,
                        snap.dorms.size(),
                        snap.students.size(),
                        snap.stayRecords.size(),
                        snap.repairTickets.size(),
                        snap.inspections.size()))
                .setNegativeButton(R.string.cancel, null)
                .setPositiveButton(R.string.backup_restore_action, (d, w) -> viewModel.restore(snap))
                .show();
    }
}
