package com.tickmate.platform.biz.system.service.impl;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.tickmate.common.core.constant.IntConst;
import com.tickmate.common.core.utils.ObjUtil;
import com.tickmate.platform.biz.system.wrapper.PostWrapper;
import com.tickmate.common.core.exception.ServiceException;
import com.tickmate.common.core.utils.BeanUtil;
import com.tickmate.common.core.utils.CollUtil;
import com.tickmate.common.jdbc.base.ServiceImpl;
import com.tickmate.common.jdbc.provider.Page;
import com.tickmate.platform.api.system.dto.PostDTO;
import com.tickmate.platform.api.system.dto.query.PostQuery;
import com.tickmate.platform.api.system.entity.Post;
import com.tickmate.platform.api.system.vo.PostVO;
import com.tickmate.platform.biz.system.mapper.PostMapper;
import com.tickmate.platform.biz.system.service.IPostService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * 岗位管理服务实现
 * <p>
 * 负责岗位的分页查询、保存与删除；保存时校验编码唯一，删除时校验是否存在关联用户。
 *
 * @author hguanchao
 */
@Service
public class PostServiceImpl extends ServiceImpl<PostMapper, Post> implements IPostService {

    /**
     * 分页查询岗位列表
     *
     * @param body 分页及筛选查询条件
     * @return 岗位分页数据
     */
    @Override
    public IPage<PostVO> pageList(PostQuery body) {
        PostWrapper wrapper = PostWrapper.build();
        IPage<Post> pages = page(Page.create(body), wrapper.lambda(body));
        return wrapper.pageVo(pages);
    }

    /**
     * 保存岗位（新增或修改），岗位编码不能重复
     *
     * @param body 岗位表单数据
     * @return 是否保存成功
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean save(PostDTO body) {
        Post post = BeanUtil.copy(body, Post.class);
        // 校验岗位编码唯一，修改时排除自身
        long count = count(Wrappers.<Post>lambdaQuery()
                           .eq(Post::getCode, post.getCode())
                           .ne(ObjUtil.isNotEmpty(post.getId()), Post::getId, post.getId()));
        if (count > IntConst.ZERO) {
            throw new ServiceException("岗位编码[" + post.getCode() + "]已存在");
        }
        return saveOrUpdate(post);
    }

    /**
     * 批量删除岗位，存在关联用户时拒绝删除
     *
     * @param ids 待删除的岗位id集合
     * @return 是否删除成功
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean deleted(List<Long> ids) {
        if (CollUtil.isEmpty(ids)) {
            throw new ServiceException("请选择要删除的岗位");
        }
        // 拦住已挂用户的岗位，删除后用户归属会悬空
        long userCount = baseMapper.selectUserCountByIds(ids);
        if (userCount > IntConst.ZERO) {
            throw new ServiceException("岗位下存在用户，请先调整用户所在岗位");
        }
        return removeByIds(ids);
    }
}
