package com.tickmate.platform.biz.system.wrapper;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.tickmate.common.core.constant.SysConst;
import com.tickmate.common.core.utils.BeanUtil;
import com.tickmate.common.core.utils.ObjUtil;
import com.tickmate.common.core.utils.StrUtil;
import com.tickmate.common.jdbc.base.BaseEntityWrapper;
import com.tickmate.platform.api.system.dto.query.DictQuery;
import com.tickmate.platform.api.system.entity.Dict;
import com.tickmate.platform.api.system.vo.DictVO;

/**
 * 字典实体与视图对象转换器
 * <p>
 * 负责 Dict 实体到 DictVO 的转换，并根据 DictQuery 构造查询条件。
 *
 * @author hguanchao
 */
public class DictWrapper extends BaseEntityWrapper<Dict, DictVO> {
    /**
     * 创建一个新的字典转换器实例
     *
     * @return 字典转换器
     */
    public static DictWrapper build() {
        return new DictWrapper();
    }

    /**
     * 将字典实体转换为视图对象
     *
     * @param entity 字典实体
     * @return 字典视图对象
     */
    @Override
    public DictVO vo(Dict entity) {
        return BeanUtil.copy(entity, DictVO.class);
    }

    /**
     * 根据查询条件构造字典查询包装器
     *
     * @param query 查询条件，按上级id精确匹配（未指定时默认查顶级节点），支持编码、标签模糊匹配
     * @return 按排序号升序、创建时间倒序排列的查询条件
     */
    public LambdaQueryWrapper<Dict> lambda(DictQuery query) {
        Long parentId = query.getParentId();
        String code = query.getCode();
        String label = query.getLabel();
        return Wrappers.<Dict>lambdaQuery()
                // 未传上级id时默认查询顶级字典节点
                .eq(Dict::getParentId, ObjUtil.isNotEmpty(parentId) ? parentId : SysConst.TOP_PARENT_ID)
                .like(StrUtil.isNotBlank(code), Dict::getCode, code)
                .like(StrUtil.isNotBlank(label), Dict::getLabel, label)
                .orderByAsc(Dict::getSort).orderByDesc(Dict::getCreateTime);
    }
}
