package de.dhbw.reisedashboard.service;

/** Prueft Texte vor dem Speichern, ein zu langer Wert gaebe sonst einen Datenbankfehler (500). */
final class Eingabe {

    static final int MAX_TEXTLAENGE = 255;

    private Eingabe() {
    }

    // "feld" steht mit Artikel am Anfang der Meldung, z.B. "Das Ziel"
    static String pflichttext(String wert, String feld) {
        if (wert == null || ohneUnsichtbares(wert).isBlank()) {
            throw new EingabeFehler(feld + " darf nicht leer sein.");
        }
        String sauber = wert.strip();
        if (sauber.length() > MAX_TEXTLAENGE) {
            throw new EingabeFehler(feld + " darf höchstens " + MAX_TEXTLAENGE + " Zeichen haben.");
        }
        return sauber;
    }

    // isBlank kennt das geschuetzte Leerzeichen und Zeichen ohne Breite nicht
    private static String ohneUnsichtbares(String wert) {
        return wert.replaceAll("[\\p{Cf}\\p{Z}\\u3164]", "");
    }
}
