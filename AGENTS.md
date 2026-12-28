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

- `tools/preview.sh <folder> [wave] [full]` plays a whole wave headless (scripted walking and
  aiming) and saves the whole floor every 10 s and at the end as PNG, with coverage numbers. The UI layer is not in
  these pictures. `PAINTER=muralist tools/preview.sh ...` plays as another painter; use it to
  check that every painter can reach the wave 1 goal (17% of the floor in 42 s) after a balance change.
- `tools/xplay.sh start [--debug] [--wave N] [--tools airbrush,quill] [--items stencil_tape]` runs the real game on a
  virtual X display (:99); `--tools` picks a debug start's tools (at most six with the first), `--items stencil_tape,beeswax` its items, `--curator director` its difficulty.
  Drive it with `DISPLAY=:99 xdotool ...`, take a screenshot with `tools/xplay.sh shot <file>`,
  end with `tools/xplay.sh stop`. Saves go to /tmp/painter-saves, never to the real gallery.

## How things look

- Characters are animated in code, not with frames: `arena/Body` follows a logic sprite without a
  costume and adds the hop, squash, lean, shadow, spawn pop, hit squish and white flash
  (the brightness effect) and the death pop. New characters only need one
  front-facing picture.
- Paint is drawn by `arena/PaintLayer` from what `PaintGrid` reports, each cell in the style of
  the technique that painted it (`arena/Marks`) and in the run's `Palette` (always through
  `Look.of`). On boss copies, right-coloured paint is crisp instead (`RegionShapes`). At the end of
  a wave `arena/Varnish` finishes the floor before the picture is taken; `tools/preview.sh` saves
  that as `wave<N>-finished.png`.
- UI pieces are drawn by build_assets.py in the art's style (thick #2a2233 outline, flat fill,
  hard shadow): `card`, `panel`, buttons, `track`/`pill` meters. HUD icons come from Codex
  (`art/CODEX_CHARS_BRIEF.md`).
- Sharp on big screens: the library draws the world at the window's resolution. Sprites and UI
  pieces are built at four times their size as `name@4x.png` (the library shows them at their
  logical size; sizes, nine-slice insets and rotation centres stay logical). Always go through
  `Art` for paths. Backdrops are stretched, so they are just built at 1920×1080. The floor's pens
  keep 2 pixels per stage pixel (`Window.usePenResolution(2)` in `Main`).
- Test sharpness at 1920×1200: a separate `Xvfb :98 -screen 0 1920x1200x24`, the game on it,
  F11, then `import -window root`.

## Rules of thumb

- Rules belong in `painter-core` with a test; the game only shows them.
- `PaintGrid` is the truth about the floor; `PaintLayer` only draws what the grid reports.
- Format numbers with `Locale.ROOT` (the machine's locale is German).
- New art: add it to the Codex brief (or a new brief), run Codex, then `python3 tools/build_assets.py`.
