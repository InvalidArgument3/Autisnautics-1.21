# Shared paths and process helpers for Autisnautics portablemc automated tests (Windows).
# Replaces Prism Launcher with portablemc (https://github.com/theorzr/portablemc).
# Never mutates the live Prism instance or disturbs unrelated Minecraft/Prism processes.
$ErrorActionPreference = "Stop"

$script:TestingRoot = $PSScriptRoot
$script:RepoRoot = Split-Path $TestingRoot -Parent
$script:PmcVersion = "5.0.6"
$script:PmcUrl = "https://github.com/theorzr/portablemc/releases/download/v$($script:PmcVersion)/portablemc-$($script:PmcVersion)-windows-x86_64-msvc.zip"
$script:DefaultNeoForge = "21.1.265"
$script:TestWorldName = "AutisTest"

function Set-TestingPaths {
    param(
        [string]$McDir = "",
        [string]$MainDir = "",
        [string]$PortableMc = ""
    )
    if ($McDir) {
        $script:MinecraftRoot = $McDir
    } elseif ($env:AUTIS_MC_DIR) {
        $script:MinecraftRoot = $env:AUTIS_MC_DIR
    } else {
        $script:MinecraftRoot = $script:RepoRoot
    }

    if ($MainDir) {
        $script:PmcDir = $MainDir
    } elseif ($env:AUTIS_PMC_DIR) {
        $script:PmcDir = $env:AUTIS_PMC_DIR
    } else {
        $script:PmcDir = Join-Path $env:LOCALAPPDATA "autis-portablemc"
    }

    if ($PortableMc) {
        $script:PmcExe = $PortableMc
    } elseif ($env:AUTIS_PMC_EXE) {
        $script:PmcExe = $env:AUTIS_PMC_EXE
    } else {
        $localBin = Join-Path $script:PmcDir "portablemc.exe"
        if (Test-Path -LiteralPath $localBin) {
            $script:PmcExe = $localBin
        } else {
            $cmd = Get-Command portablemc -ErrorAction SilentlyContinue
            if ($cmd) { $script:PmcExe = $cmd.Source } else { $script:PmcExe = $localBin }
        }
    }

    $script:SavesDir = Join-Path $script:MinecraftRoot "saves"
    $script:LogsDir = Join-Path $script:MinecraftRoot "logs"
    $script:CrashDir = Join-Path $script:MinecraftRoot "crash-reports"
    $script:OutDir = Join-Path $script:MinecraftRoot "testing\out"
    $script:BridgeDir = Join-Path $script:MinecraftRoot "testing\bridge"
    $script:ClientPidFile = Join-Path $script:OutDir "client.pid"
}

# Initialize defaults on dot-source.
Set-TestingPaths

