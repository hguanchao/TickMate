package com.tickmate.platform.biz.system.wrapper;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.tickmate.common.core.utils.BeanUtil;
import com.tickmate.common.core.utils.ObjUtil;
import com.tickmate.common.core.utils.StrUtil;
import com.tickmate.common.jdbc.base.BaseEntityWrapper;
import com.tickmate.platform.api.system.dto.query.DeptQuery;
import com.tickmate.platform.api.system.entity.Dept;
import com.tickmate.platform.api.system.vo.tree.DeptTree;

/**
 * 部门实体与树节点转换器
 * <p>
 * 负责 Dept 实体到 DeptTree 的转换，并根据 DeptQuery 构造查询条件。
 *
 * @author hguanchao
 */
public class DeptWrapper extends BaseEntityWrapper<Dept, DeptTree> {
    /**
     * 创建一个新的部门转换器实例
     *
     * @return 部门转换器
     */
    public static DeptWrapper build() {
        return new DeptWrapper();
    }

    /**
     * 将部门实体转换为部门树节点
     *
     * @param entity 部门实体
     * @return 部门树节点
     */
    @Override
    public DeptTree vo(Dept entity) {
        return BeanUtil.copy(entity, DeptTree.class);
    }

    /**
     * 根据查询条件构造部门查询包装器
     *
     * @param query 查询条件，支持按租户id、名称、状态筛选
     * @return 按排序号升序、创建时间倒序排列的查询条件
     */
    public LambdaQueryWrapper<Dept> lambda(DeptQuery query) {
        String tenantId = query.getTenantId();
        String name = query.getName();
        Integer status = query.getStatus();
        return Wrappers.<Dept>lambdaQuery()
                .eq(StrUtil.isNotBlank(tenantId), Dept::getTenantId, tenantId)
                .like(StrUtil.isNotBlank(name), Dept::getName, name)
                .eq(ObjUtil.isNotEmpty(status), Dept::getStatus, status)
                .orderByAsc(Dept::getSort).orderByDesc(Dept::getCreateTime);
    }
}
