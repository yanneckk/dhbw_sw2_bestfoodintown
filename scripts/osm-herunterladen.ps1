# Optional: downloads real OpenStreetMap data of Friedrichshafen via the Overpass API and restarts GraphHopper.
# Data (c) OpenStreetMap contributors, licensed under ODbL. Usage: .\scripts\osm-herunterladen.ps1
param([string]$Bbox = "9.4500,47.6400,9.5100,47.6750")
$ErrorActionPreference = "Stop"
Set-Location (Join-Path $PSScriptRoot "..")

$ziel = "data/osm/friedrichshafen.osm"
Write-Host "Lade OSM-Daten fuer $Bbox ..."
Invoke-WebRequest -Uri "https://overpass-api.de/api/map?bbox=$Bbox" -OutFile $ziel -UseBasicParsing
Write-Host "Gespeichert: $ziel ($((Get-Item $ziel).Length) Bytes)"

Write-Host "Starte GraphHopper mit echten OSM-Daten neu ..."
$env:OSM_DATEI = "friedrichshafen.osm"
docker compose up -d --force-recreate graphhopper
Remove-Item Env:OSM_DATEI
Write-Host "Fertig. GraphHopper importiert die Daten beim Start (ca. 10-30 Sekunden)."
