#!/bin/bash
# Tours several worlds at the same time and puts everything on one sheet: worlds.sh <workDir> <sheet.png> "<seed>:<regex of places>" ...
# Builds first. Every spec starts a game of its own (about 3 GB each), so three at once are enough.
W=$1; SHEET=$2; shift 2
cd "$(dirname "$0")/.."
export JAVA_HOME="${JAVA_21_HOME:-/c/Program Files/Eclipse Adoptium/jdk-21.0.9.10-hotspot}"
export SHIM_MCCOMPAT=0x800000001
rm -rf "$W"; mkdir -p "$W/all/screenshots"
./gradlew classes --console=plain </dev/null > "$W/build.log" 2>&1 || { grep -E 'error|\.java:' -A2 "$W/build.log" | head -20; exit 1; }
n=0
for spec in "$@"; do
  n=$((n + 1)); ( seed=${spec%%:*}; only="${spec#*:}"; dir="$W/$n"; mkdir -p "$dir-tour"
  timeout ${LIMIT:-280} ./gradlew runClientTour -Pseed=$seed -Ponly="($only)" -PshotsDir="$dir" --console=plain </dev/null > "$W/$n.log" 2>&1
  echo "== $spec: exit $?"
  grep -hE 'SHOTRUN|/ERROR|/FATAL|Exception|went wrong|overloaded' "$W/$n.log" | grep -v 'server.properties\|NoSuchFile' | sed 's/.*SHOTRUN/SHOTRUN/' | cut -c1-300 | sort | uniq -c | sort -rn | head -${LINES_MAX:-14}
  for f in "$dir-tour"/screenshots/*.png; do cp "$f" "$W/all/screenshots/$n$(basename "$f")"; done ) > "$W/$n.out" 2>&1 &
done
wait; cat "$W"/*.out
python tools/sheet.py "$W/all" "$SHEET"
