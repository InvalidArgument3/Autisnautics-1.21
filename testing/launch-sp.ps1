# Launch Autisnautics via portablemc (offline profile) into a singleplayer world,
# multiplayer server, or title screen. Replaces the old Prism Launcher script.
param(
    [string]$World = "",
    [string]$Server = "",
    [switch]$TitleScreen,
    [string]$OfflineName = "AutisTest",
    [string]$McDir = "",
    [string]$MainDir = "",
    [string]$PortableMc = "",
    [string]$Java = "",
    [int]$XmxMB = 8192,
    [string]$Resolution = "1280x720",
    [switch]$ShowWindow,
    [switch]$Headless,
    [switch]$OfflineOnly,
    [switch]$Dry,
    [switch]$DownloadPortableMc,
    [switch]$Wait
)

. "$PSScriptRoot\lib.ps1"
Set-TestingPaths -McDir $McDir -MainDir $MainDir -PortableMc $PortableMc
Assert-SafeTestMcDir
Ensure-PortableMc -DownloadIfMissing:$DownloadPortableMc
$javaExe = Resolve-Java25 -Override $Java
$neoforgeVer = Get-NeoForgeVersion

if (-not $Dry -and -not $Server -and -not $TitleScreen -and -not $World) {
    $World = $TestWorldName
}

if (-not $Dry -and $World -and -not $Server -and -not $TitleScreen) {
    & "$PSScriptRoot\ensure-test-world.ps1" -World $World -McDir $MinecraftRoot
    if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE }
}

$existing = @(Get-MinecraftJavaProcesses) + @(Get-PortableMcProcesses)
if ($existing.Count -gt 0) {
    Write-Host "Test client already running for $MinecraftRoot (pids: $($existing.ProcessId -join ', ')). Stop it first with stop-game.ps1."
    exit 2
}

Ensure-OutDir
New-Item -ItemType Directory -Force -Path $BridgeDir | Out-Null
$volBackup = Join-Path $BridgeDir "prev_master_vol.txt"
$optionsTxt = Join-Path $MinecraftRoot "options.txt"

# Handle audio muting & pauseOnLostFocus for -Headless (restored by stop-game.ps1)
if (-not $Dry -and (Test-Path -LiteralPath $optionsTxt)) {
    $optLines = @(Get-Content -LiteralPath $optionsTxt)
    if ($Headless) {
        $prevVol = $null
        $sawPause = $false
        $updated = @($optLines | ForEach-Object {
            if ($_ -match '^soundCategory_master:(.*)$') {
                $prevVol = $Matches[1]
                "soundCategory_master:0.0"
            } elseif ($_ -match '^pauseOnLostFocus:') {
                $sawPause = $true
                "pauseOnLostFocus:false"
            } else { $_ }
        })
        if ($null -ne $prevVol -and -not (Test-Path -LiteralPath $volBackup)) {
            [System.IO.File]::WriteAllText($volBackup, $prevVol, [System.Text.UTF8Encoding]::new($false))
        } elseif ($null -eq $prevVol) {
            $updated += "soundCategory_master:0.0"
        }
        if (-not $sawPause) { $updated += "pauseOnLostFocus:false" }
        [System.IO.File]::WriteAllLines($optionsTxt, $updated, [System.Text.UTF8Encoding]::new($false))
        Write-Host "Headless mode: muted soundCategory_master and disabled pauseOnLostFocus in options.txt (saved previous vol: $prevVol)."
    } elseif ($ShowWindow -and (Test-Path -LiteralPath $volBackup)) {
        $prevVol = (Get-Content -LiteralPath $volBackup -Raw).Trim()
        $updated = @($optLines | ForEach-Object {
            if ($_ -match '^soundCategory_master:') { "soundCategory_master:$prevVol" } else { $_ }
        })
        [System.IO.File]::WriteAllLines($optionsTxt, $updated, [System.Text.UTF8Encoding]::new($false))
        Remove-Item -LiteralPath $volBackup -Force -ErrorAction SilentlyContinue
    }
}

# Prevent NeoForge's "Warnings while loading mods" screen from blocking headless Quick Play
if (-not $Dry -and $Headless) {
    $nfCfgDir = Join-Path $MinecraftRoot "config"
    $nfCfg = Join-Path $nfCfgDir "neoforge-client.toml"
    New-Item -ItemType Directory -Force -Path $nfCfgDir | Out-Null
    if (Test-Path -LiteralPath $nfCfg) {
        $nfText = Get-Content -LiteralPath $nfCfg -Raw
        if ($nfText -match '(?m)^showLoadWarnings\s*=') {
            $nfText = $nfText -replace '(?m)^showLoadWarnings\s*=.*', 'showLoadWarnings = false'
        } else {
            $nfText = $nfText.TrimEnd() + "`nshowLoadWarnings = false`n"
        }
        [System.IO.File]::WriteAllText($nfCfg, $nfText, [System.Text.UTF8Encoding]::new($false))
    } else {
        [System.IO.File]::WriteAllText($nfCfg, "showLoadWarnings = false`n", [System.Text.UTF8Encoding]::new($false))
    }
}

$jvmArgs = Get-ClientJvmArgsString -XmxMB $XmxMB
$pmcArgs = @(
    "--main-dir", $PmcDir,
    "start",
    "--mc-dir", $MinecraftRoot,
    "--jvm", $javaExe,
    "--jvm-arg=$jvmArgs",
    "--username", $OfflineName,
    "--resolution", $Resolution
)
if ($OfflineOnly) { $pmcArgs += "--fetch-exclude-all" }
if ($Dry) { $pmcArgs += "--dry" }
if ($Server) {
    if ($Server -match '^(.+):(\d+)$') {
        $pmcArgs += @("--join-server", $Matches[1], "--join-server-port", $Matches[2])
    } else {
        $pmcArgs += @("--join-server", $Server, "--join-server-port", "25565")
    }
} elseif ($World -and -not $TitleScreen) {
    $pmcArgs += @("--join-world", $World)
}
$pmcArgs += "neoforge::$neoforgeVer"

Write-Host "Launching: `"$PmcExe`" $($pmcArgs -join ' ')"
if ($Dry) {
    & $PmcExe @pmcArgs
    exit $LASTEXITCODE
}

$launchLog = Join-Path $OutDir "portablemc-launch.log"
$launchErr = Join-Path $OutDir "portablemc-launch.err.log"
$quotedArgs = ($pmcArgs | ForEach-Object {
    if ($_ -match '[\s"]') { '"' + ($_ -replace '"', '\"') + '"' } else { $_ }
}) -join ' '

$start = @{
    FilePath               = $PmcExe
    ArgumentList           = $quotedArgs
    WorkingDirectory       = $MinecraftRoot
    RedirectStandardOutput = $launchLog
    RedirectStandardError  = $launchErr
    PassThru               = $true
}
$p = Start-Process @start
[System.IO.File]::WriteAllText($ClientPidFile, [string]$p.Id, [System.Text.UTF8Encoding]::new($false))
Write-Host "portablemc PID $($p.Id) started (logs: $launchLog, $launchErr)."

if ($Wait) {
    Wait-Process -Id $p.Id
    exit $p.ExitCode
}
exit 0
