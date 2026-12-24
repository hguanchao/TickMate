/**
 * 跨多个票务子域共享的基础 Mapper。
 *
 * <p>包括订单、库存、场次、票种、景区、政策文档和幂等/任务队列。
 * 只服务单一子域的 Mapper 放在对应子域的 mapper 包中。</p>
 */
package com.tickmate.platform.biz.ticket.mapper;
