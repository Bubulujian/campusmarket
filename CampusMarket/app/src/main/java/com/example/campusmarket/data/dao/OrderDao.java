package com.example.campusmarket.data.dao;

import android.content.ContentResolver;
import android.content.ContentValues;
import android.content.Context;
import android.content.Intent;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import com.example.campusmarket.data.MarketDBHelper;
import com.example.campusmarket.data.model.CartItem;
import com.example.campusmarket.data.model.Order;
import com.example.campusmarket.data.model.OrderItem;
import com.example.campusmarket.provider.MarketContract;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/**
 * 订单数据访问。
 * 下单是最关键的事务：写 orders → 写 order_item 快照 → 把商品标记为已售出 → 清掉对应购物车记录，
 * 四步必须在同一个事务里，任何一步失败全部回滚。
 */
public final class OrderDao {

    private OrderDao() {
    }

    /**
     * 创建订单（事务）。
     *
     * @param fromCart true=购物车结算（需要删除对应 cart 行），false=立即购买
     * @return 新订单 id，失败返回 -1
     */
    public static long createOrder(Context context, long userId, String receiver, String phone,
                                   String address, List<CartItem> items, boolean fromCart) {
        if (items == null || items.isEmpty()) {
            return -1;
        }
        double sum = 0;
        for (CartItem item : items) {
            sum += item.getSubtotal();
        }
        double total = Math.round(sum * 100.0) / 100.0;

        MarketDBHelper helper = MarketDBHelper.getInstance(context);
        SQLiteDatabase db = helper.getWritableDatabase();
        long orderId = -1;
        db.beginTransaction();
        try {
            String orderNo = "CM" + new SimpleDateFormat("yyyyMMddHHmmss", Locale.CHINA)
                    .format(new Date()) + (int) (Math.random() * 90 + 10);

            ContentValues orderValues = new ContentValues();
            orderValues.put(MarketDBHelper.COL_ORDER_NO, orderNo);
            orderValues.put(MarketDBHelper.COL_USER_ID, userId);
            orderValues.put(MarketDBHelper.COL_RECEIVER, receiver);
            orderValues.put(MarketDBHelper.COL_PHONE, phone);
            orderValues.put(MarketDBHelper.COL_ADDRESS, address);
            orderValues.put(MarketDBHelper.COL_TOTAL_AMOUNT, total);
            orderValues.put(MarketDBHelper.COL_STATUS, "待发货");
            orderValues.put(MarketDBHelper.COL_CREATED_AT, System.currentTimeMillis());
            orderId = db.insertOrThrow(MarketDBHelper.TABLE_ORDER, null, orderValues);

            for (CartItem item : items) {
                // 1) 写商品快照：名称、单价、封面都从当前商品复制一份
                ContentValues itemValues = new ContentValues();
                itemValues.put(MarketDBHelper.COL_ORDER_ID, orderId);
                itemValues.put(MarketDBHelper.COL_PRODUCT_ID, item.product.id);
                itemValues.put(MarketDBHelper.COL_PRODUCT_NAME, item.product.name);
                itemValues.put(MarketDBHelper.COL_PRICE, item.product.price);
                itemValues.put(MarketDBHelper.COL_QUANTITY, item.quantity);
                itemValues.put(MarketDBHelper.COL_COVER_PATH, item.product.coverPath);
                db.insertOrThrow(MarketDBHelper.TABLE_ORDER_ITEM, null, itemValues);

                // 2) 把在售商品标记为已售出
                ContentValues productValues = new ContentValues();
                productValues.put(MarketDBHelper.COL_STATUS, "已售出");
                db.update(MarketDBHelper.TABLE_PRODUCT, productValues,
                        MarketDBHelper.COL_ID + " = ? AND " + MarketDBHelper.COL_STATUS + " = ?",
                        new String[]{String.valueOf(item.product.id), "在售"});

                // 3) 购物车结算时，删掉已下单的购物车条目
                if (fromCart && item.cartId > 0) {
                    db.delete(MarketDBHelper.TABLE_CART, MarketDBHelper.COL_ID + " = ?",
                            new String[]{String.valueOf(item.cartId)});
                }
            }
            db.setTransactionSuccessful();
        } catch (Exception e) {
            orderId = -1;
        } finally {
            db.endTransaction();
        }

        if (orderId > 0) {
            notifyAllChanged(context);
        }
        return orderId;
    }

    public static List<Order> listOrders(Context context, long userId) {
        List<Order> orders = new ArrayList<>();
        Cursor c = context.getContentResolver().query(
                MarketContract.ORDER_URI, null,
                MarketDBHelper.COL_USER_ID + " = ?",
                new String[]{String.valueOf(userId)},
                MarketDBHelper.COL_CREATED_AT + " DESC, " + MarketDBHelper.COL_ID + " DESC");
        if (c != null) {
            try {
                while (c.moveToNext()) {
                    Order order = fromCursor(c);
                    order.items.addAll(queryItems(context, order.id));
                    orders.add(order);
                }
            } finally {
                c.close();
            }
        }
        return orders;
    }

