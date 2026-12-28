# Literaturrecherche

Quellen für das Grundlagen-Kapitel, nach fünf Themen sortiert. Startliste, noch nicht final. Wo möglich die Primärquelle nehmen (z.B. Nielsen oder die ISO-Normen direkt). Ziel etwa 15-30 Quellen.

## 1. Reiseplanung und digitale Features
Wie Nutzer Reisen digital vorbereiten, welche Geräte, welche Funktionen (Buchung, Routen, Packlisten).
- Bitkom (2019): Bürger nutzen im Schnitt 4 Reise-Apps. https://www.bitkom.org/Presse/Presseinformation/Buerger-nutzen-im-Schnitt-4-Reise-Apps-fuer-ihre-Urlaubsplanung
- FUR (2026): Reiseanalyse 2026, erste Ergebnisse (Reiseintensität 80,5 %, Auslandsanteil 78 %). https://reiseanalyse.de/wp-content/uploads/2026/02/RA2026_Erste_Ergebnisse_Broschuere_DE.pdf
- Bundesnetzagentur (2023): Sorgenfreies Roaming in den Sommerferien (außerhalb der EU keine Inlandspreise). https://www.bundesnetzagentur.de/SharedDocs/Pressemitteilungen/DE/2023/20230620_Roaming.html
- Verbraucherzentrale NRW: Roaming in der EU, keine Aufschläge mit Ausnahmen. https://www.verbraucherzentrale.nrw/roaming
- Falcón & Arias (2024): Instrumental and Integrative Motivation in University Students, Revista Scientific 9(34). Reisewunsch als stärkstes praktisches Lernmotiv. https://doi.org/10.29394/Scientific.issn.2542-2987.2024.9.34.1.22-40
- Think with Google: Das Smartphone bei der Reiseplanung. https://www.thinkwithgoogle.com/_qs/documents/4031/859d3_Das_Smartphone_spielt_bei_der_Reiseplanung_eine_immer_wichtigere_Rolle.pdf
- Welt: Reise-Apps, diese Tools machen den Trip stressfrei. https://www.welt.de/reise/article6aa4ef8254c3cd4441e24bf0/reise-apps-diese-tools-machen-den-trip-stressfrei-und-digital.html
- NZZ Bellevue: 8 Reise-Apps für die Ferienplanung. https://bellevue.nzz.ch/reisen-entdecken/ausfluege/8-reise-apps-welche-die-ferien-planung-vereinfachen-ld.1884277

## 2. Sprachenlernen und Spaced Repetition
Warum man vergisst und wie wachsende Wiederholungs-Intervalle Vokabeln im Langzeitgedächtnis verankern.
- Ebbinghaus (1885): Über das Gedächtnis (Vergessenskurve). Klassiker, Buch/Primärquelle.
- Leitner (1973): 5-Fächer-Kartensystem (analoge Grundlage von SRS). Buch.
- StudySmarter: Spaced Repetition. https://www.studysmarter.de/schule/psychologie/forschung-der-gedaechtnis/spaced-repetition/
- PFH Blog: Spaced Repetition Lernmethode. https://www.pfh.de/blog/spaced-repetition-lernmethode

## 3. Softwarequalität und Usability
Grundlage für die Vergleichskriterien und die spätere Usability-Bewertung.
- ISO/IEC 25010:2023 (Produktqualitätsmodell für Software). Norm, über die DHBW-Bibliothek / Beuth beziehen.
- ISO 9241-11:2018 (Gebrauchstauglichkeit: Definitionen und Konzepte). Norm, über die DHBW-Bibliothek / Beuth beziehen.
- Nielsen (NN/g): Usability 101. https://www.nngroup.com/articles/usability-101-introduction-to-usability/
- Nielsen (NN/g): 10 Usability Heuristics. https://www.nngroup.com/articles/ten-usability-heuristics/
- Beispiel-Abschlussarbeit zur heuristischen Evaluation (OPUS HAW). https://opus4.kobv.de/opus4-haw/files/3468/I001143453Abschlussarbeit.pdf

