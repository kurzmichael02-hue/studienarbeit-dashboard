package de.dhbw.reisedashboard.repository;

import de.dhbw.reisedashboard.model.Benutzer;
import de.dhbw.reisedashboard.model.Notizen;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface NotizenRepository extends JpaRepository<Notizen, Integer> {

    List<Notizen> findByBenutzerOrderByErstelltAmDesc(Benutzer benutzer);

    // nur die eigene Notiz, damit ueber die URL kein fremdes Profil sie loescht
    Optional<Notizen> findByNotizIDAndBenutzer(Integer notizID, Benutzer benutzer);
}
