#!/usr/bin/env bash
# Prototyp 2 (SF02): sends the test scenarios T07-T09 to the running MenuMatch application.
# Requires "docker compose up -d --build" (GraphHopper on port 8989). Usage: ./scripts/demo-prototyp2.sh [base-url]
set -euo pipefail
BASIS_URL="${1:-http://localhost:8080}"
START='{"breite": 47.6550, "laenge": 9.4800}'

zeige() {
  if command -v jq >/dev/null 2>&1; then jq .; else cat; echo; fi
}

weg() {
  local titel="$1" body="$2"
  echo "=== $titel"
  echo "Anfrage: $body"
  curl -s -X POST "$BASIS_URL/api/v1/weg" -H 'Content-Type: application/json' -d "$body" | zeige
  echo
}

weg "T07a Laufweg zum Zeppelin Grill" \
  "{\"start\": $START, \"restaurant_kennung\": \"22222222-2222-2222-2222-222222222222\", \"wegart\": \"laufweg\"}"
weg "T07b Fahrweg zum Zeppelin Grill" \
  "{\"start\": $START, \"restaurant_kennung\": \"22222222-2222-2222-2222-222222222222\", \"wegart\": \"fahrweg\"}"
weg "T08 Start auf dem Bodensee (abseits des Wegenetzes)" \
  "{\"start\": {\"breite\": 47.6400, \"laenge\": 9.4800}, \"restaurant_kennung\": \"11111111-1111-1111-1111-111111111111\", \"wegart\": \"laufweg\"}"
weg "T09 Geschlossenes Restaurant" \
  "{\"start\": $START, \"restaurant_kennung\": \"55555555-5555-5555-5555-555555555555\", \"wegart\": \"laufweg\"}"
