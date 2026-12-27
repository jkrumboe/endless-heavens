#!/bin/bash
# Saves a finished version: commit on dev, tag, jar in releases/, and main moved to it.
# Usage: tools/release.sh 0.2.0 "What is new"
set -e
cd "$(dirname "$0")/../.."
grep -q "^mod_version=$1$" mod/gradle.properties
grep -q "All .* required tests passed" mod/run-test/logs/latest.log
# Every building has to be in the jar. Without its file a place is silently left empty.
JAR="$(unzip -Z1 "mod/build/libs/endlessheavens-$1.jar")"
(cd mod/src/main/resources; find data \( -path '*/structure/*.nbt' ! -name arena.nbt \) -o -path '*/site/*.bin') | while read -r f; do
  grep -qxF "$f" <<< "$JAR" || { echo "Missing in the jar: $f"; exit 1; }
done
# The finished jar has to load without the project's own classes. The server then stops because the jar has no tests.
mkdir -p mod/run-jar/mods; rm -f mod/run-jar/mods/*; cp "mod/build/libs/endlessheavens-$1.jar" mod/run-jar/mods/
(cd mod; JAVA_HOME="${JAVA_21_HOME:-/c/Program Files/Eclipse Adoptium/jdk-21.0.9.10-hotspot}" timeout 150 ./gradlew runJarTest --console=plain < /dev/null > build/jar.log 2>&1 || true)
grep -q "No test functions were given" mod/build/jar.log
cp "mod/build/libs/endlessheavens-$1.jar" releases/
git add -A
git commit -qm "Version $1: $2

Co-Authored-By: Claude Opus 5.6 <noreply@anthropic.com>"
git tag "v$1"
git branch -f main dev
git log --oneline --decorate -1
