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
import com.example.campusmarket.data.model.CartItem;
import com.example.campusmarket.util.ImageUtil;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** 购物车适配器：数量加减和删除按钮都通过监听器交给 Activity 处理 */
public class CartAdapter extends RecyclerView.Adapter<CartAdapter.ViewHolder> {

    public interface Listener {
        void onPlus(CartItem item);

        void onMinus(CartItem item);

        void onDelete(CartItem item);
    }

    private final Context context;
    private final List<CartItem> items = new ArrayList<>();
    private final Listener listener;

    public CartAdapter(Context context, Listener listener) {
        this.context = context;
        this.listener = listener;
    }

    public void setData(List<CartItem> list) {
        items.clear();
        if (list != null) {
            items.addAll(list);
        }
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context).inflate(R.layout.item_cart, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        final CartItem item = items.get(position);
        holder.tvName.setText(item.product.name);
        holder.tvPrice.setText(String.format(Locale.CHINA, "¥%.2f", item.product.price));
        holder.tvQuantity.setText(String.valueOf(item.quantity));
        holder.tvSubtotal.setText("小计 ¥" + String.format(Locale.CHINA, "%.2f", item.getSubtotal()));

        Bitmap bitmap = ImageUtil.load(item.product.coverPath, 200);
        if (bitmap != null) {
            holder.ivCover.setImageBitmap(bitmap);
        } else {
            holder.ivCover.setImageResource(R.drawable.cover_1);
        }

        holder.btnPlus.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                listener.onPlus(item);
            }
        });
        holder.btnMinus.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                listener.onMinus(item);
            }
        });
        holder.btnDelete.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                listener.onDelete(item);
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
        TextView tvQuantity;
        TextView tvSubtotal;
        TextView btnMinus;
        TextView btnPlus;
        TextView btnDelete;

        ViewHolder(@NonNull View itemView) {
            super(itemView);
            ivCover = itemView.findViewById(R.id.iv_cover);
            tvName = itemView.findViewById(R.id.tv_name);
            tvPrice = itemView.findViewById(R.id.tv_price);
            tvQuantity = itemView.findViewById(R.id.tv_quantity);
            tvSubtotal = itemView.findViewById(R.id.tv_subtotal);
            btnMinus = itemView.findViewById(R.id.btn_minus);
            btnPlus = itemView.findViewById(R.id.btn_plus);
            btnDelete = itemView.findViewById(R.id.btn_delete);
        }
    }
}
