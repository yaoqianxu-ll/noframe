package com.noframe.chat.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.noframe.chat.entity.ChatMessage;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface ChatMessageMapper extends BaseMapper<ChatMessage> {

    @Select("""
            <script>
            SELECT * FROM chat_message
            WHERE room_id = #{roomId}
            <if test="beforeId != null">AND id &lt; #{beforeId}</if>
            ORDER BY id DESC
            LIMIT #{pageSize}
            </script>
            """)
    List<ChatMessage> selectBefore(@Param("roomId") Long roomId,
                                   @Param("beforeId") Long beforeId,
                                   @Param("pageSize") int pageSize);

    @Select("""
            SELECT COUNT(*) FROM chat_message
            WHERE room_id = #{roomId} AND sender_id != #{userId} AND id > #{lastReadId}
            """)
    long countUnread(@Param("roomId") Long roomId,
                     @Param("userId") Long userId,
                     @Param("lastReadId") Long lastReadId);

    @Select("SELECT * FROM chat_message WHERE client_msg_id = #{clientMsgId} LIMIT 1")
    ChatMessage selectByClientMsgId(@Param("clientMsgId") String clientMsgId);
}
