package de.dhbw.reisedashboard.repository;

import de.dhbw.reisedashboard.model.Benutzer;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

/**
 * Datenzugriff auf die Benutzer. Beide Listen sind bis zur Kennung durchsortiert: ohne festgelegte
 * Reihenfolge bei Gleichstand liefert die Datenbank die Zeilen, wie sie gerade liegen, und zwei
 * Profile koennen von einem Aufruf zum naechsten die Plaetze tauschen.
 */
public interface BenutzerRepository extends JpaRepository<Benutzer, Integer> {

    // Profile nach Rang absteigend, fuer die Highscore-Liste. Der Rang ist die Summe der
    // im Quiz erreichten Punkte.
    List<Benutzer> findAllByOrderByRangDescNachnameAscVornameAscBenutzerIDAsc();

    // Profile nach Name, fuer die Profilauswahl beim Login.
    List<Benutzer> findAllByOrderByNachnameAscVornameAscBenutzerIDAsc();
}
