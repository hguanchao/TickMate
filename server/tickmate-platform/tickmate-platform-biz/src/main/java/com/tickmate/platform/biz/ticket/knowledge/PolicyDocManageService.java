package com.tickmate.platform.biz.ticket.knowledge;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.tickmate.common.core.exception.ServiceException;
import com.tickmate.common.core.utils.StrUtil;
import com.tickmate.common.security.utils.AuthUtil;
import com.tickmate.platform.api.ticket.dto.PolicyDocUpsertDTO;
import com.tickmate.platform.api.ticket.dto.PolicyDocVO;
import com.tickmate.platform.api.ticket.entity.PolicyDoc;
import com.tickmate.platform.api.ticket.entity.ScenicArea;
import com.tickmate.platform.biz.ticket.mapper.PolicyDocMapper;
import com.tickmate.platform.biz.ticket.mapper.ScenicAreaMapper;
import com.tickmate.platform.biz.ticket.rag.PolicyRetrievalService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

/**
 * 政策知识管理服务（M4：US-09 上传/更新政策文档并发布新版本）
 *
 * <p>政策原文以 ts_policy_doc 为事实来源。发布后只提交异步索引构建任务，
 * 不在请求线程内写本地文件或调用 Embedding。</p>
 *
 * @author hguanchao
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class PolicyDocManageService {

    private final PolicyDocMapper policyDocMapper;
    private final ScenicAreaMapper scenicAreaMapper;
    private final PolicyRetrievalService policyRetrievalService;

    /**
     * 政策文档列表（管理页展示）
     *
     * @return 文档列表
     */
    public List<PolicyDoc> list() {
        return policyDocMapper.selectList(Wrappers.<PolicyDoc>lambdaQuery()
                .orderByDesc(PolicyDoc::getUpdateTime));
    }

    public List<PolicyDocVO> listVO() {
        return list().stream().map(this::toVO).toList();
    }

    /**
     * 新增/更新政策文档并发布新版本，提交异步索引构建。
     *
     * @param dto 入参
     * @return 入库片段数（rebuild 结果）
     */
    @Transactional(rollbackFor = Exception.class)
    public MapResult upsert(PolicyDocUpsertDTO dto) {
        validate(dto);
        ScenicArea area = scenicAreaMapper.selectById(dto.getScenicId());
        if (area == null) {
            throw new ServiceException("景区不存在：" + dto.getScenicId());
        }
        LocalDate effective = StrUtil.isBlank(dto.getEffectiveDate())
                ? LocalDate.now() : LocalDate.parse(dto.getEffectiveDate());
        LocalDate expire = StrUtil.isBlank(dto.getExpireDate()) ? null : LocalDate.parse(dto.getExpireDate());
        if (expire != null && expire.isBefore(effective)) {
            throw new ServiceException("失效日期不能早于生效日期");
        }
        String tenantId = AuthUtil.getTenantId();
        if (StrUtil.isBlank(tenantId)) {
            throw new ServiceException("缺少租户上下文，无法发布政策文档");
        }

        // 版本管理：同景区同类型同标题视为同一文档的新版本，版本号自增
        PolicyDoc exist = policyDocMapper.selectForUpdate(
                tenantId, dto.getScenicId(), dto.getDocType(), dto.getTitle());
        PolicyDoc doc = exist == null ? new PolicyDoc() : exist;
        doc.setTenantId(tenantId);
        doc.setScenicId(dto.getScenicId());
        doc.setDocType(dto.getDocType());
        doc.setTitle(dto.getTitle());
        doc.setContent(dto.getContent());
        doc.setSourceUrl(dto.getSourceUrl());
        doc.setEffectiveDate(effective);
        doc.setExpireDate(expire);
        doc.setVersion(exist == null ? 1 : exist.getVersion() + 1);
        doc.setStatus(1);
        if (exist == null) {
            policyDocMapper.insert(doc);
        } else {
            policyDocMapper.updateById(doc);
        }

        policyRetrievalService.rebuild();
        log.info("政策文档发布并提交索引构建：id={}, title={}, version={}",
                doc.getId(), doc.getTitle(), doc.getVersion());
        return new MapResult(doc.getId(), doc.getVersion(), 0);
    }

    /**
     * 手动触发向量库全量重建
     *
     * @return 入库片段数
     */
    public int rebuild() {
        return policyRetrievalService.rebuild();
    }

    /**
     * 入参校验
     *
     * @param dto 入参
     */
    private void validate(PolicyDocUpsertDTO dto) {
        if (dto.getScenicId() == null || StrUtil.isBlank(dto.getDocType()) || StrUtil.isBlank(dto.getTitle())) {
            throw new ServiceException("景区、文档类型与标题不能为空");
        }
        if (StrUtil.isBlank(dto.getContent())) {
            throw new ServiceException("文档正文不能为空");
        }
    }

    private PolicyDocVO toVO(PolicyDoc doc) {
        PolicyDocVO vo = new PolicyDocVO();
        vo.setId(doc.getId());
        vo.setDocType(doc.getDocType());
        vo.setTitle(doc.getTitle());
        vo.setContent(doc.getContent());
        vo.setSourceUrl(doc.getSourceUrl());
        vo.setEffectiveDate(doc.getEffectiveDate());
        vo.setExpireDate(doc.getExpireDate());
        vo.setVersion(doc.getVersion());
        vo.setStatus(doc.getStatus());
        vo.setCreateTime(doc.getCreateTime());
        vo.setUpdateTime(doc.getUpdateTime());
        return vo;
    }

    /**
     * 发布结果（文档 id + 版本 + 重建片段数）
     */
    public record MapResult(Long docId, Integer version, int sections) {
    }
}
