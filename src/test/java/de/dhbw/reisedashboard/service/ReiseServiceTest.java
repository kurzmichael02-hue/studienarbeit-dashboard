package de.dhbw.reisedashboard.service;

import de.dhbw.reisedashboard.model.Aktivitaet;
import de.dhbw.reisedashboard.model.Ausgabe;
import de.dhbw.reisedashboard.model.Benutzer;
import de.dhbw.reisedashboard.model.Packliste;
import de.dhbw.reisedashboard.model.Reise;
import de.dhbw.reisedashboard.model.Sprache;
import de.dhbw.reisedashboard.repository.BenutzerRepository;
import de.dhbw.reisedashboard.repository.ReiseRepository;
import de.dhbw.reisedashboard.repository.SpracheRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTimeoutPreemptively;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Prueft den ReiseService gegen die echte H2-Datenbank: anlegen, Budget rechnen,
 * und dass unsinnige Daten abgewiesen werden. @Transactional macht jeden Test nach
 * dem Durchlauf rueckgaengig, damit die Tests sich nicht gegenseitig beeinflussen.
 */
@SpringBootTest
@Transactional
class ReiseServiceTest {

    @Autowired
    private ReiseService reiseService;
    @Autowired
    private BenutzerRepository benutzerRepository;
    @Autowired
    private SpracheRepository spracheRepository;
    @Autowired
    private ReiseRepository reiseRepository;

    private Benutzer benutzer;
    private Sprache sprache;

    @BeforeEach
    void anlegen() {
        benutzer = benutzerRepository.save(new Benutzer("Michael", "Kurz", 0));
        sprache = spracheRepository.save(new Sprache("Russisch"));
    }

    @Test
    void reiseWirdGespeichert() {
        Reise reise = reiseService.reiseAnlegen(benutzer, sprache, "Samara", "Russland",
                new BigDecimal("1000.00"), LocalDate.of(2027, 3, 1), LocalDate.of(2027, 3, 14));

        assertEquals("Samara", reiseService.reiseFuerBenutzer(reise.getReiseID(), benutzer).orElseThrow().getZiel());
        assertEquals(1, reiseService.reisenVonBenutzer(benutzer).size());
    }

    @Test
    void budgetStandZiehtAusgabenAb() {
        Reise reise = reiseService.reiseAnlegen(benutzer, sprache, "Samara", "Russland",
                new BigDecimal("1000.00"), LocalDate.of(2027, 3, 1), LocalDate.of(2027, 3, 14));
        reiseService.ausgabeHinzufuegen(reise, "Flug", new BigDecimal("300.00"));
        reiseService.ausgabeHinzufuegen(reise, "Hotel", new BigDecimal("250.00"));

        BudgetStand stand = reiseService.budgetStand(reise);

        assertEquals(0, new BigDecimal("550.00").compareTo(stand.ausgegeben()));
        assertEquals(0, new BigDecimal("450.00").compareTo(stand.verbleibend()));
    }

    @Test
    void ohneAusgabenIstDasGanzeBudgetUebrig() {
        Reise reise = reiseService.reiseAnlegen(benutzer, sprache, "Tokio", "Japan",
                new BigDecimal("2000.00"), LocalDate.of(2027, 4, 1), LocalDate.of(2027, 4, 20));

        BudgetStand stand = reiseService.budgetStand(reise);

        assertEquals(0, BigDecimal.ZERO.compareTo(stand.ausgegeben()));
        assertEquals(0, new BigDecimal("2000.00").compareTo(stand.verbleibend()));
    }

    @Test
    void enddatumVorStartdatumWirdAbgewiesen() {
        assertThrows(IllegalArgumentException.class, () ->
                reiseService.reiseAnlegen(benutzer, sprache, "Seoul", "Korea",
                        new BigDecimal("1500.00"), LocalDate.of(2027, 5, 10), LocalDate.of(2027, 5, 1)));
    }

