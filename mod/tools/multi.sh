#!/bin/bash
# Two real games on this computer: one hosts a world, the other joins it. Usage: tools/multi.sh <folder>
cd "$(dirname "$0")/.."
export JAVA_HOME="${JAVA_21_HOME:-/c/Program Files/Eclipse Adoptium/jdk-21.0.9.10-hotspot}"
export SHIM_MCCOMPAT=0x800000001
S="${1:-run-shots}"; mkdir -p "$S-host" "$S-guest"; rm -rf "$S-ready" "$S-host/saves/shots" "$S"-{host,guest}/screenshots
timeout 280 ./gradlew --continue --parallel runClientHost runClientGuest -PshotsDir="$S" --console=plain > build/multi.log 2>&1 </dev/null
echo "exit $?"
grep -hE "SHOTRUN (multi|finished|step . failed)|/FATAL|Disconnected|Exception" build/multi.log | cut -c1-200 | head -40
grep -E "went wrong" -A3 build/multi.log
