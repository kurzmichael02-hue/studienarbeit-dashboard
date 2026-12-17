package de.dhbw.reisedashboard.service;

import de.dhbw.reisedashboard.model.Benutzer;
import de.dhbw.reisedashboard.model.Lektion;
import de.dhbw.reisedashboard.model.Quiz;
import de.dhbw.reisedashboard.model.Vokabel;
import de.dhbw.reisedashboard.repository.BenutzerRepository;
import de.dhbw.reisedashboard.repository.QuizRepository;
import de.dhbw.reisedashboard.repository.VokabelRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;

/**
 * Der Quiz-Teil: aus den Vokabeln einer Lektion Multiple-Choice-Fragen bauen, die Antworten
 * auswerten und das Ergebnis speichern. Jede richtige Antwort gibt einen Punkt; die Punkte erhoehen
 * den Rang des Benutzers (das ist der Highscore). Ausgewertet wird immer gegen die Datenbank, nicht
 * gegen das, was die Seite mitschickt, damit man sich die Punkte nicht erschummeln kann.
 */
@Service
public class QuizService {

    // So viele Antwortmoeglichkeiten pro Frage (eine richtige plus Ablenker), sofern genug
    // Vokabeln in der Lektion sind.
    private static final int OPTIONEN_PRO_FRAGE = 4;

    private final VokabelRepository vokabelRepository;
    private final QuizRepository quizRepository;
    private final BenutzerRepository benutzerRepository;

    public QuizService(VokabelRepository vokabelRepository, QuizRepository quizRepository,
                       BenutzerRepository benutzerRepository) {
        this.vokabelRepository = vokabelRepository;
        this.quizRepository = quizRepository;
        this.benutzerRepository = benutzerRepository;
    }

    /**
     * Baut die Fragen fuer eine Lektion: pro Vokabel eine Frage, als Optionen die richtige deutsche
     * Bedeutung plus bis zu drei Ablenker aus derselben Lektion, gemischt. Reihenfolge der Fragen
     * und der Optionen ist zufaellig, damit es sich nicht einpraegt.
     */
    public List<QuizFrage> fragen(Lektion lektion) {
        List<Vokabel> vokabeln = new ArrayList<>(vokabelRepository.findByLektion(lektion));
        List<String> alleBedeutungen = new ArrayList<>();
        for (Vokabel vokabel : vokabeln) {
            alleBedeutungen.add(vokabel.getDeutsch());
        }

        Collections.shuffle(vokabeln);
        List<QuizFrage> fragen = new ArrayList<>();
        for (Vokabel vokabel : vokabeln) {
            List<String> ablenker = new ArrayList<>(alleBedeutungen);
            ablenker.remove(vokabel.getDeutsch());
            Collections.shuffle(ablenker);

            List<String> optionen = new ArrayList<>();
            optionen.add(vokabel.getDeutsch());
            for (String wort : ablenker) {
                if (optionen.size() >= OPTIONEN_PRO_FRAGE) {
                    break;
                }
                optionen.add(wort);
            }
            Collections.shuffle(optionen);

            fragen.add(new QuizFrage(vokabel.getVokabelID(), vokabel.getUebersetzung(),
                    vokabel.getTranskription(), optionen));
        }
        return fragen;
    }

    /**
     * Wertet die abgegebenen Antworten aus und speichert das Ergebnis. {@code antworten} bildet die
     * Vokabel-Id auf die gewaehlte deutsche Bedeutung ab. Fuer jede Vokabel wird gegen die Datenbank
     * geprueft; jede richtige Antwort ist ein Punkt. Die Punkte kommen auf den Rang des Benutzers.
     *
     * @return das gespeicherte Quiz-Ergebnis.
     */
    @Transactional
    public Quiz auswerten(Benutzer benutzer, Lektion lektion, Map<Integer, String> antworten) {
        int punkte = 0;
        for (Vokabel vokabel : vokabelRepository.findByLektion(lektion)) {
            String gewaehlt = antworten.get(vokabel.getVokabelID());
            if (gewaehlt != null && gewaehlt.trim().equalsIgnoreCase(vokabel.getDeutsch())) {
                punkte++;
            }
        }

        Quiz quiz = quizRepository.save(new Quiz(benutzer, lektion, punkte, antworten.size()));
        benutzer.setRang(benutzer.getRang() + punkte);
        benutzerRepository.save(benutzer);
        return quiz;
    }

    // Die Highscore-Liste: alle Profile nach Rang absteigend.
    public List<Benutzer> highscore() {
        return benutzerRepository.findAllByOrderByRangDesc();
    }

    // Die bisherigen Quiz-Runden eines Benutzers, die neueste zuerst.
    public List<Quiz> verlauf(Benutzer benutzer) {
        return quizRepository.findByBenutzerOrderByDatumDesc(benutzer);
    }
}