    public static Order getOrder(Context context, long orderId) {
        Cursor c = context.getContentResolver().query(
                MarketContract.withId(MarketContract.ORDER_URI, orderId), null, null, null, null);
        Order order = null;
        if (c != null) {
            try {
                if (c.moveToFirst()) {
                    order = fromCursor(c);
                }
            } finally {
                c.close();
            }
        }
        if (order != null) {
            order.items.addAll(queryItems(context, order.id));
        }
        return order;
    }

    /** 待发货订单数量：订单提醒服务用它决定是否发通知 */
    public static int pendingCount(Context context, long userId) {
        Cursor c = context.getContentResolver().query(
                MarketContract.ORDER_URI,
                new String[]{MarketDBHelper.COL_ID},
                MarketDBHelper.COL_USER_ID + " = ? AND " + MarketDBHelper.COL_STATUS + " = ?",
                new String[]{String.valueOf(userId), "待发货"},
                null);
        int count = 0;
        if (c != null) {
            try {
                count = c.getCount();
            } finally {
                c.close();
            }
        }
        return count;
    }

    public static int updateStatus(Context context, long orderId, String status) {
        ContentValues values = new ContentValues();
        values.put(MarketDBHelper.COL_STATUS, status);
        return context.getContentResolver().update(
                MarketContract.withId(MarketContract.ORDER_URI, orderId), values, null, null);
    }

    private static List<OrderItem> queryItems(Context context, long orderId) {
        List<OrderItem> items = new ArrayList<>();
        Cursor c = context.getContentResolver().query(
                MarketContract.ORDER_ITEM_URI, null,
                MarketDBHelper.COL_ORDER_ID + " = ?",
                new String[]{String.valueOf(orderId)},
                MarketDBHelper.COL_ID + " ASC");
        if (c != null) {
            try {
                while (c.moveToNext()) {
                    OrderItem item = new OrderItem();
                    item.id = c.getLong(c.getColumnIndexOrThrow(MarketDBHelper.COL_ID));
                    item.orderId = c.getLong(c.getColumnIndexOrThrow(MarketDBHelper.COL_ORDER_ID));
                    item.productId = c.getLong(c.getColumnIndexOrThrow(MarketDBHelper.COL_PRODUCT_ID));
                    item.productName = c.getString(c.getColumnIndexOrThrow(MarketDBHelper.COL_PRODUCT_NAME));
                    item.price = c.getDouble(c.getColumnIndexOrThrow(MarketDBHelper.COL_PRICE));
                    item.quantity = c.getInt(c.getColumnIndexOrThrow(MarketDBHelper.COL_QUANTITY));
                    item.coverPath = c.getString(c.getColumnIndexOrThrow(MarketDBHelper.COL_COVER_PATH));
                    items.add(item);
                }
            } finally {
                c.close();
            }
        }
        return items;
    }

    private static Order fromCursor(Cursor c) {
        Order o = new Order();
        o.id = c.getLong(c.getColumnIndexOrThrow(MarketDBHelper.COL_ID));
        o.orderNo = c.getString(c.getColumnIndexOrThrow(MarketDBHelper.COL_ORDER_NO));
        o.userId = c.getLong(c.getColumnIndexOrThrow(MarketDBHelper.COL_USER_ID));
        o.receiver = c.getString(c.getColumnIndexOrThrow(MarketDBHelper.COL_RECEIVER));
        o.phone = c.getString(c.getColumnIndexOrThrow(MarketDBHelper.COL_PHONE));
        o.address = c.getString(c.getColumnIndexOrThrow(MarketDBHelper.COL_ADDRESS));
        o.totalAmount = c.getDouble(c.getColumnIndexOrThrow(MarketDBHelper.COL_TOTAL_AMOUNT));
        o.status = c.getString(c.getColumnIndexOrThrow(MarketDBHelper.COL_STATUS));
        o.createdAt = c.getLong(c.getColumnIndexOrThrow(MarketDBHelper.COL_CREATED_AT));
        return o;
    }

    /** 事务提交后统一通知 4 个 Uri，并发送广播让各页面自动刷新 */
    private static void notifyAllChanged(Context context) {
        ContentResolver resolver = context.getContentResolver();
        resolver.notifyChange(MarketContract.PRODUCT_URI, null);
        resolver.notifyChange(MarketContract.CART_URI, null);
        resolver.notifyChange(MarketContract.ORDER_URI, null);
        resolver.notifyChange(MarketContract.ORDER_ITEM_URI, null);
        Intent intent = new Intent(MarketContract.ACTION_DATA_CHANGED);
        intent.setPackage(context.getPackageName());
        context.sendBroadcast(intent);
    }
}
