# Poll latest.log until world join / timeout; write a JSON report under testing/out.
param(
    [int]$TimeoutSec = 900,
    [int]$PollMs = 2000,
    [string]$McDir = "",
    [string]$MainDir = "",
    [switch]$StopWhenDone
)

. "$PSScriptRoot\lib.ps1"
Set-TestingPaths -McDir $McDir -MainDir $MainDir
Ensure-OutDir

$logPath = Get-LatestLogPath
$deadline = (Get-Date).AddSeconds($TimeoutSec)
$reportPath = Join-Path $OutDir ("smoke-{0:yyyyMMdd-HHmmss}.json" -f (Get-Date))

# Clear stale "success" if log is old - wait for a fresh log after launch.
$launchMark = Get-Date
$sawFreshLog = $false

$successPatterns = @(
    "Joined the game",
    "logged in with entity id",
    "Changing view distance",
    "Loaded \d+ advancements",
    "Integrated server started",
    "Saving chunks for level"
)

$failHardPatterns = @(
    "---- Minecraft Crash Report ----",
    "Failed to load registries due to above errors",
    "\]: Fatal errors were detected",
    "Netty Epoll Server IO .* EXCEPTION",
    "Reported exception thrown!"
)

# Registry/datapack/worldgen load failures plus client world-load failures. Keep in sync with
# LOADING_ERROR_RE in testing/bc250/lib.sh.
$loadingPatterns = @(
    "Failed to load registries",
    "Registry loading errors",
    "Unbound values in registry",
    "Failed to load (configured_)?feature",
    "Failed to load worldgen",
    "Failed to load (biome|structure|density_function|noise|processor_list|template_pool)",
    "Unknown block",
    "Failed to parse (data file|worldgen|configured_feature|placed_feature|biome_modifier)",
    "Couldn't parse element",
    "RegistryDataLoader",
    "Failed to load (world|level)",
    "Failed to create a world"
)

function Get-MatchingLines {
    param([string]$Path, [string[]]$Patterns, [int]$Tail = 8000)
    if (-not (Test-Path $Path)) { return @() }
    $text = Get-Content $Path -Tail $Tail -ErrorAction SilentlyContinue
    if (-not $text) { return @() }
    $hits = @()
    foreach ($line in $text) {
        foreach ($pat in $Patterns) {
            if ($line -match $pat) { $hits += $line; break }
        }
    }
    return $hits
}

function Get-LoadingErrorLines {
    param([string]$Path, [int]$MaxLines = 25)
    if (-not (Test-Path $Path)) { return @() }
    $hits = @(Get-MatchingLines -Path $Path -Patterns $loadingPatterns |
        Where-Object { $_ -notmatch 'LootDataType' } |
        ForEach-Object { $_ -replace '^\[[0-9A-Za-z: .]*\] ', '' } |
        Sort-Object -Unique |
        ForEach-Object { if ($_.Length -gt 260) { $_.Substring(0, 260) } else { $_ } } |
        Select-Object -First $MaxLines)
    return $hits
}

function Get-ErrorSummary {
    param([string]$Path)
    if (-not (Test-Path $Path)) { return @{ fatal = @(); error = @(); registry = @() } }
    $tail = Get-Content $Path -Tail 12000 -ErrorAction SilentlyContinue
    $fatal = @($tail | Where-Object { $_ -match '\[.*/FATAL\]|Reported exception thrown|Crash Report' } | Select-Object -Last 40)
    $error = @($tail | Where-Object { $_ -match '\[.*/ERROR\]' } | Select-Object -Last 80)
    $registry = @($tail | Where-Object { $_ -match 'Registry loading errors|Unbound values in registry' } | Select-Object -Last 20)
    return @{ fatal = $fatal; error = $error; registry = $registry }
}

Write-Host "Watching $logPath (timeout ${TimeoutSec}s)"
$result = "timeout"
$successHits = @()
$failHits = @()
$loadingHits = @()

while ((Get-Date) -lt $deadline) {
    if (Test-Path $logPath) {
        $logTime = (Get-Item $logPath).LastWriteTime
        if ($logTime -ge $launchMark.AddSeconds(-5)) { $sawFreshLog = $true }

        if ($sawFreshLog) {
            $failHits = @(Get-MatchingLines -Path $logPath -Patterns $failHardPatterns)
            if ($failHits.Count -gt 0) {
                $result = "crash"
                break
            }
            $successHits = @(Get-MatchingLines -Path $logPath -Patterns $successPatterns)
            if ($successHits.Count -gt 0) {
                # Give recipes/datapacks a moment to finish dumping errors after join
                Start-Sleep -Seconds 8
                $failHits = @(Get-MatchingLines -Path $logPath -Patterns $failHardPatterns)
                if ($failHits.Count -gt 0) { $result = "crash" } else { $result = "ok" }
                break
            }
            $loadingHits = @(Get-LoadingErrorLines -Path $logPath)
            if ($loadingHits.Count -gt 0) {
                $result = "loading-error"
                break
            }
        }
    }

    $proc = @(Get-MinecraftJavaProcesses) + @(Get-PortableMcProcesses)
    if ($sawFreshLog -and $proc.Count -eq 0) {
        $result = "exited"
        break
    }

    Start-Sleep -Milliseconds $PollMs
}

if ($result -eq "loading-error" -or $result -eq "timeout") {
    $loadingHits = @(Get-LoadingErrorLines -Path $logPath)
}

$summary = Get-ErrorSummary -Path $logPath
$crashes = @()
if (Test-Path $CrashDir) {
    $crashes = @(Get-ChildItem $CrashDir -Filter "crash-*.txt" |
        Where-Object { $_.LastWriteTime -ge $launchMark.AddMinutes(-5) } |
        Sort-Object LastWriteTime -Descending |
        Select-Object -First 3 -ExpandProperty Name)
}

$report = [ordered]@{
    result         = $result
    timestamp      = (Get-Date).ToString("o")
    mc_dir         = $MinecraftRoot
    world          = $TestWorldName
    log            = $logPath
    success_hits   = $successHits | Select-Object -Last 10
    fail_hits      = $failHits | Select-Object -Last 20
    fatal_tail     = $summary.fatal
    error_tail     = $summary.error
    registry_tail  = $summary.registry
    loading_errors = $loadingHits
    crash_reports  = $crashes
    timeout_sec    = $TimeoutSec
}

$report | ConvertTo-Json -Depth 5 | Set-Content -Path $reportPath -Encoding utf8
Write-Host "Result: $result"
Write-Host "Report: $reportPath"
if ($summary.fatal.Count) {
    Write-Host "--- FATAL (tail) ---"
    $summary.fatal | Select-Object -Last 15 | ForEach-Object { Write-Host $_ }
}
if ($summary.registry.Count) {
    Write-Host "--- REGISTRY ---"
    $summary.registry | ForEach-Object { Write-Host $_ }
}
if ($loadingHits.Count) {
    Write-Host "--- LOADING ERRORS ---"
    $loadingHits | ForEach-Object { Write-Host $_ }
}
if ($summary.error.Count) {
    Write-Host "--- ERROR count: $($summary.error.Count) (last 10) ---"
    $summary.error | Select-Object -Last 10 | ForEach-Object { Write-Host $_ }
}

if ($StopWhenDone) {
    Write-Host "Stopping game..."
    Stop-MinecraftGame | Out-Null
}

if ($result -eq "ok") { exit 0 }
if ($result -eq "crash" -or $result -eq "exited" -or $result -eq "loading-error") { exit 1 }
exit 3
