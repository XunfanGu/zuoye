package com.clinic.util;

/**
 * 前端敏感信息脱敏：身份证、手机号在页面与列表中只展示掩码。
 */
public final class MaskUtil {

    private MaskUtil() {
    }

    public static String idCard(String value) {
        String text = value == null ? "" : value.trim();
        if (text.isEmpty()) {
            return "-";
        }
        if (text.length() <= 10) {
            return "****";
        }
        StringBuilder stars = new StringBuilder();
        for (int i = 0; i < text.length() - 10; i++) {
            stars.append('*');
        }
        return text.substring(0, 6) + stars + text.substring(text.length() - 4);
    }

    public static String phone(String value) {
        String text = value == null ? "" : value.trim();
        if (text.isEmpty()) {
            return "-";
        }
        if (text.length() < 7) {
            return "***";
        }
        return text.substring(0, 3) + "****" + text.substring(text.length() - 4);
    }

    public static String name(String value) {
        String text = value == null ? "" : value.trim();
        if (text.length() <= 1) {
            return text;
        }
        return text.charAt(0) + "*".repeat(text.length() - 1);
    }
}
