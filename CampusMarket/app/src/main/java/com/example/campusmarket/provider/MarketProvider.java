package com.example.campusmarket.provider;

import android.content.ContentProvider;
import android.content.ContentUris;
import android.content.ContentValues;
import android.content.Context;
import android.content.Intent;
import android.content.UriMatcher;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.net.Uri;

import com.example.campusmarket.data.MarketDBHelper;

/**
 * 自定义 Content Provider：把 5 张表的读写统一封装成 content:// URI。
 * 每次增删改成功后：
 *   1) notifyChange 通知 ContentObserver（观察者自动刷新界面）；
 *   2) 发送应用内广播 ACTION_DATA_CHANGED（动态广播接收者刷新界面）。
 */
public class MarketProvider extends ContentProvider {

    private static final int CODE_USER = 1;
    private static final int CODE_USER_ID = 2;
    private static final int CODE_PRODUCT = 3;
    private static final int CODE_PRODUCT_ID = 4;
    private static final int CODE_CART = 5;
    private static final int CODE_CART_ID = 6;
    private static final int CODE_ORDER = 7;
    private static final int CODE_ORDER_ID = 8;
    private static final int CODE_ORDER_ITEM = 9;
    private static final int CODE_ORDER_ITEM_ID = 10;

    private static final UriMatcher MATCHER = new UriMatcher(UriMatcher.NO_MATCH);

    static {
        MATCHER.addURI(MarketContract.AUTHORITY, MarketContract.PATH_USER, CODE_USER);
        MATCHER.addURI(MarketContract.AUTHORITY, MarketContract.PATH_USER + "/#", CODE_USER_ID);
        MATCHER.addURI(MarketContract.AUTHORITY, MarketContract.PATH_PRODUCT, CODE_PRODUCT);
        MATCHER.addURI(MarketContract.AUTHORITY, MarketContract.PATH_PRODUCT + "/#", CODE_PRODUCT_ID);
        MATCHER.addURI(MarketContract.AUTHORITY, MarketContract.PATH_CART, CODE_CART);
        MATCHER.addURI(MarketContract.AUTHORITY, MarketContract.PATH_CART + "/#", CODE_CART_ID);
        MATCHER.addURI(MarketContract.AUTHORITY, MarketContract.PATH_ORDER, CODE_ORDER);
        MATCHER.addURI(MarketContract.AUTHORITY, MarketContract.PATH_ORDER + "/#", CODE_ORDER_ID);
        MATCHER.addURI(MarketContract.AUTHORITY, MarketContract.PATH_ORDER_ITEM, CODE_ORDER_ITEM);
        MATCHER.addURI(MarketContract.AUTHORITY, MarketContract.PATH_ORDER_ITEM + "/#", CODE_ORDER_ITEM_ID);
    }

    private MarketDBHelper helper;

    @Override
    public boolean onCreate() {
        helper = MarketDBHelper.getInstance(getContext());
        return true;
    }

    private String tableOf(int code) {
        switch (code) {
            case CODE_USER:
            case CODE_USER_ID:
                return MarketDBHelper.TABLE_USER;
            case CODE_PRODUCT:
            case CODE_PRODUCT_ID:
                return MarketDBHelper.TABLE_PRODUCT;
            case CODE_CART:
            case CODE_CART_ID:
                return MarketDBHelper.TABLE_CART;
            case CODE_ORDER:
            case CODE_ORDER_ID:
                return MarketDBHelper.TABLE_ORDER;
            case CODE_ORDER_ITEM:
            case CODE_ORDER_ITEM_ID:
                return MarketDBHelper.TABLE_ORDER_ITEM;
            default:
                throw new IllegalArgumentException("未知 Uri: " + code);
        }
    }

    private boolean isItem(int code) {
        return code == CODE_USER_ID || code == CODE_PRODUCT_ID || code == CODE_CART_ID
                || code == CODE_ORDER_ID || code == CODE_ORDER_ITEM_ID;
    }

    @Override
    public String getType(Uri uri) {
        int code = MATCHER.match(uri);
        String table = tableOf(code);
        if (isItem(code)) {
            return "vnd.android.cursor.item/vnd." + MarketContract.AUTHORITY + "." + table;
        }
        return "vnd.android.cursor.dir/vnd." + MarketContract.AUTHORITY + "." + table;
    }

    @Override
    public Cursor query(Uri uri, String[] projection, String selection,
                        String[] selectionArgs, String sortOrder) {
        int code = MATCHER.match(uri);
        String table = tableOf(code);
        String where = selection;
        if (isItem(code)) {
            long id = ContentUris.parseId(uri);
            if (where == null || where.trim().isEmpty()) {
                where = MarketDBHelper.COL_ID + " = " + id;
            } else {
                where = "(" + where + ") AND " + MarketDBHelper.COL_ID + " = " + id;
            }
        }
        SQLiteDatabase db = helper.getReadableDatabase();
        Cursor cursor = db.query(table, projection, where, selectionArgs, null, null, sortOrder);
        if (cursor != null && getContext() != null) {
            cursor.setNotificationUri(getContext().getContentResolver(), uri);
        }
        return cursor;
    }

    @Override
    public Uri insert(Uri uri, ContentValues values) {
        int code = MATCHER.match(uri);
        if (isItem(code)) {
            throw new IllegalArgumentException("insert 不支持带 id 的 Uri: " + uri);
        }
        String table = tableOf(code);
        SQLiteDatabase db = helper.getWritableDatabase();
        long id = db.insertOrThrow(table, null, values);
        Uri inserted = ContentUris.withAppendedId(uri, id);
        notifyAndBroadcast(inserted);
        return inserted;
    }

    @Override
    public int update(Uri uri, ContentValues values, String selection, String[] selectionArgs) {
        int code = MATCHER.match(uri);
        String table = tableOf(code);
        String where = selection;
        if (isItem(code)) {
            long id = ContentUris.parseId(uri);
            if (where == null || where.trim().isEmpty()) {
                where = MarketDBHelper.COL_ID + " = " + id;
            } else {
                where = "(" + where + ") AND " + MarketDBHelper.COL_ID + " = " + id;
            }
        }
        SQLiteDatabase db = helper.getWritableDatabase();
        int rows = db.update(table, values, where, selectionArgs);
        if (rows > 0) {
            notifyAndBroadcast(uri);
        }
        return rows;
    }

    @Override
    public int delete(Uri uri, String selection, String[] selectionArgs) {
        int code = MATCHER.match(uri);
        String table = tableOf(code);
        String where = selection;
        if (isItem(code)) {
            long id = ContentUris.parseId(uri);
            if (where == null || where.trim().isEmpty()) {
                where = MarketDBHelper.COL_ID + " = " + id;
            } else {
                where = "(" + where + ") AND " + MarketDBHelper.COL_ID + " = " + id;
            }
        }
        SQLiteDatabase db = helper.getWritableDatabase();
        int rows = db.delete(table, where, selectionArgs);
        if (rows > 0) {
            notifyAndBroadcast(uri);
        }
        return rows;
    }

    /** 通知 ContentObserver 并发送应用内广播 */
    private void notifyAndBroadcast(Uri uri) {
        Context context = getContext();
        if (context == null) {
            return;
        }
        context.getContentResolver().notifyChange(uri, null);
        Intent intent = new Intent(MarketContract.ACTION_DATA_CHANGED);
        intent.setPackage(context.getPackageName());
        context.sendBroadcast(intent);
    }
}
