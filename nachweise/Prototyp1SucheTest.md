# Nachweis Prototyp1SucheTest

Ausgefuehrt am 18.12.2026 11:51:57 mit `OpenJDK 64-Bit Server VM 21.0.12.1`

| ID | Ablauf | Eingabe | Erwartetes Ergebnis | Tatsaechliches Ergebnis | Urteil |
|----|--------|---------|---------------------|-------------------------|--------|
| T01 | SF01 | Filter vegan, Preis bis 10 EUR, Blickrichtung 0 Grad | treffer_gefunden, nur passende Angebote | treffer_gefunden, Angebote: [Buddha Bowl, Gruener Salat, Pommes Frites] | **BESTANDEN** |
| T02 | SF01 | Vegan und Allergie Erdnuesse, Blickrichtung 180 Grad | keine_passenden_angebote | keine_passenden_angebote | **BESTANDEN** |
| T03 | SF01 | Blickrichtung 270 Grad (Westen), dort kein Restaurant | keine_restaurants_im_blickfeld | keine_restaurants_im_blickfeld | **BESTANDEN** |
| T04 | SF01 | Blickrichtung nicht aktiviert (null) | eingabedaten_unvollstaendig | eingabedaten_unvollstaendig (Blickrichtung fehlt (Kompass nicht aktiviert)) | **BESTANDEN** |
| T05 | SF01 | Blickrichtung 180 Grad, Restaurant bei ca. 170 Grad | im Blickfeld | 'Thai am See' im Blickfeld, Richtung 170 Grad, Entfernung 299 m | **BESTANDEN** |
| T06 | SF01 | 100 Restaurants, 2000 Anfragen (20 parallel) | 95 % unter 500 ms | p95 = 30 ms, 100,00 % unter 500 ms | **BESTANDEN** |

## T01 (t01_veganBisZehnEuro)

```
HTTP 200
{
  "status" : "treffer_gefunden",
  "treffer" : [ {
    "restaurant" : {
      "kennung" : "11111111-1111-1111-1111-111111111111",
      "name" : "Seegarten Veggie",
      "adresse" : "Karlstrasse 10, 88045 Friedrichshafen",
      "standort" : {
        "breite" : 47.6568,
        "laenge" : 9.48
      },
      "oeffnungszeiten" : "Mo-So 11:00-22:00"
    },
    "entfernung_meter" : 200,
    "richtung_grad" : 0,
    "essensangebote" : [ {
      "bezeichnung" : "Buddha Bowl",
      "beschreibung" : "Quinoa, Gemuese, Tahini",
      "preis" : 8.9,
      "ernaehrungsart" : "vegan",
      "allergene" : [ "sesam" ],
      "allergenangabe_vollstaendig" : true,
      "merkmale" : [ "BIO", "REGIONAL" ],
      "hinweise" : [ ]
    } ]
  }, {
    "restaurant" : {
      "kennung" : "22222222-2222-2222-2222-222222222222",
      "name" : "Zeppelin Grill",
      "adresse" : "Friedrichstrasse 5, 88045 Friedrichshafen",
      "standort" : {
        "breite" : 47.65733,
        "laenge" : 9.482
      },
      "oeffnungszeiten" : "Di-So 12:00-23:00"
    },
    "entfernung_meter" : 299,
    "richtung_grad" : 30,
    "essensangebote" : [ {
      "bezeichnung" : "Gruener Salat",
      "beschreibung" : "Allergene noch nicht vollstaendig erfasst",
      "preis" : 7.5,
      "ernaehrungsart" : "vegan",
      "allergene" : [ ],
      "allergenangabe_vollstaendig" : false,
      "merkmale" : [ "BIO" ],
      "hinweise" : [ "Allergenangaben unvollstaendig - Gericht gilt nicht als allergenfrei" ]
    }, {
      "bezeichnung" : "Pommes Frites",
      "beschreibung" : "Preis noch nicht hinterlegt",
      "preis" : null,
      "ernaehrungsart" : "vegan",
      "allergene" : [ ],
      "allergenangabe_vollstaendig" : true,
      "merkmale" : [ ],
      "hinweise" : [ "Preis nicht angegeben" ]
    } ]
  } ],
  "hinweis" : null
}
```


