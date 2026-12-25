package com.example.campusmarket.data.dao;

import android.content.ContentUris;
import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.net.Uri;

import com.example.campusmarket.data.MarketDBHelper;
import com.example.campusmarket.data.model.Product;
import com.example.campusmarket.provider.MarketContract;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** 商品数据访问：关键词 + 分类组合查询、按卖家查询、新增、修改、删除 */
public final class ProductDao {

    private ProductDao() {
    }

    /**
     * 组合查询商品列表。
     *
     * @param keyword  关键词，匹配名称 / 描述 / 分类，可为空
     * @param category 分类，"全部" 表示不过滤
     * @param onlyMine true 时只查当前用户发布的商品
     * @param userId   当前用户 id
     */
    public static List<Product> query(Context context, String keyword, String category,
                                      boolean onlyMine, long userId) {
        StringBuilder where = new StringBuilder();
        List<String> args = new ArrayList<>();

        if (keyword != null && !keyword.trim().isEmpty()) {
            String like = "%" + keyword.trim() + "%";
            where.append("(")
                    .append(MarketDBHelper.COL_NAME).append(" LIKE ? OR ")
                    .append(MarketDBHelper.COL_DESCRIPTION).append(" LIKE ? OR ")
                    .append(MarketDBHelper.COL_CATEGORY).append(" LIKE ?)");
            args.add(like);
            args.add(like);
            args.add(like);
        }
        if (category != null && !category.isEmpty() && !"全部".equals(category)) {
            if (where.length() > 0) {
                where.append(" AND ");
            }
            where.append(MarketDBHelper.COL_CATEGORY).append(" = ?");
            args.add(category);
        }
        if (onlyMine) {
            if (where.length() > 0) {
                where.append(" AND ");
            }
            where.append(MarketDBHelper.COL_SELLER_ID).append(" = ?");
            args.add(String.valueOf(userId));
        }

        Cursor c = context.getContentResolver().query(
                MarketContract.PRODUCT_URI,
                null,
                where.length() == 0 ? null : where.toString(),
                args.isEmpty() ? null : args.toArray(new String[0]),
                MarketDBHelper.COL_CREATED_AT + " DESC, " + MarketDBHelper.COL_ID + " DESC");

        List<Product> list = new ArrayList<>();
        if (c != null) {
            try {
                while (c.moveToNext()) {
                    list.add(Product.fromCursor(c));
                }
            } finally {
                c.close();
            }
        }
        fillSellerNames(context, list);
        return list;
    }

    public static Product getById(Context context, long id) {
        Cursor c = context.getContentResolver().query(
                MarketContract.withId(MarketContract.PRODUCT_URI, id),
                null, null, null, null);
        Product p = null;
        if (c != null) {
            try {
                if (c.moveToFirst()) {
                    p = Product.fromCursor(c);
                }
            } finally {
                c.close();
            }
        }
        if (p != null) {
            com.example.campusmarket.data.model.User seller = UserDao.getById(context, p.sellerId);
            p.sellerName = seller == null ? "未知用户" : seller.nickname;
        }
        return p;
    }

    public static long insert(Context context, String name, double price, String category,
                              String condition, String description, String coverPath, long sellerId) {
        ContentValues values = new ContentValues();
        values.put(MarketDBHelper.COL_NAME, name);
        values.put(MarketDBHelper.COL_PRICE, price);
        values.put(MarketDBHelper.COL_CATEGORY, category);
        values.put(MarketDBHelper.COL_CONDITION, condition);
        values.put(MarketDBHelper.COL_DESCRIPTION, description);
        values.put(MarketDBHelper.COL_COVER_PATH, coverPath);
        values.put(MarketDBHelper.COL_SELLER_ID, sellerId);
        values.put(MarketDBHelper.COL_STATUS, "在售");
        values.put(MarketDBHelper.COL_CREATED_AT, System.currentTimeMillis());
        Uri uri = context.getContentResolver().insert(MarketContract.PRODUCT_URI, values);
        return uri == null ? -1 : ContentUris.parseId(uri);
    }

    public static int update(Context context, long productId, String name, double price, String category,
                             String condition, String description, String coverPath) {
        ContentValues values = new ContentValues();
        values.put(MarketDBHelper.COL_NAME, name);
        values.put(MarketDBHelper.COL_PRICE, price);
        values.put(MarketDBHelper.COL_CATEGORY, category);
        values.put(MarketDBHelper.COL_CONDITION, condition);
        values.put(MarketDBHelper.COL_DESCRIPTION, description);
        values.put(MarketDBHelper.COL_COVER_PATH, coverPath);
        return context.getContentResolver().update(
                MarketContract.withId(MarketContract.PRODUCT_URI, productId), values, null, null);
    }

    public static int delete(Context context, long productId) {
        return context.getContentResolver().delete(
                MarketContract.withId(MarketContract.PRODUCT_URI, productId), null, null);
    }

    /** 一次性查询所有用户昵称，填充到商品的 sellerName 字段，避免列表里逐条查用户 */
    private static void fillSellerNames(Context context, List<Product> list) {
        if (list.isEmpty()) {
            return;
        }
        Map<Long, String> names = new HashMap<>();
        Cursor c = context.getContentResolver().query(
                MarketContract.USER_URI,
                new String[]{MarketDBHelper.COL_ID, MarketDBHelper.COL_NICKNAME},
                null, null, null);
        if (c != null) {
            try {
                while (c.moveToNext()) {
                    names.put(c.getLong(0), c.getString(1));
                }
            } finally {
                c.close();
            }
        }
        for (Product p : list) {
            String nickname = names.get(p.sellerId);
            p.sellerName = nickname == null ? "未知用户" : nickname;
        }
    }
}
