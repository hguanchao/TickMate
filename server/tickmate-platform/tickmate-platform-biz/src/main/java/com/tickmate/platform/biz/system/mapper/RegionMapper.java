package com.tickmate.platform.biz.system.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.tickmate.platform.api.system.dto.query.RegionQuery;
import com.tickmate.platform.api.system.entity.Region;
import com.tickmate.platform.api.system.vo.tree.RegionTree;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 区域数据访问接口
 * <p>
 * 负责区域数据的增删改查，并额外提供按条件懒加载区域列表的查询。
 *
 * @author hguanchao
 */
@Mapper
public interface RegionMapper extends BaseMapper<Region> {

    /**
     * 根据条件查询懒加载列表数据
     *
     * @param condition 查询条件
     * @return 区域列表数据
     */
    List<RegionTree> selectLazyList(@Param("condition") RegionQuery condition);
}
