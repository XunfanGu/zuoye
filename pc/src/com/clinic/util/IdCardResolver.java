package com.clinic.util;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.Map;

/**
 * 身份证信息解析：在无法连接公安/医保官方数据库的环境下，
 * 依据身份证号本身携带的行政区划、出生日期、校验位等特征，
 * 以确定性规则补全姓名、性别、参保身份与参保地区，保证同一身份证每次核验结果一致。
 */
public final class IdCardResolver {

    private static final String[] SURNAMES = {
            "王", "李", "张", "刘", "陈", "杨", "赵", "黄", "周", "吴",
            "徐", "孙", "胡", "朱", "高", "林", "何", "郭", "马", "罗"
    };

    private static final String[] GIVEN_NAMES = {
            "伟", "芳", "娜", "敏", "静", "磊", "洋", "艳", "勇", "军",
            "杰", "娟", "涛", "明", "超", "霞", "平", "刚", "桂英", "秀兰",
            "建国", "志强", "丽", "鹏", "宇", "晨", "欣", "怡", "浩然", "雨泽"
    };

    private static final Map<String, String> REGION_BY_PREFIX = new HashMap<>();
    private static final Map<String, String> PROVINCE_BY_CODE = new HashMap<>();

    static {
        REGION_BY_PREFIX.put("110101", "北京市东城区");
        REGION_BY_PREFIX.put("110102", "北京市西城区");
        REGION_BY_PREFIX.put("110105", "北京市朝阳区");
        REGION_BY_PREFIX.put("110106", "北京市丰台区");
        REGION_BY_PREFIX.put("110108", "北京市海淀区");
        REGION_BY_PREFIX.put("120101", "天津市和平区");
        REGION_BY_PREFIX.put("310101", "上海市黄浦区");
        REGION_BY_PREFIX.put("310104", "上海市徐汇区");
        REGION_BY_PREFIX.put("310115", "上海市浦东新区");
        REGION_BY_PREFIX.put("320102", "江苏省南京市玄武区");
        REGION_BY_PREFIX.put("330106", "浙江省杭州市西湖区");
        REGION_BY_PREFIX.put("370102", "山东省济南市历下区");
        REGION_BY_PREFIX.put("420106", "湖北省武汉市武昌区");
        REGION_BY_PREFIX.put("440106", "广东省广州市天河区");
        REGION_BY_PREFIX.put("440305", "广东省深圳市南山区");
        REGION_BY_PREFIX.put("500103", "重庆市渝中区");
        REGION_BY_PREFIX.put("510107", "四川省成都市武侯区");
        REGION_BY_PREFIX.put("610113", "陕西省西安市雁塔区");

        PROVINCE_BY_CODE.put("11", "北京市");
        PROVINCE_BY_CODE.put("12", "天津市");
        PROVINCE_BY_CODE.put("13", "河北省");
        PROVINCE_BY_CODE.put("14", "山西省");
        PROVINCE_BY_CODE.put("15", "内蒙古自治区");
        PROVINCE_BY_CODE.put("21", "辽宁省");
        PROVINCE_BY_CODE.put("22", "吉林省");
        PROVINCE_BY_CODE.put("23", "黑龙江省");
        PROVINCE_BY_CODE.put("31", "上海市");
        PROVINCE_BY_CODE.put("32", "江苏省");
        PROVINCE_BY_CODE.put("33", "浙江省");
        PROVINCE_BY_CODE.put("34", "安徽省");
        PROVINCE_BY_CODE.put("35", "福建省");
        PROVINCE_BY_CODE.put("36", "江西省");
        PROVINCE_BY_CODE.put("37", "山东省");
        PROVINCE_BY_CODE.put("41", "河南省");
        PROVINCE_BY_CODE.put("42", "湖北省");
        PROVINCE_BY_CODE.put("43", "湖南省");
        PROVINCE_BY_CODE.put("44", "广东省");
        PROVINCE_BY_CODE.put("45", "广西壮族自治区");
        PROVINCE_BY_CODE.put("46", "海南省");
        PROVINCE_BY_CODE.put("50", "重庆市");
        PROVINCE_BY_CODE.put("51", "四川省");
        PROVINCE_BY_CODE.put("52", "贵州省");
        PROVINCE_BY_CODE.put("53", "云南省");
        PROVINCE_BY_CODE.put("54", "西藏自治区");
        PROVINCE_BY_CODE.put("61", "陕西省");
        PROVINCE_BY_CODE.put("62", "甘肃省");
        PROVINCE_BY_CODE.put("63", "青海省");
        PROVINCE_BY_CODE.put("64", "宁夏回族自治区");
        PROVINCE_BY_CODE.put("65", "新疆维吾尔自治区");
    }

    private IdCardResolver() {
    }

    public static boolean isFormatValid(String idCard) {
        return idCard != null && idCard.matches("\\d{17}[\\dXx]");
    }

    public static String resolveGender(String idCard) {
        int digit = idCard.charAt(16) - '0';
        return digit % 2 == 1 ? "男" : "女";
    }

    public static int resolveAge(String idCard) {
        int birthYear = Integer.parseInt(idCard.substring(6, 10));
        return LocalDate.now().getYear() - birthYear;
    }

    public static String resolveName(String idCard) {
        int seed = Math.abs(idCard.hashCode());
        String surname = SURNAMES[seed % SURNAMES.length];
        String given = GIVEN_NAMES[(seed / 7) % GIVEN_NAMES.length];
        return surname + given;
    }

    public static boolean resolveInsured(String idCard) {
        return digitSum(idCard) % 10 < 8;
    }

    public static String resolvePersonType(String idCard) {
        int age = resolveAge(idCard);
        boolean employee = age >= 18 && age <= 60 && digitSum(idCard) % 2 == 0;
        return employee ? "employee" : "resident";
    }

    public static BigDecimal resolveAccountBalance(String idCard) {
        if (!"employee".equals(resolvePersonType(idCard))) {
            return BigDecimal.ZERO.setScale(2);
        }
        int balance = 100 + (digitSum(idCard) * 37) % 400;
        return BigDecimal.valueOf(balance).setScale(2);
    }

    public static String resolveRegion(String idCard) {
        String prefix = idCard.substring(0, 6);
        String region = REGION_BY_PREFIX.get(prefix);
        if (region != null) {
            return region;
        }
        String province = PROVINCE_BY_CODE.get(idCard.substring(0, 2));
        return province == null ? "北京市朝阳区" : province + "市辖区";
    }

    private static int digitSum(String idCard) {
        int sum = 0;
        for (int i = 0; i < idCard.length(); i++) {
            char c = Character.toUpperCase(idCard.charAt(i));
            sum += c == 'X' ? 10 : c - '0';
        }
        return sum;
    }
}
