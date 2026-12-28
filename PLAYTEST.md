# Painter playtest

## Follow-up after the fixes

The findings below describe the earlier build. The current build gives the Purist monochrome
templates and compatible commissions. Other painters receive temporary brushes for missing
colours. Every boss starts at 25% for clean white. Colour completion accounts for 40 points
and the least complete colour for another 35. A sea and sun with no yellow dots now score
51.67%, below the Dot Queen’s 55% goal.

All five item prototypes shipped with the trade-offs in README.md. Blotting Paper uses B so
players can lift a mistake without erasing a good stroke when they let go of the mouse.
The preview stops on the final gameplay tick and reports stress losses.

All nine starting kits passed wave 1 on seed 42. A second late build passed wave 19 on seeds
42 and 13 with 45.08% and 45.48%, then missed on seed 77 with 44.44% against 44.86%.
It used the Dabbler's starting spray, the other five tools from the six preset at tier II,
the four defensive items below, Paint Pot, Turpentine, Studio Fan and Spare Apron.
These were scripted waves with preselected gear. Boss tests check rules and perfect copies.
They do not measure how often a human can paint those copies under attack.

## Original progression findings

The Purist cannot win a normal run. The shop restricts purchases to the starting colour and excludes the four-colour pen. The Smudger needs 60% even with Mila. A perfect blue-only copy reaches 54.55%. This also blocks the Golden Ratio unlock. On Director even the Grid Master is impossible with one colour.

The table counts cells in the actual 160 × 90 grid, excluding LINE. Each colour column assumes every matching cell is painted and all white is preserved. These are upper bounds before enemies and mistakes. Goals are ordered Mila, Brandt, Hohenfels.

| Boss | Blank | Red only | Blue only | Yellow only | Goals |
|---|---:|---:|---:|---:|---:|
| Grid Master | 33.42% | 51.88% | 58.70% | 56.27% | 50/55/60% |
| Dot Queen | 46.92% | 61.25% | 74.70% | 57.90% | 55/60/65% |
| Smudger | 28.41% | 48.86% | 54.55% | 53.41% | 60/65/70% |
| Critic | 45.50% | 55.83% | 71.75% | 63.42% | 65/70/75% |

- Give the Purist a monochrome version of each template. Preserve white and lines, convert all coloured shapes to the starting colour, and use that same template for scoring, guide, warnings and minimap. Filter mixed and off-colour commissions. Test all three starting colours against all bosses and curators.
- On Mila, Dot Queen asks for only 8.08 additional percentage points. A player can ignore every dot and paint part of the blue sea. Smudger asks for 31.59 points, then Critic drops to 19.50. Prototype a separate minimum for each coloured region or score white and filled areas separately. Retest against timed attacks before increasing any goals.
- For other painters, show the best possible score with carried colours in BossNotice. Offer a guaranteed colour swap before a boss when the goal is unreachable. The four-colour pen is rare and the current shop rolls colours randomly.

## Layout and language

I compared both languages at 960 × 540 on title, settings, collection, achievements, painter selection including a locked painter, normal HUD, pause, results, full six-tool shop, stats, boss notice and wave 5 HUD. All 378 resource keys matched. Settings, pause, stats and the boss notice had clear separation in the sampled states. The checks exclude the gallery, run summary, fullscreen and exhaustive offer combinations.

| Location | Finding | Suggested change |
|---|---|---|
| CharacterStage | The selected “> Hohenfels” measures about 79 px for 76 px in either language. | Use a selected border and allow at least 88 px for the name. |
| ShopStage | “Gehalten” takes about 60 of 64 px. “ungewöhnlich” ends about 3 px before the lock button. Common rarity almost disappears on cream. | Left-align a darker rarity label and reserve 80 px for lock. |
| ShopStage | “Paintball-Markierer III (Gelb)” measures about 200 px in a 190 px wrap area. The technique starts only 22 px below the name. | Reserve two name lines and move colour to a swatch with a separate label. Check merge offers with two-line descriptions. |
| TitleStage and WaveEndStage | The control hint runs over bright floor details. Small payout and gallery text sit over the spotlight. | Add a dark backing and increase the 13 px help to 15 px. |
| CollectionStage | Back extends 6 logical px below the panel. Achievement descriptions are faint. | Move Back up 14 px and darken descriptions. |
| CharacterStage | Selected card names sit against the bottom border. Curator and colour hints are small and pale. | Raise names 5 px and darken both hints. |
| Hud and results | A score of 17.31% failed a 17.36% goal. Both display as 17%. | Show an explicit reached or short indicator and precise values near the threshold. |

Widths are estimates from the bundled Patrick Hand font at the configured sizes. Long labels are predicted risks, not confirmed collisions in the random screenshots.

## Difficulty and equipment

All 53 Maven tests passed. I ran 45 scripted waves on Mila with seeds 42, 13 and 77. A temporary variant of HeadlessPreview used its square walk, rotating aim, red start and continuous all-tool fire, stopping on the exact end tick. The usual preview stops a second early and can report frozen coverage after an early stress loss. These are controlled comparisons, not player win rates or complete shopping runs.

| Wave | Loadout | Wins | Observations |
|---|---|---:|---|
| 1 | Each painter's starting kit | 26/27 | Sprayer 22.26–23.17%, Sketcher 17.88–18.30%, Pointillist 17.31–18.32%. Only Pointillist missed once. |
| 4 | Dabbler, full preset | 3/3 | 46.26–46.75% against 21.94% |
| 9 | Dabbler, six preset | 3/3 | 50.28–51.13% against 29.58% |
| 14 | Six, no items | 0/3 | Stress losses despite coverage above 37.22% |
| 14 | Six plus defence | 3/3 | 41.31–43.22% |
| 19 | Six, no items | 0/3 | All overwhelmed, one at 69.8 seconds |
| 19 | Six plus defence | 0/3 | All survived, 40.52–42.89% against 44.86% |

Defence used Rubber Gloves, Yoga Mat, Stress Ball and Apron. The six preset adds Balloon, Roller, Brush, tier II Pipette and yellow Spray to the starter. No further upgrades. Test a mixed damage and area build with higher tiers before lowering wave 19. Brandt and Hohenfels ask for 19.44% and 21.70% on wave 1, so test their openings with human players too.

Keep the four bosses. The broad tools suit Grid Master blocks and Smudger bands. Pipette, Quill and Silverpoint suit the dots and rings. The current incentives let players skip much of that precision. The 26 tools already cover all five techniques, though Dabbing and Spreading have no rare tool. Prioritise a rare precision stamp over another spray weapon.

## Item prototypes

| Item | Proposed benefit and cost | Purpose |
|---|---|---|
| Blotting Paper / Löschpapier | When painting stops, erase the last second of your wet paint under the cursor once every 8 s. −10% drying speed. | Repair a mistake without Stencil Tape. |
| Fine Nozzle / Feindüse | Single-colour fire narrows spread by 35% and gains 15% range. −10% splash size. | Give cones a precision mode for dots and rings. |
| Colour Wheel / Farbkreis | Changing colour boosts stroke rate 25% for 2 s, with a 5 s cooldown. −5% damage. | Reward deliberate switching. Exclude from Purist offers. |
| Studio Fan / Atelierlüfter | Moving dries nearby paint 30% faster. −8% range. | Help close-range rollers preserve coverage while dodging. |
| Spare Apron / Ersatzschürze | Once per wave at 80% stress, shed 20% of maximum stress. −10% drop income. | Give fragile builds one predictable recovery. |
