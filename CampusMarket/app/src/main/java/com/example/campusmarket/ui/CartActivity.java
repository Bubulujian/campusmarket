package com.example.campusmarket.ui;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.DialogInterface;
import android.content.Intent;
import android.database.ContentObserver;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.campusmarket.R;
import com.example.campusmarket.adapter.CartAdapter;
import com.example.campusmarket.data.dao.CartDao;
import com.example.campusmarket.data.model.CartItem;
import com.example.campusmarket.provider.MarketContract;
import com.example.campusmarket.util.SPUtil;

import java.util.List;
import java.util.Locale;

/**
 * 购物车页：
 * 1. RecyclerView 展示当前用户购物车（cart 表 + product 表拼出的 CartItem）；
 * 2. “－ / ＋”修改数量，数量为 1 时继续减会弹出移除确认框；
 * 3. “删除”先弹 AlertDialog 确认，确认后通过 Provider 删除并自动刷新；
 * 4. 底部实时合计金额，点击“去结算”携带 mode=cart 跳转结算页。
 */
public class CartActivity extends Activity {

    private RecyclerView rvCart;
    private CartAdapter adapter;
    private TextView tvSub;
    private TextView tvEmpty;
    private TextView tvTotal;
    private TextView btnCheckout;
    private ContentObserver cartObserver;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_cart);

        rvCart = findViewById(R.id.rv_cart);
        tvSub = findViewById(R.id.tv_sub);
        tvEmpty = findViewById(R.id.tv_empty);
        tvTotal = findViewById(R.id.tv_total);
        btnCheckout = findViewById(R.id.btn_checkout);

        findViewById(R.id.tv_back).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                finish();
            }
        });

        rvCart.setLayoutManager(new LinearLayoutManager(this));
        adapter = new CartAdapter(this, new CartAdapter.Listener() {
            @Override
            public void onPlus(CartItem item) {
                CartDao.updateQuantity(CartActivity.this, item.cartId, item.quantity + 1);
            }

            @Override
            public void onMinus(CartItem item) {
                if (item.quantity <= 1) {
                    confirmRemove(item);
                } else {
                    CartDao.updateQuantity(CartActivity.this, item.cartId, item.quantity - 1);
                }
            }

            @Override
            public void onDelete(CartItem item) {
                confirmRemove(item);
            }
        });
        rvCart.setAdapter(adapter);

        btnCheckout.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Intent intent = new Intent(CartActivity.this, CheckoutActivity.class);
                intent.putExtra("mode", "cart");
                startActivity(intent);
            }
        });

        cartObserver = new ContentObserver(new Handler(Looper.getMainLooper())) {
            @Override
            public void onChange(boolean selfChange) {
                loadCart();
            }
        };
        getContentResolver().registerContentObserver(MarketContract.CART_URI, true, cartObserver);
        getContentResolver().registerContentObserver(MarketContract.PRODUCT_URI, true, cartObserver);
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadCart();
    }

    private void loadCart() {
        if (isFinishing()) {
            return;
        }
        List<CartItem> items = CartDao.list(this, SPUtil.getUserId(this));
        adapter.setData(items);
        double total = 0;
        for (CartItem item : items) {
            total += item.getSubtotal();
        }
        tvSub.setText("共 " + items.size() + " 种商品 · 数量增减与删除实时写入数据库");
        tvTotal.setText(String.format(Locale.CHINA, "合计：¥%.2f", total));
        tvEmpty.setVisibility(items.isEmpty() ? View.VISIBLE : View.GONE);
        btnCheckout.setEnabled(!items.isEmpty());
        btnCheckout.setAlpha(items.isEmpty() ? 0.5f : 1f);
    }

    private void confirmRemove(final CartItem item) {
        new AlertDialog.Builder(this)
                .setTitle("移除商品")
                .setMessage("确定将「" + item.product.name + "」从购物车移除吗？")
                .setNegativeButton("取消", new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        dialog.dismiss();
                    }
                })
                .setPositiveButton("移除", new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        CartDao.delete(CartActivity.this, item.cartId);
                        Toast.makeText(CartActivity.this, "已从购物车移除", Toast.LENGTH_SHORT).show();
                    }
                })
                .show();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (cartObserver != null) {
            getContentResolver().unregisterContentObserver(cartObserver);
            cartObserver = null;
        }
    }
}
