/**
 * 放票订阅领域。
 *
 * <p>订阅写入使用唯一键防重；定时任务只负责入队，Worker 扫描场次并原子触发一次提醒。
 */
package com.tickmate.platform.biz.ticket.subscription;
