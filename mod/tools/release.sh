#!/bin/bash
# Saves a finished version: commit on dev, tag, jar in releases/, and main moved to it.
# Usage: tools/release.sh 0.2.0 "What is new"
set -e
cd "$(dirname "$0")/../.."
grep -q "^mod_version=$1$" mod/gradle.properties
grep -q "All .* required tests passed" mod/run-test/logs/latest.log
cp "mod/build/libs/endlessheavens-$1.jar" releases/
git add -A
git commit -qm "Version $1: $2

Co-Authored-By: Claude Opus 5.6 <noreply@anthropic.com>"
git tag "v$1"
git branch -f main dev
git log --oneline --decorate -1
