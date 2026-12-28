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

/**
 * Geschaeftslogik rund um eine Reise: anlegen, aendern und loeschen, den Tagesplan liefern und
 * den Budgetstand ausrechnen. Die Logik liegt bewusst hier und nicht im Controller, damit sie
 * ohne Browser getestet werden kann und die Oberflaeche austauschbar bleibt (siehe
 * Schichtenarchitektur).
 */
@Service
public class ReiseService {

    // Ein vertipptes Jahr (0027 statt 2027) soll nicht als 2000 Jahre lange Reise in der Datenbank
    // landen.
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
        budget = pruefeZeitraumUndBudget(startdatum, enddatum, budget);
        Reise reise = new Reise(benutzer, sprache, ziel, budget, land, startdatum, enddatum);
        return reiseRepository.save(reise);
    }

    /**
     * Aendert eine Reise. Es gelten dieselben Pruefungen wie beim Anlegen. Dazu darf keine
     * Aktivitaet aus dem Tagesplan fallen: wer die Reise kuerzt oder verschiebt, muss die
     * betroffenen Aktivitaeten vorher loeschen. Geprueft wird alles, bevor die Reise angefasst wird.
     */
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

    // Loescht eine Reise mit Tagesplan, Ausgaben und Packliste. Die Entities kennen keine Kaskade
    // von der Reise zu ihren Eintraegen, und deren Fremdschluessel ist Pflicht. Deshalb muessen
    // die Eintraege hier zuerst weg, sonst lehnt die Datenbank das Loeschen der Reise ab.
    @Transactional
    public void reiseLoeschen(Reise reise) {
        aktivitaetRepository.deleteByReise(reise);
        ausgabeRepository.deleteByReise(reise);
        packlisteRepository.deleteByReise(reise);
        reiseRepository.delete(reise);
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
            throw new EingabeFehler("Die Aktivität liegt außerhalb des Reisezeitraums.");
        }
        return aktivitaetRepository.save(new Aktivitaet(reise, datum, uhrzeit, titel));
    }

    // Loescht eine Aktivitaet aus dem Tagesplan. Gesucht wird sie wie der Packeintrag innerhalb
    // der uebergebenen Reise.
    @Transactional
    public void aktivitaetLoeschen(Reise reise, Integer aktivitaetID) {
        Aktivitaet aktivitaet = aktivitaetRepository.findByAktivitaetIDAndReise(aktivitaetID, reise)
                .orElseThrow(() -> new IllegalArgumentException("Aktivität " + aktivitaetID + " gibt es in dieser Reise nicht."));
        aktivitaetRepository.delete(aktivitaet);
    }

    // Alle Ausgaben einer Reise, die neueste zuerst.
    public List<Ausgabe> ausgaben(Reise reise) {
        return ausgabeRepository.findByReiseOrderByDatumDesc(reise);
    }

    @Transactional
    public Ausgabe ausgabeHinzufuegen(Reise reise, String kategorie, BigDecimal betrag) {
        kategorie = Eingabe.pflichttext(kategorie, "Die Kategorie");
        betrag = pruefeAusgabenbetrag(betrag);
        return ausgabeRepository.save(new Ausgabe(reise, kategorie, betrag, LocalDateTime.now(uhr)));
    }

    // Eine Ausgabe, aber nur innerhalb der uebergebenen Reise. Leer, wenn es sie nicht gibt oder
    // sie zu einer anderen Reise gehoert; der Controller macht daraus ein 404.
    public Optional<Ausgabe> ausgabeFuerReise(Integer ausgabeID, Reise reise) {
        return ausgabeRepository.findByAusgabeIDAndReise(ausgabeID, reise);
    }

    // Aendert Kategorie und Betrag einer Ausgabe. Das Datum bleibt stehen: es haelt fest, wann die
    // Ausgabe eingetragen wurde, und danach ist die Liste sortiert.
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

    // Setzt einen Packlisten-Eintrag auf erledigt oder offen. Der gewuenschte Zustand kommt mit,
    // statt hier umzuschalten: ein doppeltes Antippen oder ein erneut gesendetes Formular dreht
    // den Haken sonst wieder zurueck. Der Eintrag wird innerhalb der uebergebenen Reise gesucht,
    // damit kein fremder Eintrag ueber die URL geaendert werden kann.
    // Ohne save: der Eintrag wird in dieser Transaktion geladen, die Aenderung geht beim Abschluss
    // von selbst in die Datenbank.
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

    // Was fuer eine neue und fuer eine geaenderte Reise gleichermassen gilt. Zurueck kommt das
    // gerundete Budget.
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

    // Budget und Ausgaben liegen in NUMERIC(12,2)-Spalten, also hoechstens 10 Stellen vor dem
    // Komma. Gezaehlt wird am Ende am gerundeten Betrag, weil 9999999999,999 beim Speichern auf
    // elf Stellen aufrunden wuerde. Zurueck kommt der gerundete Betrag, damit genau der gespeichert wird,
    // der geprueft wurde, und nicht erst die Datenbank die dritte Nachkommastelle abschneidet.
    private BigDecimal pruefeBetragsgroesse(BigDecimal betrag) {
        // Davor eine grobe Pruefung an der unveraenderten Zahl. 1E500000000 ist nur eine Ziffer mit Exponent,
        // setScale schreibt die Zahl aber aus und rechnet dann minutenlang an einer halben
        // Milliarde Stellen. Dasselbe gilt in die andere Richtung fuer 1E-500000000.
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
