package de.dhbw.reisedashboard.repository;

import de.dhbw.reisedashboard.model.Benutzer;
import de.dhbw.reisedashboard.model.Lernfortschritt;
import de.dhbw.reisedashboard.model.Vokabel;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

/** Je Benutzer und Vokabel gibt es hoechstens einen Eintrag (Unique-Constraint in der Entity). */
public interface LernfortschrittRepository extends JpaRepository<Lernfortschritt, Integer> {

    Optional<Lernfortschritt> findByBenutzerAndVokabel(Benutzer benutzer, Vokabel vokabel);

    // fuers Dashboard: wie viele Vokabeln das Profil geuebt hat und in welchen Sprachen
    List<Lernfortschritt> findByBenutzer(Benutzer benutzer);
}
