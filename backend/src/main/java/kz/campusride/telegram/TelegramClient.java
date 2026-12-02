package kz.campusride.telegram;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.List;
import java.util.Map;
import org.springframework.web.client.RestClient;

/**
 * Adapter over the Telegram Bot API: the rest of the application works with
 * {@link IncomingMessage} and plain strings, never with Telegram's JSON format.
 */
public class TelegramClient {

    private final RestClient client;
    private final String token;

    public TelegramClient(RestClient client, String token) {
        this.client = client;
        this.token = token;
    }

    public void sendMessage(long chatId, String text) {
        client.post()
                .uri("/bot{token}/sendMessage", token)
                .body(Map.of("chat_id", chatId, "text", text, "disable_web_page_preview", true))
                .retrieve()
                .toBodilessEntity();
    }

    /**
     * New text messages sent to the bot.
     *
     * @param offset id of the first update to return (last seen + 1)
     * @return messages in arrival order
     */
    public List<IncomingMessage> fetchMessages(long offset) {
        UpdatesResponse response = client.get()
                .uri("/bot{token}/getUpdates?offset={offset}&timeout=0&allowed_updates=[\"message\"]", token, offset)
                .retrieve()
                .body(UpdatesResponse.class);
        if (response == null || response.result() == null) {
            return List.of();
        }
        // Every update is returned (even stickers or photos) so the caller always moves the offset past it.
        return response.result().stream().map(Update::toMessage).toList();
    }

    /**
     * Text message received by the bot.
     *
     * @param updateId Telegram update id, used as the polling offset
     * @param chatId   chat to answer to
     * @param text     message text
     */
    public record IncomingMessage(long updateId, long chatId, String text) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    record UpdatesResponse(boolean ok, List<Update> result) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    record Update(@JsonProperty("update_id") long updateId, Message message) {

        IncomingMessage toMessage() {
            if (message == null || message.chat() == null || message.text() == null) {
                return new IncomingMessage(updateId, 0, "");
            }
            return new IncomingMessage(updateId, message.chat().id(), message.text());
        }
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    record Message(Chat chat, String text) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    record Chat(long id) {
    }
}
