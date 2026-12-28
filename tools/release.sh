#!/usr/bin/env bash
# Builds the Codebude release: a zip of the flat project that Codebude imports directly.
# The repository layout (src/painter/, assets/) already is the Codebude project format;
# this script just packs the right files. The zip lands in dist/.
#
#   tools/release.sh [version]     (default version: from pom.xml)
#
# Import in Codebude: open https://codebude.openpatch.org/, New project, Java,
# then drop the zip into the file tree (or use the import button).
set -euo pipefail
cd "$(dirname "$0")/.."

VERSION="${1:-$(grep -m1 '<version>' pom.xml | sed -e 's/.*<version>//' -e 's!</version>.*!!' | tr -d ' \t')}"
VERSION="${VERSION%-SNAPSHOT}"
OUT="dist/painter-codebude-${VERSION}.zip"

# Make sure the code compiles and tests pass before packing a release.
mvn -q clean install

rm -rf dist
mkdir -p dist
STAGING=$(mktemp -d)
trap 'rm -rf "$STAGING"' EXIT

# Java sources and language files: src/painter/** -> painter/**
cp -r src/painter "$STAGING/painter"
# Remove anything that is not a source or language file (none expected, but be safe)
find "$STAGING/painter" -type f ! -name "*.java" ! -name "*.properties" -delete

# Assets: assets/** -> assets/**
cp -r assets "$STAGING/assets"

# License
cp LICENSE "$STAGING/LICENSE"

# A short readme so the project explains itself inside Codebude.
cat > "$STAGING/README.md" <<'EOF'
# Painter

A roguelite about painting an arena, built with Scratch for Java.
Cover the floor before the wave ends; every fifth wave a boss makes you copy a masterpiece.

Run it: open `painter/game/Main.java` and press Run. The entry point is
`painter.game.Main` (`public static void main`).

- `painter/core/` — the rules as plain Java: paint grid, colours, tools, items, waves, shop, run.
- `painter/game/` — the Scratch for Java front end: stages, sprites, HUD, sound, the gallery.
- `painter/lang/` — the English and German texts.
- `assets/` — pictures, sounds, music and fonts.

Saves (gallery, profile, settings) go to the project's `saves/` folder.
Paintings are downloaded as PNG files when a wave ends.

License: GPL-3.0-only. See LICENSE.
Created with Claude Opus 5.5, Mistral 5 Flash and Codex Astra 6.3.
EOF

cd "$STAGING"
if command -v zip >/dev/null 2>&1; then
  zip -qr "$OLDPWD/$OUT" painter assets LICENSE README.md
else
  python3 -c "
import zipfile, os
with zipfile.ZipFile('$OLDPWD/$OUT', 'w', zipfile.ZIP_DEFLATED) as z:
    for root, _, files in os.walk('.'):
        for f in files:
            p = os.path.join(root, f)
            z.write(p, os.path.relpath(p, '.'))
"
fi
cd "$OLDPWD"

echo "Built $OUT"
FILES=$(unzip -l "$OUT" 2>/dev/null | grep -cE "  [^ ]+\.[a-z]+$" || python3 -c "import zipfile; print(len(zipfile.ZipFile('$OUT').namelist()))")
echo "  $FILES files"
echo "Import it into Codebude at https://codebude.openpatch.org/"
