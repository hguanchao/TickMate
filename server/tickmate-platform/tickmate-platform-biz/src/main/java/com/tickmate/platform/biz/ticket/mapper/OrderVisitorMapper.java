package com.tickmate.platform.biz.ticket.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.tickmate.platform.api.ticket.entity.OrderVisitor;
import org.apache.ibatis.annotations.Mapper;

/**
 * 订单实名游客表 Mapper
 *
 * @author hguanchao
 */
@Mapper
public interface OrderVisitorMapper extends BaseMapper<OrderVisitor> {
}
