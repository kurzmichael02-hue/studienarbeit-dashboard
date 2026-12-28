package de.dhbw.reisedashboard.controller;

import de.dhbw.reisedashboard.model.Benutzer;
import de.dhbw.reisedashboard.service.DashboardService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestAttribute;

import static de.dhbw.reisedashboard.config.LoginInterceptor.AKTIVES_PROFIL;

/**
 * Die Startseite (Dashboard). Bekommt den angemeldeten Benutzer vom LoginInterceptor und laesst den
 * DashboardService die Zahlen ausrechnen (anstehende Reisen, Budget, Vokabeln, Packliste,
 * Sprachfortschritt). Die Werte liegen danach im Model, die Oberflaeche zeigt sie nur noch an.
 */
@Controller
public class HomeController {

    private final DashboardService dashboardService;

    public HomeController(DashboardService dashboardService) {
        this.dashboardService = dashboardService;
    }

    @GetMapping("/")
    public String index(@RequestAttribute(AKTIVES_PROFIL) Benutzer benutzer, Model model) {
        model.addAttribute("benutzer", benutzer);
        model.addAttribute("daten", dashboardService.fuer(benutzer));
        return "index";
    }
}
