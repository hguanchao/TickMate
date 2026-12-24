package com.tickmate.common.cache.config;

import com.fasterxml.jackson.annotation.JsonAutoDetect;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.PropertyAccessor;
import com.tickmate.common.cache.aspect.IdempotentAspect;
import com.tickmate.common.cache.aspect.RateLimitAspect;
import com.tickmate.common.cache.utils.RedisUtil;
import com.tickmate.common.core.constant.IntConst;
import com.tickmate.common.core.constant.StrConst;
import com.tickmate.common.core.utils.CollUtil;
import com.tickmate.common.core.utils.StrUtil;
import org.redisson.Redisson;
import org.redisson.api.RedissonClient;
import org.redisson.config.Config;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.cache.autoconfigure.CacheAutoConfiguration;
import org.springframework.boot.cache.autoconfigure.CacheProperties;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.data.redis.autoconfigure.DataRedisAutoConfiguration;
import org.springframework.boot.data.redis.autoconfigure.DataRedisProperties;
import org.springframework.cache.CacheManager;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.data.redis.cache.RedisCacheConfiguration;
import org.springframework.data.redis.cache.RedisCacheManager;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.serializer.JacksonJsonRedisSerializer;
import org.springframework.data.redis.serializer.RedisSerializationContext;
import org.springframework.data.redis.serializer.StringRedisSerializer;
import tools.jackson.databind.DefaultTyping;
import tools.jackson.databind.DeserializationFeature;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.jsontype.BasicPolymorphicTypeValidator;

import java.time.Duration;
import java.util.List;
import java.util.Objects;

/**
 * Redis缓存自动配置
 *
 * @author hguanchao
 */
@EnableCaching(proxyTargetClass = true)
@EnableConfigurationProperties({CacheProperties.class, DataRedisProperties.class})
@Import(RedisUtil.class)
@ConditionalOnClass({RedisTemplate.class, RedisConnectionFactory.class})
@AutoConfiguration(before = {DataRedisAutoConfiguration.class, CacheAutoConfiguration.class})
public class RedisConfiguration {

    /**
     * redis模板配置
     *
     * @return RedisTemplate Bean
     */
    @Bean
    @ConditionalOnMissingBean(RedisTemplate.class)
    public RedisTemplate<String, Object> redisTemplate(RedisConnectionFactory connectionFactory) {
        RedisTemplate<String, Object> redisTemplate = new RedisTemplate<>();
        StringRedisSerializer redisKeySerializer = new StringRedisSerializer();
        redisTemplate.setKeySerializer(redisKeySerializer);
        redisTemplate.setHashKeySerializer(redisKeySerializer);

        JacksonJsonRedisSerializer<Object> redisValueSerializer = jacksonJsonRedisSerializer();
        redisTemplate.setValueSerializer(redisValueSerializer);
        redisTemplate.setHashValueSerializer(redisValueSerializer);
        redisTemplate.setConnectionFactory(connectionFactory);
        return redisTemplate;
    }

    /**
     * Spring内置的Cache配置
     *
     * @param properties    属性配置类
     * @param redisTemplate redis模板
     * @return CacheManager
     */
    @Bean
    @ConditionalOnMissingBean(CacheManager.class)
    public CacheManager cacheManager(CacheProperties properties,
                                     RedisTemplate<String, Object> redisTemplate) {
        RedisCacheConfiguration configuration = RedisCacheConfiguration.defaultCacheConfig()
                // 设置缓存默认过期时间为7天
                .entryTtl(Duration.ofDays(IntConst.SEVEN))
                .serializeKeysWith(RedisSerializationContext.SerializationPair.fromSerializer(redisTemplate.getStringSerializer()))
                .serializeValuesWith(RedisSerializationContext.SerializationPair.fromSerializer(redisTemplate.getValueSerializer()));
        CacheProperties.Redis redisProperties = properties.getRedis();
        Duration timeToLive = redisProperties.getTimeToLive();
        if (timeToLive != null) {
            configuration = configuration.entryTtl(timeToLive);
        }
        String keyPrefix = redisProperties.getKeyPrefix();
        if (keyPrefix != null) {
            if (!keyPrefix.endsWith(StrConst.COLON)) {
                keyPrefix += StrConst.COLON;
            }
            configuration = configuration.prefixCacheNameWith(keyPrefix);
        }
        if (!redisProperties.isCacheNullValues()) {
            configuration = configuration.disableCachingNullValues();
        }
        if (!redisProperties.isUseKeyPrefix()) {
            configuration = configuration.disableKeyPrefix();
        }
        return RedisCacheManager.builder(Objects.requireNonNull(redisTemplate.getConnectionFactory()))
                .cacheDefaults(configuration).build();
    }

