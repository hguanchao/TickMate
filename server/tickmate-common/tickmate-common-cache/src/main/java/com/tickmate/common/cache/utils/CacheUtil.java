package com.tickmate.common.cache.utils;

import com.tickmate.common.core.utils.SpringUtil;
import com.tickmate.common.core.utils.StrUtil;
import java.util.concurrent.Callable;
import org.springframework.cache.Cache;
import org.springframework.cache.CacheManager;

/**
 * 缓存工具类
 *
 * @author hguanchao
 */
public class CacheUtil {

    private static CacheManager cacheManager;

    private static CacheManager getCacheManager() {
        if (cacheManager == null) {
            cacheManager = SpringUtil.getBean(CacheManager.class);
        }
        return cacheManager;
    }

    /**
     * 获取缓存对象
     *
     * @param name 缓存名
     * @return Cache
     */
    public static Cache getCache(String name) {
        return getCacheManager().getCache(name);
    }

    /**
     * 获取缓存
     *
     * @param name 缓存名
     * @param prefix 缓存键前缀
     * @param key       缓存键值
     * @return 缓存值
     */
    public static Object get(String name, String prefix, Object key) {
        if (StrUtil.isBlank(name) || key == null) {
            return null;
        }
        Cache.ValueWrapper wrapper = getCache(name).get(buildKey(prefix, key));
        return wrapper == null ? null : wrapper.get();
    }

    /**
     * 获取缓存
     *
     * @param name 缓存名
     * @param prefix 缓存键前缀
     * @param key       缓存键值
     * @param type      转换类型
     * @param <T>       类型
     * @return 缓存值
     */
    public static <T> T get(String name, String prefix, Object key, Class<T> type) {
        if (StrUtil.isBlank(name) || key == null) {
            return null;
        }
        return getCache(name).get(buildKey(prefix, key), type);
    }

    /**
     * 获取缓存，未命中时通过 valueLoader 加载并回填
     *
     * @param name   缓存名
     * @param prefix   缓存键前缀
     * @param key         缓存键值
     * @param valueLoader 重载对象
     * @param <T>         类型
     * @return 缓存值
     */
    public static <T> T get(String name, String prefix, Object key, Callable<T> valueLoader) {
        if (StrUtil.isBlank(name) || key == null) {
            return null;
        }
        return getCache(name).get(buildKey(prefix, key), valueLoader);
    }

    /**
     * 设置缓存
     *
     * @param name 缓存名
     * @param prefix 缓存键前缀
     * @param key       缓存键值
     * @param value     缓存值
     */
    public static void put(String name, String prefix, Object key, Object value) {
        getCache(name).put(buildKey(prefix, key), value);
    }

    /**
     * 清除缓存
     *
     * @param name 缓存名
     * @param prefix 缓存键前缀
     * @param key       缓存键值
     */
    public static void evict(String name, String prefix, Object key) {
        if (StrUtil.isBlank(name) || key == null) {
            return;
        }
        getCache(name).evict(buildKey(prefix, key));
    }

    /**
     * 清空缓存
     *
     * @param name 缓存名
     */
    public static void clear(String name) {
        if (StrUtil.isBlank(name)) {
            return;
        }
        getCache(name).clear();
    }

    private static String buildKey(String prefix, Object key) {
        return StrUtil.toStr(prefix) + key;
    }
}
