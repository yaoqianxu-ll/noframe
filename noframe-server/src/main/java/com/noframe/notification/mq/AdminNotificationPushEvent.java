package com.noframe.notification.mq;

import com.noframe.notification.vo.AdminNotificationVO;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * 管理端审核通知实时推送事件。
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class AdminNotificationPushEvent {

    private List<Long> userIds;

    private List<AdminNotificationVO> notifications;
}
