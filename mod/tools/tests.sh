#!/bin/bash
# Builds the mod, runs all game tests and prints only what matters.
rm -rf run-test/world run-test/logs/latest.log
./gradlew build runGameTestServer > build/check.txt 2>&1
grep -A3 "Fehler:\|error:" build/check.txt | head -${1:-60}
[ -f run-test/logs/latest.log ] || { tail -15 build/check.txt; exit 1; }
grep "BALANCE" run-test/logs/latest.log | sed 's/.*BALANCE//'
grep " failed at\|required tests" run-test/logs/latest.log | sed 's/.*LogTestReporter\/\]//;s/.*GameTestServer\/\]//' | cut -c1-300
