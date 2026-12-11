#!/usr/bin/env python3
"""Builds the game's pictures in painter-game/src/main/resources/assets.

- Pictures from Codex (art/generated) are scaled to the size the game shows them at. Where the
  background is not transparent, it is cut away by a flood fill from the edges.
- UI pieces (buttons, panels, bars, paint blobs) are drawn here.
- A picture Codex has not made yet gets a placeholder, so the game always runs.

Run it again after Codex adds pictures: python3 tools/build_assets.py
"""
from collections import deque
from pathlib import Path

from PIL import Image, ImageDraw, ImageFilter, ImageFont

ROOT = Path(__file__).resolve().parent.parent
GEN = ROOT / "art" / "generated"
OUT = ROOT / "painter-game" / "src" / "main" / "resources" / "assets"

INK = (30, 26, 46, 255)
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
}
for t in ["roller", "spray", "balloon", "brush", "pipette", "sprinkler", "knife"]:
    SPRITES[f"tools/{t}.png"] = (f"tools/{t}.png", 64, "cut")
for i in ["quick_dry", "thick_pigment", "bigger_bristles", "canvas_shoes", "turpentine", "patron",
          "color_theory", "easel", "beret", "palette", "coffee", "apron"]:
    SPRITES[f"items/{i}.png"] = (f"items/{i}.png", 64, "cut")
for f in ["linen", "plaster", "wood", "paper"]:
    SPRITES[f"floors/{f}.png"] = (f"floors/{f}.png", (960, 540), "cover")
for b in ["title", "shop", "gallery"]:
    SPRITES[f"bg/{b}.png"] = (f"bg/{b}.png", (960, 540), "cover")
for f in ["wood", "silver", "gold", "ornate"]:
    SPRITES[f"frames/{f}.png"] = (f"frames/{f}.png", (192, 128), "frame")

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
        out = OUT / dest
        out.parent.mkdir(parents=True, exist_ok=True)
        if path.exists():
            im = Image.open(path)
            if kind == "cut":
                im = im.convert("RGBA")
                if not has_real_alpha(im):
                    im = cut_background(im)
                im = fit_square(im, size)
            elif kind == "cover":
                im = cover(im, size)
                if dest.startswith("floors/"):
                    im = calm(im)
            else:
                im = frame(im, size)
            made += 1
        else:
            missing.append(src)
            im = placeholder(dest, size, Path(dest).stem)
            if kind == "frame":
                im = frame(im, size)
        im.save(out)
    for dest, src in ALIASES.items():
        Image.open(OUT / src).save(OUT / dest)
    return made, missing


def rounded(size, radius, fill, outline=INK, width=3):
    im = Image.new("RGBA", size, (0, 0, 0, 0))
    d = ImageDraw.Draw(im)
    d.rounded_rectangle([1, 1, size[0] - 2, size[1] - 2], radius, fill=fill, outline=outline, width=width)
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
            im = Image.new("RGBA", (48, 48), (0, 0, 0, 0))
            d = ImageDraw.Draw(im)
            d.rounded_rectangle([1, 5, 46, 46], 12, fill=lip, outline=INK, width=3)
            d.rounded_rectangle([1, 1, 46, 41], 12, fill=f, outline=INK, width=3)
            d.line([(12, 9), (36, 9)], fill=(255, 255, 255, 120), width=3)
            im.save(ui / f"{name}{state}.png")
    rounded((48, 48), 14, CANVAS).save(ui / "panel.png")
    rounded((48, 48), 14, (54, 48, 72, 235), outline=INK).save(ui / "panel_dark.png")
    rounded((48, 48), 10, (255, 255, 255, 60), outline=(255, 255, 255, 220), width=3).save(ui / "slot_hover.png")
    Image.new("RGBA", (4, 4), (255, 255, 255, 255)).save(ui / "white.png")
    # a soft round paint blob for shots, white so it can be tinted
    s = 32
    blob = Image.new("RGBA", (s, s), (0, 0, 0, 0))
    d = ImageDraw.Draw(blob)
    d.ellipse([2, 2, s - 3, s - 3], fill=(255, 255, 255, 255), outline=(60, 60, 70, 255), width=2)
    d.ellipse([8, 7, 14, 12], fill=(255, 255, 255, 255))
    blob.save(ui / "blob.png")
    # the spot where an enemy is about to appear
    m = Image.new("RGBA", (40, 40), (0, 0, 0, 0))
    d = ImageDraw.Draw(m)
    d.line([(8, 8), (32, 32)], fill=(230, 57, 70, 255), width=6)
    d.line([(32, 8), (8, 32)], fill=(230, 57, 70, 255), width=6)
    m.save(ui / "spawn.png")
    # a lock for shop offers
    lk = Image.new("RGBA", (24, 24), (0, 0, 0, 0))
    d = ImageDraw.Draw(lk)
    d.rounded_rectangle([4, 10, 19, 22], 3, fill=(246, 196, 49, 255), outline=INK, width=2)
    d.arc([7, 2, 16, 16], 180, 360, fill=INK, width=3)
    lk.save(ui / "lock.png")


if __name__ == "__main__":
    build_ui()
    made, missing = build_sprites()
    print(f"{made} pictures from Codex, {len(missing)} placeholders")
    for m in missing:
        print("  missing:", m)
