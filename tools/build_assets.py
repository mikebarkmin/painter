#!/usr/bin/env python3
"""Builds the game's pictures in painter-game/src/main/resources/assets.

- Pictures from Codex (art/generated) are scaled to the size the game shows them at. Where the
  background is not transparent, it is cut away by a flood fill from the edges.
- UI pieces (buttons, panels, bars, paint blobs) are drawn here.
- A picture Codex has not made yet gets a placeholder, so the game always runs.
- Sprites and UI pieces are saved at four times their size as `name@4x.png`: Scratch for Java
  shows them at their size and draws the finer pixels, so they stay sharp up to 4K. Sizes below
  (and nine-slice insets and rotation centres in the game) are in those logical pixels.
  Backdrops are stretched to the stage, so they are just saved large, under their plain name.

Run it again after Codex adds pictures: python3 tools/build_assets.py
"""
from collections import deque
from pathlib import Path

from PIL import Image, ImageDraw, ImageFilter, ImageFont

ROOT = Path(__file__).resolve().parent.parent
GEN = ROOT / "art" / "generated"
OUT = ROOT / "painter-game" / "src" / "main" / "resources" / "assets"

INK = (30, 26, 46, 255)
# image pixels per logical pixel of sprites and UI pieces
DENSITY = 4


def dense(path):
    """`ui/card.png` -> `ui/card@4x.png`."""
    return str(path).replace(".png", f"@{DENSITY}x.png")
CANVAS = (244, 236, 220, 255)

# path under art/generated -> (path under assets, size, kind)
# kind: "cut" = a transparent cut-out fitted into a square, "cover" = filled to the size, "frame"
SPRITES = {
    "chars/painter.png": ("chars/painter.png", 80, "cut"),
    "enemies/mop.png": ("enemies/mop.png", 64, "cut"),
    "enemies/squeegee.png": ("enemies/squeegee.png", 56, "cut"),
    "enemies/sponge.png": ("enemies/sponge.png", 60, "cut"),
    "enemies/graffiti_kid.png": ("enemies/graffiti_kid.png", 56, "cut"),
    "enemies/drip_bucket.png": ("enemies/drip_bucket.png", 64, "cut"),
    "enemies/water_bucket.png": ("enemies/bucket.png", 64, "cut"),
    "bosses/grid_master.png": ("enemies/grid_master.png", 180, "cut"),
    "fx/paint_drop.png": ("fx/paint_drop.png", 24, "cut"),
    "ui_src/heart.png": ("ui/heart.png", 40, "cut"),
    "ui_src/stopwatch.png": ("ui/stopwatch.png", 40, "cut"),
    "ui_src/pin.png": ("ui/pin.png", 36, "cut"),
    "ui_src/splat.png": ("ui/splat.png", 96, "cut"),
    "ui_src/tape.png": ("ui/tape.png", 80, "cut"),
    "ui_src/skull_mop.png": ("ui/skull_mop.png", 36, "cut"),
}
for c in ["muralist", "pointillist", "purist", "sprayer"]:
    SPRITES[f"chars/{c}.png"] = (f"chars/{c}.png", 80, "cut")
# characters get a white silhouette too, shown for a moment when they are hit
FLASH = ("chars/", "enemies/")
for t in ["roller", "spray", "balloon", "brush", "pipette", "sprinkler", "knife"]:
    SPRITES[f"tools/{t}.png"] = (f"tools/{t}.png", 64, "cut")
for i in ["quick_dry", "thick_pigment", "bigger_bristles", "canvas_shoes", "turpentine", "patron",
          "color_theory", "easel", "beret", "palette", "coffee", "apron"]:
    SPRITES[f"items/{i}.png"] = (f"items/{i}.png", 64, "cut")
# backdrops are stretched to the stage: twice its size keeps them sharp on a 1080p screen
for f in ["linen", "plaster", "wood", "paper"]:
    SPRITES[f"floors/{f}.png"] = (f"floors/{f}.png", (1920, 1080), "cover")
for b in ["title", "shop", "gallery"]:
    SPRITES[f"bg/{b}.png"] = (f"bg/{b}.png", (1920, 1080), "cover")
for f in ["wood", "silver", "gold", "ornate"]:
    # built large (moulding about 70-97 px) and drawn smaller, so frames stay sharp
    SPRITES[f"frames/{f}.png"] = (f"frames/{f}.png", (768, 512), "frame")

