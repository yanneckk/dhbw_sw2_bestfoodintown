#!/usr/bin/env bash
# Runs all prototype tests (T01-T16) and merges the evidence reports into nachweise/ANHANG-Nachweise.md.
# Requires Java 21 and a running Docker (Testcontainers starts PostGIS and GraphHopper itself).
set -euo pipefail
cd "$(dirname "$0")/.."

rm -f nachweise/Prototyp*.md nachweise/ANHANG-Nachweise.md
TEST_STATUS=0
./mvnw -B test || TEST_STATUS=$?

ZIEL="nachweise/ANHANG-Nachweise.md"
{
  echo "# Anhang: Nachweise der Machbarkeitsprototypen"
  echo
  echo "Erzeugt am $(date '+%d.%m.%Y %H:%M') aus Commit $(git rev-parse --short HEAD 2>/dev/null || echo '-')."
  echo "Umgebung: $(java -version 2>&1 | head -1), $(docker version --format 'Docker {{.Server.Version}}' 2>/dev/null || echo 'Docker')"
  echo
  for datei in nachweise/Prototyp1SucheTest.md nachweise/Prototyp2WegTest.md nachweise/Prototyp3DatenpflegeTest.md; do
    if [ -f "$datei" ]; then
      sed 's/^# /## /; s/^## T/### T/; s/^## Z/### Z/' "$datei"
      echo
    fi
  done
} > "$ZIEL"

echo
echo "Zusammenfassung:"
grep -hE '^\| (T|Z)[0-9]+' nachweise/Prototyp*.md | awk -F'|' '{printf "  %-4s %-6s %s\n", $2, $3, $7}'
echo
echo "Nachweis fuer den Anhang: $ZIEL"
exit "$TEST_STATUS"
