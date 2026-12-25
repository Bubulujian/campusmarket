package com.example.campusmarket.receiver;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

import com.example.campusmarket.service.OrderReminderService;
import com.example.campusmarket.util.SPUtil;

/**
 * 静态注册的广播接收者：监听系统开机广播 BOOT_COMPLETED。
 * 开机后如果用户已登录且打开着订单提醒，就启动一次提醒服务。
 * （Android 8.0+ 对后台启动 Service 有限制，这里做了保护，失败不影响系统）
 */
public class BootReceiver extends BroadcastReceiver {

    @Override
    public void onReceive(Context context, Intent intent) {
        if (intent == null || !Intent.ACTION_BOOT_COMPLETED.equals(intent.getAction())) {
            return;
        }
        if (SPUtil.isLoggedIn(context) && SPUtil.isRemindOn(context)) {
            try {
                context.startService(new Intent(context, OrderReminderService.class));
            } catch (Exception ignored) {
                // 后台启动受限时忽略，用户打开应用后仍会正常提醒
            }
        }
    }
}
