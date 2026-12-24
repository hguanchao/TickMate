package com.tickmate.platform.biz.system.service.impl;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.tickmate.common.cache.utils.CacheUtil;
import com.tickmate.common.core.exception.ServiceException;
import com.tickmate.common.core.utils.BeanUtil;
import com.tickmate.common.core.utils.CollUtil;
import com.tickmate.common.core.utils.StrUtil;
import com.tickmate.common.jdbc.base.ServiceImpl;
import com.tickmate.common.jdbc.provider.Page;
import com.tickmate.common.security.utils.AuthUtil;
import com.tickmate.platform.api.system.dto.ConfigDTO;
import com.tickmate.platform.api.system.dto.query.ConfigQuery;
import com.tickmate.platform.api.system.entity.Config;
import com.tickmate.platform.api.system.vo.ConfigVO;
import com.tickmate.platform.biz.system.mapper.ConfigMapper;
import com.tickmate.platform.biz.system.service.IConfigService;
import com.tickmate.platform.biz.system.wrapper.ConfigWrapper;
import java.util.List;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 系统配置服务实现
 * <p>
 * 负责配置的分页查询、保存、删除，以及按配置键名缓存读取配置值；配置变更时清空配置缓存。
 *
 * @author hguanchao
 */
@Service
public class ConfigServiceImpl extends ServiceImpl<ConfigMapper, Config> implements IConfigService {
    /** 配置值缓存名称，配置变更时整体清空 */
    private static final String CONFIG_CACHE_NAME = "sys:config";

    /**
     * 分页查询配置列表
     *
     * @param body 分页及筛选查询条件
     * @return 配置分页数据
     */
    @Override
    public IPage<ConfigVO> pageList(ConfigQuery body) {
        ConfigWrapper wrapper = ConfigWrapper.build();
        IPage<Config> pages = page(Page.create(body), wrapper.lambda(body));
        return wrapper.pageVo(pages);
    }

    /**
     * 保存配置（新增或修改），并清空配置缓存
     *
     * @param body 配置表单数据
     * @return 是否保存成功
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    @CacheEvict(cacheNames = CONFIG_CACHE_NAME, allEntries = true)
    public boolean save(ConfigDTO body) {
        return saveOrUpdate(BeanUtil.copy(body, Config.class));
    }

    /**
     * 批量删除配置，并清空配置缓存
     *
     * @param ids 待删除的配置id集合
     * @return 是否删除成功
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    @CacheEvict(cacheNames = CONFIG_CACHE_NAME, allEntries = true)
    public boolean deleted(List<Long> ids) {
        if (CollUtil.isEmpty(ids)) {
            throw new ServiceException("请选择要删除的配置");
        }
        return removeByIds(ids);
    }

    /**
     * 根据配置键名获取配置值，结果按租户缓存，配置不存在时返回 null
     *
     * @param code 配置键名
     * @return 配置值
     */
    @Override
    public String getValue(String code) {
        if (StrUtil.isBlank(code)) {
            return null;
        }
        // 缓存键带上租户前缀，保证不同租户的配置值互不干扰
        String tenantPrefix = StrUtil.toStr(AuthUtil.getTenantId()) + ":";
        return CacheUtil.get(CONFIG_CACHE_NAME, tenantPrefix, code, () -> {
            Config config = lambdaQuery().eq(Config::getCode, code).last("LIMIT 1").one();
            return config == null ? null : config.getValue();
        });
    }
}
