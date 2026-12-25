package com.example.campusmarket.ui;

import android.Manifest;
import android.app.Activity;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.PackageManager;
import android.database.ContentObserver;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.EditText;
import android.widget.TextView;

import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.campusmarket.R;
import com.example.campusmarket.adapter.ProductAdapter;
import com.example.campusmarket.data.dao.CartDao;
import com.example.campusmarket.data.dao.ProductDao;
import com.example.campusmarket.data.model.Product;
import com.example.campusmarket.provider.MarketContract;
import com.example.campusmarket.receiver.MarketReceiver;
import com.example.campusmarket.util.NetworkUtil;
import com.example.campusmarket.util.SPUtil;

import java.util.List;

/**
 * 主界面（商品列表页）：
 * 1. RecyclerView 展示 ContentProvider 查询出的真实商品数据；
 * 2. 关键词搜索 + 分类筛选（全部/教材/数码/生活/运动/其他）；
 * 3. 注册 ContentObserver + 动态广播接收者，数据变化后列表自动刷新；
 * 4. 底部导航：首页 / 购物车 / 发布 / 订单 / 我的。
 */
public class MainActivity extends Activity {

    private static final int REQ_NOTIFY = 101;

    private final String[] categories = {"全部", "教材", "数码", "生活", "运动", "其他"};
    private String currentCategory = "全部";

    private EditText etSearch;
    private TextView tvGreeting;
    private TextView tvTip;
    private TextView tvNotice;
    private TextView tvRefreshTip;
    private TextView tvEmpty;
    private TextView navCart;
    private TextView[] chipViews;

    private RecyclerView rvProducts;
    private ProductAdapter adapter;

    private ContentObserver productObserver;
    private MarketReceiver marketReceiver;
    private final Handler uiHandler = new Handler(Looper.getMainLooper());

