package com.expensetracker.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;

@Configuration
public class AppConfig {

    /**
     * Services read "today" from this clock instead of calling LocalDate.now() directly,
     * so tests can pin the date and get repeatable results.
     */
    @Bean
    public Clock clock() {
        return Clock.systemDefaultZone();
    }
}
