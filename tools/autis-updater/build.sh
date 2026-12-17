#!/usr/bin/env bash
# Build autis-updater.jar (Java 21 bytecode) into the pack override.
set -euo pipefail
ROOT="$(cd "$(dirname "$0")/../.." && pwd)"
SRC="$(cd "$(dirname "$0")" && pwd)"
JAVAC="${JAVAC:-javac}"
JAR_BIN="${JAR_BIN:-jar}"
rm -rf "$SRC/build"
mkdir -p "$SRC/build"
"$JAVAC" --release 21 -encoding UTF-8 -d "$SRC/build" "$SRC/Updater.java"
# The class constant, the manifest, and this resource are the embedded version.
ver="$(sed -n 's/.*UPDATER_VERSION = \([0-9][0-9]*\).*/\1/p' "$SRC/Updater.java")"
man="$(sed -n 's/^Updater-Version: *//p' "$SRC/MANIFEST.MF" | tr -d '\r')"
if [ -z "$ver" ] || [ "$ver" != "$man" ]; then
  echo "Updater-Version mismatch: source=$ver manifest=$man" >&2
  exit 1
fi
printf '%s\n' "$ver" > "$SRC/build/updater-version.txt"
DEST="$ROOT/.pakku/client-overrides/autis/updater.jar"
rm -f "$DEST"
"$JAR_BIN" cfm "$DEST" "$SRC/MANIFEST.MF" -C "$SRC/build" .
rm -rf "$SRC/build"
mkdir -p "$ROOT/.pakku/server-overrides/autis"
cp -f "$DEST" "$ROOT/.pakku/server-overrides/autis/updater.jar"
manifest="$(unzip -p "$DEST" META-INF/MANIFEST.MF)"
printf '%s\n' "$manifest" | grep -q 'Premain-Class:'
printf '%s\n' "$manifest" | grep -q "Updater-Version: $ver"
if [ -d /opt/cursor/artifacts ]; then
  cp -f "$DEST" /opt/cursor/artifacts/autis-updater.jar
fi
SANITY="$(mktemp -d)"
trap 'rm -rf "$SANITY"' EXIT
# 1. Explicit --game-dir without .autis/version.txt skips and does not invent version.txt.
mkdir -p "$SANITY/explicit/mods"
java -jar "$DEST" --check --game-dir "$SANITY/explicit" >"$SANITY/explicit/out.txt"
grep -q 'no .autis/version.txt, skipped' "$SANITY/explicit/out.txt"
grep -q 'skipped-no-version' "$SANITY/explicit/autis/updater.log"
if [ -f "$SANITY/explicit/.autis/version.txt" ]; then
  echo "skip must not invent .autis/version.txt" >&2
  exit 1
fi
# 2. Running from inside autis/ without --game-dir walks up to the minecraft root.
mkdir -p "$SANITY/walkup/mods" "$SANITY/walkup/autis"
cp -f "$DEST" "$SANITY/walkup/autis/updater.jar"
(cd "$SANITY/walkup/autis" && java -jar updater.jar --check) >"$SANITY/walkup/out.txt"
grep -q 'no .autis/version.txt, skipped' "$SANITY/walkup/out.txt"
grep -q 'skipped-no-version' "$SANITY/walkup/autis/updater.log"
if [ -d "$SANITY/walkup/autis/.autis" ] || [ -d "$SANITY/walkup/autis/autis" ]; then
  echo "walkup polluted autis/ instead of resolving parent gameDir" >&2
  exit 1
fi
# 3. Running from a Prism instance root descends into minecraft/.
mkdir -p "$SANITY/prism/minecraft/mods"
printf '[General]\nInstanceType=OneSix\n' > "$SANITY/prism/instance.cfg"
cp -f "$DEST" "$SANITY/prism/autis-updater.jar"
(cd "$SANITY/prism" && java -jar autis-updater.jar --check) >"$SANITY/prism/out.txt"
grep -q 'no .autis/version.txt, skipped' "$SANITY/prism/out.txt"
grep -q 'skipped-no-version' "$SANITY/prism/minecraft/autis/updater.log"
# 4. Running from an unrelated folder with the jar there fails cleanly without creating .autis/.
mkdir -p "$SANITY/unrelated"
cp -f "$DEST" "$SANITY/unrelated/autis-updater.jar"
if (cd "$SANITY/unrelated" && java -jar autis-updater.jar --check >/dev/null 2>&1); then
  echo "unrelated folder should not be accepted as a gameDir" >&2
  exit 1
fi
if [ -d "$SANITY/unrelated/.autis" ] || [ -d "$SANITY/unrelated/autis" ]; then
  echo "unrelated folder must not be polluted" >&2
  exit 1
fi
echo "built $DEST (Updater-Version $ver)"
