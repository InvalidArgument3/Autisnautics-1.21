# Decompile the raw 1.20.1 jar into ../src with Vineflower.
# Run from the port root:  pwsh scripts/decompile.ps1
param(
    [string]$Jar = "mna-forge-1.20.1-3.1.11-all.jar",
    [string]$Out = "src"
)

$root = Split-Path -Parent $PSScriptRoot
Set-Location $root

$libs = @(
    "libs\client-1.20.1-official.jar",
    "libs\forge-1.20.1-47.4.28-universal.jar",
    "libs\curios-forge-5.14.1+1.20.1.jar",
    "libs\geckolib-forge-1.20.1-4.8.6.jar",
    "libs\Patchouli-1.20.1-85-FORGE.jar"
)

if (Test-Path $Out) { Remove-Item $Out -Recurse -Force }

$args = @(
    "-jar", "tools\vineflower.jar",
    "-dgs=1", "-rsy=1", "-udv=1", "-ump=1", "-hdc=1",
    "-ind=    ", "-thr=12", "-log=WARN"
) + ($libs | ForEach-Object { "-e=$_" }) + @($Jar, $Out)

java @args
"decompiled $((Get-ChildItem $Out -Recurse -Filter *.java).Count) java files into $Out"
