package com.example.campusmarket.ui;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;

import com.example.campusmarket.R;
import com.example.campusmarket.util.SPUtil;

/**
 * 欢迎界面：展示品牌页约 1.2 秒，然后根据 SharedPreferences 会话决定去登录页还是主界面。
 * 勾选了“记住我”且会话存在时直接进入主界面，否则每次重新打开都需要登录。
 */
public class SplashActivity extends Activity {

    private static final long DELAY_MS = 1200L;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_splash);

        new Handler(Looper.getMainLooper()).postDelayed(new Runnable() {
            @Override
            public void run() {
                boolean autoLogin = SPUtil.isLoggedIn(SplashActivity.this)
                        && SPUtil.isRemember(SplashActivity.this);
                Intent intent = new Intent(SplashActivity.this,
                        autoLogin ? MainActivity.class : LoginActivity.class);
                startActivity(intent);
                finish();
            }
        }, DELAY_MS);
    }
}
