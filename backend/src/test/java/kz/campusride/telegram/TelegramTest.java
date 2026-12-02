package kz.campusride.telegram;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.content;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import java.time.Instant;
import java.util.List;
import kz.campusride.notification.NotificationService.NotificationResponse;
import kz.campusride.notification.NotificationType;
import kz.campusride.telegram.TelegramClient.IncomingMessage;
import org.hamcrest.Matchers;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

@DisplayName("Adapter: Telegram Bot API")
class TelegramTest {

    private MockRestServiceServer server;
    private TelegramClient client;

    @BeforeEach
    void setUp() {
        RestClient.Builder builder = RestClient.builder().baseUrl("https://tg.test");
        server = MockRestServiceServer.bindTo(builder).build();
        client = new TelegramClient(builder.build(), "TOKEN");
    }

    @Test
    void shouldReturnEveryUpdate_soThatTheOffsetAlwaysMovesForward() {
        server.expect(requestTo(Matchers.startsWith("https://tg.test/botTOKEN/getUpdates?offset=5")))
                .andRespond(withSuccess("""
                        {"ok":true,"result":[
                          {"update_id":5,"message":{"chat":{"id":42},"text":"/start abc"}},
                          {"update_id":6,"message":{"chat":{"id":42},"sticker":{}}}]}
                        """, MediaType.APPLICATION_JSON));

        List<IncomingMessage> messages = client.fetchMessages(5);

        assertThat(messages).containsExactly(new IncomingMessage(5, 42, "/start abc"), new IncomingMessage(6, 0, ""));
    }

    @Test
    void shouldSendTextToChat() {
        server.expect(requestTo("https://tg.test/botTOKEN/sendMessage"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(content().string(Matchers.containsString("\"chat_id\":42")))
                .andRespond(withSuccess("{\"ok\":true}", MediaType.APPLICATION_JSON));

        client.sendMessage(42, "Сәлем");

        server.verify();
    }

    @Test
    void shouldFormatKazakhTextWithTripLink() {
        NotificationResponse n = new NotificationResponse(1L, NotificationType.BOOKING_REQUESTED, 7L, "Мадина", false,
                Instant.now());

        String text = TelegramMessages.format(n, "https://campusride.kz");

        assertThat(text).contains("Мадина сіздің сапарыңызға орын сұрады").endsWith("https://campusride.kz/trips/7");
    }
}