function Assert-SafeTestMcDir {
    $norm = $script:MinecraftRoot.Replace('/', '\').TrimEnd('\')
    if ($norm -match '(?i)\\Prism Launcher\\instances\\Autisnautics 1\.21(\\|$)') {
        throw "Refusing to run automated tests directly against the live Prism instance ($norm). Pass -McDir or set AUTIS_MC_DIR to an isolated test copy."
    }
}

function Ensure-PortableMc {
    param([switch]$DownloadIfMissing)
    if (Test-Path -LiteralPath $script:PmcExe) {
        $ver = (& $script:PmcExe --version 2>&1 | Select-Object -First 1)
        Write-Host "portablemc: $($script:PmcExe) ($ver)"
        Write-Host "main-dir:   $($script:PmcDir)"
        Write-Host "mc-dir:     $($script:MinecraftRoot)"
        return
    }
    if (-not $DownloadIfMissing) {
        throw "portablemc not found at $($script:PmcExe). Install v$($script:PmcVersion) from $($script:PmcUrl) into $($script:PmcDir), pass -DownloadPortableMc, or set AUTIS_PMC_EXE."
    }
    New-Item -ItemType Directory -Force -Path $script:PmcDir | Out-Null
    $zipPath = Join-Path $script:PmcDir "portablemc-$($script:PmcVersion).zip"
    $tmpDir = Join-Path $script:PmcDir ".extract-tmp"
    Write-Host "Downloading portablemc v$($script:PmcVersion) -> $zipPath"
    Invoke-WebRequest -Uri $script:PmcUrl -OutFile $zipPath -UseBasicParsing
    if (Test-Path -LiteralPath $tmpDir) { Remove-Item -LiteralPath $tmpDir -Recurse -Force }
    Expand-Archive -LiteralPath $zipPath -DestinationPath $tmpDir -Force
    $found = Get-ChildItem -LiteralPath $tmpDir -Recurse -File -Filter "portablemc.exe" | Select-Object -First 1
    if (-not $found) { throw "portablemc.exe not found inside $zipPath" }
    $dest = Join-Path $script:PmcDir "portablemc.exe"
    Copy-Item -LiteralPath $found.FullName -Destination $dest -Force
    Remove-Item -LiteralPath $tmpDir -Recurse -Force -ErrorAction SilentlyContinue
    Remove-Item -LiteralPath $zipPath -Force -ErrorAction SilentlyContinue
    $script:PmcExe = $dest
    $ver = (& $script:PmcExe --version 2>&1 | Select-Object -First 1)
    Write-Host "Installed portablemc: $($script:PmcExe) ($ver)"
}

function Resolve-Java25 {
    param([string]$Override = "")
    $candidates = @()
    if ($Override) { $candidates += $Override }
    if ($env:AUTIS_JAVA_EXE) { $candidates += $env:AUTIS_JAVA_EXE }
    if ($env:JAVA_HOME) { $candidates += (Join-Path $env:JAVA_HOME "bin\java.exe") }
    $globs = @(
        "C:\Program Files\Zulu\zulu-25*\bin\java.exe",
        "C:\Program Files\Eclipse Adoptium\jre-25*\bin\java.exe",
        "C:\Program Files\Eclipse Adoptium\jdk-25*\bin\java.exe",
        "C:\Program Files\Java\jdk-25*\bin\java.exe"
    )
    foreach ($g in $globs) {
        $found = Get-Item -Path $g -ErrorAction SilentlyContinue | Sort-Object FullName -Descending | Select-Object -First 1
        if ($found) { $candidates += $found.FullName }
    }
    $pathJava = Get-Command java.exe -ErrorAction SilentlyContinue
    if ($pathJava) { $candidates += $pathJava.Source }

    foreach ($c in $candidates) {
        if (-not $c -or -not (Test-Path -LiteralPath $c)) { continue }
        $vLine = (& $c -version 2>&1 | Select-Object -First 1) -as [string]
        if ($Override -or $c -eq $env:AUTIS_JAVA_EXE -or ($vLine -match '"25(\.|\+|")')) {
            return $c
        }
    }
    throw "Java 25 not found (Autisnautics 1.21 requires Java 25). Pass -Java <path\to\java.exe> or set AUTIS_JAVA_EXE."
}

function Get-NeoForgeVersion {
    foreach ($lockPath in @(
        (Join-Path $script:MinecraftRoot "pakku-lock.json"),
        (Join-Path $script:RepoRoot "pakku-lock.json")
    )) {
        if (Test-Path -LiteralPath $lockPath) {
            try {
                $obj = Get-Content -LiteralPath $lockPath -Raw | ConvertFrom-Json
                if ($obj.loaders.neoforge) { return [string]$obj.loaders.neoforge }
            } catch {}
        }
    }
    return $script:DefaultNeoForge
}

function Get-ClientJvmArgsString {
    param([int]$XmxMB = 8192)
    $xms = [Math]::Min(2048, $XmxMB)
    @(
        "-Xms${xms}M",
        "-Xmx${XmxMB}M",
        "-XX:+UnlockExperimentalVMOptions",
        "-XX:+UseG1GC",
        "-XX:G1NewSizePercent=20",
        "-XX:G1ReservePercent=20",
        "-XX:MaxGCPauseMillis=50",
        "-XX:G1HeapRegionSize=32M"
    ) -join ","
}

function Get-LatestLogPath {
    Join-Path $script:LogsDir "latest.log"
}

function Ensure-OutDir {
    New-Item -ItemType Directory -Force -Path $script:OutDir | Out-Null
}

function Get-TrackedLauncherPid {
    if (-not (Test-Path -LiteralPath $script:ClientPidFile)) { return $null }
    $raw = (Get-Content -LiteralPath $script:ClientPidFile -Raw -ErrorAction SilentlyContinue)
    if ($raw -and $raw.Trim() -match '^\d+$') {
        $procId = [int]$raw.Trim()
        if (Get-Process -Id $procId -ErrorAction SilentlyContinue) { return $procId }
    }
    return $null
}

function Get-PortableMcProcesses {
    $mc = $script:MinecraftRoot
    $tracked = Get-TrackedLauncherPid
    Get-CimInstance Win32_Process -Filter "Name = 'portablemc.exe'" -ErrorAction SilentlyContinue |
        Where-Object {
            ($tracked -and $_.ProcessId -eq $tracked) -or
            ($_.CommandLine -and $_.CommandLine -like "*$mc*")
        }
}

function Get-MinecraftJavaProcesses {
    # Match ONLY Java processes belonging to THIS test copy's $MinecraftRoot or our portablemc wrapper.
    # Never touches unrelated Prism/Minecraft sessions on the host.
    $mc = $script:MinecraftRoot
    $pmcPids = @((Get-PortableMcProcesses | ForEach-Object { $_.ProcessId }))
    $tracked = Get-TrackedLauncherPid
    if ($tracked -and ($pmcPids -notcontains $tracked)) { $pmcPids += $tracked }

    Get-CimInstance Win32_Process -Filter "Name = 'javaw.exe' OR Name = 'java.exe'" -ErrorAction SilentlyContinue |
        Where-Object {
            $cl = $_.CommandLine
            if (-not $cl) { return $false }
            if ($cl -like "*redhat.java*" -or $cl -like "*jdt.ls*" -or $cl -like "*LanguageServer*") {
                return $false
            }
            if ($pmcPids -contains $_.ParentProcessId) { return $true }
            if ($cl -like "*$mc*") { return $true }
            $false
        }
}

function Stop-MinecraftGame {
    param([int]$TimeoutSec = 30)
    foreach ($p in @(Get-MinecraftJavaProcesses)) {
        try { Stop-Process -Id $p.ProcessId -Force -ErrorAction SilentlyContinue } catch {}
    }
    foreach ($p in @(Get-PortableMcProcesses)) {
        try { Stop-Process -Id $p.ProcessId -Force -ErrorAction SilentlyContinue } catch {}
    }
    $deadline = (Get-Date).AddSeconds($TimeoutSec)
    while ((Get-Date) -lt $deadline) {
        if (-not (Get-MinecraftJavaProcesses) -and -not (Get-PortableMcProcesses)) { break }
        Start-Sleep -Seconds 1
    }
    Remove-Item -LiteralPath $script:ClientPidFile -Force -ErrorAction SilentlyContinue
    if (Test-Path -LiteralPath $script:SavesDir) {
        Get-ChildItem -LiteralPath $script:SavesDir -Directory -ErrorAction SilentlyContinue | ForEach-Object {
            Remove-Item -LiteralPath (Join-Path $_.FullName "session.lock") -Force -ErrorAction SilentlyContinue
        }
    }
    return (-not [bool](Get-MinecraftJavaProcesses)) -and (-not [bool](Get-PortableMcProcesses))
}
