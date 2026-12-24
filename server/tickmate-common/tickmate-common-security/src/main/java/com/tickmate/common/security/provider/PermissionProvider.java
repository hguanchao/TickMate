package com.tickmate.common.security.provider;

import com.tickmate.common.security.model.AuthPerm;
import java.util.List;

/**
 * 用户权限加载扩展点
 *
 * @author hguanchao
 */
public interface PermissionProvider {

    /**
     * 获取用户权限列表
     *
     * @param userId 用户id
     * @return 权限列表
     */
    List<AuthPerm> userPermissions(Long userId);
}
