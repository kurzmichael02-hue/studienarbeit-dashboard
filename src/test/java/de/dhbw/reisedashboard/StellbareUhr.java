package de.dhbw.reisedashboard;

import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;

/** Uhr fuer alle Tests (@Primary, kein eigener Kontext). Wer sie stellt, setzt sie in @AfterEach zurueck. */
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
