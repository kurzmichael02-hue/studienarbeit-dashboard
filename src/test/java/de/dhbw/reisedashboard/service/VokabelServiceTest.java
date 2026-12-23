package de.dhbw.reisedashboard.service;

import de.dhbw.reisedashboard.StellbareUhr;
import de.dhbw.reisedashboard.model.Benutzer;
import de.dhbw.reisedashboard.model.Lektion;
import de.dhbw.reisedashboard.model.Lernfortschritt;
import de.dhbw.reisedashboard.model.Sprache;
import de.dhbw.reisedashboard.model.Vokabel;
import de.dhbw.reisedashboard.repository.BenutzerRepository;
import de.dhbw.reisedashboard.repository.LektionRepository;
import de.dhbw.reisedashboard.repository.LernfortschrittRepository;
import de.dhbw.reisedashboard.repository.SpracheRepository;
import de.dhbw.reisedashboard.repository.VokabelRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Prueft die Vokabel-Logik: neue Vokabeln sind faellig, eine richtige Antwort rueckt die Karte
 * ein Fach hoeher (dann heute nicht mehr faellig), eine falsche haelt sie in Fach 1. Die Uhr ist
 * gestellt, damit zwischen den Uebungen Tage vergehen koennen.
 */
@SpringBootTest
@Transactional
class VokabelServiceTest {

    private static final LocalDate START = LocalDate.of(2027, 3, 1);

    @Autowired
    private VokabelService vokabelService;
    @Autowired
    private StellbareUhr uhr;
    @Autowired
    private LernfortschrittRepository lernfortschrittRepository;
    @Autowired
    private BenutzerRepository benutzerRepository;
    @Autowired
    private SpracheRepository spracheRepository;
    @Autowired
    private LektionRepository lektionRepository;
    @Autowired
    private VokabelRepository vokabelRepository;

    private Benutzer benutzer;
    private Lektion lektion;
    private Vokabel haus;
    private Vokabel baum;

    @BeforeEach
    void anlegen() {
        uhr.stelleAuf(START);
        benutzer = benutzerRepository.save(new Benutzer("Michael", "Kurz", 0));
        Sprache sprache = spracheRepository.save(new Sprache("Russisch"));
        lektion = lektionRepository.save(new Lektion(sprache, "Erste Woerter"));
        haus = vokabelRepository.save(new Vokabel(lektion, "Haus", "dom", "dom"));
        baum = vokabelRepository.save(new Vokabel(lektion, "Baum", "derevo", "derevo"));
    }

    @AfterEach
    void uhrZuruecksetzen() {
        uhr.zuruecksetzen();
    }

    private Lernfortschritt fortschrittVon(Vokabel vokabel) {
        return lernfortschrittRepository.findByBenutzerAndVokabel(benutzer, vokabel).orElseThrow();
    }

    private boolean istHeuteFaellig(Vokabel vokabel) {
        return vokabelService.faelligeVokabeln(benutzer, lektion).stream()
                .anyMatch(v -> v.getVokabelID().equals(vokabel.getVokabelID()));
    }

    // Legt die Karte direkt in ein Fach, zuletzt geuebt am Starttag.
    private void legeInFach(Vokabel vokabel, int fach, int wiederholungen) {
        lernfortschrittRepository.save(new Lernfortschritt(benutzer, vokabel, String.valueOf(fach),
                wiederholungen, START.atTime(18, 30)));
    }

    @Test
    void neueVokabelnSindAlleFaellig() {
        List<Vokabel> faellig = vokabelService.faelligeVokabeln(benutzer, lektion);
        assertEquals(2, faellig.size());
    }

    @Test
    void richtigBeantwortetRuecktEinFachHochUndIstHeuteNichtMehrFaellig() {
        vokabelService.beantworten(benutzer, haus, true);

        // "haus" liegt jetzt in Fach 2 (Pause 3 Tage), also heute nicht mehr faellig; "baum" schon.
        List<Vokabel> faellig = vokabelService.faelligeVokabeln(benutzer, lektion);
        assertEquals(1, faellig.size());
        assertEquals("Baum", faellig.get(0).getDeutsch());

        assertEquals("2", fortschrittVon(haus).getStatus());
    }

    @Test
    void falschBeantwortetHaeltInFachEinsUndKommtErstMorgenWieder() {
        vokabelService.beantworten(benutzer, haus, false);

        assertEquals("1", fortschrittVon(haus).getStatus());

        // Nach dem Ueben ist die Karte heute nicht noch einmal faellig (Fach 1 = 1 Tag Pause),
        // heute bleibt nur die ungeuebte "baum".
        List<Vokabel> faellig = vokabelService.faelligeVokabeln(benutzer, lektion);
        assertEquals(1, faellig.size());
        assertEquals("Baum", faellig.get(0).getDeutsch());

        uhr.tageWeiter(1);
        assertTrue(istHeuteFaellig(haus));
    }

