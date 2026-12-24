/**
 * 订单用例层。
 *
 * <p>每个类对应一个明确的用户动作：确认下单、支付、取消、退款、超时关闭和订单查询。
 * 业务流程在这里从上到下编排，Controller、Agent Tool 和 JobHandler 只作为入口适配器调用这些用例。
 */
package com.tickmate.platform.biz.ticket.order.application;
