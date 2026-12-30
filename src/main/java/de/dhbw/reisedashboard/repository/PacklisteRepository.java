package de.dhbw.reisedashboard.repository;

import de.dhbw.reisedashboard.model.Packliste;
import de.dhbw.reisedashboard.model.Reise;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface PacklisteRepository extends JpaRepository<Packliste, Integer> {

    // nach Kennung, also in der Reihenfolge des Anlegens
    List<Packliste> findByReiseOrderByPackeintragIDAsc(Reise reise);

    // nur innerhalb der Reise, damit ueber die URL kein fremder Eintrag geaendert wird
    Optional<Packliste> findByPackeintragIDAndReise(Integer packeintragID, Reise reise);

    // fuer das Loeschen der Reise
    void deleteByReise(Reise reise);
}
