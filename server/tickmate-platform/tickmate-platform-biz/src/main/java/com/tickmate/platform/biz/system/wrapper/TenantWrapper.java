package com.tickmate.platform.biz.system.wrapper;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.tickmate.common.core.constant.IntConst;
import com.tickmate.common.core.utils.BeanUtil;
import com.tickmate.common.core.utils.ObjUtil;
import com.tickmate.common.core.utils.StrUtil;
import com.tickmate.common.jdbc.base.BaseEntityWrapper;
import com.tickmate.platform.api.system.dto.query.TenantQuery;
import com.tickmate.platform.api.system.entity.Tenant;
import com.tickmate.platform.api.system.vo.TenantVO;

import java.util.Date;

/**
 * 租户实体与视图对象转换器
 * <p>
 * 负责 Tenant 实体到 TenantVO 的转换，并根据 TenantQuery 构造查询条件。
 *
 * @author hguanchao
 */
public class TenantWrapper extends BaseEntityWrapper<Tenant, TenantVO> {
    /**
     * 创建一个新的租户转换器实例
     *
     * @return 租户转换器
     */
    public static TenantWrapper build() {
        return new TenantWrapper();
    }


    /**
     * 将租户实体转换为视图对象
     *
     * @param entity 租户实体
     * @return 租户视图对象
     */
    @Override
    public TenantVO vo(Tenant entity) {
        return BeanUtil.copy(entity, TenantVO.class);
    }

    /**
     * 根据查询条件构造租户查询包装器
     *
     * @param query 查询条件，支持按编码、名称模糊匹配，状态精确匹配以及创建时间区间过滤
     * @return 按编码升序、创建时间倒序排列的查询条件
     */
    public LambdaQueryWrapper<Tenant> lambda(TenantQuery query) {
        LambdaQueryWrapper<Tenant> queryWrapper = Wrappers.<Tenant>lambdaQuery();
        String code = query.getCode();
        queryWrapper.like(StrUtil.isNotBlank(code), Tenant::getCode, code);
        String name = query.getName();
        queryWrapper.like(StrUtil.isNotBlank(name), Tenant::getName, name);
        Integer status = query.getStatus();
        queryWrapper.eq(ObjUtil.isNotEmpty(status), Tenant::getStatus, status);
        Date[] createTime = query.getCreateTime();
        // 创建时间区间需要起止两个值都齐全才拼接 between 条件
        if (createTime != null && createTime.length >= IntConst.TWO) {
            queryWrapper.between(Tenant::getCreateTime, createTime[IntConst.ZERO], createTime[IntConst.ONE]);
        }
        queryWrapper.orderByAsc(Tenant::getCode).orderByDesc(Tenant::getCreateTime);
        return queryWrapper;
    }
}
