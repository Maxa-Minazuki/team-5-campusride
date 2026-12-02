package kz.campusride.notification;

import kz.campusride.notification.NotificationService.NotificationResponse;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Component;

/**
 * In-app channel: pushes the notification to the user's personal STOMP queue, so the bell
 * counter and the open pages update without reloading.
 */
@Component
public class WebSocketChannel implements NotificationChannel {

    static final String USER_QUEUE = "/queue/notifications";

    private final SimpMessagingTemplate messaging;

    public WebSocketChannel(SimpMessagingTemplate messaging) {
        this.messaging = messaging;
    }

    @Override
    public void deliver(Long userId, NotificationResponse notification) {
        messaging.convertAndSendToUser(String.valueOf(userId), USER_QUEUE, notification);
    }
}
