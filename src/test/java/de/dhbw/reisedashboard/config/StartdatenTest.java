package de.dhbw.reisedashboard.config;

import de.dhbw.reisedashboard.model.Lektion;
import de.dhbw.reisedashboard.model.Sprache;
import de.dhbw.reisedashboard.repository.LektionRepository;
import de.dhbw.reisedashboard.repository.SpracheRepository;
import de.dhbw.reisedashboard.repository.VokabelRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Prueft die Startdaten: jede der drei Sprachen hat die Grundwoerter und die Wendungen fuer
 * Flughafen, Restaurant und Taxi, ein zweiter Start verdoppelt nichts, und eine Datenbank, der
 * eine Lektion fehlt, bekommt genau diese nachgeladen.
 */
@SpringBootTest
@Transactional
class StartdatenTest {

    private static final List<String> SPRACHEN = List.of("Russisch", "Japanisch", "Koreanisch");
    private static final List<String> SITUATIONEN = List.of("Am Flughafen", "Im Restaurant", "Im Taxi");

    @Autowired
    private Startdaten startdaten;
    @Autowired
    private SpracheRepository spracheRepository;
    @Autowired
    private LektionRepository lektionRepository;
    @Autowired
    private VokabelRepository vokabelRepository;

    @Test
    void jedeSpracheHatGrundwoerterUndWendungenJeSituation() {
        for (String name : SPRACHEN) {
            Sprache sprache = spracheRepository.findFirstByName(name).orElseThrow();
            assertEquals(16, vokabelRepository.findByLektion(lektion(sprache, "Erste Woerter")).size(), name);
            for (String situation : SITUATIONEN) {
                assertEquals(8, vokabelRepository.findByLektion(lektion(sprache, situation)).size(),
                        name + ", " + situation);
            }
        }
    }

    @Test
    void zweiterStartVerdoppeltNichts() {
        long sprachen = spracheRepository.count();
        long lektionen = lektionRepository.count();
        long vokabeln = vokabelRepository.count();

        startdaten.run(null);

        assertEquals(sprachen, spracheRepository.count());
        assertEquals(lektionen, lektionRepository.count());
        assertEquals(vokabeln, vokabelRepository.count());
    }

    @Test
    void fehlendeLektionWirdNachgeladen() {
        Sprache russisch = spracheRepository.findFirstByName("Russisch").orElseThrow();
        Lektion taxi = lektion(russisch, "Im Taxi");
        vokabelRepository.deleteAll(vokabelRepository.findByLektion(taxi));
        lektionRepository.delete(taxi);
        long lektionen = lektionRepository.count();

        startdaten.run(null);

        assertEquals(lektionen + 1, lektionRepository.count());
        assertEquals(8, vokabelRepository.findByLektion(lektion(russisch, "Im Taxi")).size());
    }

    private Lektion lektion(Sprache sprache, String name) {
        List<Lektion> treffer = lektionRepository.findBySprache(sprache).stream()
                .filter(l -> l.getName().equals(name))
                .toList();
        assertTrue(treffer.size() == 1, name + ": " + treffer.size() + " Lektionen");
        return treffer.get(0);
    }
}
