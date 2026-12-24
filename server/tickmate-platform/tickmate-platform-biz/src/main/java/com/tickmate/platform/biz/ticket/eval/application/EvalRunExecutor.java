package com.tickmate.platform.biz.ticket.eval.application;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.tickmate.common.core.utils.JsonUtil;
import com.tickmate.platform.api.ticket.entity.EvalCase;
import com.tickmate.platform.api.ticket.entity.EvalResult;
import com.tickmate.platform.api.ticket.entity.EvalRun;
import com.tickmate.platform.biz.ticket.agent.ScenicTicketAgent;
import com.tickmate.platform.biz.ticket.eval.mapper.EvalCaseMapper;
import com.tickmate.platform.biz.ticket.eval.mapper.EvalResultMapper;
import com.tickmate.platform.biz.ticket.eval.mapper.EvalRunMapper;
import com.tickmate.platform.biz.ticket.trace.ChatTraceContext;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.messages.Message;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

/**
 * 评测 Worker 执行用例：逐题调用 Agent、判分并汇总跑次。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class EvalRunExecutor {

    private final EvalRunMapper evalRunMapper;
    private final EvalResultMapper evalResultMapper;
    private final EvalCaseMapper evalCaseMapper;
    private final ScenicTicketAgent scenicTicketAgent;
    private final EvalScorer scorer;

    public void execute(Long runId) {
        long start = System.currentTimeMillis();
        EvalRun run = evalRunMapper.selectById(runId);
        if (run == null || !EvalRun.STATUS_RUNNING.equals(run.getStatus())) {
            return;
        }
        try {
            // 节点崩溃后的任务重放会重新跑本跑次，先逻辑删除旧结果。
            evalResultMapper.delete(Wrappers.<EvalResult>lambdaQuery()
                    .eq(EvalResult::getRunId, runId));
            List<EvalCase> cases = evalCaseMapper.selectList(Wrappers.<EvalCase>lambdaQuery()
                    .eq(EvalCase::getEnabled, 1));
            RunSummary summary = new RunSummary();
            for (EvalCase evalCase : cases) {
                EvalResult result = evaluateCase(run, evalCase);
                evalResultMapper.insert(result);
                summary.accept(result);
            }
            finishRun(run, cases.size(), summary, System.currentTimeMillis() - start);
        } catch (Exception e) {
            log.error("评测跑次失败：runNo={}", run.getRunNo(), e);
            run.setStatus(EvalRun.STATUS_FAILED);
            String reason = e.getMessage() == null ? e.getClass().getSimpleName() : e.getMessage();
            run.setError(reason.length() > 500 ? reason.substring(0, 500) : reason);
            run.setDurationMs(System.currentTimeMillis() - start);
            evalRunMapper.updateById(run);
        }
    }

    private EvalResult evaluateCase(EvalRun run, EvalCase evalCase) {
        long start = System.currentTimeMillis();
        EvalResult result = new EvalResult();
        result.setRunId(run.getId());
        result.setCaseId(evalCase.getId());
        result.setCategory(evalCase.getCategory());
        result.setQuestion(evalCase.getQuestion());
        result.setExpectedAnswer(evalCase.getExpectedAnswer());
        result.setSourceUrl(evalCase.getExpectedSourceUrl());
        ChatTraceContext.bind(null, "eval-" + run.getRunNo());
        try {
            AssistantMessage answer = scenicTicketAgent.chat(
                    List.of(new UserMessage(evalCase.getQuestion())));
            String answerText = answer.getText() == null ? "" : answer.getText();
            ChatTraceContext.Context context = ChatTraceContext.get();
            result.setActualAnswer(answerText);
            result.setPass(scorer.matchAnswer(evalCase.getExpectedAnswer(), answerText) ? 1 : 0);
            result.setSourceHit(scorer.matchCitation(
                    evalCase.getExpectedSourceUrl(), context.getCitations()) ? 1 : 0);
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

    private void finishRun(EvalRun run, int total, RunSummary summary, long durationMs) {
        run.setTotal(total);
        run.setPassed(summary.passed);
        run.setAnswerRate(scorer.rate(summary.passed, total));
        run.setCitationTotal(summary.citationTotal);
        run.setCitationHit(summary.citationHit);
        run.setCitationRate(scorer.rate(summary.citationHit, summary.citationTotal));
        run.setPromptTokens(summary.promptTokens);
        run.setCompletionTokens(summary.completionTokens);
        run.setCost(summary.cost.setScale(4, RoundingMode.HALF_UP));
        run.setDurationMs(durationMs);
        run.setStatus(EvalRun.STATUS_DONE);
        evalRunMapper.updateById(run);
        log.info("评测跑次完成：runNo={}, total={}, passed={}, answerRate={}%",
                run.getRunNo(), total, summary.passed, run.getAnswerRate());
    }

    private static final class RunSummary {
        private int passed;
        private int citationTotal;
        private int citationHit;
        private long promptTokens;
        private long completionTokens;
        private BigDecimal cost = BigDecimal.ZERO;

        private void accept(EvalResult result) {
            if (Integer.valueOf(1).equals(result.getPass())) {
                passed++;
            }
            if (result.getSourceUrl() != null) {
                citationTotal++;
                if (Integer.valueOf(1).equals(result.getSourceHit())) {
                    citationHit++;
                }
            }
            promptTokens += result.getPromptTokens() == null ? 0 : result.getPromptTokens();
            completionTokens += result.getCompletionTokens() == null ? 0 : result.getCompletionTokens();
            if (result.getCost() != null) {
                cost = cost.add(result.getCost());
            }
        }
    }
}
