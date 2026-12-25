package com.example.campusmarket.ui;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.DialogInterface;
import android.content.Intent;
import android.graphics.Bitmap;
import android.os.Bundle;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import com.example.campusmarket.R;
import com.example.campusmarket.data.dao.CartDao;
import com.example.campusmarket.data.dao.ProductDao;
import com.example.campusmarket.data.dao.UserDao;
import com.example.campusmarket.data.model.Product;
import com.example.campusmarket.data.model.User;
import com.example.campusmarket.util.ImageUtil;
import com.example.campusmarket.util.SPUtil;

/**
 * 商品详情页：
 * 1. 接收列表页传来的 product_id，通过 Provider 查询单条商品；
 * 2. 展示封面、价格、分类、成色、卖家信息；
 * 3. 非卖家：加入购物车 / 立即购买（Intent 传 product_id、mode 到结算页）；
 * 4. 卖家本人：编辑（把 product_id 传给发布页）/ 删除（AlertDialog 二次确认）。
 */
public class ProductDetailActivity extends Activity {

    private long productId;
    private Product product;

    private ImageView ivCover;
    private TextView tvPrice;
    private TextView tvName;
    private TextView tvCategory;
    private TextView tvCondition;
    private TextView tvStatus;
    private TextView tvDesc;
    private TextView tvSellerName;
    private TextView tvSellerPhone;
    private TextView btnEdit;
    private TextView btnDelete;
    private TextView btnAddCart;
    private TextView btnBuy;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_product_detail);

        productId = getIntent().getLongExtra("product_id", -1);
        ivCover = findViewById(R.id.iv_cover);
        tvPrice = findViewById(R.id.tv_price);
        tvName = findViewById(R.id.tv_name);
        tvCategory = findViewById(R.id.tv_category);
        tvCondition = findViewById(R.id.tv_condition);
        tvStatus = findViewById(R.id.tv_status);
        tvDesc = findViewById(R.id.tv_desc);
        tvSellerName = findViewById(R.id.tv_seller_name);
        tvSellerPhone = findViewById(R.id.tv_seller_phone);
        btnEdit = findViewById(R.id.btn_edit);
        btnDelete = findViewById(R.id.btn_delete);
        btnAddCart = findViewById(R.id.btn_add_cart);
        btnBuy = findViewById(R.id.btn_buy);

        findViewById(R.id.tv_back).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                finish();
            }
        });
        btnAddCart.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                addToCart();
            }
        });
        btnBuy.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                buyNow();
            }
        });
        btnEdit.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Intent intent = new Intent(ProductDetailActivity.this, PublishActivity.class);
                intent.putExtra("product_id", productId);
                startActivity(intent);
            }
        });
        btnDelete.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                confirmDelete();
            }
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadProduct();
    }

    private void loadProduct() {
        if (productId <= 0) {
            finish();
            return;
        }
        Product p = ProductDao.getById(this, productId);
        if (p == null) {
            Toast.makeText(this, "商品不存在或已被删除", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }
        product = p;
        tvName.setText(p.name);
        tvPrice.setText(String.format(java.util.Locale.CHINA, "¥%.2f", p.price));
        tvCategory.setText(p.category);
        tvCondition.setText(p.condition);
        tvDesc.setText(p.description);
        tvSellerName.setText("卖家：" + p.sellerName);

        User seller = UserDao.getById(this, p.sellerId);
        tvSellerPhone.setText(seller != null && seller.phone != null ? seller.phone : "");

        if (p.isOnSale()) {
            tvStatus.setText("在售");
            tvStatus.setTextColor(getColor(R.color.green));
            tvStatus.setBackgroundResource(R.drawable.bg_tag_green);
        } else {
            tvStatus.setText(p.status);
            tvStatus.setTextColor(getColor(R.color.text_secondary));
            tvStatus.setBackgroundResource(R.drawable.bg_tag_gray);
        }

        Bitmap bitmap = ImageUtil.load(p.coverPath, 900);
        if (bitmap != null) {
            ivCover.setImageBitmap(bitmap);
        } else {
            ivCover.setImageResource(R.drawable.cover_1);
        }

        boolean mine = p.sellerId == SPUtil.getUserId(this);
        if (mine) {
            btnEdit.setVisibility(View.VISIBLE);
            btnDelete.setVisibility(View.VISIBLE);
            btnAddCart.setVisibility(View.GONE);
            btnBuy.setVisibility(View.GONE);
        } else {
            btnEdit.setVisibility(View.GONE);
            btnDelete.setVisibility(View.GONE);
            btnAddCart.setVisibility(View.VISIBLE);
            btnBuy.setVisibility(View.VISIBLE);
            btnAddCart.setEnabled(p.isOnSale());
            btnBuy.setEnabled(p.isOnSale());
            btnAddCart.setText(p.isOnSale() ? "加入购物车" : "已售出");
            btnBuy.setText(p.isOnSale() ? "立即购买" : "已售出");
            btnBuy.setAlpha(p.isOnSale() ? 1f : 0.6f);
        }
    }

    private void addToCart() {
        if (product == null || !product.isOnSale()) {
            return;
        }
        CartDao.addToCart(this, SPUtil.getUserId(this), productId, 1);
        btnAddCart.setText("已加入购物车 ✓");
        Toast.makeText(this, "已加入购物车", Toast.LENGTH_SHORT).show();
    }

    private void buyNow() {
        if (product == null || !product.isOnSale()) {
            return;
        }
        Intent intent = new Intent(this, CheckoutActivity.class);
        intent.putExtra("mode", "buy_now");
        intent.putExtra("product_id", productId);
        intent.putExtra("quantity", 1);
        startActivity(intent);
    }

    private void confirmDelete() {
        new AlertDialog.Builder(this)
                .setTitle("删除商品")
                .setMessage("确定要删除「" + product.name + "」吗？删除后将从列表和购物车中移除，且无法恢复。")
                .setNegativeButton("取消", new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        dialog.dismiss();
                    }
                })
                .setPositiveButton("删除", new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        ProductDao.delete(ProductDetailActivity.this, productId);
                        Toast.makeText(ProductDetailActivity.this, "商品已删除", Toast.LENGTH_SHORT).show();
                        finish();
                    }
                })
                .show();
    }
}
