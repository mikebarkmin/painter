# Art brief for PAINTER, v2 (a roguelite about painting an arena)

Use your image generation tool to create every image below and save each one as a PNG at exactly
the given path, relative to this folder: `art/generated/<path>`. Create subfolders as needed.
Do not write code for the game. Only produce the images. Do not change anything outside
`art/generated/`. If an image already exists at its path, skip it.

## The game

You play a small painter in an arena, seen from slightly above. Up to six painting tools (rollers,
spray cans, paint balloons, brushes, pipettes) float in a ring around the painter and fire paint
that covers the floor. Living cleaning tools (mops, squeegees, sponges, water buckets) wipe the
paint away, and rival graffiti imps paint the floor in their own colour. Every finished wave is
framed as a painting in a gallery.

## Shared style (apply to EVERY image so the set looks consistent)

A simple, flat 2D cartoon style made for a fast arena game where dozens of small sprites must be
read at a glance:

- **Bold, thick, uniform dark outline** (#2a2233) around every character and object, like a
  marker line, slightly wobbly and hand-drawn.
- **Flat colour fills** with at most ONE simple darker shadow shape per colour; no gradients,
  no painterly texture, no rim lights, no glow, no fine detail.
- **Chunky, rounded, simple shapes.** Big heads, tiny limbs, short and wide bodies.
  Characters are basically a body blob with stubby arms and legs.
- **Friendly faces:** simple big dot eyes with a small white highlight, small smiles or cheeky
  grins, rosy cheeks. Even the enemies look grumpy-cute, never scary.
- **Bright, cheerful, slightly soft palette:** cadmium red (#e8484f), ultramarine blue (#3d6fe0),
  sunny yellow (#f7c948), warm cream (#fff4dc), soft mint and peach accents, outline #2a2233.
- Original characters only. No potatoes, no vegetables as characters. No text, no letters, no
  numbers, no signatures, no watermarks, no UI frames.

## Characters and enemies

1024x1024, TRANSPARENT background (a cut-out, nothing behind it, no shadow on the ground), one
character, centred, filling about 80% of the canvas, seen from the FRONT, slightly from above,
standing upright. Must still read clearly at 64 px.

- chars/painter.png — the hero: a small round cheerful painter, a white body/overall with a few
  paint splashes, a red beret, big friendly eyes, tiny hands. Holding nothing (the tools float
  around them in the game).
- enemies/mop.png — a living mop: a short wooden handle sticking up from a fluffy grey-white mop
  head that is its body, two dot eyes peeking out of the strands, a grumpy little frown.
- enemies/squeegee.png — a living window squeegee: a T-shaped body, the rubber blade at the
  bottom as feet, determined eyes, leaning forward as if running.
- enemies/sponge.png — a puffy yellow kitchen sponge with holes, a wide hungry open mouth.
- enemies/water_bucket.png — a light blue plastic bucket full of soapy water and bubbles,
  with little legs and a pouty face.
- enemies/graffiti_kid.png — a mischievous little imp in a purple hoodie, holding a spray can
  that sprays dark purple (#4b2a6b) paint, cheeky grin.
- enemies/drip_bucket.png — a walking paint can on stubby legs, dark purple (#4b2a6b) paint
  dripping down its sides, sly smile.
- bosses/grid_master.png — boss: a big stern living easel whose canvas body shows thick black
  lines and flat red, blue, yellow and white rectangles, holding a long black ruler like a staff,
  bushy eyebrows, more imposing but still cartoon-cute.

## Tool icons (these float around the painter and ROTATE to aim)

1024x1024, TRANSPARENT background, ONE object, drawn LYING HORIZONTALLY with its working end
(nozzle, bristles, tip, roller) pointing to the RIGHT and its handle to the LEFT, centred,
seen from the side, thick clean silhouette, readable at 40 px. Any paint on the tool is pure
WHITE (the game colours it); the tool itself in wood, metal or plastic.

- tools/roller.png — a paint roller, the roller head on the right
- tools/spray.png — a spray can lying on its side, nozzle on the right
- tools/balloon.png — a water balloon filled with white paint, knot on the left
- tools/brush.png — a fat round artist's brush, bristles on the right
- tools/pipette.png — a glass pipette, rubber bulb on the left, tip on the right
- tools/sprinkler.png — a small handheld paint sprayer gun, nozzle on the right
- tools/knife.png — a palette knife, blade on the right

## Item icons

1024x1024, TRANSPARENT background, ONE centred object, same style, full colour, readable at 48 px.

- items/quick_dry.png — a hair dryer blowing warm air
- items/thick_pigment.png — a fat squeezed paint tube with a thick blob of red paint
- items/bigger_bristles.png — an oversized wide house-painting brush
- items/canvas_shoes.png — a pair of canvas sneakers with paint footprints
- items/turpentine.png — a small glass flask of green bubbling solvent
- items/patron.png — a fancy top hat with a monocle and a gold coin
- items/color_theory.png — a thick book with a colour wheel on the cover
- items/easel.png — a small wooden easel
- items/beret.png — a red artist's beret
- items/palette.png — a wooden painter's palette with blobs of red, blue and yellow
- items/coffee.png — a steaming mug of coffee with a paint brush in it
- items/apron.png — a paint-stained apron

## Pickups

512x512, TRANSPARENT background, centred.

- fx/paint_drop.png — the currency: a single glossy drop of paint, half red half blue with a
  yellow swirl, a white highlight, a tiny happy face.

## Arena floors

1536x1024, seen straight from above, FLAT, evenly lit, NO vignette, NO shadows, NO objects,
NO characters. A simple flat cartoon ground: one main flat colour with a few sparse, small,
simple decorations in a slightly darker tone of the same colour (so bright paint stays readable
on top). Calm and low-contrast.

- floors/linen.png — a cream canvas cloth (#f3e8d2) with a few faint thread lines and tiny stitches.
- floors/plaster.png — a pale warm-grey studio floor (#e6e0d6) with a few faint cracks and dots.
- floors/wood.png — pale flat wooden floorboards running horizontally, simple outlined planks,
  a few knots.
- floors/paper.png — a light sheet of paper (#f8f1e2) with a few faint pencil doodles and smudges.

## Backgrounds

1536x1024, the same flat cartoon style, no text, no characters.

- bg/title.png — a cosy, messy painter's attic studio: easels, jars of brushes, paint splats on
  the floor, a round skylight. Keep the upper centre calm and plain (a logo goes there).
- bg/shop.png — a cheerful art-supply shop counter: shelves of paint tubes, jars of brushes,
  rolls of canvas. Keep the centre calm (UI goes on top).
- bg/gallery.png — an EMPTY gallery wall seen straight on: plain warm grey-violet wall (#5d5668),
  three soft spotlight cones from small lamps at the top edge, a thin wooden floor strip at the
  bottom. No paintings, no frames, no people, no animals.

## Picture frames

1536x1024 landscape, seen straight on, the frame filling the WHOLE image edge to edge, moulding
about 120 px wide on every side, same flat cartoon style with a thick outline. The INSIDE must
be fully TRANSPARENT. No wall, no shadow outside the frame.

- frames/wood.png — a plain light wooden frame.
- frames/silver.png — a silver frame with a simple bead.
- frames/gold.png — a gold frame with a simple carved inner edge.
- frames/ornate.png — a very fancy gold frame with chunky curls and corner ornaments.
