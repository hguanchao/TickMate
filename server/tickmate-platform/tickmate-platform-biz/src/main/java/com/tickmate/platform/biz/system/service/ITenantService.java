package com.tickmate.platform.biz.system.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.tickmate.common.jdbc.base.IService;
import com.tickmate.platform.api.system.dto.TenantDTO;
import com.tickmate.platform.api.system.dto.query.TenantQuery;
import com.tickmate.platform.api.system.entity.Tenant;
import com.tickmate.platform.api.system.vo.TenantVO;

import java.util.List;

/**
 * 租户管理服务接口
 * <p>
 * 提供租户的列表/分页查询、保存与删除能力。
 *
 * @author hguanchao
 */
public interface ITenantService extends IService<Tenant> {

    /**
     * 租户管理-列表
     *
     * @param body 查询条件
     * @return List<TenantVO> 列表
     */
    List<TenantVO> list(TenantQuery body);

    /**
     * 租户管理-分页列表
     *
     * @param body 查询条件
     * @return IPage<TenantVO> 分页列表
     */
    IPage<TenantVO> pageList(TenantQuery body);

    /**
     * 租户管理-编辑信息
     *
     * @param body 表单数据
     * @return true 成功 || false 失败
     */
    boolean save(TenantDTO body);

    /**
     * 租户管理-删除信息
     *
     * @param ids 数据id(支持批量)
     * @return true 成功 || false 失败
     */
    boolean deleted(List<Long> ids);
}
