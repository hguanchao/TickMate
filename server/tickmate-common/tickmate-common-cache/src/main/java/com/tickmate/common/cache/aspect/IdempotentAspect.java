package com.tickmate.common.cache.aspect;

import com.tickmate.common.cache.annotation.Idempotent;
import com.tickmate.common.cache.utils.RedisUtil;
import com.tickmate.common.core.constant.IntConst;
import com.tickmate.common.core.exception.ServiceException;
import com.tickmate.common.core.utils.CryptoUtil;
import com.tickmate.common.core.utils.JsonUtil;
import com.tickmate.common.core.utils.StrUtil;
import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.reflect.MethodSignature;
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
import java.util.Arrays;
import java.util.concurrent.TimeUnit;

/**
 * Redis 幂等切面：SET NX PX 抢占幂等键，重复调用直接拒绝
 *
 * <p>通俗说明：防止同一个操作被重复执行（例如用户连续点击两次“提交任务”）。
 * 每次请求进来先根据注解配置的 SpEL 表达式拼出唯一键，用 Redis 的“键不存在才写入”抢占；
 * 抢到说明是第一次请求，正常放行；抢不到说明重复请求，直接报错拦截。请求处理失败时会释放幂等键，允许用户重试。</p>
 *
 * <p>在系统里的角色：由标注 {@code @Idempotent} 的接口触发，依赖 RedisUtil 读写幂等键；
 * 键值支持 {@code #body.xxx}、参数名等表达式变量。</p>
 *
 * @author hguanchao
 */
@Slf4j
@Aspect
public class IdempotentAspect {
    private static final String CACHE_PREFIX = "tickmate:idempotent:";
    private static final ExpressionParser EXPRESSION_PARSER = new SpelExpressionParser();
    private static final ParameterNameDiscoverer PARAMETER_NAME_DISCOVERER = new DefaultParameterNameDiscoverer();

    /**
     * 环绕通知：在方法执行前抢占幂等键，抢不到说明短时间内重复提交，直接拒绝
     *
     * @param joinPoint  连接点
     * @param idempotent 方法上的幂等注解
     * @return 原方法返回值
     * @throws Throwable 幂等校验失败或原方法抛出的异常
     */
    @Around("@annotation(idempotent)")
    public Object around(ProceedingJoinPoint joinPoint, Idempotent idempotent) throws Throwable {
        Method method = ((MethodSignature) joinPoint.getSignature()).getMethod();
        String key = buildKey(method, joinPoint.getArgs(), idempotent);
        int ttl = idempotent.ttl() > 0 ? idempotent.ttl() : IntConst.SIXTY;
        boolean setNx;
        try {
            setNx = Boolean.TRUE.equals(RedisUtil.setNx(key, "1", ttl, TimeUnit.SECONDS));
        } catch (Exception e) {
            log.warn("Redis unavailable, idempotent check rejected: key={}", key);
            throw new ServiceException("幂等校验失败，请稍后重试");
        }
        if (!setNx) {
            // 键已存在，说明同一业务标识在 TTL 窗口内已经提交过
            throw new ServiceException(idempotent.message());
        }
        try {
            return joinPoint.proceed();
        } catch (Throwable e) {
            // 业务执行失败时删除幂等键，允许调用方重试
            RedisUtil.del(key);
            throw e;
        }
    }

    private String buildKey(Method method, Object[] args, Idempotent idempotent) {
        String headerKey = headerValue(idempotent.header());
        String expressionKey = StrUtil.isBlank(headerKey)
                ? evaluate(idempotent.key(), method, args) : null;
        String raw = StrUtil.isNotBlank(headerKey) ? headerKey : expressionKey;
        // 未显式指定幂等键时按客户端隔离，避免不同用户相同参数互相判重
        boolean clientScoped = StrUtil.isBlank(headerKey) && StrUtil.isBlank(expressionKey);
        if (StrUtil.isBlank(raw)) {
            try {
                raw = JsonUtil.toJson(args);
            } catch (Exception e) {
                raw = Arrays.deepToString(args);
            }
        }
        if (clientScoped) {
            raw = StrUtil.toStr(raw) + ":" + clientIdentity();
        }
        // 把类名、方法名与业务标识拼成逻辑键再哈希，得到定长且不含特殊字符的 Redis 键
        String logical = method.getDeclaringClass().getSimpleName() + "." + method.getName()
                + ":" + (raw == null ? "" : raw);
        return CACHE_PREFIX + CryptoUtil.sha256Encode(logical);
    }

    /**
     * 当前客户端身份：优先令牌，其次代理链首个地址
     *
     * @return 可用于幂等键隔离的客户端标识
     */
    private String clientIdentity() {
        RequestAttributes attributes = RequestContextHolder.getRequestAttributes();
        if (!(attributes instanceof ServletRequestAttributes)) {
            return "unknown";
        }
        HttpServletRequest request = ((ServletRequestAttributes) attributes).getRequest();
        if (request == null) {
            return "unknown";
        }
        String token = request.getHeader("Authorization");
        if (StrUtil.isNotBlank(token)) {
            return token;
        }
        String forwarded = request.getHeader("X-Forwarded-For");
        if (StrUtil.isNotBlank(forwarded)) {
            return forwarded.split(",")[0].trim();
        }
        return StrUtil.toStr(request.getRemoteAddr());
    }

    /**
     * 读取请求头中的幂等键
     *
     * @param header 请求头名称
     * @return 请求头值，非 Web 线程或未传时返回 null
     */
    private String headerValue(String header) {
        if (StrUtil.isBlank(header)) {
            return null;
        }
        RequestAttributes attributes = RequestContextHolder.getRequestAttributes();
        if (!(attributes instanceof ServletRequestAttributes)) {
            return null;
        }
        HttpServletRequest request = ((ServletRequestAttributes) attributes).getRequest();
        return request == null ? null : request.getHeader(header);
    }

    /**
     * 解析 SpEL 表达式得到幂等键值，支持 #body、#dto、#args、p0/a0 以及方法参数名等变量
     *
     * @param expression SpEL 表达式
     * @param method     目标方法（用于读取参数名）
     * @param args       方法实参
     * @return 解析出的字符串键值；表达式为空或解析失败返回 null（失败时记录警告并降级为不校验幂等）
     */
    private String evaluate(String expression, Method method, Object[] args) {
        if (StrUtil.isBlank(expression)) {
            return null;
        }
        try {
            StandardEvaluationContext context = new StandardEvaluationContext();
            if (args.length == 1) {
                // 常见控制器入参：@RequestBody DTO，兼容 #body.xxx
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
            log.warn("idempotent key expression evaluate failed: expression={}", expression, e);
            return null;
        }
    }
}
