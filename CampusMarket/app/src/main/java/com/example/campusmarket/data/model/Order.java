package com.example.campusmarket.data.model;

import java.util.ArrayList;
import java.util.List;

/** 订单实体，对应数据库 orders 表，items 为其订单明细快照 */
public class Order {
    public long id;
    public String orderNo;
    public long userId;
    public String receiver;
    public String phone;
    public String address;
    public double totalAmount;
    public String status;
    public long createdAt;
    public final List<OrderItem> items = new ArrayList<>();

    public int getTotalQuantity() {
        int total = 0;
        for (OrderItem item : items) {
            total += item.quantity;
        }
        return total;
    }
}
