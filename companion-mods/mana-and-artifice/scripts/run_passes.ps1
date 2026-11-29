# Run the whole porting pipeline in order.
# Each pass is idempotent: re-running them on an already-ported tree is (nearly) a no-op.
param(
    [string]$CompileLog = "..\work\compile.log"
)

$root = Split-Path -Parent $PSScriptRoot
Set-Location $root

Write-Host "== 0. sync port shims (com.mna.port) - two-way, never clobbers newer tree code"
py scripts\sync_shims.py

Write-Host "== 1. loader namespace (Forge -> NeoForge)"
py scripts\rewrite_packages.py

Write-Host "== 2. mechanical API rewrites"
py scripts\rewrite_api.py

Write-Host "== 3. @ObjectHolder -> registry lookups"
py scripts\rewrite_objectholders.py

Write-Host "== 4. ItemStack NBT + VertexConsumer builders"
py scripts\rewrite_tags.py

Write-Host "== 5. moved imports (needs work\classpath.txt from the printClasspath task)"
py scripts\fix_imports.py

Write-Host "== 6. imports introduced by the passes"
py scripts\ensure_imports.py

if (Test-Path $CompileLog) {
    Write-Host "== 7. line fixes driven by the last javac log"
    py scripts\fix_from_log.py $CompileLog
}

Write-Host "done. compile with:"
Write-Host '  cd neoforge; $env:JAVA_HOME="C:\Program Files\Zulu\zulu-21"; gradle -p . compileJava'
