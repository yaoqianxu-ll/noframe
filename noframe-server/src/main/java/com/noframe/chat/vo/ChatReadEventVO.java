package com.noframe.chat.vo;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 已读游标变化事件。
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class ChatReadEventVO {

    private Long roomId;

    private Long userId;

    private String nickname;

    private Long lastReadMessageId;
}
