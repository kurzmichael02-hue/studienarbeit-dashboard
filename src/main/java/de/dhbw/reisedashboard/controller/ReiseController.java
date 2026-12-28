package de.dhbw.reisedashboard.controller;

import de.dhbw.reisedashboard.model.Ausgabe;
import de.dhbw.reisedashboard.model.Benutzer;
import de.dhbw.reisedashboard.model.Reise;
import de.dhbw.reisedashboard.model.Sprache;
import de.dhbw.reisedashboard.repository.SpracheRepository;
import de.dhbw.reisedashboard.service.EingabeFehler;
import de.dhbw.reisedashboard.service.ReiseService;
import org.springframework.format.annotation.DateTimeFormat;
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

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;

import static de.dhbw.reisedashboard.config.LoginInterceptor.AKTIVES_PROFIL;

/**
 * Steuert die Reise-Seiten: Liste, neue Reise, Detailansicht mit Tagesplan, Budget und Packliste,
 * dazu das Bearbeiten und Loeschen der Reise und ihrer Eintraege.
 * Der Controller bekommt den angemeldeten Benutzer vom LoginInterceptor und laesst den ReiseService
 * die eigentliche Arbeit machen; hier wird nur zwischen Browser und Service vermittelt.
 */
@Controller
public class ReiseController {

    private final ReiseService reiseService;
    private final SpracheRepository spracheRepository;

    public ReiseController(ReiseService reiseService, SpracheRepository spracheRepository) {
        this.reiseService = reiseService;
        this.spracheRepository = spracheRepository;
    }

    // Laedt eine Reise nur dann, wenn sie dem angemeldeten Benutzer gehoert. Sonst 404, damit kein
    // Profil ueber die URL (z.B. /reisen/5) an die Reise eines anderen Profils kommt.
    private Reise eigeneReise(Integer reiseId, Benutzer benutzer) {
        return reiseService.reiseFuerBenutzer(reiseId, benutzer)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
    }

    // Liste der eigenen Reisen.
    @GetMapping("/reisen")
    public String liste(@RequestAttribute(AKTIVES_PROFIL) Benutzer benutzer, Model model) {
        model.addAttribute("reisen", reiseService.reisenVonBenutzer(benutzer));
        return "reisen";
    }

    // Formular fuer eine neue Reise. Die Sprachauswahl kommt aus der Datenbank.
    @GetMapping("/reisen/neu")
    public String neuForm(Model model) {
        model.addAttribute("sprachen", spracheRepository.findAll());
        return "reise-neu";
    }

