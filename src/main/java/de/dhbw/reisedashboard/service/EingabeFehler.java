package de.dhbw.reisedashboard.service;

/**
 * Eine Eingabe, die der Service ablehnt (leeres Pflichtfeld, Enddatum vor Startdatum, negativer
 * Betrag ...). Die Meldung ist fuer den Nutzer geschrieben, der Controller zeigt sie unveraendert an.
 * Ein eigener Typ, weil IllegalArgumentException auch von innen kommt ("Packeintrag 7 gibt es in
 * dieser Reise nicht", Fehler aus der Bibliothek): faengt der Controller nur diesen Typ, landet
 * kein solcher Text auf der Seite.
 */
public class EingabeFehler extends RuntimeException {

    public EingabeFehler(String meldung) {
        super(meldung);
    }
}
