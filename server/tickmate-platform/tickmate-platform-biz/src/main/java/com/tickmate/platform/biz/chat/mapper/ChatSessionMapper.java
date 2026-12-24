package com.tickmate.platform.biz.chat.mapper;

import com.tickmate.platform.api.chat.entity.ChatSession;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

/**
 * 对话会话表 Mapper
 *
 * @author hguanchao
 */
@Mapper
public interface ChatSessionMapper extends BaseMapper<ChatSession> {

    @Select("""
            UPDATE ts_chat_session
            SET next_seq = next_seq + 1,
                update_time = now()
            WHERE id = #{sessionId}
              AND is_deleted = 0
            RETURNING next_seq
            """)
    Long nextSeq(@Param("sessionId") Long sessionId);
}
