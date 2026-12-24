package com.tickmate.platform.biz.system.mapper;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.tickmate.common.jdbc.annotation.DataScope;
import com.tickmate.platform.api.system.entity.Dept;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 部门数据访问接口
 * <p>
 * 负责部门数据增删改查，并额外提供部门关联用户统计与部门上下级树查询；
 * 类上启用部门数据权限过滤，查询会自动叠加可见部门范围。
 *
 * @author hguanchao
 */
@Mapper
@DataScope(value = "sys_dept", deptColumn = "id")
public interface DeptMapper extends BaseMapper<Dept> {

    /**
     * 统计关联这些部门的用户数量
     *
     * @param ids 部门id集合
     * @return 用户数量
     */
    long selectUserCountByIds(@Param("ids") List<Long> ids);

    /**
     * 查询部门及各自全部下级部门id
     *
     * @param ids 部门id集合
     * @return 部门id集合
     */
    @InterceptorIgnore(tenantLine = "true", dataPermission = "1")
    List<Long> selectSelfAndChildIdsByDeptIds(@Param("ids") List<Long> ids);
}
