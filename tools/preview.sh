#!/usr/bin/env bash
# Plays a wave without a window and saves the floor every 10 s and at the end.
# tools/preview.sh <out folder> [wave] [full]   ("full": four tools, "six": six)
# PAINTER=muralist tools/preview.sh ... plays as another painter.
set -euo pipefail
cd "$(dirname "$0")/.."
CP_FILE=$(mktemp)
mvn -q -pl painter-core install -DskipTests
mvn -q -pl painter-game test-compile dependency:build-classpath -Dmdep.outputFile="$CP_FILE"
OUT=$(realpath -m "${1:-preview}")
java --enable-native-access=ALL-UNNAMED -Dscratch4j.saveDataRoot="$OUT/saves" -Dpainter="${PAINTER:-dabbler}" \
  -cp "painter-game/target/test-classes:painter-game/target/classes:$(cat "$CP_FILE")" \
  painter.game.HeadlessPreview "$OUT" "${2:-1}" "${3:-}"
rm -f "$CP_FILE"
