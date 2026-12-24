package com.tickmate.platform.biz.system.service.impl;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.tickmate.common.core.exception.ServiceException;
import com.tickmate.common.core.utils.BeanUtil;
import com.tickmate.common.core.utils.CollUtil;
import com.tickmate.common.jdbc.base.ServiceImpl;
import com.tickmate.common.jdbc.provider.Page;
import com.tickmate.platform.api.system.dto.TenantDTO;
import com.tickmate.platform.api.system.dto.query.TenantQuery;
import com.tickmate.platform.api.system.entity.Tenant;
import com.tickmate.platform.api.system.vo.TenantVO;
import com.tickmate.platform.biz.system.mapper.TenantMapper;
import com.tickmate.platform.biz.system.service.ITenantService;
import com.tickmate.platform.biz.system.wrapper.TenantWrapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * 租户管理服务实现
 * <p>
 * 提供租户的列表查询、分页查询、保存与删除。
 *
 * @author hguanchao
 */
@Service
public class TenantServiceImpl extends ServiceImpl<TenantMapper, Tenant> implements ITenantService {

    /**
     * 查询租户列表（不分页）
     *
     * @param body 筛选查询条件
     * @return 租户列表
     */
    @Override
    public List<TenantVO> list(TenantQuery body) {
        List<Tenant> dataList = list(TenantWrapper.build().lambda(body));
        return BeanUtil.copy(dataList, TenantVO.class);
    }

    /**
     * 分页查询租户列表
     *
     * @param body 分页及筛选查询条件
     * @return 租户分页数据
     */
    @Override
    public IPage<TenantVO> pageList(TenantQuery body) {
        return baseMapper.selectPageList(Page.create(body), body);
    }

    /**
     * 保存租户（新增或修改）
     *
     * @param body 租户表单数据
     * @return 是否保存成功
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean save(TenantDTO body) {
        return saveOrUpdate(BeanUtil.copy(body, Tenant.class));
    }

    /**
     * 批量删除租户
     *
     * @param ids 待删除的租户id集合
     * @return 是否删除成功
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean deleted(List<Long> ids) {
        if (CollUtil.isEmpty(ids)) {
            throw new ServiceException("请选择要删除的租户信息");
        }
        return removeByIds(ids);
    }
}
