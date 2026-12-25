package com.example.campusmarket.data.dao;

import android.content.ContentUris;
import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.net.Uri;

import com.example.campusmarket.data.MarketDBHelper;
import com.example.campusmarket.data.model.CartItem;
import com.example.campusmarket.data.model.Product;
import com.example.campusmarket.provider.MarketContract;

import java.util.ArrayList;
import java.util.List;

/** 购物车数据访问：加入购物车（同商品累加数量）、列表查询、数量增减、移除、角标数量统计 */
public final class CartDao {

    private CartDao() {
    }

    public static void addToCart(Context context, long userId, long productId, int quantity) {
        Cursor c = context.getContentResolver().query(
                MarketContract.CART_URI,
                new String[]{MarketDBHelper.COL_ID, MarketDBHelper.COL_QUANTITY},
                MarketDBHelper.COL_USER_ID + " = ? AND " + MarketDBHelper.COL_PRODUCT_ID + " = ?",
                new String[]{String.valueOf(userId), String.valueOf(productId)},
                null);
        long existId = -1;
        int existQty = 0;
        if (c != null) {
            try {
                if (c.moveToFirst()) {
                    existId = c.getLong(0);
                    existQty = c.getInt(1);
                }
            } finally {
                c.close();
            }
        }
        if (existId > 0) {
            updateQuantity(context, existId, existQty + quantity);
        } else {
            ContentValues values = new ContentValues();
            values.put(MarketDBHelper.COL_USER_ID, userId);
            values.put(MarketDBHelper.COL_PRODUCT_ID, productId);
            values.put(MarketDBHelper.COL_QUANTITY, quantity);
            context.getContentResolver().insert(MarketContract.CART_URI, values);
        }
    }

    /** 查询某用户的购物车，每条记录再按 product_id 取出商品信息拼成 CartItem */
    public static List<CartItem> list(Context context, long userId) {
        List<CartItem> items = new ArrayList<>();
        Cursor c = context.getContentResolver().query(
                MarketContract.CART_URI,
                null,
                MarketDBHelper.COL_USER_ID + " = ?",
                new String[]{String.valueOf(userId)},
                MarketDBHelper.COL_ID + " DESC");
        if (c != null) {
            try {
                while (c.moveToNext()) {
                    CartItem item = new CartItem();
                    item.cartId = c.getLong(c.getColumnIndexOrThrow(MarketDBHelper.COL_ID));
                    item.quantity = c.getInt(c.getColumnIndexOrThrow(MarketDBHelper.COL_QUANTITY));
                    long productId = c.getLong(c.getColumnIndexOrThrow(MarketDBHelper.COL_PRODUCT_ID));
                    Product product = ProductDao.getById(context, productId);
                    if (product != null) {
                        item.product = product;
                        items.add(item);
                    }
                }
            } finally {
                c.close();
            }
        }
        return items;
    }

    public static int updateQuantity(Context context, long cartId, int quantity) {
        if (quantity <= 0) {
            return delete(context, cartId);
        }
        ContentValues values = new ContentValues();
        values.put(MarketDBHelper.COL_QUANTITY, quantity);
        return context.getContentResolver().update(
                MarketContract.withId(MarketContract.CART_URI, cartId), values, null, null);
    }

    public static int delete(Context context, long cartId) {
        return context.getContentResolver().delete(
                MarketContract.withId(MarketContract.CART_URI, cartId), null, null);
    }

    /** 购物车角标：所有条目数量之和 */
    public static int count(Context context, long userId) {
        int total = 0;
        Cursor c = context.getContentResolver().query(
                MarketContract.CART_URI,
                new String[]{MarketDBHelper.COL_QUANTITY},
                MarketDBHelper.COL_USER_ID + " = ?",
                new String[]{String.valueOf(userId)},
                null);
        if (c != null) {
            try {
                while (c.moveToNext()) {
                    total += c.getInt(0);
                }
            } finally {
                c.close();
            }
        }
        return total;
    }
}
