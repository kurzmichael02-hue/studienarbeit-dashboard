package de.dhbw.reisedashboard;

import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;

/**
 * Die Uhr fuer die Tests. Solange nichts gestellt ist, laeuft sie wie die Systemuhr; ein Test kann
 * sie auf einen Tag stellen und Tage vergehen lassen, um die Faelligkeit der Vokabeln zu pruefen.
 *
 * Als @Primary-Komponente ersetzt sie die Uhr aus ZeitConfig in allen Tests. Das ist Absicht:
 * mit @MockitoBean oder einer importierten Testkonfiguration bekaeme die Testklasse einen eigenen
 * Spring-Kontext, also einen weiteren Start und einen weiteren Schema-Aufbau gegen dieselbe
 * In-Memory-Datenbank.
 * Wer die Uhr stellt, setzt sie in @AfterEach wieder zurueck.
 */
@Component
@Primary
public class StellbareUhr extends Clock {

    private final ZoneId zone;
    private Instant gestellt;

    public StellbareUhr() {
        this(ZoneId.systemDefault());
    }

    private StellbareUhr(ZoneId zone) {
        this.zone = zone;
    }

    public void stelleAuf(LocalDate tag) {
        stelleAuf(tag.atTime(12, 0));
    }

    public void stelleAuf(LocalDateTime zeitpunkt) {
        gestellt = zeitpunkt.atZone(zone).toInstant();
    }

    public void tageWeiter(int tage) {
        gestellt = gestellt.atZone(zone).plusDays(tage).toInstant();
    }

    public void zuruecksetzen() {
        gestellt = null;
    }

    @Override
    public Instant instant() {
        return gestellt == null ? Instant.now() : gestellt;
    }

    @Override
    public ZoneId getZone() {
        return zone;
    }

    @Override
    public Clock withZone(ZoneId andereZone) {
        StellbareUhr kopie = new StellbareUhr(andereZone);
        kopie.gestellt = gestellt;
        return kopie;
    }
}
