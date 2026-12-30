package de.dhbw.reisedashboard.repository;

import de.dhbw.reisedashboard.model.Benutzer;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

/** Beide Listen sortieren bis zur Kennung durch, sonst tauschen Profile bei Gleichstand die Plaetze. */
public interface BenutzerRepository extends JpaRepository<Benutzer, Integer> {

    // fuer den Highscore, der Rang ist die Summe der Quiz-Punkte
    List<Benutzer> findAllByOrderByRangDescNachnameAscVornameAscBenutzerIDAsc();

    // fuer die Profilauswahl
    List<Benutzer> findAllByOrderByNachnameAscVornameAscBenutzerIDAsc();
}
