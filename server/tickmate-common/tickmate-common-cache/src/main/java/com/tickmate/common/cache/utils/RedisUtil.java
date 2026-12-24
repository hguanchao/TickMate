package com.tickmate.common.cache.utils;

import com.tickmate.common.core.constant.IntConst;
import java.time.Duration;
import java.util.Arrays;
import java.util.Collection;
import java.util.concurrent.TimeUnit;
import java.util.function.Supplier;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Component;

/**
 * Redis 工具类
 *
 * <p>通俗说明：把常用的 Redis 操作（存值、取值、删除、设置过期时间、自增等）封装成静态方法，
 * 业务代码不用直接操作 RedisTemplate。常用于缓存登录令牌、验证码、幂等键、权限数据等。</p>
 *
 * <p>在系统里的角色：被认证（AuthUtil）、验证码、幂等/限流切面等公共能力调用；
 * 底层依赖 RedisConfiguration 配置好的序列化方式与连接工厂。</p>
 *
 * @author hguanchao
 */
@Slf4j
@Component
@SuppressWarnings("unchecked")
public class RedisUtil {
    private static RedisTemplate<String, Object> redisTemplate;

    /**
     * 注入 RedisTemplate，仅在首次赋值，避免多容器场景相互覆盖
     *
     * @param redisTemplate Redis 模板
     */
    @Autowired
    public void setRedisTemplate(RedisTemplate<String, Object> redisTemplate) {
        if (RedisUtil.redisTemplate == null) {
            RedisUtil.redisTemplate = redisTemplate;
        }
    }

    /**
     * 普通缓存放入
     *
     * @param key   键
     * @param value 值
     * @return true成功 false失败
     */
    public static Boolean set(String key, Object value) {
        try {
            redisTemplate.opsForValue().set(key, value);
            return true;
        } catch (Exception e) {
            log.error("Redis set cache exception：{}", e.getMessage(), e);
            return false;
        }
    }

    /**
     * 普通缓存放入
     *
     * @param key   键
     * @param value 值
     * @param time  过期时间(秒)，小于等于0时不设置过期时间
     * @return true成功 false 失败
     */
    public static Boolean set(String key, Object value, long time) {
        return set(key, value, time, TimeUnit.SECONDS);
    }

    /**
     * 普通缓存放入
     *
     * @param key      键
     * @param value    值
     * @param time     过期时间，小于等于0时不设置过期时间
     * @param timeUnit 时间单位
     * @return true成功 false 失败
     */
    public static Boolean set(String key, Object value, long time, TimeUnit timeUnit) {
        if (time <= 0L) {
            return set(key, value);
        }
        try {
            redisTemplate.opsForValue().set(key, value, time, timeUnit);
            return true;
        } catch (Exception e) {
            log.error("Redis set cache exception：{}", e.getMessage(), e);
            return false;
        }
    }

    /**
     * 普通缓存放入并设置过期时间
     *
     * @param key   键
     * @param value 值
     * @param time  过期时间(秒)
     * @return true成功 false失败
     */
    public static Boolean setEx(String key, Object value, long time) {
        return setEx(key, value, time, TimeUnit.SECONDS);
    }

    /**
     * 普通缓存放入并设置过期时间
     *
     * @param key      键
     * @param value    值
     * @param time     过期时间
     * @param timeUnit 时间单位
     * @return true成功 false失败
     */
    public static Boolean setEx(String key, Object value, long time, TimeUnit timeUnit) {
        return set(key, value, time, timeUnit);
    }

    /**
     * 普通缓存放入并设置过期时间
     *
     * @param key     键
     * @param value   值
     * @param timeout 过期时间
     * @return true成功 false失败
     */
    public static Boolean setEx(String key, Object value, Duration timeout) {
        if (timeout == null || timeout.isNegative() || timeout.isZero()) {
            return set(key, value);
        }
        try {
            redisTemplate.opsForValue().set(key, value, timeout);
            return true;
        } catch (Exception e) {
            log.error("Redis set cache exception：{}", e.getMessage(), e);
            return false;
        }
    }

    /**
     * 普通缓存放入
     * 如果key不存在
     *
     * @param key   键
     * @param value 值
     * @return true 设置成功（key 不存在）|| false key 已存在
     */
    public static Boolean setNx(String key, Object value) {
        return redisTemplate.opsForValue().setIfAbsent(key, value);
    }

    /**
     * 普通缓存放入并设置过期时间
     * 如果key不存在
     *
     * @param key   键
     * @param value 值
     * @param time  过期时间(秒)，小于等于0时不设置过期时间
     * @return true 设置成功（key 不存在）|| false key 已存在
     */
    public static Boolean setNx(String key, Object value, long time) {
        return setNx(key, value, time, TimeUnit.SECONDS);
    }

    /**
     * 普通缓存放入并设置过期时间
     * 如果key不存在
     *
     * @param key      键
     * @param value    值
     * @param time     过期时间，小于等于0时不设置过期时间
     * @param timeUnit 时间单位
     * @return true 设置成功（key 不存在）|| false key 已存在
     */
    public static Boolean setNx(String key, Object value, long time, TimeUnit timeUnit) {
        if (time <= 0L) {
            return setNx(key, value);
        }
        return redisTemplate.opsForValue().setIfAbsent(key, value, time, timeUnit);
    }

