package de.dhbw.reisedashboard.service;

import de.dhbw.reisedashboard.model.Quiz;

import java.util.List;

/** Ergebnis einer Runde, die Antworten je Frage gehen nur einmal mit der Weiterleitung mit. */
public record QuizAuswertung(Quiz quiz, List<Antwort> antworten) {

    // gewaehlt ist leer, wenn die Frage offen blieb
    public record Antwort(String wort, String gewaehlt, String richtigeAntwort, boolean richtig) {
    }
}
