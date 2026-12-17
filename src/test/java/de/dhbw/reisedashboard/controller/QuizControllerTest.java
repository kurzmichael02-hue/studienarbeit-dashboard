package de.dhbw.reisedashboard.controller;

import de.dhbw.reisedashboard.config.LoginInterceptor;
import de.dhbw.reisedashboard.model.Benutzer;
import de.dhbw.reisedashboard.model.Lektion;
import de.dhbw.reisedashboard.model.Sprache;
import de.dhbw.reisedashboard.model.Vokabel;
import de.dhbw.reisedashboard.repository.BenutzerRepository;
import de.dhbw.reisedashboard.repository.LektionRepository;
import de.dhbw.reisedashboard.repository.SpracheRepository;
import de.dhbw.reisedashboard.repository.VokabelRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrlPattern;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Prueft die Wege des QuizControllers: ohne Login kein Zugriff, und ein abgeschicktes Quiz leitet zum
 * Ergebnis. Die GET-Ansichten werden nicht gerendert, weil die Templates (Schayans Teil) noch fehlen.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class QuizControllerTest {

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

    private MockHttpSession session;
    private Lektion lektion;
    private Vokabel vokabel;

    @BeforeEach
    void anlegen() {
        Benutzer benutzer = benutzerRepository.save(new Benutzer("Michael", "Kurz", 0));
        Sprache sprache = spracheRepository.save(new Sprache("Testsprache"));
        lektion = lektionRepository.save(new Lektion(sprache, "Testlektion"));
        vokabel = vokabelRepository.save(new Vokabel(lektion, "Hallo", "Privet", "Privet"));
        session = new MockHttpSession();
        session.setAttribute(LoginInterceptor.SESSION_BENUTZER, benutzer.getBenutzerID());
    }

    @Test
    void ohneLoginKeinZugriffAufDasQuiz() throws Exception {
        mockMvc.perform(get("/quiz"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login"));
    }

    @Test
    void ohneLoginKeinZugriffAufDenHighscore() throws Exception {
        mockMvc.perform(get("/highscore"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login"));
    }

    @Test
    void abgeschicktesQuizLeitetZumErgebnis() throws Exception {
        mockMvc.perform(post("/quiz/lektion/" + lektion.getLektionID())
                        .session(session)
                        .param("vokabelId", String.valueOf(vokabel.getVokabelID()))
                        .param("antwort", "Hallo"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrlPattern("/quiz/ergebnis/*"));
    }
}
