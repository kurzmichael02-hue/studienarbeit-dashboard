package de.dhbw.reisedashboard.service;

/**
 * Prueft Texteingaben, bevor sie in die Datenbank gehen. Die Textspalten sind VARCHAR(255);
 * ohne die Pruefung hier kaeme ein zu langer Wert erst als Datenbankfehler (500) zurueck.
 */
final class Eingabe {

    static final int MAX_TEXTLAENGE = 255;

    private Eingabe() {
    }

    // Liefert den Wert ohne Leerraum am Rand. "feld" steht mit Artikel am Satzanfang der
    // Meldung, z.B. "Das Ziel".
    static String pflichttext(String wert, String feld) {
        if (wert == null || ohneUnsichtbares(wert).isBlank()) {
            throw new IllegalArgumentException(feld + " darf nicht leer sein.");
        }
        String sauber = wert.strip();
        if (sauber.length() > MAX_TEXTLAENGE) {
            throw new IllegalArgumentException(feld + " darf höchstens " + MAX_TEXTLAENGE + " Zeichen haben.");
        }
        return sauber;
    }

    // isBlank kennt das geschuetzte Leerzeichen und Zeichen ohne Breite nicht. Ein Name aus
    // lauter solchen Zeichen ginge sonst als Text durch und stuende leer in der Liste.
    private static String ohneUnsichtbares(String wert) {
        return wert.replaceAll("[\\p{Cf}\\p{Z}\\u3164]", "");
    }
}
