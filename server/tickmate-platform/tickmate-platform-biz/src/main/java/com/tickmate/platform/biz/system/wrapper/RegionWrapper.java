package com.tickmate.platform.biz.system.wrapper;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.tickmate.common.core.utils.BeanUtil;
import com.tickmate.common.core.utils.ObjUtil;
import com.tickmate.common.core.utils.StrUtil;
import com.tickmate.common.jdbc.base.BaseEntityWrapper;
import com.tickmate.platform.api.system.dto.query.RegionQuery;
import com.tickmate.platform.api.system.entity.Region;
import com.tickmate.platform.api.system.vo.tree.RegionTree;

/**
 * 区域实体与树节点转换器
 * <p>
 * 负责 Region 实体到 RegionTree 的转换，并根据 RegionQuery 构造查询条件。
 *
 * @author hguanchao
 */
public class RegionWrapper extends BaseEntityWrapper<Region, RegionTree> {
    /**
     * 创建一个新的区域转换器实例
     *
     * @return 区域转换器
     */
    public static RegionWrapper build() {
        return new RegionWrapper();
    }

    /**
     * 将区域实体转换为区域树节点
     *
     * @param entity 区域实体
     * @return 区域树节点
     */
    @Override
    public RegionTree vo(Region entity) {
        return BeanUtil.copy(entity, RegionTree.class);
    }

    /**
     * 根据查询条件构造区域查询包装器
     *
     * @param query 查询条件，支持按上级id、名称、状态筛选
     * @return 按排序号升序、创建时间倒序排列的查询条件
     */
    public LambdaQueryWrapper<Region> lambda(RegionQuery query) {
        Long parentId = query.getParentId();
        String name = query.getName();
        Integer status = query.getStatus();
        return Wrappers.<Region>lambdaQuery()
                .eq(ObjUtil.isNotEmpty(parentId), Region::getParentId, parentId)
                .like(StrUtil.isNotBlank(name), Region::getName, name)
                .eq(ObjUtil.isNotEmpty(status), Region::getStatus, status)
                .orderByAsc(Region::getSort).orderByDesc(Region::getCreateTime);
    }
}
