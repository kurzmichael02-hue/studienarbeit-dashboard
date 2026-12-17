package de.dhbw.reisedashboard.repository;

import de.dhbw.reisedashboard.model.Benutzer;
import de.dhbw.reisedashboard.model.Quiz;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

/**
 * Datenzugriff auf die gespielten Quiz-Runden. Jede Runde haelt fest, wie viele Punkte ein
 * Benutzer in einer Lektion erreicht hat.
 */
public interface QuizRepository extends JpaRepository<Quiz, Integer> {

    // Die Quiz-Runden eines Benutzers, die neueste zuerst.
    List<Quiz> findByBenutzerOrderByDatumDesc(Benutzer benutzer);
}
