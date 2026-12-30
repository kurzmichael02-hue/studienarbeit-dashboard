package de.dhbw.reisedashboard.controller;

import de.dhbw.reisedashboard.config.LoginInterceptor;
import de.dhbw.reisedashboard.model.Benutzer;
import de.dhbw.reisedashboard.service.BenutzerService;
import de.dhbw.reisedashboard.service.EingabeFehler;
import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
public class LoginController {

    private final BenutzerService benutzerService;

    public LoginController(BenutzerService benutzerService) {
        this.benutzerService = benutzerService;
    }

    @GetMapping("/login")
    public String login(Model model) {
        model.addAttribute("benutzer", benutzerService.alle());
        return "login";
    }

    // nur wenn es das Profil gibt, sonst kaeme ein Geist-Profil in die Session
    @PostMapping("/login")
    public String anmelden(@RequestParam Integer benutzerId, HttpSession session) {
        if (benutzerService.finden(benutzerId).isEmpty()) {
            return "redirect:/login";
        }
        session.setAttribute(LoginInterceptor.SESSION_BENUTZER, benutzerId);
        return "redirect:/";
    }

    @PostMapping("/benutzer/neu")
    public String neuesProfil(@RequestParam String vorname, @RequestParam String nachname, HttpSession session,
                              RedirectAttributes weiterleitung) {
        try {
            Benutzer benutzer = benutzerService.anlegen(vorname, nachname);
            session.setAttribute(LoginInterceptor.SESSION_BENUTZER, benutzer.getBenutzerID());
            return "redirect:/";
        } catch (EingabeFehler e) {
            weiterleitung.addFlashAttribute("fehler", e.getMessage());
            return "redirect:/login";
        }
    }

    @PostMapping("/logout")
    public String abmelden(HttpSession session) {
        session.invalidate();
        return "redirect:/login";
    }
}
