# Minimal NeoForge client smoke test for the port: only mna + curios/geckolib/patchouli/jei/lootr in
# neoforge/libs, no modpack. Boots straight into the dev world (--quickPlaySingleplayer), window hidden
# and audio muted so nothing pops up, then reports whether the client got in-world or died.
param(
    [int]$TimeoutSec = 300,
    [switch]$ShowWindow,
    [switch]$NoQuickPlay
)

$ErrorActionPreference = "Continue"
$port = Split-Path -Parent $PSScriptRoot
$neoforge = Join-Path $port "neoforge"
$run = Join-Path $neoforge "run"
$work = Join-Path $port "work"
$log = Join-Path $work "minimal-client.log"
New-Item -ItemType Directory -Force -Path $work, $run | Out-Null

function Say($m) { Write-Host "== $m" }

Say "reaping stray JVMs"
Get-CimInstance Win32_Process -Filter "name = 'java.exe' or name = 'javaw.exe'" -ErrorAction SilentlyContinue |
    Where-Object { $_.CommandLine -match 'neoforge|minecraft|forgeclient' } |
    ForEach-Object { Stop-Process -Id $_.ProcessId -Force -ErrorAction SilentlyContinue }
Start-Sleep -Seconds 2

# mute + no pause-on-focus-loss before the client reads its options
$options = Join-Path $run "options.txt"
$opts = if (Test-Path $options) { Get-Content $options -Raw } else { "" }
$opts = $opts -replace '(?m)^soundCategory_master:.*$', 'soundCategory_master:0.0'
if ($opts -notmatch 'soundCategory_master:') { $opts += "`nsoundCategory_master:0.0`n" }
$opts = $opts -replace '(?m)^pauseOnLostFocus:.*$', 'pauseOnLostFocus:false'
if ($opts -notmatch 'pauseOnLostFocus:') { $opts += "pauseOnLostFocus:false`n" }
Set-Content $options $opts -NoNewline

if ($NoQuickPlay) { $env:MNA_NO_QUICKPLAY = '1' }
$world = Join-Path $run "world"
if (-not (Test-Path (Join-Path $world "level.dat"))) {
    Say "no dev world yet - generating one with the dedicated server"
    & (Join-Path $PSScriptRoot "test-dev-server.ps1") -TimeoutSec 300 | Out-Null
}

$crashDir = Join-Path $run "crash-reports"
$crashBefore = @(Get-ChildItem $crashDir -Filter "*.txt" -ErrorAction SilentlyContinue).Count

Say "launching the minimal client (quickPlay into 'world')"
$env:JAVA_HOME = "C:\Program Files\Zulu\zulu-21"
$gradle = "C:\Users\User\.gradle\wrapper\dists\gradle-8.14.3-bin\cv11ve7ro1n3o1j4so8xd9n66\gradle-8.14.3\bin\gradle.bat"
$launchStart = Get-Date
$proc = Start-Process -FilePath "cmd.exe" -ArgumentList "/c `"`"$gradle`" -p `"$neoforge`" runClient --console=plain > `"$log`" 2>&1`"" -PassThru -WindowStyle Hidden

if (-not $ShowWindow) {
    Add-Type @"
using System;
using System.Runtime.InteropServices;
public class MnaWin {
    [DllImport("user32.dll")] public static extern bool ShowWindow(IntPtr hWnd, int nCmdShow);
}
"@
    $hideDeadline = (Get-Date).AddSeconds(120)
    while ((Get-Date) -lt $hideDeadline) {
        $win = Get-Process javaw, java -ErrorAction SilentlyContinue | Where-Object { $_.MainWindowHandle -ne 0 } | Select-Object -First 1
        if ($win) {
            [MnaWin]::ShowWindow($win.MainWindowHandle, 0) | Out-Null
            Write-Host "   window hidden (pid $($win.Id))"
            break
        }
        Start-Sleep -Milliseconds 400
    }
}

$clientLog = Join-Path $run "logs\latest.log"
$deadline = (Get-Date).AddSeconds($TimeoutSec)
$inWorld = $false
$failed = $false
while ((Get-Date) -lt $deadline) {
    Start-Sleep -Seconds 10
    if (Test-Path $clientLog) {
        $text = Get-Content $clientLog -Raw -ErrorAction SilentlyContinue
        if ($text -match 'Started serving on|Loaded \d+ advancements|Joining world') { $inWorld = $true; break }
        if ($NoQuickPlay -and $text -match 'atlas/blocks\.png-atlas' -and $text -notmatch 'Failed to wait for future') { $inWorld = $true; break }
        if ($text -match 'Game crashed|Mod loading has failed|Crash report saved') { $failed = $true; break }
    }
    if (-not (Get-Process javaw, java -ErrorAction SilentlyContinue | Where-Object { $_.StartTime -gt $launchStart })) { break }
}

Say "result"
if ($inWorld) { Write-Host "   IN WORLD: client reached the integrated server" }
elseif ($failed) { Write-Host "   FAILED: see crash report / log" }
else { Write-Host "   inconclusive (timeout or exited early)" }

Say "client log highlights"
if (Test-Path $clientLog) {
    Select-String -Path $clientLog -Pattern "Setting user|Loading Minecraft|Loaded \d+ recipes|Started serving on|Joining world|M&A ->|Crash|Exception|ERROR" |
        Select-Object -Last 25 | ForEach-Object { $_.Line }
}
$crashAfter = @(Get-ChildItem $crashDir -Filter "*.txt" -ErrorAction SilentlyContinue).Count
Say "new crash reports: $($crashAfter - $crashBefore)"
Get-ChildItem $crashDir -Filter "*.txt" -ErrorAction SilentlyContinue | Where-Object { $_.LastWriteTime -gt $launchStart } |
    ForEach-Object { Get-Content $_.FullName | Select-String -Pattern "^Description:|^java\." | Select-Object -First 2 | ForEach-Object { "   " + $_.Line.Trim() } }

Say "stopping the client"
Get-CimInstance Win32_Process -Filter "name = 'java.exe' or name = 'javaw.exe'" -ErrorAction SilentlyContinue |
    Where-Object { $_.CommandLine -match 'neoforge|minecraft|forgeclient' } |
    ForEach-Object { Stop-Process -Id $_.ProcessId -Force -ErrorAction SilentlyContinue }
Stop-Process -Id $proc.Id -Force -ErrorAction SilentlyContinue
