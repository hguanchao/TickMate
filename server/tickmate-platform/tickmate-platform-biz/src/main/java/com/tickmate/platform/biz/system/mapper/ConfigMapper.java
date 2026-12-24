package com.tickmate.platform.biz.system.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.tickmate.platform.api.system.entity.Config;
import org.apache.ibatis.annotations.Mapper;

/**
 * 系统配置数据访问接口
 * <p>
 * 负责系统参数配置数据的增删改查。
 *
 * @author hguanchao
 */
@Mapper
public interface ConfigMapper extends BaseMapper<Config> {
}
