package com.example.campusmarket.receiver;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/** 动态注册的广播接收者：收到广播后把事件回调给注册它的页面 */
public class MarketReceiver extends BroadcastReceiver {

    public interface OnReceiveListener {
        void onReceive(Intent intent);
    }

    private final OnReceiveListener listener;

    public MarketReceiver(OnReceiveListener listener) {
        this.listener = listener;
    }

    @Override
    public void onReceive(Context context, Intent intent) {
        if (listener != null) {
            listener.onReceive(intent);
        }
    }
}
