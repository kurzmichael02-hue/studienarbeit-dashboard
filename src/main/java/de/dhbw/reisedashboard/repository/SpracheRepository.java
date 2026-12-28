package de.dhbw.reisedashboard.repository;

import de.dhbw.reisedashboard.model.Sprache;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

/**
 * Datenzugriff auf die Sprachen (Russisch, Japanisch, Koreanisch).
 */
public interface SpracheRepository extends JpaRepository<Sprache, Integer> {

    // Fuer die Startdaten: die Sprache wiederfinden, statt sie bei jedem Start neu anzulegen.
    Optional<Sprache> findFirstByName(String name);
}
