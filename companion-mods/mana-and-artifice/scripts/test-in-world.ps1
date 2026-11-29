# In-world smoke test for the ported M&A: headless pack client, KJS bridge driving it.
# Pack mods that are broken independently of M&A (proved by baseline-pack.ps1) are parked in
# work\parked for the duration and restored on the way out, keeping their original names.
param(
    [int]$TimeoutSec = 600,
    [switch]$LeaveParked
)

$ErrorActionPreference = "Continue"
$port = Split-Path -Parent $PSScriptRoot
$mc = Split-Path -Parent (Split-Path -Parent $port)
$work = Join-Path $port "work"
$parkedDir = Join-Path $work "parked"
$neoforge = Join-Path $port "neoforge"
Set-Location $mc
New-Item -ItemType Directory -Force -Path $work, $parkedDir | Out-Null

function Say($msg) { Write-Host "== $msg" }

function Restore-Parked {
    Get-ChildItem $parkedDir -Filter "*.jar" -ErrorAction SilentlyContinue | ForEach-Object {
        Move-Item $_.FullName (Join-Path $mc "mods\") -Force
        Write-Host "   restored $($_.Name)"
    }
}

Say "reaping stray JVMs"
Get-CimInstance Win32_Process -Filter "name = 'javaw.exe' or name = 'java.exe'" -ErrorAction SilentlyContinue |
    Where-Object { $_.CommandLine -match 'minecraft|neoforge' } |
    ForEach-Object { Stop-Process -Id $_.ProcessId -Force -ErrorAction SilentlyContinue }
Start-Sleep -Seconds 2

# left over from an interrupted run
Restore-Parked

Say "parking known-broken pack mods"
foreach ($pattern in @("YeetusNarratus-*.jar", "adventurersharnessportals-*.jar", "iris-neoforge-*.jar",
                       "iris_bonk-*.jar", "iasodiumfix-*.jar", "sodium-neoforge-*.jar", "voxy-*.jar")) {
    Get-ChildItem "mods\$pattern" -ErrorAction SilentlyContinue | ForEach-Object {
        Move-Item $_.FullName (Join-Path $parkedDir $_.Name) -Force
        Write-Host "   parked $($_.Name)"
    }
}

Say "building + installing the port jar"
$env:JAVA_HOME = "C:\Program Files\Zulu\zulu-21"
$gradle = "C:\Users\User\.gradle\wrapper\dists\gradle-8.14.3-bin\cv11ve7ro1n3o1j4so8xd9n66\gradle-8.14.3\bin\gradle.bat"
cmd /c "`"$gradle`" -p `"$neoforge`" build -x test --console=plain > `"$work\build-inworld.log`" 2>&1"
$jar = Get-ChildItem (Join-Path $neoforge "build\libs\mna-*.jar") | Select-Object -First 1
if (-not $jar) { Say "BUILD FAILED"; Restore-Parked; exit 1 }
Copy-Item $jar.FullName (Join-Path $mc ("mods\" + $jar.Name)) -Force

Say "launching headless into the test world"
$launchStart = Get-Date
& ".\testing\launch-sp.ps1" -Headless

$bridge = ".\testing\bridge.ps1"
function Bridge($side, $json) {
    try { return (& $bridge $side $json 2>$null) } catch { return $null }
}

Say "waiting for the client bridge"
$deadline = (Get-Date).AddSeconds($TimeoutSec)
$ready = $false
while ((Get-Date) -lt $deadline) {
    Start-Sleep -Seconds 20
    $crash = Get-ChildItem ".\crash-reports" -Filter "*.txt" -ErrorAction SilentlyContinue |
             Where-Object { $_.LastWriteTime -gt $launchStart } | Select-Object -First 1
    if ($crash) { Write-Host "   crash: $($crash.Name)"; break }
    $ping = Bridge "client" '{"cmd":"ping"}'
    if ($ping -and ($ping -match "inWorld|dim")) { $ready = $true; break }
}

if (-not $ready) {
    Say "client never answered; log tail:"
    Get-Content ".\logs\latest.log" -Tail 25
} else {
    Say "in world - driving M&A"
    Bridge "client" '{"cmd":"pauseOnLostFocus","value":false}' | Out-Null
    Bridge "client" '{"cmd":"closeScreen"}' | Out-Null
    foreach ($cmd in @(
        "gamemode creative @p",
        "time set day",
        "weather clear",
        "give @p mna:guide_book",
        "give @p mna:debug_wand",
        "give @p mna:arcane_ash 8",
        "advancement grant @p only mna:root",
        "mna wellspring create one",
        "mna faction set @p council"
    )) {
        Write-Host "   /$cmd"
        Bridge "server" ("{`"cmd`":`"command`",`"command`":`"" + $cmd + "`"}") | Out-Null
        Start-Sleep -Milliseconds 800
    }
    Start-Sleep -Seconds 3
    Bridge "client" '{"cmd":"screenshot","file":"mna_inworld.png"}' | Out-Null
    Start-Sleep -Seconds 2
    Say "server ping:"
    Bridge "server" '{"cmd":"ping"}'
}

Say "M&A errors in the run:"
Select-String -Path ".\logs\latest.log" -Pattern "com\.mna" | Where-Object { $_.Line -match "Exception|ERROR|Caused by" } |
    Select-Object -Last 15 | ForEach-Object { $_.Line }

Say "stopping"
& ".\testing\stop-game.ps1"
if (-not $LeaveParked) { Restore-Parked } else { Say "jars left parked in $parkedDir" }