    @Test
    void wiederholungenWerdenGezaehlt() {
        vokabelService.beantworten(benutzer, haus, true);   // Fach 2, wieder faellig in 3 Tagen
        uhr.tageWeiter(3);
        vokabelService.beantworten(benutzer, haus, true);   // Fach 3

        Lernfortschritt fortschritt = fortschrittVon(haus);
        assertEquals(2, fortschritt.getWiederholungen());
        assertEquals("3", fortschritt.getStatus());
    }

    @Test
    void falschWirftAusHoeheremFachZurueckInFachEins() {
        vokabelService.beantworten(benutzer, haus, true);   // Fach 2
        uhr.tageWeiter(3);
        vokabelService.beantworten(benutzer, haus, true);   // Fach 3
        uhr.tageWeiter(7);
        vokabelService.beantworten(benutzer, haus, false);  // zurueck in Fach 1

        Lernfortschritt fortschritt = fortschrittVon(haus);
        assertEquals("1", fortschritt.getStatus());
        assertEquals(3, fortschritt.getWiederholungen());
    }

    @Test
    void zweiteAntwortAmSelbenTagAendertNichts() {
        vokabelService.beantworten(benutzer, haus, true);
        LocalDateTime ersteUebung = fortschrittVon(haus).getLetzteUebung();

        // Doppelklick oder "zurueck und erneut senden", ein paar Stunden spaeter am selben Tag.
        uhr.stelleAuf(START.atTime(21, 45));
        vokabelService.beantworten(benutzer, haus, true);
        vokabelService.beantworten(benutzer, haus, true);
        vokabelService.beantworten(benutzer, haus, false);

        Lernfortschritt fortschritt = fortschrittVon(haus);
        assertEquals("2", fortschritt.getStatus());
        assertEquals(1, fortschritt.getWiederholungen());
        assertEquals(ersteUebung, fortschritt.getLetzteUebung());
    }

    @Test
    void letzteUebungKommtVonDerUhrUndNichtVonDerSystemzeit() {
        uhr.stelleAuf(START.atTime(9, 15));
        vokabelService.beantworten(benutzer, haus, true);
        lernfortschrittRepository.flush();

        assertEquals(START.atTime(9, 15), fortschrittVon(haus).getLetzteUebung());

        uhr.stelleAuf(START.plusDays(3).atTime(7, 0));
        vokabelService.beantworten(benutzer, haus, true);
        lernfortschrittRepository.flush();

        assertEquals(START.plusDays(3).atTime(7, 0), fortschrittVon(haus).getLetzteUebung());
    }

    @ParameterizedTest
    @CsvSource({"1, 1", "2, 3", "3, 7", "4, 14", "5, 30"})
    void karteIstEinenTagVorAblaufNochNichtFaelligUndAmTagDesAblaufsSchon(int fach, int abstand) {
        legeInFach(haus, fach, 4);

        uhr.stelleAuf(START.plusDays(abstand - 1).atTime(23, 59));
        assertFalse(istHeuteFaellig(haus));
        vokabelService.beantworten(benutzer, haus, true);
        assertEquals(String.valueOf(fach), fortschrittVon(haus).getStatus());
        assertEquals(4, fortschrittVon(haus).getWiederholungen());

        uhr.stelleAuf(START.plusDays(abstand).atTime(0, 1));
        assertTrue(istHeuteFaellig(haus));
        vokabelService.beantworten(benutzer, haus, true);
        assertEquals(String.valueOf(Math.min(fach + 1, 5)), fortschrittVon(haus).getStatus());
        assertEquals(5, fortschrittVon(haus).getWiederholungen());
    }

    @Test
    void falschNachFaelligerWiederholungFuehrtInFachEins() {
        legeInFach(haus, 4, 6);

        uhr.stelleAuf(START.plusDays(14));
        vokabelService.beantworten(benutzer, haus, false);

        Lernfortschritt fortschritt = fortschrittVon(haus);
        assertEquals("1", fortschritt.getStatus());
        assertEquals(7, fortschritt.getWiederholungen());
        assertEquals(START.plusDays(14).atTime(12, 0), fortschritt.getLetzteUebung());

        // Fach 1 heisst: heute nicht noch einmal, morgen wieder.
        assertFalse(istHeuteFaellig(haus));
        uhr.tageWeiter(1);
        assertTrue(istHeuteFaellig(haus));
    }
}
