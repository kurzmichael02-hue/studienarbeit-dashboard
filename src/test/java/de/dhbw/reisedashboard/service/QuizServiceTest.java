package de.dhbw.reisedashboard.service;

import de.dhbw.reisedashboard.model.Benutzer;
import de.dhbw.reisedashboard.model.Lektion;
import de.dhbw.reisedashboard.model.Quiz;
import de.dhbw.reisedashboard.model.Sprache;
import de.dhbw.reisedashboard.model.Vokabel;
import de.dhbw.reisedashboard.repository.BenutzerRepository;
import de.dhbw.reisedashboard.repository.LektionRepository;
import de.dhbw.reisedashboard.repository.SpracheRepository;
import de.dhbw.reisedashboard.repository.VokabelRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Prueft die Quiz-Logik: dass aus einer Lektion sinnvolle Fragen entstehen (auch aus einer kleinen
 * oder leeren), dass richtige Antworten gezaehlt werden und den Rang erhoehen, was die Auswertung je
 * Frage enthaelt, und dass die Highscore-Liste nach Rang und bei Gleichstand nach Name sortiert ist.
 */
@SpringBootTest
@Transactional
class QuizServiceTest {

    @Autowired
    private QuizService quizService;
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
    private List<Vokabel> vokabeln;

    @BeforeEach
    void anlegen() {
        benutzer = benutzerRepository.save(new Benutzer("Michael", "Kurz", 0));
        Sprache sprache = spracheRepository.save(new Sprache("Testsprache"));
        lektion = lektionRepository.save(new Lektion(sprache, "Testlektion"));
        vokabeln = new ArrayList<>();
        vokabeln.add(vokabelRepository.save(new Vokabel(lektion, "Hallo", "Privet", "Privet")));
        vokabeln.add(vokabelRepository.save(new Vokabel(lektion, "Danke", "Spasibo", "Spasibo")));
        vokabeln.add(vokabelRepository.save(new Vokabel(lektion, "Ja", "Da", "Da")));
        vokabeln.add(vokabelRepository.save(new Vokabel(lektion, "Nein", "Net", "Net")));
    }

    @Test
    void fragenHabenDieRichtigeAntwortUnterDenOptionen() {
        List<QuizFrage> fragen = quizService.fragen(lektion);
        assertEquals(vokabeln.size(), fragen.size());

        Map<Integer, String> richtigeBedeutung = new LinkedHashMap<>();
        for (Vokabel vokabel : vokabeln) {
            richtigeBedeutung.put(vokabel.getVokabelID(), vokabel.getDeutsch());
        }
        for (QuizFrage frage : fragen) {
            assertEquals(4, frage.optionen().size());
            assertTrue(frage.optionen().contains(richtigeBedeutung.get(frage.vokabelID())));
        }
    }

    @Test
    void gleicheBedeutungStehtNieZweimalZurAuswahl() {
        // Zwei Vokabeln mit derselben deutschen Bedeutung in einer Lektion.
        vokabelRepository.save(new Vokabel(lektion, "Hallo", "Zdravstvujte", "Zdravstvujte"));

        for (QuizFrage frage : quizService.fragen(lektion)) {
            assertEquals(frage.optionen().size(), new HashSet<>(frage.optionen()).size());
        }
    }

    @Test
    void alleRichtigGibtVollePunkteUndErhoehtDenRang() {
        Map<Integer, String> antworten = new LinkedHashMap<>();
        for (Vokabel vokabel : vokabeln) {
            antworten.put(vokabel.getVokabelID(), vokabel.getDeutsch());
        }

        Quiz quiz = quizService.auswerten(benutzer, lektion, antworten).quiz();

        assertEquals(4, quiz.getPunkte());
        assertEquals(4, quiz.getAnzahlFragen());
        assertEquals(4, benutzerRepository.findById(benutzer.getBenutzerID()).orElseThrow().getRang());
    }

    @Test
    void falscheAntwortGibtKeinenPunkt() {
        Map<Integer, String> antworten = new LinkedHashMap<>();
        antworten.put(vokabeln.get(0).getVokabelID(), vokabeln.get(0).getDeutsch());
        antworten.put(vokabeln.get(1).getVokabelID(), "voelliger quatsch");
        antworten.put(vokabeln.get(2).getVokabelID(), vokabeln.get(2).getDeutsch());
        antworten.put(vokabeln.get(3).getVokabelID(), vokabeln.get(3).getDeutsch());

        Quiz quiz = quizService.auswerten(benutzer, lektion, antworten).quiz();

        assertEquals(3, quiz.getPunkte());
        assertEquals(4, quiz.getAnzahlFragen());
    }

