package com.example.campusmarket.ui;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import com.example.campusmarket.R;
import com.example.campusmarket.data.dao.UserDao;
import com.example.campusmarket.data.model.User;
import com.example.campusmarket.util.SPUtil;

/**
 * 登录页：
 * 1. 校验账号密码，密码与数据库中的 SHA-256 摘要比对；
 * 2. “记住我”勾选结果写入 SharedPreferences，决定下次启动能否自动登录；
 * 3. “去注册”使用 startActivityForResult，注册成功后由 RegisterActivity 回传账号。
 */
public class LoginActivity extends Activity {

    private static final int REQ_REGISTER = 100;

    private EditText etAccount;
    private EditText etPassword;
    private CheckBox cbRemember;
    private TextView tvError;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_login);

        etAccount = findViewById(R.id.et_account);
        etPassword = findViewById(R.id.et_password);
        cbRemember = findViewById(R.id.cb_remember);
        tvError = findViewById(R.id.tv_error);

        // 上次登录留下的账号（例如取消“记住我”后重新打开）先填上，减少输入
        String lastAccount = SPUtil.getAccount(this);
        if (!lastAccount.isEmpty()) {
            etAccount.setText(lastAccount);
            etAccount.setSelection(lastAccount.length());
        }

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
        etPassword.addTextChangedListener(watcher);

        findViewById(R.id.btn_login).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                attemptLogin();
            }
        });

        findViewById(R.id.tv_go_register).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Intent intent = new Intent(LoginActivity.this, RegisterActivity.class);
                startActivityForResult(intent, REQ_REGISTER);
            }
        });
    }

    private void attemptLogin() {
        String account = etAccount.getText().toString().trim();
        String password = etPassword.getText().toString();
        if (account.isEmpty()) {
            showError("请输入账号");
            return;
        }
        if (password.isEmpty()) {
            showError("请输入密码");
            return;
        }
        User user = UserDao.login(this, account, password);
        if (user == null) {
            showError("账号或密码错误，请重新输入");
            return;
        }
        SPUtil.saveSession(this, user.id, user.account, user.nickname, user.phone,
                cbRemember.isChecked());
        Toast.makeText(this, "登录成功，欢迎回来 " + user.nickname, Toast.LENGTH_SHORT).show();
        Intent intent = new Intent(this, MainActivity.class);
        intent.putExtra("nickname", user.nickname);
        startActivity(intent);
        finish();
    }

    private void showError(String message) {
        tvError.setText(message);
        tvError.setTextColor(getColor(R.color.red));
        tvError.setVisibility(View.VISIBLE);
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        // 注册页通过 setResult 回传新账号与昵称
        if (requestCode == REQ_REGISTER && resultCode == RESULT_OK && data != null) {
            String account = data.getStringExtra("account");
            etAccount.setText(account == null ? "" : account);
            etPassword.setText("");
            etPassword.requestFocus();
            tvError.setText("注册成功，请使用新账号登录");
            tvError.setTextColor(getColor(R.color.green));
            tvError.setVisibility(View.VISIBLE);
        }
    }
}
