package com.tickmate.platform.biz.system.service;

import com.tickmate.common.jdbc.base.IService;
import com.tickmate.platform.api.system.dto.RoleAuthorize;
import com.tickmate.platform.api.system.entity.RoleDept;

/**
 * 角色部门授权服务接口
 * <p>
 * 维护角色与自定义数据范围部门之间的对应关系，为角色的自定义数据权限提供依据。
 *
 * @author hguanchao
 */
public interface IRoleDeptService extends IService<RoleDept> {

    /**
     * 角色授权部门
     *
     * @param body 参数体
     * @return 是否成功
     */
    boolean authorizeDept(RoleAuthorize<Long, Long> body);
}
