package com.tickmate.platform.biz.system.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.tickmate.common.jdbc.base.IService;
import com.tickmate.platform.api.system.dto.DeptDTO;
import com.tickmate.platform.api.system.dto.query.DeptQuery;
import com.tickmate.platform.api.system.entity.Dept;
import com.tickmate.platform.api.system.vo.tree.DeptTree;

import java.util.List;

/**
 * 部门管理服务接口
 * <p>
 * 提供部门的分页/树结构查询、详情、保存、删除，以及查询部门及其下级部门id的能力。
 *
 * @author hguanchao
 */
public interface IDeptService extends IService<Dept> {

    /**
     * 部门管理-分页列表
     *
     * @param body 查询条件
     * @return IPage<DeptTree> 分页列表
     */
    IPage<DeptTree> pageList(DeptQuery body);

    /**
     * 部门管理-树结构列表
     *
     * @param body 查询条件
     * @return List<DeptTree> 树结构列表
     */
    List<DeptTree> treeList(DeptQuery body);

    /**
     * 部门管理-详情信息
     *
     * @param id 部门id
     * @return DeptTree 详情信息
     */
    DeptTree detail(Long id);

    /**
     * 部门管理-编辑信息
     *
     * @param body 表单数据
     * @return true 修改成功 || false 修改失败
     */
    boolean save(DeptDTO body);

    /**
     * 部门管理-删除信息
     *
     * @param ids 部门id(支持批量)
     * @return true 删除成功 || false 删除失败
     */
    boolean deleted(List<Long> ids);

    /**
     * 查询部门及各自全部下级部门id，单个部门传单元素集合即可
     *
     * @param deptIds 部门id集合
     * @return 部门id集合，入参为空时返回空集合
     */
    List<Long> selfAndChildIds(List<Long> deptIds);
}
