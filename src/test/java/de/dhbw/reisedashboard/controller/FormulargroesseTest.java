package de.dhbw.reisedashboard.controller;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTimeoutPreemptively;

/**
 * Die Grenze fuer Formulardaten setzt Tomcat durch, MockMvc kennt sie nicht. Deshalb laeuft hier
 * ein echter Server auf einem freien Port, mit eigener Datenbank, damit er den anderen Tests
 * nicht die Tabellen neu anlegt. Der Wert steht wie in der application.properties des Betriebs.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = {
        "server.tomcat.max-http-form-post-size=16KB",
        "spring.datasource.url=jdbc:h2:mem:formulartest;DB_CLOSE_DELAY=-1"})
class FormulargroesseTest {

    @Value("${local.server.port}")
    private int port;

    // Ohne die Grenze rechnet der Server an 600 000 Ziffern rund zehn Sekunden.
    @Test
    void uebergrossesFormularWirdSofortAbgewiesen() throws Exception {
        HttpRequest anfrage = HttpRequest.newBuilder(URI.create("http://localhost:" + port + "/login"))
                .header("Content-Type", "application/x-www-form-urlencoded")
                .POST(HttpRequest.BodyPublishers.ofString("benutzerId=" + "9".repeat(600_000)))
                .build();

        HttpResponse<Void> antwort = assertTimeoutPreemptively(Duration.ofSeconds(5),
                () -> HttpClient.newHttpClient().send(anfrage, HttpResponse.BodyHandlers.discarding()));

        assertEquals(413, antwort.statusCode());
    }
}
