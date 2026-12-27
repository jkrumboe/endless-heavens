#!/bin/bash
# Builds the mod, then runs the automated tests and the scripted playthrough at the same time.
# Usage: tools/check.sh [folder for screenshots]
# TASKS="runClientTour" tours the world instead, into <folder>-tour. ONLY="town|shrine" limits it.
cd "$(dirname "$0")/.."
export JAVA_HOME="${JAVA_21_HOME:-/c/Program Files/Eclipse Adoptium/jdk-21.0.9.10-hotspot}"
export SHIM_MCCOMPAT=0x800000001   # this PC's AMD driver crashes, so use the NVIDIA card
SHOTS="${1:-run-shots}"; mkdir -p "$SHOTS"; rm -rf "$SHOTS/saves/shots" "$SHOTS/screenshots" run-test/world run-test/logs/latest.log   # an old log must not count as passed
[[ "$TASKS" == *Tour* ]] && { mkdir -p "$SHOTS-tour"; rm -rf "$SHOTS-tour/saves/shots" "$SHOTS-tour/screenshots"; }
timeout 280 ./gradlew --continue ${TASKS:-build runGameTestServer runClientShots} ${SEED:+-Pseed=$SEED} ${ONLY:+-Ponly=$ONLY} -PshotsDir="$SHOTS" --console=plain > build/check.log 2>&1
echo "exit $?"
grep -E '\.java:[0-9]+: |went wrong' -A2 build/check.log | head -${LINES_MAX:-40}
grep -hE 'GAME TESTS|required tests|failed at' run-test/logs/latest.log | sed 's/.*LogTestReporter//; s/.*GameTestServer//' | cut -c1-260
grep -hE 'SHOTRUN|/ERROR|/FATAL|Exception|Missing|missing.*endless|endlessheavens.*WARN|WARN.*endlessheavens|Unable to load model|Couldn.t (load|parse)' build/check.log | grep -v 'server.properties\|NoSuchFile' | cut -c1-240 | sort | uniq -c | sort -rn | head -30
ls "$SHOTS/screenshots" 2>/dev/null | tr '\n' ' '
