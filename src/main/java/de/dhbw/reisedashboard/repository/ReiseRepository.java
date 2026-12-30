package de.dhbw.reisedashboard.repository;

import de.dhbw.reisedashboard.model.Benutzer;
import de.dhbw.reisedashboard.model.Reise;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

/** Beide Abfragen laden die Sprache mit, beim Rendern ist keine Datenbank-Sitzung mehr offen. */
public interface ReiseRepository extends JpaRepository<Reise, Integer> {

    @EntityGraph(attributePaths = "sprache")
    List<Reise> findByBenutzerOrderByStartdatumAsc(Benutzer benutzer);

    // nur die eigene Reise, damit ueber die URL kein fremdes Profil sie oeffnet oder aendert
    @EntityGraph(attributePaths = "sprache")
    Optional<Reise> findByReiseIDAndBenutzer(Integer reiseID, Benutzer benutzer);
}
