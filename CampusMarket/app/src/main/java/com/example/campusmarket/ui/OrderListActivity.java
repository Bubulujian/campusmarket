package com.example.campusmarket.ui;

import android.app.Activity;
import android.content.Intent;
import android.database.ContentObserver;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.widget.TextView;

import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.campusmarket.R;
import com.example.campusmarket.adapter.OrderAdapter;
import com.example.campusmarket.data.dao.OrderDao;
import com.example.campusmarket.data.model.Order;
import com.example.campusmarket.provider.MarketContract;
import com.example.campusmarket.util.SPUtil;

import java.util.List;

/** 我的订单列表页：按时间倒序展示当前用户所有订单，点击进入订单详情 */
public class OrderListActivity extends Activity {

    private RecyclerView rvOrders;
    private OrderAdapter adapter;
    private TextView tvSub;
    private TextView tvEmpty;
    private ContentObserver orderObserver;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_order_list);

        rvOrders = findViewById(R.id.rv_orders);
        tvSub = findViewById(R.id.tv_sub);
        tvEmpty = findViewById(R.id.tv_empty);

        findViewById(R.id.tv_back).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                finish();
            }
        });

        rvOrders.setLayoutManager(new LinearLayoutManager(this));
        adapter = new OrderAdapter(this, new OrderAdapter.OnItemClickListener() {
            @Override
            public void onItemClick(Order order) {
                Intent intent = new Intent(OrderListActivity.this, OrderDetailActivity.class);
                intent.putExtra("order_id", order.id);
                startActivity(intent);
            }
        });
        rvOrders.setAdapter(adapter);

        orderObserver = new ContentObserver(new Handler(Looper.getMainLooper())) {
            @Override
            public void onChange(boolean selfChange) {
                loadOrders();
            }
        };
        getContentResolver().registerContentObserver(MarketContract.ORDER_URI, true, orderObserver);
        getContentResolver().registerContentObserver(MarketContract.ORDER_ITEM_URI, true, orderObserver);
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadOrders();
    }

    private void loadOrders() {
        if (isFinishing()) {
            return;
        }
        List<Order> orders = OrderDao.listOrders(this, SPUtil.getUserId(this));
        adapter.setData(orders);
        tvSub.setText("共 " + orders.size() + " 笔订单 · 按时间倒序排列");
        tvEmpty.setVisibility(orders.isEmpty() ? View.VISIBLE : View.GONE);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (orderObserver != null) {
            getContentResolver().unregisterContentObserver(orderObserver);
            orderObserver = null;
        }
    }
}
