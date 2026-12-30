package de.dhbw.reisedashboard.service;

import java.util.List;

/** Welche Option richtig ist, steht bewusst nicht drin, sonst ginge die Loesung mit der Seite mit. */
public record QuizFrage(Integer vokabelID, String wort, String umschrift, List<String> optionen) {
}
