package com.tickmate.platform.biz.system.wrapper;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.tickmate.common.core.utils.BeanUtil;
import com.tickmate.common.core.utils.ObjUtil;
import com.tickmate.common.core.utils.StrUtil;
import com.tickmate.common.jdbc.base.BaseEntityWrapper;
import com.tickmate.platform.api.system.dto.query.MenuQuery;
import com.tickmate.platform.api.system.entity.Menu;
import com.tickmate.platform.api.system.vo.tree.MenuTree;

/**
 * 菜单实体与树节点转换器
 * <p>
 * 负责 Menu 实体到 MenuTree 的转换，并根据 MenuQuery 构造查询条件。
 *
 * @author hguanchao
 */
public class MenuWrapper extends BaseEntityWrapper<Menu, MenuTree> {
    /**
     * 创建一个新的菜单转换器实例
     *
     * @return 菜单转换器
     */
    public static MenuWrapper build() {
        return new MenuWrapper();
    }

    /**
     * 将菜单实体转换为菜单树节点
     *
     * @param entity 菜单实体
     * @return 菜单树节点
     */
    @Override
    public MenuTree vo(Menu entity) {
        return BeanUtil.copy(entity, MenuTree.class);
    }

    /**
     * 根据查询条件构造菜单查询包装器
     *
     * @param query 查询条件，支持按租户id、名称、类型、状态筛选
     * @return 按排序号升序、创建时间倒序排列的查询条件
     */
    public LambdaQueryWrapper<Menu> lambda(MenuQuery query) {
        String tenantId = query.getTenantId();
        String name = query.getName();
        Integer type = query.getType();
        Integer status = query.getStatus();
        return Wrappers.<Menu>lambdaQuery()
                .eq(StrUtil.isNotBlank(tenantId), Menu::getTenantId, tenantId)
                .like(StrUtil.isNotBlank(name), Menu::getName, name)
                .eq(ObjUtil.isNotEmpty(type), Menu::getType, type)
                .eq(ObjUtil.isNotEmpty(status), Menu::getStatus, status)
                .orderByAsc(Menu::getSort).orderByDesc(Menu::getCreateTime);
    }
}
