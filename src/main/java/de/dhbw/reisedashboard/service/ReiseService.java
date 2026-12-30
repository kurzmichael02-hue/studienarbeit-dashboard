package de.dhbw.reisedashboard.service;

import de.dhbw.reisedashboard.model.Aktivitaet;
import de.dhbw.reisedashboard.model.Ausgabe;
import de.dhbw.reisedashboard.model.Benutzer;
import de.dhbw.reisedashboard.model.Packliste;
import de.dhbw.reisedashboard.model.Reise;
import de.dhbw.reisedashboard.model.Sprache;
import de.dhbw.reisedashboard.repository.AktivitaetRepository;
import de.dhbw.reisedashboard.repository.AusgabeRepository;
import de.dhbw.reisedashboard.repository.PacklisteRepository;
import de.dhbw.reisedashboard.repository.ReiseRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Optional;

/** Die Logik rund um eine Reise, hier statt im Controller, damit sie ohne Browser testbar ist. */
@Service
public class ReiseService {

    // ein vertipptes Jahr (0027 statt 2027) soll nicht in der Datenbank landen
    private static final LocalDate FRUEHESTES_DATUM = LocalDate.of(2000, 1, 1);
    private static final LocalDate SPAETESTES_DATUM = LocalDate.of(2100, 12, 31);

    private static final DateTimeFormatter TAG = DateTimeFormatter.ofPattern("dd.MM.yyyy");

    private final ReiseRepository reiseRepository;
    private final AktivitaetRepository aktivitaetRepository;
    private final AusgabeRepository ausgabeRepository;
    private final PacklisteRepository packlisteRepository;
    private final Clock uhr;

    public ReiseService(ReiseRepository reiseRepository,
                        AktivitaetRepository aktivitaetRepository,
                        AusgabeRepository ausgabeRepository,
                        PacklisteRepository packlisteRepository,
                        Clock uhr) {
        this.reiseRepository = reiseRepository;
        this.aktivitaetRepository = aktivitaetRepository;
        this.ausgabeRepository = ausgabeRepository;
        this.packlisteRepository = packlisteRepository;
        this.uhr = uhr;
    }

    @Transactional
    public Reise reiseAnlegen(Benutzer benutzer, Sprache sprache, String ziel, String land,
                              BigDecimal budget, LocalDate startdatum, LocalDate enddatum) {
        ziel = Eingabe.pflichttext(ziel, "Das Ziel");
        land = Eingabe.pflichttext(land, "Das Land");
        budget = pruefeZeitraumUndBudget(startdatum, enddatum, budget);
        Reise reise = new Reise(benutzer, sprache, ziel, budget, land, startdatum, enddatum);
        return reiseRepository.save(reise);
    }

    // keine Aktivitaet darf aus dem neuen Zeitraum fallen, geprueft wird vor dem Aendern
    @Transactional
    public Reise reiseAendern(Reise reise, Sprache sprache, String ziel, String land,
                              BigDecimal budget, LocalDate startdatum, LocalDate enddatum) {
        ziel = Eingabe.pflichttext(ziel, "Das Ziel");
        land = Eingabe.pflichttext(land, "Das Land");
        budget = pruefeZeitraumUndBudget(startdatum, enddatum, budget);
        for (Aktivitaet aktivitaet : aktivitaetRepository.findByReiseOrderByDatumAscUhrzeitAsc(reise)) {
            LocalDate tag = aktivitaet.getDatum();
            if (tag.isBefore(startdatum) || tag.isAfter(enddatum)) {
                throw new EingabeFehler(
                        "Die Aktivität am " + tag.format(TAG) + " liegt außerhalb des neuen Reisezeitraums.");
            }
        }
        reise.setSprache(sprache);
        reise.setZiel(ziel);
        reise.setLand(land);
        reise.setBudget(budget);
        reise.setStartdatum(startdatum);
        reise.setEnddatum(enddatum);
        return reiseRepository.save(reise);
    }

    // die Entities haben keine Kaskade, also erst die Eintraege loeschen (Fremdschluessel)
    @Transactional
    public void reiseLoeschen(Reise reise) {
        aktivitaetRepository.deleteByReise(reise);
        ausgabeRepository.deleteByReise(reise);
        packlisteRepository.deleteByReise(reise);
        reiseRepository.delete(reise);
    }

    public List<Reise> reisenVonBenutzer(Benutzer benutzer) {
        return reiseRepository.findByBenutzerOrderByStartdatumAsc(benutzer);
    }

    public Optional<Reise> reiseFuerBenutzer(Integer reiseID, Benutzer benutzer) {
        return reiseRepository.findByReiseIDAndBenutzer(reiseID, benutzer);
    }

    public List<Aktivitaet> tagesplan(Reise reise) {
        return aktivitaetRepository.findByReiseOrderByDatumAscUhrzeitAsc(reise);
    }

    @Transactional
    public Aktivitaet aktivitaetHinzufuegen(Reise reise, LocalDate datum, LocalTime uhrzeit, String titel) {
        titel = Eingabe.pflichttext(titel, "Der Titel");
        if (datum.isBefore(reise.getStartdatum()) || datum.isAfter(reise.getEnddatum())) {
            throw new EingabeFehler("Die Aktivität liegt außerhalb des Reisezeitraums.");
        }
        return aktivitaetRepository.save(new Aktivitaet(reise, datum, uhrzeit, titel));
    }

    @Transactional
    public void aktivitaetLoeschen(Reise reise, Integer aktivitaetID) {
        Aktivitaet aktivitaet = aktivitaetRepository.findByAktivitaetIDAndReise(aktivitaetID, reise)
                .orElseThrow(() -> new IllegalArgumentException("Aktivität " + aktivitaetID + " gibt es in dieser Reise nicht."));
        aktivitaetRepository.delete(aktivitaet);
    }