## 4. Offlinefähige Web-Apps (PWA)
Hintergrund zum Thema offline.
- Liebel, Christian: Progressive Web Apps, Das Praxisbuch (Rheinwerk). https://www.rheinwerk-verlag.de/progressive-web-apps-das-praxisbuch/
- HAW Hamburg: Bachelorarbeit Progressive Web Apps. https://reposit.haw-hamburg.de/bitstream/20.500.12738/16076/1/BA_Progressive_Web_Apps.pdf
- HS Düsseldorf: Bachelorarbeit PWA (Libront). https://opus4.kobv.de/opus4-hs-duesseldorf/files/1639/Bachelorarbeit+_Libront.pdf

## 5. Methoden der Anforderungsermittlung (Umfragen und Interviews)
Systematische Erhebung von Anforderungen: Interviews, Leitfaden, Fragebogen-Design, Verzerrungen vermeiden.
- Herrmann, Andrea (2022): Grundlagen der Anforderungsanalyse (Springer). https://www.springerprofessional.de/grundlagen-der-anforderungsanalyse/20346584
- UZH (Glinz): Anforderungsermittlung, Kapitel 4. https://files.ifi.uzh.ch/rerg/amadeus/teaching/courses/re_I_hs10/Kapitel_04_AnfErm.pdf
- Uni Leipzig: Methodenportal Befragung. https://home.uni-leipzig.de/methodenportal/befragung/
- KIT: Anforderungsmanagement. https://publikationen.bibliothek.kit.edu/1000028693/2225737
- Dresing & Pehl: Praxisbuch Interview, Transkription und Analyse. Buch.

## Im Bericht bereits verwendet (Stand 28.12.2026, 101 Quellen)
Zitierweise: IEEE (numerisch, biblatex/biber), Bib liegt in `docs/bericht/main.tex`. Volltexte der Normen und der Springer-Kapitel liegen nicht im Repo (Lizenz), nur bei uns lokal. Alle DOIs über Crossref, alle URLs per Abruf geprüft.

Normen und Standards
- ISO/IEC 25010:2023 und DIN EN ISO 9241-11:2018, beide über Nautos (DHBW-Bibliothek) als Volltext.
- ISO 9:1995 (Transliteration Kyrillisch). RFC 9110 (HTTP), RFC 6265 (Cookies), RFC 6762 (mDNS). OMG UML 2.5.1.
- W3C Service Workers (Candidate Recommendation Draft vom 11.12.2026), Abschn. 6.1: Service Worker nur in sicheren Kontexten, also HTTPS.
- DSGVO, Verordnung (EU) 2016/679 (EUR-Lex), Art. 5 Datenminimierung.

Bücher und Buchkapitel
- Herrmann (2022): Grundlagen der Anforderungsanalyse, Springer Vieweg, Kap. 1, 5, 9 (SpringerLink).
- Döring/Bortz (2016): Forschungsmethoden und Evaluation, 5. Aufl., Springer, Kap. 9 Stichprobenziehung (SpringerLink).
- Wexler/Shaffer/Cotgreave (2017): The Big Book of Dashboards, Wiley (O'Reilly Learning, Einleitung gelesen). Dashboard-Definition.
- Few (2006): Information Dashboard Design, O'Reilly. Engere Dashboard-Definition, S. 34 (gelesen über die Leihbibliothek von archive.org, print auch in der DHBW-Bib).
- Ebbinghaus (1885): Über das Gedächtnis, Volltext auf archive.org.
- Leitner (1999): So lernt man lernen, 27. Aufl., Weltbild-Lizenzausgabe der Herder-Erstauflage 1972. Lernkartei S. 64, Regel für die fünf Fächer S. 71 (gelesen über die Leihbibliothek von archive.org).
- Ater (2017): Building Progressive Web Apps, O'Reilly (O'Reilly Learning, Kap. 2 gelesen). Service Worker, HTTPS-Pflicht. Ersetzt Liebel (2019), der nur print verfügbar ist.
- Brooke (1996): SUS, A Quick and Dirty Usability Scale, in Usability Evaluation in Industry, Taylor & Francis.
- Painter-Wakefield (2023): A Practical Introduction to Databases, Version 0.1.2, Runestone Academy (frei verfügbares Lehrbuch, CC BY-SA). Krähenfußnotation Abschn. 2.4.1, Abbildung auf Tabellen Abschn. 2.3. Bei Gelegenheit gegen ein Verlagslehrbuch tauschen.

