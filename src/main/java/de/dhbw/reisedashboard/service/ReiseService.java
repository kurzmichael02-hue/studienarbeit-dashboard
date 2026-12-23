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
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;

/**
 * Geschaeftslogik rund um eine Reise: anlegen, den Tagesplan liefern und den Budgetstand
 * ausrechnen. Die Logik liegt bewusst hier und nicht im Controller, damit sie ohne Browser
 * getestet werden kann und die Oberflaeche austauschbar bleibt (siehe Schichtenarchitektur).
 */
@Service
public class ReiseService {

    // Ein vertipptes Jahr (0027 statt 2027) soll nicht als 2000 Jahre lange Reise in der Datenbank
    // landen. Aendern oder loeschen laesst sich eine Reise bisher nicht.
    private static final LocalDate FRUEHESTES_DATUM = LocalDate.of(2000, 1, 1);
    private static final LocalDate SPAETESTES_DATUM = LocalDate.of(2100, 12, 31);

    private final ReiseRepository reiseRepository;
    private final AktivitaetRepository aktivitaetRepository;
    private final AusgabeRepository ausgabeRepository;
    private final PacklisteRepository packlisteRepository;

    public ReiseService(ReiseRepository reiseRepository,
                        AktivitaetRepository aktivitaetRepository,
                        AusgabeRepository ausgabeRepository,
                        PacklisteRepository packlisteRepository) {
        this.reiseRepository = reiseRepository;
        this.aktivitaetRepository = aktivitaetRepository;
        this.ausgabeRepository = ausgabeRepository;
        this.packlisteRepository = packlisteRepository;
    }

    /**
     * Legt eine neue Reise an. Prueft vorher, dass Ziel und Land ausgefuellt sind, das Enddatum
     * nicht vor dem Startdatum liegt und das Budget nicht negativ ist, sonst speichert die
     * Datenbank Unsinn.
     */
    @Transactional
    public Reise reiseAnlegen(Benutzer benutzer, Sprache sprache, String ziel, String land,
                              BigDecimal budget, LocalDate startdatum, LocalDate enddatum) {
        ziel = Eingabe.pflichttext(ziel, "Das Ziel");
        land = Eingabe.pflichttext(land, "Das Land");
        if (enddatum.isBefore(startdatum)) {
            throw new IllegalArgumentException("Das Enddatum liegt vor dem Startdatum.");
        }
        if (startdatum.isBefore(FRUEHESTES_DATUM) || enddatum.isAfter(SPAETESTES_DATUM)) {
            throw new IllegalArgumentException("Die Reise muss zwischen 2000 und 2100 liegen.");
        }
        if (budget.signum() < 0) {
            throw new IllegalArgumentException("Das Budget darf nicht negativ sein.");
        }
        pruefeBetragsgroesse(budget);
        Reise reise = new Reise(benutzer, sprache, ziel, budget, land, startdatum, enddatum);
        return reiseRepository.save(reise);
    }

    // Alle Reisen eines Benutzers, die naechste zuerst.
    public List<Reise> reisenVonBenutzer(Benutzer benutzer) {
        return reiseRepository.findByBenutzerOrderByStartdatumAsc(benutzer);
    }

    // Eine Reise, aber nur wenn sie dem Benutzer gehoert. Leer, wenn es sie nicht gibt oder sie
    // einem anderen Profil gehoert; der Controller macht daraus ein 404.
    public Optional<Reise> reiseFuerBenutzer(Integer reiseID, Benutzer benutzer) {
        return reiseRepository.findByReiseIDAndBenutzer(reiseID, benutzer);
    }

    // Tagesplan einer Reise, chronologisch sortiert.
    public List<Aktivitaet> tagesplan(Reise reise) {
        return aktivitaetRepository.findByReiseOrderByDatumAscUhrzeitAsc(reise);
    }

