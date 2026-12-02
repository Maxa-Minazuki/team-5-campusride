package kz.campusride.notification;

import java.time.Clock;
import java.time.Instant;
import java.util.List;
import kz.campusride.common.AfterCommit;
import kz.campusride.common.NotFoundException;
import kz.campusride.common.PageResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Stores notifications and hands each new one to every {@link NotificationChannel}
 * (in-app push, Telegram) after the transaction commits.
 */
@Service
public class NotificationService {

    private static final Logger log = LoggerFactory.getLogger(NotificationService.class);

    private final NotificationRepository repository;
    private final List<NotificationChannel> channels;
    private final Clock clock;

    public NotificationService(NotificationRepository repository, List<NotificationChannel> channels, Clock clock) {
        this.repository = repository;
        this.channels = List.copyOf(channels);
        this.clock = clock;
    }

    @Transactional
    public void notify(Long userId, NotificationType type, Long tripId, String actorName) {
        Instant now = clock.instant();
        Notification saved = repository.save(new Notification(userId, type, tripId, actorName, now));
        NotificationResponse payload = NotificationResponse.from(saved);
        AfterCommit.run(() -> channels.forEach(channel -> deliverSafely(channel, userId, payload)));
    }

    @Transactional(readOnly = true)
    public PageResponse<NotificationResponse> list(Long userId, Pageable pageable) {
        return PageResponse.from(repository.findByUserIdOrderByCreatedAtDescIdDesc(userId, pageable),
                NotificationResponse::from);
    }

    @Transactional(readOnly = true)
    public long unreadCount(Long userId) {
        return repository.countByUserIdAndReadFalse(userId);
    }

    /**
     * Marks one notification as read. Another user's notification is reported as missing
     * (404) so ids of foreign notifications are not revealed.
     *
     * @param userId         owner
     * @param notificationId notification id
     */
    @Transactional
    public void markRead(Long userId, Long notificationId) {
        repository.findByIdAndUserId(notificationId, userId)
                .orElseThrow(() -> new NotFoundException("NOTIFICATION_NOT_FOUND", "Notification not found"))
                .markRead();
    }

    @Transactional
    public int markAllRead(Long userId) {
        return repository.markAllRead(userId);
    }

    private static void deliverSafely(NotificationChannel channel, Long userId, NotificationResponse payload) {
        try {
            channel.deliver(userId, payload);
        } catch (RuntimeException ex) {
            log.warn("Channel {} failed for user {}: {}", channel.getClass().getSimpleName(), userId, ex.getMessage());
        }
    }

    /**
     * Notification view.
     *
     * @param id        id
     * @param type      type
     * @param tripId    related trip
     * @param actorName who caused it
     * @param read      read flag
     * @param createdAt time
     */
    public record NotificationResponse(Long id, NotificationType type, Long tripId, String actorName, boolean read,
                                       Instant createdAt) {

        static NotificationResponse from(Notification n) {
            return new NotificationResponse(n.getId(), n.getType(), n.getTripId(), n.getActorName(), n.isRead(),
                    n.getCreatedAt());
        }
    }
}
