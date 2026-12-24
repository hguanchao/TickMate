package com.tickmate.common.cache.aspect;

import com.tickmate.common.cache.annotation.RateLimit;
import com.tickmate.common.core.exception.ServiceException;
import com.tickmate.common.core.http.HttpStatus;
import com.tickmate.common.core.utils.CryptoUtil;
import com.tickmate.common.core.utils.StrUtil;
import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.reflect.MethodSignature;
import org.redisson.api.RRateLimiter;
import org.redisson.api.RateType;
import org.redisson.api.RedissonClient;
import org.springframework.core.DefaultParameterNameDiscoverer;
import org.springframework.core.ParameterNameDiscoverer;
import org.springframework.expression.ExpressionParser;
import org.springframework.expression.spel.standard.SpelExpressionParser;
import org.springframework.expression.spel.support.StandardEvaluationContext;
import org.springframework.web.context.request.RequestAttributes;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import jakarta.servlet.http.HttpServletRequest;
import java.lang.reflect.Method;
import java.time.Duration;

/**
 * Redisson 限流切面：按注解声明的窗口与次数放行，Redis 不可用时放行
 *
 * <p>通俗说明：限制某个接口在指定时间窗口内最多能被调用多少次（例如登录接口每分钟 30 次），
 * 超过次数直接返回 429 提示“请求过于频繁”。限流计数放在 Redis 里，多个服务实例共享同一份计数。
 * 如果 Redis 暂时不可用，为了不影响正常业务，会记录日志后放行请求。</p>
 *
 * <p>在系统里的角色：由标注 {@code @RateLimit} 的接口触发（例如 AuthController 的登录接口），
 * 限流键由“注解表达式或客户端 IP + 方法名 + 窗口参数”拼接后哈希得到。</p>
 *
 * @author hguanchao
 */
@Slf4j
@Aspect
public class RateLimitAspect {
    /** 限流器在 Redis 中的键前缀 */
    private static final String CACHE_PREFIX = "tickmate:rate:";
    /** SpEL 表达式解析器，用于解析注解中的自定义限流键 */
    private static final ExpressionParser EXPRESSION_PARSER = new SpelExpressionParser();
    /** 方法参数名发现器，让表达式可以直接用参数名引用入参 */
    private static final ParameterNameDiscoverer PARAMETER_NAME_DISCOVERER = new DefaultParameterNameDiscoverer();
    /** 拿不到客户端 IP 时的兜底标识 */
    private static final String UNKNOWN_KEY = "unknown";

    /** Redisson 客户端，用于创建分布式限流器 */
    private final RedissonClient redissonClient;

    /**
     * 构造限流切面
     *
     * @param redissonClient Redisson 客户端，用于创建分布式限流器
     */
    public RateLimitAspect(RedissonClient redissonClient) {
        this.redissonClient = redissonClient;
    }

    /**
     * 环绕通知：按限流键尝试获取许可，超出窗口次数时抛出 429 业务异常
     *
     * @param joinPoint 连接点
     * @param rateLimit 方法上的限流注解
     * @return 原方法返回值
     * @throws Throwable 触发限流或原方法抛出的异常
     */
    @Around("@annotation(rateLimit)")
    public Object around(ProceedingJoinPoint joinPoint, RateLimit rateLimit) throws Throwable {
        String key = buildKey(joinPoint, rateLimit);
        try {
            RRateLimiter limiter = redissonClient.getRateLimiter(key);
            // 首个请求创建限流器时设置速率：每个 interval 秒窗口最多 permits 次
            limiter.trySetRate(RateType.OVERALL, rateLimit.permits(), Duration.ofSeconds(rateLimit.interval()));
            if (!limiter.tryAcquire()) {
                throw new ServiceException(HttpStatus.TOO_MANY_REQUESTS, rateLimit.message());
            }
        } catch (ServiceException e) {
            throw e;
        } catch (Exception e) {
            // 限流组件故障不能阻断业务，记录后放行
            log.warn("Rate limit unavailable, request passed: key={}", key, e);
        }
        return joinPoint.proceed();
    }

    /**
     * 构建限流键：优先用注解 key 表达式解析，空则退化为客户端 IP，再拼上方法名与窗口参数后做 SHA-256
     *
     * @param joinPoint 连接点
     * @param rateLimit 限流注解
     * @return 最终限流键
     */
    private String buildKey(ProceedingJoinPoint joinPoint, RateLimit rateLimit) {
        Method method = ((MethodSignature) joinPoint.getSignature()).getMethod();
        String raw = evaluate(rateLimit.key(), method, joinPoint.getArgs());
        if (StrUtil.isBlank(raw)) {
            raw = clientIp();
        }
        String logical = method.getDeclaringClass().getSimpleName() + "." + method.getName()
                + ":" + rateLimit.permits() + ":" + rateLimit.interval() + ":" + StrUtil.toStr(raw);
        return CACHE_PREFIX + CryptoUtil.sha256Encode(logical);
    }

    /**
     * 获取当前请求的客户端 IP：优先取 X-Forwarded-For 第一段，其次 remoteAddr，取不到返回 unknown
     *
     * @return 客户端 IP 或 unknown
     */
    private String clientIp() {
        RequestAttributes attributes = RequestContextHolder.getRequestAttributes();
        if (!(attributes instanceof ServletRequestAttributes)) {
            return UNKNOWN_KEY;
        }
        HttpServletRequest request = ((ServletRequestAttributes) attributes).getRequest();
        if (request == null) {
            return UNKNOWN_KEY;
        }
        String forwarded = request.getHeader("X-Forwarded-For");
        if (StrUtil.isNotBlank(forwarded)) {
            return forwarded.split(",")[0].trim();
        }
        String remote = request.getRemoteAddr();
        return StrUtil.isBlank(remote) ? UNKNOWN_KEY : remote;
    }

    /**
     * 解析 SpEL 表达式得到限流键值，支持 #body、#dto、#args、p0/a0 以及方法参数名等变量
     *
     * @param expression SpEL 表达式
     * @param method     目标方法（用于读取参数名）
     * @param args       方法实参
     * @return 解析出的字符串键值；表达式为空或解析失败返回 null
     */
    private String evaluate(String expression, Method method, Object[] args) {
        if (StrUtil.isBlank(expression)) {
            return null;
        }
        try {
            StandardEvaluationContext context = new StandardEvaluationContext();
            if (args.length == 1) {
                context.setVariable("body", args[0]);
                context.setVariable("dto", args[0]);
            }
            context.setVariable("args", args);
            for (int i = 0; i < args.length; i++) {
                context.setVariable("p" + i, args[i]);
                context.setVariable("a" + i, args[i]);
            }
            String[] names = PARAMETER_NAME_DISCOVERER.getParameterNames(method);
            if (names != null) {
                for (int i = 0; i < names.length && i < args.length; i++) {
                    context.setVariable(names[i], args[i]);
                }
            }
            Object value = EXPRESSION_PARSER.parseExpression(expression).getValue(context);
            return value == null ? null : String.valueOf(value);
        } catch (Exception e) {
            log.warn("rate limit key expression evaluate failed: expression={}", expression, e);
            return null;
        }
    }
}
