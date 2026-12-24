package com.tickmate.platform.biz.system.mapper;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.tickmate.platform.api.system.entity.Role;
import com.tickmate.platform.api.system.entity.UserRole;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 用户角色关联数据访问接口
 * <p>
 * 负责用户与角色关联关系的增删改查，并额外提供角色/用户角色批量查询以及用户超管标记更新。
 *
 * @author hguanchao
 */
@Mapper
public interface UserRoleMapper extends BaseMapper<UserRole> {

    /**
     * 查询角色列表
     * 注：支持批量查询，角色id按逗号拼接
     *
     * @param roleIds 角色id
     * @return List
     */
    List<Role> selectRoleListByRoleIds(@Param("roleIds") String roleIds);

    /**
     * 查询用户授权的角色列表
     * 注：支持批量查询，用户id按逗号拼接
     *
     * @param userIds 用户id
     * @return List
     */
    @InterceptorIgnore(tenantLine = "true")
    List<Role> selectUserRoleListByUserIds(@Param("userIds") String userIds);

    /**
     * 根据用户id更新用户为超级管理员
     *
     * @param userIds 用户id(支持批量更新)
     * @param isSuper 是否超管
     * @return int 更新条数
     */
    int updateSuperUserByUserIds(@Param("userIds") List<Long> userIds, @Param("isSuper") Integer isSuper);
}
