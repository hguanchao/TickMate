package com.tickmate.platform.biz.system.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.tickmate.platform.api.system.entity.Post;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 岗位数据访问接口
 * <p>
 * 负责岗位数据的增删改查，并额外提供岗位关联用户数量统计。
 *
 * @author hguanchao
 */
@Mapper
public interface PostMapper extends BaseMapper<Post> {

    /**
     * 统计关联这些岗位的用户数量
     *
     * @param ids 岗位id集合
     * @return 用户数量
     */
    long selectUserCountByIds(@Param("ids") List<Long> ids);
}
