package com.example.campusmarket.ui;

import android.Manifest;
import android.app.Activity;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.graphics.Bitmap;
import android.net.Uri;
import android.os.Bundle;
import android.provider.ContactsContract;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import com.example.campusmarket.R;
import com.example.campusmarket.data.dao.CartDao;
import com.example.campusmarket.data.dao.OrderDao;
import com.example.campusmarket.data.dao.ProductDao;
import com.example.campusmarket.data.model.CartItem;
import com.example.campusmarket.data.model.Product;
import com.example.campusmarket.service.OrderReminderService;
import com.example.campusmarket.util.ImageUtil;
import com.example.campusmarket.util.SPUtil;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * 结算页：
 * 1. 支持两种来源：mode=cart（购物车全部商品）与 mode=buy_now（详情页立即购买）；
 * 2. “从通讯录选择”通过隐式 Intent ACTION_PICK 打开系统通讯录，返回的 Uri 再查询
 *    ContactsContract 得到联系人姓名和电话，自动回填收货人与手机号；
 * 3. 校验收货人、手机号、地址后调用 OrderDao.createOrder 事务下单；
 * 4. 下单成功后启动 OrderReminderService 发送订单提醒通知，并跳到订单详情页。
 */
public class CheckoutActivity extends Activity {

    private static final int REQ_PERM_CONTACTS = 300;
    private static final int REQ_PICK_CONTACT = 301;

    private String mode = "cart";
    private long productId = -1;
    private int quantity = 1;
    private List<CartItem> items = new ArrayList<>();

