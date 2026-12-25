package com.example.campusmarket.util;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;

/**
 * 图片工具：负责商品封面图的保存、压缩与采样加载。
 * 压缩后的图片存放在应用私有目录 files/covers 下，数据库中只保存绝对路径。
 */
public final class ImageUtil {

    private static final int MAX_SIDE = 800;
    private static final int JPEG_QUALITY = 80;

    private ImageUtil() {
    }

    public static File coverDir(Context context) {
        File dir = new File(context.getFilesDir(), "covers");
        if (!dir.exists()) {
            dir.mkdirs();
        }
        return dir;
    }

    /** 把 res/drawable-nodpi 下的内置封面复制成文件，让初始数据也走“文件路径”加载 */
    public static String copyDrawableToFile(Context context, int resId, String fileName) {
        try {
            Bitmap bitmap = BitmapFactory.decodeResource(context.getResources(), resId);
            if (bitmap == null) {
                return "";
            }
            File out = new File(coverDir(context), fileName);
            FileOutputStream fos = new FileOutputStream(out);
            bitmap.compress(Bitmap.CompressFormat.JPEG, 86, fos);
            fos.close();
            bitmap.recycle();
            return out.getAbsolutePath();
        } catch (Exception e) {
            return "";
        }
    }

    /**
     * 从相册选择的 Uri 读取图片：
     * 先用 inJustDecodeBounds 取宽高 → 按需 inSampleSize 采样 → 长边缩到 800px 以内
     * → JPEG 质量 80 压缩保存到 files/covers/img_时间戳.jpg。
     */
    public static String saveCompressedImage(Context context, Uri uri) {
        try {
            BitmapFactory.Options bounds = new BitmapFactory.Options();
            bounds.inJustDecodeBounds = true;
            InputStream in = context.getContentResolver().openInputStream(uri);
            if (in == null) {
                return "";
            }
            BitmapFactory.decodeStream(in, null, bounds);
            in.close();

            int sample = 1;
            int maxSide = Math.max(bounds.outWidth, bounds.outHeight);
            while (maxSide / sample > 1600) {
                sample *= 2;
            }

            BitmapFactory.Options opts = new BitmapFactory.Options();
            opts.inSampleSize = sample;
            in = context.getContentResolver().openInputStream(uri);
            Bitmap bitmap = BitmapFactory.decodeStream(in, null, opts);
            if (in != null) {
                in.close();
            }
            if (bitmap == null) {
                return "";
            }

            int w = bitmap.getWidth();
            int h = bitmap.getHeight();
            float scale = Math.min(1f, MAX_SIDE / (float) Math.max(w, h));
            if (scale < 1f) {
                Bitmap scaled = Bitmap.createScaledBitmap(bitmap,
                        Math.round(w * scale), Math.round(h * scale), true);
                if (scaled != bitmap) {
                    bitmap.recycle();
                }
                bitmap = scaled;
            }

            File out = new File(coverDir(context), "img_" + System.currentTimeMillis() + ".jpg");
            FileOutputStream fos = new FileOutputStream(out);
            bitmap.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, fos);
            fos.close();
            bitmap.recycle();
            return out.getAbsolutePath();
        } catch (Exception e) {
            return "";
        }
    }

    /** 按目标边长采样解码，避免列表里一次性加载原图导致卡顿或内存溢出 */
    public static Bitmap load(String path, int reqSide) {
        if (path == null || path.isEmpty()) {
            return null;
        }
        File file = new File(path);
        if (!file.exists()) {
            return null;
        }
        BitmapFactory.Options bounds = new BitmapFactory.Options();
        bounds.inJustDecodeBounds = true;
        BitmapFactory.decodeFile(path, bounds);

        int sample = 1;
        int maxSide = Math.max(bounds.outWidth, bounds.outHeight);
        while (reqSide > 0 && maxSide / sample > reqSide) {
            sample *= 2;
        }
        BitmapFactory.Options opts = new BitmapFactory.Options();
        opts.inSampleSize = sample;
        return BitmapFactory.decodeFile(path, opts);
    }
}
