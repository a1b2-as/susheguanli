package com.ljx.susheguanli.stats;

import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;

import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.progressindicator.LinearProgressIndicator;
import com.ljx.susheguanli.R;
import com.ljx.susheguanli.common.AppExecutors;
import com.ljx.susheguanli.data.entity.BedStats;

import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/**
 * 统计：总床位 / 已入住 / 空床 / 入住率，学生分配情况，男女寝和各楼栋的入住。
 * 数据有变化时自动刷新。
 */
public class StatsActivity extends AppCompatActivity {
    /** 每个卡片里第一个子控件是标题，统计行加在它后面 */
    private static final int ROWS_START = 1;

    private LinearLayout genderRows;
    private LinearLayout buildingRows;
    private StatsViewModel.ExportPayload pendingExport;

    private final ActivityResultLauncher<String> exportCsvLauncher =
            registerForActivityResult(new ActivityResultContracts.CreateDocument("text/csv"), uri -> {
                StatsViewModel.ExportPayload payload = pendingExport;
                pendingExport = null;
                if (uri != null && payload != null) {
                    writeCsv(uri, payload);
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_stats);
        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        toolbar.setNavigationOnClickListener(v -> finish());
        toolbar.inflateMenu(R.menu.menu_stats);
        genderRows = findViewById(R.id.gender_rows);
        buildingRows = findViewById(R.id.building_rows);

        StatsViewModel viewModel = new ViewModelProvider(this).get(StatsViewModel.class);
        viewModel.summary().observe(this, this::show);
        TextView repairSummary = findViewById(R.id.repair_summary);
        viewModel.openRepairCount().observe(this, count -> {
            int n = count == null ? 0 : count;
            repairSummary.setText(getString(R.string.stats_open_repairs, n));
            repairSummary.setTextColor(getColor(n > 0 ? R.color.colorAccent : R.color.text_secondary));
        });
        viewModel.exportPayload().observe(this, event -> {
            StatsViewModel.ExportPayload payload = event.getContentIfNotHandled();
            if (payload == null) {
                return;
            }
            if (payload.count == 0) {
                Toast.makeText(this, R.string.msg_export_empty, Toast.LENGTH_SHORT).show();
                return;
            }
            pendingExport = payload;
            exportCsvLauncher.launch(payload.fileName);
        });
        toolbar.setOnMenuItemClickListener(item -> {
            if (item.getItemId() == R.id.action_export_csv) {
                showExportMenu(viewModel);
                return true;
            }
            return false;
        });
    }

    private void showExportMenu(StatsViewModel viewModel) {
        String[] options = {
                getString(R.string.export_opt_checked_in),
                getString(R.string.export_opt_all_students),
                getString(R.string.export_opt_records),
                getString(R.string.export_opt_repairs)
        };
        new AlertDialog.Builder(this)
                .setTitle(R.string.export_choose_title)
                .setItems(options, (d, which) -> viewModel.requestExportCsv(which))
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

    private void writeCsv(Uri uri, StatsViewModel.ExportPayload payload) {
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

    private void show(StatsSummary s) {
        boolean empty = !s.hasDorms() && s.students == 0;
        findViewById(R.id.empty).setVisibility(empty ? View.VISIBLE : View.GONE);
        findViewById(R.id.content).setVisibility(empty ? View.GONE : View.VISIBLE);

        setKpi(R.id.kpi_beds, String.valueOf(s.total.beds), R.string.stats_beds);
        setKpi(R.id.kpi_occupied, String.valueOf(s.total.occupied), R.string.stats_occupied);
        setKpi(R.id.kpi_vacant, String.valueOf(s.total.vacant()), R.string.stats_vacant);
        setKpi(R.id.kpi_rate, getString(R.string.percent, s.total.occupancyPercent()), R.string.stats_rate);

        ((TextView) findViewById(R.id.students)).setText(s.unassigned() == 0
                ? getString(R.string.stats_students_all_housed, s.students)
                : getString(R.string.stats_students, s.students, s.students - s.unassigned(),
                s.unassigned(), s.unassignedMale, s.unassignedFemale));
        showWarning(s);

        List<Row> genders = new ArrayList<>();
        genders.add(new Row(getString(R.string.dorm_male), s.male));
        genders.add(new Row(getString(R.string.dorm_female), s.female));
        fillRows(genderRows, genders);

        List<Row> buildings = new ArrayList<>();
        for (BedStats b : s.byBuilding) {
            buildings.add(new Row(b.key, b));
        }
        fillRows(buildingRows, buildings);
    }

    /** 某个性别的学生多于对应的空床时，提醒还缺多少床位 */
    private void showWarning(StatsSummary s) {
        List<String> lines = new ArrayList<>();
        if (s.maleShortage() > 0) {
            lines.add(getString(R.string.stats_shortage, getString(R.string.gender_male), s.unassignedMale,
                    getString(R.string.dorm_male), s.male == null ? 0 : s.male.vacant(), s.maleShortage()));
        }
        if (s.femaleShortage() > 0) {
            lines.add(getString(R.string.stats_shortage, getString(R.string.gender_female), s.unassignedFemale,
                    getString(R.string.dorm_female), s.female == null ? 0 : s.female.vacant(), s.femaleShortage()));
        }
        TextView warning = findViewById(R.id.warning);
        warning.setVisibility(lines.isEmpty() ? View.GONE : View.VISIBLE);
        warning.setText(String.join("\n", lines));
    }

    private void setKpi(int includeId, String value, int labelRes) {
        View tile = findViewById(includeId);
        ((TextView) tile.findViewById(R.id.kpi_value)).setText(value);
        ((TextView) tile.findViewById(R.id.kpi_label)).setText(labelRes);
    }

    private static final class Row {
        final String title;
        /** 为 null 表示这一类还没有宿舍 */
        final BedStats stats;

        Row(String title, BedStats stats) {
            this.title = title;
            this.stats = stats;
        }
    }

    private void fillRows(LinearLayout container, List<Row> rows) {
        container.removeViews(ROWS_START, container.getChildCount() - ROWS_START);
        for (Row row : rows) {
            View v = getLayoutInflater().inflate(R.layout.item_stat_row, container, false);
            ((TextView) v.findViewById(R.id.row_title)).setText(row.title);
            TextView percent = v.findViewById(R.id.row_percent);
            LinearProgressIndicator progress = v.findViewById(R.id.row_progress);
            TextView detail = v.findViewById(R.id.row_detail);
            if (row.stats == null) {
                percent.setText(R.string.stats_none);
                progress.setProgress(0);
                detail.setText(R.string.stats_no_dorms);
            } else {
                BedStats b = row.stats;
                percent.setText(getString(R.string.percent, b.occupancyPercent()));
                progress.setProgress(b.occupancyPercent());
                detail.setText(getString(R.string.stats_row_detail, b.dormCount, b.beds, b.occupied, b.vacant()));
            }
            container.addView(v, new ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        }
    }
}
