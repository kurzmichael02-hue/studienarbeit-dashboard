package de.dhbw.reisedashboard.service;

import de.dhbw.reisedashboard.StellbareUhr;
import de.dhbw.reisedashboard.model.Benutzer;
import de.dhbw.reisedashboard.model.Lektion;
import de.dhbw.reisedashboard.model.Reise;
import de.dhbw.reisedashboard.model.Sprache;
import de.dhbw.reisedashboard.model.Vokabel;
import de.dhbw.reisedashboard.repository.BenutzerRepository;
import de.dhbw.reisedashboard.repository.LektionRepository;
import de.dhbw.reisedashboard.repository.SpracheRepository;
import de.dhbw.reisedashboard.repository.VokabelRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Prueft, dass das Dashboard die richtigen Zahlen liefert: nur anstehende Reisen samt Budget, der
 * Packlisten-Fortschritt in Prozent (abgerundet), der je Sprache gezaehlte Lernfortschritt und die
 * Zahl der heute faelligen Vokabeln.
 */
@SpringBootTest
@Transactional
class DashboardServiceTest {

    @Autowired
    private DashboardService dashboardService;
    @Autowired
    private ReiseService reiseService;
    @Autowired
    private VokabelService vokabelService;
    @Autowired
    private BenutzerRepository benutzerRepository;
    @Autowired
    private SpracheRepository spracheRepository;
    @Autowired
    private LektionRepository lektionRepository;
    @Autowired
    private VokabelRepository vokabelRepository;
    @Autowired
    private StellbareUhr uhr;

    private Benutzer benutzer;
    private Sprache sprache;

    @BeforeEach
    void anlegen() {
        benutzer = benutzerRepository.save(new Benutzer("Michael", "Kurz", 0));
        sprache = spracheRepository.save(new Sprache("Testsprache"));
    }

    @AfterEach
    void uhrZuruecksetzen() {
        uhr.zuruecksetzen();
    }

    @Test
    void zaehltNurAnstehendeReisenUndSummiertDerenBudget() {
        LocalDate heute = LocalDate.of(2027, 3, 10);
        uhr.stelleAuf(heute);
        reiseService.reiseAnlegen(benutzer, sprache, "Moskau", "Russland",
                new BigDecimal("200.00"), heute, heute.plusDays(5));
        reiseService.reiseAnlegen(benutzer, sprache, "Vergangenes", "Russland",
                new BigDecimal("999.00"), heute.minusDays(10), heute.minusDays(5));

        DashboardDaten daten = dashboardService.fuer(benutzer);

        assertEquals(1, daten.geplanteReisen());
        assertEquals(0, new BigDecimal("200.00").compareTo(daten.gesamtbudget()));
        assertEquals(1, daten.anstehendeReisen().size());
    }

    @Test
    void packlisteProzentZaehltAbgehakteEintraege() {
        LocalDate heute = LocalDate.of(2027, 3, 10);
        uhr.stelleAuf(heute);
        Reise reise = reiseService.reiseAnlegen(benutzer, sprache, "Moskau", "Russland",
                new BigDecimal("100.00"), heute, heute.plusDays(3));
        reiseService.packeintragHinzufuegen(reise, "Reisepass");
        var zweiter = reiseService.packeintragHinzufuegen(reise, "Ladekabel");
        reiseService.packeintragSetzen(reise, zweiter.getPackeintragID(), true); // einer von zwei abgehakt

        DashboardDaten daten = dashboardService.fuer(benutzer);

        assertEquals(50, daten.packlisteProzent());
    }

    @Test
    void reiseDieHeuteEndetStehtNochAnEineDieGesternEndeteNichtMehr() {
        LocalDate heute = LocalDate.of(2027, 3, 10);
        uhr.stelleAuf(heute);
        reiseService.reiseAnlegen(benutzer, sprache, "Endet heute", "Russland",
                new BigDecimal("300.00"), heute.minusDays(4), heute);
        reiseService.reiseAnlegen(benutzer, sprache, "Endete gestern", "Russland",
                new BigDecimal("700.00"), heute.minusDays(4), heute.minusDays(1));

        DashboardDaten daten = dashboardService.fuer(benutzer);

        assertEquals(1, daten.geplanteReisen());
        assertEquals(1, daten.anstehendeReisen().size());
        assertEquals("Endet heute", daten.anstehendeReisen().get(0).ziel());
        assertEquals(0, new BigDecimal("300.00").compareTo(daten.gesamtbudget()));
    }

