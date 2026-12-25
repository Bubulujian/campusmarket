package com.example.campusmarket.adapter;

import android.content.Context;
import android.graphics.Bitmap;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.campusmarket.R;
import com.example.campusmarket.data.model.Product;
import com.example.campusmarket.util.ImageUtil;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** 我的发布列表适配器：每条商品带“编辑”“删除”按钮 */
public class MyProductAdapter extends RecyclerView.Adapter<MyProductAdapter.ViewHolder> {

    public interface Listener {
        void onEdit(Product product);

        void onDelete(Product product);
    }

    private final Context context;
    private final List<Product> items = new ArrayList<>();
    private final Listener listener;

    public MyProductAdapter(Context context, Listener listener) {
        this.context = context;
        this.listener = listener;
    }

    public void setData(List<Product> list) {
        items.clear();
        if (list != null) {
            items.addAll(list);
        }
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context).inflate(R.layout.item_my_product, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        final Product product = items.get(position);
        holder.tvName.setText(product.name);
        holder.tvPrice.setText(String.format(Locale.CHINA, "¥%.2f", product.price));
        if (product.isOnSale()) {
            holder.tvStatus.setText("在售");
            holder.tvStatus.setTextColor(context.getColor(R.color.green));
            holder.tvStatus.setBackgroundResource(R.drawable.bg_tag_green);
        } else {
            holder.tvStatus.setText(product.status);
            holder.tvStatus.setTextColor(context.getColor(R.color.text_secondary));
            holder.tvStatus.setBackgroundResource(R.drawable.bg_tag_gray);
        }
        Bitmap bitmap = ImageUtil.load(product.coverPath, 200);
        if (bitmap != null) {
            holder.ivCover.setImageBitmap(bitmap);
        } else {
            holder.ivCover.setImageResource(R.drawable.cover_1);
        }
        holder.btnEdit.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                listener.onEdit(product);
            }
        });
        holder.btnDelete.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                listener.onDelete(product);
            }
        });
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        ImageView ivCover;
        TextView tvName;
        TextView tvPrice;
        TextView tvStatus;
        TextView btnEdit;
        TextView btnDelete;

        ViewHolder(@NonNull View itemView) {
            super(itemView);
            ivCover = itemView.findViewById(R.id.iv_cover);
            tvName = itemView.findViewById(R.id.tv_name);
            tvPrice = itemView.findViewById(R.id.tv_price);
            tvStatus = itemView.findViewById(R.id.tv_status);
            btnEdit = itemView.findViewById(R.id.btn_edit);
            btnDelete = itemView.findViewById(R.id.btn_delete);
        }
    }
}
