package com.tickmate.platform.biz.system.wrapper;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.tickmate.common.core.utils.BeanUtil;
import com.tickmate.common.core.utils.ObjUtil;
import com.tickmate.common.core.utils.StrUtil;
import com.tickmate.common.jdbc.base.BaseEntityWrapper;
import com.tickmate.platform.api.system.dto.query.RoleQuery;
import com.tickmate.platform.api.system.entity.Role;
import com.tickmate.platform.api.system.vo.RoleVO;

/**
 * 角色实体与视图对象转换器
 * <p>
 * 负责 Role 实体到 RoleVO 的转换，并根据 RoleQuery 构造查询条件。
 *
 * @author hguanchao
 */
public class RoleWrapper extends BaseEntityWrapper<Role, RoleVO> {
    /**
     * 创建一个新的角色转换器实例
     *
     * @return 角色转换器
     */
    public static RoleWrapper build() {
        return new RoleWrapper();
    }

    /**
     * 将角色实体转换为视图对象
     *
     * @param entity 角色实体
     * @return 角色视图对象
     */
    @Override
    public RoleVO vo(Role entity) {
        return BeanUtil.copy(entity, RoleVO.class);
    }

    /**
     * 根据查询条件构造角色查询包装器
     *
     * @param query 查询条件，支持按租户id、编码、名称、状态筛选
     * @return 按排序号升序、创建时间倒序排列的查询条件
     */
    public LambdaQueryWrapper<Role> lambda(RoleQuery query) {
        String tenantId = query.getTenantId();
        String code = query.getCode();
        String name = query.getName();
        Integer status = query.getStatus();
        return Wrappers.<Role>lambdaQuery()
                .eq(StrUtil.isNotBlank(tenantId), Role::getTenantId, tenantId)
                .like(StrUtil.isNotBlank(code), Role::getCode, code)
                .like(StrUtil.isNotBlank(name), Role::getName, name)
                .eq(ObjUtil.isNotEmpty(status), Role::getStatus, status)
                .orderByAsc(Role::getSort).orderByDesc(Role::getCreateTime);
    }
}
