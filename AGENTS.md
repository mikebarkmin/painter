# AGENTS.md

Guidance for coding agents working on Painter. Read README.md first for the game itself.

## The library

The game is built on Scratch for Java, maintained by the same person, checked out at
`~/Sources/openpatch/scratch-for-java`. When the game hits a limit of the library, improve the
library (follow its own AGENTS.md: reference example, Javadoc tags, changeset, tests) rather than
working around it here. Then run `tools/use-local-scratch.sh` to use the change. Never
`mvn install` the library itself: the script installs its fat jar under the separate coordinates
`local.scratch4j:scratch-all:dev`.

## Seeing the game without a screen

- `tools/preview.sh <folder> [wave] [full]` plays 30 s of a wave headless (scripted walking and
  aiming) and saves the floor every 10 s as PNG, with coverage numbers. The UI layer is not in
  these pictures.
- `tools/xplay.sh start [--debug] [--wave N]` runs the real game on a virtual X display (:99).
  Drive it with `DISPLAY=:99 xdotool ...`, take a screenshot with `tools/xplay.sh shot <file>`,
  end with `tools/xplay.sh stop`. Saves go to /tmp/painter-saves, never to the real gallery.

## Rules of thumb

- Rules belong in `painter-core` with a test; the game only shows them.
- `PaintGrid` is the truth about the floor; `PaintLayer` only draws what the grid reports.
- Format numbers with `Locale.ROOT` (the machine's locale is German).
- New art: add it to the Codex brief (or a new brief), run Codex, then `python3 tools/build_assets.py`.
