package com.example.campusmarket.data.model;

/** 购物车条目：cart 表的一行 + 关联查询出的商品信息 */
public class CartItem {
    public long cartId;
    public int quantity;
    public Product product;

    public double getSubtotal() {
        return product == null ? 0 : product.price * quantity;
    }
}
