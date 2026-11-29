# Baseline: launch the pack headless WITHOUT the M&A jar, to tell pack-side failures from port failures.
param([int]$TimeoutSec = 420)

$ErrorActionPreference = "Continue"
$port = Split-Path -Parent $PSScriptRoot          # ...\port\mana-and-artifice
$mc = Split-Path -Parent (Split-Path -Parent $port)  # ...\minecraft
Set-Location $mc

$work = Join-Path $port "work"
New-Item -ItemType Directory -Force -Path $work | Out-Null

$jar = Get-ChildItem "mods\mna-*.jar" -ErrorAction SilentlyContinue | Select-Object -First 1
$parked = $null
if ($jar) {
    $parked = Join-Path $work $jar.Name
    Move-Item $jar.FullName $parked -Force
    Write-Host "parked $($jar.Name)"
}

& ".\testing\stop-game.ps1" | Out-Null
& ".\testing\launch-sp.ps1" -Headless
$launchStart = Get-Date
$deadline = (Get-Date).AddSeconds($TimeoutSec)
while ((Get-Date) -lt $deadline) {
    Start-Sleep -Seconds 15
    $crash = Get-ChildItem ".\crash-reports" -Filter "*.txt" -ErrorAction SilentlyContinue |
             Where-Object { $_.LastWriteTime -gt $launchStart } | Select-Object -First 1
    if ($crash) { Write-Host "== crash: $($crash.Name)"; break }
    $alive = @(Get-CimInstance Win32_Process -Filter "name = 'javaw.exe' or name = 'java.exe'" -ErrorAction SilentlyContinue |
               Where-Object { $_.CommandLine -match 'minecraft|Autisnautics|neoforge' }).Count
    if ($alive -eq 0) { Write-Host "== game exited"; break }
}

Write-Host "== voxy / ip_aeronautics mixin status:"
Select-String -Path ".\logs\latest.log" -Pattern "MixinVoxyRenderSystem|ip_aeronautics failed|InvalidInjectionException" |
    Select-Object -Last 4 | ForEach-Object { $_.Line }
Write-Host "== mna mentions in log:"
(Select-String -Path ".\logs\latest.log" -Pattern "com\.mna" -ErrorAction SilentlyContinue | Measure-Object).Count

& ".\testing\stop-game.ps1"
if ($parked) {
    Move-Item $parked (Join-Path $mc "mods\") -Force
    Write-Host "restored $(Split-Path $parked -Leaf)"
}
