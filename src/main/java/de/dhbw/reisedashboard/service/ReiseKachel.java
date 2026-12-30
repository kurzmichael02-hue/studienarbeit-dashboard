package de.dhbw.reisedashboard.service;

import de.dhbw.reisedashboard.model.Reise;

import java.math.BigDecimal;
import java.time.LocalDate;

/** Reise flach fuers Dashboard, damit die Seite keine lazy Beziehung anfasst (open-in-view ist aus). */
public record ReiseKachel(
        Integer reiseID,
        String ziel,
        String land,
        String sprache,
        BigDecimal budget,
        LocalDate startdatum,
        LocalDate enddatum) {

    static ReiseKachel aus(Reise reise) {
        return new ReiseKachel(
                reise.getReiseID(),
                reise.getZiel(),
                reise.getLand(),
                reise.getSprache().getName(),
                reise.getBudget(),
                reise.getStartdatum(),
                reise.getEnddatum());
    }
}
