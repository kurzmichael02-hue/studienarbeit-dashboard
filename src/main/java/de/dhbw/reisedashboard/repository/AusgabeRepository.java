package de.dhbw.reisedashboard.repository;

import de.dhbw.reisedashboard.model.Ausgabe;
import de.dhbw.reisedashboard.model.Reise;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

public interface AusgabeRepository extends JpaRepository<Ausgabe, Integer> {

    List<Ausgabe> findByReiseOrderByDatumDesc(Reise reise);

    // nur innerhalb der Reise, damit ueber die URL keine fremde Ausgabe geaendert wird
    Optional<Ausgabe> findByAusgabeIDAndReise(Integer ausgabeID, Reise reise);

    // fuer das Loeschen der Reise
    void deleteByReise(Reise reise);

    // coalesce liefert 0 statt null, wenn es noch keine Ausgabe gibt
    @Query("select coalesce(sum(a.betrag), 0) from Ausgabe a where a.reise = :reise")
    BigDecimal summeBetrag(@Param("reise") Reise reise);
}
