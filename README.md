# Studienarbeit - Offlinefähiges Reise- und Sprachlern-Dashboard

DHBW Mannheim, Studiengang Informatik. Große Studienarbeit, 5. und 6. Semester (2026/27).

## Worum geht es
Ein lokal auf einem Raspberry Pi betriebenes, offlinefähiges Dashboard, das Reiseplanung und Sprachenlernen in einer Webanwendung verbindet. Konzeption, prototypische Umsetzung und Evaluation. Exemplarische Zielregionen: Russland, Japan, Korea.

## Team
- Michael Kurz
- Schayan Goudarzi
- Betreuer: Jürgen Schultheis (Kontakt über Discord)

Aufgabenteilung:
- Michael: Umfrage, Systemarchitektur, Backend (Controller, Services, Repositories), Geschäftslogik, Tests, Security
- Schayan: Frontend (Thymeleaf + Bootstrap), Datenmodell und Datenbankanbindung (Entities), Raspberry-Pi-Einrichtung, Deployment, Usability-Tests
- Gemeinsam: Konzept, Marktanalyse, Wireframes, Evaluation, Dokumentation

## Tech-Stack
- Backend: Java + Spring Boot
- Frontend: Thymeleaf + Bootstrap
- Datenbank: H2 (dateibasiert, lokal persistent)
- Betrieb: Raspberry Pi als lokaler Webserver im WLAN, offline

## Starten
- Voraussetzungen: JDK 21 und Maven.
- Aus dem Projektordner: `mvn spring-boot:run`
- Oder als Jar: `mvn package`, danach `java -jar target/reisedashboard-0.0.1-SNAPSHOT.jar`
- Im Browser: `http://localhost:8080`, von anderen Geräten im selben Netz über die Adresse des Rechners mit Port 8080.
- Die Datenbank liegt im Ordner `data` relativ zum Startordner. Wer aus einem anderen Ordner startet, bekommt eine neue Datenbank mit den Startdaten.
- Für den Betrieb auf dem Pi den Ordner fest vorgeben, dann spielt der Startordner keine Rolle: `java -jar target/reisedashboard-0.0.1-SNAPSHOT.jar --reisedashboard.datenordner=/home/pi/reisedashboard/data` (absoluter Pfad). Dasselbe geht über die Umgebungsvariable `REISEDASHBOARD_DATENORDNER`.

## Struktur
- `/docs/recherche` - Marktanalyse, Literaturrecherche, Anforderungen
- `/docs/konzept` - Use Cases, Architektur, Datenmodell, Wireframes
- `/docs/bericht` - der Bericht (`main.tex` als Quelle, `Studienarbeit.pdf` als aktueller Stand)
- `/src` - Spring-Boot-Anwendung

## Arbeitsweise
- Zwei Branches: `dev` (da wird gearbeitet) und `main` (geprüfter Stand, da liest der Betreuer).
- Code geht direkt auf `dev`. Vor dem Push `git pull`, dann `mvn test`, dann pushen. Ist ein Stand fertig und getestet, geht er als Pull Request von `dev` nach `main`.
- Der Bericht liegt direkt auf `main`. Overleaf hat für unsere Größe nicht mehr gereicht (Compile-Timeout im Free-Plan), deshalb wird lokal mit `latexmk -pdf main.tex` gebaut (MiKTeX oder TeX Live, biber muss dabei sein).
- Pro Funktion steht erst die Logik mit Tests (Michael), dann kommt die Oberfläche dazu (Schayan).
- Bootstrap und Icons kommen als WebJars aus dem Jar, kein CDN, weil die App offline auf dem Pi läuft.

## Fortschritt
- [x] Umfrage (12 Antworten) + Anforderungen
- [x] Use Cases
- [x] Konzeption (Architektur, Datenmodell, Wireframes)
- [ ] Implementierung - aktuell
- [ ] Test / Evaluation
