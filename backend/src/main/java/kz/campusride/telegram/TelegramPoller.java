package kz.campusride.telegram;

import java.util.Optional;
import kz.campusride.telegram.TelegramClient.IncomingMessage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClientException;

/**
 * Fetches messages sent to the bot (long polling without a public webhook, so it works on
 * a laptop behind NAT). Runs only when a bot token is configured.
 */
@Component
public class TelegramPoller {

    private static final Logger log = LoggerFactory.getLogger(TelegramPoller.class);

    private final Optional<TelegramClient> client;
    private final TelegramService service;
    private long offset;

    public TelegramPoller(Optional<TelegramClient> client, TelegramService service) {
        this.client = client;
        this.service = service;
    }

    @Scheduled(fixedDelayString = "${campusride.telegram.poll-interval:PT3S}")
    public void poll() {
        if (client.isEmpty()) {
            return;
        }
        try {
            for (IncomingMessage message : client.get().fetchMessages(offset)) {
                offset = message.updateId() + 1;
                handleSafely(message);
            }
        } catch (RestClientException ex) {
            log.warn("Telegram polling failed: {}", ex.getMessage());
        }
    }

    private void handleSafely(IncomingMessage message) {
        try {
            service.handle(message);
        } catch (RuntimeException ex) {
            log.warn("Could not handle Telegram update {}: {}", message.updateId(), ex.getMessage());
        }
    }
}
