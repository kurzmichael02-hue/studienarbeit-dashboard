package de.dhbw.reisedashboard.controller;

import de.dhbw.reisedashboard.model.Benutzer;
import de.dhbw.reisedashboard.model.Lektion;
import de.dhbw.reisedashboard.model.Quiz;
import de.dhbw.reisedashboard.model.Sprache;
import de.dhbw.reisedashboard.model.Vokabel;
import de.dhbw.reisedashboard.repository.LektionRepository;
import de.dhbw.reisedashboard.repository.SpracheRepository;
import de.dhbw.reisedashboard.repository.VokabelRepository;
import de.dhbw.reisedashboard.service.QuizAuswertung;
import de.dhbw.reisedashboard.service.QuizService;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.LinkedHashMap;
import java.util.Map;

import static de.dhbw.reisedashboard.config.LoginInterceptor.AKTIVES_PROFIL;

/** Quiz und Highscore, die Punkte vergibt der QuizService. */
@Controller
public class QuizController {

    // dahinter haengt die Vokabel-Id: antwort_17
    private static final String ANTWORT_FELD = "antwort_";

    private final QuizService quizService;
    private final SpracheRepository spracheRepository;
    private final LektionRepository lektionRepository;
    private final VokabelRepository vokabelRepository;

    public QuizController(QuizService quizService,
                          SpracheRepository spracheRepository, LektionRepository lektionRepository,
                          VokabelRepository vokabelRepository) {
        this.quizService = quizService;
        this.spracheRepository = spracheRepository;
        this.lektionRepository = lektionRepository;
        this.vokabelRepository = vokabelRepository;
    }

    @GetMapping("/quiz")
    public String sprachen(Model model) {
        model.addAttribute("sprachen", spracheRepository.findAll());
        return "quiz-sprachen";
    }

    @GetMapping("/quiz/sprache/{spracheId}")
    public String lektionen(@PathVariable Integer spracheId, Model model) {
        Sprache sprache = spracheRepository.findById(spracheId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        model.addAttribute("sprache", sprache);
        model.addAttribute("lektionen", lektionRepository.findBySprache(sprache));
        return "quiz-lektionen";
    }

    @GetMapping("/quiz/lektion/{lektionId}")
    public String quiz(@PathVariable Integer lektionId, Model model) {
        Lektion lektion = lektion(lektionId);
        model.addAttribute("lektion", lektion);
        model.addAttribute("fragen", quizService.fragen(lektion));
        return "quiz";
    }

    // ein Feld je Frage: bei zwei Listen verrutschen die Antworten, wenn eine Frage offen bleibt
    @PostMapping("/quiz/lektion/{lektionId}")
    public String auswerten(@PathVariable Integer lektionId, @RequestParam Map<String, String> felder,
                            @RequestAttribute(AKTIVES_PROFIL) Benutzer benutzer, RedirectAttributes weiterleitung) {
        Lektion lektion = lektion(lektionId);
        Map<Integer, String> antworten = new LinkedHashMap<>();
        for (Vokabel vokabel : vokabelRepository.findByLektion(lektion)) {
            String antwort = felder.get(ANTWORT_FELD + vokabel.getVokabelID());
            if (antwort != null) {
                antworten.put(vokabel.getVokabelID(), antwort);
            }
        }
        QuizAuswertung ergebnis = quizService.auswerten(benutzer, lektion, antworten);
        weiterleitung.addFlashAttribute("auswertung", ergebnis.antworten());
        return "redirect:/quiz/ergebnis/" + ergebnis.quiz().getQuizID();
    }

    // nur die eigene Runde, sonst 404
    @GetMapping("/quiz/ergebnis/{quizId}")
    public String ergebnis(@PathVariable Integer quizId, @RequestAttribute(AKTIVES_PROFIL) Benutzer benutzer, Model model) {
        Quiz quiz = quizService.ergebnisFuerBenutzer(quizId, benutzer)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        model.addAttribute("quiz", quiz);
        return "quiz-ergebnis";
    }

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
