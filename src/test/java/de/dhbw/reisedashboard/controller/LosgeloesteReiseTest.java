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
import de.dhbw.reisedashboard.repository.SpracheRepository;
import de.dhbw.reisedashboard.service.ReiseService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Im Betrieb laedt der Controller die Reise, und erst danach oeffnet der ReiseService seine
 * Transaktion. Die Reise ist dann von der Datenbank-Sitzung losgeloest (open-in-view ist aus).
 * Die anderen Tests laufen mit @Transactional in einer einzigen Sitzung und sehen diesen Fall
 * nie. Sie schreiben auch nie endgueltig in die Datenbank, ein Loeschen, das erst dabei am
 * Fremdschluessel scheitert, fiele dort nur durch ein eigenes flush auf.
 *
 * Die Klasse laeuft deshalb wie LazyBeziehungenTest OHNE @Transactional. Dafuer rollt hier
 * nichts zurueck: die Testdaten haben eigene Namen und werden in @AfterEach wieder geloescht.
 */
@SpringBootTest
@AutoConfigureMockMvc
class LosgeloesteReiseTest {

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private ReiseService reiseService;
    @Autowired
    private BenutzerRepository benutzerRepository;
    @Autowired
    private SpracheRepository spracheRepository;
    @Autowired
    private AktivitaetRepository aktivitaetRepository;
    @Autowired
    private AusgabeRepository ausgabeRepository;
    @Autowired
    private PacklisteRepository packlisteRepository;

    private MockHttpSession session;
    private Benutzer benutzer;
    private Sprache sprache;
    private Sprache andereSprache;
    private Reise reise;
    private Aktivitaet aktivitaet;
    private Ausgabe ausgabe;
    private Packliste eintrag;

    @BeforeEach
    void anlegen() {
        benutzer = benutzerRepository.save(new Benutzer("Losgeloest", "Benutzer", 0));
        sprache = spracheRepository.save(new Sprache("Losgeloest-Sprache"));
        andereSprache = spracheRepository.save(new Sprache("Losgeloest-Zweitsprache"));
        reise = reiseService.reiseAnlegen(benutzer, sprache, "Losgeloest-Ziel", "Losgeloest-Land",
                new BigDecimal("1000.00"), LocalDate.of(2027, 6, 1), LocalDate.of(2027, 6, 7));
        aktivitaet = reiseService.aktivitaetHinzufuegen(reise, LocalDate.of(2027, 6, 2), LocalTime.of(9, 0), "Stadtrundgang");
        ausgabe = reiseService.ausgabeHinzufuegen(reise, "Flug", new BigDecimal("300.00"));
        eintrag = reiseService.packeintragHinzufuegen(reise, "Reisepass");
        session = new MockHttpSession();
        session.setAttribute(LoginInterceptor.SESSION_BENUTZER, benutzer.getBenutzerID());
    }

    @AfterEach
    void aufraeumen() {
        for (Reise uebrig : reiseService.reisenVonBenutzer(benutzer)) {
            reiseService.reiseLoeschen(uebrig);
        }
        benutzerRepository.deleteById(benutzer.getBenutzerID());
        spracheRepository.deleteById(sprache.getSpracheID());
        spracheRepository.deleteById(andereSprache.getSpracheID());
    }

