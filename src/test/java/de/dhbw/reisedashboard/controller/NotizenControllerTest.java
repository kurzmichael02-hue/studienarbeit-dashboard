package de.dhbw.reisedashboard.controller;

import de.dhbw.reisedashboard.config.LoginInterceptor;
import de.dhbw.reisedashboard.model.Benutzer;
import de.dhbw.reisedashboard.model.Notizen;
import de.dhbw.reisedashboard.repository.BenutzerRepository;
import de.dhbw.reisedashboard.service.NotizenService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Prueft das Anlegen und Loeschen von Notizen ueber die Route: die eigene geht weg, eine fremde
 * oder unbekannte gibt 404, und es bleibt stehen, was da war.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class NotizenControllerTest {

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private BenutzerRepository benutzerRepository;
    @Autowired
    private NotizenService notizenService;

    private Benutzer michael;
    private Benutzer schayan;

    @BeforeEach
    void anlegen() {
        michael = benutzerRepository.save(new Benutzer("Michael", "Kurz", 0));
        schayan = benutzerRepository.save(new Benutzer("Schayan", "Goudarzi", 0));
    }

    private MockHttpSession sessionVon(Benutzer benutzer) {
        MockHttpSession session = new MockHttpSession();
        session.setAttribute(LoginInterceptor.SESSION_BENUTZER, benutzer.getBenutzerID());
        return session;
    }

    @Test
    void eigeneNotizLoeschenLeitetZurueckAufDieListe() throws Exception {
        Notizen notiz = notizenService.hinzufuegen(michael, "Reisepass verlaengern");

        mockMvc.perform(post("/notizen/" + notiz.getNotizID() + "/loeschen").session(sessionVon(michael)))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/notizen"));

        assertEquals(0, notizenService.notizenVon(michael).size());
    }

    @Test
    void notizAnlegenLeitetZurueckAufDieListe() throws Exception {
        mockMvc.perform(post("/notizen").session(sessionVon(michael)).param("inhalt", "Reisepass verlaengern"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/notizen"))
                .andExpect(flash().attributeCount(0));

        List<Notizen> notizen = notizenService.notizenVon(michael);
        assertEquals(1, notizen.size());
        assertEquals("Reisepass verlaengern", notizen.get(0).getInhalt());
        assertEquals(0, notizenService.notizenVon(schayan).size());
    }

    @Test
    void leereNotizLeitetZurueckUndGibtEineMeldungMit() throws Exception {
        mockMvc.perform(post("/notizen").session(sessionVon(michael)).param("inhalt", "   "))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/notizen"))
                .andExpect(flash().attribute("fehler", "Eine Notiz darf nicht leer sein."));

        assertEquals(0, notizenService.notizenVon(michael).size());
    }

    @Test
    void fremdeNotizLoeschenGibtVierNullVier() throws Exception {
        Notizen notiz = notizenService.hinzufuegen(michael, "Reisepass verlaengern");

        mockMvc.perform(post("/notizen/" + notiz.getNotizID() + "/loeschen").session(sessionVon(schayan)))
                .andExpect(status().isNotFound());

        assertEquals(1, notizenService.notizenVon(michael).size());
    }

    @Test
    void unbekannteNotizLoeschenGibtVierNullVier() throws Exception {
        notizenService.hinzufuegen(michael, "Reisepass verlaengern");

        mockMvc.perform(post("/notizen/999999/loeschen").session(sessionVon(michael)))
                .andExpect(status().isNotFound());

        assertEquals(1, notizenService.notizenVon(michael).size());
    }

    @Test
    void zuLangeNotizLeitetZurueckUndGibtEineMeldungMit() throws Exception {
        mockMvc.perform(post("/notizen").session(sessionVon(michael)).param("inhalt", "n".repeat(256)))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/notizen"))
                .andExpect(flash().attribute("fehler", "Eine Notiz darf höchstens 255 Zeichen haben."));

        assertEquals(0, notizenService.notizenVon(michael).size());
    }
}
