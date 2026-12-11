# Painter

A roguelite about painting an arena. You play a small painter whose tools (spray cans, paint
balloons, rollers, brushes, pipettes) fire paint by themselves wherever the mouse points. Cover
enough of the floor before the wave ends, while living mops wipe your wet paint away and graffiti
imps spray theirs over it. Every finished wave is framed as a painting and hung in a gallery that
outlives your runs. Every fifth wave a boss makes you copy a masterpiece.

Built with [Scratch for Java](https://github.com/openpatch/scratch-for-java). The design is in
[GAME_DESIGN.md](GAME_DESIGN.md).

## Build and run

Needs Java 21+, Maven, and a checkout of Scratch for Java (the game uses features that are not
released yet: `Pen.setErasing`, `Pixels.save`, `RotationStyle.ALL_AROUND_UPRIGHT`).

    tools/use-local-scratch.sh                # build the library, install it as local.scratch4j:scratch-all:dev
    mvn -q install                            # build and test the game
    mvn -q -pl painter-game exec:java         # play

`SCRATCH4J_DIR` points the first script at another checkout (default
`~/Sources/openpatch/scratch-for-java`).

Debug: `-Dexec.args="--debug"` (F2 ends the wave, F3 paints the whole floor),
`-Dexec.args="--debug --wave 5 --painter muralist"` starts a run at wave 5 with the Muralist.

## Painters

| Painter | Starts with | Quirk |
|---|---|---|
| The Dabbler | spray can | +15% paint drops |
| The Muralist | roller | rollers +40% and wider, +8 health, 10% slower |
| The Pointillist | spray can and pipette | every splash scatters 3 dots, pipettes +40%, -25% splash |
| The Purist | fine brush | the shop sells only their colour, colour bonuses doubled, -4 health |
| The Sprayer | spray can | spray cans +40%, +20% speed, -4 health |

## Controls

WASD or the arrow keys walk, the mouse aims, Escape pauses.

## How it plays

- **Coverage:** reach the wave's target share of painted floor by the end of the timer.
- **Wet and dry:** fresh paint is wet for a few seconds (lighter on screen). Mops, squeegees and
  sponges lift wet paint; only water buckets and bosses lift dry paint.
- **Colours:** red tools hit harder, blue paint dries faster, yellow splashes wider. Colours mix
  on the floor: green slows enemies, purple stings them, orange bursts when it is wiped. All three
  together make mud, which still counts as coverage but for no colour.
- **Commissions:** from wave 3 a client may want something extra (a colour share, the corners,
  no rival paint, a mixed colour). It pays well.
- **Bosses:** waves 5, 10, 15 and 20. A paint-by-numbers guide lies on the floor; copy it
  accurately while the Grid Master rules lines of rival paint across it.
- **Shop:** paint drops buy tools (two equal tools merge into the next tier, up to IV) and items.

## Modules

| Module | What |
|---|---|
| `painter-core` | The rules as plain Java, no graphics: paint grid, colours, tools, items, waves, commissions, templates, shop, run. Unit-tested. |
| `painter-game` | The Scratch for Java front end: stages, sprites, HUD, sound, the gallery. |

## Assets

| Tool | What |
|---|---|
| `art/CODEX_ART_BRIEF.md` | The brief Codex painted the pictures from (into `art/generated/`). |
| `tools/build_assets.py` | Scales the pictures to game size, cuts out backgrounds, draws the UI pieces. Missing pictures get placeholders. |
| `tools/build_sfx.py`, `tools/build_music.py` | Synthesize the sounds and the two music loops (numpy, scipy, ffmpeg). |

Fonts: Patrick Hand and Lilita One, both under the SIL Open Font License (`assets/fonts/`).
