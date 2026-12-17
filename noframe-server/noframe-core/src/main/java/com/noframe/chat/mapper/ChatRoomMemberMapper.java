package com.noframe.chat.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.noframe.chat.entity.ChatRoomMember;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface ChatRoomMemberMapper extends BaseMapper<ChatRoomMember> {

    @Select("""
            SELECT * FROM chat_room_member
            WHERE room_id = #{roomId} AND user_id = #{userId} AND status = 1
            LIMIT 1
            """)
    ChatRoomMember selectActiveMember(@Param("roomId") Long roomId, @Param("userId") Long userId);

    @Select("""
            SELECT * FROM chat_room_member
            WHERE room_id = #{roomId} AND status = 1
            ORDER BY FIELD(role, 'OWNER', 'ADMIN', 'MEMBER'), id
            """)
    List<ChatRoomMember> selectActiveMembers(@Param("roomId") Long roomId);

    @Select("SELECT user_id FROM chat_room_member WHERE room_id = #{roomId} AND status = 1")
    List<Long> selectActiveUserIds(@Param("roomId") Long roomId);

    @Select("SELECT COUNT(*) FROM chat_room_member WHERE room_id = #{roomId} AND status = 1")
    long countActiveMembers(@Param("roomId") Long roomId);
}
