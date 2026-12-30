package de.dhbw.reisedashboard.controller;

import de.dhbw.reisedashboard.model.Benutzer;
import de.dhbw.reisedashboard.service.EingabeFehler;
import de.dhbw.reisedashboard.service.NotizenService;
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

import static de.dhbw.reisedashboard.config.LoginInterceptor.AKTIVES_PROFIL;

/** Die Notizen-Seite, jedes Profil sieht und aendert nur seine eigenen Notizen. */
@Controller
public class NotizenController {

    private final NotizenService notizenService;

    public NotizenController(NotizenService notizenService) {
        this.notizenService = notizenService;
    }

    @GetMapping("/notizen")
    public String liste(@RequestAttribute(AKTIVES_PROFIL) Benutzer benutzer, Model model) {
        model.addAttribute("notizen", notizenService.notizenVon(benutzer));
        return "notizen";
    }

    @PostMapping("/notizen")
    public String anlegen(@RequestParam String inhalt, @RequestAttribute(AKTIVES_PROFIL) Benutzer benutzer,
                          RedirectAttributes weiterleitung) {
        try {
            notizenService.hinzufuegen(benutzer, inhalt);
        } catch (EingabeFehler e) {
            weiterleitung.addFlashAttribute("fehler", e.getMessage());
        }
        return "redirect:/notizen";
    }

    @PostMapping("/notizen/{notizId}/loeschen")
    public String loeschen(@PathVariable Integer notizId, @RequestAttribute(AKTIVES_PROFIL) Benutzer benutzer) {
        // fremde oder unbekannte Notiz: 404 statt 500
        try {
            notizenService.loeschen(notizId, benutzer);
        } catch (IllegalArgumentException e) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        }
        return "redirect:/notizen";
    }
}