    @Test
    void negativesBudgetWirdAbgewiesen() {
        assertThrows(IllegalArgumentException.class, () ->
                reiseService.reiseAnlegen(benutzer, sprache, "Seoul", "Korea",
                        new BigDecimal("-10.00"), LocalDate.of(2027, 5, 1), LocalDate.of(2027, 5, 10)));
    }

    @Test
    void fremdesProfilFindetDieReiseNicht() {
        Reise reise = samara();
        Benutzer anderer = benutzerRepository.save(new Benutzer("Schayan", "Goudarzi", 0));

        assertTrue(reiseService.reiseFuerBenutzer(reise.getReiseID(), anderer).isEmpty());
    }

    @Test
    void leeresZielOderLandWirdAbgewiesen() {
        assertMeldung("Das Ziel darf nicht leer sein.", () ->
                reiseService.reiseAnlegen(benutzer, sprache, "   ", "Russland",
                        new BigDecimal("100.00"), LocalDate.of(2027, 5, 1), LocalDate.of(2027, 5, 10)));
        assertMeldung("Das Land darf nicht leer sein.", () ->
                reiseService.reiseAnlegen(benutzer, sprache, "Samara", "",
                        new BigDecimal("100.00"), LocalDate.of(2027, 5, 1), LocalDate.of(2027, 5, 10)));
        assertEquals(0, reiseService.reisenVonBenutzer(benutzer).size());
    }

    @Test
    void zuLangesZielWirdAbgewiesenGenau255ZeichenGehen() {
        assertMeldung("Das Ziel darf höchstens 255 Zeichen haben.", () ->
                reiseService.reiseAnlegen(benutzer, sprache, "z".repeat(256), "Russland",
                        new BigDecimal("100.00"), LocalDate.of(2027, 5, 1), LocalDate.of(2027, 5, 10)));

        Reise reise = reiseService.reiseAnlegen(benutzer, sprache, "z".repeat(255), "l".repeat(255),
                new BigDecimal("100.00"), LocalDate.of(2027, 5, 1), LocalDate.of(2027, 5, 10));
        reiseRepository.flush();
        assertEquals(255, reise.getZiel().length());
    }

    @Test
    void zielUndLandWerdenOhneLeerraumAmRandGespeichert() {
        Reise reise = reiseService.reiseAnlegen(benutzer, sprache, "  Samara ", "\tRussland  ",
                new BigDecimal("100.00"), LocalDate.of(2027, 5, 1), LocalDate.of(2027, 5, 10));

        assertEquals("Samara", reise.getZiel());
        assertEquals("Russland", reise.getLand());
    }

    @Test
    void reiseAusserhalbDesZeitrahmensWirdAbgewiesen() {
        // 0027 statt 2027 getippt
        assertMeldung("Die Reise muss zwischen 2000 und 2100 liegen.", () ->
                reiseService.reiseAnlegen(benutzer, sprache, "Seoul", "Korea",
                        new BigDecimal("100.00"), LocalDate.of(27, 5, 1), LocalDate.of(2027, 5, 10)));
        assertMeldung("Die Reise muss zwischen 2000 und 2100 liegen.", () ->
                reiseService.reiseAnlegen(benutzer, sprache, "Seoul", "Korea",
                        new BigDecimal("100.00"), LocalDate.of(2027, 5, 1), LocalDate.of(20270, 5, 10)));
        assertEquals(0, reiseService.reisenVonBenutzer(benutzer).size());
    }

    @Test
    void zielAusUnsichtbarenZeichenGiltAlsLeer() {
        // geschuetztes Leerzeichen und Leerzeichen ohne Breite
        assertMeldung("Das Ziel darf nicht leer sein.", () ->
                reiseService.reiseAnlegen(benutzer, sprache, "\u00A0\u200B", "Korea",
                        new BigDecimal("100.00"), LocalDate.of(2027, 5, 1), LocalDate.of(2027, 5, 10)));
        assertEquals(0, reiseService.reisenVonBenutzer(benutzer).size());
    }

