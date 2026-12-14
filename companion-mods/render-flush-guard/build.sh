#!/usr/bin/env bash
# Build the client-only render flush guard against the shipped KubeJS and
# Iris jars and a Mojmap Minecraft 1.21.1 client. Those jars are audit /
# compile inputs only and are not copied into the mod jar.
#
# Jar locations default to $REPO/mods (pakku-managed); override with
# KUBEJS_JAR / IRIS_JAR. Set SKIP_SHA1=1 to skip the lock hashes.
set -euo pipefail

ROOT="$(cd "$(dirname "$0")" && pwd)"
REPO="$(cd "$ROOT/../.." && pwd)"
VERSION=1.0.2
OUT="$REPO/.pakku/client-overrides/mods/renderflushguard-${VERSION}.jar"

LIB="${LIB_DIR:-$ROOT/build/deps}"
WORK="$ROOT/build/classes-work"
NAMED="$LIB/client-1.21.1-mojmap.jar"

if [[ -n "${JAVA_HOME:-}" && -x "$JAVA_HOME/bin/javac" ]]; then
  JAVAC="$JAVA_HOME/bin/javac"; JAVA="$JAVA_HOME/bin/java"
elif [[ -x "$HOME/.var/app/org.prismlauncher.PrismLauncher/data/PrismLauncher/java/temurin-25/bin/javac" ]]; then
  JAVAC="$HOME/.var/app/org.prismlauncher.PrismLauncher/data/PrismLauncher/java/temurin-25/bin/javac"
  JAVA="$HOME/.var/app/org.prismlauncher.PrismLauncher/data/PrismLauncher/java/temurin-25/bin/java"
else
  JAVAC=javac; JAVA=java
fi

KUBEJS_JAR="${KUBEJS_JAR:-$REPO/mods/kubejs-neoforge-2101.7.2-build.381.jar}"
IRIS_JAR="${IRIS_JAR:-$REPO/mods/iris-neoforge-1.8.14-beta.1+mc1.21.1.jar}"
for j in "$KUBEJS_JAR" "$IRIS_JAR"; do
  [[ -f "$j" ]] || { echo "missing jar: $j (set KUBEJS_JAR/IRIS_JAR)" >&2; exit 1; }
done
if [[ "${SKIP_SHA1:-0}" != "1" ]]; then
  # sha1s from pakku-lock.json for the versions above.
  [[ "$(sha1sum "$KUBEJS_JAR" | awk '{print $1}')" == "b282ba250cdd247f319c016df02ff9e600caadb1" ]] || { echo "KubeJS sha1 mismatch" >&2; exit 1; }
  [[ "$(sha1sum "$IRIS_JAR" | awk '{print $1}')" == "1bd129cf7bce65d6b1c0543045f0620c98a0f885" ]] || { echo "Iris sha1 mismatch" >&2; exit 1; }
fi

fetch() {
  local dest="$1" url="$2"
  if [[ ! -f "$dest" ]]; then
    mkdir -p "$(dirname "$dest")"
    curl -fsSL -o "$dest" "$url"
  fi
}

fetch "$LIB/mixin-0.8.5.jar" https://repo.spongepowered.org/repository/maven-public/org/spongepowered/mixin/0.8.5/mixin-0.8.5.jar
fetch "$LIB/asm-9.7.1.jar" https://repo1.maven.org/maven2/org/ow2/asm/asm/9.7.1/asm-9.7.1.jar
fetch "$LIB/asm-tree-9.7.1.jar" https://repo1.maven.org/maven2/org/ow2/asm/asm-tree/9.7.1/asm-tree-9.7.1.jar
fetch "$LIB/fastutil-8.5.12.jar" https://repo1.maven.org/maven2/it/unimi/dsi/fastutil/8.5.12/fastutil-8.5.12.jar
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
  "$JAVA" -jar "$LIB/art-2.0.3-all.jar" \
    --input "$LIB/client-1.21.1.jar" \
    --output "$NAMED" \
    --names "$LIB/client-1.21.1-mappings.txt" \
    --reverse \
    --threads 4 >/dev/null
fi

rm -rf "$WORK"
mkdir -p "$WORK/classes" "$WORK/test"
CP="$NAMED:$KUBEJS_JAR:$IRIS_JAR:$LIB/mixin-0.8.5.jar:$LIB/asm-tree-9.7.1.jar:$LIB/fastutil-8.5.12.jar"

find "$ROOT/src/dev" -name '*.java' > "$WORK/sources.list"
"$JAVAC" --release 21 -proc:none -cp "$CP" -d "$WORK/classes" @"$WORK/sources.list"

