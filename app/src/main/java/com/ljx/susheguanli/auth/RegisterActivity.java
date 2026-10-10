package com.ljx.susheguanli.auth;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;

import com.ljx.susheguanli.R;

/**
 * 注册新的管理员账号。注册成功后关闭页面，把用户名带回登录页。
 */
public class RegisterActivity extends AppCompatActivity {
    public static final String EXTRA_USERNAME = "username";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_register);
        EditText etUsername = findViewById(R.id.username);
        EditText etPassword = findViewById(R.id.pwd);
        EditText etConfirm = findViewById(R.id.pwd2);
        Button btnRegister = findViewById(R.id.registerBtn);

        AuthViewModel viewModel = new ViewModelProvider(this).get(AuthViewModel.class);
        viewModel.loading().observe(this, loading -> btnRegister.setEnabled(!loading));
        viewModel.result().observe(this, event -> {
            AuthViewModel.Result result = event.getContentIfNotHandled();
            if (result == null) {
                return;
            }
            Toast.makeText(this, result.messageRes, Toast.LENGTH_SHORT).show();
            if (result.success) {
                setResult(RESULT_OK, new Intent().putExtra(EXTRA_USERNAME, result.username));
                finish();
            }
        });

        btnRegister.setOnClickListener(v -> viewModel.register(
                etUsername.getText().toString().trim(),
                etPassword.getText().toString(),
                etConfirm.getText().toString()));
    }
}
