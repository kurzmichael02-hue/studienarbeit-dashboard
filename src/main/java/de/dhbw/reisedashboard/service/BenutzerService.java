package de.dhbw.reisedashboard.service;

import de.dhbw.reisedashboard.config.LoginInterceptor;
import de.dhbw.reisedashboard.model.Benutzer;
import de.dhbw.reisedashboard.repository.BenutzerRepository;
import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

/** Profile ohne Passwort: Liste liefern, neue anlegen und den Benutzer der Session aufloesen. */
@Service
public class BenutzerService {

    private final BenutzerRepository benutzerRepository;

    public BenutzerService(BenutzerRepository benutzerRepository) {
        this.benutzerRepository = benutzerRepository;
    }

    public List<Benutzer> alle() {
        return benutzerRepository.findAllByOrderByNachnameAscVornameAscBenutzerIDAsc();
    }

    public Optional<Benutzer> finden(Integer benutzerID) {
        if (benutzerID == null) {
            return Optional.empty();
        }
        return benutzerRepository.findById(benutzerID);
    }

    // neue Profile starten mit Rang 0, der waechst erst ueber das Quiz
    @Transactional
    public Benutzer anlegen(String vorname, String nachname) {
        vorname = Eingabe.pflichttext(vorname, "Der Vorname");
        nachname = Eingabe.pflichttext(nachname, "Der Nachname");
        return benutzerRepository.save(new Benutzer(vorname, nachname, 0));
    }

    public Optional<Benutzer> ausSession(HttpSession session) {
        Object id = session.getAttribute(LoginInterceptor.SESSION_BENUTZER);
        if (id instanceof Integer benutzerID) {
            return finden(benutzerID);
        }
        return Optional.empty();
    }
}
