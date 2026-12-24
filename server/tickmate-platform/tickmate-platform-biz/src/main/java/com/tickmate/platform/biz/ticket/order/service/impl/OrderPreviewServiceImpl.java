package com.tickmate.platform.biz.ticket.order.service.impl;

import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.tickmate.common.core.exception.ServiceException;
import com.tickmate.common.core.utils.JsonUtil;
import com.tickmate.common.core.utils.StrUtil;
import com.tickmate.platform.api.ticket.dto.OrderPreviewDTO;
import com.tickmate.platform.api.ticket.dto.OrderPreviewVO;
import com.tickmate.platform.api.ticket.dto.TicketComboInput;
import com.tickmate.platform.api.ticket.entity.OrderPreview;
import com.tickmate.platform.api.ticket.entity.ScenicArea;
import com.tickmate.platform.api.ticket.entity.TicketSession;
import com.tickmate.platform.api.ticket.entity.TicketType;
import com.tickmate.platform.biz.ticket.mapper.OrderPreviewMapper;
import com.tickmate.platform.biz.ticket.mapper.ScenicAreaMapper;
import com.tickmate.platform.biz.ticket.mapper.TicketSessionMapper;
import com.tickmate.platform.biz.ticket.mapper.TicketTypeMapper;
import com.tickmate.platform.biz.ticket.order.service.IOrderPreviewService;
import com.tickmate.platform.biz.ticket.rule.PricingRuleEngine;
import com.tickmate.platform.biz.ticket.rule.RefundRuleResolver;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

