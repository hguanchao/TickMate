package com.tickmate.platform.biz.chat.job;

import com.tickmate.platform.api.ticket.entity.JobRecord;
import com.tickmate.platform.biz.chat.application.ChatTurnExecutor;
import com.tickmate.platform.biz.ticket.job.JobHandler;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * 对话轮次任务处理器：把队列任务适配到对话执行用例。
 */
@Component
@RequiredArgsConstructor
public class ChatTurnJobHandler implements JobHandler {

    private final ChatTurnExecutor chatTurnExecutor;

    @Override
    public String jobType() {
        return ChatJobTypes.CHAT_TURN;
    }

    @Override
    public void handle(JobRecord job) {
        if (job.getPayload() == null) {
            throw new IllegalArgumentException("对话任务缺少轮次id");
        }
        chatTurnExecutor.execute(Long.parseLong(job.getPayload().trim()));
    }
}
