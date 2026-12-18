# Prototyp 1 (SF01): sends the test scenarios T01-T05 to the running MenuMatch application (PowerShell variant).
# Usage: .\scripts\demo-prototyp1.ps1 [-BasisUrl http://localhost:8080]
param([string]$BasisUrl = "http://localhost:8080")

$standort = @{ breite = 47.6550; laenge = 9.4800 }

function Suche([string]$titel, $blickrichtung, [hashtable]$filter) {
    $body = @{ standort = $standort; blickrichtung = $blickrichtung; filter = $filter } | ConvertTo-Json -Depth 10 -Compress
    Write-Host "=== $titel" -ForegroundColor Cyan
    Write-Host "Anfrage: $body"
    try {
        $antwort = Invoke-RestMethod -Method Post -Uri "$BasisUrl/api/v1/suche" -ContentType "application/json; charset=utf-8" -Body $body
    } catch {
        $antwort = $_.ErrorDetails.Message | ConvertFrom-Json
    }
    $antwort | ConvertTo-Json -Depth 10
    Write-Host ""
}

Suche "T01 vegan, Preis bis 10 EUR, Blickrichtung Norden" 0 @{ ernaehrungsart = "vegan"; preis_max = 10 }
Suche "T02 vegan + Allergie Erdnuesse, Blickrichtung Sueden" 180 @{ ernaehrungsart = "vegan"; allergien = @("erdnuesse") }
Suche "T03 Blickrichtung Westen, kein Restaurant" 270 @{}
Suche "T04 Blickrichtung fehlt" $null @{}
Suche "T05 Blickrichtung 180, Restaurant 'Thai am See' bei ca. 170 Grad" 180 @{}
Suche "Zusatz: Vorliebe asiatisch, Abneigung scharf, Blickrichtung Sueden" 180 @{ vorlieben = @("asiatisch"); abneigungen = @("scharf") }
