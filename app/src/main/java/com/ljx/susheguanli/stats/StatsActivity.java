package com.ljx.susheguanli.stats;

import android.os.Bundle;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;

import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.progressindicator.LinearProgressIndicator;
import com.ljx.susheguanli.R;
import com.ljx.susheguanli.data.entity.BedStats;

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

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_stats);
        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        toolbar.setNavigationOnClickListener(v -> finish());
        genderRows = findViewById(R.id.gender_rows);
        buildingRows = findViewById(R.id.building_rows);

        StatsViewModel viewModel = new ViewModelProvider(this).get(StatsViewModel.class);
        viewModel.summary().observe(this, this::show);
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
