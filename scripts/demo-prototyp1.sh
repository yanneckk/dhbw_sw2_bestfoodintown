#!/usr/bin/env bash
# Prototyp 1 (SF01): sends the test scenarios T01-T05 to the running MenuMatch application
# exactly like the Basis-App would (HTTP POST with JSON). Usage: ./scripts/demo-prototyp1.sh [base-url]
set -euo pipefail
BASIS_URL="${1:-http://localhost:8080}"
STANDORT='{"breite": 47.6550, "laenge": 9.4800}'

zeige() {
  if command -v jq >/dev/null 2>&1; then jq .; else cat; echo; fi
}

suche() {
  local titel="$1" body="$2"
  echo "=== $titel"
  echo "Anfrage: $body"
  curl -s -X POST "$BASIS_URL/api/v1/suche" -H 'Content-Type: application/json' -d "$body" | zeige
  echo
}

suche "T01 vegan, Preis bis 10 EUR, Blickrichtung Norden" \
  "{\"standort\": $STANDORT, \"blickrichtung\": 0, \"filter\": {\"ernaehrungsart\": \"vegan\", \"preis_max\": 10}}"
suche "T02 vegan + Allergie Erdnuesse, Blickrichtung Sueden" \
  "{\"standort\": $STANDORT, \"blickrichtung\": 180, \"filter\": {\"ernaehrungsart\": \"vegan\", \"allergien\": [\"erdnuesse\"]}}"
suche "T03 Blickrichtung Westen, kein Restaurant" \
  "{\"standort\": $STANDORT, \"blickrichtung\": 270, \"filter\": {}}"
suche "T04 Blickrichtung fehlt" \
  "{\"standort\": $STANDORT, \"blickrichtung\": null, \"filter\": {}}"
suche "T05 Blickrichtung 180, Restaurant 'Thai am See' bei ca. 170 Grad" \
  "{\"standort\": $STANDORT, \"blickrichtung\": 180, \"filter\": {}}"
suche "Zusatz: Vorliebe asiatisch, Abneigung scharf, Blickrichtung Sueden" \
  "{\"standort\": $STANDORT, \"blickrichtung\": 180, \"filter\": {\"vorlieben\": [\"asiatisch\"], \"abneigungen\": [\"scharf\"]}}"
