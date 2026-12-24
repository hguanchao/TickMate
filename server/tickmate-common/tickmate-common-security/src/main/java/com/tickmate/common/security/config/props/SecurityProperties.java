package com.tickmate.common.security.config.props;

import com.tickmate.common.security.constant.AuthConst;
import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.HashSet;
import java.util.Set;

/**
 * Security属性配置类
 *
 * @author hguanchao
 */
@Data
@ConfigurationProperties(prefix = "tickmate.security")
public class SecurityProperties {

    /**
     * 认证请求头名称
     */
    private String tokenHeader = "Authorization";

    /**
     * Token头前缀
     */
    private String tokenPrefix = "Bearer";

    /**
     * Token有效期(秒)
     */
    private Long tokenTimeout = 3600L;

    /**
     * Token刷新时间(秒)
     */
    private Long refreshTimeout = 86400L;

    /**
     * 是否自动续签Token
     */
    private boolean isAutoRenew = true;

    /**
     * 加密密钥
     */
    private String secretKey = "hncqwertyuiopasd";

    /**
     * 排除的API路径
     */
    private Set<String> excludePath = new HashSet<>();

    /**
     * 获取排除的路径列表
     *
     * @return Set
     */
    public Set<String> getExcludePath() {
        Set<String> paths = new HashSet<>(this.excludePath);
        paths.addAll(AuthConst.DEFAULT_EXCLUDE_PATH);
        return paths;
    }
}
