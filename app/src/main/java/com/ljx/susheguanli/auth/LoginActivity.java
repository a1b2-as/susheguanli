package com.ljx.susheguanli.auth;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;

import com.ljx.susheguanli.R;
import com.ljx.susheguanli.home.MainActivity;

public class LoginActivity extends AppCompatActivity {
    private EditText etUsername;
    private EditText etPassword;
    private CheckBox cbKeepLogin;
    private Button btnLogin;
    private AuthViewModel viewModel;

    /** 注册成功后回到这里，把新用户名填进输入框 */
    private final ActivityResultLauncher<Intent> registerLauncher = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(), result -> {
                if (result.getResultCode() == Activity.RESULT_OK && result.getData() != null) {
                    String username = result.getData().getStringExtra(RegisterActivity.EXTRA_USERNAME);
                    if (username != null) {
                        etUsername.setText(username);
                        etPassword.setText("");
                        etPassword.requestFocus();
                    }
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        SessionManager session = new SessionManager(this);
        if (session.shouldAutoLogin()) {
            openMain();
            return;
        }

        setContentView(R.layout.activity_login);
        etUsername = findViewById(R.id.username);
        etPassword = findViewById(R.id.pwd);
        cbKeepLogin = findViewById(R.id.keep_login);
        btnLogin = findViewById(R.id.loginBtn);
        TextView tvRegister = findViewById(R.id.register);

        if (savedInstanceState == null) {
            etUsername.setText(session.lastUsername());
        }

        viewModel = new ViewModelProvider(this).get(AuthViewModel.class);
        viewModel.loading().observe(this, loading -> {
            btnLogin.setEnabled(!loading);
            btnLogin.setText(loading ? R.string.logging_in : R.string.login);
        });
        viewModel.result().observe(this, event -> {
            AuthViewModel.Result result = event.getContentIfNotHandled();
            if (result == null) {
                return;
            }
            if (result.success) {
                Toast.makeText(this, getString(result.messageRes, result.username), Toast.LENGTH_SHORT).show();
                openMain();
            } else {
                Toast.makeText(this, result.messageRes, Toast.LENGTH_SHORT).show();
            }
        });

        btnLogin.setOnClickListener(v -> viewModel.login(
                etUsername.getText().toString().trim(),
                etPassword.getText().toString(),
                cbKeepLogin.isChecked()));
        tvRegister.setOnClickListener(v ->
                registerLauncher.launch(new Intent(this, RegisterActivity.class)));
    }

    private void openMain() {
        startActivity(new Intent(this, MainActivity.class));
        finish();
    }
}
