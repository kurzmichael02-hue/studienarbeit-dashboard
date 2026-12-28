package de.dhbw.reisedashboard.repository;

import de.dhbw.reisedashboard.model.Aktivitaet;
import de.dhbw.reisedashboard.model.Reise;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

/**
 * Datenzugriff auf die Aktivitaeten (Tagesplan) einer Reise.
 */
public interface AktivitaetRepository extends JpaRepository<Aktivitaet, Integer> {

    // Tagesplan einer Reise, chronologisch nach Datum und Uhrzeit.
    List<Aktivitaet> findByReiseOrderByDatumAscUhrzeitAsc(Reise reise);

    // Eine Aktivitaet, aber nur innerhalb der angegebenen Reise. Verhindert, dass ueber die URL
    // die Aktivitaet einer fremden Reise geloescht wird.
    Optional<Aktivitaet> findByAktivitaetIDAndReise(Integer aktivitaetID, Reise reise);

    // Der ganze Tagesplan einer Reise, fuer das Loeschen der Reise.
    void deleteByReise(Reise reise);
}
