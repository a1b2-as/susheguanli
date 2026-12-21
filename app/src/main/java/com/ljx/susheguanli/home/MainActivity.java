package com.ljx.susheguanli.home;

import android.content.Intent;
import android.os.Bundle;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import com.ljx.susheguanli.R;
import com.ljx.susheguanli.auth.LoginActivity;
import com.ljx.susheguanli.auth.SessionManager;
import com.ljx.susheguanli.backup.BackupActivity;
import com.ljx.susheguanli.dorm.DormListActivity;
import com.ljx.susheguanli.record.StayRecordListActivity;
import com.ljx.susheguanli.stats.StatsActivity;
import com.ljx.susheguanli.student.StudentListActivity;

/**
 * 主菜单：宿舍管理、学生管理、统计、退出登录。
 */
public class MainActivity extends AppCompatActivity {
    private SessionManager session;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);
        session = new SessionManager(this);

        TextView tvWelcome = findViewById(R.id.main_tv);
        tvWelcome.setText(getString(R.string.main_welcome, session.username()));

        findViewById(R.id.btn_dorms).setOnClickListener(v ->
                startActivity(new Intent(this, DormListActivity.class)));
        findViewById(R.id.btn_students).setOnClickListener(v ->
                startActivity(new Intent(this, StudentListActivity.class)));
        findViewById(R.id.btn_stats).setOnClickListener(v ->
                startActivity(new Intent(this, StatsActivity.class)));
        findViewById(R.id.btn_records).setOnClickListener(v ->
                startActivity(new Intent(this, StayRecordListActivity.class)));
        findViewById(R.id.btn_backup).setOnClickListener(v ->
                startActivity(new Intent(this, BackupActivity.class)));
        findViewById(R.id.btn_back).setOnClickListener(v -> confirmLogout());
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