    /**
     * Redisson客户端，连接参数复用 Redis 配置
     *
     * @param properties Redis连接参数
     * @return Redisson客户端
     */
    @Bean(destroyMethod = "shutdown")
    @ConditionalOnMissingBean(RedissonClient.class)
    public RedissonClient redissonClient(DataRedisProperties properties) {
        Config config = new Config();
        Duration rawTimeout = properties.getTimeout();
        Duration timeout = rawTimeout == null ? Duration.ofSeconds(3) : rawTimeout;
        Duration rawConnectTimeout = properties.getConnectTimeout();
        Duration connectTimeout = rawConnectTimeout == null ? timeout : rawConnectTimeout;
        DataRedisProperties.Cluster cluster = properties.getCluster();
        List<String> clusterNodes = cluster == null ? null : cluster.getNodes();
        DataRedisProperties.Sentinel sentinel = properties.getSentinel();
        List<String> sentinelNodes = sentinel == null ? null : sentinel.getNodes();
        String masterName = sentinel == null ? null : sentinel.getMaster();
        if (CollUtil.isNotEmpty(clusterNodes)) {
            config.useClusterServers()
                    .addNodeAddress(clusterNodes.toArray(new String[0]))
                    .setPassword(properties.getPassword())
                    .setUsername(properties.getUsername())
                    .setTimeout((int) timeout.toMillis())
                    .setConnectTimeout((int) connectTimeout.toMillis());
        } else if (CollUtil.isNotEmpty(sentinelNodes) && StrUtil.isNotBlank(masterName)) {
            config.useSentinelServers()
                    .setMasterName(masterName)
                    .addSentinelAddress(sentinelNodes.toArray(new String[0]))
                    .setPassword(properties.getPassword())
                    .setUsername(properties.getUsername())
                    .setTimeout((int) timeout.toMillis())
                    .setConnectTimeout((int) connectTimeout.toMillis());
        } else {
            String rawHost = properties.getHost();
            String host = StrUtil.isBlank(rawHost) ? "127.0.0.1" : rawHost;
            config.useSingleServer()
                    .setAddress("redis://" + host + ":" + properties.getPort())
                    .setDatabase(properties.getDatabase())
                    .setPassword(properties.getPassword())
                    .setUsername(properties.getUsername())
                    .setTimeout((int) timeout.toMillis())
                    .setConnectTimeout((int) connectTimeout.toMillis());
        }
        return Redisson.create(config);
    }

    /**
     * 幂等切面
     *
     * @return 幂等切面
     */
    @Bean
    @ConditionalOnMissingBean
    public IdempotentAspect idempotentAspect() {
        return new IdempotentAspect();
    }

    /**
     * 限流切面
     *
     * @param redissonClient Redisson客户端
     * @return 限流切面
     */
    @Bean
    @ConditionalOnMissingBean
    public RateLimitAspect rateLimitAspect(RedissonClient redissonClient) {
        return new RateLimitAspect(redissonClient);
    }

    /**
     * redis序列化(默认使用jackson序列化)
     *
     * @return RedisSerializer
     */
    public JacksonJsonRedisSerializer<Object> jacksonJsonRedisSerializer() {
        JsonMapper mapper = JsonMapper.builder()
                .changeDefaultPropertyInclusion(value -> JsonInclude.Value.construct(
                        JsonInclude.Include.NON_EMPTY, JsonInclude.Include.NON_EMPTY))
                .changeDefaultVisibility(checker -> checker.withVisibility(PropertyAccessor.ALL, JsonAutoDetect.Visibility.ANY))
                // 写入类型信息，反序列化时才能还原成原始的 List/Map 等具体类型
                .activateDefaultTyping(BasicPolymorphicTypeValidator.builder()
                        .allowIfSubType(Object.class)
                        .build(), DefaultTyping.NON_FINAL)
                .disable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES)
                .build();
        return new JacksonJsonRedisSerializer<>(mapper, Object.class);
    }
}
