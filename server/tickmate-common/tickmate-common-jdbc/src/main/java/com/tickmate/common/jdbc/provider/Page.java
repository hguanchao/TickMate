package com.tickmate.common.jdbc.provider;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.tickmate.common.core.utils.CollUtil;
import lombok.Data;

import java.io.Serializable;

/**
 * 分页参数转换工具：把前端的 Query 查询条件转换为 MyBatis-Plus 的 Page 对象
 *
 * @author hguanchao
 */
@Data
public class Page implements Serializable {

    /**
     * 转化成mybatis plus中的Page
     *
     * @param query 查询条件
     * @return IPage
     */
    public static <T> IPage<T> create(Query query) {
        Integer current = query.getCurrent();
        Integer size = query.getSize();
        // 页码或每页条数缺失、非法时兜底为第 1 页、每页 10 条
        com.baomidou.mybatisplus.extension.plugins.pagination.Page<T> page
                = new com.baomidou.mybatisplus.extension.plugins.pagination.Page<>(
                        current == null || current < 1 ? 1 : current,
                        size == null || size < 1 ? 10 : size);
        if (CollUtil.isNotEmpty(query.getOrders())) {
            page.addOrder(query.getOrders());
        }
        return page;
    }
}
