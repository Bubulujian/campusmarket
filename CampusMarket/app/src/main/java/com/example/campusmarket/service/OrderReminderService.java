package com.example.campusmarket.service;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Intent;
import android.os.Build;
import android.os.IBinder;

import com.example.campusmarket.R;
import com.example.campusmarket.data.dao.OrderDao;
import com.example.campusmarket.provider.MarketContract;
import com.example.campusmarket.ui.OrderListActivity;
import com.example.campusmarket.util.SPUtil;

/**
 * Started Service：检查当前用户的待发货订单，
 * 若订单提醒开关打开且有订单待处理，就发送一条通知提醒用户查看。
 * 每次执行完（无论结果如何）都会发送 ACTION_REMIND_RESULT 广播并调用 stopSelf()。
 */
public class OrderReminderService extends Service {

    public static final String CHANNEL_ID = "order_remind";
    public static final int NOTIFY_ID = 1001;

    @Override
    public void onCreate() {
        super.onCreate();
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel channel = new NotificationChannel(
                    CHANNEL_ID, "订单提醒", NotificationManager.IMPORTANCE_DEFAULT);
            channel.setDescription("校园集市待发货订单提醒");
            NotificationManager manager = getSystemService(NotificationManager.class);
            if (manager != null) {
                manager.createNotificationChannel(channel);
            }
        }
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        long userId = SPUtil.getUserId(this);
        boolean remindOn = SPUtil.isRemindOn(this);

        // 通过 ContentProvider 查询待发货订单数量
        int pending = 0;
        if (userId > 0 && remindOn) {
            pending = OrderDao.pendingCount(this, userId);
        }
        SPUtil.saveLastRemind(this, System.currentTimeMillis(), pending);

        NotificationManager manager = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
        if (manager != null) {
            if (remindOn && pending > 0 && userId > 0) {
                manager.notify(NOTIFY_ID, buildNotification(pending));
            } else {
                manager.cancel(NOTIFY_ID);
            }
        }

        // 广播检查结果：设置页收到后刷新“上次检查 / 待处理订单”文字
        Intent result = new Intent(MarketContract.ACTION_REMIND_RESULT);
        result.setPackage(getPackageName());
        result.putExtra("pending", pending);
        sendBroadcast(result);

        stopSelf();
        return START_NOT_STICKY;
    }

    private Notification buildNotification(int pending) {
        Intent open = new Intent(this, OrderListActivity.class);
        open.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        PendingIntent contentIntent = PendingIntent.getActivity(this, 0, open,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        Notification.Builder builder;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            builder = new Notification.Builder(this, CHANNEL_ID);
        } else {
            builder = new Notification.Builder(this);
        }
        return builder
                .setSmallIcon(R.drawable.ic_notify)
                .setContentTitle("校园集市 · 订单提醒")
                .setContentText("您有 " + pending + " 笔订单待发货，点击查看")
                .setContentIntent(contentIntent)
                .setAutoCancel(true)
                .build();
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }
}
