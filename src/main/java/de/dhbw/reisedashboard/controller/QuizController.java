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

/**
 * Steuert das Quiz und die Highscore-Seite. Sprache und Lektion waehlen, das Quiz spielen, die
 * Antworten abschicken und das Ergebnis sehen. Die Punkte vergibt der {@link QuizService}, hier wird
 * nur zwischen Browser und Service vermittelt; der angemeldete Benutzer kommt vom LoginInterceptor.
 */
@Controller
public class QuizController {

    // Name des Formularfelds einer Antwort, dahinter haengt die Vokabel-Id: antwort_17.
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

    // Antworten auswerten und zum Ergebnis weiterleiten. Jede Frage schickt ihre Antwort in einem
    // eigenen Feld "antwort_<vokabelID>". Zwei parallele Listen (Ids und Antworten) gehen nicht:
    // der Browser laesst eine nicht beantwortete Frage einfach weg, dann verrutschen alle
    // folgenden Antworten um eine Stelle. Welche Fragen es gibt, bestimmt die Lektion in der
    // Datenbank und nicht das Formular.
    // Was je Frage gewaehlt wurde und richtig gewesen waere, geht als "auswertung" einmalig mit
    // der Weiterleitung mit (liegt bis dahin in der Sitzung, nicht in der URL und nicht in der
    // Datenbank).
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

    // Das Ergebnis einer Quiz-Runde, aber nur die eigene (sonst 404 ueber die URL).
    @GetMapping("/quiz/ergebnis/{quizId}")
    public String ergebnis(@PathVariable Integer quizId, @RequestAttribute(AKTIVES_PROFIL) Benutzer benutzer, Model model) {
        Quiz quiz = quizService.ergebnisFuerBenutzer(quizId, benutzer)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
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
