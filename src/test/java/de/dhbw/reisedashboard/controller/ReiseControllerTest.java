package de.dhbw.reisedashboard.controller;

import de.dhbw.reisedashboard.config.LoginInterceptor;
import de.dhbw.reisedashboard.model.Aktivitaet;
import de.dhbw.reisedashboard.model.Ausgabe;
import de.dhbw.reisedashboard.model.Benutzer;
import de.dhbw.reisedashboard.model.Packliste;
import de.dhbw.reisedashboard.model.Reise;
import de.dhbw.reisedashboard.model.Sprache;
import de.dhbw.reisedashboard.repository.AktivitaetRepository;
import de.dhbw.reisedashboard.repository.AusgabeRepository;
import de.dhbw.reisedashboard.repository.BenutzerRepository;
import de.dhbw.reisedashboard.repository.PacklisteRepository;
import de.dhbw.reisedashboard.repository.ReiseRepository;
import de.dhbw.reisedashboard.repository.SpracheRepository;
import de.dhbw.reisedashboard.service.ReiseService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.ui.ExtendedModelMap;
import org.springframework.ui.Model;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Prueft die Wege (Routen) des ReiseControllers: ohne Login kommt man nicht rein, und das
 * Anlegen einer Reise sowie das Nachtragen einer Ausgabe leiten auf die richtige Seite um
 * und speichern, was eingegeben wurde.
 * Dazu das Bearbeiten und Loeschen der Reise und ihrer Eintraege. Jeder schreibende Weg einer
 * Reise wird auch mit einem fremden Profil aufgerufen (404, nichts veraendert), dazu kommen
 * unbekannte Kennungen.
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
    @Autowired
    private ReiseController reiseController;
    @Autowired
    private ReiseRepository reiseRepository;
    @Autowired
    private AktivitaetRepository aktivitaetRepository;
    @Autowired
    private AusgabeRepository ausgabeRepository;
    @Autowired
    private PacklisteRepository packlisteRepository;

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
                // Ein Muster wie "/reisen/*" reicht hier nicht, darauf passt auch der Fehlerweg "/reisen/neu".
                .andExpect(redirectedUrl("/reisen/" + gespeicherteReise().getReiseID()))
                .andExpect(flash().attributeCount(0));

        Reise gespeichert = gespeicherteReise();
        assertEquals("Samara", gespeichert.getZiel());
        assertEquals("Russland", gespeichert.getLand());
        assertEquals("Russisch", gespeichert.getSprache().getName());
        assertEquals(0, new BigDecimal("1000.00").compareTo(gespeichert.getBudget()));
        assertEquals(LocalDate.of(2027, 3, 1), gespeichert.getStartdatum());
        assertEquals(LocalDate.of(2027, 3, 14), gespeichert.getEnddatum());
    }

    @Test
    void ausgabeNachtragenLeitetZurueckAufDieReise() throws Exception {
        Reise reise = reiseService.reiseAnlegen(benutzer, sprache, "Tokio", "Japan",
                new BigDecimal("2000.00"), LocalDate.of(2027, 4, 1), LocalDate.of(2027, 4, 20));

        mockMvc.perform(post("/reisen/" + reise.getReiseID() + "/ausgabe").session(session)
                        .param("kategorie", "Flug")
                        .param("betrag", "300.00"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/reisen/" + reise.getReiseID()))
                // Das Ziel ist bei Erfolg und Ablehnung dasselbe, erst die fehlende Meldung zeigt den Erfolg.
                .andExpect(flash().attributeCount(0));

        List<Ausgabe> ausgaben = reiseService.ausgaben(reise);
        assertEquals(1, ausgaben.size());
        assertEquals("Flug", ausgaben.get(0).getKategorie());
        assertEquals(0, new BigDecimal("300.00").compareTo(ausgaben.get(0).getBetrag()));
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
    void unbekannteReiseGibtVierNullVier() throws Exception {
        mockMvc.perform(get("/reisen/999999").session(session))
                .andExpect(status().isNotFound());
    }

    // Die drei Wege, die einer Reise etwas hinzufuegen. Jedes Formular schickt nur seine eigenen
    // Felder; hier gehen alle mit, was der jeweilige Weg nicht kennt, ignoriert er.
    @ParameterizedTest
    @ValueSource(strings = {"aktivitaet", "ausgabe", "packliste"})
    void fremdesProfilKannEinerReiseNichtsHinzufuegen(String weg) throws Exception {
        Reise reise = tokio();

        mockMvc.perform(post("/reisen/" + reise.getReiseID() + "/" + weg).session(fremdeSession())
                        .param("datum", "2027-04-02")
                        .param("uhrzeit", "10:30")
                        .param("titel", "Senso-ji")
                        .param("kategorie", "Flug")
                        .param("betrag", "300.00")
                        .param("bezeichnung", "Reisepass"))
                .andExpect(status().isNotFound());

        assertEquals(0, reiseService.tagesplan(reise).size());
        assertEquals(0, reiseService.ausgaben(reise).size());
        assertEquals(0, reiseService.packliste(reise).size());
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
                .andExpect(flash().attribute("fehler", "Ein Ausgabenbetrag darf nicht negativ sein."));

        assertEquals(0, reiseService.ausgaben(reise).size());
    }

    // Ein Komma statt Punkt laesst sich nicht in eine Zahl umwandeln. Spring weist die Anfrage ab,
    // bevor der Controller laeuft; eine Meldung fuer den Nutzer gibt es auf diesem Weg nicht.
    @Test
    void betragMitKommaGibtVierHundertUndSpeichertNichts() throws Exception {
        Reise reise = reiseService.reiseAnlegen(benutzer, sprache, "Tokio", "Japan",
                new BigDecimal("2000.00"), LocalDate.of(2027, 4, 1), LocalDate.of(2027, 4, 20));

        mockMvc.perform(post("/reisen/" + reise.getReiseID() + "/ausgabe").session(session)
                        .param("kategorie", "Flug")
                        .param("betrag", "12,50"))
                .andExpect(status().isBadRequest());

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
    void packeintragAnlegenLeitetZurueckAufDieReise() throws Exception {
        Reise reise = tokio();

        mockMvc.perform(post("/reisen/" + reise.getReiseID() + "/packliste").session(session)
                        .param("bezeichnung", "Reisepass"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/reisen/" + reise.getReiseID()))
                .andExpect(flash().attributeCount(0));

        List<Packliste> packliste = reiseService.packliste(reise);
        assertEquals(1, packliste.size());
        assertEquals("Reisepass", packliste.get(0).getBezeichnung());
        assertFalse(packliste.get(0).getErledigt());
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
    void packeintragSetzenHaktDenEintragAb() throws Exception {
        Reise reise = tokio();
        Packliste eintrag = reiseService.packeintragHinzufuegen(reise, "Reisepass");

        mockMvc.perform(post("/reisen/" + reise.getReiseID() + "/packliste/" + eintrag.getPackeintragID() + "/umschalten")
                        .session(session).param("erledigt", "true"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/reisen/" + reise.getReiseID()));

        assertTrue(reiseService.packliste(reise).get(0).getErledigt());
    }

    // Doppelt angetippt oder das Formular noch einmal gesendet: der Haken bleibt.
    @Test
    void zweimalErledigtSchickenLaesstDenEintragErledigt() throws Exception {
        Reise reise = tokio();
        Packliste eintrag = reiseService.packeintragHinzufuegen(reise, "Reisepass");
        String pfad = "/reisen/" + reise.getReiseID() + "/packliste/" + eintrag.getPackeintragID() + "/umschalten";

        mockMvc.perform(post(pfad).session(session).param("erledigt", "true"))
                .andExpect(redirectedUrl("/reisen/" + reise.getReiseID()));
        mockMvc.perform(post(pfad).session(session).param("erledigt", "true"))
                .andExpect(redirectedUrl("/reisen/" + reise.getReiseID()));

        assertTrue(reiseService.packliste(reise).get(0).getErledigt());
    }

    @Test
    void packeintragLaesstSichWiederAufOffenSetzen() throws Exception {
        Reise reise = tokio();
        Packliste eintrag = reiseService.packeintragHinzufuegen(reise, "Reisepass");
        reiseService.packeintragSetzen(reise, eintrag.getPackeintragID(), true);

        mockMvc.perform(post("/reisen/" + reise.getReiseID() + "/packliste/" + eintrag.getPackeintragID() + "/umschalten")
                        .session(session).param("erledigt", "false"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/reisen/" + reise.getReiseID()));

        assertFalse(reiseService.packliste(reise).get(0).getErledigt());
    }

    @Test
    void packeintragSetzenOhneZustandGibtVierHundertUndAendertNichts() throws Exception {
        Reise reise = tokio();
        Packliste eintrag = reiseService.packeintragHinzufuegen(reise, "Reisepass");
        String pfad = "/reisen/" + reise.getReiseID() + "/packliste/" + eintrag.getPackeintragID() + "/umschalten";

        mockMvc.perform(post(pfad).session(session))
                .andExpect(status().isBadRequest());
        mockMvc.perform(post(pfad).session(session).param("erledigt", "vielleicht"))
                .andExpect(status().isBadRequest());

        assertFalse(reiseService.packliste(reise).get(0).getErledigt());
    }

    @Test
    void unbekannterPackeintragGibtVierNullVier() throws Exception {
        Reise reise = tokio();

        mockMvc.perform(post("/reisen/" + reise.getReiseID() + "/packliste/999999/umschalten")
                        .session(session).param("erledigt", "true"))
                .andExpect(status().isNotFound());
    }

    @Test
    void packeintragAusAndererReiseGibtVierNullVierUndBleibtUnveraendert() throws Exception {
        Reise reise = tokio();
        Reise andere = reiseService.reiseAnlegen(benutzer, sprache, "Samara", "Russland",
                new BigDecimal("1000.00"), LocalDate.of(2027, 3, 1), LocalDate.of(2027, 3, 14));
        Packliste eintrag = reiseService.packeintragHinzufuegen(andere, "Adapter");

        mockMvc.perform(post("/reisen/" + reise.getReiseID() + "/packliste/" + eintrag.getPackeintragID() + "/umschalten")
                        .session(session).param("erledigt", "true"))
                .andExpect(status().isNotFound());

        assertFalse(reiseService.packliste(andere).get(0).getErledigt());
    }

    @Test
    void packeintragEinesFremdenProfilsSetzenGibtVierNullVierUndLaesstIhnOffen() throws Exception {
        Reise reise = tokio();
        Packliste eintrag = reiseService.packeintragHinzufuegen(reise, "Reisepass");
        MockHttpSession fremde = fremdeSession();
        Reise eigeneDesFremden = reiseDesFremden(fremde);

        mockMvc.perform(post("/reisen/" + reise.getReiseID() + "/packliste/" + eintrag.getPackeintragID() + "/umschalten")
                        .session(fremde).param("erledigt", "true"))
                .andExpect(status().isNotFound());
        mockMvc.perform(post("/reisen/" + eigeneDesFremden.getReiseID() + "/packliste/" + eintrag.getPackeintragID() + "/umschalten")
                        .session(fremde).param("erledigt", "true"))
                .andExpect(status().isNotFound());

        assertFalse(reiseService.packliste(reise).get(0).getErledigt());
    }

    @Test
    void bearbeitenFormularBekommtDieReiseUndDieSprachen() {
        Reise reise = tokio();
        Model model = new ExtendedModelMap();

        // Direkt aufgerufen und nicht ueber MockMvc, weil die Vorlage reise-bearbeiten noch fehlt
        // und das Rendern daran scheitern wuerde.
        String ansicht = reiseController.bearbeitenForm(reise.getReiseID(), benutzer, model);

        assertEquals("reise-bearbeiten", ansicht);
        assertEquals(reise, model.getAttribute("reise"));
        assertEquals(spracheRepository.findAll(), model.getAttribute("sprachen"));
    }

    @Test
    void bearbeitenFormularEinerFremdenOderUnbekanntenReiseGibtVierNullVier() throws Exception {
        Reise reise = tokio();

        mockMvc.perform(get("/reisen/" + reise.getReiseID() + "/bearbeiten").session(fremdeSession()))
                .andExpect(status().isNotFound());
        mockMvc.perform(get("/reisen/999999/bearbeiten").session(session))
                .andExpect(status().isNotFound());
    }

    @Test
    void reiseBearbeitenSpeichertUndLeitetAufDieDetailseite() throws Exception {
        Reise reise = tokio();
        Sprache koreanisch = spracheRepository.save(new Sprache("Koreanisch"));

        mockMvc.perform(post("/reisen/" + reise.getReiseID() + "/bearbeiten").session(session)
                        .param("spracheId", koreanisch.getSpracheID().toString())
                        .param("ziel", " Seoul ")
                        .param("land", "Korea")
                        .param("budget", "2500.50")
                        .param("startdatum", "2027-05-03")
                        .param("enddatum", "2027-05-25"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/reisen/" + reise.getReiseID()))
                .andExpect(flash().attributeCount(0));

        Reise gespeichert = reiseService.reiseFuerBenutzer(reise.getReiseID(), benutzer).orElseThrow();
        assertEquals("Seoul", gespeichert.getZiel());
        assertEquals("Korea", gespeichert.getLand());
        assertEquals("Koreanisch", gespeichert.getSprache().getName());
        assertEquals(0, new BigDecimal("2500.50").compareTo(gespeichert.getBudget()));
        assertEquals(LocalDate.of(2027, 5, 3), gespeichert.getStartdatum());
        assertEquals(LocalDate.of(2027, 5, 25), gespeichert.getEnddatum());
        assertEquals(1, reiseService.reisenVonBenutzer(benutzer).size());
    }

    @Test
    void reiseBearbeitenMitEnddatumVorStartdatumLeitetZurueckAufsFormular() throws Exception {
        Reise reise = tokio();

        bearbeiten(reise.getReiseID(), session, "Kyoto", "2027-04-20", "2027-04-01")
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/reisen/" + reise.getReiseID() + "/bearbeiten"))
                .andExpect(flash().attribute("fehler", "Das Enddatum liegt vor dem Startdatum."));

        assertUnveraendertTokio(reise);
    }

    @Test
    void reiseBearbeitenOhneZielLeitetZurueckAufsFormular() throws Exception {
        Reise reise = tokio();

        bearbeiten(reise.getReiseID(), session, "  ", "2027-04-01", "2027-04-20")
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/reisen/" + reise.getReiseID() + "/bearbeiten"))
                .andExpect(flash().attribute("fehler", "Das Ziel darf nicht leer sein."));

        assertUnveraendertTokio(reise);
    }

    @Test
    void reiseKuerzenUeberEineAktivitaetHinwegLeitetZurueckAufsFormular() throws Exception {
        Reise reise = tokio();
        reiseService.aktivitaetHinzufuegen(reise, LocalDate.of(2027, 4, 20), LocalTime.of(10, 30), "Senso-ji");

        bearbeiten(reise.getReiseID(), session, "Tokio", "2027-04-01", "2027-04-19")
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/reisen/" + reise.getReiseID() + "/bearbeiten"))
                .andExpect(flash().attribute("fehler", "Die Aktivität am 20.04.2027 liegt außerhalb des neuen Reisezeitraums."));

        assertUnveraendertTokio(reise);
        assertEquals(1, reiseService.tagesplan(reise).size());
    }

    @Test
    void fremdeOderUnbekannteReiseBearbeitenGibtVierNullVier() throws Exception {
        Reise reise = tokio();

        bearbeiten(reise.getReiseID(), fremdeSession(), "Kyoto", "2027-04-02", "2027-04-21")
                .andExpect(status().isNotFound());
        bearbeiten(999999, session, "Kyoto", "2027-04-02", "2027-04-21")
                .andExpect(status().isNotFound());

        assertUnveraendertTokio(reise);
    }

    @Test
    void reiseBearbeitenMitUnbekannterSpracheGibtVierNullVier() throws Exception {
        Reise reise = tokio();

        mockMvc.perform(post("/reisen/" + reise.getReiseID() + "/bearbeiten").session(session)
                        .param("spracheId", "999999")
                        .param("ziel", "Kyoto")
                        .param("land", "Japan")
                        .param("budget", "2000.00")
                        .param("startdatum", "2027-04-02")
                        .param("enddatum", "2027-04-21"))
                .andExpect(status().isNotFound());

        assertUnveraendertTokio(reise);
    }

    @Test
    void reiseLoeschenNimmtIhreEintraegeMitUndLeitetAufDieListe() throws Exception {
        Reise reise = tokio();
        Aktivitaet aktivitaet = reiseService.aktivitaetHinzufuegen(reise, LocalDate.of(2027, 4, 2), LocalTime.of(10, 30), "Senso-ji");
        Ausgabe ausgabe = reiseService.ausgabeHinzufuegen(reise, "Flug", new BigDecimal("300.00"));
        Packliste eintrag = reiseService.packeintragHinzufuegen(reise, "Reisepass");

        mockMvc.perform(post("/reisen/" + reise.getReiseID() + "/loeschen").session(session))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/reisen"));
        // Ohne das Loeschen der Eintraege scheitert spaetestens hier der Fremdschluessel.
        reiseRepository.flush();

        assertEquals(0, reiseService.reisenVonBenutzer(benutzer).size());
        assertFalse(aktivitaetRepository.existsById(aktivitaet.getAktivitaetID()));
        assertFalse(ausgabeRepository.existsById(ausgabe.getAusgabeID()));
        assertFalse(packlisteRepository.existsById(eintrag.getPackeintragID()));
    }

    @Test
    void reiseLoeschenLaesstDieReisenAndererProfileStehen() throws Exception {
        Reise reise = tokio();
        Benutzer anderer = benutzerRepository.save(new Benutzer("Schayan", "Goudarzi", 0));
        Reise fremde = reiseService.reiseAnlegen(anderer, sprache, "Samara", "Russland",
                new BigDecimal("1000.00"), LocalDate.of(2027, 3, 1), LocalDate.of(2027, 3, 14));
        reiseService.aktivitaetHinzufuegen(fremde, LocalDate.of(2027, 3, 2), LocalTime.of(9, 0), "Wolga-Ufer");
        reiseService.ausgabeHinzufuegen(fremde, "Hotel", new BigDecimal("400.00"));
        reiseService.packeintragHinzufuegen(fremde, "Ladekabel");

        mockMvc.perform(post("/reisen/" + reise.getReiseID() + "/loeschen").session(session))
                .andExpect(status().is3xxRedirection());
        reiseRepository.flush();

        assertEquals(List.of(fremde), reiseService.reisenVonBenutzer(anderer));
        assertEquals(1, reiseService.tagesplan(fremde).size());
        assertEquals(1, reiseService.ausgaben(fremde).size());
        assertEquals(1, reiseService.packliste(fremde).size());
    }

    @Test
    void fremdeOderUnbekannteReiseLoeschenGibtVierNullVier() throws Exception {
        Reise reise = tokio();
        reiseService.packeintragHinzufuegen(reise, "Reisepass");

        mockMvc.perform(post("/reisen/" + reise.getReiseID() + "/loeschen").session(fremdeSession()))
                .andExpect(status().isNotFound());
        mockMvc.perform(post("/reisen/999999/loeschen").session(session))
                .andExpect(status().isNotFound());

        assertEquals(1, reiseService.reisenVonBenutzer(benutzer).size());
        assertEquals(1, reiseService.packliste(reise).size());
    }

    @Test
    void ausgabeBearbeitenSpeichertKategorieUndBetrag() throws Exception {
        Reise reise = tokio();
        Ausgabe ausgabe = reiseService.ausgabeHinzufuegen(reise, "Flug", new BigDecimal("300.00"));

        mockMvc.perform(post("/reisen/" + reise.getReiseID() + "/ausgabe/" + ausgabe.getAusgabeID() + "/bearbeiten")
                        .session(session)
                        .param("kategorie", "Bahn")
                        .param("betrag", "89.90"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/reisen/" + reise.getReiseID()))
                .andExpect(flash().attributeCount(0));

        Ausgabe gespeichert = reiseService.ausgaben(reise).get(0);
        assertEquals("Bahn", gespeichert.getKategorie());
        assertEquals(0, new BigDecimal("89.90").compareTo(gespeichert.getBetrag()));
        assertEquals(1, reiseService.ausgaben(reise).size());
    }

    @Test
    void ausgabeBearbeitenMitNegativemBetragLeitetZurueckUndGibtEineMeldungMit() throws Exception {
        Reise reise = tokio();
        Ausgabe ausgabe = reiseService.ausgabeHinzufuegen(reise, "Flug", new BigDecimal("300.00"));

        mockMvc.perform(post("/reisen/" + reise.getReiseID() + "/ausgabe/" + ausgabe.getAusgabeID() + "/bearbeiten")
                        .session(session)
                        .param("kategorie", "Bahn")
                        .param("betrag", "-5.00"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/reisen/" + reise.getReiseID()))
                .andExpect(flash().attribute("fehler", "Ein Ausgabenbetrag darf nicht negativ sein."));

        assertUnveraendertFlug(reise);
    }

    @Test
    void ausgabeEinesFremdenProfilsBearbeitenGibtVierNullVierUndAendertNichts() throws Exception {
        Reise reise = tokio();
        Ausgabe ausgabe = reiseService.ausgabeHinzufuegen(reise, "Flug", new BigDecimal("300.00"));
        MockHttpSession fremde = fremdeSession();
        Reise eigeneDesFremden = reiseDesFremden(fremde);

        // einmal ueber die fremde Reise, einmal ueber die eigene Reise mit der fremden Ausgabe
        mockMvc.perform(post("/reisen/" + reise.getReiseID() + "/ausgabe/" + ausgabe.getAusgabeID() + "/bearbeiten")
                        .session(fremde).param("kategorie", "Bahn").param("betrag", "1.00"))
                .andExpect(status().isNotFound());
        mockMvc.perform(post("/reisen/" + eigeneDesFremden.getReiseID() + "/ausgabe/" + ausgabe.getAusgabeID() + "/bearbeiten")
                        .session(fremde).param("kategorie", "Bahn").param("betrag", "1.00"))
                .andExpect(status().isNotFound());

        assertUnveraendertFlug(reise);
    }

    @Test
    void unbekannteAusgabeBearbeitenGibtVierNullVier() throws Exception {
        Reise reise = tokio();

        mockMvc.perform(post("/reisen/" + reise.getReiseID() + "/ausgabe/999999/bearbeiten").session(session)
                        .param("kategorie", "Bahn")
                        .param("betrag", "89.90"))
                .andExpect(status().isNotFound());
    }

    @Test
    void ausgabeLoeschenLeitetZurueckAufDieReise() throws Exception {
        Reise reise = tokio();
        Ausgabe ausgabe = reiseService.ausgabeHinzufuegen(reise, "Flug", new BigDecimal("300.00"));

        mockMvc.perform(post("/reisen/" + reise.getReiseID() + "/ausgabe/" + ausgabe.getAusgabeID() + "/loeschen")
                        .session(session))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/reisen/" + reise.getReiseID()));

        assertEquals(0, reiseService.ausgaben(reise).size());
    }

    @Test
    void ausgabeEinesFremdenProfilsLoeschenGibtVierNullVierUndLaesstSieStehen() throws Exception {
        Reise reise = tokio();
        Ausgabe ausgabe = reiseService.ausgabeHinzufuegen(reise, "Flug", new BigDecimal("300.00"));
        MockHttpSession fremde = fremdeSession();
        Reise eigeneDesFremden = reiseDesFremden(fremde);

        mockMvc.perform(post("/reisen/" + reise.getReiseID() + "/ausgabe/" + ausgabe.getAusgabeID() + "/loeschen")
                        .session(fremde))
                .andExpect(status().isNotFound());
        mockMvc.perform(post("/reisen/" + eigeneDesFremden.getReiseID() + "/ausgabe/" + ausgabe.getAusgabeID() + "/loeschen")
                        .session(fremde))
                .andExpect(status().isNotFound());

        assertEquals(1, reiseService.ausgaben(reise).size());
    }

    @Test
    void unbekannteAusgabeLoeschenGibtVierNullVier() throws Exception {
        Reise reise = tokio();

        mockMvc.perform(post("/reisen/" + reise.getReiseID() + "/ausgabe/999999/loeschen").session(session))
                .andExpect(status().isNotFound());
    }

    @Test
    void aktivitaetLoeschenLeitetZurueckAufDieReise() throws Exception {
        Reise reise = tokio();
        Aktivitaet aktivitaet = reiseService.aktivitaetHinzufuegen(reise, LocalDate.of(2027, 4, 2), LocalTime.of(10, 30), "Senso-ji");

        mockMvc.perform(post("/reisen/" + reise.getReiseID() + "/aktivitaet/" + aktivitaet.getAktivitaetID() + "/loeschen")
                        .session(session))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/reisen/" + reise.getReiseID()));

        assertEquals(0, reiseService.tagesplan(reise).size());
    }

    @Test
    void aktivitaetEinesFremdenProfilsLoeschenGibtVierNullVierUndLaesstSieStehen() throws Exception {
        Reise reise = tokio();
        Aktivitaet aktivitaet = reiseService.aktivitaetHinzufuegen(reise, LocalDate.of(2027, 4, 2), LocalTime.of(10, 30), "Senso-ji");
        MockHttpSession fremde = fremdeSession();
        Reise eigeneDesFremden = reiseDesFremden(fremde);

        mockMvc.perform(post("/reisen/" + reise.getReiseID() + "/aktivitaet/" + aktivitaet.getAktivitaetID() + "/loeschen")
                        .session(fremde))
                .andExpect(status().isNotFound());
        mockMvc.perform(post("/reisen/" + eigeneDesFremden.getReiseID() + "/aktivitaet/" + aktivitaet.getAktivitaetID() + "/loeschen")
                        .session(fremde))
                .andExpect(status().isNotFound());

        assertEquals(1, reiseService.tagesplan(reise).size());
    }

    @Test
    void unbekannteAktivitaetLoeschenGibtVierNullVier() throws Exception {
        Reise reise = tokio();

        mockMvc.perform(post("/reisen/" + reise.getReiseID() + "/aktivitaet/999999/loeschen").session(session))
                .andExpect(status().isNotFound());
    }

    @Test
    void packeintragLoeschenLeitetZurueckAufDieReise() throws Exception {
        Reise reise = tokio();
        Packliste eintrag = reiseService.packeintragHinzufuegen(reise, "Reisepass");

        mockMvc.perform(post("/reisen/" + reise.getReiseID() + "/packliste/" + eintrag.getPackeintragID() + "/loeschen")
                        .session(session))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/reisen/" + reise.getReiseID()));

        assertEquals(0, reiseService.packliste(reise).size());
    }

    @Test
    void packeintragEinesFremdenProfilsLoeschenGibtVierNullVierUndLaesstIhnStehen() throws Exception {
        Reise reise = tokio();
        Packliste eintrag = reiseService.packeintragHinzufuegen(reise, "Reisepass");
        MockHttpSession fremde = fremdeSession();
        Reise eigeneDesFremden = reiseDesFremden(fremde);

        mockMvc.perform(post("/reisen/" + reise.getReiseID() + "/packliste/" + eintrag.getPackeintragID() + "/loeschen")
                        .session(fremde))
                .andExpect(status().isNotFound());
        mockMvc.perform(post("/reisen/" + eigeneDesFremden.getReiseID() + "/packliste/" + eintrag.getPackeintragID() + "/loeschen")
                        .session(fremde))
                .andExpect(status().isNotFound());

        assertEquals(1, reiseService.packliste(reise).size());
    }

    @Test
    void unbekanntenPackeintragLoeschenGibtVierNullVier() throws Exception {
        Reise reise = tokio();

        mockMvc.perform(post("/reisen/" + reise.getReiseID() + "/packliste/999999/loeschen").session(session))
                .andExpect(status().isNotFound());
    }

    private Reise tokio() {
        return reiseService.reiseAnlegen(benutzer, sprache, "Tokio", "Japan",
                new BigDecimal("2000.00"), LocalDate.of(2027, 4, 1), LocalDate.of(2027, 4, 20));
    }

    // Die eine Reise, die der Test gerade ueber die Route angelegt hat.
    private Reise gespeicherteReise() {
        List<Reise> reisen = reiseService.reisenVonBenutzer(benutzer);
        assertEquals(1, reisen.size());
        return reisen.get(0);
    }

    // Ein zweites Profil mit eigener Sitzung, das an die Daten des ersten nicht herankommen darf.
    private MockHttpSession fremdeSession() {
        Benutzer anderer = benutzerRepository.save(new Benutzer("Schayan", "Goudarzi", 0));
        MockHttpSession andereSession = new MockHttpSession();
        andereSession.setAttribute(LoginInterceptor.SESSION_BENUTZER, anderer.getBenutzerID());
        return andereSession;
    }

    // Eine Reise, die dem zweiten Profil selbst gehoert. Damit laesst sich pruefen, dass es auch
    // ueber seine eigene Reise nicht an einen Eintrag des ersten Profils kommt.
    private Reise reiseDesFremden(MockHttpSession fremde) {
        Integer benutzerId = (Integer) fremde.getAttribute(LoginInterceptor.SESSION_BENUTZER);
        return reiseService.reiseAnlegen(benutzerRepository.findById(benutzerId).orElseThrow(), sprache,
                "Samara", "Russland", new BigDecimal("1000.00"), LocalDate.of(2027, 3, 1), LocalDate.of(2027, 3, 14));
    }

    // Schickt das Bearbeiten-Formular ab. Sprache, Land und Budget bleiben, wie tokio() sie anlegt.
    private ResultActions bearbeiten(Integer reiseId, MockHttpSession wer, String ziel,
                                     String startdatum, String enddatum) throws Exception {
        return mockMvc.perform(post("/reisen/" + reiseId + "/bearbeiten").session(wer)
                .param("spracheId", sprache.getSpracheID().toString())
                .param("ziel", ziel)
                .param("land", "Japan")
                .param("budget", "2000.00")
                .param("startdatum", startdatum)
                .param("enddatum", enddatum));
    }

    private void assertUnveraendertTokio(Reise reise) {
        Reise gespeichert = reiseService.reiseFuerBenutzer(reise.getReiseID(), benutzer).orElseThrow();
        assertEquals("Tokio", gespeichert.getZiel());
        assertEquals("Japan", gespeichert.getLand());
        assertEquals("Russisch", gespeichert.getSprache().getName());
        assertEquals(0, new BigDecimal("2000.00").compareTo(gespeichert.getBudget()));
        assertEquals(LocalDate.of(2027, 4, 1), gespeichert.getStartdatum());
        assertEquals(LocalDate.of(2027, 4, 20), gespeichert.getEnddatum());
    }

    private void assertUnveraendertFlug(Reise reise) {
        Ausgabe gespeichert = reiseService.ausgaben(reise).get(0);
        assertEquals("Flug", gespeichert.getKategorie());
        assertEquals(0, new BigDecimal("300.00").compareTo(gespeichert.getBetrag()));
    }
}