"$JAVAC" --release 21 -proc:none -cp "$WORK/classes:$LIB/asm-9.7.1.jar:$LIB/asm-tree-9.7.1.jar:$LIB/mixin-0.8.5.jar" -d "$WORK/test" \
  "$ROOT/src/test/dev/wyseman/renderflushguard/MixinAudit.java"
EXTRA_JARS=()
SABLE_AUDIT_JAR="${SABLE_JAR:-$REPO/mods/sable-neoforge-1.21.1-2.0.6.jar}"
[[ -f "$SABLE_AUDIT_JAR" ]] && EXTRA_JARS+=("$SABLE_AUDIT_JAR")
"$JAVA" -cp "$WORK/test:$LIB/asm-9.7.1.jar:$LIB/asm-tree-9.7.1.jar" \
    dev.wyseman.renderflushguard.MixinAudit "$KUBEJS_JAR" "$IRIS_JAR" "$WORK/classes" "$NAMED" "${EXTRA_JARS[@]}"

"$JAVAC" --release 21 -proc:none -cp "$WORK/classes:$CP" -d "$WORK/test" \
  "$ROOT/src/test/dev/wyseman/renderflushguard/BufferGuardCheck.java"
"$JAVA" -cp "$WORK/test:$WORK/classes:$CP" dev.wyseman.renderflushguard.BufferGuardCheck

if [[ -n "${SAMPLER_TEST_CP:-}" ]]; then
  TEST_CP="$WORK/classes:$NAMED:$LIB/mixin-0.8.5.jar:$SAMPLER_TEST_CP"
  "$JAVAC" --release 21 -proc:none -cp "$TEST_CP" -d "$WORK/test" \
    "$ROOT/src/test/dev/wyseman/renderflushguard/SamplerCheck.java"
  "$JAVA" -cp "$WORK/test:$TEST_CP" dev.wyseman.renderflushguard.SamplerCheck
else
  echo "SamplerCheck skipped: set SAMPLER_TEST_CP to Minecraft runtime dependencies"
fi

python3 - "$WORK/classes" "$ROOT/src/resources" "$OUT" <<'PY'
import json, pathlib, sys, zipfile
classes, resources, out = sys.argv[1:]
outp = pathlib.Path(out)
outp.parent.mkdir(parents=True, exist_ok=True)
if outp.exists():
    outp.unlink()
STAMP = (1980, 1, 1, 0, 0, 0)
with zipfile.ZipFile(out, "w", compression=zipfile.ZIP_DEFLATED) as jar:
    def add(path, arcname):
        info = zipfile.ZipInfo(arcname, date_time=STAMP)
        info.compress_type = zipfile.ZIP_DEFLATED
        info.external_attr = 0o644 << 16
        jar.writestr(info, path.read_bytes())
    for path in pathlib.Path(classes).rglob("*"):
        if path.is_file():
            add(path, path.relative_to(classes).as_posix())
    root = pathlib.Path(resources)
    for path in root.rglob("*"):
        if path.is_file():
            add(path, path.relative_to(root).as_posix())
    names = set(jar.namelist())
    for required in (
        "META-INF/neoforge.mods.toml",
        "renderflushguard.mixins.json",
        "dev/wyseman/renderflushguard/GuardMixinPlugin.class",
        "dev/wyseman/renderflushguard/mixin/SegmentedBufferBuilderMixin.class",
        "dev/wyseman/renderflushguard/mixin/FullyBufferedMultiBufferSourceMixin.class",
        "dev/wyseman/renderflushguard/mixin/CubicSamplerMixin.class",
        "dev/wyseman/renderflushguard/mixin/HighlightRendererMixin.class",
    ):
        if required not in names:
            raise SystemExit(f"missing {required}")
    if any("SableParticleMoveMixin" in name for name in names):
        raise SystemExit("dropped Sable mixin must not ship")
    for banned in ("com/mojang/", "dev/ryanhcode/", "dev/latvian/", "net/irisshaders/", "net/minecraft/", "net/neoforged/", "org/spongepowered/", "com/llamalad7/"):
        if any(name.startswith(banned) for name in names):
            raise SystemExit(f"dependency leaked: {banned}")
    toml = jar.read("META-INF/neoforge.mods.toml").decode()
    if 'version = "1.0.2"' not in toml or 'side = "CLIENT"' not in toml:
        raise SystemExit("toml version or client side is wrong")
    mixin = json.loads(jar.read("renderflushguard.mixins.json"))
    if "mixins" in mixin or "server" in mixin:
        raise SystemExit("mixin config is not client-only")
    if mixin.get("required") is not False or mixin.get("injectors", {}).get("defaultRequire") != 0:
        raise SystemExit("mixin config must stay non-fatal (required:false, defaultRequire:0)")
print("wrote", out, "entries", len(names))
PY

sha1sum "$OUT"
