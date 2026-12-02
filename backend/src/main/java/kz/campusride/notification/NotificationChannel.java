package kz.campusride.notification;

import kz.campusride.notification.NotificationService.NotificationResponse;

/**
 * A way to deliver a stored notification to its user (in-app push, Telegram, …).
 * NotificationService hands every new notification to all channels after the transaction
 * commits; adding a channel (e-mail, SMS) is a new bean, nothing else changes.
 */
public interface NotificationChannel {

    /**
     * Delivers one notification. Must not throw: a broken channel must not affect others.
     *
     * @param userId       recipient
     * @param notification stored notification
     */
    void deliver(Long userId, NotificationResponse notification);
}
