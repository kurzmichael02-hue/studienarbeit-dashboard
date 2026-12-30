package de.dhbw.reisedashboard.service;

import de.dhbw.reisedashboard.model.Benutzer;
import de.dhbw.reisedashboard.model.Notizen;
import de.dhbw.reisedashboard.repository.NotizenRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/** Notizen haengen am Benutzer und nicht an einer Reise. */
@Service
public class NotizenService {

    private final NotizenRepository notizenRepository;

    public NotizenService(NotizenRepository notizenRepository) {
        this.notizenRepository = notizenRepository;
    }

    public List<Notizen> notizenVon(Benutzer benutzer) {
        return notizenRepository.findByBenutzerOrderByErstelltAmDesc(benutzer);
    }

    @Transactional
    public Notizen hinzufuegen(Benutzer benutzer, String inhalt) {
        return notizenRepository.save(new Notizen(benutzer, Eingabe.pflichttext(inhalt, "Eine Notiz")));
    }

    @Transactional
    public void loeschen(Integer notizID, Benutzer benutzer) {
        Notizen notiz = notizenRepository.findByNotizIDAndBenutzer(notizID, benutzer)
                .orElseThrow(() -> new IllegalArgumentException("Notiz " + notizID + " gehoert diesem Profil nicht."));
        notizenRepository.delete(notiz);
    }
}
