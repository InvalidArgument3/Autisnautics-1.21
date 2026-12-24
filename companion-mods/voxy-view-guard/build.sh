#!/usr/bin/env bash
set -euo pipefail

ROOT="$(cd "$(dirname "$0")" && pwd)"
REPO="$(cd "$ROOT/../.." && pwd)"
VERSION=1.0.0
OUT="$REPO/.pakku/client-overrides/mods/voxyviewguard-${VERSION}.jar"
LIB="${LIB_DIR:-$ROOT/build/deps}"
WORK="$ROOT/build/classes-work"

if [[ ! -f "$LIB/mixin-0.8.5.jar" ]]; then
  mkdir -p "$LIB"
  curl -fsSL -o "$LIB/mixin-0.8.5.jar" https://repo.spongepowered.org/repository/maven-public/org/spongepowered/mixin/0.8.5/mixin-0.8.5.jar
fi

rm -rf "$WORK"
mkdir -p "$WORK/classes"

javac --release 21 -proc:none -cp "$LIB/mixin-0.8.5.jar" -d "$WORK/classes" \
  "$ROOT/src/dev/wyseman/voxyviewguard/VoxyViewGuard.java" \
  "$ROOT/src/dev/wyseman/voxyviewguard/mixin/VoxyConfigMixin.java" \
  "$ROOT/src/dev/wyseman/voxyviewguard/mixin/ChunkBoundRendererMixin.java"

python3 - "$WORK/classes" "$ROOT/src/resources" "$OUT" <<'PY'
import pathlib, sys, zipfile
classes, resources, out = sys.argv[1:]
outp = pathlib.Path(out)
outp.parent.mkdir(parents=True, exist_ok=True)
if outp.exists():
    outp.unlink()
with zipfile.ZipFile(out, "w", compression=zipfile.ZIP_DEFLATED) as jar:
    for path in pathlib.Path(classes).rglob("*"):
        if path.is_file():
            jar.write(path, path.relative_to(classes).as_posix())
    root = pathlib.Path(resources)
    for path in root.rglob("*"):
        if path.is_file():
            jar.write(path, path.relative_to(root).as_posix())
    names = set(jar.namelist())
    for required in (
        "META-INF/neoforge.mods.toml",
        "voxyviewguard.mixins.json",
        "dev/wyseman/voxyviewguard/VoxyViewGuard.class",
        "dev/wyseman/voxyviewguard/mixin/VoxyConfigMixin.class",
        "dev/wyseman/voxyviewguard/mixin/ChunkBoundRendererMixin.class",
    ):
        if required not in names:
            raise SystemExit(f"missing {required}")
print("Built", out)
PY
