package de.dhbw.reisedashboard.repository;

import de.dhbw.reisedashboard.model.Lektion;
import de.dhbw.reisedashboard.model.Sprache;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface LektionRepository extends JpaRepository<Lektion, Integer> {

    @EntityGraph(attributePaths = "sprache")
    List<Lektion> findBySprache(Sprache sprache);

    // Sprache mitladen, beim Rendern ist keine Datenbank-Sitzung mehr offen
    @Override
    @EntityGraph(attributePaths = "sprache")
    Optional<Lektion> findById(Integer lektionID);
}
