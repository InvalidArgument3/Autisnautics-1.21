# Launch the pack headlessly with the ported M&A jar installed, wait for the game, report failures.
# One long-lived invocation on purpose: the launcher's job object kills children when the shell exits.
param(
    [int]$TimeoutSec = 900,
    [switch]$KeepRunning
)

$ErrorActionPreference = "Continue"
# script lives in <minecraft>\port\mana-and-artifice\scripts
$port = Split-Path -Parent $PSScriptRoot
$mc = Split-Path -Parent (Split-Path -Parent $port)
Set-Location $mc

$env:JAVA_HOME = "C:\Program Files\Zulu\zulu-21"
$gradle = "C:\Users\User\.gradle\wrapper\dists\gradle-8.14.3-bin\cv11ve7ro1n3o1j4so8xd9n66\gradle-8.14.3\bin\gradle.bat"

Write-Host "== reaping stray JVMs"
Get-CimInstance Win32_Process -Filter "name = 'javaw.exe' or name = 'java.exe'" -ErrorAction SilentlyContinue |
    Where-Object { $_.CommandLine -match 'minecraft|neoforge|forgeclientdev' } |
    ForEach-Object { Write-Host "  kill $($_.ProcessId)"; Stop-Process -Id $_.ProcessId -Force -ErrorAction SilentlyContinue }
Start-Sleep -Seconds 2

Write-Host "== building the port jar"
$neoforge = Join-Path $port "neoforge"
$buildLog = Join-Path $port "work\build-test.log"
cmd /c "`"$gradle`" -p `"$neoforge`" build -x test --console=plain > `"$buildLog`" 2>&1"
$jar = Get-ChildItem (Join-Path $neoforge "build\libs\mna-*.jar") -ErrorAction SilentlyContinue | Select-Object -First 1
if (-not $jar) { Write-Host "BUILD FAILED - see $buildLog"; exit 1 }
Write-Host "  $($jar.Name) $([int]($jar.Length/1MB)) MB"

Write-Host "== installing into mods/"
Copy-Item $jar.FullName (Join-Path $mc ("mods\" + $jar.Name)) -Force

Write-Host "== launching headless"
$launchStart = Get-Date
& ".\testing\launch-sp.ps1" -Headless
if ($LASTEXITCODE -ne 0 -and $LASTEXITCODE -ne $null) { Write-Host "launch-sp exit $LASTEXITCODE" }

$deadline = (Get-Date).AddSeconds($TimeoutSec)
$ready = $false
while ((Get-Date) -lt $deadline) {
    Start-Sleep -Seconds 20
    $crash = Get-ChildItem ".\crash-reports" -Filter "*.txt" -ErrorAction SilentlyContinue |
             Where-Object { $_.LastWriteTime -gt $launchStart } | Select-Object -First 1
    if ($crash) { Write-Host "== crash report: $($crash.Name)"; break }
    $alive = @(Get-CimInstance Win32_Process -Filter "name = 'javaw.exe' or name = 'java.exe'" -ErrorAction SilentlyContinue |
               Where-Object { $_.CommandLine -match 'minecraft|Autisnautics|neoforge' }).Count
    if ($alive -eq 0) { Write-Host "== game process exited"; break }
    try {
        $ping = & ".\testing\bridge.ps1" client '{"cmd":"ping"}' 2>$null
    } catch {
        $ping = $null
    }
    if ($ping -and ($ping -match 'inWorld|tick|dim')) {
        Write-Host "== client bridge answered"
        $ready = $true
        break
    }
}

Write-Host "== log tail (errors)"
$log = ".\logs\latest.log"
if (Test-Path $log) {
    Select-String -Path $log -Pattern "mna|ManaAndArtifice|FATAL|Exception|Caused by|Crash" |
        Select-Object -Last 40 | ForEach-Object { $_.Line }
}

if (-not $KeepRunning) {
    Write-Host "== stopping the game"
    & ".\testing\stop-game.ps1"
}
