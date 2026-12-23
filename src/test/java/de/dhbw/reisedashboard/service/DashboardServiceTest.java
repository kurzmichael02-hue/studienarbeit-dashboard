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
 * Packlisten-Fortschritt in Prozent, der je Sprache gezaehlte Lernfortschritt und die Zahl der
 * heute faelligen Vokabeln.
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
        LocalDate heute = LocalDate.now();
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
        LocalDate heute = LocalDate.now();
        Reise reise = reiseService.reiseAnlegen(benutzer, sprache, "Moskau", "Russland",
                new BigDecimal("100.00"), heute, heute.plusDays(3));
        reiseService.packeintragHinzufuegen(reise, "Reisepass");
        var zweiter = reiseService.packeintragHinzufuegen(reise, "Ladekabel");
        reiseService.packeintragUmschalten(reise, zweiter.getPackeintragID()); // einer von zwei abgehakt

        DashboardDaten daten = dashboardService.fuer(benutzer);

        assertEquals(50, daten.packlisteProzent());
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
