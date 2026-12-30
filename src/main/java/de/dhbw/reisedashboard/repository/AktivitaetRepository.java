package de.dhbw.reisedashboard.repository;

import de.dhbw.reisedashboard.model.Aktivitaet;
import de.dhbw.reisedashboard.model.Reise;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface AktivitaetRepository extends JpaRepository<Aktivitaet, Integer> {

    List<Aktivitaet> findByReiseOrderByDatumAscUhrzeitAsc(Reise reise);

    // nur innerhalb der Reise, damit ueber die URL keine fremde Aktivitaet geloescht wird
    Optional<Aktivitaet> findByAktivitaetIDAndReise(Integer aktivitaetID, Reise reise);

    // fuer das Loeschen der Reise
    void deleteByReise(Reise reise);
}
