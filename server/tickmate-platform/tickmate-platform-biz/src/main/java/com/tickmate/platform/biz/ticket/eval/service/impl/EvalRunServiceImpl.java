package com.tickmate.platform.biz.ticket.eval.service.impl;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.tickmate.common.core.exception.ServiceException;
import com.tickmate.common.core.utils.JsonUtil;
import com.tickmate.common.core.utils.StrUtil;
import com.tickmate.common.security.utils.AuthUtil;
import com.tickmate.platform.api.ticket.dto.EvalRunVO;
import com.tickmate.platform.api.ticket.entity.EvalCase;
import com.tickmate.platform.api.ticket.entity.EvalResult;
import com.tickmate.platform.api.ticket.entity.EvalRun;
import com.tickmate.platform.biz.ticket.agent.ScenicTicketAgent;
import com.tickmate.platform.biz.ticket.eval.mapper.EvalCaseMapper;
import com.tickmate.platform.biz.ticket.eval.mapper.EvalResultMapper;
import com.tickmate.platform.biz.ticket.eval.mapper.EvalRunMapper;
import com.tickmate.platform.biz.ticket.eval.service.IEvalRunService;
import com.tickmate.platform.biz.ticket.job.JobService;
import com.tickmate.platform.biz.ticket.job.JobTypes;
import com.tickmate.platform.biz.ticket.trace.ChatTraceContext;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.messages.Message;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * 评测跑次服务实现（M4）：异步跑 50 题 → 判分 → 汇总报告
 *
 * <p>通俗说明：点一次"跑评测"就建一条 RUNNING 跑次并交给虚拟线程后台执行——
 * 逐题把评测问题发给 Agent（真实走工具/政策 RAG），拿到回答后判分：
 * 答案分 = 期望要点全部包含于实际回答；引用分 = 期望 source_url 出现在政策工具返回的
 * citations 里。逐题结果落 ts_eval_result，全部跑完把准确率/引用命中率/成本汇总回 ts_eval_run。
 * 评测不经 SSE 会话，纯后台，跑完前端轮询报告页即可看到。</p>
 *
 * @author hguanchao
 */
@Slf4j
@Service
public class EvalRunServiceImpl implements IEvalRunService {

    /** 期望答案要点分隔符（种子数据用分号，兼容逗号与换行） */
    private static final String POINT_SEPARATOR = "[；;，,\\n]";

    private final EvalRunMapper evalRunMapper;
    private final EvalResultMapper evalResultMapper;
    private final EvalCaseMapper evalCaseMapper;
    private final ScenicTicketAgent scenicTicketAgent;
    private final JobService jobService;

    /** 构造注入 */
    public EvalRunServiceImpl(EvalRunMapper evalRunMapper, EvalResultMapper evalResultMapper,
                              EvalCaseMapper evalCaseMapper, ScenicTicketAgent scenicTicketAgent,
                              JobService jobService) {
        this.evalRunMapper = evalRunMapper;
        this.evalResultMapper = evalResultMapper;
        this.evalCaseMapper = evalCaseMapper;
        this.scenicTicketAgent = scenicTicketAgent;
        this.jobService = jobService;
    }

    /**
     * 启动一轮评测（异步）
     *
     * @return 刚创建的跑次 VO（RUNNING）
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public EvalRunVO startRun() {
        Long userId = AuthUtil.getUserId();
        String tenantId = AuthUtil.getTenantId();
        if (userId == null || StrUtil.isBlank(tenantId)) {
            throw new ServiceException("缺少用户或租户上下文，无法启动评测");
        }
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
        if (evalRunMapper.insertIfNoRunning(run) != 1) {
            throw new ServiceException("已有评测在执行中（RUNNING），请等待完成后再启动");
        }
        jobService.enqueue(JobTypes.EVAL_RUN, String.valueOf(run.getId()), "eval-run:" + run.getId());
        return toVO(run);
    }

    /**
     * 后台执行一轮评测：逐题调用与判分，最终汇总
     *
     * @param runId 跑次id
     */
    public void executeRunForJob(Long runId) {
        long start = System.currentTimeMillis();
        EvalRun run = evalRunMapper.selectById(runId);
        if (run == null || !EvalRun.STATUS_RUNNING.equals(run.getStatus())) {
            return;
        }
        try {
            evalResultMapper.delete(Wrappers.<EvalResult>lambdaQuery()
                    .eq(EvalResult::getRunId, runId));
            List<EvalCase> cases = evalCaseMapper.selectList(Wrappers.<EvalCase>lambdaQuery()
                    .eq(EvalCase::getEnabled, 1));
            int passed = 0;
            int citationTotal = 0;
            int citationHit = 0;
            long promptTokens = 0;
            long completionTokens = 0;
            BigDecimal cost = BigDecimal.ZERO;

            for (EvalCase evalCase : cases) {
                EvalResult result = evaluateCase(run, evalCase);
                evalResultMapper.insert(result);
                if (Integer.valueOf(1).equals(result.getPass())) {
                    passed++;
                }
                if (result.getSourceUrl() != null) {
                    citationTotal++;
                    if (Integer.valueOf(1).equals(result.getSourceHit())) {
                        citationHit++;
                    }
                }
                if (result.getPromptTokens() != null) {
                    promptTokens += result.getPromptTokens();
                }
                if (result.getCompletionTokens() != null) {
                    completionTokens += result.getCompletionTokens();
                }
                if (result.getCost() != null) {
                    cost = cost.add(result.getCost());
                }
            }

            int total = cases.size();
            run.setTotal(total);
            run.setPassed(passed);
            run.setAnswerRate(rate(passed, total));
            run.setCitationTotal(citationTotal);
            run.setCitationHit(citationHit);
            run.setCitationRate(rate(citationHit, citationTotal));
            run.setPromptTokens(promptTokens);
            run.setCompletionTokens(completionTokens);
            run.setCost(cost.setScale(4, RoundingMode.HALF_UP));
            run.setDurationMs(System.currentTimeMillis() - start);
            run.setStatus(EvalRun.STATUS_DONE);
            evalRunMapper.updateById(run);
            log.info("评测跑次完成：runNo={}, total={}, passed={}, answerRate={}%, citationRate={}%",
                    run.getRunNo(), total, passed, run.getAnswerRate(), run.getCitationRate());
        } catch (Exception e) {
            log.error("评测跑次失败：runNo={}", run.getRunNo(), e);
            run.setStatus(EvalRun.STATUS_FAILED);
            String reason = e.getMessage() == null ? e.getClass().getSimpleName() : e.getMessage();
            run.setError(reason.length() > 500 ? reason.substring(0, 500) : reason);
            run.setDurationMs(System.currentTimeMillis() - start);
            evalRunMapper.updateById(run);
        }
    }

