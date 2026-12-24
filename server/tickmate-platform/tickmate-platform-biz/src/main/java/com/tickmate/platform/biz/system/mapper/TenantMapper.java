package com.tickmate.platform.biz.system.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.tickmate.platform.api.system.dto.query.TenantQuery;
import com.tickmate.platform.api.system.entity.Tenant;
import com.tickmate.platform.api.system.vo.TenantVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * 租户数据访问接口
 * <p>
 * 负责租户数据的增删改查，并额外提供租户分页列表查询。
 *
 * @author hguanchao
 */
@Mapper
public interface TenantMapper extends BaseMapper<Tenant> {

    /**
     * 根据查询条件获取租户分页列表
     *
     * @param page      分页对象
     * @param condition 查询条件
     * @return Page<Tenant> 租户分页列表
     */
    IPage<TenantVO> selectPageList(IPage<Tenant> page, @Param("condition") TenantQuery condition);
}
