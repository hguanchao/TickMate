package com.tickmate.common.jdbc.base;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;

import java.util.List;
import java.util.stream.Collectors;

/**
 * 实体到视图对象（VO）的转换基类
 *
 * <p>子类实现 {@link #vo(Object)} 定义单个实体的转换规则，列表与分页转换由基类复用。
 *
 * @param <E> 实体类型
 * @param <V> 视图对象类型
 *
 * @author hguanchao
 */
public abstract class BaseEntityWrapper<E, V> {

    /**
     * 单个实体类包装
     *
     * @param entity 实体类
     * @return V
     */
    public abstract V vo(E entity);

    /**
     * 实体类集合包装
     *
     * @param list 猎豹
     * @return List V
     */
    public List<V> listVo(List<E> list) {
        return list.stream().map(this::vo).collect(Collectors.toList());
    }

    /**
     * 分页实体类集合包装
     *
     * @param pages 分页
     * @return IPage
     */
    public IPage<V> pageVo(IPage<E> pages) {
        List<V> records = listVo(pages.getRecords());
        // 分页转换只替换记录内容，当前页、每页条数与总条数沿用原分页对象
        IPage<V> pageVo = new Page<>(pages.getCurrent(), pages.getSize(), pages.getTotal());
        pageVo.setRecords(records);
        return pageVo;
    }
}
