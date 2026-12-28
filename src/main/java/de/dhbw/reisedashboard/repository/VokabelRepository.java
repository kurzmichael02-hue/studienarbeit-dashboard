package de.dhbw.reisedashboard.repository;

import de.dhbw.reisedashboard.model.Lektion;
import de.dhbw.reisedashboard.model.Vokabel;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

/**
 * Datenzugriff auf die Vokabeln einer Lektion.
 */
public interface VokabelRepository extends JpaRepository<Vokabel, Integer> {

    List<Vokabel> findByLektion(Lektion lektion);

    // Eine Vokabel, aber nur innerhalb der angegebenen Lektion.
    Optional<Vokabel> findByVokabelIDAndLektion(Integer vokabelID, Lektion lektion);
}