    @Transactional
    public Aktivitaet aktivitaetHinzufuegen(Reise reise, LocalDate datum, LocalTime uhrzeit, String titel) {
        titel = Eingabe.pflichttext(titel, "Der Titel");
        if (datum.isBefore(reise.getStartdatum()) || datum.isAfter(reise.getEnddatum())) {
            throw new IllegalArgumentException("Die Aktivität liegt außerhalb des Reisezeitraums.");
        }
        return aktivitaetRepository.save(new Aktivitaet(reise, datum, uhrzeit, titel));
    }

    // Alle Ausgaben einer Reise, die neueste zuerst.
    public List<Ausgabe> ausgaben(Reise reise) {
        return ausgabeRepository.findByReiseOrderByDatumDesc(reise);
    }

    @Transactional
    public Ausgabe ausgabeHinzufuegen(Reise reise, String kategorie, BigDecimal betrag) {
        kategorie = Eingabe.pflichttext(kategorie, "Die Kategorie");
        if (betrag.signum() < 0) {
            throw new IllegalArgumentException("Ein Ausgabenbetrag darf nicht negativ sein.");
        }
        pruefeBetragsgroesse(betrag);
        return ausgabeRepository.save(new Ausgabe(reise, kategorie, betrag, LocalDateTime.now()));
    }

    /**
     * Rechnet den Budgetstand aus: geplantes Budget minus Summe der Ausgaben.
     * Das ist der Wert, den die Reise-Detailansicht anzeigt.
     */
    public BudgetStand budgetStand(Reise reise) {
        BigDecimal ausgegeben = ausgabeRepository.summeBetrag(reise);
        BigDecimal verbleibend = reise.getBudget().subtract(ausgegeben);
        return new BudgetStand(reise.getBudget(), ausgegeben, verbleibend);
    }

    // Die Packliste einer Reise in der Reihenfolge, in der die Eintraege angelegt wurden.
    public List<Packliste> packliste(Reise reise) {
        return packlisteRepository.findByReiseOrderByPackeintragIDAsc(reise);
    }

    @Transactional
    public Packliste packeintragHinzufuegen(Reise reise, String bezeichnung) {
        bezeichnung = Eingabe.pflichttext(bezeichnung, "Die Bezeichnung");
        return packlisteRepository.save(new Packliste(reise, bezeichnung, false));
    }

    // Hakt einen Packlisten-Eintrag ab oder wieder an (umschalten). Der Eintrag wird innerhalb der
    // uebergebenen Reise gesucht, damit kein fremder Eintrag ueber die URL geaendert werden kann.
    @Transactional
    public void packeintragUmschalten(Reise reise, Integer packeintragID) {
        Packliste eintrag = packlisteRepository.findByPackeintragIDAndReise(packeintragID, reise)
                .orElseThrow(() -> new IllegalArgumentException("Packeintrag " + packeintragID + " gibt es in dieser Reise nicht."));
        eintrag.setErledigt(!eintrag.getErledigt());
        packlisteRepository.save(eintrag);
    }

    // Budget und Ausgaben liegen in NUMERIC(12,2)-Spalten, also hoechstens 10 Stellen vor dem
    // Komma. Gerundet wird vor dem Zaehlen, weil 9999999999,999 beim Speichern auf elf Stellen
    // aufrunden wuerde.
    private void pruefeBetragsgroesse(BigDecimal betrag) {
        // Erst an der unveraenderten Zahl pruefen. 1E500000000 ist nur eine Ziffer mit Exponent,
        // setScale schreibt die Zahl aber aus und rechnet dann minutenlang an einer halben
        // Milliarde Stellen. Dasselbe gilt in die andere Richtung fuer 1E-500000000.
        long stellenVorKomma = (long) betrag.precision() - betrag.scale();
        if (stellenVorKomma > 10) {
            throw new IllegalArgumentException("Der Betrag ist zu groß.");
        }
        if (betrag.scale() > 20) {
            throw new IllegalArgumentException("Der Betrag hat zu viele Nachkommastellen.");
        }
        BigDecimal gerundet = betrag.setScale(2, RoundingMode.HALF_UP);
        if (gerundet.precision() - gerundet.scale() > 10) {
            throw new IllegalArgumentException("Der Betrag ist zu groß.");
        }
    }
}
