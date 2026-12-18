# Nachweis Prototyp3DatenpflegeTest

Ausgefuehrt am 18.12.2026 12:03:19 mit `OpenJDK 64-Bit Server VM 21.0.12.1`

| ID | Ablauf | Eingabe | Erwartetes Ergebnis | Tatsaechliches Ergebnis | Urteil |
|----|--------|---------|---------------------|-------------------------|--------|
| T10 | SF03 | Vollstaendige Angaben (Restaurant 130 m nordoestlich der Suchposition) | angelegt, in SF01 auffindbar | Weiterleitung zur Uebersicht, 1 Datensatz angelegt, in SF01 mit Status treffer_gefunden gefunden | **BESTANDEN** |
| T11 | SF03 | Gleicher Name und gleiche Adresse wie 'Seegarten Veggie' | Hinweis, kein zweiter Eintrag | Formular erneut angezeigt mit Hinweis 'existiert bereits', weiterhin genau 1 Eintrag 'Seegarten Veggie' | **BESTANDEN** |
| T12 | SF03 | Oeffnungszeiten fehlen | Korrekturhinweis, nichts gespeichert | Korrekturhinweis 'Oeffnungszeiten sind ein Pflichtfeld', 0 Datensaetze gespeichert | **BESTANDEN** |
| T13 | SF04 | Preis geaendert (10.50 -> 11.90), neues Angebot ohne Preis | neue Version aktiv, Hinweis gesetzt | Speisekarte Version 2 aktiv (Version 1 archiviert), Preis Linsen-Dal 11.90, Hinweis: ['Tagessuppe': Preis nicht angegeben] | **BESTANDEN** |
| T14 | SF04 | Preis 0 EUR | Korrekturhinweis, alter Stand bleibt | Korrekturhinweis 'Preis muss groesser als 0,00 EUR sein', Speisekarte weiter Version 1, Preis weiter 10.50 | **BESTANDEN** |
| T15 | SF04 | Schliessung bestaetigt | nicht mehr in SF01 enthalten | Ohne Bestaetigung keine Aenderung; nach Bestaetigung Status GESCHLOSSEN und nicht mehr in SF01 enthalten | **BESTANDEN** |
| T16 | SF04 | Mehrere Aenderungen (Name, Oeffnungszeiten, Preis) und ein Preis negativ | gesamte Aenderung zurueckgerollt | Korrekturhinweis, Name/Oeffnungszeiten/Version/Speisekarte/Preis unveraendert; DB-Ebene: CHECK-Verletzung rollt vorheriges UPDATE in derselben Transaktion zurueck | **BESTANDEN** |
| Z03 | S02 | Anmeldung mit falschem und mit richtigem Passwort | Fehlermeldung bzw. Restaurant-Uebersicht | falsch -> /datenpflege/anmeldung?fehler, richtig -> /datenpflege, ohne Anmeldung -> /datenpflege/anmeldung | **BESTANDEN** |
| Z04 | S02 | Gastronom B oeffnet Restaurant von Gastronom A | Zugriff verweigert (403) | Lesen HTTP 403, Schliessen HTTP 403, Status weiter AKTIV | **BESTANDEN** |
| Z05 | SF04 | Zwei Bearbeitungen mit demselben Ausgangsstand (Mehrbenutzerbetrieb) | erste gespeichert, zweite abgelehnt | Erste Aenderung gespeichert, zweite mit Hinweis 'zwischenzeitlich geaendert' abgelehnt | **BESTANDEN** |

## T10 (t10_vollstaendigeAngabenAngelegtUndAuffindbar)

```
Meldung: Restaurant 'T10 Neues Lokal 4' wurde angelegt und ist ab sofort in der Suche sichtbar.
```


## T11 (t11_duplikat)

```
Nicht gespeichert, bitte korrigieren: Ein Restaurant mit diesem Namen und dieser Adresse existiert bereits. Es wurde kein zweiter Eintrag angelegt.
```


## T12 (t12_oeffnungszeitenFehlen)

```
Nicht gespeichert, bitte korrigieren: Oeffnungszeiten sind ein Pflichtfeld
```


## T14 (t14_preisNull)

```
Nicht gespeichert, bitte korrigieren: Essensangebot 1: Preis muss groesser als 0,00 EUR sein
```


## T16 (t16_preisNegativGesamteAenderungZurueckgerollt)

```
Zustand vorher = nachher: {name=T16 Testlokal 7, oeffnungszeiten=Mo-So 11:00-22:00, version=0}
Nicht gespeichert, bitte korrigieren: Essensangebot 2: Preis muss groesser als 0,00 EUR sein
```

