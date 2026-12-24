package com.tickmate.common.core.utils;

import com.tickmate.common.core.constant.IntConst;
import java.util.concurrent.ThreadLocalRandom;
import org.springframework.util.NumberUtils;

/**
 * 数值工具类
 *
 * @author hguanchao
 */
public final class NumUtil extends NumberUtils {
    private NumUtil() {
    }

    /**
     * 转换为int
     *
     * @param value 被转换的值
     * @return 结果
     */
    public static Integer toInt(Object value) {
        return toInt(value, IntConst.MINUS);
    }

    /**
     * 转换为int
     *
     * @param value 被转换的值
     * @param def   默认值
     * @return 结果
     */
    public static Integer toInt(Object value, Integer def) {
        if (ObjUtil.isEmpty(value)) {
            return def;
        }
        return NumberUtils.parseNumber(StrUtil.toStr(value), Integer.class);
    }

    /**
     * 转换为long
     *
     * @param value 被转换的值
     * @return 结果
     */
    public static Long toLong(Object value) {
        return toLong(value, 0L);
    }

    /**
     * 转换为long
     *
     * @param value 被转换的值
     * @param def   默认值
     * @return 结果
     */
    public static Long toLong(Object value, Long def) {
        if (ObjUtil.isEmpty(value)) {
            return def;
        }
        return NumberUtils.parseNumber(StrUtil.toStr(value), Long.class);
    }

    /**
     * 转换为float
     *
     * @param value 被转换的值
     * @return 结果
     */
    public static Float toFloat(Object value) {
        return toFloat(value, null);
    }

    /**
     * 转换为float
     *
     * @param value 被转换的值
     * @param def   默认值
     * @return 结果
     */
    public static Float toFloat(Object value, Float def) {
        if (ObjUtil.isEmpty(value)) {
            return def;
        }
        return NumberUtils.parseNumber(StrUtil.toStr(value), Float.class);
    }

    /**
     * 转换为float
     *
     * @param value 被转换的值
     * @return 结果
     */
    public static Double toDouble(Object value) {
        return toDouble(value, null);
    }

    /**
     * 转换为float
     *
     * @param value 被转换的值
     * @param def   默认值
     * @return 结果
     */
    public static Double toDouble(Object value, Double def) {
        if (ObjUtil.isEmpty(value)) {
            return def;
        }
        return NumberUtils.parseNumber(StrUtil.toStr(value), Double.class);
    }

    /**
     * 获得指定长度的随机数
     *
     * @param length 长度
     * @return Integer 随机数
     */
    public static Integer randomInt(int length) {
        // 注意：当前实现未使用 length，固定返回 0~999999 之间的随机整数
        return ThreadLocalRandom.current().nextInt(0, 1000000);
    }
}
