package com.tickmate.platform.biz.system.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.tickmate.platform.api.system.entity.Menu;
import org.apache.ibatis.annotations.Mapper;

/**
 * 菜单数据访问接口
 * <p>
 * 负责菜单数据的增删改查。
 *
 * @author hguanchao
 */
@Mapper
public interface MenuMapper extends BaseMapper<Menu> {
}
