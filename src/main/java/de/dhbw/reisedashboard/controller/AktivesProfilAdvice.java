package de.dhbw.reisedashboard.controller;

import de.dhbw.reisedashboard.config.LoginInterceptor;
import de.dhbw.reisedashboard.model.Benutzer;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.RequestAttribute;

/**
 * Legt das Profil der Sitzung als "aktivesProfil" ins Model jeder Seite, damit die Oberflaeche
 * ueberall zeigen kann, wer angemeldet ist, ohne dass jeder Controller daran denken muss.
 * Geladen hat es schon der LoginInterceptor, hier wird es nur weitergereicht. Auf den Seiten ohne
 * Anmeldung (Profilauswahl) ist der Wert null.
 */
@ControllerAdvice
public class AktivesProfilAdvice {

    @ModelAttribute(LoginInterceptor.AKTIVES_PROFIL)
    public Benutzer aktivesProfil(
            @RequestAttribute(name = LoginInterceptor.AKTIVES_PROFIL, required = false) Benutzer benutzer) {
        return benutzer;
    }
}
