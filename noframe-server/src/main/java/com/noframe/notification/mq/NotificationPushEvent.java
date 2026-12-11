package com.noframe.notification.mq;

import com.noframe.notification.vo.NotificationVO;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * 通知实时推送事件。
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class NotificationPushEvent {

    private List<Long> userIds;

    private List<NotificationVO> notifications;
}
