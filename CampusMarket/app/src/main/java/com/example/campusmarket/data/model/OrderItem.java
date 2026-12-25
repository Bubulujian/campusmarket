package com.example.campusmarket.data.model;

/** 订单明细（商品快照）：下单时把商品名、价格、封面复制一份，之后商品被修改或删除也不影响历史订单 */
public class OrderItem {
    public long id;
    public long orderId;
    public long productId;
    public String productName;
    public double price;
    public int quantity;
    public String coverPath;

    public double getSubtotal() {
        return price * quantity;
    }
}
