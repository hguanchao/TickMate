package com.tickmate.platform.biz.system.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.tickmate.platform.api.system.entity.Menu;
import com.tickmate.platform.api.system.entity.RoleMenu;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 角色菜单关联数据访问接口
 * <p>
 * 负责角色与菜单授权关系的增删改查，并额外提供按角色id查询已授权菜单。
 *
 * @author hguanchao
 */
@Mapper
public interface RoleMenuMapper extends BaseMapper<RoleMenu> {

    /**
     * 查询角色授权的菜单列表
     * 注：支持批量查询，角色id按逗号拼接
     *
     * @param roleIds 角色id
     * @return List
     */
    List<Menu> selectRoleMenuListByRoleId(@Param("roleIds") String roleIds);
}
