package com.tickmate.platform.biz.system.wrapper;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.tickmate.common.core.utils.BeanUtil;
import com.tickmate.common.core.utils.ObjUtil;
import com.tickmate.common.core.utils.StrUtil;
import com.tickmate.common.jdbc.base.BaseEntityWrapper;
import com.tickmate.platform.api.system.dto.query.PostQuery;
import com.tickmate.platform.api.system.entity.Post;
import com.tickmate.platform.api.system.vo.PostVO;

/**
 * 岗位实体与视图对象转换器
 * <p>
 * 负责 Post 实体到 PostVO 的转换，并根据 PostQuery 构造查询条件。
 *
 * @author hguanchao
 */
public class PostWrapper extends BaseEntityWrapper<Post, PostVO> {
    /**
     * 创建一个新的岗位转换器实例
     *
     * @return 岗位转换器
     */
    public static PostWrapper build() {
        return new PostWrapper();
    }

    /**
     * 将岗位实体转换为视图对象
     *
     * @param entity 岗位实体
     * @return 岗位视图对象
     */
    @Override
    public PostVO vo(Post entity) {
        return BeanUtil.copy(entity, PostVO.class);
    }

    /**
     * 根据查询条件构造岗位查询包装器
     *
     * @param query 查询条件，支持按租户id、编码、名称、状态筛选
     * @return 按排序号升序、创建时间倒序排列的查询条件
     */
    public LambdaQueryWrapper<Post> lambda(PostQuery query) {
        String tenantId = query.getTenantId();
        String code = query.getCode();
        String name = query.getName();
        Integer status = query.getStatus();
        return Wrappers.<Post>lambdaQuery()
                .eq(StrUtil.isNotBlank(tenantId), Post::getTenantId, tenantId)
                .like(StrUtil.isNotBlank(code), Post::getCode, code)
                .like(StrUtil.isNotBlank(name), Post::getName, name)
                .like(ObjUtil.isNotEmpty(status), Post::getStatus, status)
                .orderByAsc(Post::getSort).orderByDesc(Post::getCreateTime);
    }
}
