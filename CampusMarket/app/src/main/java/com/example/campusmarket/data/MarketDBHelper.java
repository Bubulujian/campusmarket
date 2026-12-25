package com.example.campusmarket.data;

import android.content.ContentValues;
import android.content.Context;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import com.example.campusmarket.R;
import com.example.campusmarket.util.ImageUtil;
import com.example.campusmarket.util.PasswordUtil;

/**
 * 数据库辅助类：负责建库建表、开启外键约束、写入初始演示数据。
 * 数据库文件：/data/data/com.example.campusmarket/databases/campus_market.db
 *
 * 5 张表及外键关系：
 *   user  1 ── n product(seller_id)
 *   user  1 ── n cart(user_id)      product 1 ── n cart(product_id)
 *   user  1 ── n orders(user_id)
 *   orders 1 ── n order_item(order_id)
 */
public class MarketDBHelper extends SQLiteOpenHelper {

    private static final String DB_NAME = "campus_market.db";
    private static final int DB_VERSION = 1;

    public static final String TABLE_USER = "user";
    public static final String TABLE_PRODUCT = "product";
    public static final String TABLE_CART = "cart";
    public static final String TABLE_ORDER = "orders";
    public static final String TABLE_ORDER_ITEM = "order_item";

    public static final String COL_ID = "_id";
    // user
    public static final String COL_ACCOUNT = "account";
    public static final String COL_PASSWORD_HASH = "password_hash";
    public static final String COL_NICKNAME = "nickname";
    public static final String COL_PHONE = "phone";
    public static final String COL_CREATED_AT = "created_at";
    // product
    public static final String COL_NAME = "name";
    public static final String COL_PRICE = "price";
    public static final String COL_CATEGORY = "category";
    public static final String COL_CONDITION = "condition";
    public static final String COL_DESCRIPTION = "description";
    public static final String COL_COVER_PATH = "cover_path";
    public static final String COL_SELLER_ID = "seller_id";
    public static final String COL_STATUS = "status";
    // cart
    public static final String COL_USER_ID = "user_id";
    public static final String COL_PRODUCT_ID = "product_id";
    public static final String COL_QUANTITY = "quantity";
    // orders
    public static final String COL_ORDER_NO = "order_no";
    public static final String COL_RECEIVER = "receiver";
    public static final String COL_ADDRESS = "address";
    public static final String COL_TOTAL_AMOUNT = "total_amount";
    // order_item
    public static final String COL_ORDER_ID = "order_id";
    public static final String COL_PRODUCT_NAME = "product_name";

    private static volatile MarketDBHelper instance;
    private final Context context;

    private MarketDBHelper(Context context) {
        super(context.getApplicationContext(), DB_NAME, null, DB_VERSION);
        this.context = context.getApplicationContext();
    }

    public static MarketDBHelper getInstance(Context context) {
        if (instance == null) {
            synchronized (MarketDBHelper.class) {
                if (instance == null) {
                    instance = new MarketDBHelper(context);
                }
            }
        }
        return instance;
    }

