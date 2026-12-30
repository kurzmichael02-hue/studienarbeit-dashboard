package de.dhbw.reisedashboard.controller;

import de.dhbw.reisedashboard.config.LoginInterceptor;
import de.dhbw.reisedashboard.model.Benutzer;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.RequestAttribute;

/** Legt das Profil der Sitzung ins Model jeder Seite (null auf der Profilauswahl). */
@ControllerAdvice
public class AktivesProfilAdvice {

    @ModelAttribute(LoginInterceptor.AKTIVES_PROFIL)
    public Benutzer aktivesProfil(
            @RequestAttribute(name = LoginInterceptor.AKTIVES_PROFIL, required = false) Benutzer benutzer) {
        return benutzer;
    }
}
