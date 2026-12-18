# Prototyp 2 (SF02): sends the test scenarios T07-T09 to the running MenuMatch application (PowerShell variant).
# Requires "docker compose up -d --build" (GraphHopper on port 8989). Usage: .\scripts\demo-prototyp2.ps1
param([string]$BasisUrl = "http://localhost:8080")

$start = @{ breite = 47.6550; laenge = 9.4800 }

function Weg([string]$titel, [hashtable]$startpunkt, [string]$kennung, [string]$wegart) {
    $body = @{ start = $startpunkt; restaurant_kennung = $kennung; wegart = $wegart } | ConvertTo-Json -Depth 10 -Compress
    Write-Host "=== $titel" -ForegroundColor Cyan
    Write-Host "Anfrage: $body"
    try {
        $antwort = Invoke-RestMethod -Method Post -Uri "$BasisUrl/api/v1/weg" -ContentType "application/json; charset=utf-8" -Body $body
    } catch {
        $antwort = $_.ErrorDetails.Message | ConvertFrom-Json
    }
    $antwort | ConvertTo-Json -Depth 10
    Write-Host ""
}

Weg "T07a Laufweg zum Zeppelin Grill" $start "22222222-2222-2222-2222-222222222222" "laufweg"
Weg "T07b Fahrweg zum Zeppelin Grill" $start "22222222-2222-2222-2222-222222222222" "fahrweg"
Weg "T08 Start auf dem Bodensee (abseits des Wegenetzes)" @{ breite = 47.6400; laenge = 9.4800 } "11111111-1111-1111-1111-111111111111" "laufweg"
Weg "T09 Geschlossenes Restaurant" $start "55555555-5555-5555-5555-555555555555" "laufweg"
