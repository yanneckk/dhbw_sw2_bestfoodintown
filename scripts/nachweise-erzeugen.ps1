# Runs all prototype tests (T01-T16) and merges the evidence reports into nachweise\ANHANG-Nachweise.md.
# Requires Java 21 and a running Docker Desktop. Usage: .\scripts\nachweise-erzeugen.ps1
$ErrorActionPreference = "Stop"
Set-Location (Join-Path $PSScriptRoot "..")

Remove-Item -ErrorAction SilentlyContinue nachweise\Prototyp*.md, nachweise\ANHANG-Nachweise.md
& .\mvnw.cmd -B test
$testErgebnis = $LASTEXITCODE

$ziel = "nachweise\ANHANG-Nachweise.md"
$commit = (git rev-parse --short HEAD 2>$null)
$javaVersion = (cmd /c "java -version 2>&1" | Select-Object -First 1)
$inhalt = @("# Anhang: Nachweise der Machbarkeitsprototypen", "",
    "Erzeugt am $(Get-Date -Format 'dd.MM.yyyy HH:mm') aus Commit $commit.",
    "Umgebung: $javaVersion, Docker $(docker version --format '{{.Server.Version}}')", "")
foreach ($datei in "Prototyp1SucheTest.md", "Prototyp2WegTest.md", "Prototyp3DatenpflegeTest.md") {
    $pfad = Join-Path "nachweise" $datei
    if (Test-Path $pfad) {
        $inhalt += (Get-Content $pfad -Encoding UTF8) | ForEach-Object {
            $_ -replace '^# ', '## ' -replace '^## T', '### T' -replace '^## Z', '### Z'
        }
        $inhalt += ""
    }
}
$inhalt | Set-Content -Path $ziel -Encoding UTF8

Write-Host ""
Write-Host "Zusammenfassung:"
Get-Content nachweise\Prototyp*.md -Encoding UTF8 | Where-Object { $_ -match '^\| (T|Z)\d+' } | ForEach-Object {
    $spalten = $_.Split('|')
    Write-Host ("  {0,-4} {1,-6} {2}" -f $spalten[1].Trim(), $spalten[2].Trim(), $spalten[6].Trim())
}
Write-Host ""
Write-Host "Nachweis fuer den Anhang: $ziel"
exit $testErgebnis
