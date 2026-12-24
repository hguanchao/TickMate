package com.tickmate.common.core.utils;

import com.tickmate.common.core.constant.IntConst;
import com.tickmate.common.core.constant.StrConst;
import com.tickmate.common.core.utils.NumUtil;
import com.tickmate.common.core.utils.StrUtil;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.util.CollectionUtils;
import org.springframework.util.ObjectUtils;
import org.springframework.util.StringUtils;

/**
 * Collection工具类
 *
 * @author hguanchao
 */
public final class CollUtil extends CollectionUtils {

    private CollUtil() {
    }


    /**
     * 数组是否为空
     *
     * @param <T>   数组元素类型
     * @param array 数组
     * @return 是否为空
     */
    public static <T> boolean isEmpty(T[] array) {
        return ObjectUtils.isEmpty(array);
    }

    /**
     * 数组是否不为空
     *
     * @param <T>   数组元素类型
     * @param array 数组
     * @return 是否不为空
     */
    public static <T> boolean isNotEmpty(T[] array) {
        return !isEmpty(array);
    }

    /**
     * 集合是否不为空
     *
     * @param collection 集合类型
     * @return 是否不为空
     */
    public static <T> boolean isNotEmpty(Collection<T> collection) {
        return !isEmpty(collection);
    }

    /**
     * Map集合是否不为空
     *
     * @param map Map集合类型
     * @return 是否不为空
     */
    public static <K, V> boolean isNotEmpty(Map<K, V> map) {
        return !isEmpty(map);
    }

    /**
     * 数组中是否包含元素
     *
     * @param array   数组
     * @param element 被检查的元素
     * @return 是否包含
     */
    public static <T> boolean contains(T[] array, Object element) {
        if (isEmpty(array)) {
            return false;
        }
        return CollectionUtils.containsInstance(Arrays.asList(array), element);
    }

    /**
     * 数组中是否包含元素
     *
     * @param collection 集合
     * @param element    被检查的元素
     * @return 是否包含
     */
    public static <T> boolean contains(Collection<T> collection, Object element) {
        return CollectionUtils.containsInstance(collection, element);
    }

    /**
     * 转为可变List
     *
     * @param elements 元素
     * @param <T>      元素类型
     * @return List
     */
    @SafeVarargs
    public static <T> List<T> asList(T... elements) {
        if (isEmpty(elements)) {
            return Collections.emptyList();
        }
        return new ArrayList<>(Arrays.asList(elements));
    }

    /**
     * 转为Set集合
     *
     * @param <T>      集合元素类型
     * @param elements 元素
     * @return List
     */
    @SafeVarargs
    public static <T> Set<T> asSet(T... elements) {
        return new HashSet<>(asList(elements));
    }

    /**
     * 转为Map，参数按 key, value 顺序成对传入
     *
     * @param kvs key value 数组
     * @param <K> key类型
     * @param <V> value类型
     * @return Map
     */
    public static <K, V> Map<K, V> asMap(Object... kvs) {
        int kvLength = kvs.length;
        // 参数必须成对出现，否则无法组成键值，直接返回空 Map
        if (kvLength % IntConst.TWO != IntConst.ZERO) {
            return Collections.emptyMap();
        }
        Map<K, V> keyValueMap = new HashMap<>(kvLength);
        for (int i = 0; i < kvLength; i += IntConst.TWO) {
            keyValueMap.put((K) kvs[i], (V) kvs[i + IntConst.ONE]);
        }
        return keyValueMap;
    }

    /**
     * String转换为Integer数组
     *
     * @param str 被转换的值
     * @return Integer[]
     */
    public static Integer[] toIntArray(String str) {
        return toIntArray(str, StrConst.COMMA);
    }

    /**
     * String转换为Integer数组
     *
     * @param str       被转换的值
     * @param delimiter 分隔符
     * @return Integer[]
     */
    public static Integer[] toIntArray(String str, String delimiter) {
        if (StrUtil.isBlank(str)) {
            return new Integer[IntConst.ZERO];
        } else {
            String[] arr = str.split(delimiter);
            Integer[] ints = new Integer[arr.length];
            for (int i = IntConst.ZERO; i < arr.length; ++i) {
                int v = NumUtil.toInt(arr[i], IntConst.ZERO);
                ints[i] = v;
            }
            return ints;
        }
    }

    /**
     * String转换为Integer集合
     *
     * @param str 被转换的值
     * @return List<Integer>
     */
    public static List<Integer> toIntList(String str) {
        return Arrays.asList(toIntArray(str));
    }

    /**
     * String转换为Integer集合
     *
     * @param str       被转换的值
     * @param delimiter 分隔符
     * @return Integer[]
     */
    public static List<Integer> toIntList(String str, String delimiter) {
        return Arrays.asList(toIntArray(str, delimiter));
    }


    /**
     * String转换为Long数组
     *
     * @param str 被转换的值
     * @return Long[]
     */
    public static Long[] toLongArray(String str) {
        return toLongArray(str, StrConst.COMMA);
    }

    /**
     * String转换为Long数组
     *
     * @param str       被转换的值
     * @param delimiter 分隔符
     * @return Long[]
     */
    public static Long[] toLongArray(String str, String delimiter) {
        if (StrUtil.isBlank(str)) {
            return new Long[IntConst.ZERO];
        } else {
            String[] arr = str.split(delimiter);
            Long[] longs = new Long[arr.length];
            for (int i = IntConst.ZERO; i < arr.length; ++i) {
                long v = NumUtil.toLong(arr[i], 0L);
                longs[i] = v;
            }
            return longs;
        }
    }

    /**
     * String转换为Long集合
     *
     * @param str 被转换的值
     * @return List<Long>
     */
    public static List<Long> toLongList(String str) {
        return Arrays.asList(toLongArray(str));
    }

    /**
     * String转换为Long集合
     *
     * @param str       被转换的值
     * @param delimiter 分隔符
     * @return List<Long>
     */
    public static List<Long> toLongList(String str, String delimiter) {
        return Arrays.asList(toLongArray(str, delimiter));
    }

    /**
     * String转换为数组
     *
     * @param str 被转换的值
     * @return String[]
     */
    public static String[] toStrArray(String str) {
        return toStrArray(str, StrConst.COMMA);
    }

    /**
     * String转换为数组
     *
     * @param str       被转换的值
     * @param delimiter 分隔符
     * @return String[]
     */
    public static String[] toStrArray(String str, String delimiter) {
        return StringUtils.delimitedListToStringArray(str, delimiter);
    }

    /**
     * String转换为集合
     *
     * @param str 被转换的值
     * @return List<String>
     */
    public static List<String> toStrList(String str) {
        return Arrays.asList(toStrArray(str));
    }

    /**
     * String转换为集合
     *
     * @param str       被转换的值
     * @param delimiter 分隔符
     * @return List<String>
     */
    public static List<String> toStrList(String str, String delimiter) {
        return Arrays.asList(toStrArray(str, delimiter));
    }

    /**
     * String转换为Set集合
     *
     * @param str 被转换的值
     * @return Set<String>
     */
    public static Set<String> toStrSet(String str) {
        return Arrays.stream(toStrArray(str)).collect(Collectors.toSet());
    }

    /**
     * String转换为Set集合
     *
     * @param str       被转换的值
     * @param delimiter 分隔符
     * @return Set<String>
     */
    public static Set<String> toStrSet(String str, String delimiter) {
        return Arrays.stream(toStrArray(str, delimiter)).collect(Collectors.toSet());
    }
}