Zeitschriften und Konferenzen
- Falcón/Arias (2024): Instrumental and Integrative Motivation in University Students, Revista Scientific 9(34).
- Cepeda et al. (2006): Distributed practice in verbal recall tasks, Psychological Bulletin 132(3). Meta-Analyse zum verteilten Lernen.
- Karpicke/Roediger (2008): The Critical Importance of Retrieval for Learning, Science 319(5865). Abrufen schlägt Wiederlesen.
- Nielsen/Molich (1990): Heuristic evaluation of user interfaces, CHI '90. Nielsen/Landauer (1993): A mathematical model of the finding of usability problems, CHI '93 (warum 5 Testnutzer).
- Bangor/Kortum/Miller (2008): An Empirical Evaluation of the SUS, Int. J. Human-Computer Interaction 24(6). Vergleichswerte.
- Bangor/Kortum/Miller (2009): Determining What Individual SUS Scores Mean, Journal of Usability Studies 4(3), S. 114-123. Adjektivskala von "Worst Imaginable" bis "Best Imaginable", Mittelwerte je Stufe S. 118 (Verlags-PDF, gelesen über die Wayback Machine, die Verlagsseite liefert es nicht mehr aus).
- Bishop/Herron (2015): Use and Misuse of the Likert Item Responses and Other Ordinal Measures, Int. J. Exercise Science 8(3). Likert-Stufen sind ordinal.
- Mircioiu/Atkinson (2017): A Comparison of Parametric and Non-Parametric Methods Applied to a Likert Scale, Pharmacy 5(2), Artikel 26. Mittelwerte führen bei genug Antworten zu denselben Aussagen.
- Chen (1976): The entity-relationship model, ACM TODS 1(1). Likert (1932): A Technique for the Measurement of Attitudes, Archives of Psychology 140.

Berichte und Behörden
- FUR Reiseanalyse 2026 (Erste Ergebnisse), Bundesnetzagentur (Roaming 2023), Verbraucherzentrale NRW (Roaming).
- Council of Europe (2020): CEFR Companion Volume (Sprachniveaus A1/A2).
- Library of Congress: ALA-LC Romanization Tables Japanese. National Institute of Korean Language: Romanization of Korean.

