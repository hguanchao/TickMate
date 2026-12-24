package com.tickmate.platform.biz.system.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.tickmate.common.jdbc.base.IService;
import com.tickmate.platform.api.system.dto.PostDTO;
import com.tickmate.platform.api.system.dto.query.PostQuery;
import com.tickmate.platform.api.system.entity.Post;
import com.tickmate.platform.api.system.vo.PostVO;

import java.util.List;

/**
 * 岗位管理服务接口
 * <p>
 * 提供岗位的分页查询、保存与删除能力。
 *
 * @author hguanchao
 */
public interface IPostService extends IService<Post> {

    /**
     * 岗位管理-分页列表
     *
     * @param body 查询条件
     * @return IPage<PostVO> 分页列表
     */
    IPage<PostVO> pageList(PostQuery body);

    /**
     * 岗位管理-编辑信息
     *
     * @param body 表单数据
     * @return true 成功 || false 失败
     */
    boolean save(PostDTO body);

    /**
     * 岗位管理-删除信息
     *
     * @param ids 岗位id(支持批量)
     * @return true 成功 || false 失败
     */
    boolean deleted(List<Long> ids);
}
