package com.tickmate.common.core.utils;

import com.tickmate.common.core.constant.StrConst;
import java.util.List;
import java.util.regex.Pattern;
import org.slf4j.helpers.FormattingTuple;
import org.slf4j.helpers.MessageFormatter;
import org.springframework.util.PropertyPlaceholderHelper;
import org.springframework.util.StringUtils;

import java.util.Arrays;
import java.util.Collection;
import java.util.Map;

/**
 * 字符串工具类
 *
 * @author hguanchao
 */
public final class StrUtil extends StringUtils {
    private StrUtil() {
    }

    /**
     * 判断字符串是否为空
     *
     * @param str 字符串
     * @return 是否为空
     */
    public static boolean isBlank(CharSequence str) {
        return !hasText(str);
    }

    /**
     * 判断字符串是否不为空
     *
     * @param str 字符串
     * @return 是否不为空
     */
    public static boolean isNotBlank(CharSequence str) {
        return hasText(str);
    }


    /**
     * 将对象转为String
     *
     * @param obj 对象
     * @return 字符串
     */
    public static String toStr(Object obj) {
        return toStr(obj, StrConst.EMPTY);
    }

    /**
     * 将对象转为String
     *
     * @param obj 对象
     * @param def 字符集
     * @return 字符串
     */
    public static String toStr(Object obj, String def) {
        return obj == null ? def : String.valueOf(obj);
    }

    /**
     * 数组拼接转为字符串
     *
     * @param array 数组
     * @return 拼接后的字符串
     */
    public static String join(Object[] array) {
        return join(array, StrConst.COMMA);
    }

    /**
     * 数组拼接转为字符串
     *
     * @param array     数组
     * @param delimiter 分隔符
     * @return 拼接后的字符串
     */
    public static String join(Object[] array, String delimiter) {
        if (CollUtil.isEmpty(array)) {
            return StrConst.EMPTY;
        }
        return join(Arrays.asList(array), delimiter);
    }

    /**
     * 集合拼接转为字符串
     *
     * @param collection 集合
     * @return 拼接后的字符串
     */
    public static String join(Collection<?> collection) {
        return join(collection, StrConst.COMMA);
    }

    /**
     * 集合拼接转为字符串
     *
     * @param collection 集合
     * @param delimiter  分隔符
     * @return 拼接后的字符串
     */
    public static String join(Collection<?> collection, String delimiter) {
        if (CollUtil.isEmpty(collection)) {
            return StrConst.EMPTY;
        }
        return collectionToDelimitedString(collection, delimiter);
    }

    /**
     * 按分隔符拆分字符串，可配置是否忽略空白项、是否去除片段首尾空白。
     *
     * <p>分隔符按字面量匹配（内部 quote），避免 {@code .}、{@code |} 等被当作正则；
     * 空白入参返回空列表。
     *
     * @param str         待拆分字符串
     * @param delimiter   分隔符（字面量）
     * @return 拆分后的片段列表
     */
    public static List<String> split(CharSequence str, String delimiter) {
        if (isBlank(str)) {
            return List.of();
        }
        String[] parts = str.toString().split(Pattern.quote(delimiter), -1);
        return Arrays.stream(parts).toList();
    }

    /**
     * 判断是否包含
     *
     * @param str1 字符串1
     * @param str2 字符串2
     * @return 是否包含
     */
    public static boolean contains(String str1, String str2) {
        if (isBlank(str1) || isBlank(str2)) {
            return false;
        }
        return str1.contains(str2);
    }

    /**
     * 不考虑大小写判断是否包含
     *
     * @param str1 字符串1
     * @param str2 字符串2
     * @return 是否包含
     */
    public static boolean containsIgnoreCase(String str1, String str2) {
        if (isBlank(str1) || isBlank(str2)) {
            return false;
        }
        return str1.toLowerCase().contains(str2.toLowerCase());
    }

    /**
     * 格式化字符串
     *
     * @param str    字符串模板
     * @param params 参数列表
     * @return 格式化后的字符串
     */
    public static String format(String str, Object... params) {
        FormattingTuple formattingTuple = MessageFormatter.arrayFormat(str, params);
        return formattingTuple.getMessage();
    }

    /**
     * 格式化字符串
     *
     * @param str    字符串模板
     * @param params 参数列表
     * @return 格式化后的字符串
     */
    public static String format(String str, Map<String, String> params) {
        if (StrUtil.isBlank(str) || CollUtil.isEmpty(params)) {
            return str;
        }
        return format(str, StrConst.LEFT_BRACE, StrConst.RIGHT_BRACE, params);
    }

    /**
     * 格式化字符串
     *
     * @param str    字符串模板
     * @param prefix 占位符前缀
     * @param suffix 占位符后缀
     * @param params 参数列表
     * @return 格式化后的字符串
     */
    public static String format(String str, String prefix, String suffix, Map<String, String> params) {
        PropertyPlaceholderHelper helper = new PropertyPlaceholderHelper(prefix, suffix);
        return helper.replacePlaceholders(str, params::get);
    }

    /**
     * 是否以指定字符串开头，忽略大小写
     *
     * @param str    被监测字符串
     * @param prefix 开头字符串
     * @return 是否以指定字符串开头
     */
    public static boolean startWithIgnoreCase(CharSequence str, CharSequence prefix) {
        if (isBlank(str) || isBlank(prefix) || prefix.length() > str.length()) {
            return false;
        }
        return str.toString().regionMatches(true, 0, prefix.toString(), 0, prefix.length());
    }
}