Offizielle Dokumentation (für Technik-Fakten)
- Spring Boot Reference, Spring Framework Reference (Web MVC, Stereotypes), Thymeleaf, Bootstrap 5.3, WebJars, H2, Jakarta Persistence 3.2, Hibernate ORM, OpenJDK 21, Maven, Git, Raspberry Pi 5 (Produktseite, Remote-Access-Doku, Raspberry Pi OS), MDN (PWA), Nielsen/NN/g (10 Heuristiken, 5 Users).
- Grundlagen für Test, Architektur und Sicherheit (24.12.2026, alle frei als Volltext gelesen): ISTQB Certified Tester Foundation Level, Lehrplan 4.0.2 deutsch (Verifizierung/Validierung Abschn. 1.1, Teststufen Abschn. 2.2.1); Bachmann u. a. (2000), SEI-Report CMU/SEI-2000-SR-004 zu Schichten; iSAQB-Glossar (MVC); BSI-Standard 200-2 (Risikoanalyse Abschn. 8.5); IT-Grundschutz-Kompendium Edition 2023 (Bausteine CON.8, CON.10, Glossar).
- Für Kapitel 5 und 6 dazugekommen (22.12.2026): Spring Security (CSRF), Spring Data JPA (Query Methods), Spring Framework (Flash Attributes, MockMvc, Transaktionen im Test), Spring Boot (Testing), JUnit User Guide 6.0.3, GitHub Docs (Dependabot alerts), OWASP Top 10:2025 (A01 Broken Access Control, A03 Software Supply Chain Failures), OWASP (CSRF).
- Fundstellen am Original nachgetragen (28.12.2026): Karpicke/Roediger S. 967-968, Nielsen/Molich S. 249 und 255, Likert S. 14-15, Chen S. 10-12, Bishop/Herron (Abschnitte, Seitenzahl am paginierten PDF noch offen), RFC 9110, RFC 6265 und RFC 6762 mit Abschnitten, Thymeleaf-Doku und Jakarta Persistence 3.2 (Spezifikationsdokument) mit Abschnitten. Nielsen/Landauer 1993 am PDF von ACM gelesen (S. 208 Modell, S. 212 Zahl der Testpersonen). Noch ohne geprüfte Seite, weil der Volltext nicht frei zugänglich war: Bangor et al. 2008 und Döring/Bortz 2016 (über die Hochschullizenz), Brooke 1996, Ater 2017 und Wexler et al. 2017 (am Buch; Brooke inhaltlich am Manuskript bestätigt).
- Nachgeschlagen und ergänzt (28.12.2026): Kurslisten für Deutschsprachige von LingoDeer (Russisch, Japanisch, Koreanisch) und Duolingo (Japanisch, Koreanisch, kein Russisch); für Englischsprachige führen beide alle drei. LingoDeer-Jahrespreis 95,99 USD ist ein Aktionspreis, regulär 159,99 USD. Spring-Boot-Zitate auf die Unterseiten der Version 4.1 gelegt (Servlet Web Applications, SQL Databases, Build Systems). Unicode 18.0.0, Kapitel 18 (Hiragana/Katakana 18.4, Hangul-Silbenblöcke 18.6.5). 33 Buchstaben: Lopatin (Hrsg.), Pravila russkoj orfografii i punktuacii, 2006, S. 11 (im Unicode-Standard steht keine Buchstabenzahl). NISTIR 7742, Abschn. 3.9 (Erfolgsquote, Bearbeitungszeit). OWASP Session Management Cheat Sheet. UML 2.5.1, Abschn. 18.1.3.1, S. 640 (Vor- und Nachbedingungen, natürliche Sprache; eine Schablone mit "Ablauf" gibt die Spezifikation nicht vor).
- Weiter offen: Döring/Bortz Kap. 9 (Springer am 28.12. zweimal HTTP 503), ISO 9241-11 auf obp.iso.org (Bot-Prüfung, nicht gelesen).
- Für 7.4 dazugekommen (28.12.2026): Raspberry Pi 5 Product Brief (Stand November 2026, Listenpreis 4 GB: 110 USD), Beitrag des Herstellers zur Leistungsaufnahme vom 11.12.2026 (Leerlauf 3,1 W, Last 10,1 W mit Active Cooler; gemessen mit Bildschirm, Tastatur und Maus), vier Produktseiten von BerryBase mit den Preisen vom 28.12.2026 (Pi 5 4 GB 127,90 EUR, Netzteil 12,40 EUR, Active Cooler 5,90 EUR, SanDisk Ultra 32 GB 20,20 EUR). Der Hersteller nennt für Netzteil und Kühler heute keinen eigenen Preis.
- Für 5.4 nachgeschlagen (28.12.2026): CON.10.A8 heißt "Umfassende Eingabevalidierung und Ausgabekodierung", CON.10.A14 "Sichere HTTP-Konfiguration bei Webanwendungen" (Baustein CON.10, Edition 2023). Thymeleaf-Tutorial 3.1, Abschnitt 3.2 "More on texts and variables", Unterabschnitt "Unescaped Text".
- Für 5.4 dazugekommen (28.12.2026): Spring Security Reference, Seite "Cross Site Request Forgery (CSRF)" unter Features, Abschnitt "SameSite Attribute" (Cookie-Attribut als zusätzliche Schutzschicht, nicht als alleiniger Schutz).
- Agile Business Consortium: What is MoSCoW Prioritization? (DSDM-Seite mit den vier Klassen, ersetzt Clegg/Barker 1994, das nur per Fernleihe zu bekommen war).

Marktanalyse
- Preis- und App-Store-Seiten von Wanderlog, TripIt, Anki, LingoDeer, AdventureLog (siehe marktanalyse.md).

## Offen
- Alle Quellen im Original gelesen (Stand 22.12.2026). Few und Leitner über archive.org, MoSCoW über die DSDM-Seite statt Clegg/Barker.
- Seitenangaben bei FUR 2026, Falcón/Arias, Ebbinghaus, CEFR, OMG UML und Cepeda et al. sind am Original nachgetragen (24.12.2026). Cepeda et al. gelesen in der Verlagsfassung auf der Seite des Erstautors, Ebbinghaus am Scan der Ausgabe von 1885.
- Für Softwaretest, Architektur und IT-Sicherheit stehen jetzt Lehrplan, SEI-Report und BSI-Standards als Grundlage. Ein gedrucktes Lehrbuch aus der Bibliothek wäre zusätzlich möglich, nötig ist es nicht mehr.
- Blog-Quellen aus der Startliste oben werden nicht verwendet. Weitere Fachartikel kommen mit Kapitel 7 (Usability-Test) dazu.