    @Override
    public void onConfigure(SQLiteDatabase db) {
        super.onConfigure(db);
        // 每个连接都要打开外键约束，否则 ON DELETE CASCADE 不会生效
        db.setForeignKeyConstraintsEnabled(true);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE " + TABLE_USER + " ("
                + COL_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, "
                + COL_ACCOUNT + " TEXT NOT NULL UNIQUE, "
                + COL_PASSWORD_HASH + " TEXT NOT NULL, "
                + COL_NICKNAME + " TEXT NOT NULL, "
                + COL_PHONE + " TEXT, "
                + COL_CREATED_AT + " INTEGER NOT NULL)");

        db.execSQL("CREATE TABLE " + TABLE_PRODUCT + " ("
                + COL_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, "
                + COL_NAME + " TEXT NOT NULL, "
                + COL_PRICE + " REAL NOT NULL CHECK(" + COL_PRICE + " >= 0), "
                + COL_CATEGORY + " TEXT NOT NULL, "
                + COL_CONDITION + " TEXT NOT NULL, "
                + COL_DESCRIPTION + " TEXT, "
                + COL_COVER_PATH + " TEXT, "
                + COL_SELLER_ID + " INTEGER NOT NULL, "
                + COL_STATUS + " TEXT NOT NULL DEFAULT '在售', "
                + COL_CREATED_AT + " INTEGER NOT NULL, "
                + "FOREIGN KEY(" + COL_SELLER_ID + ") REFERENCES " + TABLE_USER + "(" + COL_ID + "))");

        db.execSQL("CREATE TABLE " + TABLE_CART + " ("
                + COL_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, "
                + COL_USER_ID + " INTEGER NOT NULL, "
                + COL_PRODUCT_ID + " INTEGER NOT NULL, "
                + COL_QUANTITY + " INTEGER NOT NULL CHECK(" + COL_QUANTITY + " > 0), "
                + "FOREIGN KEY(" + COL_USER_ID + ") REFERENCES " + TABLE_USER + "(" + COL_ID + ") ON DELETE CASCADE, "
                + "FOREIGN KEY(" + COL_PRODUCT_ID + ") REFERENCES " + TABLE_PRODUCT + "(" + COL_ID + ") ON DELETE CASCADE, "
                + "UNIQUE(" + COL_USER_ID + ", " + COL_PRODUCT_ID + "))");

        db.execSQL("CREATE TABLE " + TABLE_ORDER + " ("
                + COL_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, "
                + COL_ORDER_NO + " TEXT NOT NULL UNIQUE, "
                + COL_USER_ID + " INTEGER NOT NULL, "
                + COL_RECEIVER + " TEXT NOT NULL, "
                + COL_PHONE + " TEXT NOT NULL, "
                + COL_ADDRESS + " TEXT NOT NULL, "
                + COL_TOTAL_AMOUNT + " REAL NOT NULL, "
                + COL_STATUS + " TEXT NOT NULL, "
                + COL_CREATED_AT + " INTEGER NOT NULL, "
                + "FOREIGN KEY(" + COL_USER_ID + ") REFERENCES " + TABLE_USER + "(" + COL_ID + "))");

        // order_item 是订单快照：只对 order_id 建外键（订单删除时明细级联删除），
        // product_id 故意不建外键——商品被删除后历史订单仍要能完整展示。
        db.execSQL("CREATE TABLE " + TABLE_ORDER_ITEM + " ("
                + COL_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, "
                + COL_ORDER_ID + " INTEGER NOT NULL, "
                + COL_PRODUCT_ID + " INTEGER NOT NULL, "
                + COL_PRODUCT_NAME + " TEXT NOT NULL, "
                + COL_PRICE + " REAL NOT NULL, "
                + COL_QUANTITY + " INTEGER NOT NULL CHECK(" + COL_QUANTITY + " > 0), "
                + COL_COVER_PATH + " TEXT, "
                + "FOREIGN KEY(" + COL_ORDER_ID + ") REFERENCES " + TABLE_ORDER + "(" + COL_ID + ") ON DELETE CASCADE)");

        seed(db);
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        db.execSQL("DROP TABLE IF EXISTS " + TABLE_ORDER_ITEM);
        db.execSQL("DROP TABLE IF EXISTS " + TABLE_ORDER);
        db.execSQL("DROP TABLE IF EXISTS " + TABLE_CART);
        db.execSQL("DROP TABLE IF EXISTS " + TABLE_PRODUCT);
        db.execSQL("DROP TABLE IF EXISTS " + TABLE_USER);
        onCreate(db);
    }

    // ------------------------------------------------------------------ 初始数据

    private void seed(SQLiteDatabase db) {
        long now = System.currentTimeMillis();
        long day = 24L * 3600L * 1000L;
        long hour = 3600L * 1000L;

        long yfh = insertUser(db, "yfh", "123456", "杨凡浩", "13800001234", now - 30 * day);
        long lin = insertUser(db, "linxm", "123456", "林小满", "13800138001", now - 40 * day);
        long chen = insertUser(db, "chenym", "123456", "陈一鸣", "13800138002", now - 35 * day);

        long p1 = insertProduct(db, "《Android移动应用开发》教材", 28.0, "教材", "九成新",
                "大二下学期用过的教材，重点章节有少量铅笔笔记，不影响阅读，适合准备期末和项目实战的同学。",
                R.drawable.cover_1, lin, "在售", now - 1 * hour);
        long p2 = insertProduct(db, "高等数学 同济第七版（上下册）", 35.0, "教材", "八成新",
                "上下两册一起出，课后习题基本没写过，书角有轻微磨损，不影响使用。",
                R.drawable.cover_2, chen, "在售", now - 2 * hour);
        long p3 = insertProduct(db, "考研英语一真题 2010-2024", 15.0, "教材", "全新",
                "买重了一套，全新未拆封，适合准备考研的同学。",
                R.drawable.cover_3, lin, "在售", now - 3 * hour);
        long p4 = insertProduct(db, "漫步者真无线蓝牙耳机", 89.0, "数码", "九五新",
                "用了不到一个月，音质清晰、续航正常，因换了入耳式所以出掉，配件齐全。",
                R.drawable.cover_4, chen, "已售出", now - 4 * hour);
        long p5 = insertProduct(db, "87 键机械键盘 青轴", 120.0, "数码", "九成新",
                "青轴手感清脆，灯效正常，宿舍用怕吵所以转手，送拔键器。",
                R.drawable.cover_5, lin, "已售出", now - 5 * hour);
        long p6 = insertProduct(db, "宿舍充电式小台灯", 19.9, "生活", "全新",
                "三档调光，USB 充电，买多了全新未使用。",
                R.drawable.cover_6, chen, "在售", now - 6 * hour);
        insertProduct(db, "迷你加湿器 300ml", 25.0, "生活", "九成新",
                "冬天宿舍干燥入手，用了几次，功能正常，带一根 USB 线。",
                R.drawable.cover_7, lin, "在售", now - 7 * hour);
        insertProduct(db, "羽毛球拍对拍（含手胶）", 45.0, "运动", "八成新",
                "体育课买的对拍，打过几次，拍线完好，送三个羽毛球。",
                R.drawable.cover_8, chen, "在售", now - 8 * hour);
        long p9 = insertProduct(db, "5 号排球 全新未拆", 30.0, "运动", "全新",
                "全新未拆封，手感柔软，适合体育课和课后锻炼。",
                R.drawable.cover_9, lin, "已售出", now - 9 * hour);
        long p10 = insertProduct(db, "帆布托特包 米白色", 12.0, "其他", "全新",
                "社团活动剩下的全新帆布包，容量大，可以装下 A4 课本和笔记本电脑。",
                R.drawable.cover_10, chen, "在售", now - 10 * hour);

        // 演示账号杨凡浩的初始购物车：教材 1 件 + 台灯 2 件
        insertCart(db, yfh, p1, 1);
        insertCart(db, yfh, p6, 2);

        // 历史订单 1：已完成（耳机快照）
        long o1 = insertOrder(db, "CM202612201030168", yfh, "杨凡浩", "13800001234",
                "河南财经政法大学郑东校区 3 号宿舍楼 502", 89.0, "已完成", now - 5 * day);
        insertOrderItem(db, o1, p4, "漫步者真无线蓝牙耳机", 89.0, 1, R.drawable.cover_4);

        // 历史订单 2：待发货（机械键盘 + 排球两个快照）
        long o2 = insertOrder(db, "CM202612241815302", yfh, "杨凡浩", "13800001234",
                "河南财经政法大学郑东校区 3 号宿舍楼 502", 150.0, "待发货", now - 1 * day);
        insertOrderItem(db, o2, p5, "87 键机械键盘 青轴", 120.0, 1, R.drawable.cover_5);
        insertOrderItem(db, o2, p9, "5 号排球 全新未拆", 30.0, 1, R.drawable.cover_9);
    }