    @PostMapping("/reisen")
    public String anlegen(@RequestParam Integer spracheId,
                          @RequestParam String ziel,
                          @RequestParam String land,
                          @RequestParam BigDecimal budget,
                          @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startdatum,
                          @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate enddatum,
                          @RequestAttribute(AKTIVES_PROFIL) Benutzer benutzer, RedirectAttributes weiterleitung) {
        Sprache sprache = spracheRepository.findById(spracheId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        try {
            Reise reise = reiseService.reiseAnlegen(benutzer, sprache, ziel, land, budget, startdatum, enddatum);
            return "redirect:/reisen/" + reise.getReiseID();
        } catch (EingabeFehler e) {
            // Eingabe abgelehnt (leeres Ziel, Enddatum vor Startdatum, negatives Budget ...):
            // zurueck aufs Formular, das die Meldung einmal anzeigt ("fehler").
            weiterleitung.addFlashAttribute("fehler", e.getMessage());
            return "redirect:/reisen/neu";
        }
    }

    // Detailansicht mit Tagesplan, Budget und Packliste.
    @GetMapping("/reisen/{reiseId}")
    public String detail(@PathVariable Integer reiseId, @RequestAttribute(AKTIVES_PROFIL) Benutzer benutzer, Model model) {
        Reise reise = eigeneReise(reiseId, benutzer);
        model.addAttribute("reise", reise);
        model.addAttribute("tagesplan", reiseService.tagesplan(reise));
        model.addAttribute("ausgaben", reiseService.ausgaben(reise));
        model.addAttribute("budget", reiseService.budgetStand(reise));
        model.addAttribute("packliste", reiseService.packliste(reise));
        return "reise-detail";
    }

    // Formular zum Bearbeiten: dieselben Felder wie bei der neuen Reise, vorbelegt aus "reise".
    @GetMapping("/reisen/{reiseId}/bearbeiten")
    public String bearbeitenForm(@PathVariable Integer reiseId, @RequestAttribute(AKTIVES_PROFIL) Benutzer benutzer,
                                 Model model) {
        model.addAttribute("reise", eigeneReise(reiseId, benutzer));
        model.addAttribute("sprachen", spracheRepository.findAll());
        return "reise-bearbeiten";
    }

    @PostMapping("/reisen/{reiseId}/bearbeiten")
    public String bearbeiten(@PathVariable Integer reiseId,
                             @RequestParam Integer spracheId,
                             @RequestParam String ziel,
                             @RequestParam String land,
                             @RequestParam BigDecimal budget,
                             @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startdatum,
                             @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate enddatum,
                             @RequestAttribute(AKTIVES_PROFIL) Benutzer benutzer, RedirectAttributes weiterleitung) {
        Reise reise = eigeneReise(reiseId, benutzer);
        Sprache sprache = spracheRepository.findById(spracheId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        try {
            reiseService.reiseAendern(reise, sprache, ziel, land, budget, startdatum, enddatum);
            return "redirect:/reisen/" + reiseId;
        } catch (EingabeFehler e) {
            weiterleitung.addFlashAttribute("fehler", e.getMessage());
            return "redirect:/reisen/" + reiseId + "/bearbeiten";
        }
    }

    @PostMapping("/reisen/{reiseId}/loeschen")
    public String loeschen(@PathVariable Integer reiseId, @RequestAttribute(AKTIVES_PROFIL) Benutzer benutzer) {
        reiseService.reiseLoeschen(eigeneReise(reiseId, benutzer));
        return "redirect:/reisen";
    }

    @PostMapping("/reisen/{reiseId}/aktivitaet")
    public String aktivitaet(@PathVariable Integer reiseId, @RequestAttribute(AKTIVES_PROFIL) Benutzer benutzer,
                             @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate datum,
                             @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.TIME) LocalTime uhrzeit,
                             @RequestParam String titel, RedirectAttributes weiterleitung) {
        try {
            reiseService.aktivitaetHinzufuegen(eigeneReise(reiseId, benutzer), datum, uhrzeit, titel);
        } catch (EingabeFehler e) {
            weiterleitung.addFlashAttribute("fehler", e.getMessage());
        }
        return "redirect:/reisen/" + reiseId;
    }

    @PostMapping("/reisen/{reiseId}/aktivitaet/{aktivitaetId}/loeschen")
    public String aktivitaetLoeschen(@PathVariable Integer reiseId, @PathVariable Integer aktivitaetId,
                                     @RequestAttribute(AKTIVES_PROFIL) Benutzer benutzer) {
        Reise reise = eigeneReise(reiseId, benutzer);
        // Unbekannte Aktivitaet oder eine aus einer anderen Reise: 404 wie beim Packeintrag.
        try {
            reiseService.aktivitaetLoeschen(reise, aktivitaetId);
        } catch (IllegalArgumentException e) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        }
        return "redirect:/reisen/" + reiseId;
    }

    @PostMapping("/reisen/{reiseId}/ausgabe")
    public String ausgabe(@PathVariable Integer reiseId, @RequestAttribute(AKTIVES_PROFIL) Benutzer benutzer,
                          @RequestParam String kategorie,
                          @RequestParam BigDecimal betrag, RedirectAttributes weiterleitung) {
        try {
            reiseService.ausgabeHinzufuegen(eigeneReise(reiseId, benutzer), kategorie, betrag);
        } catch (EingabeFehler e) {
            weiterleitung.addFlashAttribute("fehler", e.getMessage());
        }
        return "redirect:/reisen/" + reiseId;
    }

