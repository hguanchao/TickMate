package com.tickmate.common.security.config;

import com.tickmate.common.security.aspect.PreAuthorizeAspect;
import com.tickmate.common.security.config.props.SecurityProperties;
import com.tickmate.common.security.filter.AuthFilter;
import com.tickmate.common.security.utils.AuthUtil;
import com.tickmate.common.security.provider.PermissionProvider;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnWebApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;

/**
 * Security自动配置
 *
 * @author hguanchao
 */
@AutoConfiguration
@ConditionalOnWebApplication(type = ConditionalOnWebApplication.Type.SERVLET)
@EnableConfigurationProperties({SecurityProperties.class})
@Import({AuthFilter.class, AuthUtil.class})
public class SecurityConfiguration {

    /**
     * 接口权限校验切面
     *
     * @return 权限校验切面
     */
    @Bean
    @ConditionalOnMissingBean
    public PreAuthorizeAspect preAuthorizeAspect(ObjectProvider<PermissionProvider> permissionProvider) {
        return new PreAuthorizeAspect(permissionProvider);
    }
}
