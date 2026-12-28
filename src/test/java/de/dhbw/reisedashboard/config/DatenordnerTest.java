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

/**
 * Startet die Anwendung mit der application.properties des Betriebs statt mit der der Tests und
 * gibt ihr einen Datenordner vor. Die anderen Tests laufen gegen die In-Memory-Datenbank und
 * sehen deshalb nicht, ob die Datei am vorgegebenen Ort landet und einen Neustart uebersteht.
 * Der Ordner ist ein Wegwerf-Ordner von JUnit, die echte Datei unter ./data bleibt unberuehrt.
 * Dazu die Sitzungsdauer, die ebenfalls nur in der application.properties des Betriebs steht.
 */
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
        // Eine reisedashboard.trace.db daneben ist hier kein Fehler: Maven laesst die Tests mit
        // eingeschalteten Java-Assertions laufen, und dann bricht H2 2.4.240 das Aufraeumen der
        // Datei beim Schliessen manchmal mit einer eigenen Assertion ab (FreeSpaceBitSet). Im
        // Betrieb sind Assertions aus. Entscheidend ist, dass die Daten danach noch da sind.

        try (ConfigurableApplicationContext zweiterStart = starte()) {
            assertTrue(zweiterStart.getBean(BenutzerRepository.class).findById(profilId).isPresent());
        }
    }

    // Gefragt wird der laufende Server und nicht die Einstellung: so faellt auch auf, wenn der
    // Wert zwar in der Datei steht, aber nicht bei Tomcat ankommt. Ohne Angabe waeren es 30 Minuten.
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