    @PostMapping("/reisen/{reiseId}/ausgabe/{ausgabeId}/bearbeiten")
    public String ausgabeBearbeiten(@PathVariable Integer reiseId, @PathVariable Integer ausgabeId,
                                    @RequestAttribute(AKTIVES_PROFIL) Benutzer benutzer,
                                    @RequestParam String kategorie,
                                    @RequestParam BigDecimal betrag, RedirectAttributes weiterleitung) {
        // Die Ausgabe wird vorab geholt: gibt es sie in dieser Reise nicht, endet die Anfrage
        // mit 404, bevor die Eingabe ueberhaupt geprueft wird.
        Ausgabe ausgabe = reiseService.ausgabeFuerReise(ausgabeId, eigeneReise(reiseId, benutzer))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        try {
            reiseService.ausgabeAendern(ausgabe, kategorie, betrag);
        } catch (EingabeFehler e) {
            weiterleitung.addFlashAttribute("fehler", e.getMessage());
        }
        return "redirect:/reisen/" + reiseId;
    }

    @PostMapping("/reisen/{reiseId}/ausgabe/{ausgabeId}/loeschen")
    public String ausgabeLoeschen(@PathVariable Integer reiseId, @PathVariable Integer ausgabeId,
                                  @RequestAttribute(AKTIVES_PROFIL) Benutzer benutzer) {
        Reise reise = eigeneReise(reiseId, benutzer);
        try {
            reiseService.ausgabeLoeschen(reise, ausgabeId);
        } catch (IllegalArgumentException e) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        }
        return "redirect:/reisen/" + reiseId;
    }

    @PostMapping("/reisen/{reiseId}/packliste")
    public String packeintrag(@PathVariable Integer reiseId, @RequestAttribute(AKTIVES_PROFIL) Benutzer benutzer,
                              @RequestParam String bezeichnung, RedirectAttributes weiterleitung) {
        try {
            reiseService.packeintragHinzufuegen(eigeneReise(reiseId, benutzer), bezeichnung);
        } catch (EingabeFehler e) {
            weiterleitung.addFlashAttribute("fehler", e.getMessage());
        }
        return "redirect:/reisen/" + reiseId;
    }

    // Der Pfad heisst noch "umschalten", gesetzt wird aber der mitgeschickte Zustand: das Formular
    // schickt erledigt=true oder false, ein zweites Absenden aendert dann nichts mehr. Fehlt der
    // Parameter, antwortet Spring mit 400.
    @PostMapping("/reisen/{reiseId}/packliste/{packeintragId}/umschalten")
    public String packeintragSetzen(@PathVariable Integer reiseId, @PathVariable Integer packeintragId,
                                    @RequestParam boolean erledigt,
                                    @RequestAttribute(AKTIVES_PROFIL) Benutzer benutzer) {
        Reise reise = eigeneReise(reiseId, benutzer);
        // Unbekannter Eintrag oder einer aus einer anderen Reise: wie bei den Notizen 404,
        // sonst kaeme hier ein 500er raus.
        try {
            reiseService.packeintragSetzen(reise, packeintragId, erledigt);
        } catch (IllegalArgumentException e) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        }
        return "redirect:/reisen/" + reiseId;
    }

    @PostMapping("/reisen/{reiseId}/packliste/{packeintragId}/loeschen")
    public String packeintragLoeschen(@PathVariable Integer reiseId, @PathVariable Integer packeintragId,
                                      @RequestAttribute(AKTIVES_PROFIL) Benutzer benutzer) {
        Reise reise = eigeneReise(reiseId, benutzer);
        try {
            reiseService.packeintragLoeschen(reise, packeintragId);
        } catch (IllegalArgumentException e) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        }
        return "redirect:/reisen/" + reiseId;
    }
}