    @Test
    void leerePacklisteGibtNullProzent() {
        // Erst ganz ohne Reise, dann mit einer Reise ohne Eintraege: beide Male 0 von 0.
        assertEquals(0, dashboardService.fuer(benutzer).packlisteProzent());

        reiseService.reiseAnlegen(benutzer, sprache, "Moskau", "Russland",
                new BigDecimal("100.00"), LocalDate.of(2027, 3, 10), LocalDate.of(2027, 3, 13));

        assertEquals(0, dashboardService.fuer(benutzer).packlisteProzent());
    }

    @Test
    void packlisteProzentWirdAbgerundetUndZeigtHundertErstWennAllesErledigtIst() {
        Reise reise = reiseService.reiseAnlegen(benutzer, sprache, "Moskau", "Russland",
                new BigDecimal("100.00"), LocalDate.of(2027, 3, 10), LocalDate.of(2027, 3, 13));
        Integer letzter = null;
        for (int i = 1; i <= 200; i++) {
            Integer id = reiseService.packeintragHinzufuegen(reise, "Teil " + i).getPackeintragID();
            if (i < 200) {
                reiseService.packeintragSetzen(reise, id, true);
            }
            letzter = id;
        }

        // 199 von 200 sind 99,5 Prozent, kaufmaennisch gerundet stuende da schon 100.
        assertEquals(99, dashboardService.fuer(benutzer).packlisteProzent());

        reiseService.packeintragSetzen(reise, letzter, true);
        assertEquals(100, dashboardService.fuer(benutzer).packlisteProzent());
    }

    @Test
    void sprachfortschrittWirdAbgerundet() {
        Lektion lektion = lektionRepository.save(new Lektion(sprache, "Testlektion"));
        Vokabel erste = vokabelRepository.save(new Vokabel(lektion, "Hallo", "Privet", "Privet"));
        Vokabel zweite = vokabelRepository.save(new Vokabel(lektion, "Danke", "Spasibo", "Spasibo"));
        vokabelRepository.save(new Vokabel(lektion, "Ja", "Da", "Da"));
        vokabelService.beantworten(benutzer, erste, true);
        vokabelService.beantworten(benutzer, zweite, false);

        DashboardDaten.SprachFortschritt fortschritt = dashboardService.fuer(benutzer).sprachFortschritt().stream()
                .filter(s -> s.sprache().equals("Testsprache"))
                .findFirst().orElseThrow();

        // 2 von 3 sind 66,7 Prozent.
        assertEquals(66, fortschritt.prozent());
    }

    @Test
    void geuebteVokabelnUndSprachfortschrittWerdenGezaehlt() {
        Lektion lektion = lektionRepository.save(new Lektion(sprache, "Testlektion"));
        Vokabel erste = vokabelRepository.save(new Vokabel(lektion, "Hallo", "Privet", "Privet"));
        vokabelRepository.save(new Vokabel(lektion, "Danke", "Spasibo", "Spasibo"));

        vokabelService.beantworten(benutzer, erste, true);

        DashboardDaten daten = dashboardService.fuer(benutzer);

        assertEquals(1, daten.geuebteVokabeln());
        DashboardDaten.SprachFortschritt fortschritt = daten.sprachFortschritt().stream()
                .filter(s -> s.sprache().equals("Testsprache"))
                .findFirst().orElseThrow();
        assertEquals(1, fortschritt.geuebt());
        assertEquals(2, fortschritt.gesamt());
        assertEquals(50, fortschritt.prozent());
    }

    @Test
    void faelligeHeuteSinktNachDemUebenUndSteigtWennDiePauseUmIst() {
        uhr.stelleAuf(LocalDate.of(2027, 3, 1));
        Lektion lektion = lektionRepository.save(new Lektion(sprache, "Testlektion"));
        Vokabel erste = vokabelRepository.save(new Vokabel(lektion, "Hallo", "Privet", "Privet"));
        vokabelRepository.save(new Vokabel(lektion, "Danke", "Spasibo", "Spasibo"));
        // Die Startdaten bringen eigene, nie geuebte Vokabeln mit, deshalb zaehlt der Test relativ.
        int vorher = dashboardService.fuer(benutzer).faelligeHeute();

        vokabelService.beantworten(benutzer, erste, true); // jetzt Fach 2, drei Tage Pause
        assertEquals(vorher - 1, dashboardService.fuer(benutzer).faelligeHeute());

        uhr.tageWeiter(2);
        assertEquals(vorher - 1, dashboardService.fuer(benutzer).faelligeHeute());

        uhr.tageWeiter(1);
        assertEquals(vorher, dashboardService.fuer(benutzer).faelligeHeute());
    }
}
