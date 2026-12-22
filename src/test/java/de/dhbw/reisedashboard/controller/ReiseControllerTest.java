package de.dhbw.reisedashboard.controller;

import de.dhbw.reisedashboard.config.LoginInterceptor;
import de.dhbw.reisedashboard.model.Benutzer;
import de.dhbw.reisedashboard.model.Packliste;
import de.dhbw.reisedashboard.model.Reise;
import de.dhbw.reisedashboard.model.Sprache;
import de.dhbw.reisedashboard.repository.BenutzerRepository;
import de.dhbw.reisedashboard.repository.SpracheRepository;
import de.dhbw.reisedashboard.service.ReiseService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrlPattern;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Prueft die Wege (Routen) des ReiseControllers: ohne Login kommt man nicht rein, und das
 * Anlegen einer Reise sowie das Nachtragen einer Ausgabe leiten auf die richtige Seite um.
 * Die GET-Ansichten werden hier nicht gerendert, weil die Thymeleaf-Templates noch fehlen.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class ReiseControllerTest {

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private BenutzerRepository benutzerRepository;
    @Autowired
    private SpracheRepository spracheRepository;
    @Autowired
    private ReiseService reiseService;

    private MockHttpSession session;
    private Benutzer benutzer;
    private Sprache sprache;

    @BeforeEach
    void anlegen() {
        benutzer = benutzerRepository.save(new Benutzer("Michael", "Kurz", 0));
        sprache = spracheRepository.save(new Sprache("Russisch"));
        session = new MockHttpSession();
        session.setAttribute(LoginInterceptor.SESSION_BENUTZER, benutzer.getBenutzerID());
    }

    @Test
    void ohneLoginKommtManNichtAufDieReisen() throws Exception {
        mockMvc.perform(get("/reisen"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login"));
    }

    @Test
    void reiseAnlegenLeitetAufDieDetailseite() throws Exception {
        mockMvc.perform(post("/reisen").session(session)
                        .param("spracheId", sprache.getSpracheID().toString())
                        .param("ziel", "Samara")
                        .param("land", "Russland")
                        .param("budget", "1000.00")
                        .param("startdatum", "2027-03-01")
                        .param("enddatum", "2027-03-14"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrlPattern("/reisen/*"));
    }

    @Test
    void ausgabeNachtragenLeitetZurueckAufDieReise() throws Exception {
        Reise reise = reiseService.reiseAnlegen(benutzer, sprache, "Tokio", "Japan",
                new BigDecimal("2000.00"), LocalDate.of(2027, 4, 1), LocalDate.of(2027, 4, 20));

        mockMvc.perform(post("/reisen/" + reise.getReiseID() + "/ausgabe").session(session)
                        .param("kategorie", "Flug")
                        .param("betrag", "300.00"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/reisen/" + reise.getReiseID()));
    }

    @Test
    void fremdeReiseGibtVierNullVier() throws Exception {
        Reise reise = reiseService.reiseAnlegen(benutzer, sprache, "Samara", "Russland",
                new BigDecimal("1000.00"), LocalDate.of(2027, 3, 1), LocalDate.of(2027, 3, 14));

        // Ein zweites Profil versucht, die Reise des ersten ueber die URL zu oeffnen.
        Benutzer anderer = benutzerRepository.save(new Benutzer("Schayan", "Goudarzi", 0));
        MockHttpSession andereSession = new MockHttpSession();
        andereSession.setAttribute(LoginInterceptor.SESSION_BENUTZER, anderer.getBenutzerID());

        mockMvc.perform(get("/reisen/" + reise.getReiseID()).session(andereSession))
                .andExpect(status().isNotFound());
    }

    @Test
    void enddatumVorStartdatumLeitetZurueckAufsFormular() throws Exception {
        mockMvc.perform(post("/reisen").session(session)
                        .param("spracheId", sprache.getSpracheID().toString())
                        .param("ziel", "Samara")
                        .param("land", "Russland")
                        .param("budget", "1000.00")
                        .param("startdatum", "2027-03-14")
                        .param("enddatum", "2027-03-01"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/reisen/neu"))
                .andExpect(flash().attribute("fehler", "Das Enddatum liegt vor dem Startdatum."));

        assertEquals(0, reiseService.reisenVonBenutzer(benutzer).size());
    }

    @Test
    void negativeAusgabeLeitetZurueckUndGibtEineMeldungMit() throws Exception {
        Reise reise = reiseService.reiseAnlegen(benutzer, sprache, "Tokio", "Japan",
                new BigDecimal("2000.00"), LocalDate.of(2027, 4, 1), LocalDate.of(2027, 4, 20));

        mockMvc.perform(post("/reisen/" + reise.getReiseID() + "/ausgabe").session(session)
                        .param("kategorie", "Flug")
                        .param("betrag", "-5.00"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/reisen/" + reise.getReiseID()))
                .andExpect(flash().attributeExists("fehler"));

        assertEquals(0, reiseService.ausgaben(reise).size());
    }

    @Test
    void unbekannteSpracheGibtVierNullVier() throws Exception {
        mockMvc.perform(post("/reisen").session(session)
                        .param("spracheId", "999999")
                        .param("ziel", "Samara")
                        .param("land", "Russland")
                        .param("budget", "1000.00")
                        .param("startdatum", "2027-03-01")
                        .param("enddatum", "2027-03-14"))
                .andExpect(status().isNotFound());
    }

    @Test
    void leeresZielLeitetZurueckAufsFormular() throws Exception {
        mockMvc.perform(post("/reisen").session(session)
                        .param("spracheId", sprache.getSpracheID().toString())
                        .param("ziel", "   ")
                        .param("land", "Russland")
                        .param("budget", "1000.00")
                        .param("startdatum", "2027-03-01")
                        .param("enddatum", "2027-03-14"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/reisen/neu"))
                .andExpect(flash().attribute("fehler", "Das Ziel darf nicht leer sein."));

        assertEquals(0, reiseService.reisenVonBenutzer(benutzer).size());
    }

    @Test
    void zuLangesLandLeitetZurueckAufsFormular() throws Exception {
        mockMvc.perform(post("/reisen").session(session)
                        .param("spracheId", sprache.getSpracheID().toString())
                        .param("ziel", "Samara")
                        .param("land", "l".repeat(256))
                        .param("budget", "1000.00")
                        .param("startdatum", "2027-03-01")
                        .param("enddatum", "2027-03-14"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/reisen/neu"))
                .andExpect(flash().attribute("fehler", "Das Land darf höchstens 255 Zeichen haben."));

        assertEquals(0, reiseService.reisenVonBenutzer(benutzer).size());
    }

    @Test
    void zuGrossesBudgetLeitetZurueckAufsFormular() throws Exception {
        mockMvc.perform(post("/reisen").session(session)
                        .param("spracheId", sprache.getSpracheID().toString())
                        .param("ziel", "Samara")
                        .param("land", "Russland")
                        .param("budget", "10000000000.00")
                        .param("startdatum", "2027-03-01")
                        .param("enddatum", "2027-03-14"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/reisen/neu"))
                .andExpect(flash().attribute("fehler", "Der Betrag ist zu groß."));

        assertEquals(0, reiseService.reisenVonBenutzer(benutzer).size());
    }

    @Test
    void aktivitaetImReisezeitraumLeitetZurueckAufDieReise() throws Exception {
        Reise reise = tokio();

        mockMvc.perform(post("/reisen/" + reise.getReiseID() + "/aktivitaet").session(session)
                        .param("datum", "2027-04-20")
                        .param("uhrzeit", "10:30")
                        .param("titel", "Senso-ji"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/reisen/" + reise.getReiseID()))
                .andExpect(flash().attributeCount(0));

        assertEquals(1, reiseService.tagesplan(reise).size());
    }

    @Test
    void aktivitaetAusserhalbDesReisezeitraumsLeitetZurueckUndGibtEineMeldungMit() throws Exception {
        Reise reise = tokio();

        mockMvc.perform(post("/reisen/" + reise.getReiseID() + "/aktivitaet").session(session)
                        .param("datum", "2027-04-21")
                        .param("uhrzeit", "10:30")
                        .param("titel", "Senso-ji"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/reisen/" + reise.getReiseID()))
                .andExpect(flash().attribute("fehler", "Die Aktivität liegt außerhalb des Reisezeitraums."));

        assertEquals(0, reiseService.tagesplan(reise).size());
    }

    @Test
    void aktivitaetOhneTitelLeitetZurueckUndGibtEineMeldungMit() throws Exception {
        Reise reise = tokio();

        mockMvc.perform(post("/reisen/" + reise.getReiseID() + "/aktivitaet").session(session)
                        .param("datum", "2027-04-02")
                        .param("uhrzeit", "10:30")
                        .param("titel", " "))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/reisen/" + reise.getReiseID()))
                .andExpect(flash().attribute("fehler", "Der Titel darf nicht leer sein."));

        assertEquals(0, reiseService.tagesplan(reise).size());
    }

    @Test
    void ausgabeOhneKategorieLeitetZurueckUndGibtEineMeldungMit() throws Exception {
        Reise reise = tokio();

        mockMvc.perform(post("/reisen/" + reise.getReiseID() + "/ausgabe").session(session)
                        .param("kategorie", "")
                        .param("betrag", "12.50"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/reisen/" + reise.getReiseID()))
                .andExpect(flash().attribute("fehler", "Die Kategorie darf nicht leer sein."));

        assertEquals(0, reiseService.ausgaben(reise).size());
    }

    @Test
    void zuGrosseAusgabeLeitetZurueckUndGibtEineMeldungMit() throws Exception {
        Reise reise = tokio();

        mockMvc.perform(post("/reisen/" + reise.getReiseID() + "/ausgabe").session(session)
                        .param("kategorie", "Flug")
                        .param("betrag", "10000000000"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/reisen/" + reise.getReiseID()))
                .andExpect(flash().attribute("fehler", "Der Betrag ist zu groß."));

        assertEquals(0, reiseService.ausgaben(reise).size());
    }

    @Test
    void packeintragOhneBezeichnungLeitetZurueckUndGibtEineMeldungMit() throws Exception {
        Reise reise = tokio();

        mockMvc.perform(post("/reisen/" + reise.getReiseID() + "/packliste").session(session)
                        .param("bezeichnung", "  "))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/reisen/" + reise.getReiseID()))
                .andExpect(flash().attribute("fehler", "Die Bezeichnung darf nicht leer sein."));

        assertEquals(0, reiseService.packliste(reise).size());
    }

    @Test
    void zuLangerPackeintragLeitetZurueckUndGibtEineMeldungMit() throws Exception {
        Reise reise = tokio();

        mockMvc.perform(post("/reisen/" + reise.getReiseID() + "/packliste").session(session)
                        .param("bezeichnung", "b".repeat(256)))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/reisen/" + reise.getReiseID()))
                .andExpect(flash().attribute("fehler", "Die Bezeichnung darf höchstens 255 Zeichen haben."));

        assertEquals(0, reiseService.packliste(reise).size());
    }

    @Test
    void packeintragUmschaltenHaktDenEintragAb() throws Exception {
        Reise reise = tokio();
        Packliste eintrag = reiseService.packeintragHinzufuegen(reise, "Reisepass");

        mockMvc.perform(post("/reisen/" + reise.getReiseID() + "/packliste/" + eintrag.getPackeintragID() + "/umschalten")
                        .session(session))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/reisen/" + reise.getReiseID()));

        assertTrue(reiseService.packliste(reise).get(0).getErledigt());
    }

    @Test
    void unbekannterPackeintragGibtVierNullVier() throws Exception {
        Reise reise = tokio();

        mockMvc.perform(post("/reisen/" + reise.getReiseID() + "/packliste/999999/umschalten").session(session))
                .andExpect(status().isNotFound());
    }

    @Test
    void packeintragAusAndererReiseGibtVierNullVierUndBleibtUnveraendert() throws Exception {
        Reise reise = tokio();
        Reise andere = reiseService.reiseAnlegen(benutzer, sprache, "Samara", "Russland",
                new BigDecimal("1000.00"), LocalDate.of(2027, 3, 1), LocalDate.of(2027, 3, 14));
        Packliste eintrag = reiseService.packeintragHinzufuegen(andere, "Adapter");

        mockMvc.perform(post("/reisen/" + reise.getReiseID() + "/packliste/" + eintrag.getPackeintragID() + "/umschalten")
                        .session(session))
                .andExpect(status().isNotFound());

        assertFalse(reiseService.packliste(andere).get(0).getErledigt());
    }

    private Reise tokio() {
        return reiseService.reiseAnlegen(benutzer, sprache, "Tokio", "Japan",
                new BigDecimal("2000.00"), LocalDate.of(2027, 4, 1), LocalDate.of(2027, 4, 20));
    }
}
