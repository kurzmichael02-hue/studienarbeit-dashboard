package de.dhbw.reisedashboard.service;

import de.dhbw.reisedashboard.model.Benutzer;
import de.dhbw.reisedashboard.model.Notizen;
import de.dhbw.reisedashboard.repository.BenutzerRepository;
import de.dhbw.reisedashboard.repository.NotizenRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Prueft den NotizenService: anlegen, auflisten (neueste zuerst), leere Notiz abweisen, und dass
 * ein Profil nur seine eigenen Notizen sieht und loeschen kann.
 */
@SpringBootTest
@Transactional
class NotizenServiceTest {

    @Autowired
    private NotizenService notizenService;
    @Autowired
    private BenutzerRepository benutzerRepository;
    @Autowired
    private NotizenRepository notizenRepository;

    private Benutzer michael;
    private Benutzer schayan;

    @BeforeEach
    void anlegen() {
        michael = benutzerRepository.save(new Benutzer("Michael", "Kurz", 0));
        schayan = benutzerRepository.save(new Benutzer("Schayan", "Goudarzi", 0));
    }

    @Test
    void notizWirdAngelegtUndGelistet() {
        notizenService.hinzufuegen(michael, "Reisepass verlaengern");

        List<Notizen> notizen = notizenService.notizenVon(michael);
        assertEquals(1, notizen.size());
        assertEquals("Reisepass verlaengern", notizen.get(0).getInhalt());
    }

    @Test
    void jedesProfilSiehtNurSeineEigenenNotizen() {
        Notizen vonMichael = notizenService.hinzufuegen(michael, "Reisepass verlaengern");
        Notizen vonSchayan = notizenService.hinzufuegen(schayan, "Adapter kaufen");

        assertEquals(List.of(vonMichael), notizenService.notizenVon(michael));
        assertEquals(List.of(vonSchayan), notizenService.notizenVon(schayan));
    }

    @Test
    void leereNotizWirdAbgewiesen() {
        assertThrows(EingabeFehler.class, () -> notizenService.hinzufuegen(michael, "   "));
    }

    @Test
    void neuesteNotizStehtZuerst() {
        // Bewusst nicht in zeitlicher Reihenfolge gespeichert, sonst stimmte die Liste auch ohne Sortierung.
        notizMitZeitpunkt("mittlere", LocalDateTime.of(2027, 3, 2, 10, 0));
        notizMitZeitpunkt("neueste", LocalDateTime.of(2027, 3, 3, 10, 0));
        notizMitZeitpunkt("aelteste", LocalDateTime.of(2027, 3, 1, 10, 0));

        List<String> inhalte = notizenService.notizenVon(michael).stream().map(Notizen::getInhalt).toList();

        assertEquals(List.of("neueste", "mittlere", "aelteste"), inhalte);
    }

    // Den Zeitpunkt setzt sonst die Entity beim Speichern selbst (Systemzeit), einen Setter gibt es
    // nicht. Zwei direkt nacheinander angelegte Notizen laegen zu dicht beieinander fuer einen
    // verlaesslichen Test, deshalb wird das Feld hier vorbelegt.
    private void notizMitZeitpunkt(String inhalt, LocalDateTime erstelltAm) {
        Notizen notiz = new Notizen(michael, inhalt);
        ReflectionTestUtils.setField(notiz, "erstelltAm", erstelltAm);
        notizenRepository.save(notiz);
    }

    @Test
    void fremdeNotizKannNichtGeloeschtWerden() {
        Notizen notiz = notizenService.hinzufuegen(michael, "privat");

        // Schayan versucht, Michaels Notiz zu loeschen.
        assertThrows(IllegalArgumentException.class, () -> notizenService.loeschen(notiz.getNotizID(), schayan));
        assertEquals(1, notizenService.notizenVon(michael).size());
    }

    @Test
    void eigeneNotizWirdGeloescht() {
        Notizen notiz = notizenService.hinzufuegen(michael, "weg damit");
        notizenService.loeschen(notiz.getNotizID(), michael);
        assertTrue(notizenService.notizenVon(michael).isEmpty());
    }

    @Test
    void zuLangeNotizWirdAbgewiesenGenau255ZeichenGehen() {
        EingabeFehler fehler = assertThrows(EingabeFehler.class,
                () -> notizenService.hinzufuegen(michael, "n".repeat(256)));
        assertEquals("Eine Notiz darf höchstens 255 Zeichen haben.", fehler.getMessage());
        assertTrue(notizenService.notizenVon(michael).isEmpty());

        notizenService.hinzufuegen(michael, "n".repeat(255));
        assertEquals(1, notizenService.notizenVon(michael).size());
    }
}
