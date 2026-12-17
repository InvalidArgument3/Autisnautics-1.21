#!/usr/bin/env bash
# Build the client-only bossbar-guard mod against Mojmap Minecraft 1.21.1 and
# Infernal Mobs 1.21.1.3NF.
set -euo pipefail

ROOT="$(cd "$(dirname "$0")" && pwd)"
REPO="$(cd "$ROOT/../.." && pwd)"
VERSION=1.0.0
OUT="$REPO/.pakku/client-overrides/mods/bossbarguard-${VERSION}.jar"
INFERNAL_SHA1=b5f0dae19f55e89980e4590a86f30fc2731bcf99
LIB="${LIB_DIR:-$ROOT/build/deps}"
WORK="$ROOT/build/classes-work"
NAMED="$LIB/client-1.21.1-mojmap.jar"
INFERNAL="$LIB/infernalmobs-1.21.1.3NF.jar"

SEP=":"
PATH_CONV=""
case "$(uname -s)" in
  MINGW*|MSYS*|CYGWIN*)
    SEP=";"
    PATH_CONV="cygpath -m"
    ;;
esac

native_path() {
  if [[ -n "$PATH_CONV" ]]; then
    $PATH_CONV "$1"
  else
    printf '%s\n' "$1"
  fi
}

fetch() {
  local dest="$1" url="$2"
  if [[ ! -f "$dest" ]]; then
    mkdir -p "$(dirname "$dest")"
    curl -fsSL -o "$dest" "$url"
  fi
}

fetch "$LIB/mixin-0.8.5.jar" https://repo.spongepowered.org/repository/maven-public/org/spongepowered/mixin/0.8.5/mixin-0.8.5.jar
fetch "$LIB/slf4j-api-2.0.9.jar" https://repo1.maven.org/maven2/org/slf4j/slf4j-api/2.0.9/slf4j-api-2.0.9.jar
fetch "$LIB/asm-9.7.1.jar" https://repo1.maven.org/maven2/org/ow2/asm/asm/9.7.1/asm-9.7.1.jar
fetch "$LIB/asm-tree-9.7.1.jar" https://repo1.maven.org/maven2/org/ow2/asm/asm-tree/9.7.1/asm-tree-9.7.1.jar
fetch "$LIB/asm-commons-9.7.1.jar" https://repo1.maven.org/maven2/org/ow2/asm/asm-commons/9.7.1/asm-commons-9.7.1.jar
fetch "$INFERNAL" https://edge.forgecdn.net/files/6130/429/infernalmobs-1.21.1.3NF.jar
infernal_sha="$(sha1sum "$INFERNAL" | awk '{print $1}')"
if [[ "$infernal_sha" != "$INFERNAL_SHA1" ]]; then
  echo "InfernalMobs hash mismatch: $infernal_sha" >&2
  exit 1
fi

fetch "$LIB/art-2.0.3-all.jar" https://maven.neoforged.net/releases/net/neoforged/AutoRenamingTool/2.0.3/AutoRenamingTool-2.0.3-all.jar
if [[ ! -f "$NAMED" ]]; then
  fetch "$LIB/client-1.21.1.jar" https://piston-data.mojang.com/v1/objects/30c73b1c5da787909b2f73340419fdf13b9def88/client.jar
  fetch "$LIB/client-1.21.1-mappings.txt" https://piston-data.mojang.com/v1/objects/2244b6f072256667bcd9a73df124d6c58de77992/client.txt
  client_sha="$(sha1sum "$LIB/client-1.21.1.jar" | awk '{print $1}')"
  map_sha="$(sha1sum "$LIB/client-1.21.1-mappings.txt" | awk '{print $1}')"
  if [[ "$client_sha" != "30c73b1c5da787909b2f73340419fdf13b9def88" || "$map_sha" != "2244b6f072256667bcd9a73df124d6c58de77992" ]]; then
    echo "Minecraft client or mappings hash mismatch: $client_sha $map_sha" >&2
    exit 1
  fi
  java -jar "$LIB/art-2.0.3-all.jar" \
    --input "$LIB/client-1.21.1.jar" \
    --output "$NAMED" \
    --names "$LIB/client-1.21.1-mappings.txt" \
    --reverse \
    --threads 4 >/dev/null
fi

