package de.dhbw.reisedashboard.controller;

import de.dhbw.reisedashboard.model.Benutzer;
import de.dhbw.reisedashboard.repository.BenutzerRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Fremde Seiten und fremde Hostnamen bekommen 403. MockMvc ist http://localhost. */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class FremdeHerkunftTest {

    private static final String FREMD = "http://fremde-seite.example";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private BenutzerRepository benutzerRepository;

    @Test
    void fremdeSeiteKannKeinProfilAnlegen() throws Exception {
        long vorher = benutzerRepository.count();

        mockMvc.perform(post("/benutzer/neu").header("Origin", FREMD)
                        .param("vorname", "Fremd").param("nachname", "Angelegt"))
                .andExpect(status().isForbidden());

        assertEquals(vorher, benutzerRepository.count());
    }

    @Test
    void fremdeSeiteKannNichtAnmelden() throws Exception {
        Benutzer benutzer = benutzerRepository.save(new Benutzer("Herkunft", "Test", 0));

        mockMvc.perform(post("/login").header("Origin", FREMD)
                        .param("benutzerId", String.valueOf(benutzer.getBenutzerID())))
                .andExpect(status().isForbidden());
    }

    @Test
    void fremdeSeiteKannNichtAbmelden() throws Exception {
        mockMvc.perform(post("/logout").header("Origin", FREMD))
                .andExpect(status().isForbidden());
    }

    @Test
    void herkunftNullWirdAbgewiesen() throws Exception {
        mockMvc.perform(post("/logout").header("Origin", "null"))
                .andExpect(status().isForbidden());
    }

    @Test
    void gleicherRechnerAndererPortIstFremd() throws Exception {
        mockMvc.perform(post("/logout").header("Origin", "http://localhost:8081"))
                .andExpect(status().isForbidden());
    }

    @Test
    void fremderRefererOhneOriginWirdAbgewiesen() throws Exception {
        mockMvc.perform(post("/logout").header("Referer", FREMD + "/seite.html"))
                .andExpect(status().isForbidden());
    }

    @Test
    void eigenerRefererOhneOriginGehtDurch() throws Exception {
        mockMvc.perform(post("/logout").header("Referer", "http://localhost/login"))
                .andExpect(status().is3xxRedirection());
    }

    @Test
    void eigeneHerkunftGehtDurch() throws Exception {
        long vorher = benutzerRepository.count();

        mockMvc.perform(post("/benutzer/neu").header("Origin", "http://localhost")
                        .param("vorname", "Eigen").param("nachname", "Angelegt"))
                .andExpect(status().is3xxRedirection());

        assertEquals(vorher + 1, benutzerRepository.count());
    }

    @Test
    void anfrageOhneOriginGehtDurch() throws Exception {
        mockMvc.perform(post("/logout"))
                .andExpect(status().is3xxRedirection());
    }

    @Test
    void fremderHostnameWirdAuchLesendAbgewiesen() throws Exception {
        // fremder Name, der aufs Geraet zeigt
        mockMvc.perform(get("http://fremde-seite.example/login"))
                .andExpect(status().isForbidden());
        mockMvc.perform(post("http://fremde-seite.example/logout").header("Origin", FREMD))
                .andExpect(status().isForbidden());
    }

    @Test
    void ipAdresseAlsHostGehtDurch() throws Exception {
        mockMvc.perform(get("http://192.168.178.20:8080/login"))
                .andExpect(status().isOk());
        mockMvc.perform(post("http://192.168.178.20:8080/logout").header("Origin", "http://192.168.178.20:8080"))
                .andExpect(status().is3xxRedirection());
    }

    @Test
    void lesendeAnfrageBleibtErlaubt() throws Exception {
        mockMvc.perform(get("/login").header("Origin", FREMD))
                .andExpect(status().isOk());
    }
}
