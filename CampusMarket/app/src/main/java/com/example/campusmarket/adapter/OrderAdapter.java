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
import com.example.campusmarket.data.model.Order;
import com.example.campusmarket.data.model.OrderItem;
import com.example.campusmarket.util.ImageUtil;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/** 我的订单列表适配器 */
public class OrderAdapter extends RecyclerView.Adapter<OrderAdapter.ViewHolder> {

    public interface OnItemClickListener {
        void onItemClick(Order order);
    }

    private final Context context;
    private final List<Order> items = new ArrayList<>();
    private final OnItemClickListener listener;
    private final SimpleDateFormat format = new SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.CHINA);

    public OrderAdapter(Context context, OnItemClickListener listener) {
        this.context = context;
        this.listener = listener;
    }

    public void setData(List<Order> list) {
        items.clear();
        if (list != null) {
            items.addAll(list);
        }
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context).inflate(R.layout.item_order, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        final Order order = items.get(position);
        holder.tvOrderNo.setText("订单号：" + order.orderNo);
        holder.tvTime.setText(format.format(new Date(order.createdAt)));
        holder.tvTotal.setText(String.format(Locale.CHINA, "合计 ¥%.2f", order.totalAmount));
        holder.tvSummary.setText("共 " + order.getTotalQuantity() + " 件商品");

        if ("待发货".equals(order.status)) {
            holder.tvStatus.setText("待发货");
            holder.tvStatus.setTextColor(context.getColor(R.color.orange_text));
            holder.tvStatus.setBackgroundResource(R.drawable.bg_tag_orange);
        } else if ("已完成".equals(order.status)) {
            holder.tvStatus.setText("已完成");
            holder.tvStatus.setTextColor(context.getColor(R.color.green));
            holder.tvStatus.setBackgroundResource(R.drawable.bg_tag_green);
        } else {
            holder.tvStatus.setText(order.status);
            holder.tvStatus.setTextColor(context.getColor(R.color.text_secondary));
            holder.tvStatus.setBackgroundResource(R.drawable.bg_tag_gray);
        }

        if (!order.items.isEmpty()) {
            OrderItem first = order.items.get(0);
            holder.tvFirstName.setText(order.items.size() > 1 ? first.productName + " 等" : first.productName);
            Bitmap bitmap = ImageUtil.load(first.coverPath, 180);
            if (bitmap != null) {
                holder.ivCover.setImageBitmap(bitmap);
            } else {
                holder.ivCover.setImageResource(R.drawable.cover_1);
            }
        } else {
            holder.tvFirstName.setText("订单商品");
            holder.ivCover.setImageResource(R.drawable.cover_1);
        }

        holder.itemView.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (listener != null) {
                    listener.onItemClick(order);
                }
            }
        });
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        TextView tvOrderNo;
        TextView tvStatus;
        ImageView ivCover;
        TextView tvFirstName;
        TextView tvSummary;
        TextView tvTime;
        TextView tvTotal;

        ViewHolder(@NonNull View itemView) {
            super(itemView);
            tvOrderNo = itemView.findViewById(R.id.tv_order_no);
            tvStatus = itemView.findViewById(R.id.tv_status);
            ivCover = itemView.findViewById(R.id.iv_cover);
            tvFirstName = itemView.findViewById(R.id.tv_first_name);
            tvSummary = itemView.findViewById(R.id.tv_summary);
            tvTime = itemView.findViewById(R.id.tv_time);
            tvTotal = itemView.findViewById(R.id.tv_total);
        }
    }
}
