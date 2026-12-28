package de.dhbw.reisedashboard.repository;

import de.dhbw.reisedashboard.model.Benutzer;
import de.dhbw.reisedashboard.model.Quiz;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

/**
 * Datenzugriff auf die gespielten Quiz-Runden. Jede Runde haelt fest, wie viele Punkte ein
 * Benutzer in einer Lektion erreicht hat.
 */
public interface QuizRepository extends JpaRepository<Quiz, Integer> {

    // Eine Quiz-Runde, aber nur wenn sie dem Benutzer gehoert. Lektion und Sprache kommen gleich
    // mit, weil die Ergebnisseite sie anzeigt und beim Rendern keine Datenbank-Sitzung mehr offen
    // ist (open-in-view ist aus).
    @EntityGraph(attributePaths = {"lektion", "lektion.sprache"})
    Optional<Quiz> findByQuizIDAndBenutzer(Integer quizID, Benutzer benutzer);
}
