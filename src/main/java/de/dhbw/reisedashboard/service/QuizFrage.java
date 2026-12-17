package de.dhbw.reisedashboard.service;

import java.util.List;

/**
 * Eine einzelne Quiz-Frage: das fremdsprachige Wort (mit Umschrift) wird gezeigt, der Nutzer waehlt
 * die richtige deutsche Bedeutung aus den Optionen. Die Optionen enthalten die richtige Antwort und
 * bis zu drei Ablenker aus derselben Lektion, in zufaelliger Reihenfolge. Welche Option richtig ist,
 * steht hier bewusst nicht drin: das prueft der Service beim Auswerten gegen die Datenbank, damit die
 * Loesung nicht ueber die Seite mitgeschickt wird.
 *
 * @param vokabelID    Id der abgefragten Vokabel, geht beim Absenden zurueck an den Server.
 * @param wort         Das fremdsprachige Wort (Uebersetzung), das abgefragt wird.
 * @param umschrift    Die Umschrift des Wortes (Transkription) als Lesehilfe.
 * @param optionen     Die Antwortmoeglichkeiten (deutsche Woerter), gemischt.
 */
public record QuizFrage(Integer vokabelID, String wort, String umschrift, List<String> optionen) {
}
