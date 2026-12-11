# Painter Roguelite – Game Design Document

*Working title. Last updated: 2026-12-11.*

## 1. Overview

A top-down arena roguelite where you play a painter. To clear each wave you must cover a set share of the arena in your colors before the timer runs out, while cleaners wipe your paint away and rival painters paint over it. Every finished wave is framed as a painting, and your gallery of paintings stays with you across runs.

- **Genre:** wave-based arena roguelite with automatic weapons and a shop between waves
- **Run length:** about 20 waves, 20–30 minutes
- **Inspirations:** wave-and-shop arena roguelites, territory-painting games

### Design pillars

1. **Painting is both goal and weapon.** The same paint that claims territory also damages enemies.
2. **Progress can be lost.** The pressure comes from defending painted ground, not only from surviving.
3. **Color is a system.** Colors give stats, mix into new colors and are requested by clients.
4. **Every run leaves a picture.** Even a failed run adds paintings to the gallery.

## 2. Core loop

```mermaid
flowchart LR
    A[Start run<br/>pick painter + starting tool] --> B[Wave<br/>paint, fight, defend]
    B -->|target reached| C[Wave ends<br/>arena framed as painting]
    B -->|target missed / health 0| F[Run over]
    C --> D[Shop<br/>buy tools + items]
    D --> B
    C -->|boss wave cleared at wave 20| W[Run won]
    F --> G[Gallery<br/>paintings saved]
    W --> G
    G --> A
```

### Run structure

| Waves | Content |
|---|---|
| 1–4 | Mops only, plain coverage targets |
| 5 | Boss 1: The Grid Master |
| 6–9 | Commissions begin, enemy painters appear |
| 10 | Boss 2 (master copy) |
| 11–14 | Mixed cleaners and painters, larger arenas |
| 15 | Boss 3 (master copy) |
| 16–19 | Elite enemies, demanding commissions |
| 20 | Final boss: The Restorer |

## 3. Painting and coverage

A wave is won by reaching its coverage target before the timer runs out. Missing it ends the run.

- **Coverage:** the share of arena cells holding the player's color. A HUD bar shows current coverage against the target.
- **Wet paint:** freshly painted cells stay wet for a few seconds (starting value: 4 s). Any cleaner can remove wet paint.
- **Dry paint:** once dry, a cell resists basic cleaners. Only stronger enemies (water bucket, The Restorer, bosses) can remove it.
- **Overpainting:** enemy-colored cells can be painted over. Converting them counts toward coverage and pays a small bonus.
- **Fail state:** the wave timer is the main pressure. The painter also has a small health pool, so enemies that ram or splash can end a run early.

The wet/dry rule creates the central decision: spread out to gain ground, or stay and guard fresh paint until it dries.

## 4. Painting tools

Tools fire automatically, as in the genre, toward the mouse pointer (twin-stick aiming: where the paint lands is the skill). The player has 6 tool slots. The tools float on a ring around the painter, spread evenly, sway along when the painter walks, turn to aim (never upside down) and kick back when they fire. A roller paints wherever it floats. Each tool trades coverage against damage.

| Tool | Pattern | Coverage | Damage | Notes |
|---|---|---|---|---|
| Roller | Trail behind the player | High | Very low | Rewards constant movement |
| Spray can | Short cone | High | Low | Good starter tool |
| Paint balloon launcher | Lobbed splash | Medium | Medium | Slow fire rate, large area |
| Fine brush | Fast thin strokes | Low | High | Built for killing cleaners |
| Pipette | Long-range drops | Low | Very high | Sniper role |
| Sprinkler turret | Placed, rotates | Medium | Low | Paints while you are elsewhere |
| Palette knife | Melee sweep | Medium | High | Close range, knocks enemies back |

Tools have tiers (I–IV). Buying a copy of a tool you already own merges the two into the next tier.

## 5. Color system

Every tool comes in one color. Color decides the tool's bonus.

