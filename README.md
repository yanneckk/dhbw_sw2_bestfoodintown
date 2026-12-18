# MenuMatch - Machbarkeitsprototypen (SE2, Projekt BestFoodInTown, Gruppe 24)

Dieses Repository enthaelt die Prototypen zum Kapitel 11.6 "Machbarkeit" der Ausarbeitung *MenuMatch*.
Die Systemfaelle sind nach ihren Kommunikationsschnittstellen gruppiert:

| Prototyp | Systemfall | Schnittstellen / Technologie | Testszenarien | Code |
|----------|------------|------------------------------|---------------|------|
| Prototyp 1 | SF01 Suche & Geoabfrage | S01 REST/JSON (OpenAPI), PostgreSQL + PostGIS | T01-T06 | `src/main/java/de/dhbw/se2/menumatch/suche` |
| Prototyp 2 | SF02 Wegermittlung | S01 REST/JSON, S03 GraphHopper (self-hosted, OSM) | T07-T09 | `src/main/java/de/dhbw/se2/menumatch/weg` |
| Prototyp 3 | SF03/SF04 (+SF05) Datenpflege | S02 Weboberflaeche (Spring Security, Thymeleaf), Transaktionen PostgreSQL | T10-T16 | `src/main/java/de/dhbw/se2/menumatch/datenpflege` |

Technologien (Kapitel 11.7): Java 21 (LTS), Spring Boot 4.2, REST mit JSON und OpenAPI, PostgreSQL 16 mit PostGIS 3.4,
GraphHopper 11 mit OSM-Daten, Spring Security mit Thymeleaf.

## Voraussetzungen

- Java 21 (z.B. Eclipse Temurin 21), `java -version` muss 21 anzeigen
- Docker Desktop (bzw. Docker Engine mit Compose), muss laufen. Wird fuer PostGIS, GraphHopper und die Tests
  (Testcontainers) benoetigt
- Git. Maven muss nicht installiert sein, der Maven Wrapper laedt es selbst

## Alle Nachweise auf einmal erzeugen

Fuehrt alle Tests T01-T16 (plus Zusatzfaelle Z01-Z05) aus und fasst die Berichte in
`nachweise/ANHANG-Nachweise.md` zusammen. Die Tests starten PostGIS und GraphHopper selbst per Testcontainers,
`docker compose` ist dafuer nicht noetig.

| Linux / macOS / Git Bash | Windows PowerShell |
|--------------------------|--------------------|
| `./scripts/nachweise-erzeugen.sh` | `.\scripts\nachweise-erzeugen.ps1` |

Falls PowerShell das Skript blockiert: einmalig `Set-ExecutionPolicy -Scope Process Bypass` in derselben Sitzung.

## Schnellstart (Anwendung laufen lassen)

Linux / macOS / Git Bash:

```bash
git clone https://github.com/yanneckk/dhbw_sw2_bestfoodintown.git
cd dhbw_sw2_bestfoodintown
docker compose up -d --build      # PostGIS (5433) und GraphHopper (8989)
./mvnw spring-boot:run            # MenuMatch (8080), Flyway legt Schema und Demodaten an
```

Windows PowerShell:

```powershell
git clone https://github.com/yanneckk/dhbw_sw2_bestfoodintown.git
cd dhbw_sw2_bestfoodintown
docker compose up -d --build
.\mvnw.cmd spring-boot:run
```

- Startseite: http://localhost:8080/
- Basis-App-Simulator: http://localhost:8080/basis-app/
- Datenpflege: http://localhost:8080/datenpflege (`wirt@seegarten.example` / `menumatch`)
- OpenAPI-Beschreibung (maschinenlesbar, A02): http://localhost:8080/v3/api-docs, Swagger UI: http://localhost:8080/swagger-ui.html

### Hinweise fuer Windows

