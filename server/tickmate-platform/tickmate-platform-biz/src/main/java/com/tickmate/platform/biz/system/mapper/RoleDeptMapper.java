package com.tickmate.platform.biz.system.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.tickmate.platform.api.system.entity.RoleDept;
import org.apache.ibatis.annotations.Mapper;

/**
 * 角色部门关联数据访问接口
 * <p>
 * 负责角色与自定义数据范围部门关联关系的增删改查。
 *
 * @author hguanchao
 */
@Mapper
public interface RoleDeptMapper extends BaseMapper<RoleDept> {
}
