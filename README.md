# Painter

![Painter title screen](docs/cover.png)

A roguelite about painting an arena. You play a small painter whose tools (spray cans, paint
balloons, rollers, brushes, pipettes) paint wherever the mouse points while you hold the button. Cover
enough of the floor before the wave ends, while living mops wipe your wet paint away and graffiti
imps spray white over it. Every finished wave is framed as a painting; give one a star (and a
title of your own) and it hangs in a gallery that outlives your runs. The end of a run shows all of
its paintings. Every fifth wave a boss makes you copy a masterpiece.

Built with [Scratch for Java](https://github.com/openpatch/scratch-for-java). The design is in
[GAME_DESIGN.md](GAME_DESIGN.md).

## Screenshots

| Title | Character select | Gameplay |
|---|---|---|
| ![Title](docs/cover.png) | ![Character select](docs/character-select.png) | ![Gameplay](docs/gameplay.png) |

More screenshots from the Codebude browser version: [`docs/codebude-demo/`](docs/codebude-demo/).

## Build and run

Needs Java 21+, Maven, and a checkout of Scratch for Java (the game uses features that are not
released yet: `Pen.setErasing`, `Pixels.save`, `RotationStyle.ALL_AROUND_UPRIGHT`).

    tools/use-local-scratch.sh                # build the library, install it as local.scratch4j:scratch-all:dev
    mvn -q install                            # build and test the game
    mvn -q exec:java                          # play

`SCRATCH4J_DIR` points the first script at another checkout (default
`~/Sources/openpatch/scratch-for-java`).

Debug: `-Dexec.args="--debug"` (F2 ends the wave, F3 paints the whole floor),
`-Dexec.args="--debug --wave 5 --painter muralist --curator director"` starts a run at wave 5 with the Muralist, judged by the director.

## Codebude release

The repository layout **is** the [Codebude](https://github.com/openpatch/codebude) project
format: sources in `src/painter/`, assets in `assets/`. To pack a release zip that Codebude
imports directly:

    tools/release.sh               # builds dist/painter-codebude-<version>.zip

Then import the zip at [codebude.openpatch.org](https://codebude.openpatch.org/) (New project →
Java → drop the zip into the file tree). The entry point is `painter.game.Main`.

Three things differ from the desktop version in Codebude's browser runtime, and the code works
around them: full screen uses `window.setFullScreen(true)` (the static `Window.useFullScreen()`
does not exist there), paintings are written synchronously (no `Thread.join`), and the language
bundle asks for `Locale.ROOT` for English (no `ResourceBundle.Control` to prevent fallback).

## Painters

Each painter has base stats of their own (shown on the selection screen, green and red like an
item's), a favourite tool that works 40% better, and an item that a won run with them unlocks for
the shop. The Dabbler, Muralist and Pointillist are available at first.
Each painter brings a new tool to the shop after passing wave 7. The selection screen shows
the tool and the item earned by winning. These rewards stay available on future runs.

| Painter | Starts with | Base stats | Unlocked by | A win unlocks |
|---|---|---|---|---|
| The Dabbler | spray can | +15% paint drops, +5 luck, +5% splash | | Sketchbook |
| The Muralist | roller (favourite) | +5 stress resistance, +1 armour, +20% spreading, -10% speed | | Scaffold |
| The Pointillist | spray can, pipette (favourite) | 3 dots per splash, +20% dabbing, +1 Focus, -25% splash | | Dot Palette |
| The Purist | fine brush | +30% brushwork, +10% damage, -2 stress resistance; paints every wave in one colour they pick, monochrome boss copies | passing wave 10 as the Calligrapher | Golden Ratio |
| The Sprayer | spray can (favourite) | +20% speed, +10% spraying, -3 stress resistance | completing a commission from wave 3 on as the Dabbler | Respirator |
| The Calligrapher | fine brush (favours the calligraphy brush) | +25% brushwork, +8% master stroke, +10% range, +2 Focus, -12% stroke rate | passing a boss wave | Ink Stone |
| The Action Painter | paint balloon (favours the drip stick) | +30% splashing, +15% splash, -15% range, -2 stress resistance | covering half the floor in a normal wave as the Muralist | Spattered Jeans |
| The Fresco Painter | palette knife (favourite) | +30% stubborn paint, +1 armour, +35% spreading, +15% splash, -8% speed | passing a wave from wave 3 on without a hit as the Pointillist | Lime Plaster |
| The Sketcher | charcoal (favourite) | +30% stroke rate, +10% speed, +5% dodge, -10% damage | reaching wave 10 with three different painters | Kneaded Eraser |

## Stress

The painter has no health but **stress**: every hit from a cleaner adds some, and when it reaches
the painter's stress resistance (12 to start with) they are overwhelmed and the wave is lost. A hit darkens the arena
from the edges, as if the painter were about to black out; close to the limit the darkness keeps
pulsing like a heartbeat. Beaten enemies sometimes leave a **deep breath** behind (more often the
more stressed the painter is); walking through it lets a third of the stress go. Stress
resistance comes from the stress ball, headphones, yoga mat and studio cat, and from the beret.

## Curators

The story: you want your paintings in the gallery, and a curator judges every run. There are three,
picked next to the painter, each stricter than the one before; a run won with one is accepted,
and unlocks the next.

| Curator | Goal | Enemy health | Enemies | Boss copies |
|---|---|---|---|---|
| Mila, junior curator | as is | as is | as is | as is |
| Brandt, curator | +12% | +25% | +18% | 5 points more accurate |
| Hohenfels, gallery director | +25% | +50% | +39% | 10 points more accurate |

The **collection** (on the title screen) shows every painter, palette, tool, item and enemy, and lists
achievements and their rewards. Tools and items count once carried. Seeing an offer or
rerolling the shop leaves the entry undiscovered. Locked entries show how to earn them.

Older profiles keep all previous discoveries, the original five starters, all tools and
earned rewards. To try the new progression in a separate save after building, run

    mvn -q exec:java -Dscratch4j.saveDataRoot="$HOME/.painter-new-profile"

## Controls

Under **Settings → Paint**, choose **Mouse** (default) to hold a button to paint or **Auto** to
paint continuously in the selected colour while aiming. Right-click still paints with all colours
outside boss focus. You can switch during a run from the pause menu. The choice is saved.

WASD or the arrow keys walk, the mouse aims, Escape pauses. Every wave says which colours you paint
with (the shop shows the next wave's). E picks the next of them and white after them (Q the one before), or 1 for red,
2 for blue and 3 for yellow when the wave has them, 4 for white; holding the left button paints with every tool
in that colour, holding the right button shares the wave's colours out round the ring of tools
(not in boss focus mode). The tools circle the painter, the ring turning with the mouse so
that tool 1 sits between the painter and the pointer, and every tool aims at the pointer. Drag
tools between the six painting slots in the shop to arrange them; rest the pointer on one to see its numbers and what each item on offer would do for it. Hold Shift for precision (half radius, 30% spread, 75% walking speed; on boss waves Shift is focus instead). F11 switches full screen. Music and
sound volumes, full screen and the language (English or German; the system's language at first)
are under Settings (on the title screen and in the pause menu) and are kept between games.

**White corrects.** There is no eraser: load white (4, or E/Q) and paint with any tool, and
wherever it lands the floor is bare again, wet or dry. On
a boss wave, white in focus (Shift) keeps to the white of the copy. White is never part of the
right button's every-colour painting, and the canvas shoes leave no white steps.

## How it plays

- **Coverage:** reach the wave's target share of painted floor by the end of the timer. The floor
  is a bit bigger than the window, and the camera follows the painter.
- **Wet and dry:** fresh paint is wet for 7 seconds (lighter on screen; in the first waves up to
  30% longer, back to 7 seconds by wave 6), long enough for mops to
  reach it. Mops, squeegees and sponges lift wet paint; water buckets lift dry paint too.
- **Enemies only clean:** no enemy has paint of its own. Graffiti kids and drip buckets spray
  splats of white, bosses rule white lines, rain white dots and stamp white blocks: where white
  lands, the painting is gone, wet or dry, except where Thick Pigment holds.
- **Commissions:** every normal wave a client asks for a job in the wave's colours, shown in the
  bottom right with a bar in its colour: a share of the floor in one colour (mixes count), a share
  in a pure mix of two of the wave's colours, every colour on some share of the floor, or a number
  of cleaners taken out with one colour (a kill counts for the colour loaded and the colour of the
  paint the cleaner falls on). Waves with one colour ask only for a share or a hunt. Met, the bar
  turns gold; if the wave is passed, it pays extra drops and the painting's frame is one finer.
  Boss waves have none. The job follows from the seed.
- **More cleaners as the waves go on,** at most one new kind a wave, alone in its first wave and
  a few more each wave after: squeegees (wave 3), feather dusters (4) that dart after the paint
  laid down last, sponges (6), graffiti kids (8), spray bottles (9) that keep their distance, aim
  (a blue ring warns) and squirt a patch of wet paint clean, drip buckets (11), soap bubbles (12)
  that drift about and, popped, wash the wet paint around them (a big one splits in two), water
  buckets (14), and vacuums (16), slow and tough, that suck up the paint drops lying about and
  give them all back when they break.
- **Colours:** tools have no colour of their own, and colours only look different. A run paints
  in a palette picked at its start; the waves bring their colours from it: one in waves 1 and 2,
  two in waves 3 and 4, then a theme (warm: red and yellow, cool: blue and yellow, twilight: red
  and blue, or all three), and on a boss wave the colours of the copy. Colours mix
  on the floor: green slows enemies, purple stings them, orange bursts when it is wiped. All three
  together make mud, which normally counts only for coverage.
- **The look of a painting:** a run paints in the palette picked at its start: Matisse, or once
  unlocked Autumn (pass wave 10), Seaside (pass wave 15 with two different painters),
  Fresco (keep starred paintings from three runs) or Jewels (win with three different painters). Each is a red, a blue and a yellow that go together, with mixes chosen to match, so
  every picture, the boss copies too, holds together.
  Each technique leaves its own mark: spray speckles, splashes that drip, streaked brush
  strokes, rolled bands with a lighter stripe, dabs with a dark rim,
  and wiped paint leaves a faint stain. When a wave ends, the floor is finished before it is
  framed: redrawn dry from top to bottom, a canvas grain over it.
- **Boss waves:** the copy is the job. The boss comes with only a small escort of mops (half as
  many as usual, and slower). Beating the boss is optional: when it falls the escort runs off, no
  one else comes, and it leaves no splash on the copy, so the rest of the time is for painting.
- **Bosses:** each run draws one of two bosses for each of waves 5, 10 and 15. Reloading a
  save keeps the same opponent. Wave 20 always ends with the Critic.
  - **Wave 5** brings the Grid Master's white lines or the Stamp Baron's *Castle in Ink*.
    Dodge the stamp at your feet, then watch for its twin across the centre of the floor.
  - **Wave 10** brings the Dot Queen's rings of dots or the Tide Keeper's *Harbour Light*.
    Step into the gap between the waves. Dry paint survives the wash.
  - **Wave 15** brings the Smudger's sweeping dashes or the Bloom Thief's *Six Petals*.
    Wait inside the ring while the petals vanish, then move before the centre is erased.
  - **Wave 20** combines lines, dots and dashes as the Critic calls in cleaners.
- **Endless mode:** after wave 20 the end screen offers *Keep painting*: the run goes on with
  everything it has, wave after wave, a boss every fifth, until a wave is lost. Each wave past 20
  sends tougher cleaners (+10% health a wave, compounding), more of them, and asks a little more.
  The run stays won; the final screen says how far it went and the furthest any endless run went.
- **Seeds:** every run has a seed, shown as a code (`XXXX-XXXX-XXXXX`) in the pause menu and on the
  final screen, with a button to copy it. On the start screen, type or paste (Ctrl+V) a code, or
  any word, to play that run; empty means a random one. Waves, shops and rerolls each draw from
  their own stream of the seed (`Run.stream`), so the same seed gives the same waves and shops
  whatever happens in between. With different unlocks, the shops can differ.
- **Painting a masterpiece:** pick a colour with E or Q and hold the left button to paint.
  A soft outline marks unfinished areas of that colour. Colours do not mix on a copy: a new
  colour replaces the old one. Paint of the colour its area asks for is drawn crisp, up to the
  area's exact edge, and flows on while wet, a few cells into the empty part of its area.
  Each coloured area of the copy is a region: once 85% of it holds its colour it counts as
  finished, with a cheer the first time; nothing locks, so cleaners, white and other colours can
  undo it. The HUD counts the regions finished now. Every shape of the copy (the castle,
  its towers, windows and arch too) is outlined in black; the lines are drawn in ink on top and
  take no paint at all. Diagonal stripes mark mistakes.
  A white splat points out a spill on white space: paint white over it.
  The palette shows completion by colour and how much white is still clean. A gold underline
  marks the least complete colour. Hold Tab to pause and compare the original with your painting.
  Release Tab to resume.
- **Boss focus:** hold Shift to paint only where the guide asks for your selected colour, at
  full speed and full splash size (on ordinary waves Shift is slower and narrower instead).
  Both mouse buttons use that colour. Splashes, trails and reflected shots stay inside the
  matching fields. A shot fired in focus stays restricted after you release Shift. Focus also
  reduces visual effects. Enemy white, attacks and existing mistakes still matter.
  Holding Shift costs 0.36 stress per second at zero Focus, even while aiming. Every Focus
  point gives 25% more time for the same stress cost. Headphones, a Magnifier and a Maulstick
  each add one point. The stats screen shows your rate. Shift is free during ordinary waves
  and while paused.
- **Preparing for a boss:** the shop announces a boss two waves ahead
  and shows its masterpiece and the colours it needs before the wave; every tool paints them. The
  Purist copies every shape in their colour.
- **Copy score:** white space earns up to 25 points. Each requested colour earns an equal share
  of 40 points. The least complete colour earns up to 35 more. For example, filling half of
  every colour and keeping all white clean scores 62.5%. Black lines are ignored.
- **Tools:** 17 available at first and nine earned by passing wave 7 with different painters, from the Stone Age bone blowpipe, the encaustic iron of the Fayum
  portraits and Renaissance silverpoint to the 1841 paint tube, the airbrush, the drip stick,
  the paintball marker, a paint-filled fire extinguisher and the four-colour pen (the colour picked with the left button; with the right all four at once in a thick line), common, uncommon or rare (rarer ones come later, and with luck). Each works
  with a technique: spraying, splashing, brushwork, spreading or dabbing. Your skill in a
  technique (a stat, raised and lowered by items) makes its tools hit harder and paint more.
- **Shop:** paint drops buy tools (two equal tools merge into the next tier, up to IV) and items.
  Every item makes something better and something else worse (+20% damage, -1 stress resistance), so a build
  is a choice. "All stats" shows every number: stress resistance, speed, damage, splash, stroke rate, range,
  dry time, armour, dodge, regeneration, the five techniques, master stroke (a shot that splashes bigger and hits
  twice as hard), luck (rarer offers, better tools, extra drops, and offers that suit what you carry: the tools you carry and items that help them come oftener, items that would weaken them seldomer) and more, green where items made
  it better than at the start, red where worse.

### Legendary items

Carry up to two different legendaries per run. All eight share a single rarity weight starting
at wave 8. Look for a pulsing gold border and stars. After beating waves 10 and 15, the shop
guarantees a legendary if you have space. When all four slots hold other locked offers, use
the button beside Reroll to switch between the bonus offer and the fourth locked card.
The bonus lasts for that visit.

| Item | Effect | Cost |
|---|---|---|
| Stencil Tape | Protect white areas on boss copies, including against Living Canvas. | −10% stroke rate |
| Prismatic Palette | Mud counts as every primary and mix for copies, slows and stings enemies, and bursts when wiped. Unavailable to the Purist. | −20% damage |
| Magic Mirror | A reflection across the centre of the floor repeats each tool stroke at half damage and half splash area. | −20% stroke rate |
| Golden Hourglass | Gain 10 seconds on every wave, including bosses. | Regular enemies spawn 20% faster |
| Master's Brush | Every fifth tool activation doubles splash radius and damage. Droplets and reflections share the original stroke. | −15% regular splash radius |
| Sunflower | On your paint, move 25% faster and relieve 0.3 stress per second. | −20% speed on bare floor |
| Living Canvas | Every 8 seconds, dry paint grows one cell into adjacent bare space. | +35% dry time |
| Ghost Painter | Once per wave, a hit that would overwhelm you instead leaves half stress and gives 5 seconds of invulnerability. Spare Apron acts first. | −30% paint drop income |

### Studio items

These five items can each be bought once per run. Their cooldowns reset each wave.

| Item | Effect | Cost |
|---|---|---|
| Blotting Paper | Press B at the pointer to lift your wet paint from the last second within 42 pixels. A successful blot takes 8 seconds to recharge. | +10% dry time |
| Fine Nozzle | Left-button strokes reach 15% farther and cones, fans and scatter narrow by 35%. | −10% splash size |
| Colour Wheel | Change colour to gain 25% stroke rate for 2 seconds, once every 5 seconds. Unavailable to the Purist. | −5% damage |
| Studio Fan | Your paint within 100 pixels dries 30% faster while you move. | −8% range |
| Spare Apron | The first hit that brings stress to 80% or higher relieves 20% of maximum stress. | −10% income |

## Project layout

The flat layout doubles as the Codebude project format (see above).

| Path | What |
|---|---|
| `src/painter/core/` | The rules as plain Java, no graphics: paint grid, colours, tools, items, waves, templates, shop, run. Unit-tested. |
| `src/painter/game/` | The Scratch for Java front end: stages, sprites, HUD, sound, the gallery. |
| `src/painter/lang/` | The English and German texts (`.properties`). |
| `assets/` | Pictures, sounds, music, fonts — referenced as `assets/…` in the code. |
| `test/painter/` | Unit tests, mirroring the source packages. |
| `tools/release.sh` | Packs `src/painter/` + `assets/` into a Codebude-importable zip. |

## Assets

| Tool | What |
|---|---|
| `art/CODEX_ART_BRIEF.md` | The brief Codex painted the pictures from (into `art/generated/`). |
| `tools/build_assets.py` | Scales the pictures to game size, cuts out backgrounds, draws the UI pieces. Missing pictures get placeholders. |
| `tools/build_sfx.py`, `tools/build_music.py` | Synthesize the sounds and the music: menu, arena and one theme per boss (numpy, scipy, ffmpeg). |

Fonts: Patrick Hand and Lilita One, both under the SIL Open Font License (`assets/fonts/`).

## License

GPL-3.0-only. See [LICENSE](LICENSE).

Built on [Scratch for Java](https://github.com/openpatch/scratch-for-java) (MIT).

## Credits

Created with Claude Opus 5.5, Mistral 5 Flash and Codex Astra 6.3.