    @Test
    void bearbeiteteReiseStehtInDerDatenbank() throws Exception {
        mockMvc.perform(post("/reisen/" + reise.getReiseID() + "/bearbeiten").session(session)
                        .param("spracheId", andereSprache.getSpracheID().toString())
                        .param("ziel", "Losgeloest-Neuziel")
                        .param("land", "Losgeloest-Neuland")
                        .param("budget", "1250.50")
                        .param("startdatum", "2027-06-02")
                        .param("enddatum", "2027-06-09"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/reisen/" + reise.getReiseID()));

        Reise gespeichert = reiseService.reiseFuerBenutzer(reise.getReiseID(), benutzer).orElseThrow();
        assertEquals("Losgeloest-Neuziel", gespeichert.getZiel());
        assertEquals("Losgeloest-Neuland", gespeichert.getLand());
        assertEquals("Losgeloest-Zweitsprache", gespeichert.getSprache().getName());
        assertEquals(0, new BigDecimal("1250.50").compareTo(gespeichert.getBudget()));
        assertEquals(LocalDate.of(2027, 6, 2), gespeichert.getStartdatum());
        assertEquals(LocalDate.of(2027, 6, 9), gespeichert.getEnddatum());
        assertEquals(1, reiseService.tagesplan(gespeichert).size());
    }

    @Test
    void bearbeiteteAusgabeStehtInDerDatenbank() throws Exception {
        mockMvc.perform(post("/reisen/" + reise.getReiseID() + "/ausgabe/" + ausgabe.getAusgabeID() + "/bearbeiten")
                        .session(session)
                        .param("kategorie", "Bahn")
                        .param("betrag", "89.90"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/reisen/" + reise.getReiseID()));

        Ausgabe gespeichert = reiseService.ausgabeFuerReise(ausgabe.getAusgabeID(), reise).orElseThrow();
        assertEquals("Bahn", gespeichert.getKategorie());
        assertEquals(0, new BigDecimal("89.90").compareTo(gespeichert.getBetrag()));
        assertEquals(0, new BigDecimal("89.90").compareTo(reiseService.budgetStand(reise).ausgegeben()));
    }

    // packeintragSetzen ruft kein save auf. Der Haken muss trotzdem in der Datenbank ankommen,
    // sobald die Transaktion des Service endet.
    @Test
    void abgehakterPackeintragStehtInDerDatenbank() throws Exception {
        String pfad = "/reisen/" + reise.getReiseID() + "/packliste/" + eintrag.getPackeintragID() + "/umschalten";

        mockMvc.perform(post(pfad).session(session).param("erledigt", "true"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/reisen/" + reise.getReiseID()));
        assertTrue(packlisteRepository.findById(eintrag.getPackeintragID()).orElseThrow().getErledigt());

        mockMvc.perform(post(pfad).session(session).param("erledigt", "false"))
                .andExpect(status().is3xxRedirection());
        assertFalse(packlisteRepository.findById(eintrag.getPackeintragID()).orElseThrow().getErledigt());
    }

    @Test
    void einzelnGeloeschteEintraegeSindAusDerDatenbankWeg() throws Exception {
        String pfad = "/reisen/" + reise.getReiseID();

        mockMvc.perform(post(pfad + "/aktivitaet/" + aktivitaet.getAktivitaetID() + "/loeschen").session(session))
                .andExpect(redirectedUrl(pfad));
        mockMvc.perform(post(pfad + "/ausgabe/" + ausgabe.getAusgabeID() + "/loeschen").session(session))
                .andExpect(redirectedUrl(pfad));
        mockMvc.perform(post(pfad + "/packliste/" + eintrag.getPackeintragID() + "/loeschen").session(session))
                .andExpect(redirectedUrl(pfad));

        assertFalse(aktivitaetRepository.existsById(aktivitaet.getAktivitaetID()));
        assertFalse(ausgabeRepository.existsById(ausgabe.getAusgabeID()));
        assertFalse(packlisteRepository.existsById(eintrag.getPackeintragID()));
        assertTrue(reiseService.reiseFuerBenutzer(reise.getReiseID(), benutzer).isPresent());
    }

    @Test
    void geloeschteReiseIstMitIhrenEintraegenAusDerDatenbankWeg() throws Exception {
        mockMvc.perform(post("/reisen/" + reise.getReiseID() + "/loeschen").session(session))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/reisen"));

        assertTrue(reiseService.reiseFuerBenutzer(reise.getReiseID(), benutzer).isEmpty());
        assertFalse(aktivitaetRepository.existsById(aktivitaet.getAktivitaetID()));
        assertFalse(ausgabeRepository.existsById(ausgabe.getAusgabeID()));
        assertFalse(packlisteRepository.existsById(eintrag.getPackeintragID()));
    }
}
