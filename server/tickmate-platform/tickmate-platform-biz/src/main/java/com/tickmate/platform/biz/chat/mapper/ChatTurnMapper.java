package com.tickmate.platform.biz.chat.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.tickmate.platform.api.chat.entity.ChatTurn;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.math.BigDecimal;

/**
 * 对话轮次 Mapper。
 */
@Mapper
public interface ChatTurnMapper extends BaseMapper<ChatTurn> {

    @Select("""
            SELECT *
            FROM ts_chat_turn
            WHERE session_id = #{sessionId}
              AND status IN ('QUEUED', 'RUNNING')
              AND is_deleted = 0
            ORDER BY seq
            LIMIT 1
            """)
    ChatTurn selectEarliestUnfinished(@Param("sessionId") Long sessionId);

    @Select("""
            SELECT *
            FROM ts_chat_turn
            WHERE turn_no = #{turnNo}
              AND is_deleted = 0
            LIMIT 1
            """)
    ChatTurn selectByTurnNo(@Param("turnNo") String turnNo);

    @Update("""
            UPDATE ts_chat_turn
            SET status = 'RUNNING',
                update_time = now()
            WHERE id = #{id}
              AND status IN ('QUEUED', 'RUNNING')
              AND is_deleted = 0
            """)
    int markRunning(@Param("id") Long id);

    @Update("""
            UPDATE ts_chat_turn
            SET status = 'DONE',
                answer = #{answer},
                cards_json = #{cardsJson},
                tool_calls = #{toolCalls},
                assistant_message_id = #{assistantMessageId},
                prompt_tokens = #{promptTokens},
                completion_tokens = #{completionTokens},
                cost = #{cost},
                error = NULL,
                finished_at = now(),
                update_time = now()
            WHERE id = #{id}
              AND status = 'RUNNING'
              AND is_deleted = 0
            """)
    int markDone(@Param("id") Long id,
                 @Param("answer") String answer,
                 @Param("cardsJson") String cardsJson,
                 @Param("toolCalls") String toolCalls,
                 @Param("assistantMessageId") Long assistantMessageId,
                 @Param("promptTokens") Integer promptTokens,
                 @Param("completionTokens") Integer completionTokens,
                 @Param("cost") BigDecimal cost);

    @Update("""
            UPDATE ts_chat_turn
            SET status = 'FAILED',
                error = #{error},
                finished_at = now(),
                update_time = now()
            WHERE id = #{id}
              AND status IN ('QUEUED', 'RUNNING')
              AND is_deleted = 0
            """)
    int markFailed(@Param("id") Long id, @Param("error") String error);
}
