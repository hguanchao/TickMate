package com.tickmate.platform.biz.system.service;

import com.tickmate.common.jdbc.base.IService;
import com.tickmate.platform.api.system.dto.RegionDTO;
import com.tickmate.platform.api.system.dto.query.RegionQuery;
import com.tickmate.platform.api.system.entity.Region;
import com.tickmate.platform.api.system.vo.tree.RegionTree;

import java.util.List;

/**
 * 区域管理服务接口
 * <p>
 * 提供区域的树结构/懒加载查询、详情、保存与删除能力。
 *
 * @author hguanchao
 */
public interface IRegionService extends IService<Region> {

    /**
     * 区域管理-树结构列表
     *
     * @param body 查询条件
     * @return List<RegionTree> 树结构列表
     */
    List<RegionTree> treeList(RegionQuery body);

    /**
     * 区域管理-懒加载列表
     *
     * @param body 查询条件
     * @return 列表数据
     */
    List<RegionTree> lazyList(RegionQuery body);

    /**
     * 区域管理-详情信息
     *
     * @param id 区域id
     * @return 区域详情
     */
    RegionTree detail(Long id);

    /**
     * 区域管理-编辑信息
     *
     * @param body 表单数据
     * @return true 修改成功 || false 修改失败
     */
    boolean save(RegionDTO body);

    /**
     * 区域管理-删除信息
     *
     * @param ids 区域id(支持批量)
     * @return true 删除成功 || false 删除失败
     */
    boolean deleted(List<Long> ids);
}
