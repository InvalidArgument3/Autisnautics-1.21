# End-to-end: ensure world, launch Autisnautics via portablemc, watch log, optional stop.
param(
    [int]$TimeoutSec = 900,
    [string]$World = "",
    [string]$Server = "",
    [string]$OfflineName = "AutisTest",
    [string]$McDir = "",
    [string]$MainDir = "",
    [string]$Java = "",
    [int]$XmxMB = 8192,
    [string]$Resolution = "1280x720",
    [switch]$Headless,
    [switch]$ShowWindow,
    [switch]$OfflineOnly,
    [switch]$DownloadPortableMc,
    [switch]$KeepRunning
)

. "$PSScriptRoot\lib.ps1"
Set-TestingPaths -McDir $McDir -MainDir $MainDir
Ensure-OutDir

Write-Host "=== Autisnautics portablemc smoke ==="
Write-Host "mc-dir:     $MinecraftRoot"
Write-Host "main-dir:   $PmcDir"
Write-Host "portablemc: $PmcExe"
Write-Host "Target:     $(if ($Server) { "server $Server" } else { "world $(if ($World) { $World } else { $TestWorldName })" })"
Write-Host "Headless:   $Headless"
Write-Host "Timeout:    ${TimeoutSec}s"

$launchArgs = @{
    OfflineName = $OfflineName
    XmxMB       = $XmxMB
    Resolution  = $Resolution
}
if ($World) { $launchArgs["World"] = $World }
if ($Server) { $launchArgs["Server"] = $Server }
if ($McDir) { $launchArgs["McDir"] = $McDir }
if ($MainDir) { $launchArgs["MainDir"] = $MainDir }
if ($Java) { $launchArgs["Java"] = $Java }
if ($Headless) { $launchArgs["Headless"] = $true }
if ($ShowWindow) { $launchArgs["ShowWindow"] = $true }
if ($OfflineOnly) { $launchArgs["OfflineOnly"] = $true }
if ($DownloadPortableMc) { $launchArgs["DownloadPortableMc"] = $true }

& "$PSScriptRoot\launch-sp.ps1" @launchArgs
if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE }

$watchArgs = @{ TimeoutSec = $TimeoutSec }
if ($McDir) { $watchArgs["McDir"] = $McDir }
if ($MainDir) { $watchArgs["MainDir"] = $MainDir }
if (-not $KeepRunning) { $watchArgs["StopWhenDone"] = $true }

& "$PSScriptRoot\watch-smoke.ps1" @watchArgs
exit $LASTEXITCODE