    @Test
    void nichtBeantworteteFrageZaehltAlsFalsch() {
        // Die erste Frage bleibt offen, die anderen drei sind richtig.
        Map<Integer, String> antworten = new LinkedHashMap<>();
        for (Vokabel vokabel : vokabeln.subList(1, 4)) {
            antworten.put(vokabel.getVokabelID(), vokabel.getDeutsch());
        }

        Quiz quiz = quizService.auswerten(benutzer, lektion, antworten).quiz();

        assertEquals(3, quiz.getPunkte());
        assertEquals(4, quiz.getAnzahlFragen());
    }

    @Test
    void abgabeOhneAntwortenGibtNullVonAllenFragen() {
        Quiz quiz = quizService.auswerten(benutzer, lektion, new LinkedHashMap<>()).quiz();

        assertEquals(0, quiz.getPunkte());
        assertEquals(quizService.fragen(lektion).size(), quiz.getAnzahlFragen());
        assertEquals(4, quiz.getAnzahlFragen());
        assertEquals(0, benutzerRepository.findById(benutzer.getBenutzerID()).orElseThrow().getRang());
    }

    @Test
    void antwortZuFremderVokabelWirdIgnoriert() {
        Lektion andereLektion = lektionRepository.save(new Lektion(lektion.getSprache(), "Andere Lektion"));
        Vokabel fremd = vokabelRepository.save(new Vokabel(andereLektion, "Wasser", "Voda", "Voda"));

        Map<Integer, String> antworten = new LinkedHashMap<>();
        antworten.put(vokabeln.get(0).getVokabelID(), vokabeln.get(0).getDeutsch());
        antworten.put(fremd.getVokabelID(), fremd.getDeutsch());

        Quiz quiz = quizService.auswerten(benutzer, lektion, antworten).quiz();

        assertEquals(1, quiz.getPunkte());
        assertEquals(4, quiz.getAnzahlFragen());
    }

    @Test
    void antwortMitKommaWirdRichtigGewertet() {
        Vokabel mitKomma = vokabelRepository.save(new Vokabel(lektion, "Ja, bitte", "Da, pozhalujsta", "Da, pozhalujsta"));

        Map<Integer, String> antworten = new LinkedHashMap<>();
        antworten.put(mitKomma.getVokabelID(), "Ja, bitte");

        Quiz quiz = quizService.auswerten(benutzer, lektion, antworten).quiz();

        assertEquals(1, quiz.getPunkte());
        assertEquals(5, quiz.getAnzahlFragen());
    }

    @Test
    void auswertungZeigtJeFrageWasGewaehltWurdeUndWasRichtigIst() {
        Map<Integer, String> antworten = new LinkedHashMap<>();
        antworten.put(vokabeln.get(0).getVokabelID(), "hallo "); // Gross-/Kleinschreibung und Leerraum egal
        antworten.put(vokabeln.get(1).getVokabelID(), "Nein");
        // Die dritte und vierte Frage bleiben offen.

        QuizAuswertung ergebnis = quizService.auswerten(benutzer, lektion, antworten);

        assertEquals(1, ergebnis.quiz().getPunkte());
        assertEquals(4, ergebnis.antworten().size());
        assertEquals(new QuizAuswertung.Antwort("Privet", "hallo ", "Hallo", true), antwortZu(ergebnis, "Privet"));
        assertEquals(new QuizAuswertung.Antwort("Spasibo", "Nein", "Danke", false), antwortZu(ergebnis, "Spasibo"));
        assertEquals(new QuizAuswertung.Antwort("Da", "", "Ja", false), antwortZu(ergebnis, "Da"));
    }

    private QuizAuswertung.Antwort antwortZu(QuizAuswertung ergebnis, String wort) {
        return ergebnis.antworten().stream().filter(a -> a.wort().equals(wort)).findFirst().orElseThrow();
    }

