/**
 * 通用持久化任务基础设施。
 *
 * <p>这里只认识任务记录、租约和处理器接口，不依赖聊天、订单、RAG、评测等具体业务。
 * 各业务模块在自己的包中定义任务类型、调度器和处理器。
 */
package com.tickmate.platform.biz.ticket.job;
