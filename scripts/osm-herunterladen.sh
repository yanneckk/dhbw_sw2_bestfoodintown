#!/usr/bin/env bash
# Optional: downloads real OpenStreetMap data of Friedrichshafen (city centre) via the Overpass API
# and restarts GraphHopper with it. Data (c) OpenStreetMap contributors, licensed under ODbL.
# Without this step GraphHopper uses the synthetic test network data/osm/testnetz-friedrichshafen.osm.
set -euo pipefail
cd "$(dirname "$0")/.."

# Bounding box: min_lon,min_lat,max_lon,max_lat
BBOX="${BBOX:-9.4500,47.6400,9.5100,47.6750}"
ZIEL="data/osm/friedrichshafen.osm"

echo "Lade OSM-Daten fuer $BBOX ..."
curl -fSL --retry 3 -o "$ZIEL" "https://overpass-api.de/api/map?bbox=$BBOX"
echo "Gespeichert: $ZIEL ($(wc -c < "$ZIEL") Bytes)"

echo "Starte GraphHopper mit echten OSM-Daten neu ..."
OSM_DATEI=friedrichshafen.osm docker compose up -d --force-recreate graphhopper
echo "Fertig. GraphHopper importiert die Daten beim Start (ca. 10-30 Sekunden)."