ALIASES = {}


def has_real_alpha(im):
    if im.mode != "RGBA":
        return False
    a = im.getchannel("A")
    lo, hi = a.getextrema()
    return lo < 16


def cut_background(im, tolerance=38):
    """Makes the background transparent: flood fill from the border over colours close to the border's."""
    im = im.convert("RGBA")
    w, h = im.size
    px = im.load()
    seen = bytearray(w * h)
    q = deque()
    for x in range(w):
        q.append((x, 0))
        q.append((x, h - 1))
    for y in range(h):
        q.append((0, y))
        q.append((w - 1, y))
    ref = [px[0, 0], px[w - 1, 0], px[0, h - 1], px[w - 1, h - 1]]

    def close(c):
        return any(abs(c[0] - r[0]) + abs(c[1] - r[1]) + abs(c[2] - r[2]) < tolerance * 3 for r in ref)

    while q:
        x, y = q.popleft()
        i = y * w + x
        if seen[i]:
            continue
        seen[i] = 1
        c = px[x, y]
        if not close(c):
            continue
        px[x, y] = (c[0], c[1], c[2], 0)
        for nx, ny in ((x + 1, y), (x - 1, y), (x, y + 1), (x, y - 1)):
            if 0 <= nx < w and 0 <= ny < h and not seen[ny * w + nx]:
                q.append((nx, ny))
    # soften the cut edge a little
    a = im.getchannel("A").filter(ImageFilter.MinFilter(3)).filter(ImageFilter.GaussianBlur(1))
    im.putalpha(a)
    return im


