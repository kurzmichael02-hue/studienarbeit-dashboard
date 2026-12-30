package de.dhbw.reisedashboard.repository;

import de.dhbw.reisedashboard.model.Sprache;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface SpracheRepository extends JpaRepository<Sprache, Integer> {

    // fuer die Startdaten, damit die Sprache nicht bei jedem Start neu entsteht
    Optional<Sprache> findFirstByName(String name);
}
