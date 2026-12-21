# Ensure saves/<World> exists (clone from New World or any existing save).
param(
    [string]$World = "",
    [string]$McDir = ""
)

. "$PSScriptRoot\lib.ps1"
Set-TestingPaths -McDir $McDir
if (-not $World) { $World = $TestWorldName }

$dest = Join-Path $SavesDir $World
if (Test-Path -LiteralPath $dest) {
    Remove-Item -LiteralPath (Join-Path $dest "session.lock") -Force -ErrorAction SilentlyContinue
    Write-Host "Test world already exists: $World"
    exit 0
}

if (-not (Test-Path -LiteralPath $SavesDir)) {
    throw "No saves folder at $SavesDir - seed a disposable world (or run a headless dedicated server once and copy its world into saves\$World)."
}

$src = $null
$preferred = Join-Path $SavesDir "New World"
if (Test-Path -LiteralPath $preferred) {
    $src = $preferred
} else {
    $first = Get-ChildItem -LiteralPath $SavesDir -Directory -ErrorAction SilentlyContinue | Select-Object -First 1
    if ($first) { $src = $first.FullName }
}

if (-not $src) {
    throw "No world to clone in $SavesDir. Copy a disposable world into saves\$World (e.g. from a headless server boot), then re-run."
}

Write-Host "Cloning '$src' -> '$dest'"
Copy-Item -LiteralPath $src -Destination $dest -Recurse -Force
Remove-Item -LiteralPath (Join-Path $dest "session.lock") -Force -ErrorAction SilentlyContinue
Write-Host "Ready: $World"
