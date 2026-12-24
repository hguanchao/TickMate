package com.tickmate.platform.biz.system.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.tickmate.platform.api.system.entity.Dict;
import org.apache.ibatis.annotations.Mapper;

/**
 * 字典数据访问接口
 * <p>
 * 负责字典数据的增删改查。
 *
 * @author hguanchao
 */
@Mapper
public interface DictMapper extends BaseMapper<Dict> {
}
