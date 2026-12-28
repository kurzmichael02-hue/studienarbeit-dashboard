package de.dhbw.reisedashboard.service;

import de.dhbw.reisedashboard.model.Quiz;

import java.util.List;

/**
 * Das Ergebnis einer abgeschickten Quiz-Runde: die gespeicherte Runde (Punkte, Zahl der Fragen)
 * und dazu je Frage, was gewaehlt wurde und was richtig gewesen waere. Die Antworten je Frage
 * stehen nicht in der Datenbank; die Ergebnisseite bekommt sie einmalig mit der Weiterleitung
 * und zeigt nach einem Neuladen nur noch die Punkte.
 *
 * @param quiz      Die gespeicherte Runde.
 * @param antworten Je Vokabel der Lektion ein Eintrag, auch fuer nicht beantwortete Fragen.
 */
public record QuizAuswertung(Quiz quiz, List<Antwort> antworten) {

    /**
     * @param wort            Das abgefragte fremdsprachige Wort.
     * @param gewaehlt        Die gewaehlte deutsche Bedeutung, leer wenn die Frage offen blieb.
     * @param richtigeAntwort Die richtige deutsche Bedeutung aus der Datenbank.
     * @param richtig         Ob die gewaehlte Antwort stimmt.
     */
    public record Antwort(String wort, String gewaehlt, String richtigeAntwort, boolean richtig) {
    }
}
