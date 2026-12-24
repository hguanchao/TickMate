package com.tickmate.common.jdbc.handler;

import com.baomidou.mybatisplus.extension.plugins.handler.TenantLineHandler;
import com.tickmate.common.core.constant.StrConst;
import com.tickmate.common.core.utils.CollUtil;
import com.tickmate.common.core.utils.StrUtil;
import com.tickmate.common.jdbc.config.props.MybatisProperties;
import com.tickmate.common.security.utils.AuthUtil;
import net.sf.jsqlparser.expression.Expression;
import net.sf.jsqlparser.expression.StringValue;

import java.util.Set;

/**
 * MyBatis租户处理器
 *
 * @author hguanchao
 */
public class MybatisTenantLineHandler implements TenantLineHandler {
    /** MyBatis-Plus 扩展配置 */
    private final MybatisProperties properties;
    /** 需要拼接租户条件的表集合（默认表 + 配置扩展表） */
    private final Set<String> concernTables;

    /**
     * 默认要添加租户的表
     */
    private static final Set<String> DEFAULT_CONCERN_TABLES = CollUtil.asSet(
            "sys_config", "sys_dept", "sys_dict", "sys_menu", "sys_post", "sys_role", "sys_user",
            "tp_task", "tp_task_node", "tp_task_event", "tp_llm_trace", "tp_task_state", "tp_prompt");

    /**
     * 构造租户处理器，合并默认需要租户隔离的表与配置中追加的表
     *
     * @param properties MyBatis-Plus 扩展配置
     */
    public MybatisTenantLineHandler(MybatisProperties properties) {
        this.properties = properties;
        Set<String> tables = CollUtil.asSet();
        tables.addAll(DEFAULT_CONCERN_TABLES);
        MybatisProperties.Tenant tenant = properties.getTenant();
        if (tenant != null && CollUtil.isNotEmpty(tenant.getTables())) {
            tables.addAll(tenant.getTables());
        }
        this.concernTables = tables;
    }

    /**
     * 获取当前登录用户的租户id，取不到时返回空字符串
     *
     * @return 租户id表达式
     */
    @Override
    public Expression getTenantId() {
        String tenantId = AuthUtil.getTenantId();
        if (StrUtil.isBlank(tenantId)) {
            tenantId = StrConst.EMPTY;
        }
        return new StringValue(tenantId);
    }

    /**
     * 获取租户字段名，配置为空时使用默认列 tenant_id
     *
     * @return 租户字段名
     */
    @Override
    public String getTenantIdColumn() {
        MybatisProperties.Tenant tenant = properties.getTenant();
        return tenant == null || StrUtil.isBlank(tenant.getColumn()) ? "tenant_id" : tenant.getColumn();
    }

    /**
     * 判断表是否忽略租户条件：不在关注列表中的表不追加租户过滤
     *
     * @param tableName 表名
     * @return true 表示忽略（不拼接租户条件）
     */
    @Override
    public boolean ignoreTable(String tableName) {
        return !concernTables.contains(tableName);
    }
}
