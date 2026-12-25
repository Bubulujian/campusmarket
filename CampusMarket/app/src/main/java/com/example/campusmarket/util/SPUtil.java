package com.example.campusmarket.util;

import android.content.Context;
import android.content.SharedPreferences;

/**
 * SharedPreferences 封装：
 * 1. 登录会话（用户 id、账号、昵称、手机号、是否记住我）；
 * 2. 订单提醒开关与提醒服务最近一次检查结果。
 */
public final class SPUtil {

    private static final String PREF_NAME = "campus_market_pref";
    private static final String KEY_USER_ID = "user_id";
    private static final String KEY_ACCOUNT = "account";
    private static final String KEY_NICKNAME = "nickname";
    private static final String KEY_PHONE = "phone";
    private static final String KEY_REMEMBER = "remember";
    private static final String KEY_REMIND_ON = "remind_on";
    private static final String KEY_LAST_REMIND_TIME = "last_remind_time";
    private static final String KEY_LAST_REMIND_COUNT = "last_remind_count";
    private static final String KEY_NOTICE = "cached_notice";

    private SPUtil() {
    }

    private static SharedPreferences sp(Context context) {
        return context.getApplicationContext().getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
    }

    public static void saveSession(Context context, long userId, String account,
                                   String nickname, String phone, boolean remember) {
        sp(context).edit()
                .putLong(KEY_USER_ID, userId)
                .putString(KEY_ACCOUNT, account)
                .putString(KEY_NICKNAME, nickname)
                .putString(KEY_PHONE, phone)
                .putBoolean(KEY_REMEMBER, remember)
                .apply();
    }

    public static boolean isLoggedIn(Context context) {
        return getUserId(context) > 0;
    }

    public static boolean isRemember(Context context) {
        return sp(context).getBoolean(KEY_REMEMBER, false);
    }

    public static long getUserId(Context context) {
        return sp(context).getLong(KEY_USER_ID, -1);
    }

    public static String getAccount(Context context) {
        return sp(context).getString(KEY_ACCOUNT, "");
    }

    public static String getNickname(Context context) {
        return sp(context).getString(KEY_NICKNAME, "");
    }

    public static String getPhone(Context context) {
        return sp(context).getString(KEY_PHONE, "");
    }

    public static void updateProfile(Context context, String nickname, String phone) {
        sp(context).edit()
                .putString(KEY_NICKNAME, nickname)
                .putString(KEY_PHONE, phone)
                .apply();
    }

    /** 退出登录：清除会话信息，但保留提醒开关设置 */
    public static void logout(Context context) {
        sp(context).edit()
                .remove(KEY_USER_ID)
                .remove(KEY_ACCOUNT)
                .remove(KEY_NICKNAME)
                .remove(KEY_PHONE)
                .putBoolean(KEY_REMEMBER, false)
                .apply();
    }

    public static boolean isRemindOn(Context context) {
        return sp(context).getBoolean(KEY_REMIND_ON, true);
    }

    public static void setRemindOn(Context context, boolean on) {
        sp(context).edit().putBoolean(KEY_REMIND_ON, on).apply();
    }

    public static long getLastRemindTime(Context context) {
        return sp(context).getLong(KEY_LAST_REMIND_TIME, 0L);
    }

    public static int getLastRemindCount(Context context) {
        return sp(context).getInt(KEY_LAST_REMIND_COUNT, 0);
    }

    public static void saveLastRemind(Context context, long time, int count) {
        sp(context).edit()
                .putLong(KEY_LAST_REMIND_TIME, time)
                .putInt(KEY_LAST_REMIND_COUNT, count)
                .apply();
    }

    /** 联网公告的本地缓存：网络不可用时仍能展示上一次成功获取的内容 */
    public static String getNotice(Context context) {
        return sp(context).getString(KEY_NOTICE, "");
    }

    public static void setNotice(Context context, String notice) {
        sp(context).edit().putString(KEY_NOTICE, notice).apply();
    }
}