    /**
     * 评测单题：调用 Agent 并判分
     *
     * @param run       跑次
     * @param evalCase  评测题
     * @return 结果记录
     */
    private EvalResult evaluateCase(EvalRun run, EvalCase evalCase) {
        long start = System.currentTimeMillis();
        EvalResult result = new EvalResult();
        result.setRunId(run.getId());
        result.setCaseId(evalCase.getId());
        result.setCategory(evalCase.getCategory());
        result.setQuestion(evalCase.getQuestion());
        result.setExpectedAnswer(evalCase.getExpectedAnswer());
        result.setSourceUrl(evalCase.getExpectedSourceUrl());

        // 评测走独立 trace 上下文（不挂会话），回答后取用量/工具轨迹/引用
        ChatTraceContext.bind(null, "eval-" + run.getRunNo());
        try {
            Message message = new UserMessage(evalCase.getQuestion());
            AssistantMessage answer = scenicTicketAgent.chat(List.of(message));
            String answerText = answer.getText() == null ? "" : answer.getText();
            ChatTraceContext.Context context = ChatTraceContext.get();

            result.setActualAnswer(answerText);
            result.setPass(matchAnswer(evalCase.getExpectedAnswer(), answerText) ? 1 : 0);
            result.setSourceHit(matchCitation(evalCase.getExpectedSourceUrl(), context.getCitations()) ? 1 : 0);
            result.setHitUrls(context.getCitations().isEmpty() ? null : JsonUtil.toJson(context.getCitations()));
            result.setToolCalls(ChatTraceContext.toolCallsJson());
            result.setPromptTokens(context.getPromptTokens());
            result.setCompletionTokens(context.getCompletionTokens());
            result.setCost(context.getCost());
        } catch (Exception e) {
            log.warn("评测题执行失败：caseId={}, question={}", evalCase.getId(), evalCase.getQuestion(), e);
            result.setActualAnswer("执行失败：" + e.getMessage());
            result.setPass(0);
            result.setSourceHit(0);
        } finally {
            result.setDurationMs(System.currentTimeMillis() - start);
            ChatTraceContext.clear();
        }
        return result;
    }

    /**
     * 答案判分：期望要点全部包含于实际回答（忽略大小写与空白）
     *
     * @param expectedAnswer 期望答案要点（分号分隔）
     * @param actualAnswer   实际回答
     * @return true=通过
     */
    boolean matchAnswer(String expectedAnswer, String actualAnswer) {
        if (StrUtil.isBlank(expectedAnswer) || StrUtil.isBlank(actualAnswer)) {
            return false;
        }
        String normalized = normalize(actualAnswer);
        for (String point : expectedAnswer.split(POINT_SEPARATOR)) {
            if (StrUtil.isBlank(point)) {
                continue;
            }
            if (!normalized.contains(normalize(point))) {
                return false;
            }
        }
        return true;
    }

    /**
     * 引用判分：期望 source_url 与实际 citations 任一 sourceUrl 互相包含
     *
     * @param expectedSourceUrl 期望引用来源，空则不判（返回 true 视为无引用要求）
     * @param citations         实际引用列表
     * @return true=命中或无引用要求
     */
    boolean matchCitation(String expectedSourceUrl, List<Map<String, String>> citations) {
        if (StrUtil.isBlank(expectedSourceUrl)) {
            return true;
        }
        String expected = normalize(expectedSourceUrl);
        for (Map<String, String> citation : citations) {
            String actual = normalize(citation.get("sourceUrl"));
            if (StrUtil.isNotBlank(actual) && (actual.contains(expected) || expected.contains(actual))) {
                return true;
            }
        }
        return false;
    }

