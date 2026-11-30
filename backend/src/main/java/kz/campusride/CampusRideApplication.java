package kz.campusride;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

/**
 * Entry point of the CampusRide REST API.
 */
@SpringBootApplication
@ConfigurationPropertiesScan
public class CampusRideApplication {

    public static void main(String[] args) {
        SpringApplication.run(CampusRideApplication.class, args);
    }
}
