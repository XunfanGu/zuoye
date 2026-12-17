package com.clinic.util;

import net.sourceforge.pinyin4j.PinyinHelper;
import net.sourceforge.pinyin4j.format.HanyuPinyinCaseType;
import net.sourceforge.pinyin4j.format.HanyuPinyinOutputFormat;
import net.sourceforge.pinyin4j.format.HanyuPinyinToneType;
import net.sourceforge.pinyin4j.format.HanyuPinyinVCharType;

import java.security.SecureRandom;

/**
 * 后台账号生成规则：
 * 医生账号 = 姓名拼音首字母 + 123456；收费员账号 = window + 三位随机数字；默认密码均为 123456。
 */
public final class AccountUtil {

    public static final String DEFAULT_PASSWORD = "123456";

    private static final SecureRandom RANDOM = new SecureRandom();
    private static final HanyuPinyinOutputFormat PINYIN_FORMAT = new HanyuPinyinOutputFormat();

    static {
        PINYIN_FORMAT.setCaseType(HanyuPinyinCaseType.LOWERCASE);
        PINYIN_FORMAT.setToneType(HanyuPinyinToneType.WITHOUT_TONE);
        PINYIN_FORMAT.setVCharType(HanyuPinyinVCharType.WITH_U_UNICODE);
    }

    private AccountUtil() {
    }

    /**
     * 医生账号：姓名各字拼音首字母 + 123456，如 顾浔帆 -> gxf123456
     */
    public static String doctorUsername(String name) {
        StringBuilder initials = new StringBuilder();
        if (name != null) {
            for (char c : name.toCharArray()) {
                if (c < 128 && Character.isLetterOrDigit(c)) {
                    initials.append(Character.toLowerCase(c));
                    continue;
                }
                try {
                    String[] pinyin = PinyinHelper.toHanyuPinyinStringArray(c, PINYIN_FORMAT);
                    if (pinyin != null && pinyin.length > 0 && !pinyin[0].isEmpty()) {
                        initials.append(pinyin[0].charAt(0));
                    }
                } catch (Exception ignored) {
                    // 非汉字或无法转换的字符跳过
                }
            }
        }
        if (initials.length() == 0) {
            initials.append("doctor");
        }
        return initials + DEFAULT_PASSWORD;
    }

    /**
     * 收费员账号：window + 三位随机数字
     */
    public static String cashierUsername() {
        return "window" + String.format("%03d", RANDOM.nextInt(1000));
    }
}
