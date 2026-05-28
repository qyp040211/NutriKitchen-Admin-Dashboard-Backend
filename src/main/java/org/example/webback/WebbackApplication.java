package org.example.webback;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class WebbackApplication {

    public static void main(String[] args) {
        SpringApplication.run(WebbackApplication.class, args);
    }

}
