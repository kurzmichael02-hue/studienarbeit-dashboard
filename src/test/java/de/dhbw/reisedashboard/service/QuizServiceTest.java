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
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Prueft die Quiz-Logik: dass aus einer Lektion sinnvolle Fragen entstehen, dass richtige Antworten
 * gezaehlt werden und den Rang erhoehen, und dass die Highscore-Liste nach Rang sortiert ist.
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
    void alleRichtigGibtVollePunkteUndErhoehtDenRang() {
        Map<Integer, String> antworten = new LinkedHashMap<>();
        for (Vokabel vokabel : vokabeln) {
            antworten.put(vokabel.getVokabelID(), vokabel.getDeutsch());
        }

        Quiz quiz = quizService.auswerten(benutzer, lektion, antworten);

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

        Quiz quiz = quizService.auswerten(benutzer, lektion, antworten);

        assertEquals(2, quiz.getPunkte());
        assertEquals(3, quiz.getAnzahlFragen());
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
