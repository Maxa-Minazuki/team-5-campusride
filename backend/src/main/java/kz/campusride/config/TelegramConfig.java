package kz.campusride.config;

import java.time.Duration;
import kz.campusride.telegram.TelegramClient;
import org.springframework.boot.autoconfigure.condition.ConditionalOnExpression;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

/**
 * Creates the Telegram client only when a bot token and username are configured; without
 * them every Telegram feature is quietly off.
 */
@Configuration
public class TelegramConfig {

    private static final Duration TIMEOUT = Duration.ofSeconds(10);

    @Bean
    @ConditionalOnExpression("'${campusride.telegram.bot-token:}' != ''"
            + " and '${campusride.telegram.bot-username:}' != ''")
    public TelegramClient telegramClient(RestClient.Builder builder, CampusRideProperties properties) {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(TIMEOUT);
        factory.setReadTimeout(TIMEOUT);
        RestClient client = builder.clone()
                .baseUrl(properties.telegram().apiUrl())
                .requestFactory(factory)
                .build();
        return new TelegramClient(client, properties.telegram().botToken());
    }
}
