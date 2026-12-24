package com.tickmate.common.jdbc.base;

import com.baomidou.mybatisplus.core.conditions.Wrapper;
import com.baomidou.mybatisplus.core.enums.SqlMethod;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.toolkit.Constants;
import org.apache.ibatis.binding.MapperMethod;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collection;
import java.util.function.Function;

/**
 * 通用 Service 实现基类：继承 MyBatis-Plus 的 ServiceImpl，并补充按字段条件批量更新的能力
 *
 * @param <M> Mapper 类型
 * @param <T> 实体类型
 *
 * @author hguanchao
 */
public class ServiceImpl<M extends BaseMapper<T>, T> extends com.baomidou.mybatisplus.spring.service.impl.ServiceImpl<M, T> implements IService<T> {

    /**
     * 根据字段批量更新
     *
     * @param entityList 实体数据列表
     * @param function   函数式编程(实体字段函数)
     * @return boolean
     */
    @Transactional(rollbackFor = Exception.class)
    public boolean updateBatchBy(Collection<T> entityList, Function<T, Wrapper<T>> function) {
        String sqlStatement = this.getSqlStatement(SqlMethod.UPDATE);
        // 复用 MyBatis 的批量执行模板：按默认批量大小分批提交，每条实体单独执行一次 UPDATE
        return executeBatch(entityList, DEFAULT_BATCH_SIZE, (sqlSession, entity) -> {
            // UPDATE 语句需要 entity 提供要更新的字段值、wrapper 提供 WHERE 条件
            MapperMethod.ParamMap<Object> param = new MapperMethod.ParamMap<>();
            param.put(Constants.ENTITY, entity);
            param.put(Constants.WRAPPER, function.apply(entity));
            sqlSession.update(sqlStatement, param);
            return 1;
        });
    }
}
