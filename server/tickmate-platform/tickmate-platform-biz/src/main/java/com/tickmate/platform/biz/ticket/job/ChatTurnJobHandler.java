package com.tickmate.platform.biz.ticket.job;

import com.tickmate.platform.api.ticket.entity.JobRecord;
import com.tickmate.platform.biz.chat.service.IChatService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * 对话轮次任务处理器。
 */
@Component
@RequiredArgsConstructor
public class ChatTurnJobHandler implements JobHandler {

    private final IChatService chatService;

    @Override
    public String jobType() {
        return JobTypes.CHAT_TURN;
    }

    @Override
    public void handle(JobRecord job) {
        if (job.getPayload() == null) {
            throw new IllegalArgumentException("对话任务缺少轮次id");
        }
        chatService.executeTurn(Long.parseLong(job.getPayload().trim()));
    }
}
