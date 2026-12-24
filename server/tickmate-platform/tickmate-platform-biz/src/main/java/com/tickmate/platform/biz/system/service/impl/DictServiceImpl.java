package com.tickmate.platform.biz.system.service.impl;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.tickmate.common.core.exception.ServiceException;
import com.tickmate.common.core.utils.BeanUtil;
import com.tickmate.common.core.utils.CollUtil;
import com.tickmate.common.core.utils.ObjUtil;
import com.tickmate.common.core.utils.TreeUtil;
import com.tickmate.common.jdbc.base.ServiceImpl;
import com.tickmate.common.jdbc.provider.Page;
import com.tickmate.platform.api.system.dto.DictDTO;
import com.tickmate.platform.api.system.dto.query.DictQuery;
import com.tickmate.platform.api.system.entity.Dict;
import com.tickmate.platform.api.system.vo.DictVO;
import com.tickmate.platform.api.system.vo.tree.DictTree;
import com.tickmate.platform.biz.system.mapper.DictMapper;
import com.tickmate.platform.biz.system.service.IDictService;
import com.tickmate.platform.biz.system.wrapper.DictWrapper;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 数据字典服务实现
 * <p>
 * 负责字典的树形/分页查询、详情、保存与删除；保存时兜底顶级父节点，删除时同步清理直接子节点。
 *
 * @author hguanchao
 */
@Service
public class DictServiceImpl extends ServiceImpl<DictMapper, Dict> implements IDictService {

    /**
     * 查询字典树形列表
     *
     * @param body 筛选查询条件
     * @return 字典树列表
     */
    @Override
    public List<DictTree> treeList(DictQuery body) {
        List<Dict> list = list(DictWrapper.build().lambda(body));
        List<DictTree> dictList = BeanUtil.copy(list, DictTree.class);
        List<DictTree> treeList = TreeUtil.build(dictList);
        return CollUtil.isNotEmpty(treeList) ? treeList : dictList;
    }

    /**
     * 分页查询字典列表
     *
     * @param body 分页及筛选查询条件
     * @return 字典分页数据
     */
    @Override
    public IPage<DictVO> pageList(DictQuery body) {
        DictWrapper wrapper = DictWrapper.build();
        IPage<Dict> pages = page(Page.create(body), wrapper.lambda(body));
        return wrapper.pageVo(pages);
    }

    /**
     * 查询字典详情
     *
     * @param id 字典id
     * @return 字典详情信息
     */
    @Override
    public DictTree detail(Long id) {
        Dict dict = getById(id);
        if (ObjUtil.isEmpty(dict)) {
            throw new ServiceException("字典不存在");
        }
        return BeanUtil.copy(dict, DictTree.class);
    }

    /**
     * 保存字典（新增或修改），未指定上级节点时归为顶级节点
     *
     * @param body 字典表单数据
     * @return 是否保存成功
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean save(DictDTO body) {
        Dict dict = BeanUtil.copy(body, Dict.class);
        if (ObjUtil.isEmpty(dict.getParentId())) {
            dict.setParentId(0L);
        }
        return saveOrUpdate(dict);
    }

    /**
     * 批量删除字典，并同步删除这些字典的直接下级节点
     *
     * @param ids 待删除的字典id集合
     * @return 是否删除成功
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean deleted(List<Long> ids) {
        if (CollUtil.isEmpty(ids)) {
            throw new ServiceException("请选择要删除的字典");
        }
        boolean isSuccess = removeByIds(ids);
        // 父节点被删除时一并清理其直接子节点，避免残留孤儿数据
        if (isSuccess) {
            remove(Wrappers.<Dict>lambdaQuery().in(Dict::getParentId, ids));
        }
        return isSuccess;
    }
}