    /**
     * 普通缓存放入并设置过期时间
     * 如果key不存在
     *
     * @param key     键
     * @param value   值
     * @param timeout 过期时间，小于等于0时不设置过期时间
     * @return true 设置成功（key 不存在）|| false key 已存在
     */
    public static Boolean setNx(String key, Object value, Duration timeout) {
        if (timeout == null || timeout.isNegative() || timeout.isZero()) {
            return setNx(key, value);
        }
        return redisTemplate.opsForValue().setIfAbsent(key, value, timeout);
    }

    /**
     * 普通缓存获取
     *
     * @param key 键
     * @return 值
     */
    public static <T> T get(String key) {
        try {
            return (T) redisTemplate.opsForValue().get(key);
        } catch (Exception e) {
            log.error("Redis get cache exception：{}", e.getMessage(), e);
            return null;
        }
    }

    /**
     * 获取缓存，未命中时通过 loader 加载并写入缓存
     *
     * @param key    键
     * @param loader 数据加载器
     * @param <T>    类型
     * @return 缓存值
     */
    public static <T> T get(String key, Supplier<T> loader) {
        T value = get(key);
        if (value != null) {
            return value;
        }
        T loaded = loader.get();
        if (loaded == null) {
            // 加载结果为 null 时不写入缓存，避免后续命中空值
            return null;
        }
        set(key, loaded);
        return loaded;
    }

    /**
     * 获取缓存，未命中时通过 loader 加载并带过期时间写入缓存
     *
     * @param key     键
     * @param loader  数据加载器
     * @param timeout 过期时间
     * @param <T>     类型
     * @return 缓存值
     */
    public static <T> T get(String key, Supplier<T> loader, Duration timeout) {
        T value = get(key);
        if (value != null) {
            return value;
        }
        T loaded = loader.get();
        if (loaded == null) {
            return null;
        }
        setEx(key, loaded, timeout);
        return loaded;
    }

    /**
     * 删除缓存
     *
     * @param key 可以传一个值 或多个
     */
    public static Boolean del(String... key) {
        if (key.length == IntConst.ONE) {
            return redisTemplate.delete(key[IntConst.ZERO]);
        } else {
            Long flag = redisTemplate.delete(Arrays.asList(key));
            return flag > 0L;
        }
    }

    /**
     * 批量删除缓存
     *
     * @param keys 缓存键集合
     * @return 删除数量
     */
    public static Long del(Collection<String> keys) {
        return redisTemplate.delete(keys);
    }

    /**
     * 判断key是否存在
     *
     * @param key 键
     * @return true 存在 false不存在
     */
    public static boolean hasKey(String key) {
        try {
            return redisTemplate.hasKey(key);
        } catch (Exception e) {
            log.warn("Redis cache has key exception：{}", e.getMessage(), e);
            return false;
        }
    }

    /**
     * 指定缓存失效时间
     *
     * @param key  键
     * @param time 时间(秒)，小于等于0时转为永久有效
     * @return boolean
     */
    public static Boolean expire(String key, long time) {
        return expire(key, time, TimeUnit.SECONDS);
    }

    /**
     * 指定缓存失效时间
     *
     * @param key  键
     * @param time 时间(秒)，小于等于0时转为永久有效
     * @param unit 时间单位
     * @return boolean
     */
    public static Boolean expire(String key, long time, TimeUnit unit) {
        try {
            if (time <= 0L) {
                return redisTemplate.persist(key);
            }
            return redisTemplate.expire(key, time, unit);
        } catch (Exception e) {
            log.warn("Redis cache set expire time exception：{}", e.getMessage(), e);
            return false;
        }
    }

    /**
     * 指定缓存失效时间
     *
     * @param key     键
     * @param timeout 过期时间，小于等于0时转为永久有效
     * @return boolean
     */
    public static Boolean expire(String key, Duration timeout) {
        try {
            if (timeout == null || timeout.isNegative() || timeout.isZero()) {
                return redisTemplate.persist(key);
            }
            return redisTemplate.expire(key, timeout);
        } catch (Exception e) {
            log.warn("Redis cache set expire time exception：{}", e.getMessage(), e);
            return false;
        }
    }

    /**
     * 根据key 获取过期时间
     *
     * @param key 键 不能为null
     * @return 时间(秒)，返回-1代表永久有效，-2代表key不存在
     */
    public static Long getExpire(String key) {
        return redisTemplate.getExpire(key, TimeUnit.SECONDS);
    }

    /**
     * 递增
     *
     * @param key   键
     * @param delta 要增加几(大于0)
     * @return long
     */
    public static Long incr(String key, long delta) {
        try {
            return redisTemplate.opsForValue().increment(key, delta);
        } catch (Exception e) {
            log.error("Redis cache incr exception：{}", e.getMessage(), e);
            return null;
        }
    }

    /**
     * 递减
     *
     * @param key   键
     * @param delta 要减少几(小于0)
     * @return long
     */
    public static Long decr(String key, long delta) {
        try {
            return redisTemplate.opsForValue().increment(key, -delta);
        } catch (Exception e) {
            log.error("Redis cache decr exception：{}", e.getMessage(), e);
            return null;
        }
    }
}
