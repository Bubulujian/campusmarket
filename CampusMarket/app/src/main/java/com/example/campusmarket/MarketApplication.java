package com.example.campusmarket;

import android.app.Application;

import com.example.campusmarket.data.MarketDBHelper;

/** 应用入口：启动时触发一次建库建表与初始数据写入 */
public class MarketApplication extends Application {

    @Override
    public void onCreate() {
        super.onCreate();
        MarketDBHelper.getInstance(this).getWritableDatabase();
    }
}
