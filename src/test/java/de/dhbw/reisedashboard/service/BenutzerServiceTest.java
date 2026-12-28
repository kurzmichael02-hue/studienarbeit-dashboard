package de.dhbw.reisedashboard.service;

import de.dhbw.reisedashboard.model.Benutzer;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Prueft das Anlegen eines Profils: Vor- und Nachname muessen ausgefuellt sein und in die
 * Spalte passen, gespeichert wird ohne Leerraum am Rand. Dazu die Reihenfolge der Profilauswahl.
 */
@SpringBootTest
@Transactional
class BenutzerServiceTest {

    @Autowired
    private BenutzerService benutzerService;

    @Test
    void profilWirdMitRangNullUndOhneLeerraumAmRandAngelegt() {
        Benutzer benutzer = benutzerService.anlegen("  Schayan ", " Goudarzi\t");

        assertEquals("Schayan", benutzer.getVorname());
        assertEquals("Goudarzi", benutzer.getNachname());
        assertEquals(0, benutzer.getRang());
        assertEquals("Schayan", benutzerService.finden(benutzer.getBenutzerID()).orElseThrow().getVorname());
    }

    @Test
    void leererVornameOderNachnameWirdAbgewiesen() {
        int vorher = benutzerService.alle().size();

        EingabeFehler ohneVorname = assertThrows(EingabeFehler.class,
                () -> benutzerService.anlegen("  ", "Goudarzi"));
        assertEquals("Der Vorname darf nicht leer sein.", ohneVorname.getMessage());
        EingabeFehler ohneNachname = assertThrows(EingabeFehler.class,
                () -> benutzerService.anlegen("Schayan", ""));
        assertEquals("Der Nachname darf nicht leer sein.", ohneNachname.getMessage());

        assertEquals(vorher, benutzerService.alle().size());
    }

    @Test
    void zuLangerNameWirdAbgewiesenGenau255ZeichenGehen() {
        EingabeFehler zuLang = assertThrows(EingabeFehler.class,
                () -> benutzerService.anlegen("v".repeat(256), "Goudarzi"));
        assertEquals("Der Vorname darf höchstens 255 Zeichen haben.", zuLang.getMessage());

        Benutzer benutzer = benutzerService.anlegen("v".repeat(255), "n".repeat(255));
        assertEquals(255, benutzer.getVorname().length());
    }

    @Test
    void profilauswahlIstNachNachnameVornameUndKennungSortiert() {
        Benutzer zoe = benutzerService.anlegen("Zoe", "Zimmer");
        Benutzer ersteAnna = benutzerService.anlegen("Anna", "Zimmer");
        Benutzer max = benutzerService.anlegen("Max", "Abel");
        Benutzer zweiteAnna = benutzerService.anlegen("Anna", "Zimmer");

        // Andere Profile koennen in der Datenbank stehen, deshalb nur die vier von hier.
        List<Integer> angelegt = List.of(zoe.getBenutzerID(), ersteAnna.getBenutzerID(),
                max.getBenutzerID(), zweiteAnna.getBenutzerID());
        List<Integer> reihenfolge = benutzerService.alle().stream()
                .map(Benutzer::getBenutzerID)
                .filter(angelegt::contains)
                .toList();

        assertEquals(List.of(max.getBenutzerID(), ersteAnna.getBenutzerID(),
                zweiteAnna.getBenutzerID(), zoe.getBenutzerID()), reihenfolge);
    }
}
