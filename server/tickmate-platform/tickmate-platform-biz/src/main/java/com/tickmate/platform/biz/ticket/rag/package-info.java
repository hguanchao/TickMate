/**
 * 政策检索与索引构建。
 *
 * <p>线上查询只读取活动索引版本；新版本在后台构建完成后原子切换，失败不会覆盖当前可用索引。
 */
package com.tickmate.platform.biz.ticket.rag;
