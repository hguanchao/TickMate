/**
 * 对话应用服务。
 *
 * <p>主流程：创建会话与轮次 → 写入任务队列 → Worker 执行 Agent → 保存消息与轮次结果 → SSE 读取结果。
 */
package com.tickmate.platform.biz.chat.service;
