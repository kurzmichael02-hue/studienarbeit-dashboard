package de.dhbw.reisedashboard.config;

import de.dhbw.reisedashboard.ReisedashboardApplication;
import de.dhbw.reisedashboard.model.Benutzer;
import de.dhbw.reisedashboard.repository.BenutzerRepository;
import jakarta.servlet.ServletContext;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.context.ConfigurableApplicationContext;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Startet mit der application.properties des Betriebs, der Datenordner ist ein Wegwerf-Ordner von JUnit. */
class DatenordnerTest {

    @TempDir
    Path ordner;

    @Test
    void datenLiegenImVorgegebenenOrdnerUndUeberstehenDenNeustart() {
        Integer profilId;
        try (ConfigurableApplicationContext ersterStart = starte()) {
            BenutzerRepository profile = ersterStart.getBean(BenutzerRepository.class);
            profilId = profile.save(new Benutzer("Neustart", "Test", 0)).getBenutzerID();
        }

        assertTrue(Files.exists(ordner.resolve("reisedashboard.mv.db")));
        // eine reisedashboard.trace.db daneben ist kein Fehler: H2 2.4.240 bricht das Aufraeumen
        // unter Java-Assertions (Maven-Tests) manchmal ab, im Betrieb sind die aus

        try (ConfigurableApplicationContext zweiterStart = starte()) {
            assertTrue(zweiterStart.getBean(BenutzerRepository.class).findById(profilId).isPresent());
        }
    }

    // gefragt wird der laufende Server, nicht die Einstellung; ohne Angabe waeren es 30 Minuten
    @Test
    void sitzungLaeuftImBetriebErstNachZwoelfStundenAb() {
        try (ConfigurableApplicationContext start = starte()) {
            assertEquals(12 * 60, start.getBean(ServletContext.class).getSessionTimeout());
        }
    }

    private ConfigurableApplicationContext starte() {
        // H2 will den Pfad mit Schraegstrichen, auch unter Windows.
        String pfad = ordner.toAbsolutePath().toString().replace('\\', '/');
        return new SpringApplicationBuilder(ReisedashboardApplication.class).run(
                "--spring.config.location=file:src/main/resources/application.properties",
                "--reisedashboard.datenordner=" + pfad,
                "--server.port=0");
    }
}
