package com.example.campusmarket.ui;

import android.app.Activity;
import android.os.Bundle;
import android.view.View;

import com.example.campusmarket.R;

/** 版权说明页：写明开发作者姓名、学号、课程与版本信息 */
public class AboutActivity extends Activity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_about);
        findViewById(R.id.tv_back).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                finish();
            }
        });
    }
}
