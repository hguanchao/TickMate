package com.tickmate.platform.biz.chat.service;

import com.tickmate.common.core.utils.JsonUtil;
import com.tickmate.common.core.utils.StrUtil;
import com.tickmate.platform.api.chat.entity.ChatTurn;
import com.tickmate.platform.biz.ticket.trace.ChatTraceContext;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;
import tools.jackson.core.type.TypeReference;

import java.io.IOException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * SSE 输出适配器：只轮询轮次状态并发送事件，不执行 Agent。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ChatSseStreamer {

    public static final long SSE_TIMEOUT_MS = 300_000L;
    private static final int CHUNK_SIZE = 80;
    private static final long POLL_INTERVAL_MS = 250L;

    private final ChatTurnService chatTurnService;

    public void stream(SseEmitter emitter, ChatTurn turn) {
        long deadline = System.currentTimeMillis() + SSE_TIMEOUT_MS;
        try {
            Map<String, Object> begin = new HashMap<>();
            begin.put("sessionNo", turn.getSessionNo());
            begin.put("turnId", turn.getTurnNo());
            sendEvent(emitter, "begin", begin);

            while (System.currentTimeMillis() < deadline) {
                ChatTurn current = chatTurnService.getEntity(turn.getId());
                if (current == null) {
                    sendEvent(emitter, "error", Map.of("message", "对话轮次不存在"));
                    emitter.complete();
                    return;
                }
                if (ChatTurn.STATUS_DONE.equals(current.getStatus())) {
                    sendCompleted(emitter, current);
                    emitter.complete();
                    return;
                }
                if (ChatTurn.STATUS_FAILED.equals(current.getStatus())) {
                    sendEvent(emitter, "error",
                            Map.of("message", StrUtil.toStr(current.getError(), "对话执行失败，请稍后重试")));
                    emitter.complete();
                    return;
                }
                Thread.sleep(POLL_INTERVAL_MS);
            }
            sendEvent(emitter, "error", Map.of("message", "对话仍在处理中，请稍后刷新会话查看结果"));
            emitter.complete();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            emitter.complete();
        } catch (Exception e) {
            log.debug("SSE 订阅结束：turnId={}", turn.getId(), e);
            try {
                emitter.completeWithError(e);
            } catch (Exception ignored) {
                // 连接已关闭
            }
        }
    }

    private void sendCompleted(SseEmitter emitter, ChatTurn turn) throws IOException {
        String answer = turn.getAnswer() == null ? "" : turn.getAnswer();
        for (int index = 0; index < answer.length(); index += CHUNK_SIZE) {
            String chunk = answer.substring(index, Math.min(answer.length(), index + CHUNK_SIZE));
            sendEvent(emitter, "chunk", Map.of("text", chunk));
        }
        if (StrUtil.isNotBlank(turn.getCardsJson())) {
            List<ChatTraceContext.Card> cards = JsonUtil.toBean(turn.getCardsJson(),
                    new TypeReference<List<ChatTraceContext.Card>>() {
                    });
            for (ChatTraceContext.Card card : cards) {
                Map<String, Object> cardEvent = new HashMap<>();
                cardEvent.put("type", card.getType());
                cardEvent.put("data", card.getData());
                sendEvent(emitter, "card", cardEvent);
            }
        }
        Map<String, Object> done = new HashMap<>();
        done.put("sessionNo", turn.getSessionNo());
        done.put("turnId", turn.getTurnNo());
        done.put("messageId", turn.getAssistantMessageId());
        done.put("promptTokens", turn.getPromptTokens());
        done.put("completionTokens", turn.getCompletionTokens());
        done.put("cost", turn.getCost());
        sendEvent(emitter, "done", done);
    }

    private void sendEvent(SseEmitter emitter, String event, Object data) throws IOException {
        emitter.send(SseEmitter.event().name(event).data(JsonUtil.toJson(data)));
    }
}