| Color | Bonus |
|---|---|
| Red | More damage to enemies |
| Blue | Paint dries faster |
| Yellow | Larger splash radius |

### Mixing

Where two colors overlap on the floor, they mix. A mixed cell counts as both parent colors for commissions and has an effect on enemies on it. All three primaries make **mud**: it counts as coverage, but for no color.

| Mix | Effect |
|---|---|
| Purple (red + blue) | Stings enemies standing on it |
| Green (blue + yellow) | Slows enemies down |
| Orange (red + yellow) | Bursts and damages a cleaner that wipes it |

**Set bonuses:** owning 2, 4 or 6 tools of one color gives an increasing bonus, so players build around a palette.

## 6. Enemies

Two families: **cleaners** remove paint, **painters** add enemy color.

### Cleaners

| Enemy | Behavior |
|---|---|
| Mop | Slow, wipes wet paint in its path. The basic enemy. |
| Squeegee | Fast, cleans in straight lines |
| Sponge | Soaks up paint and grows. Kill it early. |
| Water bucket | Leaves a spreading puddle that removes even dry paint |
| Robot vacuum | Wanders, lots of health, wide cleaning path |
| Bleach bottle | Removes color but leaves the stroke. Doesn't lower coverage, but ruins commissions. |

### Enemy painters

| Enemy | Behavior |
|---|---|
| Graffiti kid | Fast, tags small areas in its color |
| Drip bucket | Slowly leaks enemy color as it walks |
| Rival apprentice | Weaker copy of the player, uses the player's tool types |

Enemies take damage from paint hits. Killing them drops paint drops (currency).

## 7. Waves and commissions

Each wave has a timer (starting at 60 s, increasing later) and a target.

- **Plain target:** "Cover 60% of the arena." The percentage rises over the run.
- **Commission:** a client's request on top of or instead of the plain target. Meeting it pays a large bonus.

Example commissions:
- "40% blue, at least 15% green"
- "Cover all four corners"
- "No enemy color left at the end"
- "Use only warm colors"
- "Reach 70% with less than 10% wet paint at the end"

Before each wave the player is shown the commission, so the shop phase is when they prepare for it.

## 8. Bosses

Every 5th wave is a boss wave built around a famous painting (public domain only). A faint paint-by-numbers template of the painting appears on the floor, marking the color each area needs. The goal is an accuracy target (for example 65% of cells in the right color family), not perfect copying. A boss enemy works against the player with a mechanic based on that painting's style.

| Boss | Painting style | Mechanic |
|---|---|---|
| The Grid Master | Mondrian-style color blocks | Lays black lines that act as walls, splitting the arena into rooms. Each room needs one flat color. |
| The Dotter | Pointillism (Seurat) | Breaks paint into scattered dots. Only areas painted repeatedly count. |
| The Swirl | *The Starry Night* | Creates a vortex that drags paint and enemies around |
| The Great Wave | Hokusai | Sweeps waves of water across the arena, wiping whole strips |
| The Restorer (final) | Any | Huge whitewash roller trying to return the canvas to blank. Very high health, big reward. |

Boss pool rotates so runs differ. The Grid Master is the fixed first boss because its flat blocks teach the matching mechanic.

## 9. Economy, shop and items

- **Currency:** paint drops from defeated enemies, plus a bonus for coverage above the target and for completed commissions.
- **Shop:** shown after each wave, 4 random offers (tools and items), reroll for a rising cost, lock offers to keep them for next time.
- **Sell:** tools can be sold back for part of their price.

### Example items

| Item | Effect |
|---|---|
| Quick-Dry Formula | Paint dries 25% faster |
| Thick Pigment | Cleaners need two passes to remove paint |
| Bigger Bristles | +15% splash radius |
| Canvas Shoes | Leaves a thin paint trail while moving |
| Turpentine Flask | Paint damages enemies over time |
| Gallery Patron | +10% paint drops, −5% health |
| Color Theory Book | Mixed cells give a stronger effect |
| Easel | Standing still for 2 s doubles fire rate |

