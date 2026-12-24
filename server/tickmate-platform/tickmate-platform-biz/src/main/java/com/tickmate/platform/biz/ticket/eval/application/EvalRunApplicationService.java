package com.tickmate.platform.biz.ticket.eval.application;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.tickmate.common.core.exception.ServiceException;
import com.tickmate.common.core.utils.StrUtil;
import com.tickmate.common.security.utils.AuthUtil;
import com.tickmate.platform.api.ticket.dto.EvalRunVO;
import com.tickmate.platform.api.ticket.constant.DomainKeys;
import com.tickmate.platform.api.ticket.entity.EvalResult;
import com.tickmate.platform.api.ticket.entity.EvalRun;
import com.tickmate.platform.biz.ticket.eval.job.EvalJobTypes;
import com.tickmate.platform.biz.ticket.eval.mapper.EvalResultMapper;
import com.tickmate.platform.biz.ticket.eval.mapper.EvalRunMapper;
import com.tickmate.platform.biz.ticket.eval.service.IEvalRunService;
import com.tickmate.platform.biz.ticket.job.JobService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * 评测跑次入口：负责创建任务和查询报告，不直接执行模型调用。
 */
@Service
@RequiredArgsConstructor
public class EvalRunApplicationService implements IEvalRunService {

    private final EvalRunMapper evalRunMapper;
    private final EvalResultMapper evalResultMapper;
    private final JobService jobService;
    private final EvalReportRenderer reportRenderer;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public EvalRunVO startRun() {
        Long userId = AuthUtil.getUserId();
        String tenantId = AuthUtil.getTenantId();
        if (userId == null || StrUtil.isBlank(tenantId)) {
            throw new ServiceException("缺少用户或租户上下文，无法启动评测");
        }
        EvalRun run = newRun(tenantId, userId);
        if (evalRunMapper.insertIfNoRunning(run) != 1) {
            throw new ServiceException("已有评测在执行中（RUNNING），请等待完成后再启动");
        }
        jobService.enqueue(EvalJobTypes.EVAL_RUN, String.valueOf(run.getId()),
                DomainKeys.EVAL_RUN_JOB + run.getId());
        return toVO(run);
    }

    @Override
    public IPage<EvalRunVO> pageRuns(int page, int size) {
        IPage<EvalRun> runPage = evalRunMapper.selectPage(new Page<>(page, size),
                Wrappers.<EvalRun>lambdaQuery().orderByDesc(EvalRun::getCreateTime));
        return runPage.convert(this::toVO);
    }

    @Override
    public EvalRunVO detail(String runNo) {
        EvalRun run = requireRun(runNo);
        EvalRunVO vo = toVO(run);
        vo.setResults(evalResultMapper.selectList(Wrappers.<EvalResult>lambdaQuery()
                .eq(EvalResult::getRunId, run.getId())
                .orderByAsc(EvalResult::getCreateTime)));
        return vo;
    }

    @Override
    public String exportMarkdown(String runNo) {
        return reportRenderer.render(detail(runNo));
    }

    private EvalRun newRun(String tenantId, Long userId) {
        EvalRun run = new EvalRun();
        run.setId(IdWorker.getId());
        run.setTenantId(tenantId);
        run.setRunNo("EVAL-" + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMddHHmmss"))
                + "-" + IdWorker.getIdStr());
        run.setStatus(EvalRun.STATUS_RUNNING);
        run.setTotal(0);
        run.setPassed(0);
        run.setCitationTotal(0);
        run.setCitationHit(0);
        run.setPromptTokens(0L);
        run.setCompletionTokens(0L);
        run.setCost(BigDecimal.ZERO);
        run.setDurationMs(0L);
        run.setCreateUser(userId);
        return run;
    }

    private EvalRun requireRun(String runNo) {
        EvalRun run = evalRunMapper.selectOne(Wrappers.<EvalRun>lambdaQuery()
                .eq(EvalRun::getRunNo, runNo));
        if (run == null) {
            throw new ServiceException("评测跑次不存在：" + runNo);
        }
        return run;
    }

    private EvalRunVO toVO(EvalRun run) {
        EvalRunVO vo = new EvalRunVO();
        vo.setRunNo(run.getRunNo());
        vo.setTotal(run.getTotal());
        vo.setPassed(run.getPassed());
        vo.setAnswerRate(run.getAnswerRate());
        vo.setCitationTotal(run.getCitationTotal());
        vo.setCitationHit(run.getCitationHit());
        vo.setCitationRate(run.getCitationRate());
        vo.setPromptTokens(run.getPromptTokens());
        vo.setCompletionTokens(run.getCompletionTokens());
        vo.setCost(run.getCost());
        vo.setDurationMs(run.getDurationMs());
        vo.setModel(run.getModel());
        vo.setStatus(run.getStatus());
        vo.setError(run.getError());
        vo.setCreateTime(run.getCreateTime());
        return vo;
    }
}