    private LinearLayout containerItems;
    private TextView tvTotal;
    private EditText etReceiver;
    private EditText etPhone;
    private EditText etAddress;
    private TextView tvError;
    private TextView btnSubmit;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_checkout);

        mode = getIntent().getStringExtra("mode");
        if (mode == null) {
            mode = "cart";
        }
        productId = getIntent().getLongExtra("product_id", -1);
        quantity = getIntent().getIntExtra("quantity", 1);

        containerItems = findViewById(R.id.container_items);
        tvTotal = findViewById(R.id.tv_total);
        etReceiver = findViewById(R.id.et_receiver);
        etPhone = findViewById(R.id.et_phone);
        etAddress = findViewById(R.id.et_address);
        tvError = findViewById(R.id.tv_error);
        btnSubmit = findViewById(R.id.btn_submit);

        findViewById(R.id.tv_back).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                finish();
            }
        });
        findViewById(R.id.btn_pick_contact).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                pickContact();
            }
        });
        btnSubmit.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                submitOrder();
            }
        });

        // 默认用当前账号的昵称与手机号预填，用户可以修改或从通讯录选择
        etReceiver.setText(SPUtil.getNickname(this));
        etPhone.setText(SPUtil.getPhone(this));

        loadItems();
    }

    private void loadItems() {
        items.clear();
        if ("buy_now".equals(mode)) {
            Product product = ProductDao.getById(this, productId);
            if (product == null || !product.isOnSale()) {
                Toast.makeText(this, "商品已售出或不存在", Toast.LENGTH_SHORT).show();
                finish();
                return;
            }
            CartItem item = new CartItem();
            item.cartId = 0;
            item.product = product;
            item.quantity = quantity;
            items.add(item);
        } else {
            items.addAll(CartDao.list(this, SPUtil.getUserId(this)));
            if (items.isEmpty()) {
                Toast.makeText(this, "购物车为空", Toast.LENGTH_SHORT).show();
                finish();
                return;
            }
        }
        renderItems();
    }

    private void renderItems() {
        containerItems.removeAllViews();
        double total = 0;
        LayoutInflater inflater = LayoutInflater.from(this);
        for (CartItem item : items) {
            View row = inflater.inflate(R.layout.item_snapshot_row, containerItems, false);
            ImageView ivCover = row.findViewById(R.id.iv_cover);
            TextView tvName = row.findViewById(R.id.tv_name);
            TextView tvPrice = row.findViewById(R.id.tv_price);
            TextView tvSubtotal = row.findViewById(R.id.tv_subtotal);

            Bitmap bitmap = ImageUtil.load(item.product.coverPath, 160);
            if (bitmap != null) {
                ivCover.setImageBitmap(bitmap);
            } else {
                ivCover.setImageResource(R.drawable.cover_1);
            }
            tvName.setText(item.product.name);
            tvPrice.setText(String.format(Locale.CHINA, "¥%.2f × %d", item.product.price, item.quantity));
            tvSubtotal.setText(String.format(Locale.CHINA, "¥%.2f", item.getSubtotal()));
            containerItems.addView(row);
            total += item.getSubtotal();
        }
        tvTotal.setText(String.format(Locale.CHINA, "合计：¥%.2f", total));
    }

    // ------------------------------------------------------------------ 系统通讯录

    private void pickContact() {
        if (checkSelfPermission(Manifest.permission.READ_CONTACTS)
                != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.READ_CONTACTS}, REQ_PERM_CONTACTS);
            return;
        }
        openContactPicker();
    }

    private void openContactPicker() {
        // 隐式 Intent：不指定具体 Activity，由系统弹出通讯录选择界面
        Intent intent = new Intent(Intent.ACTION_PICK, ContactsContract.CommonDataKinds.Phone.CONTENT_URI);
        try {
            startActivityForResult(intent, REQ_PICK_CONTACT);
        } catch (Exception e) {
            Toast.makeText(this, "未找到系统通讯录应用", Toast.LENGTH_SHORT).show();
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == REQ_PERM_CONTACTS) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                openContactPicker();
            } else {
                Toast.makeText(this, "未授予通讯录权限，可手动填写收货信息", Toast.LENGTH_SHORT).show();
            }
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == REQ_PICK_CONTACT && resultCode == RESULT_OK && data != null && data.getData() != null) {
            Uri uri = data.getData();
            Cursor cursor = getContentResolver().query(uri,
                    new String[]{ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
                            ContactsContract.CommonDataKinds.Phone.NUMBER},
                    null, null, null);
            if (cursor != null) {
                try {
                    if (cursor.moveToFirst()) {
                        String name = cursor.getString(0);
                        String number = cursor.getString(1);
                        if (name != null && !name.isEmpty()) {
                            etReceiver.setText(name);
                        }
                        if (number != null) {
                            etPhone.setText(normalizePhone(number));
                        }
                        tvError.setVisibility(View.GONE);
                        Toast.makeText(this, "已从通讯录选择：" + name, Toast.LENGTH_SHORT).show();
                    }
                } finally {
                    cursor.close();
                }
            }
        }
    }

    /** 去掉空格、横线和 +86 / 86 前缀，得到 11 位手机号 */
    private String normalizePhone(String raw) {
        String s = raw.replaceAll("[\\s\\-]", "").trim();
        if (s.startsWith("+86")) {
            s = s.substring(3);
        } else if (s.startsWith("86") && s.length() == 13) {
            s = s.substring(2);
        }
        return s;
    }

    // ------------------------------------------------------------------ 提交订单

    private void submitOrder() {
        String receiver = etReceiver.getText().toString().trim();
        String phone = etPhone.getText().toString().trim();
        String address = etAddress.getText().toString().trim();

        if (receiver.isEmpty()) {
            showError("请填写收货人姓名");
            return;
        }
        if (!phone.matches("^1[3-9]\\d{9}$")) {
            showError("请输入正确的 11 位手机号");
            return;
        }
        if (address.length() < 5) {
            showError("请填写详细的收货地址（不少于 5 个字）");
            return;
        }

        long orderId = OrderDao.createOrder(this, SPUtil.getUserId(this),
                receiver, phone, address, items, "cart".equals(mode));
        if (orderId <= 0) {
            showError("下单失败，请稍后重试");
            return;
        }
        Toast.makeText(this, "下单成功", Toast.LENGTH_SHORT).show();

        // 打开订单提醒时，通过 Started Service 检查待发货订单并发送通知
        if (SPUtil.isRemindOn(this)) {
            startService(new Intent(this, OrderReminderService.class));
        }

        Intent intent = new Intent(this, OrderDetailActivity.class);
        intent.putExtra("order_id", orderId);
        intent.putExtra("just_created", true);
        startActivity(intent);
        finish();
    }

    private void showError(String message) {
        tvError.setText(message);
        tvError.setVisibility(View.VISIBLE);
    }
}
