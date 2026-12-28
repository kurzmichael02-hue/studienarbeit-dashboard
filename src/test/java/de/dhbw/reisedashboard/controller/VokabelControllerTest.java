package de.dhbw.reisedashboard.controller;

import de.dhbw.reisedashboard.config.LoginInterceptor;
import de.dhbw.reisedashboard.model.Benutzer;
import de.dhbw.reisedashboard.model.Lektion;
import de.dhbw.reisedashboard.model.Lernfortschritt;
import de.dhbw.reisedashboard.model.Sprache;
import de.dhbw.reisedashboard.model.Vokabel;
import de.dhbw.reisedashboard.repository.BenutzerRepository;
import de.dhbw.reisedashboard.repository.LektionRepository;
import de.dhbw.reisedashboard.repository.LernfortschrittRepository;
import de.dhbw.reisedashboard.repository.SpracheRepository;
import de.dhbw.reisedashboard.repository.VokabelRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Prueft die Wege des VokabelControllers: ohne Login kein Zugriff, eine beantwortete Vokabel
 * leitet zurueck zum Trainer und landet im richtigen Fach, unbekannte Kennungen geben 404.
 * Die GET-Ansichten werden nicht gerendert (Templates fehlen noch).
 */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class VokabelControllerTest {

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private BenutzerRepository benutzerRepository;
    @Autowired
    private SpracheRepository spracheRepository;
    @Autowired
    private LektionRepository lektionRepository;
    @Autowired
    private VokabelRepository vokabelRepository;
    @Autowired
    private LernfortschrittRepository lernfortschrittRepository;

    private MockHttpSession session;
    private Benutzer benutzer;
    private Lektion lektion;
    private Vokabel vokabel;

    @BeforeEach
    void anlegen() {
        benutzer = benutzerRepository.save(new Benutzer("Michael", "Kurz", 0));
        Sprache sprache = spracheRepository.save(new Sprache("Russisch"));
        lektion = lektionRepository.save(new Lektion(sprache, "Erste Woerter"));
        vokabel = vokabelRepository.save(new Vokabel(lektion, "Haus", "dom", "dom"));
        session = new MockHttpSession();
        session.setAttribute(LoginInterceptor.SESSION_BENUTZER, benutzer.getBenutzerID());
    }

    @Test
    void ohneLoginKeinZugriffAufDenTrainer() throws Exception {
        mockMvc.perform(get("/lernen"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login"));
    }

    @Test
    void beantworteteVokabelLeitetZurueckZumTrainer() throws Exception {
        mockMvc.perform(post("/lernen/lektion/" + lektion.getLektionID() + "/vokabel/" + vokabel.getVokabelID())
                        .session(session)
                        .param("richtig", "true"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/lernen/lektion/" + lektion.getLektionID()));

        // Eine neue Karte startet in Fach 1, richtig beantwortet liegt sie danach in Fach 2.
        Lernfortschritt fortschritt = lernfortschrittRepository.findByBenutzerAndVokabel(benutzer, vokabel).orElseThrow();
        assertEquals("2", fortschritt.getStatus());
        assertEquals(1, fortschritt.getWiederholungen());
    }

    @Test
    void falschBeantworteteVokabelBleibtInFachEins() throws Exception {
        mockMvc.perform(post("/lernen/lektion/" + lektion.getLektionID() + "/vokabel/" + vokabel.getVokabelID())
                        .session(session)
                        .param("richtig", "false"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/lernen/lektion/" + lektion.getLektionID()));

        Lernfortschritt fortschritt = lernfortschrittRepository.findByBenutzerAndVokabel(benutzer, vokabel).orElseThrow();
        assertEquals("1", fortschritt.getStatus());
        assertEquals(1, fortschritt.getWiederholungen());
    }

    @Test
    void unbekannteVokabelBeimBeantwortenGibt404() throws Exception {
        mockMvc.perform(post("/lernen/lektion/" + lektion.getLektionID() + "/vokabel/999999")
                        .session(session)
                        .param("richtig", "true"))
                .andExpect(status().isNotFound());

        assertTrue(lernfortschrittRepository.findByBenutzer(benutzer).isEmpty());
    }

    @Test
    void unbekannteLektionImTrainerGibt404() throws Exception {
        mockMvc.perform(get("/lernen/lektion/999999").session(session))
                .andExpect(status().isNotFound());
    }

    @Test
    void unbekannteSpracheGibt404() throws Exception {
        mockMvc.perform(get("/lernen/sprache/999999").session(session))
                .andExpect(status().isNotFound());
    }

    @Test
    void unbekannteLektionBeimBeantwortenGibt404() throws Exception {
        mockMvc.perform(post("/lernen/lektion/999999/vokabel/" + vokabel.getVokabelID())
                        .session(session)
                        .param("richtig", "true"))
                .andExpect(status().isNotFound());
    }

    @Test
    void vokabelAusAndererLektionGibt404() throws Exception {
        Lektion andere = lektionRepository.save(new Lektion(lektion.getSprache(), "Zahlen"));
        mockMvc.perform(post("/lernen/lektion/" + andere.getLektionID() + "/vokabel/" + vokabel.getVokabelID())
                        .session(session)
                        .param("richtig", "true"))
                .andExpect(status().isNotFound());
    }
}
