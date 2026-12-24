package com.tickmate.platform.biz.system.wrapper;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.tickmate.common.core.utils.BeanUtil;
import com.tickmate.common.core.utils.ObjUtil;
import com.tickmate.common.core.utils.StrUtil;
import com.tickmate.common.jdbc.base.BaseEntityWrapper;
import com.tickmate.platform.api.system.dto.query.ConfigQuery;
import com.tickmate.platform.api.system.entity.Config;
import com.tickmate.platform.api.system.vo.ConfigVO;

/**
 * 配置实体与视图对象转换器
 * <p>
 * 负责 Config 实体到 ConfigVO 的转换，并根据 ConfigQuery 构造查询条件。
 *
 * @author hguanchao
 */
public class ConfigWrapper extends BaseEntityWrapper<Config, ConfigVO> {
    /**
     * 创建一个新的配置转换器实例
     *
     * @return 配置转换器
     */
    public static ConfigWrapper build() {
        return new ConfigWrapper();
    }

    /**
     * 将配置实体转换为视图对象
     *
     * @param entity 配置实体
     * @return 配置视图对象
     */
    @Override
    public ConfigVO vo(Config entity) {
        return BeanUtil.copy(entity, ConfigVO.class);
    }

    /**
     * 根据查询条件构造配置查询包装器
     *
     * @param query 查询条件，支持按名称、编码模糊匹配及是否内置精确匹配
     * @return 按创建时间倒序排列的查询条件
     */
    public LambdaQueryWrapper<Config> lambda(ConfigQuery query) {
        String name = query.getName();
        String code = query.getCode();
        Integer isInternal = query.getIsInternal();
        return Wrappers.<Config>lambdaQuery()
                .like(StrUtil.isNotBlank(name), Config::getName, name)
                .like(StrUtil.isNotBlank(code), Config::getCode, code)
                .eq(ObjUtil.isNotEmpty(isInternal), Config::getIsInternal, isInternal)
                .orderByDesc(Config::getCreateTime);
    }
}
