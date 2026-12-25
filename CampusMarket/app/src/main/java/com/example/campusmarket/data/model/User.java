package com.example.campusmarket.data.model;

/** 用户实体，对应数据库 user 表 */
public class User {
    public long id;
    public String account;
    public String passwordHash;
    public String nickname;
    public String phone;
    public long createdAt;
}
