package com.tickmate.platform.biz.system.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.tickmate.platform.api.system.entity.Role;
import org.apache.ibatis.annotations.Mapper;

/**
 * 角色数据访问接口
 * <p>
 * 负责角色数据的增删改查。
 *
 * @author hguanchao
 */
@Mapper
public interface RoleMapper extends BaseMapper<Role> {
}