    @Test
    void zuGrossesBudgetWirdAbgewiesen() {
        assertMeldung("Der Betrag ist zu groß.", () ->
                reiseService.reiseAnlegen(benutzer, sprache, "Seoul", "Korea",
                        new BigDecimal("10000000000.00"), LocalDate.of(2027, 5, 1), LocalDate.of(2027, 5, 10)));
        // Rundet beim Speichern auf elf Stellen vor dem Komma auf.
        assertMeldung("Der Betrag ist zu groß.", () ->
                reiseService.reiseAnlegen(benutzer, sprache, "Seoul", "Korea",
                        new BigDecimal("9999999999.999"), LocalDate.of(2027, 5, 1), LocalDate.of(2027, 5, 10)));
        assertEquals(0, reiseService.reisenVonBenutzer(benutzer).size());
    }

    @Test
    void groesstesBudgetDasInDieSpaltePasstWirdGespeichert() {
        Reise reise = reiseService.reiseAnlegen(benutzer, sprache, "Seoul", "Korea",
                new BigDecimal("9999999999.99"), LocalDate.of(2027, 5, 1), LocalDate.of(2027, 5, 10));
        reiseRepository.flush();

        assertEquals(0, new BigDecimal("9999999999.99").compareTo(reise.getBudget()));
    }

    @Test
    void aktivitaetAmErstenUndLetztenReisetagWirdGespeichert() {
        Reise reise = samara();

        reiseService.aktivitaetHinzufuegen(reise, LocalDate.of(2027, 3, 1), LocalTime.of(9, 0), "Ankunft");
        reiseService.aktivitaetHinzufuegen(reise, LocalDate.of(2027, 3, 14), LocalTime.of(18, 0), " Abflug ");

        List<Aktivitaet> tagesplan = reiseService.tagesplan(reise);
        assertEquals(2, tagesplan.size());
        assertEquals("Abflug", tagesplan.get(1).getTitel());
    }

    @Test
    void aktivitaetAusserhalbDesReisezeitraumsWirdAbgewiesen() {
        Reise reise = samara();

        assertMeldung("Die Aktivität liegt außerhalb des Reisezeitraums.", () ->
                reiseService.aktivitaetHinzufuegen(reise, LocalDate.of(2027, 2, 28), LocalTime.of(9, 0), "Zu frueh"));
        assertMeldung("Die Aktivität liegt außerhalb des Reisezeitraums.", () ->
                reiseService.aktivitaetHinzufuegen(reise, LocalDate.of(2027, 3, 15), LocalTime.of(9, 0), "Zu spaet"));
        assertEquals(0, reiseService.tagesplan(reise).size());
    }

    @Test
    void aktivitaetOhneTitelOderMitZuLangemTitelWirdAbgewiesen() {
        Reise reise = samara();

        assertMeldung("Der Titel darf nicht leer sein.", () ->
                reiseService.aktivitaetHinzufuegen(reise, LocalDate.of(2027, 3, 2), LocalTime.of(9, 0), "  "));
        assertMeldung("Der Titel darf höchstens 255 Zeichen haben.", () ->
                reiseService.aktivitaetHinzufuegen(reise, LocalDate.of(2027, 3, 2), LocalTime.of(9, 0), "t".repeat(256)));
        assertEquals(0, reiseService.tagesplan(reise).size());
    }

    @Test
    void ausgabeOhneKategorieOderMitZuLangerKategorieWirdAbgewiesen() {
        Reise reise = samara();

        assertMeldung("Die Kategorie darf nicht leer sein.", () ->
                reiseService.ausgabeHinzufuegen(reise, " ", new BigDecimal("10.00")));
        assertMeldung("Die Kategorie darf höchstens 255 Zeichen haben.", () ->
                reiseService.ausgabeHinzufuegen(reise, "k".repeat(256), new BigDecimal("10.00")));
        assertEquals(0, reiseService.ausgaben(reise).size());
    }

