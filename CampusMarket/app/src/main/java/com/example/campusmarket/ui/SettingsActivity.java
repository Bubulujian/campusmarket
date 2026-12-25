package com.example.campusmarket.ui;

import android.Manifest;
import android.app.Activity;
import android.app.AlertDialog;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.view.View;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;

import androidx.core.content.ContextCompat;

import com.example.campusmarket.R;
import com.example.campusmarket.provider.MarketContract;
import com.example.campusmarket.receiver.MarketReceiver;
import com.example.campusmarket.service.OrderReminderService;
import com.example.campusmarket.util.SPUtil;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/**
 * “我的”与设置页：
 * 1. 展示当前登录用户信息（来自 SharedPreferences）；
 * 2. 订单提醒开关：开关状态写入 SharedPreferences，重启后仍保持；
 * 3. 提醒服务状态：显示 OrderReminderService 最近一次检查时间与待发货订单数，
 *    通过动态注册的广播接收者接收 ACTION_REMIND_RESULT 后刷新；
 * 4. 入口：我发布的商品、版权说明；底部退出登录（AlertDialog 确认后清除会话）。
 */
public class SettingsActivity extends Activity {

    private static final int REQ_NOTIFY = 400;

    private TextView tvAvatar;
    private TextView tvNickname;
    private TextView tvAccount;
    private TextView tvServiceStatus;
    private Switch switchRemind;
    private MarketReceiver remindReceiver;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_settings);

        tvAvatar = findViewById(R.id.tv_avatar);
        tvNickname = findViewById(R.id.tv_nickname);
        tvAccount = findViewById(R.id.tv_account);
        tvServiceStatus = findViewById(R.id.tv_service_status);
        switchRemind = findViewById(R.id.switch_remind);

        findViewById(R.id.tv_back).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                finish();
            }
        });
        findViewById(R.id.row_mine).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startActivity(new Intent(SettingsActivity.this, MyProductsActivity.class));
            }
        });
        findViewById(R.id.row_about).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startActivity(new Intent(SettingsActivity.this, AboutActivity.class));
            }
        });
        findViewById(R.id.btn_check).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startService(new Intent(SettingsActivity.this, OrderReminderService.class));
                Toast.makeText(SettingsActivity.this, "已通过 Service 检查待发货订单", Toast.LENGTH_SHORT).show();
            }
        });
        findViewById(R.id.btn_logout).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                confirmLogout();
            }
        });

        switchRemind.setChecked(SPUtil.isRemindOn(this));
        switchRemind.setOnCheckedChangeListener(new android.widget.CompoundButton.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(android.widget.CompoundButton buttonView, boolean isChecked) {
                SPUtil.setRemindOn(SettingsActivity.this, isChecked);
                if (isChecked) {
                    requestNotifyPermissionIfNeeded();
                    Toast.makeText(SettingsActivity.this, "订单提醒已开启", Toast.LENGTH_SHORT).show();
                } else {
                    Toast.makeText(SettingsActivity.this, "订单提醒已关闭", Toast.LENGTH_SHORT).show();
                }
                startService(new Intent(SettingsActivity.this, OrderReminderService.class));
            }
        });

        remindReceiver = new MarketReceiver(new MarketReceiver.OnReceiveListener() {
            @Override
            public void onReceive(Intent intent) {
                updateServiceStatus();
            }
        });
        ContextCompat.registerReceiver(this, remindReceiver,
                new IntentFilter(MarketContract.ACTION_REMIND_RESULT), ContextCompat.RECEIVER_NOT_EXPORTED);
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadProfile();
        updateServiceStatus();
        if (SPUtil.isRemindOn(this)) {
            startService(new Intent(this, OrderReminderService.class));
        }
    }

    private void loadProfile() {
        String nickname = SPUtil.getNickname(this);
        tvNickname.setText(nickname);
        tvAvatar.setText(nickname.isEmpty() ? "集" : nickname.substring(0, 1));
        tvAccount.setText("账号：" + SPUtil.getAccount(this) + " · 手机：" + SPUtil.getPhone(this));
    }

    private void updateServiceStatus() {
        long last = SPUtil.getLastRemindTime(this);
        int pending = SPUtil.getLastRemindCount(this);
        String time = last <= 0 ? "尚未检查"
                : new SimpleDateFormat("HH:mm:ss", Locale.CHINA).format(new Date(last));
        tvServiceStatus.setText("上次检查：" + time + " · 待发货订单 " + pending + " 笔");
    }

    private void requestNotifyPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT >= 33
                && ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, REQ_NOTIFY);
        }
    }

    private void confirmLogout() {
        new AlertDialog.Builder(this)
                .setTitle("退出登录")
                .setMessage("确定要退出当前账号吗？退出后需要重新登录才能继续使用。")
                .setNegativeButton("取消", new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        dialog.dismiss();
                    }
                })
                .setPositiveButton("退出", new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        SPUtil.logout(SettingsActivity.this);
                        Intent intent = new Intent(SettingsActivity.this, LoginActivity.class);
                        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                        startActivity(intent);
                        finish();
                    }
                })
                .show();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (remindReceiver != null) {
            unregisterReceiver(remindReceiver);
            remindReceiver = null;
        }
    }
}
