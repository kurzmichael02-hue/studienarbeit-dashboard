package de.dhbw.reisedashboard.repository;

import de.dhbw.reisedashboard.model.Benutzer;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

/**
 * Datenzugriff auf die Benutzer. Fuer die Profilauswahl beim Login reicht findAll aus JpaRepository.
 */
public interface BenutzerRepository extends JpaRepository<Benutzer, Integer> {

    // Profile nach Rang absteigend, fuer die Highscore-Liste. Der Rang ist die Summe der
    // im Quiz erreichten Punkte.
    List<Benutzer> findAllByOrderByRangDesc();
}
