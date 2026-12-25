package com.example.campusmarket.data.model;

import android.database.Cursor;

import com.example.campusmarket.data.MarketDBHelper;

/** 商品实体，对应数据库 product 表 */
public class Product {
    public long id;
    public String name;
    public double price;
    public String category;
    public String condition;
    public String description;
    public String coverPath;
    public long sellerId;
    public String status;
    public long createdAt;
    /** 非数据库字段：展示时通过 user 表补全的卖家昵称 */
    public String sellerName;

    public static Product fromCursor(Cursor c) {
        Product p = new Product();
        p.id = c.getLong(c.getColumnIndexOrThrow(MarketDBHelper.COL_ID));
        p.name = c.getString(c.getColumnIndexOrThrow(MarketDBHelper.COL_NAME));
        p.price = c.getDouble(c.getColumnIndexOrThrow(MarketDBHelper.COL_PRICE));
        p.category = c.getString(c.getColumnIndexOrThrow(MarketDBHelper.COL_CATEGORY));
        p.condition = c.getString(c.getColumnIndexOrThrow(MarketDBHelper.COL_CONDITION));
        p.description = c.getString(c.getColumnIndexOrThrow(MarketDBHelper.COL_DESCRIPTION));
        p.coverPath = c.getString(c.getColumnIndexOrThrow(MarketDBHelper.COL_COVER_PATH));
        p.sellerId = c.getLong(c.getColumnIndexOrThrow(MarketDBHelper.COL_SELLER_ID));
        p.status = c.getString(c.getColumnIndexOrThrow(MarketDBHelper.COL_STATUS));
        p.createdAt = c.getLong(c.getColumnIndexOrThrow(MarketDBHelper.COL_CREATED_AT));
        return p;
    }

    public boolean isOnSale() {
        return "在售".equals(status);
    }
}
