package de.dhbw.reisedashboard.service;

import de.dhbw.reisedashboard.model.Benutzer;
import de.dhbw.reisedashboard.model.Lektion;
import de.dhbw.reisedashboard.model.Lernfortschritt;
import de.dhbw.reisedashboard.model.Vokabel;
import de.dhbw.reisedashboard.repository.LernfortschrittRepository;
import de.dhbw.reisedashboard.repository.VokabelRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Das Herzstueck des Sprachlernteils: welche Vokabeln sind heute faellig, und was passiert,
 * wenn der Nutzer eine Karte richtig oder falsch beantwortet. Die reine Leitner-Regel steht in
 * {@link Wiederholung}; dieser Service verbindet sie mit dem gespeicherten Lernfortschritt.
 *
 * In welchem der fuenf Faecher eine Vokabel fuer einen Benutzer liegt, steht im Feld "status"
 * des Lernfortschritts (als Zahl 1 bis 5). Eine Vokabel ohne Eintrag wurde noch nie geuebt und
 * startet in Fach 1.
 */
@Service
public class VokabelService {

    private final VokabelRepository vokabelRepository;
    private final LernfortschrittRepository lernfortschrittRepository;
    private final Clock uhr;

    public VokabelService(VokabelRepository vokabelRepository,
                          LernfortschrittRepository lernfortschrittRepository, Clock uhr) {
        this.vokabelRepository = vokabelRepository;
        this.lernfortschrittRepository = lernfortschrittRepository;
        this.uhr = uhr;
    }

    // Alle Vokabeln einer Lektion.
    public List<Vokabel> vokabelnVon(Lektion lektion) {
        return vokabelRepository.findByLektion(lektion);
    }

    /**
     * Die heute faelligen Vokabeln einer Lektion fuer einen Benutzer: alle, die er noch nie geuebt
     * hat, plus die, deren Wiederholungsabstand abgelaufen ist.
     */
    public List<Vokabel> faelligeVokabeln(Benutzer benutzer, Lektion lektion) {
        LocalDate heute = LocalDate.now(uhr);
        List<Vokabel> faellig = new ArrayList<>();
        for (Vokabel vokabel : vokabelRepository.findByLektion(lektion)) {
            Lernfortschritt fortschritt = lernfortschrittRepository
                    .findByBenutzerAndVokabel(benutzer, vokabel).orElse(null);
            if (istFaellig(fortschritt, heute)) {
                faellig.add(vokabel);
            }
        }
        return faellig;
    }

    /**
     * Verarbeitet die Antwort auf eine Vokabel. Richtig = ein Fach hoeher (laengere Pause),
     * falsch = zurueck in Fach 1. Legt den Lernfortschritt beim ersten Mal an.
     *
     * Gewertet wird nur, wenn die Karte heute faellig ist. Sonst schiebt ein Doppelklick oder
     * "zurueck und noch einmal senden" eine Karte an einem Tag bis in Fach 5, obwohl sie nur
     * einmal gewusst wurde. Eine nicht faellige Karte bleibt unveraendert.
     */
    @Transactional
    public void beantworten(Benutzer benutzer, Vokabel vokabel, boolean richtig) {
        LocalDateTime jetzt = LocalDateTime.now(uhr);
        Lernfortschritt fortschritt = lernfortschrittRepository
                .findByBenutzerAndVokabel(benutzer, vokabel).orElse(null);
        if (!istFaellig(fortschritt, jetzt.toLocalDate())) {
            return;
        }
        int aktuellesFach = fortschritt == null ? Wiederholung.ERSTES_FACH : fachAus(fortschritt);
        int neuesFach = Wiederholung.naechstesFach(aktuellesFach, richtig);

        if (fortschritt == null) {
            fortschritt = new Lernfortschritt(benutzer, vokabel, String.valueOf(neuesFach), 1, jetzt);
        } else {
            fortschritt.setStatus(String.valueOf(neuesFach));
            fortschritt.setWiederholungen(fortschritt.getWiederholungen() + 1);
            fortschritt.setLetzteUebung(jetzt);
        }
        lernfortschrittRepository.save(fortschritt);
    }

    // Eine Vokabel ohne Lernfortschritt wurde noch nie geuebt und ist immer faellig. Sonst
    // entscheidet der Abstand des Fachs, in dem sie liegt, gerechnet ab dem letzten Ueben.
    private boolean istFaellig(Lernfortschritt fortschritt, LocalDate heute) {
        if (fortschritt == null) {
            return true;
        }
        LocalDate termin = Wiederholung.faelligAb(fachAus(fortschritt), fortschritt.getLetzteUebung().toLocalDate());
        return Wiederholung.istFaellig(termin, heute);
    }

    // Liest das Fach aus dem status-Feld. Faellt auf Fach 1 zurueck, falls dort mal etwas
    // Unerwartetes steht, damit die Abfrage nie wegen eines kaputten Werts abbricht.
    private int fachAus(Lernfortschritt fortschritt) {
        try {
            int fach = Integer.parseInt(fortschritt.getStatus().trim());
            if (fach < Wiederholung.ERSTES_FACH || fach > Wiederholung.LETZTES_FACH) {
                return Wiederholung.ERSTES_FACH;
            }
            return fach;
        } catch (NumberFormatException e) {
            return Wiederholung.ERSTES_FACH;
        }
    }
}
