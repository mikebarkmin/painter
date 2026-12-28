#!/usr/bin/env bash
# Plays a wave without a window and saves the floor every 10 s and at the end.
# tools/preview.sh <out folder> [wave] [full]   ("full": four tools, "six": six)
# PAINTER=muralist tools/preview.sh ... plays as another painter.
set -euo pipefail
cd "$(dirname "$0")/.."
CP_FILE=$(mktemp)
mvn -q install -DskipTests
mvn -q test-compile dependency:build-classpath -Dmdep.outputFile="$CP_FILE"
OUT=$(realpath -m "${1:-preview}")
java --enable-native-access=ALL-UNNAMED -Dscratch4j.saveDataRoot="$OUT/saves" -Dpainter="${PAINTER:-dabbler}" \
  -cp "target/test-classes:target/classes:$(cat "$CP_FILE")" \
  painter.game.HeadlessPreview "$OUT" "${2:-1}" "${3:-}"
rm -f "$CP_FILE"