rm -rf "$WORK"
mkdir -p "$WORK/classes" "$WORK/test"
CP="$(native_path "$NAMED")${SEP}$(native_path "$INFERNAL")${SEP}$(native_path "$LIB/mixin-0.8.5.jar")${SEP}$(native_path "$LIB/slf4j-api-2.0.9.jar")${SEP}$(native_path "$LIB/asm-tree-9.7.1.jar")"

find "$ROOT/src/dev" -name '*.java' | while IFS= read -r src; do native_path "$src"; done > "$WORK/sources.list"
javac --release 21 -proc:none -cp "$CP" -d "$(native_path "$WORK/classes")" "@$(native_path "$WORK/sources.list")"

javac --release 21 -cp "$(native_path "$WORK/classes")${SEP}$(native_path "$LIB/slf4j-api-2.0.9.jar")" -d "$(native_path "$WORK/test")" \
  "$(native_path "$ROOT/src/test/dev/wyseman/bossbarguard/BossBarGuardPolicyTest.java")"
java -cp "$(native_path "$WORK/classes")${SEP}$(native_path "$WORK/test")${SEP}$(native_path "$LIB/slf4j-api-2.0.9.jar")" \
  dev.wyseman.bossbarguard.BossBarGuardPolicyTest

javac --release 21 -cp "$(native_path "$LIB/asm-9.7.1.jar")${SEP}$(native_path "$LIB/asm-tree-9.7.1.jar")" -d "$(native_path "$WORK/test")" \
  "$(native_path "$ROOT/src/test/dev/wyseman/bossbarguard/MixinAudit.java")"
java -cp "$(native_path "$WORK/test")${SEP}$(native_path "$LIB/asm-9.7.1.jar")${SEP}$(native_path "$LIB/asm-tree-9.7.1.jar")" \
  dev.wyseman.bossbarguard.MixinAudit \
  "$(native_path "$WORK/classes")" "$(native_path "$ROOT/src/resources/bossbarguard.mixins.json")" "$(native_path "$NAMED")" "$(native_path "$INFERNAL")"

PYTHON="python3"
command -v "$PYTHON" >/dev/null 2>&1 || PYTHON="python"

"$PYTHON" - "$(native_path "$WORK/classes")" "$(native_path "$ROOT/src/resources")" "$(native_path "$OUT")" <<'PY'
import json, pathlib, sys, zipfile
classes, resources, out = sys.argv[1:]
outp = pathlib.Path(out)
outp.parent.mkdir(parents=True, exist_ok=True)
if outp.exists():
    outp.unlink()
with zipfile.ZipFile(out, "w", compression=zipfile.ZIP_DEFLATED) as jar:
    for path in sorted(pathlib.Path(classes).rglob("*")):
        if path.is_file():
            jar.write(path, path.relative_to(classes).as_posix())
    root = pathlib.Path(resources)
    for path in sorted(root.rglob("*")):
        if path.is_file():
            jar.write(path, path.relative_to(root).as_posix())
with zipfile.ZipFile(out, "r") as jar:
    names = set(jar.namelist())
    for required in (
        "META-INF/neoforge.mods.toml",
        "bossbarguard.mixins.json",
        "dev/wyseman/bossbarguard/BossBarGuardPolicy.class",
        "dev/wyseman/bossbarguard/BossBarGuardMixinPlugin.class",
        "dev/wyseman/bossbarguard/mixin/BossHealthOverlayAccessor.class",
        "dev/wyseman/bossbarguard/mixin/BossHealthOverlayHandlerMixin.class",
        "dev/wyseman/bossbarguard/mixin/InfernalOverlayBossBarMixin.class",
    ):
        if required not in names:
            raise SystemExit(f"missing {required}")
    for banned in ("atomicstryker/", "com/mojang/", "net/minecraft/", "org/slf4j/", "org/spongepowered/"):
        if any(name.startswith(banned) for name in names):
            raise SystemExit(f"dependency leaked: {banned}")
    toml = jar.read("META-INF/neoforge.mods.toml").decode()
    if 'version = "1.0.0"' not in toml or 'side = "CLIENT"' not in toml:
        raise SystemExit("toml version or client side is wrong")
    mixin = json.loads(jar.read("bossbarguard.mixins.json"))
    expected = [
        "BossHealthOverlayAccessor",
        "BossHealthOverlayHandlerMixin",
        "InfernalOverlayBossBarMixin",
    ]
    if mixin.get("client") != expected or "mixins" in mixin or "server" in mixin:
        raise SystemExit("mixin config is not client-only")
print("wrote", out, "entries", len(names))
PY

sha1sum "$OUT"