def fit_square(im, size):
    """Crops to the visible pixels and fits them into a size x size square, centred."""
    bbox = im.getchannel("A").point(lambda v: 255 if v > 24 else 0).getbbox()
    if bbox:
        im = im.crop(bbox)
    scale = size / max(im.size)
    im = im.resize((max(1, round(im.width * scale)), max(1, round(im.height * scale))), Image.LANCZOS)
    out = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    out.paste(im, ((size - im.width) // 2, (size - im.height) // 2), im)
    return out


def calm(im, keep=0.45):
    """A floor with its decorations faded toward the main colour, so paint stays the loudest thing."""
    from PIL import ImageStat
    mean = tuple(round(v) for v in ImageStat.Stat(im.convert("RGB")).median)
    flat = Image.new("RGB", im.size, mean)
    return Image.blend(flat, im.convert("RGB"), keep).convert("RGBA")


def cover(im, size):
    w, h = size
    im = im.convert("RGBA")
    scale = max(w / im.width, h / im.height)
    im = im.resize((round(im.width * scale), round(im.height * scale)), Image.LANCZOS)
    x, y = (im.width - w) // 2, (im.height - h) // 2
    return im.crop((x, y, x + w, y + h))


def frame(im, size):
    """A frame scaled to size; its middle is made transparent so a painting shows through."""
    im = im.convert("RGBA").resize(size, Image.LANCZOS)
    w, h = size
    border = round(min(w, h) * 0.118)
    px = im.load()
    for y in range(border, h - border):
        for x in range(border, w - border):
            px[x, y] = (0, 0, 0, 0)
    return im


def placeholder(dest, size, label):
    if isinstance(size, tuple):
        im = Image.new("RGBA", size, CANVAS)
        d = ImageDraw.Draw(im)
        for i in range(0, size[0], 24):
            d.line([(i, 0), (i, size[1])], fill=(232, 222, 202, 255))
        for i in range(0, size[1], 24):
            d.line([(0, i), (size[0], i)], fill=(232, 222, 202, 255))
        return im
    im = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    d = ImageDraw.Draw(im)
    hue = sum(map(ord, label)) * 47 % 360
    col = Image.new("RGB", (1, 1))
    col.putpixel((0, 0), (0, 0, 0))
    import colorsys
    r, g, b = colorsys.hsv_to_rgb(hue / 360, 0.5, 0.9)
    d.ellipse([3, 3, size - 4, size - 4], fill=(int(r * 255), int(g * 255), int(b * 255), 255), outline=INK, width=3)
    d.text((size / 2, size / 2), label[:2].upper(), fill=INK, anchor="mm", font=font(size // 3))
    return im


def font(size):
    for name in ["DejaVuSans-Bold.ttf", "/usr/share/fonts/TTF/DejaVuSans-Bold.ttf"]:
        try:
            return ImageFont.truetype(name, size)
        except OSError:
            pass
    return ImageFont.load_default()


def build_sprites():
    made, missing = 0, []
    for src, (dest, size, kind) in SPRITES.items():
        path = GEN / src
        out = OUT / (dense(dest) if kind == "cut" else dest)
        out.parent.mkdir(parents=True, exist_ok=True)
        if kind == "cut":
            (OUT / dest).unlink(missing_ok=True)  # the plain picture of before
        if path.exists():
            im = Image.open(path)
            if kind == "cut":
                im = im.convert("RGBA")
                if not has_real_alpha(im):
                    im = cut_background(im)
                im = fit_square(im, size * DENSITY)
            elif kind == "cover":
                im = cover(im, size)
                if dest.startswith("floors/"):
                    im = calm(im)
            else:
                im = frame(im, size)
            made += 1
        else:
            missing.append(src)
            im = placeholder(dest, size * DENSITY if kind == "cut" else size, Path(dest).stem)
            if kind == "frame":
                im = frame(im, size)
        im.save(out)
    for dest, src in ALIASES.items():
        Image.open(OUT / src).save(OUT / dest)
    for dest, _, _ in SPRITES.values():
        if dest.startswith(FLASH):
            im = Image.open(OUT / dense(dest)).convert("RGBA")
            white = Image.new("RGBA", im.size, (255, 255, 255, 255))
            white.putalpha(im.getchannel("A"))
            plain = dest.replace(".png", "_white.png")
            (OUT / plain).unlink(missing_ok=True)
            white.save(OUT / dense(plain))
    return made, missing


class Big:
    """ImageDraw at DENSITY: takes the coordinates of a picture at its logical size. A box's
    right and bottom edge are inclusive pixels, so they end at the last of the pixel's fine ones;
    a line's points are pixel centres."""

    def __init__(self, im):
        self.d = ImageDraw.Draw(im)

    @staticmethod
    def box(xy):
        x0, y0, x1, y1 = xy
        s = DENSITY
        return [x0 * s, y0 * s, x1 * s + s - 1, y1 * s + s - 1]

    @staticmethod
    def point(p):
        return (p[0] * DENSITY + (DENSITY - 1) / 2, p[1] * DENSITY + (DENSITY - 1) / 2)

    def rounded_rectangle(self, xy, radius, fill=None, outline=None, width=1):
        self.d.rounded_rectangle(self.box(xy), radius * DENSITY, fill=fill, outline=outline, width=width * DENSITY)

    def ellipse(self, xy, fill=None, outline=None, width=1):
        self.d.ellipse(self.box(xy), fill=fill, outline=outline, width=width * DENSITY)

    def arc(self, xy, start, end, fill=None, width=1):
        self.d.arc(self.box(xy), start, end, fill=fill, width=width * DENSITY)

    def line(self, points, fill=None, width=1):
        self.d.line([self.point(p) for p in points], fill=fill, width=width * DENSITY)


def new(w, h, colour=(0, 0, 0, 0)):
    """A UI picture of logical size w x h, at DENSITY."""
    return Image.new("RGBA", (w * DENSITY, h * DENSITY), colour)


def save_ui(im, ui, name):
    (ui / f"{name}.png").unlink(missing_ok=True)  # the plain picture of before
    im.save(ui / f"{name}@{DENSITY}x.png")


def rounded(size, radius, fill, outline=INK, width=3):
    im = new(*size)
    Big(im).rounded_rectangle([1, 1, size[0] - 2, size[1] - 2], radius, fill=fill, outline=outline, width=width)
    return im


def build_ui():
    ui = OUT / "ui"
    ui.mkdir(parents=True, exist_ok=True)
    # buttons: 48 x 48, nine-slice with a 14 px border; a darker lip at the bottom
    for name, fill in {"button": (246, 196, 49), "button_blue": (79, 140, 230), "button_red": (230, 72, 82),
                       "button_grey": (190, 184, 176)}.items():
        for state, shift in {"": 0, "_hover": 24}.items():
            f = tuple(min(255, c + shift) for c in fill) + (255,)
            lip = tuple(max(0, c - 70) for c in fill) + (255,)
            im = new(48, 48)
            d = Big(im)
            d.rounded_rectangle([1, 5, 46, 46], 12, fill=lip, outline=INK, width=3)
            d.rounded_rectangle([1, 1, 46, 41], 12, fill=f, outline=INK, width=3)
            d.line([(12, 9), (36, 9)], fill=(255, 255, 255, 120), width=3)
            save_ui(im, ui, f"{name}{state}")
    # panels for every screen, in the HUD cards' style: thick outline, hard shadow; nine-slice 16
    for name, fill in {"panel": CANVAS, "panel_dark": (58, 49, 80, 240)}.items():
        im = new(48, 48)
        d = Big(im)
        d.rounded_rectangle([1, 6, 46, 47], 12, fill=(42, 34, 51, 110))
        d.rounded_rectangle([1, 1, 46, 42], 12, fill=fill, outline=INK, width=4)
        save_ui(im, ui, name)
    # HUD cards: thick outline and a hard drop shadow, like the art; nine-slice 22
    cards = {"card": ((255, 244, 220, 255), INK), "card_dark": ((58, 49, 80, 255), INK),
             "card_hover": ((255, 250, 236, 255), INK), "card_picked": ((255, 248, 226, 255), (232, 160, 20, 255))}
    for name, (fill, edge) in cards.items():
        im = new(64, 64)
        d = Big(im)
        d.rounded_rectangle([2, 7, 61, 62], 16, fill=(42, 34, 51, 110))
        d.rounded_rectangle([2, 2, 61, 57], 16, fill=fill, outline=edge, width=5 if name == "card_picked" else 4)
        save_ui(im, ui, name)
    # meter pieces: a dark track and a white pill for the fill (tinted), nine-slice 12
    im = new(32, 24)
    Big(im).rounded_rectangle([0, 0, 31, 23], 11, fill=(42, 34, 51, 255))
    save_ui(im, ui, "track")
    im = new(32, 24)
    d = Big(im)
    d.rounded_rectangle([0, 0, 31, 23], 11, fill=(255, 255, 255, 255))
    d.rounded_rectangle([0, 14, 31, 23], 9, fill=(215, 215, 215, 255))
    d.line([(9, 5), (22, 5)], fill=(255, 255, 255, 255), width=3)
    save_ui(im, ui, "pill")
    # an outline for a full meter (gold when the goal is met)
    im = new(32, 24)
    Big(im).rounded_rectangle([0, 0, 31, 23], 11, outline=(255, 255, 255, 255), width=3)
    save_ui(im, ui, "track_ring")
    # a soft ground shadow
    sh = new(96, 40)
    Big(sh).ellipse([8, 8, 88, 32], fill=(42, 34, 51, 150))
    save_ui(sh.filter(ImageFilter.GaussianBlur(3 * DENSITY)), ui, "shadow")
    save_ui(rounded((48, 48), 10, (255, 255, 255, 60), outline=(255, 255, 255, 220), width=3), ui, "slot_hover")
    save_ui(new(4, 4, (255, 255, 255, 255)), ui, "white")
    # a soft round paint blob for shots, white so it can be tinted
    s = 32
    blob = new(s, s)
    d = Big(blob)
    d.ellipse([2, 2, s - 3, s - 3], fill=(255, 255, 255, 255), outline=(60, 60, 70, 255), width=2)
    d.ellipse([8, 7, 14, 12], fill=(255, 255, 255, 255))
    save_ui(blob, ui, "blob")
    # the spot where an enemy is about to appear
    m = new(40, 40)
    d = Big(m)
    d.line([(8, 8), (32, 32)], fill=(230, 57, 70, 255), width=6)
    d.line([(32, 8), (8, 32)], fill=(230, 57, 70, 255), width=6)
    save_ui(m, ui, "spawn")
    # a lock for shop offers
    lk = new(24, 24)
    d = Big(lk)
    d.rounded_rectangle([4, 10, 19, 22], 3, fill=(246, 196, 49, 255), outline=INK, width=2)
    d.arc([7, 2, 16, 16], 180, 360, fill=INK, width=3)
    save_ui(lk, ui, "lock")


if __name__ == "__main__":
    build_ui()
    made, missing = build_sprites()
    print(f"{made} pictures from Codex, {len(missing)} placeholders")
    for m in missing:
        print("  missing:", m)
