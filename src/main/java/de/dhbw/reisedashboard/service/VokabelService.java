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

/** Verbindet die Leitner-Regel mit dem Lernfortschritt, das Fach steht dort im Feld "status". */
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

    // gewertet wird nur eine faellige Karte, sonst schiebt ein Doppelklick sie an einem Tag bis in Fach 5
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

    // ohne Lernfortschritt nie geuebt, also immer faellig
    private boolean istFaellig(Lernfortschritt fortschritt, LocalDate heute) {
        if (fortschritt == null) {
            return true;
        }
        LocalDate termin = Wiederholung.faelligAb(fachAus(fortschritt), fortschritt.getLetzteUebung().toLocalDate());
        return Wiederholung.istFaellig(termin, heute);
    }

    // faellt auf Fach 1 zurueck, falls im status mal etwas Unerwartetes steht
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