## T02 (t02_veganMitErdnussallergie)

```
HTTP 200
{
  "status" : "keine_passenden_angebote",
  "treffer" : [ ],
  "hinweis" : "Keine passenden Angebote zu den Filtern"
}
```


## T03 (t03_keinRestaurantInBlickrichtung)

```
HTTP 200
{
  "status" : "keine_restaurants_im_blickfeld",
  "treffer" : [ ],
  "hinweis" : "Keine Restaurants im Blickfeld"
}
```


## T04 (t04_blickrichtungFehlt)

```
HTTP 200
{
  "status" : "eingabedaten_unvollstaendig",
  "treffer" : [ ],
  "hinweis" : "Blickrichtung fehlt (Kompass nicht aktiviert)"
}
```


## T05 (t05_restaurantBei170GradImBlickfeld)

```
HTTP 200
{
  "status" : "treffer_gefunden",
  "treffer" : [ {
    "restaurant" : {
      "kennung" : "33333333-3333-3333-3333-333333333333",
      "name" : "Hafenkiste",
      "adresse" : "Seestrasse 1, 88045 Friedrichshafen",
      "standort" : {
        "breite" : 47.6532,
        "laenge" : 9.48
      },
      "oeffnungszeiten" : "Mo-Sa 10:00-20:00"
    },
    "entfernung_meter" : 200,
    "richtung_grad" : 180,
    "essensangebote" : [ {
      "bezeichnung" : "Fischbroetchen",
      "beschreibung" : "Bodenseefelchen",
      "preis" : 5.5,
      "ernaehrungsart" : "nicht_vegetarisch",
      "allergene" : [ "gluten", "fische" ],
      "allergenangabe_vollstaendig" : true,
      "merkmale" : [ "FISCH", "REGIONAL" ],
      "hinweise" : [ ]
    }, {
      "bezeichnung" : "Erdnuss-Satay-Tofu",
      "beschreibung" : null,
      "preis" : 9.9,
      "ernaehrungsart" : "vegan",
      "allergene" : [ "erdnuesse", "soja" ],
      "allergenangabe_vollstaendig" : true,
      "merkmale" : [ "ASIATISCH" ],
      "hinweise" : [ ]
    } ]
  }, {
    "restaurant" : {
      "kennung" : "66666666-6666-6666-6666-666666666666",
      "name" : "Thai am See",
      "adresse" : "Uferstrasse 7, 88045 Friedrichshafen",
      "standort" : {
        "breite" : 47.65235,
        "laenge" : 9.48069
      },
      "oeffnungszeiten" : "Mo-So 17:00-22:00"
    },
    "entfernung_meter" : 299,
    "richtung_grad" : 170,
    "essensangebote" : [ {
      "bezeichnung" : "Pad Thai",
      "beschreibung" : "Reisnudeln mit Erdnuessen",
      "preis" : 10.9,
      "ernaehrungsart" : "vegan",
      "allergene" : [ "erdnuesse", "soja" ],
      "allergenangabe_vollstaendig" : true,
      "merkmale" : [ "ASIATISCH", "KORIANDER" ],
      "hinweise" : [ ]
    }, {
      "bezeichnung" : "Gruenes Curry Huhn",
      "beschreibung" : null,
      "preis" : 13.9,
      "ernaehrungsart" : "nicht_vegetarisch",
      "allergene" : [ "fische" ],
      "allergenangabe_vollstaendig" : true,
      "merkmale" : [ "ASIATISCH", "FLEISCH", "SCHARF" ],
      "hinweise" : [ ]
    } ]
  } ],
  "hinweis" : null
}
```


## T06 (t06_lasttest)

```
Anfragen: 2000 (20 parallel), Gesamtdauer: 2203 ms, Durchsatz: 908 Anfragen/s
Antwortzeiten: p50 = 19 ms, p95 = 30 ms, p99 = 45 ms, max = 91 ms
Anteil unter 500 ms: 100,00 % (2000 von 2000)
Anfragen mit Status treffer_gefunden: 2000
```