    /**
     * 文本归一化：去空白、转小写
     *
     * @param text 原始文本
     * @return 归一化文本
     */
    private String normalize(String text) {
        return text == null ? "" : text.replaceAll("\\s+", "").toLowerCase();
    }

    /**
     * 比例计算（分母 0 返回 null，报告页显示 "-"）
     *
     * @param part     分子
     * @param total    分母
     * @return 百分比 0-100，两位小数
     */
    private BigDecimal rate(int part, int total) {
        if (total <= 0) {
            return null;
        }
        return BigDecimal.valueOf(part * 100.0 / total).setScale(2, RoundingMode.HALF_UP);
    }

    /**
     * 跑次分页
     *
     * @param page 页码
     * @param size 页大小
     * @return 分页
     */
    @Override
    public IPage<EvalRunVO> pageRuns(int page, int size) {
        IPage<EvalRun> runPage = evalRunMapper.selectPage(new Page<>(page, size),
                Wrappers.<EvalRun>lambdaQuery().orderByDesc(EvalRun::getCreateTime));
        return runPage.convert(this::toVO);
    }

    /**
     * 跑次详情（含逐题结果，按题目顺序）
     *
     * @param runNo 跑次编号
     * @return 跑次 VO
     */
    @Override
    public EvalRunVO detail(String runNo) {
        EvalRun run = requireRun(runNo);
        EvalRunVO vo = toVO(run);
        vo.setResults(evalResultMapper.selectList(Wrappers.<EvalResult>lambdaQuery()
                .eq(EvalResult::getRunId, run.getId())
                .orderByAsc(EvalResult::getCreateTime)));
        return vo;
    }

    /**
     * 导出 Markdown 报告（简历素材直接可用）
     *
     * @param runNo 跑次编号
     * @return Markdown 文本
     */
    @Override
    public String exportMarkdown(String runNo) {
        EvalRunVO run = detail(runNo);
        StringBuilder md = new StringBuilder();
        md.append("# TickMate 评测报告 · ").append(run.getRunNo()).append("\n\n");
        md.append("- 模型：").append(run.getModel() == null ? "-" : run.getModel()).append("\n");
        md.append("- 状态：").append(run.getStatus()).append("\n");
        md.append("- 答案准确率：**").append(fmtRate(run.getAnswerRate())).append("%**（")
                .append(run.getPassed()).append("/").append(run.getTotal()).append("）\n");
        md.append("- 引用命中率：**").append(fmtRate(run.getCitationRate())).append("%**（")
                .append(run.getCitationHit()).append("/").append(run.getCitationTotal()).append("）\n");
        md.append("- Tokens：输入 ").append(run.getPromptTokens()).append(" / 输出 ")
                .append(run.getCompletionTokens()).append("，成本 ≈ ¥").append(run.getCost()).append("\n");
        md.append("- 总耗时：").append(run.getDurationMs()).append(" ms\n\n");
        md.append("## 逐题明细\n\n");
        md.append("| # | 分类 | 问题 | 结果 | 引用 | 耗时ms |\n");
        md.append("| --- | --- | --- | --- | --- | --- |\n");
        int index = 1;
        for (EvalResult result : run.getResults()) {
            md.append("| ").append(index++)
                    .append(" | ").append(result.getCategory())
                    .append(" | ").append(escapeTable(result.getQuestion()))
                    .append(" | ").append(Integer.valueOf(1).equals(result.getPass()) ? "✅" : "❌")
                    .append(" | ").append(result.getSourceUrl() == null ? "-"
                            : Integer.valueOf(1).equals(result.getSourceHit()) ? "✅" : "❌")
                    .append(" | ").append(result.getDurationMs())
                    .append(" |\n");
        }
        return md.toString();
    }

    /**
     * 按编号取跑次
     *
     * @param runNo 跑次编号
     * @return 跑次实体
     */
    private EvalRun requireRun(String runNo) {
        EvalRun run = evalRunMapper.selectOne(Wrappers.<EvalRun>lambdaQuery()
                .eq(EvalRun::getRunNo, runNo));
        if (run == null) {
            throw new ServiceException("评测跑次不存在：" + runNo);
        }
        return run;
    }

    /**
     * 实体转 VO
     *
     * @param run 跑次实体
     * @return VO
     */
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

    /**
     * 比例格式化（空显示 0）
     *
     * @param rate 比例
     * @return 文本
     */
    private String fmtRate(BigDecimal rate) {
        return rate == null ? "0" : rate.toPlainString();
    }

    /**
     * Markdown 表格单元格转义（竖线会破坏表格）
     *
     * @param text 原文本
     * @return 转义文本
     */
    private String escapeTable(String text) {
        return text == null ? "" : text.replace("|", "\\|").replace("\n", " ");
    }
}
