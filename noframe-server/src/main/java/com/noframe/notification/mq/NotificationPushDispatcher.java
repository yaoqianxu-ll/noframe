package com.noframe.notification.mq;

import com.noframe.chat.service.ChatPushService;
import com.noframe.chat.vo.WsEnvelope;
import com.noframe.notification.vo.NotificationVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * 将通知推送给在线用户（Rabbit 消费者与本地降级共用）。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class NotificationPushDispatcher {

    private final ChatPushService chatPushService;

    public void dispatch(NotificationPushEvent event) {
        if (event == null || event.getUserIds() == null || event.getUserIds().isEmpty()) {
            return;
        }
        List<NotificationVO> notifications = event.getNotifications();
        for (int i = 0; i < event.getUserIds().size(); i++) {
            NotificationVO notification = null;
            if (notifications != null && i < notifications.size()) {
                notification = notifications.get(i);
            } else if (notifications != null && !notifications.isEmpty()) {
                notification = notifications.get(0);
            }
            if (notification == null) {
                continue;
            }
            try {
                chatPushService.pushToUsers(List.of(event.getUserIds().get(i)),
                        new WsEnvelope("NOTIFICATION", notification));
            } catch (RuntimeException e) {
                log.warn("推送通知失败: userId={}, error={}", event.getUserIds().get(i), e.getMessage());
            }
        }
    }
}
