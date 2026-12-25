package com.example.campusmarket.data.dao;

import android.content.ContentUris;
import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.net.Uri;

import com.example.campusmarket.data.MarketDBHelper;
import com.example.campusmarket.data.model.User;
import com.example.campusmarket.provider.MarketContract;
import com.example.campusmarket.util.PasswordUtil;

/** 用户数据访问：注册、登录校验、按账号/ID 查询，全部通过 ContentResolver 访问 Provider */
public final class UserDao {

    private UserDao() {
    }

    public static User getByAccount(Context context, String account) {
        Cursor c = context.getContentResolver().query(
                MarketContract.USER_URI,
                null,
                MarketDBHelper.COL_ACCOUNT + " = ?",
                new String[]{account},
                null);
        try {
            if (c != null && c.moveToFirst()) {
                return fromCursor(c);
            }
        } finally {
            if (c != null) {
                c.close();
            }
        }
        return null;
    }

    public static User getById(Context context, long id) {
        Cursor c = context.getContentResolver().query(
                MarketContract.withId(MarketContract.USER_URI, id),
                null, null, null, null);
        try {
            if (c != null && c.moveToFirst()) {
                return fromCursor(c);
            }
        } finally {
            if (c != null) {
                c.close();
            }
        }
        return null;
    }

    /** 注册：账号已存在返回 -1，否则写入一条带 SHA-256 密码摘要的用户记录并返回新 id */
    public static long register(Context context, String account, String nickname,
                                String phone, String rawPassword) {
        if (getByAccount(context, account) != null) {
            return -1;
        }
        ContentValues values = new ContentValues();
        values.put(MarketDBHelper.COL_ACCOUNT, account);
        values.put(MarketDBHelper.COL_PASSWORD_HASH, PasswordUtil.hash(account, rawPassword));
        values.put(MarketDBHelper.COL_NICKNAME, nickname);
        values.put(MarketDBHelper.COL_PHONE, phone);
        values.put(MarketDBHelper.COL_CREATED_AT, System.currentTimeMillis());
        Uri uri = context.getContentResolver().insert(MarketContract.USER_URI, values);
        return uri == null ? -1 : ContentUris.parseId(uri);
    }

    /** 登录：把输入的明文密码按同样规则做摘要后与数据库中的摘要比对 */
    public static User login(Context context, String account, String rawPassword) {
        User user = getByAccount(context, account);
        if (user == null) {
            return null;
        }
        String inputHash = PasswordUtil.hash(account, rawPassword);
        if (inputHash.equals(user.passwordHash)) {
            return user;
        }
        return null;
    }

    private static User fromCursor(Cursor c) {
        User u = new User();
        u.id = c.getLong(c.getColumnIndexOrThrow(MarketDBHelper.COL_ID));
        u.account = c.getString(c.getColumnIndexOrThrow(MarketDBHelper.COL_ACCOUNT));
        u.passwordHash = c.getString(c.getColumnIndexOrThrow(MarketDBHelper.COL_PASSWORD_HASH));
        u.nickname = c.getString(c.getColumnIndexOrThrow(MarketDBHelper.COL_NICKNAME));
        u.phone = c.getString(c.getColumnIndexOrThrow(MarketDBHelper.COL_PHONE));
        u.createdAt = c.getLong(c.getColumnIndexOrThrow(MarketDBHelper.COL_CREATED_AT));
        return u;
    }
}
