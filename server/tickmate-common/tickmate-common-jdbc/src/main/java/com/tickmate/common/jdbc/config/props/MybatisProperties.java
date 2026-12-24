package com.tickmate.common.jdbc.config.props;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.ArrayList;
import java.util.List;

/**
 * MyBatis Properties属性类
 *
 * @author hguanchao
 */
@Data
@ConfigurationProperties(prefix = "tickmate.mybatis-plus")
public class MybatisProperties {

    /**
     * 分页最大数
     */
    private Long maxLimit = 100L;

    /**
     * 溢出总页数后是否进行处理
     */
    private Boolean overflow = false;

    /**
     * 租户配置
     */
    private Tenant tenant = new Tenant();

    /**
     * 数据权限配置
     */
    private DataPermission dataPermission = new DataPermission();

    /**
     * 多租户配置：租户字段名以及需要拼接租户条件的表
     */
    @Data
    public static class Tenant {
        /**
         * 租户字段名称
         */
        private String column = "tenant_id";

        /**
         * 要添加租户的表
         */
        private List<String> tables = new ArrayList<>();
    }

    /**
     * 数据权限配置：部门字段与创建人字段的默认列名
     */
    @Data
    public static class DataPermission {
        /**
         * 部门字段名称
         */
        private String deptColumn = "dept_id";

        /**
         * 创建人字段名称
         */
        private String userColumn = "create_user";
    }

}
