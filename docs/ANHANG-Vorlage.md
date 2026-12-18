# Vorlage fuer Anhang B (Prototypen) und Anhang C (KI-Nutzung)

Diese Vorlage zeigt, welche Dateien aus dem Repository in welchen Teil des Anhangs gehoeren.
Die Texte der Ausarbeitung selbst muessen ohne KI geschrieben werden (siehe Aufgabenstellung).

## Anhang B: Prototypen

| Prototyp | Systemfall | Nachweis (nach `scripts/nachweise-erzeugen`) | Code-Auszuege fuer den Anhang |
|----------|------------|----------------------------------------------|-------------------------------|
| Prototyp 1 | SF01, T01-T06 | `nachweise/Prototyp1SucheTest.md` | `suche/GeoAbfrage.java` (PostGIS-Abfrage), `suche/FilterPruefung.java`, `suche/SucheService.java` |
| Prototyp 2 | SF02, T07-T09 | `nachweise/Prototyp2WegTest.md` | `weg/KartendienstSchnittstelle.java`, `weg/GraphHopperAdapter.java`, `weg/WegService.java`, `graphhopper/config.yml` |
| Prototyp 3 | SF03/SF04/SF05, T10-T16 | `nachweise/Prototyp3DatenpflegeTest.md` | `datenpflege/AngabenPruefung.java`, `datenpflege/DatenpflegeService.java`, `config/SecurityConfig.java`, `db/migration/V1__schema.sql` |

Alle Code-Pfade beziehen sich auf `src/main/java/de/dhbw/se2/menumatch/` bzw. `src/main/resources/`.
Testklassen: `src/test/java/de/dhbw/se2/menumatch/Prototyp{1,2,3}*Test.java`.

Empfohlene Screenshots: Basis-App-Simulator mit `?szenario=T01` und `?szenario=T05`, ein Laufweg im Simulator,
Korrekturhinweis in der Datenpflege (T12 oder T14), Konsolenausgabe von `nachweise-erzeugen` mit allen BESTANDEN.

## Anhang C: KI-Nutzung

| Prototyp | Zweck / Systemfall | Eingesetztes Tool / Modell | Input-Token | Output-Token | Token gesamt |
|----------|--------------------|----------------------------|-------------|--------------|--------------|
| Prototyp 1 | Suche & PostGIS-Geoabfrage (SF01, T01-T06) | Claude Code, Modell Claude Opus 5.5 (Anthropic) | [aus Nutzungsanzeige] | [ ] | [ ] |
| Prototyp 2 | Wegermittlung mit GraphHopper (SF02, T07-T09) | Claude Code, Modell Claude Opus 5.5 (Anthropic) | [ ] | [ ] | [ ] |
| Prototyp 3 | Datenpflege & Transaktionen (SF03/SF04, T10-T16) | Claude Code, Modell Claude Opus 5.5 (Anthropic) | [ ] | [ ] | [ ] |
| Gesamt | | | [ ] | [ ] | [ ] |

Die Prototypen wurden in einer gemeinsamen Sitzung erzeugt. Falls keine Aufteilung je Prototyp moeglich ist,
die Gesamtsumme aus der Nutzungsanzeige eintragen und das so im Anhang vermerken.
