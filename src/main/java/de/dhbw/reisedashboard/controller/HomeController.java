package de.dhbw.reisedashboard.controller;

import de.dhbw.reisedashboard.model.Benutzer;
import de.dhbw.reisedashboard.service.BenutzerService;
import de.dhbw.reisedashboard.service.DashboardService;
import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

/**
 * Die Startseite (Dashboard). Holt den angemeldeten Benutzer aus der Session und laesst den
 * DashboardService die Zahlen ausrechnen (anstehende Reisen, Budget, Vokabeln, Packliste,
 * Sprachfortschritt). Die Werte liegen danach im Model, die Oberflaeche zeigt sie nur noch an.
 */
@Controller
public class HomeController {

    private final DashboardService dashboardService;
    private final BenutzerService benutzerService;

    public HomeController(DashboardService dashboardService, BenutzerService benutzerService) {
        this.dashboardService = dashboardService;
        this.benutzerService = benutzerService;
    }

    @GetMapping("/")
    public String index(HttpSession session, Model model) {
        Benutzer benutzer = benutzerService.ausSession(session)
                .orElseThrow(() -> new IllegalStateException("Kein angemeldeter Benutzer in der Session."));
        model.addAttribute("benutzer", benutzer);
        model.addAttribute("daten", dashboardService.fuer(benutzer));
        return "index";
    }
}
