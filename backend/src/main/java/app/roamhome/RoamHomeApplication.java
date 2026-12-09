package app.roamhome;

import app.roamhome.common.RoamHomeProperties;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;

@SpringBootApplication
@EnableConfigurationProperties(RoamHomeProperties.class)
public class RoamHomeApplication {

    public static void main(String[] args) {
        SpringApplication.run(RoamHomeApplication.class, args);
    }
}
