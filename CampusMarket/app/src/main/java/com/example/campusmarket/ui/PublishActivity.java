package com.example.campusmarket.ui;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.DialogInterface;
import android.content.Intent;
import android.graphics.Bitmap;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import com.example.campusmarket.R;
import com.example.campusmarket.data.dao.ProductDao;
import com.example.campusmarket.data.model.Product;
import com.example.campusmarket.util.ImageUtil;
import com.example.campusmarket.util.SPUtil;

/**
 * 发布 / 编辑商品页：
 * 1. 封面图：可从相册选择（ImageUtil 采样 + 压缩保存到 files/covers），也可用内置示例封面；
 * 2. 表单校验：名称、价格、描述、封面逐项检查，非法输入给出红字提示并拦截；
 * 3. 新增：product_id 不存在时 insert；编辑：传入 product_id 时 update；
 * 4. 保存成功后 setResult(RESULT_OK) 并 finish()。
 */
public class PublishActivity extends Activity {

    private static final int REQ_IMAGE = 200;

    private long productId = -1;
    private Product editing;
    private String coverPath = "";

    private EditText etName;
    private EditText etPrice;
    private Spinner spCategory;
    private Spinner spCondition;
    private EditText etDesc;
    private ImageView ivCover;
    private TextView tvCoverHint;
    private TextView tvError;
    private TextView tvTitle;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_publish);

        productId = getIntent().getLongExtra("product_id", -1);

        tvTitle = findViewById(R.id.tv_title);
        etName = findViewById(R.id.et_name);
        etPrice = findViewById(R.id.et_price);
        spCategory = findViewById(R.id.sp_category);
        spCondition = findViewById(R.id.sp_condition);
        etDesc = findViewById(R.id.et_desc);
        ivCover = findViewById(R.id.iv_cover);
        tvCoverHint = findViewById(R.id.tv_cover_hint);
        tvError = findViewById(R.id.tv_error);

        ArrayAdapter<String> categoryAdapter = new ArrayAdapter<>(this,
                R.layout.spinner_item, new String[]{"教材", "数码", "生活", "运动", "其他"});
        categoryAdapter.setDropDownViewResource(R.layout.spinner_dropdown_item);
        spCategory.setAdapter(categoryAdapter);

        ArrayAdapter<String> conditionAdapter = new ArrayAdapter<>(this,
                R.layout.spinner_item, new String[]{"全新", "九五新", "九成新", "八成新"});
        conditionAdapter.setDropDownViewResource(R.layout.spinner_dropdown_item);
        spCondition.setAdapter(conditionAdapter);

        findViewById(R.id.tv_back).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                finish();
            }
        });
        findViewById(R.id.btn_pick_gallery).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                pickFromGallery();
            }
        });
        findViewById(R.id.btn_sample_cover).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                chooseSampleCover();
            }
        });
        findViewById(R.id.btn_submit).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                submit();
            }
        });

        if (productId > 0) {
            editing = ProductDao.getById(this, productId);
            if (editing == null) {
                Toast.makeText(this, "商品不存在，无法编辑", Toast.LENGTH_SHORT).show();
                finish();
                return;
            }
            tvTitle.setText("编辑商品");
            etName.setText(editing.name);
            etPrice.setText(String.valueOf(editing.price));
            setSpinnerSelection(spCategory, editing.category);
            setSpinnerSelection(spCondition, editing.condition);
            etDesc.setText(editing.description);
            coverPath = editing.coverPath == null ? "" : editing.coverPath;
            showCover();
            ((TextView) findViewById(R.id.btn_submit)).setText("保存修改");
        } else {
            tvTitle.setText("发布商品");
        }
    }

    private void setSpinnerSelection(Spinner spinner, String value) {
        for (int i = 0; i < spinner.getCount(); i++) {
            if (value != null && value.equals(spinner.getItemAtPosition(i))) {
                spinner.setSelection(i);
                return;
            }
        }
    }

    private void pickFromGallery() {
        Intent intent = new Intent(Intent.ACTION_GET_CONTENT);
        intent.setType("image/*");
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        try {
            startActivityForResult(intent, REQ_IMAGE);
        } catch (Exception e) {
            Toast.makeText(this, "没有可用的图库应用", Toast.LENGTH_SHORT).show();
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == REQ_IMAGE && resultCode == RESULT_OK && data != null && data.getData() != null) {
            Uri uri = data.getData();
            String path = ImageUtil.saveCompressedImage(this, uri);
            if (path.isEmpty()) {
                Toast.makeText(this, "图片读取失败，请换一张试试", Toast.LENGTH_SHORT).show();
            } else {
                coverPath = path;
                showCover();
                Toast.makeText(this, "封面已压缩保存（长边不超过 800px）", Toast.LENGTH_SHORT).show();
            }
        }
    }

    private void chooseSampleCover() {
        final String[] names = {"教材（蓝色封面）", "数码（紫色封面）", "生活（橙色封面）", "运动（绿色封面）"};
        final int[] resIds = {R.drawable.cover_1, R.drawable.cover_4, R.drawable.cover_6, R.drawable.cover_8};
        new AlertDialog.Builder(this)
                .setTitle("选择示例封面")
                .setItems(names, new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        String path = ImageUtil.copyDrawableToFile(PublishActivity.this,
                                resIds[which], "sample_" + System.currentTimeMillis() + ".jpg");
                        if (path.isEmpty()) {
                            Toast.makeText(PublishActivity.this, "示例封面加载失败", Toast.LENGTH_SHORT).show();
                        } else {
                            coverPath = path;
                            showCover();
                        }
                    }
                })
                .show();
    }

    private void showCover() {
        if (coverPath != null && !coverPath.isEmpty()) {
            Bitmap bitmap = ImageUtil.load(coverPath, 900);
            if (bitmap != null) {
                ivCover.setImageBitmap(bitmap);
                ivCover.setVisibility(View.VISIBLE);
                tvCoverHint.setVisibility(View.GONE);
                return;
            }
        }
        ivCover.setImageDrawable(null);
        ivCover.setVisibility(View.GONE);
        tvCoverHint.setVisibility(View.VISIBLE);
    }

    private void submit() {
        String name = etName.getText().toString().trim();
        String priceText = etPrice.getText().toString().trim();
        String desc = etDesc.getText().toString().trim();

        if (name.length() < 2) {
            showError("请输入商品名称（至少 2 个字）");
            return;
        }
        if (name.length() > 30) {
            showError("商品名称不能超过 30 个字");
            return;
        }
        double price;
        try {
            price = Double.parseDouble(priceText);
        } catch (Exception e) {
            showError("请输入正确的价格，例如 28 或 19.9");
            return;
        }
        if (price <= 0 || price > 99999) {
            showError("价格需大于 0 且不超过 99999 元");
            return;
        }
        if (desc.isEmpty()) {
            showError("请填写商品描述，方便买家了解商品");
            return;
        }
        if (desc.length() > 200) {
            showError("商品描述不能超过 200 字（当前 " + desc.length() + " 字）");
            return;
        }
        if (coverPath == null || coverPath.isEmpty()) {
            showError("请选择一张商品封面图片");
            return;
        }

        String category = spCategory.getSelectedItem().toString();
        String condition = spCondition.getSelectedItem().toString();

        if (productId > 0) {
            ProductDao.update(this, productId, name, price, category, condition, desc, coverPath);
            Toast.makeText(this, "修改已保存", Toast.LENGTH_SHORT).show();
        } else {
            productId = ProductDao.insert(this, name, price, category, condition, desc, coverPath,
                    SPUtil.getUserId(this));
            if (productId <= 0) {
                showError("发布失败，请稍后重试");
                return;
            }
            Toast.makeText(this, "发布成功", Toast.LENGTH_SHORT).show();
        }
        Intent result = new Intent();
        result.putExtra("product_id", productId);
        setResult(RESULT_OK, result);
        finish();
    }

    private void showError(String message) {
        tvError.setText(message);
        tvError.setVisibility(View.VISIBLE);
    }
}
