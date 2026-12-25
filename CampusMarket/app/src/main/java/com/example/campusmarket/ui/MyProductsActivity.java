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
import com.example.campusmarket.adapter.MyProductAdapter;
import com.example.campusmarket.data.dao.ProductDao;
import com.example.campusmarket.data.model.Product;
import com.example.campusmarket.provider.MarketContract;
import com.example.campusmarket.util.SPUtil;

import java.util.List;

/**
 * 我的发布管理页：只查询 seller_id 等于当前用户的商品，
 * 每条记录可点“编辑”（带 product_id 跳发布页）或“删除”（AlertDialog 确认后通过 Provider 删除）。
 */
public class MyProductsActivity extends Activity {

    private RecyclerView rvMyProducts;
    private MyProductAdapter adapter;
    private TextView tvCount;
    private TextView tvEmpty;
    private ContentObserver productObserver;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_my_products);

        rvMyProducts = findViewById(R.id.rv_my_products);
        tvCount = findViewById(R.id.tv_count);
        tvEmpty = findViewById(R.id.tv_empty);

        findViewById(R.id.tv_back).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                finish();
            }
        });

        rvMyProducts.setLayoutManager(new LinearLayoutManager(this));
        adapter = new MyProductAdapter(this, new MyProductAdapter.Listener() {
            @Override
            public void onEdit(Product product) {
                Intent intent = new Intent(MyProductsActivity.this, PublishActivity.class);
                intent.putExtra("product_id", product.id);
                startActivity(intent);
            }

            @Override
            public void onDelete(final Product product) {
                new AlertDialog.Builder(MyProductsActivity.this)
                        .setTitle("删除商品")
                        .setMessage("确定要删除「" + product.name + "」吗？删除后无法恢复。")
                        .setNegativeButton("取消", new DialogInterface.OnClickListener() {
                            @Override
                            public void onClick(DialogInterface dialog, int which) {
                                dialog.dismiss();
                            }
                        })
                        .setPositiveButton("删除", new DialogInterface.OnClickListener() {
                            @Override
                            public void onClick(DialogInterface dialog, int which) {
                                ProductDao.delete(MyProductsActivity.this, product.id);
                                Toast.makeText(MyProductsActivity.this, "商品已删除", Toast.LENGTH_SHORT).show();
                            }
                        })
                        .show();
            }
        });
        rvMyProducts.setAdapter(adapter);

        productObserver = new ContentObserver(new Handler(Looper.getMainLooper())) {
            @Override
            public void onChange(boolean selfChange) {
                loadMyProducts();
            }
        };
        getContentResolver().registerContentObserver(MarketContract.PRODUCT_URI, true, productObserver);
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadMyProducts();
    }

    private void loadMyProducts() {
        if (isFinishing()) {
            return;
        }
        List<Product> list = ProductDao.query(this, "", "全部", true, SPUtil.getUserId(this));
        adapter.setData(list);
        tvCount.setText("我共发布了 " + list.size() + " 件商品");
        tvEmpty.setVisibility(list.isEmpty() ? View.VISIBLE : View.GONE);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (productObserver != null) {
            getContentResolver().unregisterContentObserver(productObserver);
            productObserver = null;
        }
    }
}
