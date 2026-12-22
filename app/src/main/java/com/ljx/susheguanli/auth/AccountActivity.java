package com.ljx.susheguanli.auth;

import android.os.Bundle;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.RadioGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.textfield.MaterialAutoCompleteTextView;
import com.ljx.susheguanli.R;
import com.ljx.susheguanli.common.ThemePreferences;
import com.ljx.susheguanli.data.entity.User;

import java.util.Collections;
import java.util.List;

/**
 * 账号管理页：修改当前账号密码；总管理员可管理其他账号的角色、负责楼栋和启用状态。
 */
public class AccountActivity extends AppCompatActivity {
    private AccountViewModel viewModel;
    private TextView currentRole;
    private List<String> buildings = Collections.emptyList();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_account);

        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        toolbar.setNavigationOnClickListener(v -> finish());

        viewModel = new ViewModelProvider(this).get(AccountViewModel.class);
        SessionManager session = viewModel.session();

        ((TextView) findViewById(R.id.current_username)).setText(session.username());
        currentRole = findViewById(R.id.current_role);
        currentRole.setText(session.roleDisplay());

        findViewById(R.id.btn_change_password).setOnClickListener(v -> showChangePasswordDialog());

        RadioGroup themeGroup = findViewById(R.id.theme_group);
        int currentMode = ThemePreferences.getMode(this);
        themeGroup.check(currentMode == ThemePreferences.MODE_DARK ? R.id.theme_dark
                : currentMode == ThemePreferences.MODE_LIGHT ? R.id.theme_light
                : R.id.theme_system);
        themeGroup.setOnCheckedChangeListener((g, checkedId) -> {
            int mode = checkedId == R.id.theme_dark ? ThemePreferences.MODE_DARK
                    : checkedId == R.id.theme_light ? ThemePreferences.MODE_LIGHT
                    : ThemePreferences.MODE_SYSTEM;
            if (mode != ThemePreferences.getMode(this)) {
                ThemePreferences.setMode(this, mode);
            }
        });

        viewModel.message().observe(this, event -> {
            Integer msg = event.getContentIfNotHandled();
            if (msg != null) {
                Toast.makeText(this, msg, Toast.LENGTH_SHORT).show();
                currentRole.setText(session.roleDisplay());
            }
        });
        viewModel.buildings().observe(this, list -> {
            if (list != null) {
                buildings = list;
            }
        });

        View adminSection = findViewById(R.id.admin_section);
        if (session.isAdmin()) {
            adminSection.setVisibility(View.VISIBLE);
            RecyclerView userList = findViewById(R.id.user_list);
            UserAdapter adapter = new UserAdapter(this::showEditAccountDialog);
            userList.setLayoutManager(new LinearLayoutManager(this));
            userList.setAdapter(adapter);
            viewModel.users().observe(this, adapter::submitList);
        } else {
            adminSection.setVisibility(View.GONE);
        }
    }

    private void showChangePasswordDialog() {
        View view = getLayoutInflater().inflate(R.layout.dialog_change_password, null);
        EditText etOld = view.findViewById(R.id.old_password);
        EditText etNew = view.findViewById(R.id.new_password);
        EditText etConfirm = view.findViewById(R.id.confirm_password);

        new AlertDialog.Builder(this)
                .setTitle(R.string.action_change_password)
                .setView(view)
                .setNegativeButton(R.string.cancel, null)
                .setPositiveButton(R.string.save, (d, w) -> viewModel.changePassword(
                        etOld.getText().toString(),
                        etNew.getText().toString(),
                        etConfirm.getText().toString()))
                .show();
    }

    private void showEditAccountDialog(User user) {
        View view = getLayoutInflater().inflate(R.layout.dialog_edit_account, null);
        RadioGroup rgRole = view.findViewById(R.id.role_group);
        View buildingLayout = view.findViewById(R.id.building_layout);
        MaterialAutoCompleteTextView etBuilding = view.findViewById(R.id.managed_building);
        CheckBox cbEnabled = view.findViewById(R.id.enabled);

        etBuilding.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_dropdown_item_1line, buildings));
        etBuilding.setText(user.managedBuilding, false);
        cbEnabled.setChecked(user.enabled);

        if (user.isAdmin()) {
            rgRole.check(R.id.role_admin);
            buildingLayout.setVisibility(View.GONE);
        } else {
            rgRole.check(R.id.role_manager);
            buildingLayout.setVisibility(View.VISIBLE);
        }
        rgRole.setOnCheckedChangeListener((g, checkedId) ->
                buildingLayout.setVisibility(checkedId == R.id.role_manager ? View.VISIBLE : View.GONE));

        new AlertDialog.Builder(this)
                .setTitle(getString(R.string.account_edit_title, user.username))
                .setView(view)
                .setNegativeButton(R.string.cancel, null)
                .setPositiveButton(R.string.save, (d, w) -> {
                    String role = rgRole.getCheckedRadioButtonId() == R.id.role_manager
                            ? User.ROLE_MANAGER : User.ROLE_ADMIN;
                    String building = etBuilding.getText().toString().trim();
                    viewModel.updateAccount(user.id, role, building, cbEnabled.isChecked());
                })
                .show();
    }
}
