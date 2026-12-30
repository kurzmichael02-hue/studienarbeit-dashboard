package de.dhbw.reisedashboard.service;

import java.math.BigDecimal;
import java.util.List;

/** Die fertig ausgerechneten Zahlen fuer die Startseite. */
public record DashboardDaten(
        int geplanteReisen,
        BigDecimal gesamtbudget,
        int geuebteVokabeln,
        int packlisteProzent,
        int faelligeHeute,
        List<ReiseKachel> anstehendeReisen,
        List<SprachFortschritt> sprachFortschritt) {

    public record SprachFortschritt(String sprache, int prozent, int geuebt, int gesamt) {
    }
}
