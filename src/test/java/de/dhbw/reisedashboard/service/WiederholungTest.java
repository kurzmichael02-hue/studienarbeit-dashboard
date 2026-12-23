package de.dhbw.reisedashboard.service;

import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class WiederholungTest {

    private final LocalDate heute = LocalDate.of(2026, 11, 3);

    @Test
    void richtigRueckEinFachHoch() {
        assertEquals(2, Wiederholung.naechstesFach(1, true));
        assertEquals(5, Wiederholung.naechstesFach(4, true));
    }

    @Test
    void imLetztenFachBleibtManStehen() {
        assertEquals(5, Wiederholung.naechstesFach(5, true));
    }

    @Test
    void falschWirftZurueckInsErsteFach() {
        assertEquals(1, Wiederholung.naechstesFach(4, false));
        assertEquals(1, Wiederholung.naechstesFach(1, false));
    }

    @Test
    void pausenWerdenLaenger() {
        assertEquals(heute.plusDays(1), Wiederholung.faelligAb(1, heute));
        assertEquals(heute.plusDays(3), Wiederholung.faelligAb(2, heute));
        assertEquals(heute.plusDays(7), Wiederholung.faelligAb(3, heute));
        assertEquals(heute.plusDays(14), Wiederholung.faelligAb(4, heute));
        assertEquals(heute.plusDays(30), Wiederholung.faelligAb(5, heute));
    }

    @Test
    void einenTagVorAblaufDerPauseNochNichtFaelligAmTagDesAblaufsSchon() {
        int[] pausen = {1, 3, 7, 14, 30};
        for (int fach = 1; fach <= 5; fach++) {
            LocalDate termin = Wiederholung.faelligAb(fach, heute);
            int pause = pausen[fach - 1];
            assertFalse(Wiederholung.istFaellig(termin, heute.plusDays(pause - 1)), "Fach " + fach);
            assertTrue(Wiederholung.istFaellig(termin, heute.plusDays(pause)), "Fach " + fach);
        }
    }

    @Test
    void nachFehlerMorgenWieder() {
        int fach = Wiederholung.naechstesFach(4, false);
        LocalDate termin = Wiederholung.faelligAb(fach, heute);

        assertEquals(heute.plusDays(1), termin);
        assertFalse(Wiederholung.istFaellig(termin, heute));
        assertTrue(Wiederholung.istFaellig(termin, heute.plusDays(1)));
    }

    @Test
    void faelligHeuteOderFrueherOderNieGelernt() {
        assertTrue(Wiederholung.istFaellig(heute, heute));
        assertTrue(Wiederholung.istFaellig(heute.minusDays(2), heute));
        assertTrue(Wiederholung.istFaellig(null, heute));
        assertFalse(Wiederholung.istFaellig(heute.plusDays(1), heute));
    }

    @Test
    void ungueltigesFachKnallt() {
        assertThrows(IllegalArgumentException.class, () -> Wiederholung.naechstesFach(0, true));
        assertThrows(IllegalArgumentException.class, () -> Wiederholung.naechstesFach(6, false));
        assertThrows(IllegalArgumentException.class, () -> Wiederholung.faelligAb(0, heute));
        assertThrows(IllegalArgumentException.class, () -> Wiederholung.faelligAb(6, heute));
    }
}