    public List<Ausgabe> ausgaben(Reise reise) {
        return ausgabeRepository.findByReiseOrderByDatumDesc(reise);
    }

    @Transactional
    public Ausgabe ausgabeHinzufuegen(Reise reise, String kategorie, BigDecimal betrag) {
        kategorie = Eingabe.pflichttext(kategorie, "Die Kategorie");
        betrag = pruefeAusgabenbetrag(betrag);
        return ausgabeRepository.save(new Ausgabe(reise, kategorie, betrag, LocalDateTime.now(uhr)));
    }

    public Optional<Ausgabe> ausgabeFuerReise(Integer ausgabeID, Reise reise) {
        return ausgabeRepository.findByAusgabeIDAndReise(ausgabeID, reise);
    }

    // das Datum bleibt, es haelt fest, wann die Ausgabe eingetragen wurde
    @Transactional
    public Ausgabe ausgabeAendern(Ausgabe ausgabe, String kategorie, BigDecimal betrag) {
        kategorie = Eingabe.pflichttext(kategorie, "Die Kategorie");
        betrag = pruefeAusgabenbetrag(betrag);
        ausgabe.setKategorie(kategorie);
        ausgabe.setBetrag(betrag);
        return ausgabeRepository.save(ausgabe);
    }

    @Transactional
    public void ausgabeLoeschen(Reise reise, Integer ausgabeID) {
        Ausgabe ausgabe = ausgabeRepository.findByAusgabeIDAndReise(ausgabeID, reise)
                .orElseThrow(() -> new IllegalArgumentException("Ausgabe " + ausgabeID + " gibt es in dieser Reise nicht."));
        ausgabeRepository.delete(ausgabe);
    }

    public BudgetStand budgetStand(Reise reise) {
        BigDecimal ausgegeben = ausgabeRepository.summeBetrag(reise);
        BigDecimal verbleibend = reise.getBudget().subtract(ausgegeben);
        return new BudgetStand(reise.getBudget(), ausgegeben, verbleibend);
    }

    public List<Packliste> packliste(Reise reise) {
        return packlisteRepository.findByReiseOrderByPackeintragIDAsc(reise);
    }

    @Transactional
    public Packliste packeintragHinzufuegen(Reise reise, String bezeichnung) {
        bezeichnung = Eingabe.pflichttext(bezeichnung, "Die Bezeichnung");
        return packlisteRepository.save(new Packliste(reise, bezeichnung, false));
    }

    // Zustand kommt mit statt umzuschalten, sonst dreht ein doppelt gesendetes Formular den Haken zurueck.
    // Kein save noetig, der Eintrag haengt an der Transaktion.
    @Transactional
    public void packeintragSetzen(Reise reise, Integer packeintragID, boolean erledigt) {
        Packliste eintrag = packlisteRepository.findByPackeintragIDAndReise(packeintragID, reise)
                .orElseThrow(() -> new IllegalArgumentException("Packeintrag " + packeintragID + " gibt es in dieser Reise nicht."));
        eintrag.setErledigt(erledigt);
    }

    @Transactional
    public void packeintragLoeschen(Reise reise, Integer packeintragID) {
        Packliste eintrag = packlisteRepository.findByPackeintragIDAndReise(packeintragID, reise)
                .orElseThrow(() -> new IllegalArgumentException("Packeintrag " + packeintragID + " gibt es in dieser Reise nicht."));
        packlisteRepository.delete(eintrag);
    }

    // gilt fuer neue und geaenderte Reisen, zurueck kommt das gerundete Budget
    private BigDecimal pruefeZeitraumUndBudget(LocalDate startdatum, LocalDate enddatum, BigDecimal budget) {
        if (enddatum.isBefore(startdatum)) {
            throw new EingabeFehler("Das Enddatum liegt vor dem Startdatum.");
        }
        if (startdatum.isBefore(FRUEHESTES_DATUM) || enddatum.isAfter(SPAETESTES_DATUM)) {
            throw new EingabeFehler("Die Reise muss zwischen 2000 und 2100 liegen.");
        }
        if (budget.signum() < 0) {
            throw new EingabeFehler("Das Budget darf nicht negativ sein.");
        }
        return pruefeBetragsgroesse(budget);
    }

    private BigDecimal pruefeAusgabenbetrag(BigDecimal betrag) {
        if (betrag.signum() < 0) {
            throw new EingabeFehler("Ein Ausgabenbetrag darf nicht negativ sein.");
        }
        return pruefeBetragsgroesse(betrag);
    }

    // NUMERIC(12,2) hat hoechstens 10 Stellen vor dem Komma. Gezaehlt wird am gerundeten Betrag,
    // weil 9999999999,999 beim Speichern auf elf Stellen aufrundet.
    private BigDecimal pruefeBetragsgroesse(BigDecimal betrag) {
        // grobe Pruefung vorab: an 1E500000000 rechnet setScale sonst minutenlang
        long stellenVorKomma = (long) betrag.precision() - betrag.scale();
        if (stellenVorKomma > 10) {
            throw new EingabeFehler("Der Betrag ist zu groß.");
        }
        if (betrag.scale() > 20) {
            throw new EingabeFehler("Der Betrag hat zu viele Nachkommastellen.");
        }
        BigDecimal gerundet = betrag.setScale(2, RoundingMode.HALF_UP);
        if (gerundet.precision() - gerundet.scale() > 10) {
            throw new EingabeFehler("Der Betrag ist zu groß.");
        }
        return gerundet;
    }
}
