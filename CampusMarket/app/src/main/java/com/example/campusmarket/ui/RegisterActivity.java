package com.example.campusmarket.ui;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import com.example.campusmarket.R;
import com.example.campusmarket.data.dao.UserDao;

/**
 * 注册页：逐项校验账号、昵称、手机号、密码与确认密码，
 * 校验通过后由 UserDao 写入 user 表（密码保存为 SHA-256 摘要），
 * 再通过 setResult 把账号和昵称回传给 LoginActivity。
 */
public class RegisterActivity extends Activity {

    private EditText etAccount;
    private EditText etNickname;
    private EditText etPhone;
    private EditText etPassword;
    private EditText etConfirm;
    private TextView tvError;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_register);

        etAccount = findViewById(R.id.et_account);
        etNickname = findViewById(R.id.et_nickname);
        etPhone = findViewById(R.id.et_phone);
        etPassword = findViewById(R.id.et_password);
        etConfirm = findViewById(R.id.et_confirm);
        tvError = findViewById(R.id.tv_error);

        TextWatcher watcher = new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
            }

            @Override
            public void afterTextChanged(Editable s) {
                tvError.setVisibility(View.GONE);
            }
        };
        etAccount.addTextChangedListener(watcher);
        etNickname.addTextChangedListener(watcher);
        etPhone.addTextChangedListener(watcher);
        etPassword.addTextChangedListener(watcher);
        etConfirm.addTextChangedListener(watcher);

        findViewById(R.id.tv_back).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                finish();
            }
        });
        findViewById(R.id.btn_register).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                attemptRegister();
            }
        });
    }

    private void attemptRegister() {
        String account = etAccount.getText().toString().trim();
        String nickname = etNickname.getText().toString().trim();
        String phone = etPhone.getText().toString().trim();
        String password = etPassword.getText().toString();
        String confirm = etConfirm.getText().toString();

        if (!account.matches("^[A-Za-z0-9_]{4,16}$")) {
            showError("账号需为 4-16 位字母、数字或下划线");
            return;
        }
        if (nickname.length() < 2 || nickname.length() > 12) {
            showError("昵称长度需为 2-12 个字符");
            return;
        }
        if (!phone.matches("^1[3-9]\\d{9}$")) {
            showError("请输入正确的 11 位手机号");
            return;
        }
        if (password.length() < 6) {
            showError("密码至少需要 6 位");
            return;
        }
        if (!password.equals(confirm)) {
            showError("两次输入的密码不一致，请重新确认");
            return;
        }
        if (UserDao.getByAccount(this, account) != null) {
            showError("该账号已被注册，请更换一个账号");
            return;
        }
        long userId = UserDao.register(this, account, nickname, phone, password);
        if (userId <= 0) {
            showError("注册失败，请稍后重试");
            return;
        }
        Toast.makeText(this, "注册成功，请登录", Toast.LENGTH_SHORT).show();
        Intent result = new Intent();
        result.putExtra("account", account);
        result.putExtra("nickname", nickname);
        setResult(RESULT_OK, result);
        finish();
    }

    private void showError(String message) {
        tvError.setText(message);
        tvError.setVisibility(View.VISIBLE);
    }
}
