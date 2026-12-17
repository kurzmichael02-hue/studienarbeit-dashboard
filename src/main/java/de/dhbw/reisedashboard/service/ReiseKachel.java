package de.dhbw.reisedashboard.service;

import de.dhbw.reisedashboard.model.Reise;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Eine Reise fuers Dashboard, flach und fertig zum Anzeigen. Enthaelt nur die Felder, die die
 * Startseite braucht, inklusive des Sprachnamens. Dadurch greift die Oberflaeche nicht mehr auf
 * die (lazy geladenen) Beziehungen der Reise-Entity zu, was beim Rendern sonst fehlschlagen wuerde,
 * weil die Datenbank-Sitzung dann schon geschlossen ist (open-in-view ist aus).
 */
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
