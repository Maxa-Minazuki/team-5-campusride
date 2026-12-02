package kz.campusride.telegram;

import java.security.SecureRandom;
import java.util.Base64;
import java.util.Optional;
import kz.campusride.common.ConflictException;
import kz.campusride.config.CampusRideProperties;
import kz.campusride.telegram.TelegramClient.IncomingMessage;
import kz.campusride.user.User;
import kz.campusride.user.UserRepository;
import kz.campusride.user.UserService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Linking a CampusRide account with a Telegram chat. The site gives the user a deep link
 * {@code t.me/<bot>?start=<code>}; when the user presses Start, the bot receives
 * "/start code" and the chat is bound to the account that owns the one-time code.
 */
@Service
public class TelegramService {

    private static final Logger log = LoggerFactory.getLogger(TelegramService.class);
    private static final int CODE_BYTES = 12;
    private static final String START = "/start";

    private final UserService userService;
    private final UserRepository userRepository;
    private final Optional<TelegramClient> client;
    private final CampusRideProperties.Telegram settings;
    private final SecureRandom random = new SecureRandom();

    public TelegramService(UserService userService, UserRepository userRepository, Optional<TelegramClient> client,
                           CampusRideProperties properties) {
        this.userService = userService;
        this.userRepository = userRepository;
        this.client = client;
        this.settings = properties.telegram();
    }

    @Transactional(readOnly = true)
    public Status status(Long userId) {
        return new Status(settings.enabled(), userService.require(userId).isTelegramLinked(),
                settings.enabled() ? settings.botUsername() : null);
    }

    @Transactional
    public LinkResponse startLink(Long userId) {
        if (!settings.enabled()) {
            throw new ConflictException("TELEGRAM_DISABLED", "Telegram bot is not configured on this server");
        }
        String code = newCode();
        userService.require(userId).startTelegramLink(code);
        return new LinkResponse("https://t.me/" + settings.botUsername() + "?start=" + code);
    }

    @Transactional
    public void unlink(Long userId) {
        userService.require(userId).unlinkTelegram();
    }

    /**
     * Handles one message sent to the bot: binds the chat on "/start code", greets otherwise.
     *
     * @param message incoming message
     */
    @Transactional
    public void handle(IncomingMessage message) {
        if (message.chatId() == 0 || client.isEmpty()) {
            return;
        }
        String text = message.text().strip();
        if (!text.startsWith(START)) {
            client.get().sendMessage(message.chatId(), TelegramMessages.HELLO);
            return;
        }
        String code = text.substring(START.length()).strip();
        Optional<User> owner = code.isEmpty() ? Optional.empty() : userRepository.findByTelegramLinkCode(code);
        if (owner.isEmpty()) {
            client.get().sendMessage(message.chatId(), TelegramMessages.UNKNOWN_CODE);
            return;
        }
        // One chat receives notifications of one account: a re-link moves the chat to the new owner.
        userRepository.findByTelegramChatId(message.chatId()).ifPresent(previous -> {
            previous.unlinkTelegram();
            userRepository.flush();
        });
        owner.get().linkTelegram(message.chatId());
        log.info("Telegram linked for user {}", owner.get().getId());
        client.get().sendMessage(message.chatId(), TelegramMessages.LINKED);
    }

    private String newCode() {
        byte[] bytes = new byte[CODE_BYTES];
        random.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    /**
     * Telegram state shown in the profile.
     *
     * @param available   whether a bot is configured on the server
     * @param linked      whether the current user receives notifications in Telegram
     * @param botUsername bot username, when available
     */
    public record Status(boolean available, boolean linked, String botUsername) {
    }

    /**
     * Deep link that opens the bot.
     *
     * @param url t.me link with the one-time code
     */
    public record LinkResponse(String url) {
    }
}