    private long insertUser(SQLiteDatabase db, String account, String rawPassword,
                            String nickname, String phone, long createdAt) {
        ContentValues v = new ContentValues();
        v.put(COL_ACCOUNT, account);
        v.put(COL_PASSWORD_HASH, PasswordUtil.hash(account, rawPassword));
        v.put(COL_NICKNAME, nickname);
        v.put(COL_PHONE, phone);
        v.put(COL_CREATED_AT, createdAt);
        return db.insertOrThrow(TABLE_USER, null, v);
    }

    private long insertProduct(SQLiteDatabase db, String name, double price, String category,
                               String condition, String description, int coverRes, long sellerId,
                               String status, long createdAt) {
        String coverName = context.getResources().getResourceEntryName(coverRes) + ".jpg";
        String coverPath = ImageUtil.copyDrawableToFile(context, coverRes, "seed_" + coverName);
        ContentValues v = new ContentValues();
        v.put(COL_NAME, name);
        v.put(COL_PRICE, price);
        v.put(COL_CATEGORY, category);
        v.put(COL_CONDITION, condition);
        v.put(COL_DESCRIPTION, description);
        v.put(COL_COVER_PATH, coverPath);
        v.put(COL_SELLER_ID, sellerId);
        v.put(COL_STATUS, status);
        v.put(COL_CREATED_AT, createdAt);
        return db.insertOrThrow(TABLE_PRODUCT, null, v);
    }

    private void insertCart(SQLiteDatabase db, long userId, long productId, int quantity) {
        ContentValues v = new ContentValues();
        v.put(COL_USER_ID, userId);
        v.put(COL_PRODUCT_ID, productId);
        v.put(COL_QUANTITY, quantity);
        db.insertOrThrow(TABLE_CART, null, v);
    }

    private long insertOrder(SQLiteDatabase db, String orderNo, long userId, String receiver,
                             String phone, String address, double total, String status, long createdAt) {
        ContentValues v = new ContentValues();
        v.put(COL_ORDER_NO, orderNo);
        v.put(COL_USER_ID, userId);
        v.put(COL_RECEIVER, receiver);
        v.put(COL_PHONE, phone);
        v.put(COL_ADDRESS, address);
        v.put(COL_TOTAL_AMOUNT, total);
        v.put(COL_STATUS, status);
        v.put(COL_CREATED_AT, createdAt);
        return db.insertOrThrow(TABLE_ORDER, null, v);
    }

    private void insertOrderItem(SQLiteDatabase db, long orderId, long productId, String productName,
                                 double price, int quantity, int coverRes) {
        String coverName = context.getResources().getResourceEntryName(coverRes) + ".jpg";
        String coverPath = ImageUtil.copyDrawableToFile(context, coverRes, "seed_" + coverName);
        ContentValues v = new ContentValues();
        v.put(COL_ORDER_ID, orderId);
        v.put(COL_PRODUCT_ID, productId);
        v.put(COL_PRODUCT_NAME, productName);
        v.put(COL_PRICE, price);
        v.put(COL_QUANTITY, quantity);
        v.put(COL_COVER_PATH, coverPath);
        db.insertOrThrow(TABLE_ORDER_ITEM, null, v);
    }
}
