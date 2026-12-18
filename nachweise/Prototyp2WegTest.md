# Nachweis Prototyp2WegTest

Ausgefuehrt am 18.12.2026 12:04:30 mit `OpenJDK 64-Bit Server VM 21.0.12.1`

| ID | Ablauf | Eingabe | Erwartetes Ergebnis | Tatsaechliches Ergebnis | Urteil |
|----|--------|---------|---------------------|-------------------------|--------|
| T07 | SF02 | Laufweg und Fahrweg zu aktivem Restaurant (Zeppelin Grill) | weg_gefunden, Verlauf endet am Restaurant | weg_gefunden; Laufweg 409 m / 5 min, Fahrweg 491 m / 1 min; Verlauf endet am Restaurant | **BESTANDEN** |
| T08 | SF02 | Start abseits des Wegenetzes (47.6400 / 9.4800, Bodensee) | kein_weg_gefunden | kein_weg_gefunden (Ziel nicht erreichbar / kein Weg gefunden) | **BESTANDEN** |
| T09 | SF02 | Weg zu geschlossenem Restaurant (Geschlossenes Bistro) | restaurant_nicht_verfuegbar | restaurant_nicht_verfuegbar (Restaurant nicht verfuegbar oder ohne Standort) | **BESTANDEN** |
| Z01 | SF02 | Wegart fehlt | eingabedaten_unvollstaendig | eingabedaten_unvollstaendig (Startstandort, Restaurant oder Wegart fehlt bzw. ist ungueltig) | **BESTANDEN** |
| Z02 | SF02 | Unbekannte Restaurant-Kennung | restaurant_nicht_verfuegbar | restaurant_nicht_verfuegbar (Restaurant nicht verfuegbar oder ohne Standort) | **BESTANDEN** |

## T07 (t07_wegZuAktivemRestaurant)

```
Laufweg: HTTP 200
{
  "status" : "weg_gefunden",
  "weg" : {
    "wegart" : "laufweg",
    "verlauf" : [ {
      "breite" : 47.655,
      "laenge" : 9.48
    }, {
      "breite" : 47.655,
      "laenge" : 9.4804
    }, {
      "breite" : 47.6568,
      "laenge" : 9.4804
    }, {
      "breite" : 47.6568,
      "laenge" : 9.4817
    }, {
      "breite" : 47.65733,
      "laenge" : 9.4817
    }, {
      "breite" : 47.65733,
      "laenge" : 9.482
    } ],
    "distanz_meter" : 409,
    "dauer_minuten" : 5
  },
  "hinweis" : null
}
```

```
Fahrweg: HTTP 200
{
  "status" : "weg_gefunden",
  "weg" : {
    "wegart" : "fahrweg",
    "verlauf" : [ {
      "breite" : 47.655,
      "laenge" : 9.48
    }, {
      "breite" : 47.655,
      "laenge" : 9.4804
    }, {
      "breite" : 47.6577,
      "laenge" : 9.4804
    }, {
      "breite" : 47.6577,
      "laenge" : 9.482
    }, {
      "breite" : 47.65733,
      "laenge" : 9.482
    } ],
    "distanz_meter" : 491,
    "dauer_minuten" : 1
  },
  "hinweis" : null
}
```


## T08 (t08_startAbseitsDesWegenetzes)

```
HTTP 200
{
  "status" : "kein_weg_gefunden",
  "weg" : null,
  "hinweis" : "Ziel nicht erreichbar / kein Weg gefunden"
}
```


## T09 (t09_restaurantGeschlossen)

```
HTTP 200
{
  "status" : "restaurant_nicht_verfuegbar",
  "weg" : null,
  "hinweis" : "Restaurant nicht verfuegbar oder ohne Standort"
}
```


## Z01 (z01_wegartFehlt)

```
HTTP 200
{
  "status" : "eingabedaten_unvollstaendig",
  "weg" : null,
  "hinweis" : "Startstandort, Restaurant oder Wegart fehlt bzw. ist ungueltig"
}
```


## Z02 (z02_unbekanntesRestaurant)

```
HTTP 200
{
  "status" : "restaurant_nicht_verfuegbar",
  "weg" : null,
  "hinweis" : "Restaurant nicht verfuegbar oder ohne Standort"
}
```