/**
 * 订单预览服务实现
 *
 * <p>通俗说明：按景区/日期/场次把票种组合逐项计价（节假日价由场次打标或日历判定），
 * 校验余票与放票时间，拼装预览卡（金额明细 + 退改摘要 + 所需实名数量）落 ts_order_preview，
 * 有效期 15 分钟；确认下单时服务端按快照重新计价比对，防止预览后价格变动或参数篡改。</p>
 *
 * @author hguanchao
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class OrderPreviewServiceImpl implements IOrderPreviewService {

    /** 预览单编号前缀 */
    private static final String PREVIEW_ID_PREFIX = "PV";

    /** 幂等键前缀 */
    private static final String IDEMPOTENT_PREFIX = "IDK";

    private final ScenicAreaMapper scenicAreaMapper;
    private final TicketTypeMapper ticketTypeMapper;
    private final TicketSessionMapper ticketSessionMapper;
    private final OrderPreviewMapper orderPreviewMapper;
    private final RefundRuleResolver refundRuleResolver;

    /**
     * 生成订单预览卡
     *
     * @param userId 用户id
     * @param dto    预览入参
     * @return 预览卡
     */
    @Override
    public OrderPreviewVO preview(Long userId, OrderPreviewDTO dto) {
        if (dto.getScenicId() == null) {
            throw new ServiceException("缺少景区id，请先查询门票后再下单");
        }
        if (dto.getTicketCombos() == null || dto.getTicketCombos().isEmpty()) {
            throw new ServiceException("缺少票种组合，请说明要购买的票种与数量");
        }
        LocalDate visitDate = parseDate(dto.getVisitDate());
        ScenicArea scenic = requireScenic(dto.getScenicId());

        // 逐项计价（价格唯一来源：规则引擎）
        List<TicketSession> sessions = listSessions(scenic.getId(), visitDate);
        boolean holiday = PricingRuleEngine.isHolidayPrice(sessions, visitDate);
        List<OrderPreviewVO.PreviewItem> items = new ArrayList<>();
        int totalQuantity = 0;
        BigDecimal totalAmount = BigDecimal.ZERO;
        List<String> refundSummaries = new ArrayList<>();
        for (TicketComboInput combo : distinctCombos(dto.getTicketCombos())) {
            TicketType ticketType = requireTicketType(scenic.getId(), combo.getTicketTypeId());
            int quantity = combo.getQuantity() == null ? 0 : combo.getQuantity();
            if (quantity <= 0) {
                throw new ServiceException("票种[" + ticketType.getName() + "]数量必须大于 0");
            }
            checkSaleWindow(ticketType, visitDate);
            checkStock(sessions, ticketType, dto.getTimeSlot(), quantity);

            BigDecimal unitPrice = PricingRuleEngine.resolveDailyPrice(ticketType, holiday);
            OrderPreviewVO.PreviewItem item = new OrderPreviewVO.PreviewItem();
            item.setTicketTypeId(ticketType.getId());
            item.setTicketName(ticketType.getName());
            item.setUnitPrice(unitPrice);
            item.setQuantity(quantity);
            item.setSubtotal(unitPrice.multiply(BigDecimal.valueOf(quantity)));
            items.add(item);
            totalQuantity += quantity;
            totalAmount = totalAmount.add(item.getSubtotal());
            refundSummaries.add(ticketType.getName() + "：" + refundRuleResolver.describe(ticketType, visitDate));
        }

        // 组装预览卡（卡片字段全部服务端生成）
        OrderPreviewVO vo = new OrderPreviewVO();
        vo.setPreviewId(PREVIEW_ID_PREFIX + IdWorker.getIdStr());
        vo.setScenicId(scenic.getId());
        vo.setScenicName(scenic.getName());
        vo.setVisitDate(visitDate.toString());
        vo.setTimeSlot(resolveTimeSlot(sessions, dto.getTimeSlot()));
        vo.setItems(items);
        vo.setTotalAmount(totalAmount);
        vo.setRefundSummary(String.join("；", refundSummaries));
        vo.setRequiredVisitorCount(totalQuantity);
        vo.setIdempotentKey(IDEMPOTENT_PREFIX + IdWorker.getIdStr());
        vo.setExpireTime(Date.from(LocalDateTime.now().plusMinutes(PREVIEW_EXPIRE_MINUTES)
                .atZone(ZoneId.systemDefault()).toInstant()));

        OrderPreview entity = new OrderPreview();
        entity.setPreviewId(vo.getPreviewId());
        entity.setUserId(userId);
        entity.setPayload(JsonUtil.toJson(vo));
        entity.setTotalAmount(totalAmount);
        entity.setIdempotentKey(vo.getIdempotentKey());
        entity.setExpireTime(vo.getExpireTime());
        entity.setStatus(OrderPreview.STATUS_VALID);
        orderPreviewMapper.insert(entity);
        log.info("预览单生成：previewId={}, user={}, amount={}", vo.getPreviewId(), userId, totalAmount);
        return vo;
    }

    /**
     * 取有效预览单
     *
     * @param previewId 预览单编号
     * @param userId    用户id
     * @return 预览单实体
     */
    @Override
    public OrderPreview loadValidPreview(String previewId, Long userId) {
        if (StrUtil.isBlank(previewId)) {
            throw new ServiceException("预览单编号不能为空");
        }
        OrderPreview preview = orderPreviewMapper.selectOne(Wrappers.<OrderPreview>lambdaQuery()
                .eq(OrderPreview::getPreviewId, previewId));
        if (preview == null) {
            throw new ServiceException("预览单不存在：" + previewId);
        }
        if (!preview.getUserId().equals(userId)) {
            throw new ServiceException("无权使用该预览单");
        }
        if (!OrderPreview.STATUS_VALID.equals(preview.getStatus())) {
            throw new ServiceException("预览单已失效（状态 " + preview.getStatus() + "），请重新生成预览");
        }
        if (preview.getExpireTime() != null && preview.getExpireTime().before(new Date())) {
            throw new ServiceException("预览单已过期，请重新生成预览后下单");
        }
        return preview;
    }

    /**
     * 原子占用有效预览单。
     */
    @Override
    public OrderPreview claimValidPreview(String previewId, Long userId) {
        if (StrUtil.isBlank(previewId)) {
            throw new ServiceException("预览单编号不能为空");
        }
        OrderPreview existing = orderPreviewMapper.selectOne(Wrappers.<OrderPreview>lambdaQuery()
                .eq(OrderPreview::getPreviewId, previewId));
        if (existing == null) {
            throw new ServiceException("预览单不存在：" + previewId);
        }
        if (!existing.getUserId().equals(userId)) {
            throw new ServiceException("无权使用该预览单");
        }
        if (StrUtil.isBlank(existing.getTenantId())) {
            throw new ServiceException("预览单缺少租户信息");
        }
        Date now = new Date();
        if (existing.getExpireTime() != null && existing.getExpireTime().before(now)) {
            throw new ServiceException("预览单已过期，请重新生成预览后下单");
        }
        if (!OrderPreview.STATUS_VALID.equals(existing.getStatus())) {
            throw new ServiceException("预览单已使用或已失效，请重新生成预览");
        }
        if (orderPreviewMapper.claimValid(existing.getTenantId(), previewId, userId, now) != 1) {
            throw new ServiceException("预览单正被其他请求处理，请稍后重试");
        }
        existing.setStatus(OrderPreview.STATUS_CONFIRMED);
        return existing;
    }

    /**
     * 组合去重：同一票种多次出现时合并数量
     *
     * @param combos 原始组合
     * @return 合并后的组合
     */
    private List<TicketComboInput> distinctCombos(List<TicketComboInput> combos) {
        List<TicketComboInput> merged = new ArrayList<>();
        for (TicketComboInput combo : combos) {
            if (combo.getTicketTypeId() == null) {
                throw new ServiceException("票种组合缺少 ticketTypeId");
            }
            TicketComboInput exist = merged.stream()
                    .filter(item -> item.getTicketTypeId().equals(combo.getTicketTypeId()))
                    .findFirst()
                    .orElse(null);
            if (exist == null) {
                merged.add(combo);
            } else {
                exist.setQuantity((exist.getQuantity() == null ? 0 : exist.getQuantity())
                        + (combo.getQuantity() == null ? 0 : combo.getQuantity()));
            }
        }
        return merged;
    }

    /**
     * 查上架景区
     *
     * @param scenicId 景区id
     * @return 景区实体
     */
    private ScenicArea requireScenic(Long scenicId) {
        ScenicArea scenic = scenicAreaMapper.selectById(scenicId);
        if (scenic == null || !Integer.valueOf(1).equals(scenic.getStatus())) {
            throw new ServiceException("景区不存在或已下架：" + scenicId);
        }
        return scenic;
    }

    /**
     * 查上架票种并校验归属景区
     *
     * @param scenicId     景区id
     * @param ticketTypeId 票种id
     * @return 票种实体
     */
    private TicketType requireTicketType(Long scenicId, Long ticketTypeId) {
        TicketType ticketType = ticketTypeMapper.selectById(ticketTypeId);
        if (ticketType == null || !Integer.valueOf(1).equals(ticketType.getStatus())) {
            throw new ServiceException("票种不存在或已下架：" + ticketTypeId);
        }
        if (!ticketType.getScenicId().equals(scenicId)) {
            throw new ServiceException("票种[" + ticketType.getName() + "]不属于该景区");
        }
        return ticketType;
    }

    /**
     * 预售窗口校验：游玩日期不得早于今天、不得晚于票种可预售天数
     *
     * @param ticketType 票种
     * @param visitDate  游玩日期
     */
    private void checkSaleWindow(TicketType ticketType, LocalDate visitDate) {
        LocalDate today = LocalDate.now();
        if (visitDate.isBefore(today)) {
            throw new ServiceException("游玩日期 " + visitDate + " 已过期");
        }
        if (ticketType.getPreSaleDays() != null && visitDate.isAfter(today.plusDays(ticketType.getPreSaleDays()))) {
            throw new ServiceException("票种[" + ticketType.getName() + "]最多可提前 "
                    + ticketType.getPreSaleDays() + " 天购买");
        }
    }

    /**
     * 余票与放票时间校验：票种专属场次优先、通用场次兜底，时段指定时按时段过滤
     *
     * @param sessions     当日场次
     * @param ticketType   票种
     * @param timeSlot     指定时段（可空）
     * @param quantity     购买数量
     */
    private void checkStock(List<TicketSession> sessions, TicketType ticketType, String timeSlot, int quantity) {
        TicketSession session = sessions.stream()
                .filter(item -> TicketSession.COMMON_TICKET_TYPE_ID.equals(item.getTicketTypeId())
                        || ticketType.getId().equals(item.getTicketTypeId()))
                .filter(item -> StrUtil.isBlank(timeSlot) || timeSlot.equals(item.getTimeSlot()))
                .filter(item -> item.getRemainQty() != null && item.getRemainQty() >= quantity)
                .filter(this::released)
                .findFirst()
                .orElse(null);
        if (session == null) {
            throw new ServiceException("票种[" + ticketType.getName() + "]余票不足或场次未放票，请更换日期/场次");
        }
    }

    /**
     * 场次是否已放票（无放票时间视为已放票）
     *
     * @param session 场次
     * @return true=可售
     */
    private boolean released(TicketSession session) {
        return session.getReleaseTime() == null || session.getReleaseTime().isBefore(LocalDateTime.now());
    }

    /**
     * 解析预览卡展示的时段：指定时段优先，否则取首个场次时段，无场次为空
     *
     * @param sessions 当日场次
     * @param timeSlot 指定时段
     * @return 展示时段
     */
    private String resolveTimeSlot(List<TicketSession> sessions, String timeSlot) {
        if (StrUtil.isNotBlank(timeSlot)) {
            return timeSlot;
        }
        return sessions.stream()
                .map(TicketSession::getTimeSlot)
                .filter(StrUtil::isNotBlank)
                .findFirst()
                .orElse(null);
    }

    /**
     * 查询某景区某日期可售场次
     *
     * @param scenicId  景区id
     * @param visitDate 游玩日期
     * @return 场次列表
     */
    private List<TicketSession> listSessions(Long scenicId, LocalDate visitDate) {
        return ticketSessionMapper.selectList(Wrappers.<TicketSession>lambdaQuery()
                .eq(TicketSession::getScenicId, scenicId)
                .eq(TicketSession::getVisitDate, visitDate)
                .eq(TicketSession::getStatus, 1));
    }

    /**
     * 日期解析
     *
     * @param visitDate 日期字符串
     * @return 本地日期
     */
    private LocalDate parseDate(String visitDate) {
        if (StrUtil.isBlank(visitDate)) {
            throw new ServiceException("缺少游玩日期（yyyy-MM-dd）");
        }
        try {
            return LocalDate.parse(visitDate.trim());
        } catch (Exception e) {
            throw new ServiceException("游玩日期格式应为 yyyy-MM-dd：" + visitDate);
        }
    }
}
