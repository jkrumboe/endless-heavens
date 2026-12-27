#!/bin/bash
# Tours several worlds and puts everything on one sheet: worlds.sh <workDir> <sheet.png> "<seed>:<regex of places>" ...
W=$1; SHEET=$2; shift 2
rm -rf "$W"; mkdir -p "$W/all/screenshots"
for spec in "$@"; do
  seed=${spec%%:*}
  SEED=$seed ONLY="${spec#*:}" TASKS="build runClientTour" bash "$(dirname "$0")/check.sh" "$W/$seed" </dev/null | grep 'exit\|rror\|place\|people\|Fehler\|missing' | cut -c1-500
  for f in "$W/$seed-tour"/screenshots/*.png; do cp "$f" "$W/all/screenshots/$seed$(basename "$f")"; done
done
python "$(dirname "$0")/sheet.py" "$W/all" "$SHEET"
