package de.dhbw.reisedashboard.controller;

import de.dhbw.reisedashboard.config.LoginInterceptor;
import de.dhbw.reisedashboard.model.Benutzer;
import de.dhbw.reisedashboard.model.Lektion;
import de.dhbw.reisedashboard.model.Quiz;
import de.dhbw.reisedashboard.model.Sprache;
import de.dhbw.reisedashboard.model.Vokabel;
import de.dhbw.reisedashboard.repository.BenutzerRepository;
import de.dhbw.reisedashboard.repository.LektionRepository;
import de.dhbw.reisedashboard.repository.QuizRepository;
import de.dhbw.reisedashboard.repository.SpracheRepository;
import de.dhbw.reisedashboard.repository.VokabelRepository;
import de.dhbw.reisedashboard.service.QuizAuswertung;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Prueft die Wege des QuizControllers: ohne Login kein Zugriff, ein abgeschicktes Quiz leitet zum
 * Ergebnis (mit der Auswertung je Frage als Flash-Attribut), und die Antworten kommen ueber die
 * Felder "antwort_<vokabelID>" bei der richtigen Frage an. Die GET-Ansichten werden nicht gerendert,
 * weil die Templates (Schayans Teil) noch fehlen.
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
    @Autowired
    private QuizRepository quizRepository;

    private MockHttpSession session;
    private Benutzer benutzer;
    private Sprache sprache;
    private Lektion lektion;
    private Vokabel hallo;
    private Vokabel danke;
    private Vokabel jaBitte;

    @BeforeEach
    void anlegen() {
        benutzer = benutzerRepository.save(new Benutzer("Michael", "Kurz", 0));
        sprache = spracheRepository.save(new Sprache("Testsprache"));
        lektion = lektionRepository.save(new Lektion(sprache, "Testlektion"));
        hallo = vokabelRepository.save(new Vokabel(lektion, "Hallo", "Privet", "Privet"));
        danke = vokabelRepository.save(new Vokabel(lektion, "Danke", "Spasibo", "Spasibo"));
        jaBitte = vokabelRepository.save(new Vokabel(lektion, "Ja, bitte", "Da, pozhalujsta", "Da, pozhalujsta"));
        session = sessionVon(benutzer);
    }

    private MockHttpSession sessionVon(Benutzer profil) {
        MockHttpSession neu = new MockHttpSession();
        neu.setAttribute(LoginInterceptor.SESSION_BENUTZER, profil.getBenutzerID());
        return neu;
    }

    private String feld(Vokabel vokabel) {
        return "antwort_" + vokabel.getVokabelID();
    }

    // Die Quiz-Runden des Testprofils. Eine eigene Abfrage dafuer hat das Repository nicht, die App
    // selbst braucht nur die einzelne Runde.
    private List<Quiz> rundenDesBenutzers() {
        return quizRepository.findAll().stream()
                .filter(quiz -> quiz.getBenutzer().getBenutzerID().equals(benutzer.getBenutzerID()))
                .toList();
    }

    // Die eine Quiz-Runde, die der Test gerade abgeschickt hat.
    private Quiz gespeichertesQuiz() {
        List<Quiz> runden = rundenDesBenutzers();
        assertEquals(1, runden.size());
        return runden.get(0);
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
                        .param(feld(hallo), "Hallo")
                        .param(feld(danke), "Danke")
                        .param(feld(jaBitte), "Ja, bitte"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/quiz/ergebnis/" + gespeichertesQuiz().getQuizID()));

        assertEquals(3, gespeichertesQuiz().getPunkte());
        assertEquals(3, gespeichertesQuiz().getAnzahlFragen());
    }

    @Test
    void auswertungJeFrageGehtAlsFlashAttributMitZurErgebnisseite() throws Exception {
        // Eine richtig, eine falsch, eine offen.
        MvcResult ergebnis = mockMvc.perform(post("/quiz/lektion/" + lektion.getLektionID())
                        .session(session)
                        .param(feld(hallo), "Hallo")
                        .param(feld(danke), "Hallo"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/quiz/ergebnis/" + gespeichertesQuiz().getQuizID()))
                .andExpect(flash().attributeCount(1))
                .andExpect(flash().attributeExists("auswertung"))
                .andReturn();

        Object auswertung = ergebnis.getFlashMap().get("auswertung");
        assertEquals(3, ((List<?>) auswertung).size());
        assertTrue(((List<?>) auswertung).containsAll(List.of(
                new QuizAuswertung.Antwort("Privet", "Hallo", "Hallo", true),
                new QuizAuswertung.Antwort("Spasibo", "Hallo", "Danke", false),
                new QuizAuswertung.Antwort("Da, pozhalujsta", "", "Ja, bitte", false))));
        assertEquals(1, gespeichertesQuiz().getPunkte());
    }

    @Test
    void ausgelasseneFrageVerschiebtDieAnderenAntwortenNicht() throws Exception {
        // Die erste Frage bleibt offen, der Browser schickt ihr Feld dann gar nicht mit.
        mockMvc.perform(post("/quiz/lektion/" + lektion.getLektionID())
                        .session(session)
                        .param(feld(danke), "Danke")
                        .param(feld(jaBitte), "Ja, bitte"))
                .andExpect(status().is3xxRedirection());

        assertEquals(2, gespeichertesQuiz().getPunkte());
        assertEquals(3, gespeichertesQuiz().getAnzahlFragen());
    }

    @Test
    void antwortMitKommaWirdRichtigGewertet() throws Exception {
        mockMvc.perform(post("/quiz/lektion/" + lektion.getLektionID())
                        .session(session)
                        .param(feld(jaBitte), "Ja, bitte"))
                .andExpect(status().is3xxRedirection());

        assertEquals(1, gespeichertesQuiz().getPunkte());
        assertEquals(3, gespeichertesQuiz().getAnzahlFragen());
    }

    @Test
    void abgabeOhneAntwortenGibtNullVonAllenFragen() throws Exception {
        mockMvc.perform(post("/quiz/lektion/" + lektion.getLektionID()).session(session))
                .andExpect(status().is3xxRedirection());

        assertEquals(0, gespeichertesQuiz().getPunkte());
        assertEquals(3, gespeichertesQuiz().getAnzahlFragen());
    }

    @Test
    void antwortZuFremderVokabelWirdIgnoriert() throws Exception {
        Lektion andereLektion = lektionRepository.save(new Lektion(sprache, "Andere Lektion"));
        Vokabel fremd = vokabelRepository.save(new Vokabel(andereLektion, "Wasser", "Voda", "Voda"));

        mockMvc.perform(post("/quiz/lektion/" + lektion.getLektionID())
                        .session(session)
                        .param(feld(hallo), "Hallo")
                        .param(feld(fremd), "Wasser")
                        .param("antwort_999999", "Hallo")
                        .param("antwort_abc", "Hallo"))
                .andExpect(status().is3xxRedirection());

        assertEquals(1, gespeichertesQuiz().getPunkte());
        assertEquals(3, gespeichertesQuiz().getAnzahlFragen());
    }

    @Test
    void fremdesQuizErgebnisGibtVierNullVier() throws Exception {
        Quiz quiz = quizRepository.save(new Quiz(benutzer, lektion, 2, 3));
        Benutzer anderer = benutzerRepository.save(new Benutzer("Schayan", "Goudarzi", 0));

        mockMvc.perform(get("/quiz/ergebnis/" + quiz.getQuizID()).session(sessionVon(anderer)))
                .andExpect(status().isNotFound());
    }

    @Test
    void unbekanntesQuizErgebnisGibtVierNullVier() throws Exception {
        mockMvc.perform(get("/quiz/ergebnis/999999").session(session))
                .andExpect(status().isNotFound());
    }

    @Test
    void unbekannteSpracheGibtVierNullVier() throws Exception {
        mockMvc.perform(get("/quiz/sprache/999999").session(session))
                .andExpect(status().isNotFound());
    }

    @Test
    void unbekannteLektionImQuizGibtVierNullVier() throws Exception {
        mockMvc.perform(get("/quiz/lektion/999999").session(session))
                .andExpect(status().isNotFound());
    }

    @Test
    void quizZuUnbekannterLektionAbschickenGibtVierNullVierUndSpeichertNichts() throws Exception {
        mockMvc.perform(post("/quiz/lektion/999999")
                        .session(session)
                        .param(feld(hallo), "Hallo"))
                .andExpect(status().isNotFound());

        assertEquals(0, rundenDesBenutzers().size());
    }
}
