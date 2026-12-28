package de.dhbw.reisedashboard.controller;

import de.dhbw.reisedashboard.model.Benutzer;
import de.dhbw.reisedashboard.repository.BenutzerRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Das Sitzungs-Cookie setzt Tomcat, MockMvc verschickt keins. Deshalb laeuft auch hier ein echter
 * Server auf einem freien Port mit eigener Datenbank. Der Wert steht wie in der
 * application.properties des Betriebs.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = {
        "server.servlet.session.cookie.same-site=strict",
        "spring.datasource.url=jdbc:h2:mem:cookietest;DB_CLOSE_DELAY=-1"})
class SitzungscookieTest {

    @Value("${local.server.port}")
    private int port;

    @Autowired
    private BenutzerRepository benutzerRepository;

    @Test
    void sitzungscookieTraegtSameSiteStrict() throws Exception {
        Benutzer benutzer = benutzerRepository.save(new Benutzer("Cookie", "Test", 0));
        HttpRequest anfrage = HttpRequest.newBuilder(URI.create("http://localhost:" + port + "/login"))
                .header("Content-Type", "application/x-www-form-urlencoded")
                .POST(HttpRequest.BodyPublishers.ofString("benutzerId=" + benutzer.getBenutzerID()))
                .build();

        HttpResponse<Void> antwort = HttpClient.newHttpClient().send(anfrage, HttpResponse.BodyHandlers.discarding());

        assertEquals(302, antwort.statusCode());
        String cookie = antwort.headers().firstValue("Set-Cookie").orElse("");
        assertTrue(cookie.startsWith("JSESSIONID="), cookie);
        assertTrue(cookie.contains("SameSite=Strict"), cookie);
    }
}
