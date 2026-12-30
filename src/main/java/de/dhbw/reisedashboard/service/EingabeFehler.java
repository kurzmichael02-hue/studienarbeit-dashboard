package de.dhbw.reisedashboard.service;

/** Eingabe, die der Service ablehnt; nur dieser Typ wird dem Nutzer als Meldung gezeigt. */
public class EingabeFehler extends RuntimeException {

    public EingabeFehler(String meldung) {
        super(meldung);
    }
}
