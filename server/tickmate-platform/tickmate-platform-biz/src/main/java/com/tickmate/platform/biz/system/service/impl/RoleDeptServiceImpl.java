package com.tickmate.platform.biz.system.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.tickmate.common.core.exception.AuthException;
import com.tickmate.common.core.exception.ServiceException;
import com.tickmate.common.core.http.HttpStatus;
import com.tickmate.common.core.utils.CollUtil;
import com.tickmate.common.jdbc.base.ServiceImpl;
import com.tickmate.common.security.utils.AuthUtil;
import com.tickmate.platform.api.system.dto.RoleAuthorize;
import com.tickmate.platform.api.system.entity.RoleDept;
import com.tickmate.platform.biz.system.mapper.RoleDeptMapper;
import com.tickmate.platform.biz.system.service.IRoleDeptService;
import java.util.ArrayList;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 角色部门授权服务实现
 * <p>
 * 仅允许超级管理员操作，按「先清空后重建」的方式维护角色与自定义数据范围部门的授权关系。
 *
 * @author hguanchao
 */
@Service
public class RoleDeptServiceImpl extends ServiceImpl<RoleDeptMapper, RoleDept> implements IRoleDeptService {

    /**
     * 给角色授权自定义数据范围的部门
     *
     * @param body 授权参数体，authorizedIds 为角色id集合，authorizeIds 为部门id集合
     * @return 是否授权成功
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean authorizeDept(RoleAuthorize<Long, Long> body) {
        // 数据范围决定数据可见边界，仅超管可以调整
        if (!AuthUtil.isSuper()) {
            throw new AuthException(HttpStatus.FORBIDDEN);
        }
        List<Long> roleIds = body.getAuthorizedIds();
        List<Long> deptIds = body.getAuthorizeIds();
        if (CollUtil.isEmpty(roleIds)) {
            throw new ServiceException("请选择要授权的角色");
        }
        // 先清空再按新集合重建，空部门集合表示撤销该角色的全部部门授权
        remove(Wrappers.<RoleDept>lambdaQuery().in(RoleDept::getRoleId, roleIds));
        if (CollUtil.isEmpty(deptIds)) {
            return true;
        }
        // 角色集合与部门集合做笛卡尔积，逐个建立授权关系
        List<RoleDept> roleDeptList = new ArrayList<>();
        deptIds.forEach(deptId -> roleIds.forEach(roleId -> roleDeptList.add(new RoleDept(roleId, deptId))));
        return saveBatch(roleDeptList);
    }
}
