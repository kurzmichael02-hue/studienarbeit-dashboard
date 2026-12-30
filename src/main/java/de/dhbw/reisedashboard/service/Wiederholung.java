package de.dhbw.reisedashboard.service;

import java.time.LocalDate;

/** Die Leitner-Regel ohne Datenbank, damit sie fuer sich getestet werden kann. */
public final class Wiederholung {

    public static final int ERSTES_FACH = 1;
    public static final int LETZTES_FACH = 5;

    // Pause in Tagen je Fach: 1, 3, 7, 14, 30
    private static final int[] PAUSE_TAGE = {1, 3, 7, 14, 30};

    private Wiederholung() {
    }

    public static int naechstesFach(int fach, boolean richtig) {
        pruefeFach(fach);
        if (!richtig) {
            return ERSTES_FACH;
        }
        return Math.min(fach + 1, LETZTES_FACH);
    }

    public static boolean istFaellig(LocalDate termin, LocalDate heute) {
        // Vokabeln ohne Termin wurden noch nie gelernt, die sind immer dran.
        return termin == null || !termin.isAfter(heute);
    }

    public static LocalDate faelligAb(int fach, LocalDate letzteUebung) {
        pruefeFach(fach);
        return letzteUebung.plusDays(PAUSE_TAGE[fach - 1]);
    }

    private static void pruefeFach(int fach) {
        if (fach < ERSTES_FACH || fach > LETZTES_FACH) {
            throw new IllegalArgumentException("Fach muss zwischen 1 und 5 liegen, war " + fach);
        }
    }
}
