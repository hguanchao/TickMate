package com.tickmate.platform.biz.system.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.tickmate.common.jdbc.base.IService;
import com.tickmate.platform.api.system.dto.DictDTO;
import com.tickmate.platform.api.system.dto.query.DictQuery;
import com.tickmate.platform.api.system.entity.Dict;
import com.tickmate.platform.api.system.vo.DictVO;
import com.tickmate.platform.api.system.vo.tree.DictTree;

import java.util.List;

/**
 * 数据字典服务接口
 * <p>
 * 提供字典的树形/分页查询、详情、保存与删除能力。
 *
 * @author hguanchao
 */
public interface IDictService extends IService<Dict> {

    /**
     * 字典管理-树形列表
     *
     * @param body 查询条件
     * @return List<DictTree> 树形列表
     */
    List<DictTree> treeList(DictQuery body);

    /**
     * 字典管理-分页列表
     *
     * @param body 查询条件
     * @return IPage<DictVO> 分页列表
     */
    IPage<DictVO> pageList(DictQuery body);

    /**
     * 字典管理-详情信息
     *
     * @param id 字典id
     * @return DictTree 详情信息
     */
    DictTree detail(Long id);

    /**
     * 字典管理-编辑信息
     *
     * @param body 表单数据
     * @return true 成功 || false 失败
     */
    boolean save(DictDTO body);

    /**
     * 字典管理-删除信息
     *
     * @param ids 字典id(支持批量)
     * @return true 成功 || false 失败
     */
    boolean deleted(List<Long> ids);
}