Items have rarities (common → legendary). Rarer items appear more often later in the run.

## 10. Gallery and meta-progression

When a wave ends, the arena is frozen and saved as a painting.

- **Frame:** based on performance, from plain wood (barely met the target) to ornate gold (95%+ coverage or perfect commission).
- **Plaque:** generated title (e.g. *"Untitled No. 7 – Crimson Panic"*), run number, wave, coverage, tools used.
- **Master Studies wing:** boss paintings hang next to the original they copied.
- **Export:** any painting can be saved as a PNG to share.
- **Reputation:** paintings earn reputation, which unlocks new painters, tools and colors. Kept light, so collecting stays the main reward.

### Painters (characters)

Each painter starts with a tool and a quirk, for example:
- **The Apprentice:** balanced, starts with a spray can
- **The Muralist:** starts with a roller, larger arenas, more time
- **The Impressionist:** splashes are bigger but less precise
- **The Minimalist:** only 3 tool slots, each much stronger

## 11. Art and visual direction

The arena must look good as a painting, not like a grid of colored squares.

- Brush-shaped stamps with slight variation, not hard circles
- Paint builds up in layers, so contested areas look thick and busy
- Cleaners leave faint streaks and water marks, not bare floor
- Each arena has its own canvas texture: linen, plaster wall, wood floor
- Characters and enemies: simple, readable silhouettes that stand out from the paint
- Style (art brief v2): flat 2D cartoon like the arena roguelites of the genre, but friendlier:
  thick dark outlines, flat fills with one shadow tone, chunky round shapes, big dot eyes and
  smiles; even the cleaners are grumpy-cute. Tools are drawn pointing right, so they can aim.

## 12. Technical notes

- **Two layers:** a low-resolution coverage grid (e.g. 1 cell per 4×4 px) for game logic, and a high-resolution paint texture for display.
- **Grid cell state:** owner color, wet/dry timer, layer count.
- **Coverage and commissions:** counted from the grid each frame or at a fixed rate.
- **Boss templates:** stored as low-resolution color maps compared against the grid.
- **Gallery:** export the paint texture plus frame as an image; store metadata locally.
- **Engine:** Scratch for Java (`~/Sources/openpatch/scratch-for-java`). Limits found while building go into the library: so far `Pen.setErasing` (cleaners wipe paint locally), `Pixels.save` (paintings as PNG) and `RotationStyle.ALL_AROUND_UPRIGHT` (floating tools aim all around without turning upside down).

## 13. Prototype scope and open questions

### Prototype (first playable)

- [x] One arena with coverage grid and paint texture
- [x] Player movement, 2–3 colored tools with mixing
- [x] Wet/dry paint
- [x] Mops and one enemy painter (graffiti kid)
- [x] Coverage target and wave timer
- [x] Framed painting after each wave
- [x] Simple shop
- [x] Boss 1: The Grid Master
- [x] Gallery screen

Also in: five playable painters (Dabbler, Muralist, Pointillist, Purist, Sprayer) with a
character select screen; code-driven character animation (hop, squash, lean, shadows, hit flash,
pop-in and pop-out); juice (screen shake, droplet bursts, fallen cleaners turning into your paint,
a cheer when the goal is reached); warnings before attacks (squeegees aim with a red line and
wind up, the Grid Master's stripes are announced and hurt the painter); a HUD in the art's style
whose coverage meter shows the actual colours on the floor. Also: squeegee, sponge, water bucket, drip bucket; commissions; tool merging; 12 items; sound
and music; pause menu. Not yet: sprinkler and palette knife tools, bosses 2–4
(The Dotter, The Swirl, The Great Wave, The Restorer), reputation and unlocks, PNG export button.

### Open questions

- Health: kept, at 20 to start; enemies hurt on contact.
- Does the player choose a color palette at run start, or only via tools?
- Exact wave timer, coverage targets and drying time (needs playtesting)
- Single player only, or a later co-op / versus mode?
