package com.tickmate.platform.biz.system.mapper;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.tickmate.platform.api.system.entity.User;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;


/**
 * 用户数据访问接口
 * <p>
 * 负责用户数据的增删改查，并额外提供按租户编码和账号查询用户的方法。
 *
 * @author hguanchao
 */
@Mapper
public interface UserMapper extends BaseMapper<User> {

    /**
     * 根据租户编码和用户账号查询用户信息
     *
     * @param tenantId 租户编码
     * @param account  用户账号
     * @return {@link User} 用户信息
     */
    @InterceptorIgnore(tenantLine = "true")
    User selectByTenantIdAndUsername(@Param("tenantId") String tenantId, @Param("account") String account);

}
