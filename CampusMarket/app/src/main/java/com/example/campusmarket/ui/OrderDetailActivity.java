package com.example.campusmarket.ui;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.DialogInterface;
import android.content.Intent;
import android.database.ContentObserver;
import android.graphics.Bitmap;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import com.example.campusmarket.R;
import com.example.campusmarket.data.dao.OrderDao;
import com.example.campusmarket.data.model.Order;
import com.example.campusmarket.data.model.OrderItem;
import com.example.campusmarket.provider.MarketContract;
import com.example.campusmarket.service.OrderReminderService;
import com.example.campusmarket.util.ImageUtil;
import com.example.campusmarket.util.SPUtil;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/**
 * 订单详情页：
 * 1. 展示订单号、下单时间、收货信息与商品快照（order_item 中保存的商品名/单价/数量/封面）；
 * 2. 待发货订单可以“确认收货”（状态改为已完成）、也可以“提醒卖家发货”
 *    （启动 OrderReminderService 发送通知）；
 * 3. 注册 ContentObserver，状态变化后自动刷新。
 */
public class OrderDetailActivity extends Activity {

    private long orderId;
    private Order order;

    private TextView tvStatus;
    private TextView tvStatusTip;
    private TextView tvOrderNo;
    private TextView tvTime;
    private TextView tvReceiver;
    private TextView tvAddress;
    private LinearLayout containerItems;
    private TextView tvTotal;
    private TextView btnAction;
    private TextView btnRemind;
    private ContentObserver orderObserver;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_order_detail);

        orderId = getIntent().getLongExtra("order_id", -1);

        tvStatus = findViewById(R.id.tv_status);
        tvStatusTip = findViewById(R.id.tv_status_tip);
        tvOrderNo = findViewById(R.id.tv_order_no);
        tvTime = findViewById(R.id.tv_time);
        tvReceiver = findViewById(R.id.tv_receiver);
        tvAddress = findViewById(R.id.tv_address);
        containerItems = findViewById(R.id.container_items);
        tvTotal = findViewById(R.id.tv_total);
        btnAction = findViewById(R.id.btn_action);
        btnRemind = findViewById(R.id.btn_remind);

        findViewById(R.id.tv_back).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                finish();
            }
        });

        btnRemind.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startService(new Intent(OrderDetailActivity.this, OrderReminderService.class));
                Toast.makeText(OrderDetailActivity.this, "已通过 Service 发送提醒，请留意通知栏", Toast.LENGTH_SHORT).show();
            }
        });

        btnAction.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                onActionClick();
            }
        });

        orderObserver = new ContentObserver(new Handler(Looper.getMainLooper())) {
            @Override
            public void onChange(boolean selfChange) {
                loadOrder();
            }
        };
        getContentResolver().registerContentObserver(MarketContract.ORDER_URI, true, orderObserver);
        getContentResolver().registerContentObserver(MarketContract.ORDER_ITEM_URI, true, orderObserver);
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadOrder();
    }

    private void loadOrder() {
        if (isFinishing()) {
            return;
        }
        Order o = OrderDao.getOrder(this, orderId);
        if (o == null) {
            Toast.makeText(this, "订单不存在", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }
        order = o;
        tvOrderNo.setText("订单号：" + o.orderNo);
        SimpleDateFormat format = new SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.CHINA);
        tvTime.setText("下单时间：" + format.format(new Date(o.createdAt)));
        tvReceiver.setText("收货人：" + o.receiver + "    " + o.phone);
        tvAddress.setText("收货地址：" + o.address);
        tvTotal.setText(String.format(Locale.CHINA, "¥%.2f", o.totalAmount));

        if ("待发货".equals(o.status)) {
            tvStatus.setText("待发货");
            tvStatus.setTextColor(getColor(R.color.orange_text));
            tvStatusTip.setText("订单已提交，卖家正在准备商品，请耐心等待发货");
            btnAction.setText("确认收货");
            btnRemind.setVisibility(View.VISIBLE);
        } else if ("已完成".equals(o.status)) {
            tvStatus.setText("已完成");
            tvStatus.setTextColor(getColor(R.color.green));
            tvStatusTip.setText("交易已完成，感谢使用校园集市");
            btnAction.setText("再逛逛");
            btnRemind.setVisibility(View.GONE);
        } else {
            tvStatus.setText(o.status);
            tvStatus.setTextColor(getColor(R.color.text_secondary));
            tvStatusTip.setText("订单状态：" + o.status);
            btnAction.setText("再逛逛");
            btnRemind.setVisibility(View.GONE);
        }

        containerItems.removeAllViews();
        LayoutInflater inflater = LayoutInflater.from(this);
        for (OrderItem item : o.items) {
            View row = inflater.inflate(R.layout.item_snapshot_row, containerItems, false);
            ImageView ivCover = row.findViewById(R.id.iv_cover);
            TextView tvName = row.findViewById(R.id.tv_name);
            TextView tvPrice = row.findViewById(R.id.tv_price);
            TextView tvSubtotal = row.findViewById(R.id.tv_subtotal);

            Bitmap bitmap = ImageUtil.load(item.coverPath, 160);
            if (bitmap != null) {
                ivCover.setImageBitmap(bitmap);
            } else {
                ivCover.setImageResource(R.drawable.cover_1);
            }
            tvName.setText(item.productName);
            tvPrice.setText(String.format(Locale.CHINA, "¥%.2f × %d（下单快照）", item.price, item.quantity));
            tvSubtotal.setText(String.format(Locale.CHINA, "¥%.2f", item.getSubtotal()));
            containerItems.addView(row);
        }
    }

    private void onActionClick() {
        if (order == null) {
            return;
        }
        if ("待发货".equals(order.status)) {
            new AlertDialog.Builder(this)
                    .setTitle("确认收货")
                    .setMessage("确认已经收到商品了吗？确认后订单状态将变为“已完成”。")
                    .setNegativeButton("取消", new DialogInterface.OnClickListener() {
                        @Override
                        public void onClick(DialogInterface dialog, int which) {
                            dialog.dismiss();
                        }
                    })
                    .setPositiveButton("确认收货", new DialogInterface.OnClickListener() {
                        @Override
                        public void onClick(DialogInterface dialog, int which) {
                            OrderDao.updateStatus(OrderDetailActivity.this, orderId, "已完成");
                            Toast.makeText(OrderDetailActivity.this, "已确认收货", Toast.LENGTH_SHORT).show();
                        }
                    })
                    .show();
        } else {
            Intent intent = new Intent(this, MainActivity.class);
            intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
            startActivity(intent);
            finish();
        }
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
