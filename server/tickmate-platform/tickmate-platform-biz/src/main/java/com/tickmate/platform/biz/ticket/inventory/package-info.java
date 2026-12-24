/**
 * 库存预占用例组件。
 *
 * <p>下单时按订单明细扣减具体场次并记录预占流水；取消、退款和超时只释放原场次，避免重复回滚。
 */
package com.tickmate.platform.biz.ticket.inventory;