- PostGIS aus Docker Compose ist auf Host-Port **5433** gemappt, damit es nicht mit einer lokal installierten
  PostgreSQL-Instanz auf Port 5432 kollidiert (sonst Fehler "Passwort-Authentifizierung fuer Benutzer menumatch
  fehlgeschlagen"). Eigener Port: Umgebungsvariable `MENUMATCH_DB_URL` setzen.
- In PowerShell immer `.\mvnw.cmd` statt `./mvnw` verwenden und Maven-Parameter mit Punkt in Anfuehrungszeichen setzen,
  z.B. `.\mvnw.cmd test "-Dtest=Prototyp1SucheTest"`.
- Fuer jedes Bash-Skript unter `scripts/` gibt es eine PowerShell-Variante (`.ps1`).
- Testcontainers verbindet sich unter Windows automatisch mit `npipe:////./pipe/dockerDesktopLinuxEngine`
  (Maven-Profil `windows-docker-desktop` in der `pom.xml`). Damit wird der Fehler
  "Could not find a valid Docker environment" mit aktuellen Docker-Desktop-Versionen vermieden. Bei abweichender
  Docker-Installation laesst sich der Pfad ueberschreiben:
  `.\mvnw.cmd test "-Dtestcontainers.docker.host=npipe:////./pipe/docker_engine"`
  (den passenden Wert zeigt `docker context inspect --format "{{.Endpoints.docker.Host}}"`).

## Prototyp 1 - SF01 Suche und Geoabfrage

Die Basis-App sendet Standort, Blickrichtung und Suchfilter per `POST /api/v1/suche`. MenuMatch sucht mit einer einzigen
PostGIS-Abfrage alle aktiven Restaurants innerhalb von 500 m, deren Richtung (Azimut) hoechstens 45 Grad von der
Blickrichtung abweicht (`suche/GeoAbfrage.java`). Danach werden die Essensangebote der aktuellen Speisekarte nach den
Filterregeln aus Kapitel 7.3 geprueft (`suche/FilterPruefung.java`) und fehlende Preise bzw. unvollstaendige
Allergenangaben als Hinweis markiert.

```bash
# Automatisierte Tests T01-T06 (startet eigene PostGIS-Instanz per Testcontainers)
./mvnw test -Dtest=Prototyp1SucheTest          # PowerShell: .\mvnw.cmd test "-Dtest=Prototyp1SucheTest"
# -> Nachweis: nachweise/Prototyp1SucheTest.md (Tabelle + JSON-Antworten + Messwerte Lasttest)

# Manuelle Vorfuehrung gegen die laufende Anwendung (Schnellstart vorher ausfuehren)
./scripts/demo-prototyp1.sh                     # PowerShell: .\scripts\demo-prototyp1.ps1
```

Beispielanfrage:

```bash
curl -s -X POST http://localhost:8080/api/v1/suche -H 'Content-Type: application/json' -d '{
  "standort": {"breite": 47.6550, "laenge": 9.4800},
  "blickrichtung": 0,
  "filter": {"ernaehrungsart": "vegan", "preis_max": 10, "allergien": ["erdnuesse"], "vorlieben": [], "abneigungen": []}
}'
```

## Prototyp 2 - SF02 Wegermittlung mit GraphHopper

Die Basis-App sendet Startstandort, Restaurant-Kennung und Wegart per `POST /api/v1/weg`. MenuMatch holt den Zielstandort
aus der eigenen Datenbank (nur aktive Restaurants) und fragt ueber das Adapter-Muster (`weg/KartendienstSchnittstelle.java`,
`weg/GraphHopperAdapter.java`) den selbst gehosteten GraphHopper-Server an. Eine Instanz liefert Laufwege (Profil `foot`)
und Fahrwege (Profil `car`). Standortdaten verlassen dabei die eigenen Server nicht (A03).
Liegt der Start mehr als 300 m vom Wegenetz entfernt (z.B. auf einem Feld oder dem See), gilt das als `kein_weg_gefunden`.

```bash
# Automatisierte Tests T07-T09 (baut das GraphHopper-Image und startet PostGIS + GraphHopper per Testcontainers)
./mvnw test -Dtest=Prototyp2WegTest            # PowerShell: .\mvnw.cmd test "-Dtest=Prototyp2WegTest"
# -> Nachweis: nachweise/Prototyp2WegTest.md

# Manuelle Vorfuehrung gegen die laufende Anwendung (Schnellstart vorher ausfuehren)
./scripts/demo-prototyp2.sh                     # PowerShell: .\scripts\demo-prototyp2.ps1

# GraphHopper direkt abfragen (zeigt die Kartendienst-Schnittstelle S03 ohne MenuMatch)
curl "http://localhost:8989/route?point=47.6550,9.4800&point=47.65733,9.482&profile=foot&points_encoded=false"
```

Standardmaessig nutzt GraphHopper das synthetische Strassennetz `data/osm/testnetz-friedrichshafen.osm`
(erzeugt mit `scripts/erzeuge_testnetz.py`, jede zweite Nord-Sued-Strasse ist eine Fussgaengerzone, damit sich Lauf- und
Fahrweg unterscheiden). Fuer echte OpenStreetMap-Daten der Innenstadt Friedrichshafen:

```bash
./scripts/osm-herunterladen.sh      # PowerShell: .\scripts\osm-herunterladen.ps1; laedt die Daten ueber die Overpass API und startet GraphHopper neu
./scripts/demo-prototyp2.sh
```

## Prototyp 3 - SF03/SF04 (+SF05) Datenpflege

Gastronomen melden sich ueber eine serverseitig gerenderte Weboberflaeche (Thymeleaf) mit E-Mail und Passwort an
(Spring Security, BCrypt, CSRF-Schutz). Der Dialogablauf entspricht Abbildung 9: Anmeldung -> Restaurant-Uebersicht ->
Restaurant anlegen (SF03) / bearbeiten (SF04) -> Schliessung bestaetigen. Die Pruefung der Angaben (SF05) liegt zentral in
`datenpflege/AngabenPruefung.java`. Jede Speicherung laeuft in genau einer Datenbanktransaktion
(`datenpflege/DatenpflegeService.java`): bei fehlenden oder ungueltigen Pflichtangaben wird nichts gespeichert, jede
Aenderung erzeugt eine neue Speisekartenversion und gleichzeitige Bearbeitungen werden per Optimistic Locking erkannt.

```bash
# Automatisierte Tests T10-T16 plus Anmeldung, Zugriffsschutz und Mehrbenutzerbetrieb (Z03-Z05)
./mvnw test -Dtest=Prototyp3DatenpflegeTest    # PowerShell: .\mvnw.cmd test "-Dtest=Prototyp3DatenpflegeTest"
# -> Nachweis: nachweise/Prototyp3DatenpflegeTest.md
```

Manuelle Vorfuehrung im Browser (Schnellstart vorher ausfuehren):

1. http://localhost:8080/datenpflege oeffnen und mit `wirt@seegarten.example` / `menumatch` anmelden
   (zweiter Gastronom: `koch@hafenkiste.example` / `menumatch`)
2. **T10** "Neues Restaurant anlegen", z.B. Breite `47.6560`, Laenge `9.4810`, Oeffnungszeiten `Mo-So 11:00-22:00`,
   ein Gericht mit Ernaehrungsart. Danach `./scripts/demo-prototyp1.sh` bzw. eine Suche mit Blickrichtung 30 Grad: das
   Restaurant ist sofort auffindbar
3. **T11** Restaurant mit Name `Seegarten Veggie` und Adresse `Karlstrasse 10, 88045 Friedrichshafen` anlegen -> Hinweis
4. **T12** Oeffnungszeiten leer lassen -> Korrekturhinweis, nichts gespeichert
5. **T13** Bestehendes Restaurant bearbeiten, Preis aendern und ein Gericht ohne Preis ergaenzen -> neue Version, Hinweis
6. **T14 / T16** Preis `0` bzw. `-3.50` eintragen -> Korrekturhinweis, alter Stand bleibt
7. **T15** "Dauerhaft schliessen" und bestaetigen -> Restaurant erscheint nicht mehr in der Suche

Datenbankstand pruefen:

```bash
docker exec -it menumatch-postgis psql -U menumatch -d menumatch \
  -c "SELECT r.name, r.status, s.version, s.aktuell FROM restaurant r JOIN speisekarte s ON s.restaurant_id = r.id ORDER BY r.name, s.version;"
```

## Zusatz: Basis-App-Simulator

http://localhost:8080/basis-app/ simuliert die Basis-App des Auftraggebers. Die Seite nutzt ausschliesslich die
Schnittstelle S01 (`POST /api/v1/suche`, `POST /api/v1/weg`) mit reinem HTTP und JSON, ohne Zusatzbibliothek (A01).
Standort und Blickrichtung werden per Eingabefeld bzw. Schieberegler gesetzt ("Kompass aktiv" abwaehlen = T04),
die Treffer erscheinen in einer vereinfachten Blickfeld-Ansicht (Kegel +-45 Grad, Ringe bis 500 m). Pro Treffer kann
ein Lauf- oder Fahrweg abgefragt und als Verlauf gezeichnet werden. Unter "Letzte Anfrage und Antwort" steht das
JSON fuer Screenshots. Testszenarien lassen sich direkt verlinken, z.B. http://localhost:8080/basis-app/?szenario=T01
(T01 bis T05).

## Demodaten (Pilotregion Friedrichshafen)

Suchposition fuer alle Testfaelle: 47.6550 / 9.4800.

| Restaurant | Lage relativ zur Suchposition | Status | Zweck |
|------------|-------------------------------|--------|-------|
| Seegarten Veggie | 200 m, 0 Grad | aktiv | T01 |
| Zeppelin Grill | 300 m, 30 Grad | aktiv | T01 (Hinweise: Preis fehlt, Allergene unvollstaendig) |
| Hafenkiste | 200 m, 180 Grad | aktiv | T02, T05 |
| Thai am See | 300 m, 170 Grad | aktiv | T02, T05 |
| Weit Weg Wirtschaft | 800 m, 0 Grad | aktiv | ausserhalb der Reichweite |
| Geschlossenes Bistro | 150 m, 0 Grad | geschlossen | nicht in der Suche, T09 |

## KI-Kennzeichnung

Der Programmcode dieser Prototypen wurde mit KI-Unterstuetzung (Claude, Anthropic) erstellt. Dies ist laut
Aufgabenstellung ausschliesslich fuer Prototypen zur Pruefung der technischen Machbarkeit erlaubt. Die Prototypen wurden
lokal ausgefuehrt und gegen die Testszenarien T01-T16 aus Kapitel 11.5 geprueft.
