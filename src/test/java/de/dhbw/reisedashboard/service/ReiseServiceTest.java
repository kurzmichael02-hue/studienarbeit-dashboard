package de.dhbw.reisedashboard.service;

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
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTimeoutPreemptively;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Prueft den ReiseService gegen die echte H2-Datenbank: anlegen, aendern, loeschen, Budget rechnen,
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
    @Autowired
    private AktivitaetRepository aktivitaetRepository;
    @Autowired
    private AusgabeRepository ausgabeRepository;
    @Autowired
    private PacklisteRepository packlisteRepository;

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
    void ueberzogenesBudgetGibtEinenNegativenRest() {
        Reise reise = reiseService.reiseAnlegen(benutzer, sprache, "Tokio", "Japan",
                new BigDecimal("500.00"), LocalDate.of(2027, 4, 1), LocalDate.of(2027, 4, 20));
        reiseService.ausgabeHinzufuegen(reise, "Flug", new BigDecimal("450.00"));
        reiseService.ausgabeHinzufuegen(reise, "Hotel", new BigDecimal("120.50"));

        BudgetStand stand = reiseService.budgetStand(reise);

        assertEquals(0, new BigDecimal("500.00").compareTo(stand.budget()));
        assertEquals(0, new BigDecimal("570.50").compareTo(stand.ausgegeben()));
        assertEquals(0, new BigDecimal("-70.50").compareTo(stand.verbleibend()));
    }

    @Test
    void enddatumVorStartdatumWirdAbgewiesen() {
        assertThrows(EingabeFehler.class, () ->
                reiseService.reiseAnlegen(benutzer, sprache, "Seoul", "Korea",
                        new BigDecimal("1500.00"), LocalDate.of(2027, 5, 10), LocalDate.of(2027, 5, 1)));
    }

    @Test
    void negativesBudgetWirdAbgewiesen() {
        EingabeFehler fehler = assertThrows(EingabeFehler.class, () ->
                reiseService.reiseAnlegen(benutzer, sprache, "Seoul", "Korea",
                        new BigDecimal("-10.00"), LocalDate.of(2027, 5, 1), LocalDate.of(2027, 5, 10)));
        // Die Methode wirft denselben Typ auch aus anderen Pruefungen, erst die Meldung zeigt welche.
        assertEquals("Das Budget darf nicht negativ sein.", fehler.getMessage());
    }

    @Test
    void fremdesProfilFindetDieReiseNicht() {
        Reise reise = samara();
        Benutzer anderer = benutzerRepository.save(new Benutzer("Schayan", "Goudarzi", 0));

        assertTrue(reiseService.reiseFuerBenutzer(reise.getReiseID(), anderer).isEmpty());
    }

    @Test
    void jedesProfilSiehtNurSeineEigenenReisen() {
        Reise samara = samara();
        Reise tokio = reiseService.reiseAnlegen(benutzer, sprache, "Tokio", "Japan",
                new BigDecimal("2000.00"), LocalDate.of(2027, 4, 1), LocalDate.of(2027, 4, 20));
        Reise fremde = reiseEinesAnderenProfils();

        assertEquals(List.of(samara, tokio), reiseService.reisenVonBenutzer(benutzer));
        assertEquals(List.of(fremde), reiseService.reisenVonBenutzer(fremde.getBenutzer()));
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
    void tagesplanIstNachDatumUndUhrzeitSortiertEgalInWelcherReihenfolgeEingetragenWurde() {
        Reise reise = samara();

        reiseService.aktivitaetHinzufuegen(reise, LocalDate.of(2027, 3, 5), LocalTime.of(18, 0), "Abendessen");
        reiseService.aktivitaetHinzufuegen(reise, LocalDate.of(2027, 3, 14), LocalTime.of(7, 0), "Abflug");
        reiseService.aktivitaetHinzufuegen(reise, LocalDate.of(2027, 3, 5), LocalTime.of(9, 30), "Museum");
        reiseService.aktivitaetHinzufuegen(reise, LocalDate.of(2027, 3, 1), LocalTime.of(22, 0), "Ankunft");

        List<String> titel = reiseService.tagesplan(reise).stream().map(Aktivitaet::getTitel).toList();

        assertEquals(List.of("Ankunft", "Museum", "Abendessen", "Abflug"), titel);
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
    void packeintragWirdAufDenGewuenschtenZustandGesetzt() {
        Reise reise = samara();
        Packliste eintrag = reiseService.packeintragHinzufuegen(reise, "Reisepass");

        reiseService.packeintragSetzen(reise, eintrag.getPackeintragID(), true);
        assertTrue(reiseService.packliste(reise).get(0).getErledigt());

        // Dasselbe noch einmal dreht nichts zurueck.
        reiseService.packeintragSetzen(reise, eintrag.getPackeintragID(), true);
        assertTrue(reiseService.packliste(reise).get(0).getErledigt());

        reiseService.packeintragSetzen(reise, eintrag.getPackeintragID(), false);
        assertFalse(reiseService.packliste(reise).get(0).getErledigt());
    }

    @Test
    void packeintragEinerAnderenReiseLaesstSichNichtSetzen() {
        Reise reise = samara();
        Reise andere = reiseService.reiseAnlegen(benutzer, sprache, "Tokio", "Japan",
                new BigDecimal("2000.00"), LocalDate.of(2027, 4, 1), LocalDate.of(2027, 4, 20));
        Packliste eintrag = reiseService.packeintragHinzufuegen(andere, "Adapter");

        assertThrows(IllegalArgumentException.class, () ->
                reiseService.packeintragSetzen(reise, eintrag.getPackeintragID(), true));
        assertFalse(reiseService.packliste(andere).get(0).getErledigt());
    }

    @Test
    void reiseAendernUebernimmtAlleAngaben() {
        Reise reise = samara();
        Sprache japanisch = spracheRepository.save(new Sprache("Japanisch"));

        reiseService.reiseAendern(reise, japanisch, "  Kyoto ", " Japan",
                new BigDecimal("2500.50"), LocalDate.of(2027, 4, 3), LocalDate.of(2027, 4, 25));
        reiseRepository.flush();

        Reise gespeichert = reiseService.reiseFuerBenutzer(reise.getReiseID(), benutzer).orElseThrow();
        assertEquals("Kyoto", gespeichert.getZiel());
        assertEquals("Japan", gespeichert.getLand());
        assertEquals("Japanisch", gespeichert.getSprache().getName());
        assertEquals(0, new BigDecimal("2500.50").compareTo(gespeichert.getBudget()));
        assertEquals(LocalDate.of(2027, 4, 3), gespeichert.getStartdatum());
        assertEquals(LocalDate.of(2027, 4, 25), gespeichert.getEnddatum());
        assertEquals(1, reiseService.reisenVonBenutzer(benutzer).size());
    }

    @Test
    void reiseAendernPrueftWieBeimAnlegen() {
        Reise reise = samara();
        LocalDate start = LocalDate.of(2027, 5, 1);
        LocalDate ende = LocalDate.of(2027, 5, 10);
        BigDecimal budget = new BigDecimal("100.00");

        assertMeldung("Das Ziel darf nicht leer sein.", () ->
                reiseService.reiseAendern(reise, sprache, " ", "Korea", budget, start, ende));
        assertMeldung("Das Land darf höchstens 255 Zeichen haben.", () ->
                reiseService.reiseAendern(reise, sprache, "Seoul", "l".repeat(256), budget, start, ende));
        assertMeldung("Das Enddatum liegt vor dem Startdatum.", () ->
                reiseService.reiseAendern(reise, sprache, "Seoul", "Korea", budget, ende, start));
        assertMeldung("Die Reise muss zwischen 2000 und 2100 liegen.", () ->
                reiseService.reiseAendern(reise, sprache, "Seoul", "Korea", budget, LocalDate.of(27, 5, 1), ende));
        assertMeldung("Das Budget darf nicht negativ sein.", () ->
                reiseService.reiseAendern(reise, sprache, "Seoul", "Korea", new BigDecimal("-0.01"), start, ende));
        assertMeldung("Der Betrag ist zu groß.", () ->
                reiseService.reiseAendern(reise, sprache, "Seoul", "Korea", new BigDecimal("10000000000"), start, ende));

        assertUnveraendertSamara(reise);
    }

    @Test
    void reiseAendernScheitertAnEinerAktivitaetAusserhalbDesNeuenZeitraums() {
        Reise reise = samara();
        reiseService.aktivitaetHinzufuegen(reise, LocalDate.of(2027, 3, 2), LocalTime.of(9, 0), "Wolga-Ufer");
        reiseService.aktivitaetHinzufuegen(reise, LocalDate.of(2027, 3, 13), LocalTime.of(18, 0), "Abschiedsessen");

        // hinten gekuerzt
        assertMeldung("Die Aktivität am 13.03.2027 liegt außerhalb des neuen Reisezeitraums.", () ->
                reiseService.reiseAendern(reise, sprache, "Samara", "Russland",
                        new BigDecimal("1000.00"), LocalDate.of(2027, 3, 1), LocalDate.of(2027, 3, 12)));
        // vorne gekuerzt
        assertMeldung("Die Aktivität am 02.03.2027 liegt außerhalb des neuen Reisezeitraums.", () ->
                reiseService.reiseAendern(reise, sprache, "Samara", "Russland",
                        new BigDecimal("1000.00"), LocalDate.of(2027, 3, 3), LocalDate.of(2027, 3, 14)));

        assertUnveraendertSamara(reise);
        assertEquals(2, reiseService.tagesplan(reise).size());
    }

    @Test
    void reiseLaesstSichBisAufDieAeusserstenAktivitaetenKuerzen() {
        Reise reise = samara();
        reiseService.aktivitaetHinzufuegen(reise, LocalDate.of(2027, 3, 2), LocalTime.of(9, 0), "Wolga-Ufer");
        reiseService.aktivitaetHinzufuegen(reise, LocalDate.of(2027, 3, 13), LocalTime.of(18, 0), "Abschiedsessen");

        reiseService.reiseAendern(reise, sprache, "Samara", "Russland",
                new BigDecimal("1000.00"), LocalDate.of(2027, 3, 2), LocalDate.of(2027, 3, 13));

        Reise gespeichert = reiseService.reiseFuerBenutzer(reise.getReiseID(), benutzer).orElseThrow();
        assertEquals(LocalDate.of(2027, 3, 2), gespeichert.getStartdatum());
        assertEquals(LocalDate.of(2027, 3, 13), gespeichert.getEnddatum());
    }

    @Test
    void reiseLoeschenNimmtTagesplanAusgabenUndPacklisteMit() {
        Reise reise = samara();
        Aktivitaet aktivitaet = reiseService.aktivitaetHinzufuegen(reise, LocalDate.of(2027, 3, 2), LocalTime.of(9, 0), "Wolga-Ufer");
        Ausgabe ausgabe = reiseService.ausgabeHinzufuegen(reise, "Flug", new BigDecimal("300.00"));
        Packliste eintrag = reiseService.packeintragHinzufuegen(reise, "Reisepass");

        reiseService.reiseLoeschen(reise);
        // Ohne das Loeschen der Eintraege scheitert spaetestens hier der Fremdschluessel.
        reiseRepository.flush();

        assertTrue(reiseService.reiseFuerBenutzer(reise.getReiseID(), benutzer).isEmpty());
        assertFalse(aktivitaetRepository.existsById(aktivitaet.getAktivitaetID()));
        assertFalse(ausgabeRepository.existsById(ausgabe.getAusgabeID()));
        assertFalse(packlisteRepository.existsById(eintrag.getPackeintragID()));
    }

    @Test
    void reiseLoeschenLaesstAndereReisenUndFremdeProfileInRuhe() {
        Reise reise = samara();
        Reise zweite = reiseService.reiseAnlegen(benutzer, sprache, "Tokio", "Japan",
                new BigDecimal("2000.00"), LocalDate.of(2027, 4, 1), LocalDate.of(2027, 4, 20));
        reiseService.packeintragHinzufuegen(zweite, "Adapter");
        Benutzer anderer = benutzerRepository.save(new Benutzer("Schayan", "Goudarzi", 0));
        Reise fremde = reiseService.reiseAnlegen(anderer, sprache, "Seoul", "Korea",
                new BigDecimal("1500.00"), LocalDate.of(2027, 5, 1), LocalDate.of(2027, 5, 10));
        reiseService.aktivitaetHinzufuegen(fremde, LocalDate.of(2027, 5, 2), LocalTime.of(10, 0), "Palast");
        reiseService.ausgabeHinzufuegen(fremde, "Hotel", new BigDecimal("400.00"));
        reiseService.packeintragHinzufuegen(fremde, "Ladekabel");

        reiseService.reiseLoeschen(reise);
        reiseRepository.flush();

        assertEquals(List.of(zweite), reiseService.reisenVonBenutzer(benutzer));
        assertEquals(1, reiseService.packliste(zweite).size());
        assertEquals(List.of(fremde), reiseService.reisenVonBenutzer(anderer));
        assertEquals(1, reiseService.tagesplan(fremde).size());
        assertEquals(1, reiseService.ausgaben(fremde).size());
        assertEquals(1, reiseService.packliste(fremde).size());
    }

    @Test
    void ausgabeAendernSpeichertKategorieUndBetragDasDatumBleibt() {
        Reise reise = samara();
        Ausgabe ausgabe = reiseService.ausgabeHinzufuegen(reise, "Flug", new BigDecimal("300.00"));
        LocalDateTime eingetragen = ausgabe.getDatum();

        reiseService.ausgabeAendern(ausgabe, " Bahn ", new BigDecimal("89.90"));

        Ausgabe gespeichert = reiseService.ausgabeFuerReise(ausgabe.getAusgabeID(), reise).orElseThrow();
        assertEquals("Bahn", gespeichert.getKategorie());
        assertEquals(0, new BigDecimal("89.90").compareTo(gespeichert.getBetrag()));
        assertEquals(eingetragen, gespeichert.getDatum());
        assertEquals(0, new BigDecimal("89.90").compareTo(reiseService.budgetStand(reise).ausgegeben()));
    }

    @Test
    void ausgabeAendernPrueftWieBeimEintragen() {
        Reise reise = samara();
        Ausgabe ausgabe = reiseService.ausgabeHinzufuegen(reise, "Flug", new BigDecimal("300.00"));

        assertMeldung("Die Kategorie darf nicht leer sein.", () ->
                reiseService.ausgabeAendern(ausgabe, " ", new BigDecimal("10.00")));
        assertMeldung("Die Kategorie darf höchstens 255 Zeichen haben.", () ->
                reiseService.ausgabeAendern(ausgabe, "k".repeat(256), new BigDecimal("10.00")));
        assertMeldung("Ein Ausgabenbetrag darf nicht negativ sein.", () ->
                reiseService.ausgabeAendern(ausgabe, "Bahn", new BigDecimal("-5.00")));
        assertMeldung("Der Betrag ist zu groß.", () ->
                reiseService.ausgabeAendern(ausgabe, "Bahn", new BigDecimal("10000000000")));

        Ausgabe gespeichert = reiseService.ausgabeFuerReise(ausgabe.getAusgabeID(), reise).orElseThrow();
        assertEquals("Flug", gespeichert.getKategorie());
        assertEquals(0, new BigDecimal("300.00").compareTo(gespeichert.getBetrag()));
    }

    @Test
    void ausgabeWirdNurInnerhalbIhrerReiseGefunden() {
        Reise reise = samara();
        Reise fremde = reiseEinesAnderenProfils();
        Ausgabe ausgabe = reiseService.ausgabeHinzufuegen(fremde, "Hotel", new BigDecimal("400.00"));

        assertTrue(reiseService.ausgabeFuerReise(ausgabe.getAusgabeID(), reise).isEmpty());
        assertTrue(reiseService.ausgabeFuerReise(999999, reise).isEmpty());
        assertTrue(reiseService.ausgabeFuerReise(ausgabe.getAusgabeID(), fremde).isPresent());
    }

    @Test
    void ausgabeLoeschenNimmtSieAusDerListeUndAusDemBudgetStand() {
        Reise reise = samara();
        Ausgabe flug = reiseService.ausgabeHinzufuegen(reise, "Flug", new BigDecimal("300.00"));
        reiseService.ausgabeHinzufuegen(reise, "Hotel", new BigDecimal("250.00"));

        reiseService.ausgabeLoeschen(reise, flug.getAusgabeID());

        List<Ausgabe> ausgaben = reiseService.ausgaben(reise);
        assertEquals(1, ausgaben.size());
        assertEquals("Hotel", ausgaben.get(0).getKategorie());
        assertEquals(0, new BigDecimal("250.00").compareTo(reiseService.budgetStand(reise).ausgegeben()));
    }

    @Test
    void ausgabeEinerFremdenReiseOderUnbekannteAusgabeLaesstSichNichtLoeschen() {
        Reise reise = samara();
        Reise fremde = reiseEinesAnderenProfils();
        Ausgabe ausgabe = reiseService.ausgabeHinzufuegen(fremde, "Hotel", new BigDecimal("400.00"));

        assertThrows(IllegalArgumentException.class, () ->
                reiseService.ausgabeLoeschen(reise, ausgabe.getAusgabeID()));
        assertThrows(IllegalArgumentException.class, () ->
                reiseService.ausgabeLoeschen(reise, 999999));
        assertEquals(1, reiseService.ausgaben(fremde).size());
    }

    @Test
    void aktivitaetLoeschenNimmtSieAusDemTagesplan() {
        Reise reise = samara();
        Aktivitaet ankunft = reiseService.aktivitaetHinzufuegen(reise, LocalDate.of(2027, 3, 1), LocalTime.of(9, 0), "Ankunft");
        reiseService.aktivitaetHinzufuegen(reise, LocalDate.of(2027, 3, 14), LocalTime.of(18, 0), "Abflug");

        reiseService.aktivitaetLoeschen(reise, ankunft.getAktivitaetID());

        List<Aktivitaet> tagesplan = reiseService.tagesplan(reise);
        assertEquals(1, tagesplan.size());
        assertEquals("Abflug", tagesplan.get(0).getTitel());
    }

    @Test
    void aktivitaetEinerFremdenReiseOderUnbekannteAktivitaetLaesstSichNichtLoeschen() {
        Reise reise = samara();
        Reise fremde = reiseEinesAnderenProfils();
        Aktivitaet aktivitaet = reiseService.aktivitaetHinzufuegen(fremde, LocalDate.of(2027, 5, 2), LocalTime.of(10, 0), "Palast");

        assertThrows(IllegalArgumentException.class, () ->
                reiseService.aktivitaetLoeschen(reise, aktivitaet.getAktivitaetID()));
        assertThrows(IllegalArgumentException.class, () ->
                reiseService.aktivitaetLoeschen(reise, 999999));
        assertEquals(1, reiseService.tagesplan(fremde).size());
    }

    @Test
    void packeintragLoeschenNimmtIhnVonDerListe() {
        Reise reise = samara();
        Packliste pass = reiseService.packeintragHinzufuegen(reise, "Reisepass");
        reiseService.packeintragHinzufuegen(reise, "Adapter");

        reiseService.packeintragLoeschen(reise, pass.getPackeintragID());

        List<Packliste> packliste = reiseService.packliste(reise);
        assertEquals(1, packliste.size());
        assertEquals("Adapter", packliste.get(0).getBezeichnung());
    }

    @Test
    void packeintragEinerFremdenReiseOderUnbekannterPackeintragLaesstSichNichtLoeschen() {
        Reise reise = samara();
        Reise fremde = reiseEinesAnderenProfils();
        Packliste eintrag = reiseService.packeintragHinzufuegen(fremde, "Ladekabel");

        assertThrows(IllegalArgumentException.class, () ->
                reiseService.packeintragLoeschen(reise, eintrag.getPackeintragID()));
        assertThrows(IllegalArgumentException.class, () ->
                reiseService.packeintragLoeschen(reise, 999999));
        assertEquals(1, reiseService.packliste(fremde).size());
    }

    private Reise samara() {
        return reiseService.reiseAnlegen(benutzer, sprache, "Samara", "Russland",
                new BigDecimal("1000.00"), LocalDate.of(2027, 3, 1), LocalDate.of(2027, 3, 14));
    }

    private Reise reiseEinesAnderenProfils() {
        Benutzer anderer = benutzerRepository.save(new Benutzer("Schayan", "Goudarzi", 0));
        return reiseService.reiseAnlegen(anderer, sprache, "Seoul", "Korea",
                new BigDecimal("1500.00"), LocalDate.of(2027, 5, 1), LocalDate.of(2027, 5, 10));
    }

    // Die Reise steht noch so da, wie samara() sie angelegt hat.
    private void assertUnveraendertSamara(Reise reise) {
        Reise gespeichert = reiseService.reiseFuerBenutzer(reise.getReiseID(), benutzer).orElseThrow();
        assertEquals("Samara", gespeichert.getZiel());
        assertEquals("Russland", gespeichert.getLand());
        assertEquals("Russisch", gespeichert.getSprache().getName());
        assertEquals(0, new BigDecimal("1000.00").compareTo(gespeichert.getBudget()));
        assertEquals(LocalDate.of(2027, 3, 1), gespeichert.getStartdatum());
        assertEquals(LocalDate.of(2027, 3, 14), gespeichert.getEnddatum());
    }

    @Test
    void betraegeWerdenAufZweiNachkommastellenGerundetGespeichert() {
        Reise reise = reiseService.reiseAnlegen(benutzer, sprache, "Samara", "Russland",
                new BigDecimal("1000.005"), LocalDate.of(2027, 4, 10), LocalDate.of(2027, 4, 20));
        assertEquals(new BigDecimal("1000.01"), reise.getBudget());

        Ausgabe essen = reiseService.ausgabeHinzufuegen(reise, "Essen", new BigDecimal("12.345"));
        assertEquals(new BigDecimal("12.35"), essen.getBetrag());
        Ausgabe trinkgeld = reiseService.ausgabeHinzufuegen(reise, "Trinkgeld", new BigDecimal("0.004"));
        assertEquals(new BigDecimal("0.00"), trinkgeld.getBetrag());
    }

    private void assertMeldung(String erwartet, Executable aufruf) {
        assertEquals(erwartet, assertThrows(EingabeFehler.class, aufruf).getMessage());
    }
}
