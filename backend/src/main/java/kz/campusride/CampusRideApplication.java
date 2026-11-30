package kz.campusride;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.autoconfigure.security.servlet.UserDetailsServiceAutoConfiguration;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

/**
 * Entry point of the CampusRide REST API. The default in-memory user is excluded:
 * authentication works only through JWT issued by AuthService.
 */
@SpringBootApplication(exclude = UserDetailsServiceAutoConfiguration.class)
@ConfigurationPropertiesScan
public class CampusRideApplication {

    public static void main(String[] args) {
        SpringApplication.run(CampusRideApplication.class, args);
    }
}
