package de.dhbw.reisedashboard.repository;

import de.dhbw.reisedashboard.model.Lektion;
import de.dhbw.reisedashboard.model.Sprache;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

/**
 * Datenzugriff auf die Lektionen einer Sprache.
 */
public interface LektionRepository extends JpaRepository<Lektion, Integer> {

    @EntityGraph(attributePaths = "sprache")
    List<Lektion> findBySprache(Sprache sprache);

    // Vokabeltrainer und Quiz legen die Lektion ins Model und zeigen ihre Sprache an. Die muss
    // deshalb mitgeladen werden, beim Rendern ist keine Datenbank-Sitzung mehr offen.
    @Override
    @EntityGraph(attributePaths = "sprache")
    Optional<Lektion> findById(Integer lektionID);
}
