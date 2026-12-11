package com.noframe.chat.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.noframe.chat.entity.ChatRoom;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface ChatRoomMapper extends BaseMapper<ChatRoom> {

    @Select("""
            SELECT r.* FROM chat_room r
            INNER JOIN chat_room_member m ON m.room_id = r.id
            WHERE m.user_id = #{userId} AND m.status = 1 AND r.status = 1
            ORDER BY r.last_message_time DESC, r.id DESC
            """)
    List<ChatRoom> selectRoomsByUser(@Param("userId") Long userId);

    @Select("""
            SELECT r.* FROM chat_room r
            INNER JOIN chat_room_member m1 ON m1.room_id = r.id AND m1.user_id = #{userId} AND m1.status = 1
            INNER JOIN chat_room_member m2 ON m2.room_id = r.id AND m2.user_id = #{targetId} AND m2.status = 1
            WHERE r.type = 'PRIVATE' AND r.status = 1
            ORDER BY r.id
            LIMIT 1
            """)
    ChatRoom selectPrivateRoom(@Param("userId") Long userId, @Param("targetId") Long targetId);
}
