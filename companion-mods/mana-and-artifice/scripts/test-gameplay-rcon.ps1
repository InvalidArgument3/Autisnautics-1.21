# Headless gameplay smoke test: ModDevGradle dedicated server + RCON-driven M&A commands.
# Exercises blocks, summonable mobs, the mod's command tree and item/registry lookups, then reports
# exceptions the commands produced. 53 of M&A's entity types are deliberately .noSummon() (spell
# projectiles etc.), so the summon targets here are mobs.
param(
    [int]$TimeoutSec = 420,
    [string]$RconPassword = "mna"
)

$ErrorActionPreference = "Continue"
$port = Split-Path -Parent $PSScriptRoot
$neoforge = Join-Path $port "neoforge"
$run = Join-Path $neoforge "run"
$work = Join-Path $port "work"
New-Item -ItemType Directory -Force -Path $work | Out-Null
$log = Join-Path $port "work\server-gameplay.log"
Set-Location $neoforge

New-Item -ItemType Directory -Force -Path $run | Out-Null
Set-Content (Join-Path $run "eula.txt") "eula=true"
Set-Content (Join-Path $run "server.properties") @"
level-name=world
online-mode=false
max-players=1
spawn-protection=0
view-distance=6
simulation-distance=6
enable-command-block=true
enable-rcon=true
rcon.port=25575
rcon.password=$RconPassword
"@

function Say($m) { Write-Host "== $m" }

Say "reaping stray JVMs"
Get-CimInstance Win32_Process -Filter "name = 'java.exe' or name = 'javaw.exe'" -ErrorAction SilentlyContinue |
    Where-Object { $_.CommandLine -match 'neoforge|minecraft|gradle' } |
    ForEach-Object { Stop-Process -Id $_.ProcessId -Force -ErrorAction SilentlyContinue }
Start-Sleep -Seconds 2

# fresh world each run so setblock/fill results are deterministic
if (Test-Path (Join-Path $run "world")) { Remove-Item (Join-Path $run "world") -Recurse -Force }

Say "starting the dev server"
$env:JAVA_HOME = "C:\Program Files\Zulu\zulu-21"
$gradle = "C:\Users\User\.gradle\wrapper\dists\gradle-8.14.3-bin\cv11ve7ro1n3o1j4so8xd9n66\gradle-8.14.3\bin\gradle.bat"
$proc = Start-Process -FilePath "cmd.exe" -ArgumentList "/c `"`"$gradle`" -p `"$neoforge`" runServer --console=plain > `"$log`" 2>&1`"" -PassThru -WindowStyle Hidden

Say "waiting for 'Done'"
$deadline = (Get-Date).AddSeconds($TimeoutSec)
$up = $false
while ((Get-Date) -lt $deadline) {
    Start-Sleep -Seconds 8
    if (Test-Path $log) {
        $text = Get-Content $log -Raw -ErrorAction SilentlyContinue
        if ($text -match 'Done \([\d.]+s\)!') { $up = $true; break }
        if ($text -match 'Mod loading has failed|Failed to start the minecraft server') { break }
    }
}
if (-not $up) { Say "server did not come up"; Get-Content $log -Tail 20; exit 1 }

function Send-Rcon {
    param([string]$Command, [int]$Id = 7)
    $client = New-Object System.Net.Sockets.TcpClient("127.0.0.1", 25575)
    $stream = $client.GetStream()
    function Write-Packet($id, $type, $body) {
        $bytes = [Text.Encoding]::UTF8.GetBytes($body)
        $len = 4 + 4 + $bytes.Length + 2
        $buf = New-Object System.IO.MemoryStream
        $w = New-Object System.IO.BinaryWriter($buf)
        $w.Write([int]$len); $w.Write([int]$id); $w.Write([int]$type); $w.Write($bytes); $w.Write([byte]0); $w.Write([byte]0)
        $w.Flush()
        $stream.Write($buf.ToArray(), 0, $buf.Length)
        $w.Close()
    }
    function Read-Packet {
        $hdr = New-Object byte[] 4
        $read = 0
        while ($read -lt 4) { $n = $stream.Read($hdr, $read, 4 - $read); if ($n -le 0) { return "" }; $read += $n }
        $len = [BitConverter]::ToInt32($hdr, 0)
        $body = New-Object byte[] $len
        $read = 0
        while ($read -lt $len) { $n = $stream.Read($body, $read, $len - $read); if ($n -le 0) { break }; $read += $n }
        return [Text.Encoding]::UTF8.GetString($body, 8, [Math]::Max(0, $len - 10))
    }
    Write-Packet 1 3 $RconPassword
    Read-Packet | Out-Null
    Write-Packet $Id 2 $Command
    $response = Read-Packet
    $client.Close()
    return $response
}

$commands = @(
    "list",
    "time set day",
    "forceload add -32 -32 32 32",
    "setblock 0 80 0 mna:vinteum_ore",
    "setblock 2 80 0 mna:mana_resevoir",
    "setblock 4 80 0 mna:eldrin_altar",
    "setblock 6 80 0 mna:chimerite_crystal_blue",
    "fill 0 79 4 6 79 4 mna:chimerite_block",
    "summon mna:pixie 0 81 8",
    "summon mna:faerie_light 2 81 8",
    "summon mna:demon_stone 4 81 8",
    "summon mna:construct_assembly_stand 6 81 8",
    "data get entity @e[type=mna:pixie,limit=1] Pos",
    "tp @e[type=mna:pixie,limit=1] 0 82 0",
    "kill @e[type=mna:faerie_light]",
    "mna progression level 5",
    "mna progression faction council",
    "help mna"
)

$failures = 0
foreach ($cmd in $commands) {
    $response = Send-Rcon -Command $cmd
    $status = if ($response -match "Unknown|error|failed|Expected|Incorrect|Can't|No entity") { "FAIL" } else { "ok  " }
    if ($status -eq "FAIL") { $failures++ }
    Write-Host ("   [$status] /{0}  ->  {1}" -f $cmd, ($response -replace "`r?`n", " | "))
    Start-Sleep -Milliseconds 600
}

Say "M&A exceptions raised while running the commands:"
Select-String -Path $log -Pattern "com\.mna" | Where-Object { $_.Line -match "Exception|ERROR|Caused by" } |
    Select-Object -Last 20 | ForEach-Object { $_.Line }

Say "stopping"
Send-Rcon -Command "stop" | Out-Null
Start-Sleep -Seconds 6
Get-CimInstance Win32_Process -Filter "name = 'java.exe' or name = 'javaw.exe'" -ErrorAction SilentlyContinue |
    Where-Object { $_.CommandLine -match 'neoforge|minecraft' } |
    ForEach-Object { Stop-Process -Id $_.ProcessId -Force -ErrorAction SilentlyContinue }
Stop-Process -Id $proc.Id -Force -ErrorAction SilentlyContinue
Say "$failures command(s) reported an error"
