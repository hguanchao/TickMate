package com.tickmate.platform.biz.ticket.order.service;

import com.tickmate.platform.api.ticket.dto.OrderPreviewDTO;
import com.tickmate.platform.api.ticket.dto.OrderPreviewVO;
import com.tickmate.platform.api.ticket.entity.OrderPreview;

/**
 * 订单预览服务（HITL 三段式第一段：生成预览卡，ADR-004）
 *
 * <p>通俗说明：下单前把"买了什么、多少钱、怎么退"算清楚并生成预览单快照，
 * 用户在前端确认后凭 previewId 直调 REST 下单；预览单 15 分钟过期。
 * 金额全部由规则引擎计算（ADR-005），卡片字段由服务端生成。</p>
 *
 * @author hguanchao
 */
public interface IOrderPreviewService {

    /** 预览单有效期（分钟） */
    int PREVIEW_EXPIRE_MINUTES = 15;

    /**
     * 生成订单预览卡
     *
     * @param userId 用户id
     * @param dto    预览入参（景区/日期/场次/票种组合）
     * @return 预览卡
     */
    OrderPreviewVO preview(Long userId, OrderPreviewDTO dto);

    /**
     * 取有效预览单（未过期、状态 VALID、归属校验）
     *
     * @param previewId 预览单编号
     * @param userId    用户id
     * @return 预览单实体
     */
    OrderPreview loadValidPreview(String previewId, Long userId);

    /**
     * 原子占用有效预览单；并发生成多笔订单时只有一个请求能成功。
     *
     * @param previewId 预览单编号
     * @param userId    用户id
     * @return 已被本请求占用的预览单
     */
    OrderPreview claimValidPreview(String previewId, Long userId);
}