    @Test
    void zuGrosseAusgabeWirdAbgewiesen() {
        Reise reise = samara();

        assertMeldung("Der Betrag ist zu groß.", () ->
                reiseService.ausgabeHinzufuegen(reise, "Flug", new BigDecimal("10000000000")));
        assertEquals(0, reiseService.ausgaben(reise).size());
    }

    // Ohne die Pruefung vor dem Runden rechnet der Server an so einer Eingabe minutenlang.
    @Test
    void betragMitRiesigemExponentenWirdSofortAbgewiesen() {
        Reise reise = samara();

        assertTimeoutPreemptively(Duration.ofSeconds(2), () -> {
            assertMeldung("Der Betrag ist zu groß.", () ->
                    reiseService.ausgabeHinzufuegen(reise, "Flug", new BigDecimal("1E500000000")));
            assertMeldung("Der Betrag hat zu viele Nachkommastellen.", () ->
                    reiseService.ausgabeHinzufuegen(reise, "Flug", new BigDecimal("1E-500000000")));
            assertMeldung("Der Betrag ist zu groß.", () ->
                    reiseService.reiseAnlegen(benutzer, sprache, "Seoul", "Korea",
                            new BigDecimal("1E500000000"), LocalDate.of(2027, 5, 1), LocalDate.of(2027, 5, 10)));
        });
        assertEquals(0, reiseService.ausgaben(reise).size());
    }

    @Test
    void ausgabeVonNullEuroBleibtErlaubt() {
        Reise reise = samara();

        Ausgabe ausgabe = reiseService.ausgabeHinzufuegen(reise, " Stadtfuehrung ", new BigDecimal("0.00"));

        assertEquals("Stadtfuehrung", ausgabe.getKategorie());
        assertEquals(1, reiseService.ausgaben(reise).size());
    }

    @Test
    void packeintragOhneBezeichnungOderMitZuLangerBezeichnungWirdAbgewiesen() {
        Reise reise = samara();

        assertMeldung("Die Bezeichnung darf nicht leer sein.", () ->
                reiseService.packeintragHinzufuegen(reise, ""));
        assertMeldung("Die Bezeichnung darf höchstens 255 Zeichen haben.", () ->
                reiseService.packeintragHinzufuegen(reise, "b".repeat(256)));
        assertEquals(0, reiseService.packliste(reise).size());
    }

    @Test
    void packeintragWirdOhneLeerraumAmRandGespeichert() {
        Reise reise = samara();

        Packliste eintrag = reiseService.packeintragHinzufuegen(reise, "  Reisepass ");

        assertEquals("Reisepass", eintrag.getBezeichnung());
    }

    @Test
    void packeintragEinerAnderenReiseLaesstSichNichtUmschalten() {
        Reise reise = samara();
        Reise andere = reiseService.reiseAnlegen(benutzer, sprache, "Tokio", "Japan",
                new BigDecimal("2000.00"), LocalDate.of(2027, 4, 1), LocalDate.of(2027, 4, 20));
        Packliste eintrag = reiseService.packeintragHinzufuegen(andere, "Adapter");

        assertThrows(IllegalArgumentException.class, () ->
                reiseService.packeintragUmschalten(reise, eintrag.getPackeintragID()));
        assertFalse(reiseService.packliste(andere).get(0).getErledigt());
    }

    private Reise samara() {
        return reiseService.reiseAnlegen(benutzer, sprache, "Samara", "Russland",
                new BigDecimal("1000.00"), LocalDate.of(2027, 3, 1), LocalDate.of(2027, 3, 14));
    }

    private void assertMeldung(String erwartet, Executable aufruf) {
        assertEquals(erwartet, assertThrows(IllegalArgumentException.class, aufruf).getMessage());
    }
}
