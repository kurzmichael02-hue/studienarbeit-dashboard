package de.dhbw.reisedashboard.service;

import de.dhbw.reisedashboard.model.Benutzer;
import de.dhbw.reisedashboard.model.Lektion;
import de.dhbw.reisedashboard.model.Lernfortschritt;
import de.dhbw.reisedashboard.model.Packliste;
import de.dhbw.reisedashboard.model.Reise;
import de.dhbw.reisedashboard.model.Sprache;
import de.dhbw.reisedashboard.model.Vokabel;
import de.dhbw.reisedashboard.repository.LektionRepository;
import de.dhbw.reisedashboard.repository.LernfortschrittRepository;
import de.dhbw.reisedashboard.repository.SpracheRepository;
import de.dhbw.reisedashboard.repository.VokabelRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Rechnet die Zahlen fuer die Startseite aus. */
@Service
public class DashboardService {

    private final ReiseService reiseService;
    private final VokabelService vokabelService;
    private final LernfortschrittRepository lernfortschrittRepository;
    private final SpracheRepository spracheRepository;
    private final LektionRepository lektionRepository;
    private final VokabelRepository vokabelRepository;
    private final Clock uhr;

    public DashboardService(ReiseService reiseService, VokabelService vokabelService,
                            LernfortschrittRepository lernfortschrittRepository,
                            SpracheRepository spracheRepository, LektionRepository lektionRepository,
                            VokabelRepository vokabelRepository, Clock uhr) {
        this.reiseService = reiseService;
        this.vokabelService = vokabelService;
        this.lernfortschrittRepository = lernfortschrittRepository;
        this.spracheRepository = spracheRepository;
        this.lektionRepository = lektionRepository;
        this.vokabelRepository = vokabelRepository;
        this.uhr = uhr;
    }

    // "anstehend" heisst: das Enddatum liegt nicht in der Vergangenheit
    @Transactional(readOnly = true)
    public DashboardDaten fuer(Benutzer benutzer) {
        // dieselbe Uhr wie im VokabelService, damit beide vom selben Tag ausgehen
        LocalDate heute = LocalDate.now(uhr);

        List<Reise> reisen = reiseService.reisenVonBenutzer(benutzer);
        List<ReiseKachel> anstehend = new ArrayList<>();
        BigDecimal gesamtbudget = BigDecimal.ZERO;
        for (Reise reise : reisen) {
            if (!reise.getEnddatum().isBefore(heute)) {
                anstehend.add(ReiseKachel.aus(reise));
                gesamtbudget = gesamtbudget.add(reise.getBudget());
            }
        }

        int packlisteProzent = packlisteProzent(reisen);

        List<Lernfortschritt> fortschritte = lernfortschrittRepository.findByBenutzer(benutzer);
        Set<Integer> geuebteVokabelIds = new HashSet<>();
        for (Lernfortschritt fortschritt : fortschritte) {
            geuebteVokabelIds.add(fortschritt.getVokabel().getVokabelID());
        }

        List<DashboardDaten.SprachFortschritt> sprachFortschritt = new ArrayList<>();
        int faelligeHeute = 0;
        for (Sprache sprache : spracheRepository.findAll()) {
            int gesamt = 0;
            int geuebt = 0;
            for (Lektion lektion : lektionRepository.findBySprache(sprache)) {
                for (Vokabel vokabel : vokabelRepository.findByLektion(lektion)) {
                    gesamt++;
                    if (geuebteVokabelIds.contains(vokabel.getVokabelID())) {
                        geuebt++;
                    }
                }
                faelligeHeute += vokabelService.faelligeVokabeln(benutzer, lektion).size();
            }
            sprachFortschritt.add(new DashboardDaten.SprachFortschritt(
                    sprache.getName(), prozent(geuebt, gesamt), geuebt, gesamt));
        }

        return new DashboardDaten(anstehend.size(), gesamtbudget, geuebteVokabelIds.size(),
                packlisteProzent, faelligeHeute, anstehend, sprachFortschritt);
    }

    private int packlisteProzent(List<Reise> reisen) {
        int gesamt = 0;
        int erledigt = 0;
        for (Reise reise : reisen) {
            for (Packliste eintrag : reiseService.packliste(reise)) {
                gesamt++;
                if (eintrag.getErledigt()) {
                    erledigt++;
                }
            }
        }
        return prozent(erledigt, gesamt);
    }

    // abgerundet, damit 100 erst dasteht, wenn wirklich alles erledigt ist (199 von 200 = 99)
    private int prozent(int teil, int gesamt) {
        if (gesamt == 0) {
            return 0;
        }
        return 100 * teil / gesamt;
    }
}
