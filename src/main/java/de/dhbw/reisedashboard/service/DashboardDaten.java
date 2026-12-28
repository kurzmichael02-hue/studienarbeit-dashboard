package de.dhbw.reisedashboard.service;

import java.math.BigDecimal;
import java.util.List;

/**
 * Die Zahlen fuer die Startseite (Dashboard), schon fertig ausgerechnet. Der Controller legt dieses
 * Objekt ins Model, die Oberflaeche liest nur noch die Werte aus. So bleibt die Rechenlogik im
 * Service und testbar, und die Startseite muss nichts selbst zusammensuchen.
 *
 * @param geplanteReisen   Anzahl der noch nicht beendeten Reisen des Profils.
 * @param gesamtbudget     Summe der Budgets dieser anstehenden Reisen.
 * @param geuebteVokabeln  Wie viele Vokabeln das Profil schon mindestens einmal geuebt hat.
 * @param packlisteProzent Anteil der abgehakten Packlisten-Eintraege ueber alle Reisen, in Prozent
 *                         (abgerundet, 100 heisst alles erledigt).
 * @param faelligeHeute    Wie viele Vokabeln heute zur Wiederholung anstehen (Leitner).
 * @param anstehendeReisen Die anstehenden Reisen (flach, als Kacheln), die naechste zuerst.
 * @param sprachFortschritt Je Sprache der Anteil der schon geuebten Vokabeln.
 */
public record DashboardDaten(
        int geplanteReisen,
        BigDecimal gesamtbudget,
        int geuebteVokabeln,
        int packlisteProzent,
        int faelligeHeute,
        List<ReiseKachel> anstehendeReisen,
        List<SprachFortschritt> sprachFortschritt) {

    /**
     * Der Lernfortschritt einer einzelnen Sprache: wie viele ihrer Vokabeln schon geuebt wurden
     * und wie viele es insgesamt gibt, plus der daraus abgerundete Prozentwert fuer den Balken.
     */
    public record SprachFortschritt(String sprache, int prozent, int geuebt, int gesamt) {
    }
}
