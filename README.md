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

- Java 21 (z.B. Eclipse Temurin 21)
- Docker Desktop (bzw. Docker Engine mit Compose) - wird fuer PostGIS, GraphHopper und die Tests (Testcontainers) benoetigt
- Git. Maven muss nicht installiert sein, der Maven Wrapper (`./mvnw` bzw. `mvnw.cmd` unter Windows) laedt es selbst.

Unter Windows die Befehle in Git Bash ausfuehren oder `./mvnw` durch `mvnw.cmd` ersetzen.

## Schnellstart

```bash
git clone https://github.com/yanneckk/dhbw_sw2_bestfoodintown.git
cd dhbw_sw2_bestfoodintown

# 1. Infrastruktur starten: PostGIS (Port 5432) und GraphHopper (Port 8989)
docker compose up -d --build

# 2. MenuMatch starten (Port 8080), Flyway legt Schema und Demodaten an
./mvnw spring-boot:run
```

- OpenAPI-Beschreibung (maschinenlesbar, A02): http://localhost:8080/v3/api-docs
- Swagger UI: http://localhost:8080/swagger-ui.html

## Prototyp 1 - SF01 Suche und Geoabfrage

Die Basis-App sendet Standort, Blickrichtung und Suchfilter per `POST /api/v1/suche`. MenuMatch sucht mit einer einzigen
PostGIS-Abfrage alle aktiven Restaurants innerhalb von 500 m, deren Richtung (Azimut) hoechstens 45 Grad von der
Blickrichtung abweicht (`suche/GeoAbfrage.java`). Danach werden die Essensangebote der aktuellen Speisekarte nach den
Filterregeln aus Kapitel 7.3 geprueft (`suche/FilterPruefung.java`) und fehlende Preise bzw. unvollstaendige
Allergenangaben als Hinweis markiert.

```bash
# Automatisierte Tests T01-T06 (startet eigene PostGIS-Instanz per Testcontainers)
./mvnw test -Dtest=Prototyp1SucheTest
# -> Nachweis: nachweise/Prototyp1SucheTest.md (Tabelle + JSON-Antworten + Messwerte Lasttest)

# Manuelle Vorfuehrung gegen die laufende Anwendung (Schnellstart vorher ausfuehren)
./scripts/demo-prototyp1.sh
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
./mvnw test -Dtest=Prototyp2WegTest
# -> Nachweis: nachweise/Prototyp2WegTest.md

# Manuelle Vorfuehrung gegen die laufende Anwendung (Schnellstart vorher ausfuehren)
./scripts/demo-prototyp2.sh

# GraphHopper direkt abfragen (zeigt die Kartendienst-Schnittstelle S03 ohne MenuMatch)
curl "http://localhost:8989/route?point=47.6550,9.4800&point=47.65733,9.482&profile=foot&points_encoded=false"
```

Standardmaessig nutzt GraphHopper das synthetische Strassennetz `data/osm/testnetz-friedrichshafen.osm`
(erzeugt mit `scripts/erzeuge_testnetz.py`, jede zweite Nord-Sued-Strasse ist eine Fussgaengerzone, damit sich Lauf- und
Fahrweg unterscheiden). Fuer echte OpenStreetMap-Daten der Innenstadt Friedrichshafen:

```bash
./scripts/osm-herunterladen.sh      # laedt die Daten ueber die Overpass API und startet GraphHopper neu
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
./mvnw test -Dtest=Prototyp3DatenpflegeTest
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
