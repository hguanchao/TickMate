package com.tickmate.common.core.constant;

/**
 * 系统常量
 *
 * @author hguanchao
 */
public interface SysConst {

    String BASE_PACKAGES        = "com.tickmate";
    String MAPPER_BASE_PACKAGES = "com.tickmate.**.mapper";
    String VERSION              = "1.0.0";
    String DEV                  = "dev";
    String PROD                 = "prod";
    String TEST                 = "test";

    /** 网关服务名 */
    String APPLICATION_GATEWAY_NAME = "tickmate-gateway";
    /** 平台服务名 */
    String APPLICATION_PLATFORM_NAME  = "tickmate-platform";

    /** 多租户请求头：携带租户编码 */
    String  TENANT_ID         = "Tenant-Id";
    /** 链路追踪请求头：贯穿网关与下游服务 */
    String  TRACE_ID          = "X-Trace-Id";
    /** 默认租户编码 */
    String  DEFAULT_TENANT       = "000000";
    /** 新建用户的默认密码 */
    String  DEFAULT_PASSWORD     = "123456";
    /** 配置项：系统默认密码 */
    String  CONFIG_DEFAULT_PASSWORD = "SYS_DEFAULT_PASSWORD";

    /** 逻辑删除标记：未删除 */
    Integer NOT_DELETED       = IntConst.ZERO;
    /** 逻辑删除标记：已删除 */
    Integer IS_DELETED        = IntConst.ONE;
    /** 状态标记：未禁用（正常） */
    Integer NOT_DISABLE       = IntConst.ONE;
    /** 状态标记：已禁用 */
    Integer IS_DISABLE        = IntConst.ZERO;
    /** 超级管理员标识值 */
    Integer SUPER_ADMIN_VALUE = IntConst.ONE;

    /** 树形结构顶级节点的父节点id */
    Long    TOP_PARENT_ID     = 0L;
    /** 超级管理员账号 */
    String  SUPER_ADMIN_CODE  = "admin";

    /** 网关服务缓存键前缀 */
    String GATEWAY_CACHE_PREFIX = APPLICATION_GATEWAY_NAME + StrConst.COLON;
    /** 平台服务缓存键前缀 */
    String PLATFORM_CACHE_PREFIX  = APPLICATION_PLATFORM_NAME + StrConst.COLON;
}
