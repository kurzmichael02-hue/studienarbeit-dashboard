package de.dhbw.reisedashboard.repository;

import de.dhbw.reisedashboard.model.Benutzer;
import de.dhbw.reisedashboard.model.Reise;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

/**
 * Datenzugriff auf Reisen. Spring Data leitet die Abfragen aus den Methodennamen ab,
 * eine eigene Implementierung ist nicht noetig. Beide Abfragen laden die Sprache gleich mit:
 * die Reise-Seiten zeigen sie an, und beim Rendern ist keine Datenbank-Sitzung mehr offen
 * (open-in-view ist aus).
 */
public interface ReiseRepository extends JpaRepository<Reise, Integer> {

    // Die Reisen eines Benutzers, die naechste zuerst.
    @EntityGraph(attributePaths = "sprache")
    List<Reise> findByBenutzerOrderByStartdatumAsc(Benutzer benutzer);

    // Eine Reise, aber nur wenn sie dem Benutzer gehoert. So kann ueber die URL kein fremdes
    // Profil die Reise eines anderen oeffnen oder aendern.
    @EntityGraph(attributePaths = "sprache")
    Optional<Reise> findByReiseIDAndBenutzer(Integer reiseID, Benutzer benutzer);
}
