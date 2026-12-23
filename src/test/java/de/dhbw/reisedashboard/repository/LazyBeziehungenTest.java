package de.dhbw.reisedashboard.repository;

import de.dhbw.reisedashboard.model.Benutzer;
import de.dhbw.reisedashboard.model.Lektion;
import de.dhbw.reisedashboard.model.Quiz;
import de.dhbw.reisedashboard.model.Reise;
import de.dhbw.reisedashboard.model.Sprache;
import org.hibernate.LazyInitializationException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Prueft, dass die Abfragen, deren Ergebnis die Controller ins Model legen, die Beziehungen
 * mitladen, die die Seiten anzeigen (reise.sprache, quiz.lektion, lektion.sprache). Beim Rendern
 * ist keine Datenbank-Sitzung mehr offen (open-in-view ist aus), ein nicht geladenes Feld gaebe
 * dort eine LazyInitializationException.
 *
 * Die Klasse laeuft deshalb bewusst OHNE @Transactional: mit einer Transaktion um den Test bliebe
 * die Sitzung offen und der Fehler fiele nie auf. Dafuer rollt hier nichts zurueck. Die Testdaten
 * haben eigene Namen und werden in @AfterEach wieder geloescht, Kinder vor Eltern.
 */
@SpringBootTest
class LazyBeziehungenTest {

    @Autowired
    private ReiseRepository reiseRepository;
    @Autowired
    private QuizRepository quizRepository;
    @Autowired
    private LektionRepository lektionRepository;
    @Autowired
    private SpracheRepository spracheRepository;
    @Autowired
    private BenutzerRepository benutzerRepository;

    private Benutzer benutzer;
    private Sprache sprache;
    private Lektion lektion;
    private Reise reise;
    private Quiz quiz;

    @BeforeEach
    void anlegen() {
        benutzer = benutzerRepository.save(new Benutzer("LazyTest", "Benutzer", 0));
        sprache = spracheRepository.save(new Sprache("LazyTest-Sprache"));
        lektion = lektionRepository.save(new Lektion(sprache, "LazyTest-Lektion"));
        reise = reiseRepository.save(new Reise(benutzer, sprache, "LazyTest-Ziel", new BigDecimal("100.00"),
                "LazyTest-Land", LocalDate.of(2027, 6, 1), LocalDate.of(2027, 6, 7)));
        quiz = quizRepository.save(new Quiz(benutzer, lektion, 1, 2));
    }

    @Test
    void lektionenEinerSpracheBringenIhreSpracheMit() {
        Lektion geladen = lektionRepository.findBySprache(sprache).get(0);

        assertEquals("LazyTest-Sprache", geladen.getSprache().getName());
    }

    @AfterEach
    void aufraeumen() {
        if (quiz != null) {
            quizRepository.deleteById(quiz.getQuizID());
        }
        if (reise != null) {
            reiseRepository.deleteById(reise.getReiseID());
        }
        if (lektion != null) {
            lektionRepository.deleteById(lektion.getLektionID());
        }
        if (sprache != null) {
            spracheRepository.deleteById(sprache.getSpracheID());
        }
        if (benutzer != null) {
            benutzerRepository.deleteById(benutzer.getBenutzerID());
        }
    }

    @Test
    void reiselisteLaedtDieSpracheMit() {
        List<Reise> reisen = reiseRepository.findByBenutzerOrderByStartdatumAsc(benutzer);

        assertEquals(1, reisen.size());
        assertEquals("LazyTest-Sprache", reisen.get(0).getSprache().getName());
    }

    @Test
    void einzelneReiseLaedtDieSpracheMit() {
        Reise geladen = reiseRepository.findByReiseIDAndBenutzer(reise.getReiseID(), benutzer).orElseThrow();

        assertEquals("LazyTest-Sprache", geladen.getSprache().getName());
    }

    @Test
    void quizErgebnisLaedtLektionUndSpracheMit() {
        Quiz geladen = quizRepository.findByQuizIDAndBenutzer(quiz.getQuizID(), benutzer).orElseThrow();

        assertEquals("LazyTest-Lektion", geladen.getLektion().getName());
        assertEquals("LazyTest-Sprache", geladen.getLektion().getSprache().getName());
    }

    @Test
    void lektionPerIdLaedtDieSpracheMit() {
        Lektion geladen = lektionRepository.findById(lektion.getLektionID()).orElseThrow();

        assertEquals("LazyTest-Sprache", geladen.getSprache().getName());
    }

    // Gegenprobe: ohne Graph bleibt eine Beziehung ungeladen und der Zugriff scheitert. Zeigt, dass
    // die Tests oben wirklich ausserhalb einer Sitzung zugreifen und nicht zufaellig gruen sind.
    @Test
    void ohneEntityGraphScheitertDerZugriffAusserhalbDerSitzung() {
        Quiz ohneGraph = quizRepository.findById(quiz.getQuizID()).orElseThrow();

        assertThrows(LazyInitializationException.class, () -> ohneGraph.getLektion().getName());
    }
}
