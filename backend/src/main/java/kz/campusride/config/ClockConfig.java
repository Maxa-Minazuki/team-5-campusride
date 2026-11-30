package kz.campusride.config;

import java.time.Clock;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * Application clock and scheduled jobs. Services take time from this bean instead of
 * calling {@code Instant.now()} directly so that time-dependent rules are testable.
 */
@Configuration
@EnableScheduling
public class ClockConfig {

    @Bean
    public Clock clock() {
        return Clock.systemUTC();
    }
}
