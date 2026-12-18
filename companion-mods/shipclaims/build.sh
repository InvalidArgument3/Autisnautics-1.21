#!/bin/bash
set -eu
cd "$(dirname "$0")"
export PATH="$PWD/../../../java/java-runtime-delta/bin:$PATH"
cache="${GRADLE_USER_HOME:-$HOME/.gradle}/caches"
cp=$(find "$cache/neoformruntime/intermediate_results" -name 'compiledWithNeoForge*.jar'|head -1):$(find "$cache/modules-2" -name '*.jar'|paste -sd:):$(echo ../minecraft/mods/{open-parties-and-claims-*,sable-neo*}.jar|tr ' ' :)
out=$(mktemp -d)
trap 'rm -r "$out"' EXIT
unzip -p ../minecraft/mods/sable-neo*.jar "META-INF/jarjar/sable-companion*.jar" >"$out/companion.jar"
cp="$cp:$out/companion.jar"
javac -proc:none --release 21 -cp "$cp" -d "$out" ShipClaims.java
rm "$out/companion.jar"
jar cf shipclaims-1.21.1-0.1.0.jar -C "$out" . -C resources .
if [[ ${1:-} == test ]]; then
    unzip -p ../minecraft/mods/sable-neo*.jar "META-INF/jarjar/sable-companion*.jar" >"$out/companion.jar"
    javac -proc:none --release 21 -cp "$cp:$out" -d "$out" Test.java
    java -ea -cp "$cp:$out" net.autisnautics.shipclaims.Test
fi
