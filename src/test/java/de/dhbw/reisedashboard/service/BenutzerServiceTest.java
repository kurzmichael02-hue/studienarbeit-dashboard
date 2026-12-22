package de.dhbw.reisedashboard.service;

import de.dhbw.reisedashboard.model.Benutzer;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Prueft das Anlegen eines Profils: Vor- und Nachname muessen ausgefuellt sein und in die
 * Spalte passen, gespeichert wird ohne Leerraum am Rand.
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

        IllegalArgumentException ohneVorname = assertThrows(IllegalArgumentException.class,
                () -> benutzerService.anlegen("  ", "Goudarzi"));
        assertEquals("Der Vorname darf nicht leer sein.", ohneVorname.getMessage());
        IllegalArgumentException ohneNachname = assertThrows(IllegalArgumentException.class,
                () -> benutzerService.anlegen("Schayan", ""));
        assertEquals("Der Nachname darf nicht leer sein.", ohneNachname.getMessage());

        assertEquals(vorher, benutzerService.alle().size());
    }

    @Test
    void zuLangerNameWirdAbgewiesenGenau255ZeichenGehen() {
        IllegalArgumentException zuLang = assertThrows(IllegalArgumentException.class,
                () -> benutzerService.anlegen("v".repeat(256), "Goudarzi"));
        assertEquals("Der Vorname darf höchstens 255 Zeichen haben.", zuLang.getMessage());

        Benutzer benutzer = benutzerService.anlegen("v".repeat(255), "n".repeat(255));
        assertEquals(255, benutzer.getVorname().length());
    }
}
