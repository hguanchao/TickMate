package com.tickmate.platform.biz.ticket.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.tickmate.platform.api.ticket.entity.OrderItem;
import org.apache.ibatis.annotations.Mapper;

/**
 * 订单明细表 Mapper
 *
 * @author hguanchao
 */
@Mapper
public interface OrderItemMapper extends BaseMapper<OrderItem> {
}
