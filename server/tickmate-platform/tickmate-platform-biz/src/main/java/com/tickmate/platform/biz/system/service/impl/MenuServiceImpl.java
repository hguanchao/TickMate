package com.tickmate.platform.biz.system.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.tickmate.common.core.exception.ServiceException;
import com.tickmate.common.core.utils.BeanUtil;
import com.tickmate.common.core.utils.CollUtil;
import com.tickmate.common.core.utils.ObjUtil;
import com.tickmate.common.core.utils.TreeUtil;
import com.tickmate.common.jdbc.base.ServiceImpl;
import com.tickmate.platform.api.system.dto.MenuDTO;
import com.tickmate.platform.api.system.dto.query.MenuQuery;
import com.tickmate.platform.api.system.entity.Menu;
import com.tickmate.platform.api.system.enums.MenuTypeEnum;
import com.tickmate.platform.api.system.vo.tree.MenuTree;
import com.tickmate.platform.biz.system.mapper.MenuMapper;
import com.tickmate.platform.biz.system.service.IMenuService;
import com.tickmate.platform.biz.system.wrapper.MenuWrapper;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import static com.tickmate.common.core.constant.SysConst.TOP_PARENT_ID;

/**
 * 菜单管理服务实现
 * <p>
 * 负责菜单树查询、保存与删除；保存时校验菜单类型与上下级环路，变更后清空用户权限缓存。
 *
 * @author hguanchao
 */
@Service
public class MenuServiceImpl extends ServiceImpl<MenuMapper, Menu> implements IMenuService {

    /**
     * 查询菜单树形列表
     *
     * @param body 筛选查询条件
     * @return 菜单树列表
     */
    @Override
    public List<MenuTree> treeList(MenuQuery body) {
        List<Menu> list = list(MenuWrapper.build().lambda(body));
        List<MenuTree> menuList = BeanUtil.copy(list, MenuTree.class);
        List<MenuTree> treeList = TreeUtil.build(menuList);
        return CollUtil.isNotEmpty(treeList) ? treeList : menuList;
    }

    /**
     * 保存菜单（新增或修改），校验菜单类型、上级菜单是否存在以及是否形成环路
     *
     * @param body 菜单表单数据
     * @return 是否保存成功
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    @CacheEvict(cacheNames = "user:permissions", allEntries = true)
    public boolean save(MenuDTO body) {
        // 校验菜单类型是已定义的枚举值，否则脏值会进菜单树
        if (!MenuTypeEnum.contains(body.getType())) {
            throw new ServiceException("菜单类型仅支持目录、菜单、按钮");
        }
        Long id = body.getId();
        Long parentId = body.getParentId();
        Menu menu = BeanUtil.copy(body, Menu.class);
        // 根菜单把 parentId 归一为 0，0 不是真实菜单id不能拿去查库
        if (TreeUtil.isRoot(parentId)) {
            menu.setParentId(TOP_PARENT_ID);
        } else {
            Menu parent = getById(parentId);
            if (ObjUtil.isEmpty(parent)) {
                throw new ServiceException("上级菜单不存在");
            }
            // 菜单没有路径字段，一次取出全部 id→parentId 后沿父链上溯判环
            if (ObjUtil.isNotEmpty(id)) {
                Map<Long, Long> parents = new HashMap<>();
                for (Menu item : list(Wrappers.<Menu>lambdaQuery().select(Menu::getId, Menu::getParentId))) {
                    parents.put(item.getId(), item.getParentId());
                }
                Set<Long> visited = new HashSet<>();
                Long cursor = parentId;
                while (!TreeUtil.isRoot(cursor)) {
                    if (ObjUtil.equals(cursor, id)) {
                        throw new ServiceException("上级菜单不能是自身或自身的下级");
                    }
                    // 走到已访问节点说明库里已有环，停止上溯避免死循环
                    if (!visited.add(cursor)) {
                        break;
                    }
                    cursor = parents.get(cursor);
                }
            }
        }
        return saveOrUpdate(menu);
    }

    /**
     * 批量删除菜单，并同步删除这些菜单的直接下级
     *
     * @param ids 待删除的菜单id集合
     * @return 是否删除成功
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    @CacheEvict(cacheNames = "user:permissions", allEntries = true)
    public boolean deleted(List<Long> ids) {
        if (CollUtil.isEmpty(ids)) {
            throw new ServiceException("请选择要删除的菜单");
        }
        boolean isSuccess = removeByIds(ids);
        if (isSuccess) {
            // 父菜单被删除时一并清理其直接子菜单，避免残留孤儿菜单
            remove(Wrappers.<Menu>lambdaQuery().in(Menu::getParentId, ids));
        }
        return isSuccess;
    }
}
