package com.ljx.susheguanli.home;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;

import com.google.android.material.progressindicator.LinearProgressIndicator;
import com.ljx.susheguanli.R;
import com.ljx.susheguanli.auth.AccountActivity;
import com.ljx.susheguanli.auth.LoginActivity;
import com.ljx.susheguanli.auth.SessionManager;
import com.ljx.susheguanli.backup.BackupActivity;
import com.ljx.susheguanli.dorm.DormListActivity;
import com.ljx.susheguanli.inspection.InspectionListActivity;
import com.ljx.susheguanli.record.StayRecordListActivity;
import com.ljx.susheguanli.repair.RepairListActivity;
import com.ljx.susheguanli.stats.StatsActivity;
import com.ljx.susheguanli.stats.StatsSummary;
import com.ljx.susheguanli.stats.StatsViewModel;
import com.ljx.susheguanli.student.StudentListActivity;

/**
 * 首页仪表盘：实时概览卡片（入住率、床位、待分配、待处理报修）+ 2 列模块化功能卡片。
 */
public class MainActivity extends AppCompatActivity {
    private SessionManager session;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);
        session = new SessionManager(this);

        updateHeader();

        StatsViewModel statsVm = new ViewModelProvider(this).get(StatsViewModel.class);
        statsVm.summary().observe(this, this::bindOverview);
        TextView overviewRepairs = findViewById(R.id.overview_repairs);
        statsVm.openRepairCount().observe(this, count -> {
            int n = count == null ? 0 : count;
            overviewRepairs.setText(String.valueOf(n));
            overviewRepairs.setTextColor(getColor(n > 0 ? R.color.status_full : R.color.text_primary));
        });

        findViewById(R.id.card_overview).setOnClickListener(v ->
                startActivity(new Intent(this, StatsActivity.class)));
        findViewById(R.id.btn_dorms).setOnClickListener(v ->
                startActivity(new Intent(this, DormListActivity.class)));
        findViewById(R.id.btn_students).setOnClickListener(v ->
                startActivity(new Intent(this, StudentListActivity.class)));
        findViewById(R.id.btn_repairs).setOnClickListener(v ->
                startActivity(new Intent(this, RepairListActivity.class)));
        findViewById(R.id.btn_inspections).setOnClickListener(v ->
                startActivity(new Intent(this, InspectionListActivity.class)));
        findViewById(R.id.btn_stats).setOnClickListener(v ->
                startActivity(new Intent(this, StatsActivity.class)));
        findViewById(R.id.btn_records).setOnClickListener(v ->
                startActivity(new Intent(this, StayRecordListActivity.class)));
        findViewById(R.id.btn_accounts).setOnClickListener(v ->
                startActivity(new Intent(this, AccountActivity.class)));
        findViewById(R.id.btn_backup).setOnClickListener(v ->
                startActivity(new Intent(this, BackupActivity.class)));
        findViewById(R.id.btn_back).setOnClickListener(v -> confirmLogout());
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (session != null) {
            updateHeader();
        }
    }

    private void updateHeader() {
        ((TextView) findViewById(R.id.main_tv)).setText(
                getString(R.string.home_user_subtitle, session.username(), session.roleDisplay()));
        findViewById(R.id.btn_backup).setVisibility(session.isAdmin() ? View.VISIBLE : View.INVISIBLE);
    }

    private void bindOverview(StatsSummary s) {
        int pct = s.total.occupancyPercent();
        ((TextView) findViewById(R.id.overview_rate)).setText(getString(R.string.percent, pct));
        ((LinearProgressIndicator) findViewById(R.id.overview_progress)).setProgress(pct);
        ((TextView) findViewById(R.id.overview_beds)).setText(String.valueOf(s.total.beds));
        ((TextView) findViewById(R.id.overview_vacant)).setText(String.valueOf(s.total.vacant()));
        ((TextView) findViewById(R.id.overview_unassigned)).setText(String.valueOf(s.unassigned()));
        ((TextView) findViewById(R.id.overview_sub)).setText(
                getString(R.string.home_overview_sub, s.total.dormCount, s.students));
    }

    private void confirmLogout() {
        new AlertDialog.Builder(this)
                .setTitle(R.string.logout_title)
                .setMessage(R.string.logout_message)
                .setNegativeButton(R.string.cancel, null)
                .setPositiveButton(R.string.logout_confirm, (dialog, which) -> {
                    session.logout();
                    Toast.makeText(this, R.string.msg_logout_ok, Toast.LENGTH_SHORT).show();
                    Intent intent = new Intent(this, LoginActivity.class)
                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                    startActivity(intent);
                })
                .show();
    }
}
