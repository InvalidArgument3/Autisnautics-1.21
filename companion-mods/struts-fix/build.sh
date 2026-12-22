#!/usr/bin/env bash
# Build the surgical Mixin fix for struts 1.3.1 (StrutBlockEntity.tick CME and
# early return; matches upstream cakeGit/StrutYourStuff PR #8 / issue #9;
# Autisnautics #331, #333, #334).
set -euo pipefail

ROOT="$(cd "$(dirname "$0")" && pwd)"
REPO="$(cd "$ROOT/../.." && pwd)"
VERSION=1.0.0
OUT="$REPO/.pakku/overrides/mods/strutsfix-${VERSION}.jar"
STRUTS_SHA1=131663d29e0dd944e03299b35bda18aefacd1932
STRUTS_URL="https://cdn.modrinth.com/data/sHO3MhQx/versions/BOTN7zzN/struts-1.3.1.jar"
LIB="${LIB_DIR:-$ROOT/build/deps}"
WORK="$ROOT/build/classes-work"
NAMED="$LIB/client-1.21.1-mojmap.jar"
STRUTS="$LIB/struts-1.3.1.jar"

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

if [[ -n "${JAVA_HOME:-}" && -x "$JAVA_HOME/bin/javac" ]]; then
  JAVAC="$JAVA_HOME/bin/javac"
  JAVA="$JAVA_HOME/bin/java"
else
  JAVAC=javac
  JAVA=java
fi
"$JAVAC" -version >/dev/null

fetch "$LIB/mixin-0.8.5.jar" https://repo.spongepowered.org/repository/maven-public/org/spongepowered/mixin/0.8.5/mixin-0.8.5.jar
fetch "$LIB/asm-9.7.1.jar" https://repo1.maven.org/maven2/org/ow2/asm/asm/9.7.1/asm-9.7.1.jar
fetch "$LIB/asm-tree-9.7.1.jar" https://repo1.maven.org/maven2/org/ow2/asm/asm-tree/9.7.1/asm-tree-9.7.1.jar
fetch "$LIB/asm-commons-9.7.1.jar" https://repo1.maven.org/maven2/org/ow2/asm/asm-commons/9.7.1/asm-commons-9.7.1.jar
fetch "$LIB/art-2.0.3-all.jar" https://maven.neoforged.net/releases/net/neoforged/AutoRenamingTool/2.0.3/AutoRenamingTool-2.0.3-all.jar

fetch "$STRUTS" "$STRUTS_URL"
struts_sha="$(sha1sum "$STRUTS" | awk '{print $1}')"
if [[ "$struts_sha" != "$STRUTS_SHA1" ]]; then
  echo "struts hash mismatch: $struts_sha (expected $STRUTS_SHA1)" >&2
  exit 1
fi

if [[ ! -f "$NAMED" ]]; then
  fetch "$LIB/client-1.21.1.jar" https://piston-data.mojang.com/v1/objects/30c73b1c5da787909b2f73340419fdf13b9def88/client.jar
  fetch "$LIB/client-1.21.1-mappings.txt" https://piston-data.mojang.com/v1/objects/2244b6f072256667bcd9a73df124d6c58de77992/client.txt
  client_sha="$(sha1sum "$LIB/client-1.21.1.jar" | awk '{print $1}')"
  map_sha="$(sha1sum "$LIB/client-1.21.1-mappings.txt" | awk '{print $1}')"
  if [[ "$client_sha" != "30c73b1c5da787909b2f73340419fdf13b9def88" || "$map_sha" != "2244b6f072256667bcd9a73df124d6c58de77992" ]]; then
    echo "Minecraft client or mappings hash mismatch: $client_sha $map_sha" >&2
    exit 1
  fi
  "$JAVA" -jar "$(native_path "$LIB/art-2.0.3-all.jar")" \
    --input "$(native_path "$LIB/client-1.21.1.jar")" \
    --output "$(native_path "$NAMED")" \
    --names "$(native_path "$LIB/client-1.21.1-mappings.txt")" \
    --reverse \
    --threads 4 >/dev/null
fi

rm -rf "$WORK"
mkdir -p "$WORK/classes" "$WORK/test"
CP="$(native_path "$NAMED")${SEP}$(native_path "$STRUTS")${SEP}$(native_path "$LIB/mixin-0.8.5.jar")${SEP}$(native_path "$LIB/asm-tree-9.7.1.jar")"

find "$ROOT/src/dev" -name '*.java' | while IFS= read -r src; do native_path "$src"; done > "$WORK/sources.list"
"$JAVAC" --release 21 -proc:none -cp "$CP" -d "$(native_path "$WORK/classes")" "@$(native_path "$WORK/sources.list")"

"$JAVAC" --release 21 -cp "$(native_path "$LIB/asm-9.7.1.jar")${SEP}$(native_path "$LIB/asm-tree-9.7.1.jar")" \
  -d "$(native_path "$WORK/test")" \
  "$(native_path "$ROOT/src/test/dev/wyseman/strutsfix/MixinAudit.java")"
"$JAVA" -cp "$(native_path "$WORK/test")${SEP}$(native_path "$LIB/asm-9.7.1.jar")${SEP}$(native_path "$LIB/asm-tree-9.7.1.jar")" \
  dev.wyseman.strutsfix.MixinAudit \
  "$(native_path "$WORK/classes")" \
  "$(native_path "$ROOT/src/resources/strutsfix.mixins.json")" \
  "$(native_path "$NAMED")" \
  "$(native_path "$STRUTS")"

PYTHON="python3"
command -v "$PYTHON" >/dev/null 2>&1 || PYTHON="python"

"$PYTHON" - "$(native_path "$WORK/classes")" "$(native_path "$ROOT/src/resources")" "$(native_path "$OUT")" <<'PY'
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
    for path in sorted(pathlib.Path(classes).rglob("*")):
        if path.is_file():
            add(path, path.relative_to(classes).as_posix())
    root = pathlib.Path(resources)
    for path in sorted(root.rglob("*")):
        if path.is_file():
            add(path, path.relative_to(root).as_posix())
    names = set(jar.namelist())
    for required in (
        "META-INF/neoforge.mods.toml",
        "strutsfix.mixins.json",
        "dev/wyseman/strutsfix/mixin/StrutBlockEntityMixin.class",
    ):
        if required not in names:
            raise SystemExit(f"missing {required}")
    for banned in ("com/cake/", "com/mojang/", "net/minecraft/", "net/neoforged/", "org/spongepowered/"):
        if any(name.startswith(banned) for name in names):
            raise SystemExit(f"dependency leaked: {banned}")
    toml = jar.read("META-INF/neoforge.mods.toml").decode()
    if 'version = "1.0.0"' not in toml or 'side = "BOTH"' not in toml:
        raise SystemExit("toml version or side is wrong")
    if 'modId = "struts"' not in toml or 'versionRange = "[1.3.1,1.3.2)"' not in toml:
        raise SystemExit("toml is not pinned to struts [1.3.1,1.3.2)")
    mixin = json.loads(jar.read("strutsfix.mixins.json"))
    if mixin.get("mixins") != ["StrutBlockEntityMixin"] or "client" in mixin or "server" in mixin:
        raise SystemExit("mixin config must target mixins only")
print("wrote", out, "entries", len(names))
PY

sha1sum "$OUT"
