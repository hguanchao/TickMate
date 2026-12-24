package com.tickmate.platform.biz.system.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.tickmate.common.core.exception.ServiceException;
import com.tickmate.common.core.utils.BeanUtil;
import com.tickmate.common.core.utils.CollUtil;
import com.tickmate.common.core.utils.ObjUtil;
import com.tickmate.common.core.utils.TreeUtil;
import com.tickmate.common.jdbc.base.ServiceImpl;
import com.tickmate.platform.api.system.dto.RegionDTO;
import com.tickmate.platform.api.system.dto.query.RegionQuery;
import com.tickmate.platform.api.system.entity.Region;
import com.tickmate.platform.api.system.vo.tree.RegionTree;
import com.tickmate.platform.biz.system.mapper.RegionMapper;
import com.tickmate.platform.biz.system.service.IRegionService;
import com.tickmate.platform.biz.system.wrapper.RegionWrapper;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 区域管理服务实现
 * <p>
 * 负责区域的树结构/懒加载查询、详情、保存与删除；保存时校验上级区域存在，删除时级联清理直接下级区域。
 *
 * @author hguanchao
 */
@Service
public class RegionServiceImpl extends ServiceImpl<RegionMapper, Region> implements IRegionService {

    /**
     * 查询区域树结构列表
     *
     * @param body 筛选查询条件
     * @return 区域树列表
     */
    @Override
    public List<RegionTree> treeList(RegionQuery body) {
        List<Region> list = list(RegionWrapper.build().lambda(body));
        List<RegionTree> regionList = BeanUtil.copy(list, RegionTree.class);
        List<RegionTree> treeList = TreeUtil.build(regionList);
        return CollUtil.isNotEmpty(treeList) ? treeList : regionList;
    }

    /**
     * 按上级节点懒加载区域列表
     *
     * @param body 懒加载查询条件
     * @return 当前层级的区域列表
     */
    @Override
    public List<RegionTree> lazyList(RegionQuery body) {
        return baseMapper.selectLazyList(body);
    }

    /**
     * 查询区域详情
     *
     * @param id 区域id
     * @return 区域详情信息
     */
    @Override
    public RegionTree detail(Long id) {
        Region region = getById(id);
        if (ObjUtil.isEmpty(region)) {
            throw new ServiceException("区域不存在");
        }
        return BeanUtil.copy(region, RegionTree.class);
    }

    /**
     * 保存区域（新增或修改），非根节点时校验上级区域必须存在
     *
     * @param body 区域表单数据
     * @return 是否保存成功
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean save(RegionDTO body) {
        Region region = BeanUtil.copy(body, Region.class);
        if (!TreeUtil.isRoot(region.getParentId())) {
            if (ObjUtil.isEmpty(getById(region.getParentId()))) {
                throw new ServiceException("上级区域不存在");
            }
        }
        return saveOrUpdate(region);
    }

    /**
     * 批量删除区域，并同步删除这些区域的直接下级
     *
     * @param ids 待删除的区域id集合
     * @return 是否删除成功
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean deleted(List<Long> ids) {
        if (CollUtil.isEmpty(ids)) {
            throw new ServiceException("请选择要删除的区域");
        }
        boolean isSuccess = removeByIds(ids);
        if (isSuccess) {
            // 父区域被删除时一并清理其直接子区域
            remove(Wrappers.<Region>lambdaQuery().in(Region::getParentId, ids));
        }
        return isSuccess;
    }
}
