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
import java.util.Optional;

/** Baut Quiz-Fragen und wertet sie gegen die Datenbank aus, nicht gegen das, was die Seite schickt. */
@Service
public class QuizService {

    // eine richtige plus Ablenker, sofern die Lektion genug Vokabeln hat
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

    public List<QuizFrage> fragen(Lektion lektion) {
        List<Vokabel> vokabeln = new ArrayList<>(vokabelRepository.findByLektion(lektion));
        List<String> alleBedeutungen = new ArrayList<>();
        for (Vokabel vokabel : vokabeln) {
            alleBedeutungen.add(vokabel.getDeutsch());
        }

        Collections.shuffle(vokabeln);
        List<QuizFrage> fragen = new ArrayList<>();
        for (Vokabel vokabel : vokabeln) {
            // richtige und doppelte Bedeutungen raus, sonst steht dieselbe Antwort zweimal da
            List<String> ablenker = new ArrayList<>();
            for (String bedeutung : alleBedeutungen) {
                if (!bedeutung.equalsIgnoreCase(vokabel.getDeutsch()) && !ablenker.contains(bedeutung)) {
                    ablenker.add(bedeutung);
                }
            }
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

    // zaehlt die Vokabeln der Lektion, nicht die Antworten, sonst gaebe eine einzige richtige "1 von 1"
    @Transactional
    public QuizAuswertung auswerten(Benutzer benutzer, Lektion lektion, Map<Integer, String> antworten) {
        List<Vokabel> vokabeln = vokabelRepository.findByLektion(lektion);
        List<QuizAuswertung.Antwort> auswertung = new ArrayList<>();
        int punkte = 0;
        for (Vokabel vokabel : vokabeln) {
            String gewaehlt = antworten.get(vokabel.getVokabelID());
            boolean richtig = gewaehlt != null && gewaehlt.trim().equalsIgnoreCase(vokabel.getDeutsch());
            if (richtig) {
                punkte++;
            }
            auswertung.add(new QuizAuswertung.Antwort(vokabel.getUebersetzung(),
                    gewaehlt == null ? "" : gewaehlt, vokabel.getDeutsch(), richtig));
        }

        Quiz quiz = quizRepository.save(new Quiz(benutzer, lektion, punkte, vokabeln.size()));
        benutzer.setRang(benutzer.getRang() + punkte);
        benutzerRepository.save(benutzer);
        return new QuizAuswertung(quiz, auswertung);
    }

    public Optional<Quiz> ergebnisFuerBenutzer(Integer quizID, Benutzer benutzer) {
        return quizRepository.findByQuizIDAndBenutzer(quizID, benutzer);
    }

    public List<Benutzer> highscore() {
        return benutzerRepository.findAllByOrderByRangDescNachnameAscVornameAscBenutzerIDAsc();
    }
}
