# Headless dedicated-server test for the port: no window at all, exercises registration, datapacks,
# recipes, worldgen and M&A's own registries.
param([int]$TimeoutSec = 300)

$ErrorActionPreference = "Continue"
$port = Split-Path -Parent $PSScriptRoot
$mc = Split-Path -Parent (Split-Path -Parent $port)
$neoforge = Join-Path $port "neoforge"
$run = Join-Path $neoforge "run"
$work = Join-Path $port "work"
New-Item -ItemType Directory -Force -Path $work | Out-Null
$log = Join-Path $port "work\server-test.log"

New-Item -ItemType Directory -Force -Path $run | Out-Null
Set-Content (Join-Path $run "eula.txt") "eula=true"
# keep the server small and quiet
Set-Content (Join-Path $run "server.properties") @"
level-name=world
online-mode=false
level-type=minecraft\:normal
max-players=1
spawn-protection=0
view-distance=6
simulation-distance=4
enable-command-block=true
"@

Get-CimInstance Win32_Process -Filter "name = 'java.exe' or name = 'javaw.exe'" -ErrorAction SilentlyContinue |
    Where-Object { $_.CommandLine -match 'minecraft|neoforge|gradle' } |
    ForEach-Object { Stop-Process -Id $_.ProcessId -Force -ErrorAction SilentlyContinue }

$env:JAVA_HOME = "C:\Program Files\Zulu\zulu-21"
$gradle = "C:\Users\User\.gradle\wrapper\dists\gradle-8.14.3-bin\cv11ve7ro1n3o1j4so8xd9n66\gradle-8.14.3\bin\gradle.bat"

Write-Host "== starting dev server (headless)"
$proc = Start-Process -FilePath "cmd.exe" -ArgumentList "/c `"`"$gradle`" -p `"$neoforge`" runServer --console=plain > `"$log`" 2>&1`"" -PassThru -WindowStyle Hidden

$deadline = (Get-Date).AddSeconds($TimeoutSec)
$done = $false
while ((Get-Date) -lt $deadline) {
    Start-Sleep -Seconds 10
    if (Test-Path $log) {
        $text = Get-Content $log -Raw -ErrorAction SilentlyContinue
        # only real end states: server ready, hard failure, or crash report
        if ($text -match 'Done \([\d.]+s\)!|For help, type "help"|Failed to start the minecraft server|Mod loading has failed|Preparing crash report|--fml\.mods') {
            $done = $true
            break
        }
    }
}

Write-Host "== stopping"
Get-CimInstance Win32_Process -Filter "name = 'java.exe' or name = 'javaw.exe'" -ErrorAction SilentlyContinue |
    Where-Object { $_.CommandLine -match 'neoforge|minecraft' } |
    ForEach-Object { Stop-Process -Id $_.ProcessId -Force -ErrorAction SilentlyContinue }
Stop-Process -Id $proc.Id -Force -ErrorAction SilentlyContinue

Write-Host "== server log highlights"
if (Test-Path $log) {
    Select-String -Path $log -Pattern "M&A ->|Finished registering registries|Done \(|FATAL|Exception|Caused by|Preparing level|Loaded .* recipes|mna" |
        Select-Object -Last 30 | ForEach-Object { $_.Line }
}
