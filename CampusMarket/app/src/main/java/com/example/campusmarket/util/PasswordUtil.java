package com.example.campusmarket.util;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

/**
 * 密码工具：数据库不保存明文密码，只保存 SHA-256 摘要。
 * 摘要 = SHA-256(account + ":campus_salt:" + rawPassword)
 */
public final class PasswordUtil {

    private static final String SALT = ":campus_salt:";

    private PasswordUtil() {
    }

    public static String hash(String account, String rawPassword) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] bytes = md.digest((account + SALT + rawPassword).getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder();
            for (byte b : bytes) {
                sb.append(String.format("%02x", b));
            }
            return sb.toString();
        } catch (Exception e) {
            throw new RuntimeException("SHA-256 不可用", e);
        }
    }
}
