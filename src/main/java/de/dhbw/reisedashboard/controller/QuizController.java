package de.dhbw.reisedashboard.controller;

import de.dhbw.reisedashboard.model.Benutzer;
import de.dhbw.reisedashboard.model.Lektion;
import de.dhbw.reisedashboard.model.Quiz;
import de.dhbw.reisedashboard.model.Sprache;
import de.dhbw.reisedashboard.repository.LektionRepository;
import de.dhbw.reisedashboard.repository.QuizRepository;
import de.dhbw.reisedashboard.repository.SpracheRepository;
import de.dhbw.reisedashboard.service.BenutzerService;
import de.dhbw.reisedashboard.service.QuizService;
import jakarta.servlet.http.HttpSession;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.server.ResponseStatusException;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Steuert das Quiz und die Highscore-Seite. Sprache und Lektion waehlen, das Quiz spielen, die
 * Antworten abschicken und das Ergebnis sehen. Die Punkte vergibt der {@link QuizService}, hier wird
 * nur zwischen Browser und Service vermittelt und der angemeldete Benutzer aus der Session geholt.
 */
@Controller
public class QuizController {

    private final QuizService quizService;
    private final BenutzerService benutzerService;
    private final SpracheRepository spracheRepository;
    private final LektionRepository lektionRepository;
    private final QuizRepository quizRepository;

    public QuizController(QuizService quizService, BenutzerService benutzerService,
                          SpracheRepository spracheRepository, LektionRepository lektionRepository,
                          QuizRepository quizRepository) {
        this.quizService = quizService;
        this.benutzerService = benutzerService;
        this.spracheRepository = spracheRepository;
        this.lektionRepository = lektionRepository;
        this.quizRepository = quizRepository;
    }

    private Benutzer angemeldeter(HttpSession session) {
        return benutzerService.ausSession(session)
                .orElseThrow(() -> new IllegalStateException("Kein angemeldeter Benutzer in der Session."));
    }

    // Sprachauswahl fuers Quiz.
    @GetMapping("/quiz")
    public String sprachen(Model model) {
        model.addAttribute("sprachen", spracheRepository.findAll());
        return "quiz-sprachen";
    }

    // Lektionen einer Sprache.
    @GetMapping("/quiz/sprache/{spracheId}")
    public String lektionen(@PathVariable Integer spracheId, Model model) {
        Sprache sprache = spracheRepository.findById(spracheId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        model.addAttribute("sprache", sprache);
        model.addAttribute("lektionen", lektionRepository.findBySprache(sprache));
        return "quiz-lektionen";
    }

    // Das Quiz einer Lektion: die Fragen mit gemischten Antwortmoeglichkeiten.
    @GetMapping("/quiz/lektion/{lektionId}")
    public String quiz(@PathVariable Integer lektionId, Model model) {
        Lektion lektion = lektion(lektionId);
        model.addAttribute("lektion", lektion);
        model.addAttribute("fragen", quizService.fragen(lektion));
        return "quiz";
    }

    // Antworten auswerten und zum Ergebnis weiterleiten. Das Formular schickt zwei gleich lange
    // Listen: zu jeder vokabelId die gewaehlte Antwort an derselben Position.
    @PostMapping("/quiz/lektion/{lektionId}")
    public String auswerten(@PathVariable Integer lektionId,
                            @RequestParam(name = "vokabelId", required = false) List<Integer> vokabelIds,
                            @RequestParam(name = "antwort", required = false) List<String> antwortenListe,
                            HttpSession session) {
        Lektion lektion = lektion(lektionId);
        Map<Integer, String> antworten = new LinkedHashMap<>();
        if (vokabelIds != null) {
            for (int i = 0; i < vokabelIds.size(); i++) {
                String antwort = antwortenListe != null && i < antwortenListe.size() ? antwortenListe.get(i) : "";
                antworten.put(vokabelIds.get(i), antwort);
            }
        }
        Quiz quiz = quizService.auswerten(angemeldeter(session), lektion, antworten);
        return "redirect:/quiz/ergebnis/" + quiz.getQuizID();
    }

    // Das Ergebnis einer Quiz-Runde, aber nur die eigene (sonst 404 ueber die URL).
    @GetMapping("/quiz/ergebnis/{quizId}")
    public String ergebnis(@PathVariable Integer quizId, HttpSession session, Model model) {
        Quiz quiz = quizRepository.findById(quizId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        if (!quiz.getBenutzer().getBenutzerID().equals(angemeldeter(session).getBenutzerID())) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        }
        model.addAttribute("quiz", quiz);
        return "quiz-ergebnis";
    }

    // Die Highscore-Liste ueber alle Profile.
    @GetMapping("/highscore")
    public String highscore(Model model) {
        model.addAttribute("rangliste", quizService.highscore());
        return "highscore";
    }

    private Lektion lektion(Integer lektionId) {
        return lektionRepository.findById(lektionId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
    }
}