    private final Runnable hideRefreshTip = new Runnable() {
        @Override
        public void run() {
            tvRefreshTip.setVisibility(View.GONE);
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        if (!SPUtil.isLoggedIn(this)) {
            goLogin();
            return;
        }

        tvGreeting = findViewById(R.id.tv_greeting);
        tvTip = findViewById(R.id.tv_tip);
        tvNotice = findViewById(R.id.tv_notice);
        tvRefreshTip = findViewById(R.id.tv_refresh_tip);
        tvEmpty = findViewById(R.id.tv_empty);
        etSearch = findViewById(R.id.et_search);
        rvProducts = findViewById(R.id.rv_products);
        navCart = findViewById(R.id.nav_cart);

        tvGreeting.setText("你好，" + SPUtil.getNickname(this) + " · 让闲置流动起来");

        rvProducts.setLayoutManager(new LinearLayoutManager(this));
        adapter = new ProductAdapter(this, new ProductAdapter.OnItemClickListener() {
            @Override
            public void onItemClick(Product product) {
                Intent intent = new Intent(MainActivity.this, ProductDetailActivity.class);
                intent.putExtra("product_id", product.id);
                startActivity(intent);
            }
        });
        rvProducts.setAdapter(adapter);

        initChips();

        etSearch.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
            }

            @Override
            public void afterTextChanged(Editable s) {
                loadProducts();
            }
        });

        // 底部导航
        findViewById(R.id.nav_home).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                etSearch.setText("");
                currentCategory = "全部";
                updateChips();
                rvProducts.scrollToPosition(0);
                loadProducts();
            }
        });
        navCart.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startActivity(new Intent(MainActivity.this, CartActivity.class));
            }
        });
        findViewById(R.id.nav_publish).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startActivity(new Intent(MainActivity.this, PublishActivity.class));
            }
        });
        findViewById(R.id.nav_orders).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startActivity(new Intent(MainActivity.this, OrderListActivity.class));
            }
        });
        findViewById(R.id.nav_mine).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startActivity(new Intent(MainActivity.this, SettingsActivity.class));
            }
        });
        findViewById(R.id.tv_settings).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startActivity(new Intent(MainActivity.this, SettingsActivity.class));
            }
        });

        registerObservers();
        requestNotifyPermission();
        loadNotice();
    }

    /**
     * 第 9 章网络编程：子线程通过 HttpURLConnection 请求 JSON 接口，
     * 解析成功后用 runOnUiThread 更新公告栏并缓存到 SharedPreferences。
     */
    private void loadNotice() {
        final String cached = SPUtil.getNotice(this);
        tvNotice.setText(cached.isEmpty() ? "校园公告：正在联网获取每日一句…" : "校园公告：" + cached);
        new Thread(new Runnable() {
            @Override
            public void run() {
                final String notice = NetworkUtil.fetchNotice();
                runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        if (isFinishing()) {
                            return;
                        }
                        if (!notice.isEmpty()) {
                            SPUtil.setNotice(MainActivity.this, notice);
                            tvNotice.setText("校园公告（联网 JSON 解析）：" + notice);
                        } else if (cached.isEmpty()) {
                            tvNotice.setText("校园公告：网络暂不可用，已显示本地内容");
                        }
                    }
                });
            }
        }).start();
    }

    private void goLogin() {
        Intent intent = new Intent(this, LoginActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }

    private void initChips() {
        int[] ids = {R.id.chip_all, R.id.chip_book, R.id.chip_digital,
                R.id.chip_life, R.id.chip_sport, R.id.chip_other};
        chipViews = new TextView[ids.length];
        for (int i = 0; i < ids.length; i++) {
            chipViews[i] = findViewById(ids[i]);
            final String category = categories[i];
            chipViews[i].setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    currentCategory = category;
                    updateChips();
                    loadProducts();
                }
            });
        }
        updateChips();
    }

    private void updateChips() {
        for (int i = 0; i < chipViews.length; i++) {
            boolean selected = categories[i].equals(currentCategory);
            chipViews[i].setSelected(selected);
            chipViews[i].setBackgroundResource(selected ? R.drawable.bg_chip_selected : R.drawable.bg_chip_normal);
            chipViews[i].setTextColor(selected ? getColor(R.color.white) : getColor(R.color.text_secondary));
        }
    }

    /**
     * 注册两种刷新机制：
     * 1. ContentObserver：Provider notifyChange 后回调；
     * 2. 动态广播接收者：收到 Provider 发出的 ACTION_DATA_CHANGED 后回调。
     */
    private void registerObservers() {
        productObserver = new ContentObserver(new Handler(Looper.getMainLooper())) {
            @Override
            public void onChange(boolean selfChange) {
                if (isFinishing()) {
                    return;
                }
                loadProducts();
                showRefreshTip("ContentObserver 收到数据变更，商品列表已自动刷新");
            }
        };
        getContentResolver().registerContentObserver(MarketContract.PRODUCT_URI, true, productObserver);

        marketReceiver = new MarketReceiver(new MarketReceiver.OnReceiveListener() {
            @Override
            public void onReceive(Intent intent) {
                if (isFinishing()) {
                    return;
                }
                loadProducts();
                showRefreshTip("已收到数据变更广播 ACTION_DATA_CHANGED，商品列表自动刷新");
            }
        });
        ContextCompat.registerReceiver(this, marketReceiver,
                new IntentFilter(MarketContract.ACTION_DATA_CHANGED), ContextCompat.RECEIVER_NOT_EXPORTED);
    }

    private void showRefreshTip(String message) {
        tvRefreshTip.setText(message);
        tvRefreshTip.setVisibility(View.VISIBLE);
        uiHandler.removeCallbacks(hideRefreshTip);
        uiHandler.postDelayed(hideRefreshTip, 3000);
    }

    private void loadProducts() {
        String keyword = etSearch.getText().toString().trim();
        List<Product> list = ProductDao.query(this, keyword, currentCategory, false, 0);
        adapter.setData(list);
        tvTip.setText("共 " + list.size() + " 件商品 · 数据来自 ContentProvider 查询");
        tvEmpty.setVisibility(list.isEmpty() ? View.VISIBLE : View.GONE);
        updateCartBadge();
    }

    private void updateCartBadge() {
        int count = CartDao.count(this, SPUtil.getUserId(this));
        navCart.setText(count > 0 ? "购物车(" + count + ")" : "购物车");
        navCart.setTextColor(count > 0 ? getColor(R.color.primary) : getColor(R.color.text_secondary));
    }

    private void requestNotifyPermission() {
        if (Build.VERSION.SDK_INT >= 33
                && ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this,
                    new String[]{Manifest.permission.POST_NOTIFICATIONS}, REQ_NOTIFY);
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (!SPUtil.isLoggedIn(this)) {
            goLogin();
            return;
        }
        tvGreeting.setText("你好，" + SPUtil.getNickname(this) + " · 让闲置流动起来");
        loadProducts();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        uiHandler.removeCallbacks(hideRefreshTip);
        if (productObserver != null) {
            getContentResolver().unregisterContentObserver(productObserver);
            productObserver = null;
        }
        if (marketReceiver != null) {
            unregisterReceiver(marketReceiver);
            marketReceiver = null;
        }
    }
}
