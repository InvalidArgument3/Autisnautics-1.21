# Run the M&A dev client headlessly: muted audio, window hidden, stray JVMs reaped first.
# Reads: neoforge/run/logs/latest.log, neoforge/run/crash-reports/
param(
    [int]$WaitSeconds = 240,
    [switch]$KeepRunning
)

$root = Split-Path -Parent $PSScriptRoot
Set-Location $root

# 1. reap stray client/server JVMs from earlier attempts
Get-CimInstance Win32_Process -Filter "name = 'javaw.exe' or name = 'java.exe'" |
    Where-Object { $_.CommandLine -match 'forgeclientdev|net.minecraft|gradle' -and $_.CreationDate -gt (Get-Date).AddHours(-6) } |
    ForEach-Object { Write-Host "reaping $($_.ProcessId)"; Stop-Process -Id $_.ProcessId -Force -ErrorAction SilentlyContinue }

# 2. mute the client before it starts
$options = "neoforge\run\options.txt"
if (Test-Path $options) {
    $text = Get-Content $options -Raw
    if ($text -match 'soundCategory_master:') {
        $text = $text -replace 'soundCategory_master:[0-9.]+', 'soundCategory_master:0.0'
    } else {
        $text += "`nsoundCategory_master:0.0`n"
    }
    Set-Content $options $text -NoNewline
}

# 3. launch the dev client
$env:JAVA_HOME = "C:\Program Files\Zulu\zulu-21"
$gradle = "C:\Users\User\.gradle\wrapper\dists\gradle-8.14.3-bin\cv11ve7ro1n3o1j4so8xd9n66\gradle-8.14.3\bin\gradle.bat"
$log = "work\run-headless.log"
$proc = Start-Process -FilePath "cmd.exe" -ArgumentList "/c `"`"$gradle`" -p neoforge runClient --console=plain > $log 2>&1`"" -PassThru -WindowStyle Hidden
Write-Host "gradle pid $($proc.Id), log $log"

# 4. hide the Minecraft window as soon as it appears
Add-Type @"
using System;
using System.Runtime.InteropServices;
public class Win32Hide {
    [DllImport("user32.dll")] public static extern bool ShowWindow(IntPtr hWnd, int nCmdShow);
}
"@
$deadline = (Get-Date).AddSeconds($WaitSeconds)
while ((Get-Date) -lt $deadline) {
    $mc = Get-Process javaw, java -ErrorAction SilentlyContinue | Where-Object { $_.MainWindowHandle -ne 0 } | Select-Object -First 1
    if ($mc) {
        [Win32Hide]::ShowWindow($mc.MainWindowHandle, 0) | Out-Null
        Write-Host "hid window of pid $($mc.Id)"
        break
    }
    Start-Sleep -Milliseconds 500
}

Write-Host "tailing $log (ctrl-c to stop; the client keeps running)"
Get-Content $log -Tail 40 -Wait
