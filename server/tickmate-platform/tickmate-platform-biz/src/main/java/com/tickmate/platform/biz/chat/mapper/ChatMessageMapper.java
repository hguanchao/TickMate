package com.tickmate.platform.biz.chat.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.tickmate.platform.api.chat.entity.ChatMessage;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

/**
 * 对话消息表 Mapper
 *
 * @author hguanchao
 */
@Mapper
public interface ChatMessageMapper extends BaseMapper<ChatMessage> {

    @Select("""
            SELECT *
            FROM ts_chat_message
            WHERE turn_id = #{turnId}
              AND role = #{role}
              AND is_deleted = 0
            LIMIT 1
            """)
    ChatMessage selectByTurnAndRole(@Param("turnId") Long turnId, @Param("role") String role);
}
