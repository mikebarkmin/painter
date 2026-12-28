# Painter and Boneyard as Scratch for Java demos

This review uses the local Scratch for Java 7.3.0 source at `e5ce1f1`.
Painter uses a locally installed development jar. Boneyard pins 7.2.1.
The migration list describes the checkout, without assuming a published artifact.
With the repositories side by side, see also
[Boneyard's demo guide](../../boneyard/docs/scratch4j-issues.md).

## Proposed library changes, in priority order

Start with the two changes that remove dependencies on implementation details
in a running game. Canvas capture is the highest priority for Painter alone.
All API names below are proposals.

| Priority | Feature | Evidence and scope |
| --- | --- | --- |
| 1 | ~~Public text metrics~~ done: `Text.measure()`, `measure(String)`, `TextMetrics` | Boneyard uses private renderer types throughout its UI. Painter guesses which labels fit by counting characters. |
| 2 | ~~Button-aware sprite clicks and releases~~ done: `whenClicked(MouseCode)`, `whenReleased(MouseCode)` | Boneyard depends on event order and a global variable. Painter's buttons and stars currently respond to any click. |
| 3 | ~~World and canvas snapshots~~ done: `Snapshot.of(stage)` with area, size, layers and canvases | Painter temporarily changes the camera, hides sprites and erases the guide to export a painting. |
| 4 | ~~Independent pen canvases~~ done: `Pen.setCanvas(name)`, `Stage.eraseCanvas(name)` | Painter repairs permanent ink after nearby paint changes. Separate canvases would isolate erasing and preserve the drawing order. |
| 5 | ~~Public headless test driver~~ done: `HeadlessGame` (desktop only) | Painter imports internal game and input classes in tests. A driver could also test Boneyard's click and drop behaviour. |
| 6 | ~~Inline text field and customizable widgets~~ done: ui `TextField`, `Widget.setPanel`/`setFont`/`setTextSize`, `Slider.whenChangeFinished`, `Drawing.imageNineSlice` | Both games implement seed entry and custom buttons. Painter also edits titles and needs a slider release callback. |
| 7 | ~~Sprite and text groups~~ done: `Group`, `Stage.add(Group)` | Painter's buttons, sliders and frames and Boneyard's `UiButton` and `Overlay` coordinate several objects. Try a small group with relative positions, visibility and cleanup first. |
| 8 | ~~Persistent pen primitives~~ dropped: pen down/move/up already respects erasing, opacity and resolution | [Marks](../painter-game/src/main/java/painter/game/arena/Marks.java) uses a zero-length line for dots. Add direct dot and line operations that respect erasing, opacity and pen resolution. |
| 9 | ~~Brightness effect~~ done: `setBrightnessEffect`, used by `Body` | [Body](../painter-game/src/main/java/painter/game/arena/Body.java) needs a generated white costume per character. Full brightness should preserve the original alpha. |
| 10 | ~~Dynamic costume lifetime~~ done: `addCostume(name, Pixels)`, image cache bounded to 24 M pixels, unused GPU textures deleted | [FramedPainting](../painter-game/src/main/java/painter/game/ui/FramedPainting.java) loads unique PNG paths into a static image cache. Measure retention over repeated runs and consider costumes from `Pixels` with a bounded lifetime. |

### Measure what the renderer draws

[Boneyard's TextWrap](../../boneyard/domino-game/src/main/java/boneyard/game/ui/TextWrap.java)
imports `internal.text.Font` and `internal.text.TextLayout` and returns the latter.
Fourteen other files use the helper. It measures two lines of “A” to infer line
spacing. [Tooltip](../../boneyard/domino-game/src/main/java/boneyard/game/ui/Tooltip.java)
needs baselines and box padding to position coloured headings.
`Text.getWidth()` reports the wrapping constraint.

Expose immutable metrics through `Text.measure()` and a static helper for layout
before constructing a label. Include content and box dimensions, line count,
line advance and first-line position. Use the renderer's font selection, fallback
glyphs, wrapping and pixel rounding. Test English and German strings, explicit
newlines and a wrapped tooltip at the screen edge. In Painter, replace length
thresholds in [ShopStage](../painter-game/src/main/java/painter/game/screens/ShopStage.java),
[ToolTip](../painter-game/src/main/java/painter/game/screens/ToolTip.java) and
[TitleField](../painter-game/src/main/java/painter/game/ui/TitleField.java).

### Pass the triggering button to the selected sprite

Scratch broadcasts `whenMouseClicked(MouseCode)` to all sprites and calls
`whenClicked()` on the frontmost hit. [Boneyard's Input](../../boneyard/domino-game/src/main/java/boneyard/game/ui/Input.java)
records the button in the stage callback so hand stones and buttons can read it
later. A held-button query is ambiguous when the player holds two buttons.

Dispatch only the new overload on the hit sprite and on the sprite captured
for that button's release. Preserve existing handlers with these defaults.

```java
public void whenClicked(MouseCode button) { whenClicked(); }
public void whenReleased(MouseCode button) { whenReleased(); }
```

Test overlapping sprites, a right click while left is held, release outside the
sprite and a legacy override firing once. Remove Boneyard's global button state.
Let Painter choose which presses activate [Button](../painter-game/src/main/java/painter/game/ui/Button.java)
and [StarToggle](../painter-game/src/main/java/painter/game/ui/StarToggle.java).

### Capture the right picture

Boneyard's tour needs the displayed frame including menus. The checkout already
provides `Stage.saveScreenshot(path, done)`. Painter's
[takePainting](../painter-game/src/main/java/painter/game/arena/ArenaStage.java#L780)
needs the entire 1152 × 648 floor, backdrop and selected canvases, independent
of the live camera. `Pixels.of(stage)` uses the camera and includes world sprites.

Provide a snapshot of a selected canvas and a way to composite selected canvases
with the backdrop at a chosen output size. Verify the camera, sprite visibility
and guide remain unchanged. Allow separate canvases within a layer so
[Outlines](../painter-game/src/main/java/painter/game/arena/Outlines.java)
can draw ink once above the editable paint and below the temporary hints.
Keep paint ownership and scoring in `PaintGrid`.

### Drive a game without a window

[HeadlessPreview](../painter-game/src/test/java/painter/game/HeadlessPreview.java)
and [VarnishTest](../painter-game/src/test/java/painter/game/arena/VarnishTest.java)
use unexported classes. Expose stage setup, tick stepping, key and mouse events,
and snapshots. Document centred, y-up stage coordinates. Boneyard's rules-only
bot should stay independent of the graphics library.

## Migrations available in the checkout

| Game | Change |
| --- | --- |
| Both | Replace the AWT clipboard helpers with stage clipboard methods. Preserve an existing seed on empty paste. The setter returns void, so review copy-success feedback. |
| Both | Handle the matching mouse release at its event position. Painter can simplify slider and shop polling. Boneyard should preserve the four-pixel drag threshold, selection and ghost preview. |
| Boneyard | Replace printable key-name parsing in `BagSelectStage` with `whenCharacterTyped(String)`. Retain editing and navigation keys. Check German Y/Z, minus, numpad and duplicate insertion. |
| Boneyard | In `Tour`, save each desired frame after the animation or overlay appears. Use a step-specific file name and advance on screenshot completion. |
| Painter | Refresh the development jar with `tools/use-local-scratch.sh` before using its clipboard methods. Use `Pixels.save()` in the preview instead of copying pixels through AWT. |

## Game fixes independent of new API

- **Boneyard** — [TableStage](../../boneyard/domino-game/src/main/java/boneyard/game/stages/TableStage.java)
  processes drops before refreshing the ghost. Clicks and drops can consume
  stale `hoverPlacement`. Share placement selection between preview and event
  handling, computing it again at the actual pointer position. Test moving
  from A to B and releasing before a tick, then releasing over empty space.
- **Painter** — The scripted preview adds (480, 270) to already centred input.
  In a temporary wave 1 run with the Dabbler and seed 42, removing the offset
  changed coverage from 16.81% to 19.64%. Simulating the right button in place
  of `Session.previewAllColours` also produced 19.64%. Recheck balance baselines
  when changing the script.
- **Demo coverage** — Boneyard includes the gamepad dependency but has no
  controller example. Title-menu navigation would exercise it. For both games,
  compare existing `scratch-ui` controls and focus handling before expanding
  the widget API.
