package de.dhbw.reisedashboard.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;

@Configuration
public class ZeitConfig {

    // Uhr als Bean, damit die Tests das Datum stellen koennen
    @Bean
    public Clock uhr() {
        return Clock.systemDefaultZone();
    }
}