    @Test
    void lektionMitWenigerAlsVierVokabelnGibtEntsprechendWenigerOptionen() {
        Lektion kleine = lektionRepository.save(new Lektion(lektion.getSprache(), "Kleine Lektion"));
        Vokabel wasser = vokabelRepository.save(new Vokabel(kleine, "Wasser", "Voda", "Voda"));
        Vokabel brot = vokabelRepository.save(new Vokabel(kleine, "Brot", "Khleb", "Khleb"));

        List<QuizFrage> fragen = quizService.fragen(kleine);

        assertEquals(2, fragen.size());
        for (QuizFrage frage : fragen) {
            assertEquals(2, frage.optionen().size());
            assertTrue(frage.optionen().containsAll(List.of("Wasser", "Brot")));
        }

        Map<Integer, String> antworten = new LinkedHashMap<>();
        antworten.put(wasser.getVokabelID(), "Wasser");
        antworten.put(brot.getVokabelID(), "Wasser");
        Quiz quiz = quizService.auswerten(benutzer, kleine, antworten).quiz();

        assertEquals(1, quiz.getPunkte());
        assertEquals(2, quiz.getAnzahlFragen());
    }

    @Test
    void lektionMitEinerVokabelHatNurDieRichtigeAntwortZurAuswahl() {
        Lektion einzelne = lektionRepository.save(new Lektion(lektion.getSprache(), "Einzelne Vokabel"));
        vokabelRepository.save(new Vokabel(einzelne, "Wasser", "Voda", "Voda"));

        List<QuizFrage> fragen = quizService.fragen(einzelne);

        assertEquals(1, fragen.size());
        assertEquals(List.of("Wasser"), fragen.get(0).optionen());
    }

    @Test
    void leereLektionHatKeineFragenUndGibtNullVonNull() {
        Lektion leer = lektionRepository.save(new Lektion(lektion.getSprache(), "Leere Lektion"));

        assertTrue(quizService.fragen(leer).isEmpty());

        // Eine Antwort, die zu keiner Frage der Lektion gehoert, aendert daran nichts.
        Map<Integer, String> antworten = new LinkedHashMap<>();
        antworten.put(vokabeln.get(0).getVokabelID(), vokabeln.get(0).getDeutsch());
        QuizAuswertung ergebnis = quizService.auswerten(benutzer, leer, antworten);

        assertEquals(0, ergebnis.quiz().getPunkte());
        assertEquals(0, ergebnis.quiz().getAnzahlFragen());
        assertTrue(ergebnis.antworten().isEmpty());
        assertEquals(0, benutzerRepository.findById(benutzer.getBenutzerID()).orElseThrow().getRang());
    }

    @Test
    void highscoreOrdnetGleichstandNachNachnameVornameUndKennung() {
        // Alle mit demselben, sonst nicht vergebenen Rang; angelegt in anderer Reihenfolge als erwartet.
        Benutzer zoe = benutzerRepository.save(new Benutzer("Zoe", "Zimmer", 987654));
        Benutzer ersteAnna = benutzerRepository.save(new Benutzer("Anna", "Zimmer", 987654));
        Benutzer max = benutzerRepository.save(new Benutzer("Max", "Abel", 987654));
        Benutzer zweiteAnna = benutzerRepository.save(new Benutzer("Anna", "Zimmer", 987654));
        Benutzer bester = benutzerRepository.save(new Benutzer("Zacharias", "Zuletzt", 987655));

        List<Integer> oben = quizService.highscore().stream().limit(5).map(Benutzer::getBenutzerID).toList();

        assertEquals(List.of(bester.getBenutzerID(), max.getBenutzerID(), ersteAnna.getBenutzerID(),
                zweiteAnna.getBenutzerID(), zoe.getBenutzerID()), oben);
    }

    @Test
    void highscoreIstNachRangAbsteigendSortiert() {
        Benutzer anderer = benutzerRepository.save(new Benutzer("Schayan", "G", 0));
        Map<Integer, String> alleRichtig = new LinkedHashMap<>();
        for (Vokabel vokabel : vokabeln) {
            alleRichtig.put(vokabel.getVokabelID(), vokabel.getDeutsch());
        }
        quizService.auswerten(benutzer, lektion, alleRichtig); // benutzer bekommt 4 Punkte
        quizService.auswerten(anderer, lektion, new LinkedHashMap<>()); // anderer bleibt bei 0

        List<Benutzer> rangliste = quizService.highscore();
        int platzBenutzer = indexVon(rangliste, benutzer.getBenutzerID());
        int platzAnderer = indexVon(rangliste, anderer.getBenutzerID());
        assertTrue(platzBenutzer < platzAnderer);
    }

    private int indexVon(List<Benutzer> liste, Integer benutzerID) {
        for (int i = 0; i < liste.size(); i++) {
            if (liste.get(i).getBenutzerID().equals(benutzerID)) {
                return i;
            }
        }
        return -1;
    }
}
