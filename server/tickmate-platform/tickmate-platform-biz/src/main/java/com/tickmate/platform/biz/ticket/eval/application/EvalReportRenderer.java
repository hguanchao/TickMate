package com.tickmate.platform.biz.ticket.eval.application;

import com.tickmate.platform.api.ticket.dto.EvalRunVO;
import com.tickmate.platform.api.ticket.entity.EvalResult;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;

/**
 * 把评测跑次渲染为 Markdown 报告。
 */
@Component
public class EvalReportRenderer {

    public String render(EvalRunVO run) {
        StringBuilder markdown = new StringBuilder();
        markdown.append("# TickMate 评测报告 · ").append(run.getRunNo()).append("\n\n");
        markdown.append("- 模型：").append(run.getModel() == null ? "-" : run.getModel()).append("\n");
        markdown.append("- 状态：").append(run.getStatus()).append("\n");
        markdown.append("- 答案准确率：**").append(formatRate(run.getAnswerRate())).append("%**（")
                .append(run.getPassed()).append("/").append(run.getTotal()).append("）\n");
        markdown.append("- 引用命中率：**").append(formatRate(run.getCitationRate())).append("%**（")
                .append(run.getCitationHit()).append("/").append(run.getCitationTotal()).append("）\n");
        markdown.append("- Tokens：输入 ").append(run.getPromptTokens())
                .append(" / 输出 ").append(run.getCompletionTokens())
                .append("，成本 ≈ ¥").append(run.getCost()).append("\n");
        markdown.append("- 总耗时：").append(run.getDurationMs()).append(" ms\n\n");
        markdown.append("## 逐题明细\n\n");
        markdown.append("| # | 分类 | 问题 | 结果 | 引用 | 耗时ms |\n");
        markdown.append("| --- | --- | --- | --- | --- | --- |\n");
        int index = 1;
        for (EvalResult result : run.getResults()) {
            markdown.append("| ").append(index++)
                    .append(" | ").append(result.getCategory())
                    .append(" | ").append(escapeTable(result.getQuestion()))
                    .append(" | ").append(Integer.valueOf(1).equals(result.getPass()) ? "✅" : "❌")
                    .append(" | ").append(result.getSourceUrl() == null ? "-"
                            : Integer.valueOf(1).equals(result.getSourceHit()) ? "✅" : "❌")
                    .append(" | ").append(result.getDurationMs())
                    .append(" |\n");
        }
        return markdown.toString();
    }

    private String formatRate(BigDecimal rate) {
        return rate == null ? "0" : rate.toPlainString();
    }

    private String escapeTable(String text) {
        return text == null ? "" : text.replace("|", "\\|").replace("\n", " ");
    }
}
