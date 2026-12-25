package com.example.campusmarket.provider;

import android.net.Uri;

/**
 * 自定义 Content Provider 的契约类：集中定义 authority、5 张表的访问 Uri
 * 以及数据变更广播的 Action。
 */
public final class MarketContract {

    private MarketContract() {
    }

    public static final String AUTHORITY = "com.example.campusmarket.provider";
    public static final Uri BASE_URI = Uri.parse("content://" + AUTHORITY);

    public static final String PATH_USER = "users";
    public static final String PATH_PRODUCT = "products";
    public static final String PATH_CART = "carts";
    public static final String PATH_ORDER = "orders";
    public static final String PATH_ORDER_ITEM = "order_items";

    public static final Uri USER_URI = Uri.withAppendedPath(BASE_URI, PATH_USER);
    public static final Uri PRODUCT_URI = Uri.withAppendedPath(BASE_URI, PATH_PRODUCT);
    public static final Uri CART_URI = Uri.withAppendedPath(BASE_URI, PATH_CART);
    public static final Uri ORDER_URI = Uri.withAppendedPath(BASE_URI, PATH_ORDER);
    public static final Uri ORDER_ITEM_URI = Uri.withAppendedPath(BASE_URI, PATH_ORDER_ITEM);

    /** 数据变更后由 Provider 发出的应用内广播，列表页动态注册接收者后自动刷新 */
    public static final String ACTION_DATA_CHANGED = "com.example.campusmarket.ACTION_DATA_CHANGED";
    /** 提醒服务检查完成后发出的广播，设置页用它刷新“上次检查”状态 */
    public static final String ACTION_REMIND_RESULT = "com.example.campusmarket.ACTION_REMIND_RESULT";

    public static Uri withId(Uri base, long id) {
        return Uri.withAppendedPath(base, String.valueOf(id));
    }
}
