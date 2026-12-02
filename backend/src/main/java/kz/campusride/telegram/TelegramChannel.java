package kz.campusride.telegram;

import java.util.Optional;
import kz.campusride.config.CampusRideProperties;
import kz.campusride.notification.NotificationChannel;
import kz.campusride.notification.NotificationService.NotificationResponse;
import kz.campusride.user.UserRepository;
import org.springframework.stereotype.Component;

/**
 * Notification channel that duplicates notifications to Telegram for users who linked the
 * bot. Does nothing when no bot is configured.
 */
@Component
public class TelegramChannel implements NotificationChannel {

    private final Optional<TelegramClient> client;
    private final UserRepository userRepository;
    private final String publicUrl;

    public TelegramChannel(Optional<TelegramClient> client, UserRepository userRepository,
                           CampusRideProperties properties) {
        this.client = client;
        this.userRepository = userRepository;
        this.publicUrl = properties.publicUrl();
    }

    @Override
    public void deliver(Long userId, NotificationResponse notification) {
        if (client.isEmpty()) {
            return;
        }
        userRepository.findById(userId)
                .map(user -> user.getTelegramChatId())
                .ifPresent(chatId -> client.get().sendMessage(chatId,
                        TelegramMessages.format(notification, publicUrl)));
    }
}
