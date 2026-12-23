package de.dhbw.reisedashboard.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;

@Configuration
public class ZeitConfig {

    // Die Uhr als Bean statt LocalDate.now() direkt im Service: so koennen die Tests das Datum
    // stellen und pruefen, ob eine Vokabel nach 1, 3, 7, 14 oder 30 Tagen wieder faellig ist.
    @Bean
    public Clock uhr() {
        return Clock.systemDefaultZone();
    }
}
