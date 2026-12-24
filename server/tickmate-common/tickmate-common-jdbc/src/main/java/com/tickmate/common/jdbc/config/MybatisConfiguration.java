package com.tickmate.common.jdbc.config;

import com.baomidou.mybatisplus.autoconfigure.MybatisPlusAutoConfiguration;
import com.baomidou.mybatisplus.core.handlers.MetaObjectHandler;
import com.baomidou.mybatisplus.extension.plugins.MybatisPlusInterceptor;
import com.baomidou.mybatisplus.extension.plugins.inner.BlockAttackInnerInterceptor;
import com.baomidou.mybatisplus.extension.plugins.inner.DataPermissionInterceptor;
import com.baomidou.mybatisplus.extension.plugins.inner.PaginationInnerInterceptor;
import com.baomidou.mybatisplus.extension.plugins.inner.TenantLineInnerInterceptor;
import com.tickmate.common.jdbc.handler.DataPermissionHandler;
import com.tickmate.common.jdbc.handler.MybatisMetaObjectHandler;
import com.tickmate.common.jdbc.handler.MybatisTenantLineHandler;
import com.tickmate.common.jdbc.config.props.MybatisProperties;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;

/**
 * MyBatis配置
 *
 * @author hguanchao
 */
@EnableConfigurationProperties({MybatisProperties.class})
@AutoConfiguration(before = {MybatisPlusAutoConfiguration.class})
public class MybatisConfiguration {
    /** MyBatis-Plus 扩展配置：分页限制、租户与数据权限默认字段等 */
    @Autowired
    private MybatisProperties properties;

    /**
     * 审计字段自动填充
     *
     * @return 填充器
     */
    @Bean
    @ConditionalOnMissingBean(MetaObjectHandler.class)
    public MetaObjectHandler mybatisMetaObjectHandler() {
        return new MybatisMetaObjectHandler();
    }

    /**
     * 租户拦截器
     */
    @Bean
    @ConditionalOnMissingBean(TenantLineInnerInterceptor.class)
    public TenantLineInnerInterceptor tenantLineInnerInterceptor() {
        return new TenantLineInnerInterceptor(new MybatisTenantLineHandler(properties));
    }

    /**
     * 数据权限拦截器
     */
    @Bean
    @ConditionalOnMissingBean(DataPermissionInterceptor.class)
    public DataPermissionInterceptor dataPermissionInterceptor() {
        return new DataPermissionInterceptor(new DataPermissionHandler(properties));
    }

    /**
     * 分页拦截器
     */
    @Bean
    @ConditionalOnMissingBean(PaginationInnerInterceptor.class)
    public PaginationInnerInterceptor paginationInnerInterceptor() {
        PaginationInnerInterceptor paginationInnerInterceptor = new PaginationInnerInterceptor();
        paginationInnerInterceptor.setMaxLimit(properties.getMaxLimit());
        paginationInnerInterceptor.setOverflow(properties.getOverflow());
        return paginationInnerInterceptor;
    }

    /**
     * mybatis-plus 拦截器集合
     */
    @Bean
    @ConditionalOnMissingBean(MybatisPlusInterceptor.class)
    public MybatisPlusInterceptor mybatisPlusInterceptor() {
        MybatisPlusInterceptor interceptor = new MybatisPlusInterceptor();
        // 多租户必须在分页之前，分页 count 才能带上过滤条件
        interceptor.addInnerInterceptor(tenantLineInnerInterceptor());
        // 添加数据权限拦截器
        interceptor.addInnerInterceptor(dataPermissionInterceptor());
        // 添加分页拦截器
        interceptor.addInnerInterceptor(paginationInnerInterceptor());
        // 添加防全表更新与删除拦截器
        interceptor.addInnerInterceptor(new BlockAttackInnerInterceptor());
        return interceptor;
    }
}

