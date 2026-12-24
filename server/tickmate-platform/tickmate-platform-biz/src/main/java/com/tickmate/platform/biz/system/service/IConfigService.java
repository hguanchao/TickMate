package com.tickmate.platform.biz.system.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.tickmate.common.jdbc.base.IService;
import com.tickmate.platform.api.system.dto.ConfigDTO;
import com.tickmate.platform.api.system.dto.query.ConfigQuery;
import com.tickmate.platform.api.system.entity.Config;
import com.tickmate.platform.api.system.vo.ConfigVO;

import java.util.List;

/**
 * 系统配置服务接口
 * <p>
 * 提供系统参数配置的分页查询、保存、删除，以及按配置键名读取配置值的能力。
 *
 * @author hguanchao
 */
public interface IConfigService extends IService<Config> {

    /**
     * 配置管理-分页列表
     *
     * @param body 查询条件
     * @return IPage<ConfigVO> 分页列表
     */
    IPage<ConfigVO> pageList(ConfigQuery body);

    /**
     * 配置管理-编辑信息
     *
     * @param body 表单数据
     * @return true 成功 || false 失败
     */
    boolean save(ConfigDTO body);

    /**
     * 配置管理-删除信息
     *
     * @param ids 数据id(支持批量)
     * @return true 成功 || false 失败
     */
    boolean deleted(List<Long> ids);

    /**
     * 根据配置键名获取配置值
     *
     * @param code 配置键名
     * @return 配置值
     */
    String getValue(String code);
}
